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
import java.util.UUID

private val Context.musicDataStore by preferencesDataStore(name = "music_library")

class MusicLibraryStore(private val context: Context) {
    private val libraryKey = stringPreferencesKey("local_library")
    private val favoritesKey = stringSetPreferencesKey("favorites")
    private val favoriteCatalogKey = stringPreferencesKey("favorite_catalog")
    private val equalizerEnabledKey = booleanPreferencesKey("equalizer_enabled")
    private val lyricsCacheKey = stringPreferencesKey("lyrics_cache")
    private val playlistsKey = stringPreferencesKey("playlists")

    val localTracks: Flow<List<MusicTrack>> = context.musicDataStore.data.map { preferences ->
        decodeTracks(preferences[libraryKey].orEmpty())
    }

    val favoriteIds: Flow<Set<String>> = context.musicDataStore.data.map { preferences ->
        preferences[favoritesKey].orEmpty()
    }

    val favoriteTracks: Flow<List<MusicTrack>> = context.musicDataStore.data.map { preferences ->
        decodeTracks(preferences[favoriteCatalogKey].orEmpty())
    }

    val playlists: Flow<List<MusicPlaylist>> = context.musicDataStore.data.map { preferences ->
        decodePlaylists(preferences[playlistsKey].orEmpty())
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

    suspend fun createPlaylist(name: String): MusicPlaylist? {
        val cleanName = name.trim().take(60)
        if (cleanName.isBlank()) return null
        val playlist = MusicPlaylist(UUID.randomUUID().toString(), cleanName, emptyList())
        context.musicDataStore.edit { preferences ->
            val current = decodePlaylists(preferences[playlistsKey].orEmpty())
            preferences[playlistsKey] = encodePlaylists(current + playlist)
        }
        return playlist
    }

    suspend fun addTrackToPlaylist(playlistId: String, trackId: String): Boolean {
        var added = false
        context.musicDataStore.edit { preferences ->
            val localIds = decodeTracks(preferences[libraryKey].orEmpty()).mapTo(mutableSetOf(), MusicTrack::id)
            if (trackId !in localIds) return@edit
            val current = decodePlaylists(preferences[playlistsKey].orEmpty())
            preferences[playlistsKey] = encodePlaylists(current.map { playlist ->
                if (playlist.id == playlistId && trackId !in playlist.trackIds) {
                    added = true
                    playlist.copy(trackIds = playlist.trackIds + trackId)
                } else playlist
            })
        }
        return added
    }

    suspend fun removeLocalTrack(trackId: String) {
        context.musicDataStore.edit { preferences ->
            val tracks = decodeTracks(preferences[libraryKey].orEmpty()).associateBy(MusicTrack::id).toMutableMap()
            tracks.remove(trackId)
            preferences[libraryKey] = encodeTracks(tracks)

            val favoriteIds = preferences[favoritesKey].orEmpty().toMutableSet()
            favoriteIds.remove(trackId)
            preferences[favoritesKey] = favoriteIds
            val favorites = decodeTracks(preferences[favoriteCatalogKey].orEmpty()).associateBy(MusicTrack::id).toMutableMap()
            favorites.remove(trackId)
            preferences[favoriteCatalogKey] = encodeTracks(favorites)

            val playlists = decodePlaylists(preferences[playlistsKey].orEmpty()).map { playlist ->
                playlist.copy(trackIds = playlist.trackIds - trackId)
            }
            preferences[playlistsKey] = encodePlaylists(playlists)
        }
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        context.musicDataStore.edit { preferences ->
            val current = decodePlaylists(preferences[playlistsKey].orEmpty())
            preferences[playlistsKey] = encodePlaylists(current.map { playlist ->
                if (playlist.id == playlistId) playlist.copy(trackIds = playlist.trackIds - trackId) else playlist
            })
        }
    }

    suspend fun deletePlaylist(playlistId: String) {
        context.musicDataStore.edit { preferences ->
            val current = decodePlaylists(preferences[playlistsKey].orEmpty())
            preferences[playlistsKey] = encodePlaylists(current.filterNot { it.id == playlistId })
        }
    }

    suspend fun updateArtwork(trackId: String, artworkUrl: String) {
        context.musicDataStore.edit { preferences ->
            val local = decodeTracks(preferences[libraryKey].orEmpty()).associateBy(MusicTrack::id).toMutableMap()
            local[trackId]?.let { local[trackId] = it.copy(artworkUrl = artworkUrl) }
            preferences[libraryKey] = encodeTracks(local)

            val favorites = decodeTracks(preferences[favoriteCatalogKey].orEmpty()).associateBy(MusicTrack::id).toMutableMap()
            favorites[trackId]?.let { favorites[trackId] = it.copy(artworkUrl = artworkUrl) }
            preferences[favoriteCatalogKey] = encodeTracks(favorites)
        }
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
            })
        }
    }.toString()

    private fun decodePlaylists(json: String): List<MusicPlaylist> = runCatching {
        val array = JSONArray(json)
        List(array.length()) { index ->
            val item = array.getJSONObject(index)
            val trackIds = item.optJSONArray("trackIds") ?: JSONArray()
            MusicPlaylist(
                id = item.getString("id"),
                name = item.optString("name"),
                trackIds = List(trackIds.length()) { trackIds.getString(it) },
            )
        }
    }.getOrDefault(emptyList())

    private fun encodePlaylists(playlists: List<MusicPlaylist>): String = JSONArray().apply {
        playlists.forEach { playlist ->
            put(JSONObject().apply {
                put("id", playlist.id)
                put("name", playlist.name)
                put("trackIds", JSONArray(playlist.trackIds))
            })
        }
    }.toString()
}
