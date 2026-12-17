package com.nopvi.mymusic.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Build
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.nopvi.mymusic.R
import org.json.JSONArray
import org.json.JSONObject

private val Context.musicDataStore by preferencesDataStore(name = "music_library")

class MusicLibraryStore(private val context: Context) {
    private val libraryKey = stringPreferencesKey("local_library")
    private val favoritesKey = stringSetPreferencesKey("favorites")
    private val favoriteCatalogKey = stringPreferencesKey("favorite_catalog")
    private val equalizerEnabledKey = booleanPreferencesKey("equalizer_enabled")
    private val lyricsCacheKey = stringPreferencesKey("lyrics_cache")

    val localTracks: Flow<List<MusicTrack>> = context.musicDataStore.data.map { preferences ->
        decodeTracks(preferences[libraryKey].orEmpty())
    }

    val favoriteIds: Flow<Set<String>> = context.musicDataStore.data.map { preferences ->
        preferences[favoritesKey].orEmpty()
    }

    val favoriteTracks: Flow<List<MusicTrack>> = context.musicDataStore.data.map { preferences ->
        decodeTracks(preferences[favoriteCatalogKey].orEmpty())
    }

    val equalizerEnabled: Flow<Boolean> = context.musicDataStore.data.map { preferences ->
        preferences[equalizerEnabledKey] ?: false
    }

    suspend fun addLocalFiles(uris: List<Uri>): List<MusicTrack> {
        val added = uris.mapNotNull(::readTrack)
        if (added.isNotEmpty()) {
            context.musicDataStore.edit { preferences ->
                val current = decodeTracks(preferences[libraryKey].orEmpty()).associateBy(MusicTrack::id)
                preferences[libraryKey] = encodeTracks(current + added.associateBy(MusicTrack::id))
            }
        }
        return added
    }

    suspend fun toggleFavorite(track: MusicTrack): Boolean {
        var isFavorite = false
        context.musicDataStore.edit { preferences ->
            val updatedIds = preferences[favoritesKey].orEmpty().toMutableSet()
            val catalog = decodeTracks(preferences[favoriteCatalogKey].orEmpty()).associateBy(MusicTrack::id).toMutableMap()
            if (updatedIds.remove(track.id)) {
                catalog.remove(track.id)
                isFavorite = false
            } else {
                updatedIds += track.id
                catalog[track.id] = track
                isFavorite = true
            }
            preferences[favoritesKey] = updatedIds
            preferences[favoriteCatalogKey] = encodeTracks(catalog)
        }
        return isFavorite
    }

    suspend fun setEqualizerEnabled(enabled: Boolean) {
        context.musicDataStore.edit { it[equalizerEnabledKey] = enabled }
    }

    suspend fun cachedLyrics(trackId: String): TrackLyrics? = runCatching {
        val json = context.musicDataStore.data.first()[lyricsCacheKey].orEmpty()
        val cached = JSONObject(json).optJSONObject(trackId) ?: return@runCatching null
        TrackLyrics(
            plainText = cached.optString("plain"),
            syncedText = cached.optString("synced").takeIf(String::isNotBlank),
        )
    }.getOrNull()

    suspend fun saveLyrics(trackId: String, lyrics: TrackLyrics) {
        context.musicDataStore.edit { preferences ->
            val cache = runCatching { JSONObject(preferences[lyricsCacheKey].orEmpty()) }.getOrDefault(JSONObject())
            cache.put(
                trackId,
                JSONObject().put("plain", lyrics.plainText).put("synced", lyrics.syncedText.orEmpty()),
            )
            val keys = cache.keys()
            while (cache.length() > 100 && keys.hasNext()) cache.remove(keys.next())
            preferences[lyricsCacheKey] = cache.toString()
        }
    }

    private fun readTrack(uri: Uri): MusicTrack? {
        return try {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val displayName = context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }.orEmpty()

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf(String::isNotBlank)
                    ?: displayName.substringBeforeLast('.', displayName).ifBlank { context.getString(R.string.unknown_track) }
                val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf(String::isNotBlank)
                    ?: context.getString(R.string.unknown_artist)
                val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?.takeIf(String::isNotBlank)
                    ?: context.getString(R.string.unknown_album)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                val sampleRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()
                } else {
                    null
                }
                MusicTrack(
                    id = uri.toString(),
                    title = title,
                    artist = artist,
                    album = album,
                    playbackUri = uri.toString(),
                    durationMs = duration,
                    mimeType = context.contentResolver.getType(uri),
                    sampleRateHz = sampleRate,
                )
            } finally {
                retriever.release()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeTracks(json: String): List<MusicTrack> = runCatching {
        val array = JSONArray(json)
        List(array.length()) { index ->
            val item = array.getJSONObject(index)
            MusicTrack(
                id = item.getString("id"),
                title = item.optString("title").ifBlank { context.getString(R.string.unknown_track) },
                artist = item.optString("artist").ifBlank { context.getString(R.string.unknown_artist) },
                album = item.optString("album").ifBlank { context.getString(R.string.unknown_album) },
                playbackUri = item.getString("playbackUri"),
                artworkUrl = item.optString("artworkUrl").takeIf(String::isNotBlank),
                durationMs = item.optLong("durationMs"),
                isOnlinePreview = item.optBoolean("isOnlinePreview", false),
                mimeType = item.optString("mimeType").takeIf(String::isNotBlank),
                sampleRateHz = item.optInt("sampleRateHz").takeIf { it > 0 },
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeTracks(tracks: Map<String, MusicTrack>): String = JSONArray().apply {
        tracks.values.forEach { track ->
            put(JSONObject().apply {
                put("id", track.id)
                put("title", track.title)
                put("artist", track.artist)
                put("album", track.album)
                put("playbackUri", track.playbackUri)
                put("artworkUrl", track.artworkUrl.orEmpty())
                put("durationMs", track.durationMs)
                put("mimeType", track.mimeType.orEmpty())
                put("sampleRateHz", track.sampleRateHz ?: 0)
                put("isOnlinePreview", track.isOnlinePreview)
            })
        }
    }.toString()
}
