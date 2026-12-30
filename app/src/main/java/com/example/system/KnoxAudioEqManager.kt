package com.example.system

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import com.example.model.AudioEqConfig

/**
 * Safely attaches Android Equalizer and BassBoost to the global audio output mix when supported.
 * Devices that block global session 0 effects still save and display the EQ configuration cleanly.
 */
class KnoxAudioEqManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    fun apply(config: AudioEqConfig): Boolean {
        return runCatching {
            if (!config.enabled) {
                equalizer?.enabled = false
                bassBoost?.enabled = false
                return@runCatching true
            }

            if (equalizer == null) {
                equalizer = Equalizer(0, 0)
            }
            if (bassBoost == null) {
                bassBoost = BassBoost(0, 0)
            }

            equalizer?.let { eq ->
                eq.enabled = true
                val range = eq.bandLevelRange
                val minLvl = range[0].toFloat()
                val maxLvl = range[1].toFloat()
                val count = eq.numberOfBands.toInt()
                for (band in 0 until count) {
                    val mapped = if (config.bands.isNotEmpty()) {
                        config.bands[(band * config.bands.size) / count.coerceAtLeast(1)]
                    } else 0f
                    val target = if (mapped >= 0f) mapped * maxLvl else -mapped * minLvl
                    eq.setBandLevel(band.toShort(), target.toInt().toShort())
                }
            }

            bassBoost?.let { bb ->
                bb.enabled = true
                if (bb.strengthSupported) {
                    bb.setStrength((config.bassBoost.coerceIn(0f, 1f) * 1000f).toInt().toShort())
                }
            }
            true
        }.getOrDefault(false)
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
    }
}
