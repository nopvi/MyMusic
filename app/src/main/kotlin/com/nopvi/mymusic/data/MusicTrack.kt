package com.nopvi.mymusic.data

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val playbackUri: String,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val mimeType: String? = null,
    val sampleRateHz: Int? = null,
) {
    val hasHighSampleRateSource: Boolean
        get() = (sampleRateHz ?: 0) >= 88_200
}

data class MusicPlaylist(
    val id: String,
    val name: String,
    val trackIds: List<String>,
)

data class LyricLine(
    val timeMs: Long?,
    val text: String,
)

data class TrackLyrics(
    val plainText: String,
    val syncedText: String?,
) {
    val lines: List<LyricLine>
        get() {
            val source = syncedText?.takeIf(String::isNotBlank) ?: plainText
            val timestamp = Regex("^\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?]\\s*(.*)$")
            return source.lineSequence().mapNotNull { raw ->
                val line = raw.trim()
                if (line.isEmpty()) return@mapNotNull null
                val match = timestamp.matchEntire(line) ?: return@mapNotNull LyricLine(null, line)
                val minutes = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
                val seconds = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
                val fraction = match.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
                LyricLine((minutes * 60 + seconds) * 1_000 + fraction, match.groupValues[4])
            }.toList()
        }
}
