package com.example.music.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.pow

/**
 * Lightweight ExoPlayer AudioProcessor that applies real-time stereo Balance (Left / Right)
 * and Preamp attenuation (or gain fallback when LoudnessEnhancer is unavailable).
 * Applies identically to both Offline local files and Online streams.
 */
@UnstableApi
class FazaStereoBalanceAudioProcessor : BaseAudioProcessor() {

    @Volatile
    private var enabled: Boolean = false

    @Volatile
    private var balance: Float = 0f // -1f (Left) .. 0f (Center) .. +1f (Right)

    @Volatile
    private var preampDb: Float = 0f // -12f .. +12f

    @Volatile
    private var useHardwareLoudnessForBoost: Boolean = false

    fun updateParams(
        enabled: Boolean,
        balance: Float,
        preampDb: Float,
        hardwareLoudnessHandlesBoost: Boolean
    ) {
        this.enabled = enabled
        this.balance = balance.coerceIn(-1f, 1f)
        this.preampDb = preampDb.coerceIn(-12f, 12f)
        this.useHardwareLoudnessForBoost = hardwareLoudnessHandlesBoost
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT &&
            inputAudioFormat.channelCount == 2
        ) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val isEffectActive = enabled && (
            kotlin.math.abs(balance) > 0.005f ||
                preampDb < -0.05f ||
                (preampDb > 0.05f && !useHardwareLoudnessForBoost)
            )

        if (!isEffectActive) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        val leftBalanceGain = if (balance > 0f) (1f - balance).coerceIn(0f, 1f) else 1f
        val rightBalanceGain = if (balance < 0f) (1f + balance).coerceIn(0f, 1f) else 1f
        val effectivePreampDb = when {
            preampDb < 0f -> preampDb
            !useHardwareLoudnessForBoost -> preampDb
            else -> 0f
        }
        val preampGain = 10.0.pow(effectivePreampDb / 20.0).toFloat()

        val totalLeftGain = leftBalanceGain * preampGain
        val totalRightGain = rightBalanceGain * preampGain

        var pos = inputBuffer.position()
        val limit = inputBuffer.limit()
        while (pos + 3 < limit) {
            val leftSample = inputBuffer.getShort(pos).toFloat()
            val rightSample = inputBuffer.getShort(pos + 2).toFloat()
            val outLeft = (leftSample * totalLeftGain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            val outRight = (rightSample * totalRightGain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            outputBuffer.putShort(outLeft.toShort())
            outputBuffer.putShort(outRight.toShort())
            pos += 4
        }
        // Copy any trailing bytes safely if buffer isn't frame-aligned
        if (pos < limit) {
            inputBuffer.position(pos)
            outputBuffer.put(inputBuffer)
        } else {
            inputBuffer.position(limit)
        }
        outputBuffer.flip()
    }
}
