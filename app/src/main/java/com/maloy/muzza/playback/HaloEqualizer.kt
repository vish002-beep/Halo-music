package com.maloy.muzza.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer

/**
 * A single device equalizer bound to the player's audio session.
 *
 * There is only ever one player, so a singleton is the honest shape here: the service attaches it
 * when it creates the player, the settings screen drives it, and both see the same bands. Every
 * call is wrapped because audio effects are refused by some outputs (Bluetooth in particular) and
 * that must never take playback down with it.
 */
object HaloEqualizer {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var sessionId = 0

    /** True once a session was attached successfully. */
    var isAvailable: Boolean = false
        private set

    val bandCount: Int
        get() = try {
            equalizer?.numberOfBands?.toInt() ?: 0
        } catch (_: Exception) {
            0
        }

    val presetNames: List<String>
        get() = try {
            val eq = equalizer ?: return emptyList()
            (0 until eq.numberOfPresets).map { eq.getPresetName(it.toShort()) }
        } catch (_: Exception) {
            emptyList()
        }

    /** Band centre in millihertz (Android's unit), formatted for the UI. */
    fun centerFrequencyLabel(index: Int): String {
        val milliHz = try {
            equalizer?.getCenterFreq(index.toShort()) ?: 0
        } catch (_: Exception) {
            0
        }
        val hz = milliHz / 1000
        return if (hz >= 1000) String.format("%.1f kHz", hz / 1000f) else "$hz Hz"
    }

    fun levelRangeMb(): IntRange = try {
        val range = equalizer?.bandLevelRange
        if (range == null) -1500..1500 else range[0].toInt()..range[1].toInt()
    } catch (_: Exception) {
        -1500..1500
    }

    /** Attaches to a session, reusing an existing attachment to the same session. */
    fun attach(newSessionId: Int) {
        if (newSessionId == 0) return
        if (equalizer != null && newSessionId == sessionId) return
        release()
        sessionId = newSessionId
        try {
            equalizer = Equalizer(0, newSessionId)
            equalizer?.enabled = false
            bassBoost = BassBoost(0, newSessionId)
            bassBoost?.enabled = false
            isAvailable = true
        } catch (_: Exception) {
            release()
        }
    }

    fun release() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        bassBoost = null
        isAvailable = false
    }

    /** Applies the whole curve at once; used when the screen changes and when playback starts. */
    fun apply(enabled: Boolean, levelsMb: IntArray, bassStrength: Int) {
        try {
            val eq = equalizer ?: return
            eq.enabled = false
            val count = eq.numberOfBands.toInt()
            for (index in 0 until minOf(count, levelsMb.size)) {
                eq.setBandLevel(index.toShort(), levelsMb[index].toShort())
            }
            eq.enabled = enabled

            bassBoost?.let { bass ->
                bass.enabled = false
                if (bassStrength > 0) {
                    bass.setStrength(bassStrength.toShort())
                    bass.enabled = enabled
                }
            }
        } catch (_: Exception) {
        }
    }

    /** Selects a device preset and returns its band levels, or null when there is no such preset. */
    fun applyPreset(index: Int): IntArray? = try {
        val eq = equalizer ?: return null
        eq.usePreset(index.toShort())
        val count = eq.numberOfBands.toInt()
        IntArray(count) { band -> eq.getBandLevel(band.toShort()).toInt() }
    } catch (_: Exception) {
        null
    }

    fun parseLevels(raw: String?): IntArray =
        raw.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() }.toIntArray()

    fun encodeLevels(levels: IntArray): String = levels.joinToString(",")

    /** A sensible starting curve: flat, matching the band count of the current device. */
    fun defaultLevels(): IntArray = IntArray(bandCount)
}
