package com.example.audio

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.example.data.model.AppSettings
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class UiSoundCue {
    TAP,
    TOGGLE_ON,
    TOGGLE_OFF,
    TICK
}

/**
 * Lightweight synthesized UI audio cue engine for FAZA Player.
 * Generates soft, subtle sonification cues scaled by the user's independent sound-effect
 * volume without altering the Android media volume stream, and automatically respects
 * Silent, Vibrate, and Do Not Disturb modes when enabled.
 */
object FazaUiSoundEngine {
    private const val SAMPLE_RATE = 24_000
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "faza-ui-sound").apply { isDaemon = true }
    }

    @Volatile
    private var lastTickPlayedMs = 0L

    fun play(
        context: Context,
        settings: AppSettings,
        cue: UiSoundCue = UiSoundCue.TAP
    ) {
        play(
            context = context,
            enabled = settings.soundEffectsEnabled,
            muteInSilentOrDnd = settings.muteSoundEffectsInSilentOrDnd,
            volume = settings.soundEffectsVolume,
            cue = cue
        )
    }

    fun play(
        context: Context,
        enabled: Boolean,
        muteInSilentOrDnd: Boolean,
        volume: Float,
        cue: UiSoundCue = UiSoundCue.TAP
    ) {
        if (!enabled) return
        val clampedVolume = volume.coerceIn(0f, 1f)
        if (clampedVolume <= 0.005f) return

        // Throttle rapid slider ticks so scrubbing feels crisp and never queues latency
        if (cue == UiSoundCue.TICK) {
            val now = System.currentTimeMillis()
            if (now - lastTickPlayedMs < 48L) return
            lastTickPlayedMs = now
        }

        val appCtx = context.applicationContext
        if (muteInSilentOrDnd && isDeviceMutedOrDnd(appCtx)) {
            return
        }

        executor.execute {
            runCatching {
                val samples = synthesizeCue(cue, clampedVolume)
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(samples.size * 2)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                try {
                    track.write(samples, 0, samples.size)
                    track.play()
                    val durationMs = ((samples.size * 1000L) / SAMPLE_RATE) + 18L
                    Thread.sleep(durationMs)
                    track.stop()
                } finally {
                    track.release()
                }
            }
        }
    }

    fun isDeviceMutedOrDnd(context: Context): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (ringerMode == AudioManager.RINGER_MODE_SILENT || ringerMode == AudioManager.RINGER_MODE_VIBRATE) {
            return true
        }
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val filter = notificationManager?.currentInterruptionFilter
            ?: NotificationManager.INTERRUPTION_FILTER_ALL
        return filter == NotificationManager.INTERRUPTION_FILTER_NONE ||
            filter == NotificationManager.INTERRUPTION_FILTER_PRIORITY ||
            filter == NotificationManager.INTERRUPTION_FILTER_ALARMS
    }

    private fun synthesizeCue(cue: UiSoundCue, volume: Float): ShortArray {
        // Perceptual loudness curve kept gentle for subtle UI cues
        val gain = (volume * volume * 0.42f).coerceIn(0f, 0.45f)
        val durationSec = when (cue) {
            UiSoundCue.TAP -> 0.032
            UiSoundCue.TOGGLE_ON -> 0.055
            UiSoundCue.TOGGLE_OFF -> 0.044
            UiSoundCue.TICK -> 0.018
        }
        val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(120)
        val buffer = ShortArray(count)
        var phase = 0.0
        var harmonicPhase = 0.0

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val attack = (progress / 0.08).coerceAtMost(1.0)
            val decay = exp(-progress * when (cue) {
                UiSoundCue.TICK -> 6.5
                UiSoundCue.TAP -> 5.8
                else -> 4.6
            })
            val env = attack * decay

            val freq = when (cue) {
                UiSoundCue.TAP -> 660.0 + 240.0 * progress
                UiSoundCue.TOGGLE_ON -> if (progress < 0.45) 587.3 else 880.0
                UiSoundCue.TOGGLE_OFF -> 680.0 - 250.0 * progress
                UiSoundCue.TICK -> 940.0 - 180.0 * progress
            }
            phase += 2.0 * PI * freq / SAMPLE_RATE
            harmonicPhase += 2.0 * PI * (freq * 2.0) / SAMPLE_RATE

            val wave = (sin(phase) * 0.82 + sin(harmonicPhase) * 0.18) * env * gain
            buffer[i] = (wave * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }
}
