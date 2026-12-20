package com.example.music

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import com.example.data.local.SettingsDataStore
import com.example.data.model.BreakSettings
import com.example.data.model.BreakTriggerMode
import com.example.util.BreakTimerCommandType
import com.example.util.BreakTimerNotificationManager
import com.example.util.BreakTimerSource
import com.example.widget.LocalMusicWidgetProvider
import com.example.widget.MusicWidgetSnapshot
import com.example.widget.MusicWidgetStateStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Independent Media3 foreground service dedicated to Local Music playback.
 * Provides background audio playback, notification controls, lock-screen media controls,
 * and a dual-deck equal-power crossfade engine for seamless track-to-track transitions.
 */
@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var primaryPlayer: ExoPlayer? = null
    private var crossfadeDeckPlayer: ExoPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var attachedAudioSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var settingsStore: SettingsDataStore? = null
    private val musicAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()
    private var primaryHandlesAudioFocus: Boolean = true
    private var currentMusicSettings: MusicPlayerSettings = MusicPlayerSettings()
    private var currentBreakSettings: BreakSettings = BreakSettings()
    private var crossfadeDurationMs: Long = 0L
    private var monitorJob: Job? = null
    private var activeFadeJob: Job? = null
    private var resumeFadeJob: Job? = null
    private var breakMonitorJob: Job? = null
    private var breakAutoResumeJob: Job? = null
    private var accumulatedMusicPlaySec: Int = 0
    private var musicBreakCycleCount: Int = 0
    private var musicSnoozeIntervalSec: Int = 0
    private var isPausedForBreak: Boolean = false

    private var preCuedMediaId: String? = null
    private var preCuedFadeStartPosMs: Long = -1L
    private var isCrossfading: Boolean = false
    private var ignoreNextDiscontinuity: Boolean = false

    private val primaryListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying && isCrossfading) {
                cancelActiveCrossfade(restorePrimaryVolume = true)
            }
            if (!isPlaying) {
                resumeFadeJob?.cancel()
                resumeFadeJob = null
                monitorJob?.cancel()
                monitorJob = null
                breakMonitorJob?.cancel()
                breakMonitorJob = null
                persistLastAudioProgress()
            } else {
                if (isPausedForBreak) {
                    isPausedForBreak = false
                    breakAutoResumeJob?.cancel()
                    breakAutoResumeJob = null
                    BreakTimerNotificationManager.cancelBreakNotification(applicationContext)
                }
                if (currentMusicSettings.fadeOnPausePlay && !isCrossfading) {
                    runGentleResumeFadeIn()
                }
                if (crossfadeDurationMs > 0L && currentMusicSettings.continueAudioPlaying) {
                    ensureMonitorRunning()
                }
                ensureBreakMonitorRunning()
            }
            syncWidgetState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            persistLastAudioProgress()
            syncWidgetState()
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            syncWidgetState()
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            attachAudioEffects(audioSessionId)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            if (ignoreNextDiscontinuity) {
                ignoreNextDiscontinuity = false
                return
            }
            if (reason == Player.DISCONTINUITY_REASON_SEEK ||
                reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT ||
                reason == Player.DISCONTINUITY_REASON_SKIP
            ) {
                resetPreCue()
                if (isCrossfading) {
                    cancelActiveCrossfade(restorePrimaryVolume = true)
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                resetPreCue()
                if (isCrossfading) {
                    cancelActiveCrossfade(restorePrimaryVolume = true)
                }
                if (playbackState == Player.STATE_ENDED) {
                    persistLastAudioProgress(clearIfEnded = true)
                }
            }
            syncWidgetState()
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        activeInstance = this

        val primary = buildAudioExoPlayer(musicAudioAttributes, handleAudioFocus = true).also {
            it.addListener(primaryListener)
        }
        primaryHandlesAudioFocus = true
        // Secondary crossfade deck never requests/steals audio focus from primaryPlayer
        val deck = buildAudioExoPlayer(musicAudioAttributes, handleAudioFocus = false)

        primaryPlayer = primary
        crossfadeDeckPlayer = deck

        val openMusicIntent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_OPEN_LOCAL_MUSIC
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_CODE_OPEN_MUSIC,
            openMusicIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, primary)
            .setId(SESSION_ID)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()

        // Observe all persisted music player settings & recurring break timer settings live from DataStore
        val store = SettingsDataStore(applicationContext)
        settingsStore = store
        serviceScope.launch {
            store.musicSettingsFlow.collect { music ->
                applyMusicSettings(music)
            }
        }
        serviceScope.launch {
            store.settingsFlow
                .map { it.breakSettings }
                .distinctUntilChanged()
                .collect { breakCfg ->
                    currentBreakSettings = breakCfg
                    if (!breakCfg.enabled ||
                        !breakCfg.applyToMusicPlayback ||
                        breakCfg.triggerMode != BreakTriggerMode.RECURRING_INTERVAL
                    ) {
                        breakMonitorJob?.cancel()
                        breakMonitorJob = null
                        accumulatedMusicPlaySec = 0
                        musicSnoozeIntervalSec = 0
                    } else if (primaryPlayer?.isPlaying == true) {
                        ensureBreakMonitorRunning()
                    }
                }
        }
    }

    private fun ensureBreakMonitorRunning() {
        val cfg = currentBreakSettings
        if (!cfg.enabled ||
            !cfg.applyToMusicPlayback ||
            cfg.triggerMode != BreakTriggerMode.RECURRING_INTERVAL
        ) {
            return
        }
        if (breakMonitorJob?.isActive == true) return
        breakMonitorJob = serviceScope.launch {
            while (primaryPlayer?.isPlaying == true) {
                delay(1_000L)
                val latest = currentBreakSettings
                if (!latest.enabled ||
                    !latest.applyToMusicPlayback ||
                    latest.triggerMode != BreakTriggerMode.RECURRING_INTERVAL
                ) {
                    accumulatedMusicPlaySec = 0
                    break
                }
                if (primaryPlayer?.isPlaying != true) break
                accumulatedMusicPlaySec += 1
                val targetSec = if (musicSnoozeIntervalSec > 0) {
                    musicSnoozeIntervalSec
                } else {
                    latest.recurringIntervalMinutes.coerceIn(1, 180) * 60
                }
                if (accumulatedMusicPlaySec >= targetSec) {
                    triggerMusicBreak(latest)
                    break
                }
            }
        }
    }

    private fun triggerMusicBreak(breakSettings: BreakSettings) {
        val player = primaryPlayer ?: return
        accumulatedMusicPlaySec = 0
        musicSnoozeIntervalSec = 0
        musicBreakCycleCount += 1
        isPausedForBreak = true

        val currentTitle = player.currentMediaItem?.mediaMetadata?.title?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: getString(R.string.music_local_title)

        player.pause()
        syncWidgetState()

        BreakTimerNotificationManager.showBreakPausedNotification(
            context = applicationContext,
            mediaTitle = currentTitle,
            source = BreakTimerSource.MUSIC,
            breakSettings = breakSettings,
            breakCycleCount = musicBreakCycleCount
        )

        breakAutoResumeJob?.cancel()
        if (breakSettings.autoResumeAfterBreak) {
            val pauseSeconds = breakSettings.durationSeconds.coerceIn(3, 120)
            breakAutoResumeJob = serviceScope.launch {
                delay(pauseSeconds * 1_000L)
                if (isPausedForBreak) {
                    isPausedForBreak = false
                    BreakTimerNotificationManager.cancelBreakNotification(applicationContext)
                    primaryPlayer?.play()
                }
            }
        }
    }

    private fun applyBreakCommand(commandType: BreakTimerCommandType) {
        val player = primaryPlayer ?: return
        breakAutoResumeJob?.cancel()
        breakAutoResumeJob = null
        isPausedForBreak = false
        accumulatedMusicPlaySec = 0
        if (commandType == BreakTimerCommandType.SNOOZE_5_MIN) {
            musicSnoozeIntervalSec = 5 * 60
        } else {
            musicSnoozeIntervalSec = 0
        }
        BreakTimerNotificationManager.cancelBreakNotification(applicationContext)
        if (player.mediaItemCount > 0) {
            player.play()
        }
        syncWidgetState()
    }

    @OptIn(UnstableApi::class)
    private fun applyMusicSettings(music: MusicPlayerSettings) {
        currentMusicSettings = music

        val primary = primaryPlayer
        val deck = crossfadeDeckPlayer

        // 0. Optional Continue Audio Playing & Continue Audio During Call
        primary?.pauseAtEndOfMediaItems = !music.continueAudioPlaying
        val desiredHandleFocus = !music.continueAudioDuringCall
        if (primary != null && desiredHandleFocus != primaryHandlesAudioFocus) {
            primaryHandlesAudioFocus = desiredHandleFocus
            primary.setAudioAttributes(musicAudioAttributes, desiredHandleFocus)
        }

        // 1. Crossfade duration (active only when Continue Audio Playing is enabled)
        val newMs = if (music.continueAudioPlaying) {
            music.crossfadeSeconds.coerceIn(0, 12) * 1000L
        } else {
            0L
        }
        if (newMs != crossfadeDurationMs) {
            crossfadeDurationMs = newMs
            resetPreCue()
            if (newMs <= 0L) {
                monitorJob?.cancel()
                monitorJob = null
                cancelActiveCrossfade(restorePrimaryVolume = true)
            } else {
                ensureMonitorRunning()
            }
        }

        // 2. Skip Silence
        primary?.skipSilenceEnabled = music.skipSilenceEnabled
        deck?.skipSilenceEnabled = music.skipSilenceEnabled

        // 3. Playback Speed
        val speed = music.playbackSpeed.coerceIn(0.5f, 5.0f)
        val params = PlaybackParameters(speed)
        primary?.playbackParameters = params
        deck?.playbackParameters = params

        // 4. Pause on Headset / Bluetooth Disconnect (Audio Becoming Noisy)
        primary?.setHandleAudioBecomingNoisy(music.pauseOnHeadsetDisconnect)

        // 5. Equalizer & Bass Boost
        val sessionId = primary?.audioSessionId ?: C.AUDIO_SESSION_ID_UNSET
        if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId > 0) {
            if (attachedAudioSessionId != sessionId) {
                attachAudioEffects(sessionId)
            } else {
                applyAudioEffectParameters(music)
            }
        }
    }

    private fun attachAudioEffects(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return
        if (attachedAudioSessionId == audioSessionId && equalizer != null) {
            applyAudioEffectParameters(currentMusicSettings)
            return
        }
        releaseAudioEffects()
        attachedAudioSessionId = audioSessionId
        runCatching {
            equalizer = Equalizer(0, audioSessionId)
        }
        runCatching {
            bassBoost = BassBoost(0, audioSessionId)
        }
        applyAudioEffectParameters(currentMusicSettings)
    }

    private fun applyAudioEffectParameters(music: MusicPlayerSettings) {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = music.equalizerEnabled
                if (music.equalizerEnabled) {
                    val bands = eq.numberOfBands.toInt()
                    val levelRange = eq.bandLevelRange
                    val minMb = levelRange[0].toInt()
                    val maxMb = levelRange[1].toInt()
                    val activeDb = music.activeEqBandsDb
                    for (bandIdx in 0 until bands) {
                        val gainDb = if (bands <= 1) {
                            activeDb.firstOrNull() ?: 0f
                        } else {
                            val pos = (bandIdx.toFloat() / (bands - 1).toFloat()) * activeDb.lastIndex
                            val low = pos.toInt().coerceIn(0, activeDb.lastIndex)
                            val high = (low + 1).coerceIn(0, activeDb.lastIndex)
                            val frac = pos - low
                            activeDb[low] + (activeDb[high] - activeDb[low]) * frac
                        }
                        val targetMb = (gainDb * 100f).toInt().coerceIn(minMb, maxMb)
                        eq.setBandLevel(bandIdx.toShort(), targetMb.toShort())
                    }
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                val strength = (music.bassBoostPercent.coerceIn(0, 100) * 10).toShort()
                bb.enabled = strength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(strength)
                }
            }
        }
    }

    private fun releaseAudioEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        attachedAudioSessionId = C.AUDIO_SESSION_ID_UNSET
    }

    private fun runGentleResumeFadeIn() {
        val primary = primaryPlayer ?: return
        resumeFadeJob?.cancel()
        resumeFadeJob = serviceScope.launch {
            val steps = 8
            val stepDelayMs = 26L
            try {
                for (i in 1..steps) {
                    if (isCrossfading || !primary.isPlaying) return@launch
                    val vol = (i.toFloat() / steps.toFloat()).coerceIn(0.15f, 1f)
                    primary.volume = vol
                    delay(stepDelayMs)
                }
            } finally {
                if (!isCrossfading) {
                    primary.volume = 1f
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun buildAudioExoPlayer(
        audioAttributes: AudioAttributes,
        handleAudioFocus: Boolean
    ): ExoPlayer {
        val renderersFactory = DefaultRenderersFactory(this).apply {
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            setEnableDecoderFallback(true)
        }
        return ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, handleAudioFocus)
            .setHandleAudioBecomingNoisy(handleAudioFocus)
            .build()
    }

    private fun ensureMonitorRunning() {
        if (crossfadeDurationMs <= 0L || primaryPlayer?.isPlaying != true) return
        if (monitorJob?.isActive == true) return
        monitorJob = serviceScope.launch {
            while (crossfadeDurationMs > 0L && primaryPlayer?.isPlaying == true) {
                delay(MONITOR_POLL_MS)
                val primary = primaryPlayer ?: break
                val deck = crossfadeDeckPlayer ?: break
                if (isCrossfading || !primary.isPlaying) continue

                val duration = primary.duration
                if (duration <= 0L || duration == C.TIME_UNSET) continue

                // Use effective fade capped at 40% of track length so short tracks remain musical
                val effectiveFadeMs = minOf(crossfadeDurationMs, (duration * 0.40f).toLong())
                if (effectiveFadeMs < MIN_EFFECTIVE_FADE_MS) continue

                val currentIndex = primary.currentMediaItemIndex
                val nextIndex = resolveNextTrackIndex(primary, currentIndex)
                if (nextIndex == C.INDEX_UNSET) continue

                val position = primary.currentPosition.coerceAtLeast(0L)
                val remainingMs = duration - position
                val currentItem = primary.currentMediaItem ?: continue
                val currentKey = "${currentItem.mediaId}_$currentIndex"

                // 1. Pre-cue outgoing track on crossfadeDeckPlayer ~2.5s before crossfade window
                val preCueWindowMs = effectiveFadeMs + PRE_CUE_LEAD_MS
                if (remainingMs in (effectiveFadeMs + 120L)..preCueWindowMs && preCuedMediaId != currentKey) {
                    val targetCuePos = (duration - effectiveFadeMs).coerceAtLeast(0L)
                    preCuedMediaId = currentKey
                    preCuedFadeStartPosMs = targetCuePos
                    deck.stop()
                    deck.setMediaItem(currentItem)
                    deck.seekTo(targetCuePos)
                    deck.volume = 1f
                    deck.playWhenReady = false
                    deck.prepare()
                }

                // 2. Enter crossfade window: hand outgoing tail to deck and fade-in incoming track on primary
                if (remainingMs in 200L..effectiveFadeMs) {
                    val actualFadeMs = remainingMs.coerceIn(300L, effectiveFadeMs)
                    val deckReadyForOutgoing = preCuedMediaId == currentKey &&
                        (deck.playbackState == Player.STATE_READY || deck.playbackState == Player.STATE_BUFFERING)

                    if (deckReadyForOutgoing) {
                        // Sync deck tightly to current outgoing position if slightly drifted
                        if (kotlin.math.abs(deck.currentPosition - position) > 180L) {
                            deck.seekTo(position)
                        }
                        startDualDeckCrossfade(
                            primary = primary,
                            deck = deck,
                            nextIndex = nextIndex,
                            fadeDurationMs = actualFadeMs
                        )
                    } else {
                        // Fallback if user scrubbed directly into the final seconds without pre-cue
                        startSingleDeckGentleFadeIn(
                            primary = primary,
                            nextIndex = nextIndex,
                            fadeDurationMs = minOf(actualFadeMs, 1_500L)
                        )
                    }
                }
            }
        }
    }

    private fun resolveNextTrackIndex(player: ExoPlayer, currentIndex: Int): Int {
        val timeline = player.currentTimeline
        if (timeline.isEmpty || currentIndex !in 0 until timeline.windowCount) return C.INDEX_UNSET
        return timeline.getNextWindowIndex(currentIndex, player.repeatMode, player.shuffleModeEnabled)
    }

    private fun startDualDeckCrossfade(
        primary: ExoPlayer,
        deck: ExoPlayer,
        nextIndex: Int,
        fadeDurationMs: Long
    ) {
        isCrossfading = true
        preCuedMediaId = null
        preCuedFadeStartPosMs = -1L

        // Outgoing track continues smoothly on deck while fading out
        deck.volume = 1f
        deck.play()

        // Incoming track starts at 0ms on primary (updating MediaSession/Notification immediately)
        primary.volume = 0f
        ignoreNextDiscontinuity = true
        primary.seekTo(nextIndex, 0L)
        primary.play()

        activeFadeJob?.cancel()
        activeFadeJob = serviceScope.launch {
            val startTime = System.currentTimeMillis()
            try {
                while (true) {
                    val elapsed = System.currentTimeMillis() - startTime
                    val progress = (elapsed.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)
                    // Equal-power crossfade curve prevents volume dip in the middle of the blend
                    val angle = progress * (PI / 2.0)
                    val outVol = cos(angle).toFloat().coerceIn(0f, 1f)
                    val inVol = sin(angle).toFloat().coerceIn(0f, 1f)

                    deck.volume = outVol
                    primary.volume = inVol

                    if (progress >= 1f) break
                    delay(FADE_STEP_MS)
                }
            } finally {
                deck.stop()
                deck.clearMediaItems()
                deck.volume = 1f
                primary.volume = 1f
                isCrossfading = false
            }
        }
    }

    private fun startSingleDeckGentleFadeIn(
        primary: ExoPlayer,
        nextIndex: Int,
        fadeDurationMs: Long
    ) {
        isCrossfading = true
        primary.volume = 0f
        ignoreNextDiscontinuity = true
        primary.seekTo(nextIndex, 0L)
        primary.play()

        activeFadeJob?.cancel()
        activeFadeJob = serviceScope.launch {
            val startTime = System.currentTimeMillis()
            try {
                while (true) {
                    val elapsed = System.currentTimeMillis() - startTime
                    val progress = (elapsed.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)
                    primary.volume = sin(progress * (PI / 2.0)).toFloat().coerceIn(0f, 1f)
                    if (progress >= 1f) break
                    delay(FADE_STEP_MS)
                }
            } finally {
                primary.volume = 1f
                isCrossfading = false
            }
        }
    }

    private fun cancelActiveCrossfade(restorePrimaryVolume: Boolean) {
        activeFadeJob?.cancel()
        activeFadeJob = null
        isCrossfading = false
        crossfadeDeckPlayer?.let { deck ->
            deck.stop()
            deck.clearMediaItems()
            deck.volume = 1f
        }
        if (restorePrimaryVolume) {
            primaryPlayer?.volume = 1f
        }
    }

    private fun resetPreCue() {
        preCuedMediaId = null
        preCuedFadeStartPosMs = -1L
        if (!isCrossfading) {
            crossfadeDeckPlayer?.let { deck ->
                deck.stop()
                deck.clearMediaItems()
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    private fun syncWidgetState(forceStopped: Boolean = false) {
        val player = primaryPlayer
        val item = player?.currentMediaItem
        val meta = item?.mediaMetadata
        val hasTrack = item != null && !forceStopped
        val title = if (hasTrack) {
            meta?.title?.toString()?.takeIf { it.isNotBlank() }
                ?: getString(R.string.widget_music_default_title)
        } else {
            getString(R.string.widget_music_default_title)
        }
        val artist = if (hasTrack) {
            val artistPart = meta?.artist?.toString()?.takeIf { it.isNotBlank() }
            val albumPart = meta?.albumTitle?.toString()?.takeIf { it.isNotBlank() }
            when {
                artistPart != null && albumPart != null -> "$artistPart • $albumPart"
                artistPart != null -> artistPart
                albumPart != null -> albumPart
                else -> getString(R.string.music_local_title)
            }
        } else {
            getString(R.string.widget_music_default_subtitle)
        }
        val artworkUri = if (hasTrack) meta?.artworkUri?.toString() else null
        val isPlayingNow = hasTrack && (player?.isPlaying == true)

        MusicWidgetStateStore.save(
            applicationContext,
            MusicWidgetSnapshot(
                title = title,
                artist = artist,
                artworkUri = artworkUri,
                isPlaying = isPlayingNow,
                hasActiveTrack = hasTrack
            )
        )
        LocalMusicWidgetProvider.updateAllWidgets(applicationContext)
    }

    private fun extractCurrentTrackUriAndPosition(clearIfEnded: Boolean = false): Pair<String, Long>? {
        val player = primaryPlayer ?: return null
        val item = player.currentMediaItem ?: return null
        val uri = item.mediaMetadata.extras?.getString("uri_string")
            ?: item.localConfiguration?.uri?.toString()
            ?: return null
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration
        val safePos = if (clearIfEnded || (dur > 0L && dur != C.TIME_UNSET && pos >= dur - 2_000L)) {
            0L
        } else {
            pos
        }
        return uri to safePos
    }

    private fun persistLastAudioProgress(clearIfEnded: Boolean = false) {
        if (!currentMusicSettings.continueAudioPlaying) return
        val store = settingsStore ?: return
        val (uri, pos) = extractCurrentTrackUriAndPosition(clearIfEnded) ?: return
        serviceScope.launch(Dispatchers.IO) {
            runCatching { store.saveLastMusicPlayback(uri, pos) }
        }
    }

    override fun onDestroy() {
        val store = settingsStore
        val pendingSnapshot = if (currentMusicSettings.continueAudioPlaying) {
            extractCurrentTrackUriAndPosition()
        } else {
            null
        }
        if (store != null && pendingSnapshot != null) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { store.saveLastMusicPlayback(pendingSnapshot.first, pendingSnapshot.second) }
            }
        }
        syncWidgetState(forceStopped = true)
        if (activeInstance === this) {
            activeInstance = null
        }
        monitorJob?.cancel()
        resumeFadeJob?.cancel()
        breakMonitorJob?.cancel()
        breakAutoResumeJob?.cancel()
        BreakTimerNotificationManager.cancelBreakNotification(applicationContext)
        cancelActiveCrossfade(restorePrimaryVolume = false)
        releaseAudioEffects()
        serviceScope.cancel()
        primaryPlayer?.removeListener(primaryListener)
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        primaryPlayer = null
        crossfadeDeckPlayer?.release()
        crossfadeDeckPlayer = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var activeInstance: MusicPlaybackService? = null

        const val ACTION_OPEN_LOCAL_MUSIC = "com.example.action.OPEN_LOCAL_MUSIC"
        private const val SESSION_ID = "faza_local_music_session"
        private const val REQUEST_CODE_OPEN_MUSIC = 4021
        private const val MONITOR_POLL_MS = 80L
        private const val FADE_STEP_MS = 30L
        private const val PRE_CUE_LEAD_MS = 2_600L
        private const val MIN_EFFECTIVE_FADE_MS = 800L

        fun handleWidgetAction(context: Context, action: String): Boolean {
            val service = activeInstance ?: return false
            val player = service.primaryPlayer ?: return false
            if (player.mediaItemCount == 0) return false

            when (action) {
                LocalMusicWidgetProvider.ACTION_WIDGET_PLAY_PAUSE -> {
                    if (player.isPlaying) {
                        player.pause()
                    } else {
                        if (player.playbackState == Player.STATE_ENDED) {
                            player.seekTo(0L)
                        }
                        player.play()
                    }
                }
                LocalMusicWidgetProvider.ACTION_WIDGET_NEXT -> {
                    if (player.hasNextMediaItem()) {
                        player.seekToNextMediaItem()
                    } else if (player.mediaItemCount > 0) {
                        player.seekTo(0, 0L)
                    }
                    player.play()
                }
                LocalMusicWidgetProvider.ACTION_WIDGET_PREVIOUS -> {
                    if (player.currentPosition > 3_500L) {
                        player.seekTo(0L)
                    } else if (player.hasPreviousMediaItem()) {
                        player.seekToPreviousMediaItem()
                    } else {
                        player.seekTo(0L)
                    }
                    player.play()
                }
                else -> return false
            }
            service.syncWidgetState()
            return true
        }

        fun handleBreakCommand(commandType: BreakTimerCommandType): Boolean {
            val service = activeInstance ?: return false
            service.serviceScope.launch {
                service.applyBreakCommand(commandType)
            }
            return true
        }
    }
}
