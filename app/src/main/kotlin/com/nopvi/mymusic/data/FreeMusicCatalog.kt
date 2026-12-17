package com.nopvi.mymusic.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class FreeMusicMetadata {
    suspend fun artworkFor(track: MusicTrack): String? = withContext(Dispatchers.IO) {
        val query = encode("${track.artist} ${track.title}")
        val response = getJson("https://itunes.apple.com/search?term=$query&entity=song&limit=15&country=US")
            ?: return@withContext null
        val results = response.optJSONArray("results") ?: return@withContext null
        val match = (0 until results.length())
            .mapNotNull(results::optJSONObject)
            .maxByOrNull { candidate -> matchScore(track, candidate) }
            ?.takeIf { matchScore(track, it) >= 2 }
            ?: return@withContext null
        match.optString("artworkUrl100")
            .takeIf(String::isNotBlank)
            ?.replace("100x100bb", "600x600bb")
    }

    suspend fun lyricsFor(track: MusicTrack): TrackLyrics? = withContext(Dispatchers.IO) {
        val directUrl = buildString {
            append("https://lrclib.net/api/get?artist_name=")
            append(encode(track.artist))
            append("&track_name=")
            append(encode(track.title))
            append("&album_name=")
            append(encode(track.album))
            if (track.durationMs > 0) {
                append("&duration=")
                append(track.durationMs / 1_000)
            }
        }
        val direct = runCatching { getJson(directUrl) }.getOrNull()
        parseLyrics(direct)?.let { return@withContext it }

        val searchUrl = "https://lrclib.net/api/search?q=${encode("${track.artist} ${track.title}")}"
        val matches = runCatching { getJsonArray(searchUrl) }.getOrNull() ?: return@withContext null
        val match = (0 until matches.length())
            .mapNotNull(matches::optJSONObject)
            .firstOrNull { candidate ->
                candidate.optString("trackName").equals(track.title, ignoreCase = true) &&
                    candidate.optString("artistName").equals(track.artist, ignoreCase = true)
            }
            ?: return@withContext null
        parseLyrics(match)
    }

    private fun matchScore(track: MusicTrack, candidate: JSONObject): Int {
        val wantedTitle = normalize(track.title)
        val wantedArtist = normalize(track.artist)
        val resultTitle = normalize(candidate.optString("trackName"))
        val resultArtist = normalize(candidate.optString("artistName"))
        return (if (wantedTitle == resultTitle) 2 else 0) + (if (wantedArtist == resultArtist) 2 else 0)
    }

    private fun normalize(value: String): String = value.lowercase().filter(Char::isLetterOrDigit)

    private fun parseLyrics(item: JSONObject?): TrackLyrics? {
        if (item == null) return null
        val plain = item.optString("plainLyrics").trim()
        val synced = item.optString("syncedLyrics").trim().takeIf(String::isNotBlank)
        if (plain.isBlank() && synced.isNullOrBlank()) return null
        return TrackLyrics(plainText = plain.ifBlank { synced.orEmpty() }, syncedText = synced)
    }

    private fun getJson(url: String): JSONObject? {
        val connection = open(url)
        return try {
            if (connection.responseCode !in 200..299) return null
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun getJsonArray(url: String): JSONArray? {
        val connection = open(url)
        return try {
            if (connection.responseCode !in 200..299) return null
            JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8_000
        readTimeout = 8_000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "MyMusic/1.0 (Android music player)")
    }

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
}
