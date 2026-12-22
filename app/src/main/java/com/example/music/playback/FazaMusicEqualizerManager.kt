package com.example.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.example.music.model.AudioEffectsSupport
import com.example.music.model.EQ_BAND_FREQUENCIES_HZ
import com.example.music.model.EQ_MAX_DB
import com.example.music.model.EQ_MIN_DB
import com.example.music.model.MusicEqPreset
import com.example.music.model.MusicEqualizerBandInfo
import com.example.music.model.MusicSettings
import kotlin.math.abs
import kotlin.math.ln

/**
 * Manages native Android AudioFX (Equalizer, BassBoost, Virtualizer, LoudnessEnhancer)
 * bound to ExoPlayer's active audio session ID.
 * Maps our 10-band UI curve (31 Hz – 16 kHz, -12 dB to +12 dB) accurately onto whatever
 * hardware band count the device provides.
 */
@Suppress("DEPRECATION")
class FazaMusicEqualizerManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = 0

    var support: AudioEffectsSupport = AudioEffectsSupport()
        private set

    val isSupported: Boolean
        get() = support.equalizerSupported

    fun attachToSession(audioSessionId: Int): Boolean {
        if (audioSessionId <= 0) return false
        if (attachedSessionId == audioSessionId &&
            (equalizer != null || bassBoost != null || virtualizer != null || loudnessEnhancer != null)
        ) {
            return support.equalizerSupported
        }
        release()
        attachedSessionId = audioSessionId

        var eqOk = false
        var hwBands = 0
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            hwBands = eq.numberOfBands.toInt()
            eqOk = hwBands > 0
        }

        var bassOk = false
        runCatching {
            val bb = BassBoost(0, audioSessionId)
            bassBoost = bb
            bassOk = bb.strengthSupported
        }

        var virtOk = false
        runCatching {
            val v = Virtualizer(0, audioSessionId)
            virtualizer = v
            virtOk = v.strengthSupported
        }

        var loudOk = false
        runCatching {
            val le = LoudnessEnhancer(audioSessionId)
            loudnessEnhancer = le
            loudOk = true
        }

        support = AudioEffectsSupport(
            equalizerSupported = eqOk,
            bassBoostSupported = bassOk,
            virtualizerSupported = virtOk,
            loudnessSupported = loudOk,
            hardwareBandCount = hwBands,
            balanceSupported = true
        )
        return eqOk
    }

    fun applySettings(settings: MusicSettings) {
        val enabled = settings.eqEnabled
        val tenBandLevelsMb = resolveTenBandLevelsMb(settings.eqPreset, settings.eqBandLevels)

        // 1. Native Equalizer (10-band -> hardware bands via log-frequency interpolation)
        equalizer?.let { eq ->
            runCatching {
                eq.enabled = enabled
                if (enabled) {
                    val range = eq.bandLevelRange
                    val minMb = range.getOrElse(0) { -1500 }.toInt()
                    val maxMb = range.getOrElse(1) { 1500 }.toInt()
                    val hwCount = eq.numberOfBands.toInt()
                    for (i in 0 until hwCount) {
                        val band = i.toShort()
                        val hwFreqHz = (eq.getCenterFreq(band) / 1000).coerceAtLeast(20)
                        val mappedMb = interpolateLevelForFrequency(hwFreqHz, tenBandLevelsMb)
                        eq.setBandLevel(band, mappedMb.coerceIn(minMb, maxMb).toShort())
                    }
                }
            }
        }

        // 2. Native BassBoost
        bassBoost?.let { bb ->
            runCatching {
                bb.enabled = enabled && settings.eqBassBoostStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(settings.eqBassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        // 3. Native Virtualizer / 3D Surround
        virtualizer?.let { v ->
            runCatching {
                v.enabled = enabled && settings.eqVirtualizerStrength > 0
                if (v.strengthSupported) {
                    v.setStrength(settings.eqVirtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        // 4. Native LoudnessEnhancer (positive preamp gain in mB)
        loudnessEnhancer?.let { le ->
            runCatching {
                val boostMb = if (enabled && settings.eqPreampDb > 0f) {
                    (settings.eqPreampDb * 100f).toInt().coerceIn(0, 1200)
                } else 0
                le.enabled = boostMb > 0
                le.setTargetGain(boostMb)
            }
        }
    }

    /**
     * Backwards-compatible overload for callers passing individual fields.
     */
    fun applySettings(enabled: Boolean, preset: MusicEqPreset, customLevels: List<Int>) {
        applySettings(
            MusicSettings(
                eqEnabled = enabled,
                eqPreset = preset,
                eqBandLevels = customLevels
            )
        )
    }

    fun getBands(settings: MusicSettings? = null): List<MusicEqualizerBandInfo> {
        val levelsMb = if (settings != null) {
            resolveTenBandLevelsMb(settings.eqPreset, settings.eqBandLevels)
        } else {
            List(EQ_BAND_FREQUENCIES_HZ.size) { 0 }
        }
        return EQ_BAND_FREQUENCIES_HZ.mapIndexed { idx, hz ->
            MusicEqualizerBandInfo(
                index = idx,
                centerFreqHz = hz,
                levelMb = levelsMb.getOrElse(idx) { 0 },
                minLevelMb = EQ_MIN_DB * 100,
                maxLevelMb = EQ_MAX_DB * 100
            )
        }
    }

    private fun resolveTenBandLevelsMb(preset: MusicEqPreset, customLevels: List<Int>): List<Int> {
        val minMb = EQ_MIN_DB * 100
        val maxMb = EQ_MAX_DB * 100
        return if (preset == MusicEqPreset.CUSTOM) {
            List(EQ_BAND_FREQUENCIES_HZ.size) { idx ->
                customLevels.getOrElse(idx) { 0 }.coerceIn(minMb, maxMb)
            }
        } else {
            List(EQ_BAND_FREQUENCIES_HZ.size) { idx ->
                (preset.dbValues.getOrElse(idx) { 0 } * 100).coerceIn(minMb, maxMb)
            }
        }
    }

    private fun interpolateLevelForFrequency(targetHz: Int, tenBandLevelsMb: List<Int>): Int {
        val logTarget = ln(targetHz.toDouble())
        var nearestLow = 0
        var nearestHigh = EQ_BAND_FREQUENCIES_HZ.lastIndex
        for (i in EQ_BAND_FREQUENCIES_HZ.indices) {
            val f = EQ_BAND_FREQUENCIES_HZ[i]
            if (f <= targetHz) nearestLow = i
            if (f >= targetHz) {
                nearestHigh = i
                break
            }
        }
        if (nearestLow == nearestHigh) {
            return tenBandLevelsMb.getOrElse(nearestLow) { 0 }
        }
        val lowLog = ln(EQ_BAND_FREQUENCIES_HZ[nearestLow].toDouble())
        val highLog = ln(EQ_BAND_FREQUENCIES_HZ[nearestHigh].toDouble())
        val span = (highLog - lowLog).takeIf { abs(it) > 1e-6 } ?: return tenBandLevelsMb[nearestLow]
        val t = ((logTarget - lowLog) / span).coerceIn(0.0, 1.0)
        val v0 = tenBandLevelsMb[nearestLow]
        val v1 = tenBandLevelsMb[nearestHigh]
        return (v0 + (v1 - v0) * t).toInt()
    }

    fun release() {
        runCatching {
            equalizer?.enabled = false
            equalizer?.release()
        }
        runCatching {
            bassBoost?.enabled = false
            bassBoost?.release()
        }
        runCatching {
            virtualizer?.enabled = false
            virtualizer?.release()
        }
        runCatching {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        attachedSessionId = 0
        support = AudioEffectsSupport()
    }
}
