package com.nopvi.mymusic.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackLyricsTest {
    @Test
    fun parsesLrcTimestampsAndPlainLines() {
        val lyrics = TrackLyrics(
            plainText = "fallback",
            syncedText = "[00:01.25]First line\n[00:03.5]Second line",
        )

        assertEquals(
            listOf(
                LyricLine(timeMs = 1_250L, text = "First line"),
                LyricLine(timeMs = 3_500L, text = "Second line"),
            ),
            lyrics.lines,
        )
    }

    @Test
    fun usesPlainLyricsWhenSynchronizedLyricsAreMissing() {
        val lyrics = TrackLyrics(plainText = "First line\nSecond line", syncedText = null)

        assertEquals(
            listOf(LyricLine(null, "First line"), LyricLine(null, "Second line")),
            lyrics.lines,
        )
    }
}
