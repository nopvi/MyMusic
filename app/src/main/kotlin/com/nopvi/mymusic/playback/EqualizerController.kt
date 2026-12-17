package com.nopvi.mymusic.playback

import android.media.audiofx.Equalizer

class EqualizerController {
    private var effect: Equalizer? = null
    private var sessionId: Int? = null

    data class Snapshot(
        val frequenciesHz: List<Int>,
        val levelsMb: List<Int>,
        val minimumMb: Int,
        val maximumMb: Int,
    )

    fun attach(audioSessionId: Int): Snapshot? {
        if (audioSessionId <= 0) return null
        if (sessionId != audioSessionId) {
            release()
            effect = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
            sessionId = audioSessionId
        }
        val active = effect ?: return null
        return runCatching {
            val range = active.bandLevelRange
            val count = active.numberOfBands.toInt()
            Snapshot(
                frequenciesHz = List(count) { index -> active.getCenterFreq(index.toShort()) / 1_000 },
                levelsMb = List(count) { index -> active.getBandLevel(index.toShort()).toInt() },
                minimumMb = range[0].toInt(),
                maximumMb = range[1].toInt(),
            )
        }.getOrNull()
    }

    fun setEnabled(enabled: Boolean) {
        runCatching { effect?.enabled = enabled }
    }

    fun setBandLevel(index: Int, levelMb: Int) {
        runCatching { effect?.setBandLevel(index.toShort(), levelMb.toShort()) }
    }

    fun release() {
        runCatching { effect?.release() }
        effect = null
        sessionId = null
    }
}
