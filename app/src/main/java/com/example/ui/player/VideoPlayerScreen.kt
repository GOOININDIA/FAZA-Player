package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.OrientationEventListener
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionDisabled
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BreakSettings
import com.example.data.model.BreakTriggerMode
import com.example.data.model.CustomAudioCodecProfile
import com.example.data.model.CustomVideoCodecProfile
import com.example.data.model.DecoderMode
import com.example.data.model.HwSettings
import com.example.data.model.OverlayElementConfig
import com.example.data.model.PlayerUiSettings
import com.example.data.model.ResizeModeOption
import com.example.data.model.SubtitleStylePreset
import com.example.data.model.VideoEqPreset
import com.example.data.model.VideoEqualizerSettings
import com.example.data.model.VideoItem
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.AutoFitText
import com.example.ui.components.BreakTimerWordLoader
import com.example.ui.components.ChannelWatermarkLayout
import com.example.ui.components.buildChannelNameTextStyle
import com.example.ui.components.formatDuration
import com.example.ui.components.formatRunningTime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NowPlayingGreenDeep
import com.example.ui.theme.NowPlayingGreenHighlight
import com.example.ui.theme.NowPlayingGreenPrimary
import com.example.ui.theme.NowPlayingPauseRedDeep
import com.example.ui.theme.NowPlayingPauseRedHighlight
import com.example.ui.theme.NowPlayingPauseRedPrimary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.util.AndroidCompatHelper
import com.example.util.BreakTimerCommandBus
import com.example.util.BreakTimerCommandType
import com.example.util.BreakTimerNotificationManager
import com.example.util.BreakTimerSource
import com.example.viewmodel.PlaybackSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class ActivePlayerGesture {
    NONE,
    HORIZONTAL_SEEK,
    BRIGHTNESS,
    VOLUME,
    PINCH_ZOOM,
    SPEED_BOOST,
    SPEED_SWIPE,
    IGNORED
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    session: PlaybackSession,
    playerUi: PlayerUiSettings,
    breakSettings: BreakSettings,
    hwSettings: HwSettings,
    onRecordProgress: (VideoItem, Long, Long) -> Unit,
    onSelectSubtitleStyle: (SubtitleStylePreset) -> Unit,
    onClose: () -> Unit,
    isMiniPlayer: Boolean = false,
    onSetMiniPlayer: (Boolean) -> Unit = {},
    gestureTutorialCompleted: Boolean = true,
    onCompleteGestureTutorial: () -> Unit = {},
    videoEqualizer: VideoEqualizerSettings = VideoEqualizerSettings(),
    onUpdateVideoEqualizer: (VideoEqualizerSettings) -> Unit = {},
    continueVideoPlaying: Boolean = true,
    continueVideoDuringCall: Boolean = false,
    onAddPlayTime: (Long) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val latestIsMiniPlayer by rememberUpdatedState(isMiniPlayer)
    val latestOnRecordProgress by rememberUpdatedState(onRecordProgress)
    val latestOnAddPlayTime by rememberUpdatedState(onAddPlayTime)
    val latestContinueVideoDuringCall by rememberUpdatedState(continueVideoDuringCall)
    var pendingPlayTimeMs by remember(session) { mutableLongStateOf(0L) }
    var lastPlayTimeSampleElapsedMs by remember(session) { mutableLongStateOf(0L) }

    fun samplePlayTimeDelta(stillPlaying: Boolean) {
        val nowElapsed = SystemClock.elapsedRealtime()
        val prev = lastPlayTimeSampleElapsedMs
        if (prev > 0L) {
            val delta = (nowElapsed - prev).coerceIn(0L, 5_000L)
            if (delta > 0L) {
                pendingPlayTimeMs += delta
            }
        }
        lastPlayTimeSampleElapsedMs = if (stillPlaying) nowElapsed else 0L
    }

    fun flushPendingPlayTime(stillPlaying: Boolean) {
        samplePlayTimeDelta(stillPlaying)
        val toFlush = pendingPlayTimeMs
        if (toFlush > 0L) {
            pendingPlayTimeMs = 0L
            latestOnAddPlayTime(toFlush)
        }
    }
    val videoAudioAttributes = remember {
        AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
    }

    var currentIndex by remember(session) {
        mutableIntStateOf(session.startIndex.coerceIn(0, (session.playlist.size - 1).coerceAtLeast(0)))
    }
    val currentVideo = session.playlist.getOrNull(currentIndex)
    val nextVideo = session.playlist.getOrNull(currentIndex + 1)

    var isPlaying by remember(session) { mutableStateOf(true) }
    var playWhenReady by remember(session) { mutableStateOf(true) }
    var isBuffering by remember(session) { mutableStateOf(false) }
    var currentPositionMs by remember(session) { mutableLongStateOf(session.resumePositionMs) }
    var bufferedPositionMs by remember(session) { mutableLongStateOf(0L) }
    var durationMs by remember(session) { mutableLongStateOf(currentVideo?.durationMs ?: 0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var showSpeedOverlay by remember { mutableStateOf(false) }
    var extraVolumeEnabled by remember { mutableStateOf(playerUi.extraVolumeEnabled) }
    var extraVolumePercent by remember {
        mutableIntStateOf(
            if (playerUi.extraVolumeEnabled) playerUi.extraVolumePercent.coerceIn(100, 200) else 100
        )
    }
    var showExtraVolumeOverlay by remember { mutableStateOf(false) }
    LaunchedEffect(playerUi.extraVolumeEnabled, playerUi.extraVolumePercent) {
        extraVolumeEnabled = playerUi.extraVolumeEnabled
        extraVolumePercent = if (playerUi.extraVolumeEnabled) {
            playerUi.extraVolumePercent.coerceIn(100, 200)
        } else {
            100
        }
        if (!playerUi.extraVolumeEnabled) {
            showExtraVolumeOverlay = false
        }
    }
    var activeTrackOverlayTab by remember { mutableStateOf<TrackOverlayTab?>(null) }
    var showEqualizerOverlay by remember { mutableStateOf(false) }
    var activeEqSettings by remember { mutableStateOf(videoEqualizer) }
    LaunchedEffect(videoEqualizer) {
        activeEqSettings = videoEqualizer
    }
    var showGestureTutorial by remember { mutableStateOf(false) }
    var tutorialAutoTriggered by remember { mutableStateOf(false) }
    var wasPlayingBeforeTutorial by remember { mutableStateOf(false) }
    var subtitlesEnabled by remember(session) { mutableStateOf(false) }
    var selectedSubtitleStyle by remember(playerUi.subtitleStyle) { mutableStateOf(playerUi.subtitleStyle) }
    var subtitleTracks by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var activeSubtitleCues by remember { mutableStateOf<List<Cue>>(emptyList()) }
    var audioTracks by remember { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var hasVideoTrack by remember(session) { mutableStateOf<Boolean?>(null) }
    val isVideoPlayback = hasVideoTrack ?: !(currentVideo?.mimeType?.startsWith("audio/", ignoreCase = true) == true)
    val startOverLabel = stringResource(R.string.player_quick_restart_feedback)
    var showQuickRestartPrompt by remember(session, currentIndex) { mutableStateOf(true) }
    var quickRestartRemainingSec by remember(session, currentIndex) { mutableIntStateOf(5) }
    LaunchedEffect(session, currentIndex, showQuickRestartPrompt) {
        if (!showQuickRestartPrompt) return@LaunchedEffect
        for (sec in 5 downTo 1) {
            quickRestartRemainingSec = sec
            delay(1_000L)
        }
        showQuickRestartPrompt = false
    }
    val customSubtitlesByVideoId = remember(session) {
        mutableMapOf<String, MutableList<MediaItem.SubtitleConfiguration>>()
    }
    var activeResizeMode by remember(playerUi.resizeMode) { mutableStateOf(playerUi.resizeMode) }
    var videoAspectRatio by remember(session) {
        val initialRatio = session.playlist
            .getOrNull(session.startIndex.coerceIn(0, (session.playlist.size - 1).coerceAtLeast(0)))
            ?.takeIf { it.width > 0 && it.height > 0 }
            ?.let { it.width.toFloat() / it.height.toFloat() }
        mutableStateOf(initialRatio)
    }
    var controlsVisible by remember { mutableStateOf(true) }
    var overlaysHiddenByTap by remember { mutableStateOf(false) }
    var controlsAutoHideResetToken by remember { mutableIntStateOf(0) }
    var topBarOptionsExpanded by remember { mutableStateOf(false) }
    var controlsLocked by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var playerErrorMessage by remember { mutableStateOf<String?>(null) }

    // Playing UI gesture & feedback state
    var gestureFeedback by remember { mutableStateOf<PlayerGestureFeedback?>(null) }
    var gestureFeedbackToken by remember { mutableIntStateOf(0) }
    var videoZoom by remember { mutableStateOf(VideoZoomTransform.IDENTITY) }
    var isPinchZooming by remember { mutableStateOf(false) }
    val latestVideoZoom by rememberUpdatedState(videoZoom)
    var isSpeedBoostActive by remember { mutableStateOf(false) }
    var isHorizontalScrubbing by remember { mutableStateOf(false) }
    var isGestureInProgress by remember { mutableStateOf(false) }
    var lastDoubleTapTimeMs by remember { mutableLongStateOf(0L) }
    var lastDoubleTapWasForward by remember { mutableStateOf(true) }
    var lastDoubleTapAccumSeconds by remember { mutableIntStateOf(0) }
    val latestPlayerUi by rememberUpdatedState(playerUi)
    val latestControlsLocked by rememberUpdatedState(controlsLocked)
    val latestPlaybackSpeed by rememberUpdatedState(playbackSpeed)

    // Automatic Break Timer state (supports Recurring Interval + Single-Shot Percentage / Custom Timestamp)
    val triggeredBreakVideoIds = remember(session) { mutableSetOf<String>() }
    var isBreakActive by remember { mutableStateOf(false) }
    val latestIsBreakActive by rememberUpdatedState(isBreakActive)
    var isLandscapeMode by remember { mutableStateOf(false) }
    val latestIsLandscape by rememberUpdatedState(isLandscapeMode)
    var breakCountdownSeconds by remember { mutableIntStateOf(breakSettings.durationSeconds) }
    var breakPausedTimestampMs by remember { mutableLongStateOf(0L) }
    var lastPolledPositionMs by remember { mutableLongStateOf(session.resumePositionMs) }
    var accumulatedWatchMs by remember(session) { mutableLongStateOf(0L) }
    var breakCycleCount by remember(session) { mutableIntStateOf(0) }
    var snoozeNextBreakIntervalMs by remember(session) { mutableLongStateOf(0L) }

    // Build ExoPlayer honoring HW Settings
    val exoPlayer = remember(session, hwSettings) {
        val renderersFactory = DefaultRenderersFactory(context).apply {
            setEnableDecoderFallback(hwSettings.enableDecoderFallback)
            val extensionMode = if (hwSettings.customCodecEnabled) {
                when (hwSettings.customAudioCodecProfile) {
                    CustomAudioCodecProfile.FFMPEG_PREFER -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                    CustomAudioCodecProfile.SYSTEM_MEDIACODEC -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
                    CustomAudioCodecProfile.DEFAULT,
                    CustomAudioCodecProfile.CUSTOM_CODEC_NAME -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                }
            } else {
                when (hwSettings.decoderMode) {
                    DecoderMode.SOFTWARE -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                    DecoderMode.AUTO, DecoderMode.HARDWARE -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                }
            }
            setExtensionRendererMode(extensionMode)
            val customSelector = MediaCodecSelector { mimeType, requiresSecure, requiresTunneling ->
                val all = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, requiresSecure, requiresTunneling)
                val isVideoMime = mimeType.startsWith("video/", ignoreCase = true)
                val isAudioMime = mimeType.startsWith("audio/", ignoreCase = true)

                if (hwSettings.customCodecEnabled && isVideoMime) {
                    when (hwSettings.customVideoCodecProfile) {
                        CustomVideoCodecProfile.CUSTOM_CODEC_NAME -> {
                            val target = hwSettings.customVideoDecoderName.trim()
                            if (target.isNotEmpty()) {
                                val matched = all.filter {
                                    it.name.equals(target, ignoreCase = true) ||
                                        it.name.contains(target, ignoreCase = true)
                                }
                                if (matched.isNotEmpty()) {
                                    if (hwSettings.enableDecoderFallback) matched + all.filterNot { it in matched }
                                    else matched
                                } else all
                            } else all
                        }
                        CustomVideoCodecProfile.HARDWARE_FIRST -> {
                            val hwOnly = all.filter { it.hardwareAccelerated }
                            if (hwOnly.isNotEmpty() || !hwSettings.enableDecoderFallback) hwOnly else all
                        }
                        CustomVideoCodecProfile.SOFTWARE_COMPAT -> {
                            val swOnly = all.filter { it.softwareOnly || !it.hardwareAccelerated }
                            if (swOnly.isNotEmpty() || !hwSettings.enableDecoderFallback) swOnly else all
                        }
                        CustomVideoCodecProfile.DEFAULT -> all
                    }
                } else if (hwSettings.customCodecEnabled && isAudioMime &&
                    hwSettings.customAudioCodecProfile == CustomAudioCodecProfile.CUSTOM_CODEC_NAME
                ) {
                    val target = hwSettings.customAudioDecoderName.trim()
                    if (target.isNotEmpty()) {
                        val matched = all.filter {
                            it.name.equals(target, ignoreCase = true) ||
                                it.name.contains(target, ignoreCase = true)
                        }
                        if (matched.isNotEmpty()) {
                            if (hwSettings.enableDecoderFallback) matched + all.filterNot { it in matched }
                            else matched
                        } else all
                    } else all
                } else {
                    when (hwSettings.decoderMode) {
                        DecoderMode.AUTO -> all
                        DecoderMode.HARDWARE -> {
                            val hwOnly = all.filter { it.hardwareAccelerated }
                            if (hwOnly.isNotEmpty() || !hwSettings.enableDecoderFallback) hwOnly else all
                        }
                        DecoderMode.SOFTWARE -> {
                            val swOnly = all.filter { it.softwareOnly || !it.hardwareAccelerated }
                            if (swOnly.isNotEmpty() || !hwSettings.enableDecoderFallback) swOnly else all
                        }
                    }
                }
            }
            setMediaCodecSelector(customSelector)
        }

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setTunnelingEnabled(hwSettings.tunneledPlayback)
                    .setAllowAudioMixedMimeTypeAdaptiveness(true)
                    .setAllowAudioMixedSampleRateAdaptiveness(true)
                    .setAllowAudioMixedChannelCountAdaptiveness(true)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            )
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // minBufferMs
                50_000, // maxBufferMs
                1_500,  // bufferForPlaybackMs
                2_500   // bufferForPlaybackAfterRebufferMs
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(videoAudioAttributes, !continueVideoDuringCall)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                val items = session.playlist.map { video ->
                    MediaItem.Builder()
                        .setMediaId(video.id)
                        .setUri(Uri.parse(video.uriString))
                        .build()
                }
                setMediaItems(items, session.startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)), session.resumePositionMs)
                if (!hwSettings.matchFrameRate) {
                    videoChangeFrameRateStrategy = C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
                }
                pauseAtEndOfMediaItems = !continueVideoPlaying
                prepare()
                playWhenReady = true
            }
    }

    LaunchedEffect(exoPlayer, continueVideoPlaying) {
        exoPlayer.pauseAtEndOfMediaItems = !continueVideoPlaying
    }

    LaunchedEffect(exoPlayer, continueVideoDuringCall) {
        exoPlayer.setAudioAttributes(videoAudioAttributes, !continueVideoDuringCall)
    }

    // Optional Extra Volume software amplifier (LoudnessEnhancer attached to ExoPlayer audioSessionId)
    var audioSessionId by remember(exoPlayer) { mutableIntStateOf(exoPlayer.audioSessionId) }
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }
    val latestExtraVolumeEnabled by rememberUpdatedState(extraVolumeEnabled)
    val latestExtraVolumePercent by rememberUpdatedState(extraVolumePercent)

    DisposableEffect(audioSessionId) {
        val enhancer = if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId > 0) {
            runCatching { LoudnessEnhancer(audioSessionId) }.getOrNull()
        } else {
            null
        }
        loudnessEnhancer = enhancer
        onDispose {
            runCatching {
                enhancer?.enabled = false
                enhancer?.release()
            }
            if (loudnessEnhancer === enhancer) {
                loudnessEnhancer = null
            }
        }
    }

    LaunchedEffect(loudnessEnhancer, extraVolumeEnabled, extraVolumePercent, isMuted) {
        val enhancer = loudnessEnhancer ?: return@LaunchedEffect
        val shouldBoost = extraVolumeEnabled && extraVolumePercent > 100 && !isMuted
        val gainMillibels = if (shouldBoost) {
            ((extraVolumePercent - 100).coerceIn(0, 100) * 15)
        } else {
            0
        }
        runCatching {
            enhancer.setTargetGain(gainMillibels)
            enhancer.enabled = shouldBoost
        }
    }

    // Real Android 5-Band Hardware Equalizer + BassBoost attached to ExoPlayer audioSessionId
    var videoEqualizerFx by remember { mutableStateOf<Equalizer?>(null) }
    var videoBassBoostFx by remember { mutableStateOf<BassBoost?>(null) }

    DisposableEffect(audioSessionId) {
        val validSession = audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId > 0
        val eq = if (validSession) runCatching { Equalizer(0, audioSessionId) }.getOrNull() else null
        val bb = if (validSession) runCatching { BassBoost(0, audioSessionId) }.getOrNull() else null
        videoEqualizerFx = eq
        videoBassBoostFx = bb
        onDispose {
            runCatching {
                eq?.enabled = false
                eq?.release()
            }
            runCatching {
                bb?.enabled = false
                bb?.release()
            }
            if (videoEqualizerFx === eq) videoEqualizerFx = null
            if (videoBassBoostFx === bb) videoBassBoostFx = null
        }
    }

    LaunchedEffect(videoEqualizerFx, videoBassBoostFx, activeEqSettings, isMuted) {
        val shouldApply = activeEqSettings.enabled && !isMuted
        runCatching {
            videoEqualizerFx?.let { eq ->
                eq.enabled = shouldApply
                if (shouldApply) {
                    val bands = eq.numberOfBands.toInt()
                    val levelRange = eq.bandLevelRange
                    val minMb = levelRange[0].toInt()
                    val maxMb = levelRange[1].toInt()
                    val activeDb = activeEqSettings.activeBandsDb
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
            videoBassBoostFx?.let { bb ->
                val strength = if (shouldApply) {
                    (activeEqSettings.bassBoostPercent.coerceIn(0, 100) * 10).toShort()
                } else {
                    0.toShort()
                }
                bb.enabled = strength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(strength)
                }
            }
        }
    }

    // Zero-permission SAF picker for custom external subtitle files (.srt, .vtt, .ass, .ssa, .ttml)
    val customSubtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val activeIdx = currentIndex
        val activeVideo = session.playlist.getOrNull(activeIdx)
        if (uri != null && activeVideo != null) {
            coroutineScope.launch {
                val prepared = withContext(Dispatchers.IO) {
                    val fileName = resolveSubtitleDisplayName(context, uri)
                    val mimeType = inferSubtitleMimeType(fileName, context.contentResolver.getType(uri))
                    val cachedFile = copySubtitleToCache(context, uri, fileName)
                    if (cachedFile != null) Triple(fileName, mimeType, cachedFile) else null
                } ?: return@launch

                val (fileName, mimeType, cachedFile) = prepared
                if (currentIndex != activeIdx) return@launch

                val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(cachedFile))
                    .setMimeType(mimeType)
                    .setLabel(fileName.substringBeforeLast('.').ifBlank { fileName })
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()

                val list = customSubtitlesByVideoId.getOrPut(activeVideo.id) { mutableListOf() }
                list.add(subConfig)

                val resumePos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val wasPlaying = exoPlayer.isPlaying
                val updatedItem = MediaItem.Builder()
                    .setMediaId(activeVideo.id)
                    .setUri(Uri.parse(activeVideo.uriString))
                    .setSubtitleConfigurations(list.toList())
                    .build()

                exoPlayer.replaceMediaItem(activeIdx, updatedItem)
                exoPlayer.seekTo(activeIdx, resumePos)
                exoPlayer.setPlaybackSpeed(playbackSpeed)
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .build()
                subtitlesEnabled = true
                exoPlayer.playWhenReady = wasPlaying

                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = "Subtitle Added",
                    icon = Icons.Rounded.ClosedCaption
                )
                gestureFeedbackToken++
            }
        }
    }

    val autoRotateActive = playerUi.autoRotateEnabled
    var manualOrientationOverride by remember { mutableStateOf<Int?>(null) }
    var lastAppliedOrientation by remember {
        mutableIntStateOf(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
    }

    // Keep screen on, handle Android 9–17 display cutouts, and use true edge-to-edge immersive fullscreen across Android 7–17.
    // When minimized into the floating corner mini-player, restore normal system bars and orientation so folder browsing feels native.
    DisposableEffect(activity, isMiniPlayer) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val previousCutoutMode = if (!isMiniPlayer) {
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
            }
            val cutoutMode = AndroidCompatHelper.applyImmersiveCutoutMode(window)
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            cutoutMode
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            manualOrientationOverride = null
            lastAppliedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            runCatching {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            null
        }

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (previousCutoutMode != null) {
                AndroidCompatHelper.restoreCutoutMode(window, previousCutoutMode)
            }
            controller?.show(WindowInsetsCompat.Type.systemBars())
            manualOrientationOverride = null
            lastAppliedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            runCatching {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Device-position auto-rotate in Playing UI using hardware orientation sensor with dead-zone bands & debounce.
    // When Auto-Rotate is turned OFF (or controls are locked), strictly lock the Activity orientation so
    // Android's system auto-rotate cannot rotate the video when tilting the phone, while still allowing
    // explicit manual Portrait/Landscape rotation taps.
    DisposableEffect(activity, context, isMiniPlayer, controlsLocked, autoRotateActive) {
        if (activity == null || isMiniPlayer) {
            onDispose {}
        } else if (controlsLocked || !autoRotateActive) {
            val currentRequested = lastAppliedOrientation
            val isAlreadyFixed = currentRequested == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT ||
                currentRequested == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE ||
                currentRequested == ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE ||
                currentRequested == ActivityInfo.SCREEN_ORIENTATION_LOCKED
            if (!isAlreadyFixed) {
                lastAppliedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
                runCatching {
                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
                }
            }
            onDispose {}
        } else {
            var candidateOrientation: Int? = null
            var candidateSinceMs = 0L

            val orientationListener = object : OrientationEventListener(
                context,
                SensorManager.SENSOR_DELAY_NORMAL
            ) {
                override fun onOrientationChanged(orientation: Int) {
                    if (orientation == ORIENTATION_UNKNOWN) return

                    val detected = when (orientation) {
                        in 0..30, in 330..359 -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        in 240..300 -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        in 60..120 -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                        else -> null // dead-zone / upside-down: hold current orientation
                    } ?: return

                    val now = SystemClock.elapsedRealtime()
                    if (candidateOrientation != detected) {
                        candidateOrientation = detected
                        candidateSinceMs = now
                        return
                    }
                    if (now - candidateSinceMs < 320L) return

                    val overrideTarget = manualOrientationOverride
                    if (overrideTarget != null) {
                        val samePosture = isLandscapeOrientation(overrideTarget) == isLandscapeOrientation(detected)
                        if (!samePosture) return
                        // User tilted device into the manually selected orientation; resume seamless auto-rotate.
                        manualOrientationOverride = null
                    }

                    if (lastAppliedOrientation != detected) {
                        lastAppliedOrientation = detected
                        runCatching {
                            activity.requestedOrientation = detected
                        }
                    }
                }
            }

            runCatching {
                if (orientationListener.canDetectOrientation()) {
                    orientationListener.enable()
                }
            }

            onDispose {
                runCatching { orientationListener.disable() }
            }
        }
    }

    // Android 17 Background Audio Hardening & Android 7+ split-screen lifecycle compliance:
    // Pause playback cleanly when the app is no longer visible (ON_STOP) so audio never leaks in background,
    // and re-enforce fullscreen immersive mode on resume when not in floating mini-player mode.
    DisposableEffect(lifecycleOwner, exoPlayer, activity) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val window = activity?.window
                    if (window != null && !latestIsMiniPlayer) {
                        WindowCompat.setDecorFitsSystemWindows(window, false)
                        val controller = WindowCompat.getInsetsController(window, window.decorView)
                        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    val keepPlayingForCall = latestContinueVideoDuringCall && isCallAudioModeActive(audioManager)
                    if (exoPlayer.isPlaying && !keepPlayingForCall) {
                        exoPlayer.pause()
                    }
                    flushPendingPlayTime(stillPlaying = exoPlayer.isPlaying)
                    val active = session.playlist.getOrNull(currentIndex)
                    if (active != null) {
                        latestOnRecordProgress(active, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(active.durationMs))
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Release ExoPlayer & persist playback progress on exit
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    samplePlayTimeDelta(stillPlaying = true)
                } else {
                    flushPendingPlayTime(stillPlaying = false)
                }
            }

            override fun onPlayWhenReadyChanged(isReadyToPlay: Boolean, reason: Int) {
                playWhenReady = isReadyToPlay
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                val dur = exoPlayer.duration
                if (dur > 0L && dur != C.TIME_UNSET) {
                    durationMs = dur
                }
                if (playbackState == Player.STATE_READY) {
                    playerErrorMessage = null
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                flushPendingPlayTime(stillPlaying = exoPlayer.isPlaying)
                val prevVideo = session.playlist.getOrNull(currentIndex)
                if (prevVideo != null) {
                    latestOnRecordProgress(prevVideo, lastPolledPositionMs, durationMs)
                }
                val newIdx = exoPlayer.currentMediaItemIndex
                if (newIdx in session.playlist.indices) {
                    currentIndex = newIdx
                    currentPositionMs = 0L
                    lastPolledPositionMs = 0L
                    durationMs = session.playlist[newIdx].durationMs
                    val nextMeta = session.playlist[newIdx]
                    if (nextMeta.width > 0 && nextMeta.height > 0) {
                        videoAspectRatio = nextMeta.width.toFloat() / nextMeta.height.toFloat()
                    }
                    hasVideoTrack = null
                    activeSubtitleCues = emptyList()
                    playerErrorMessage = null
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
                    if (ratio.isFinite() && ratio > 0.05f) {
                        videoAspectRatio = ratio
                    }
                }
            }

            override fun onCues(cueGroup: CueGroup) {
                activeSubtitleCues = cueGroup.cues
            }

            override fun onTracksChanged(tracks: Tracks) {
                subtitleTracks = extractTracks(tracks, C.TRACK_TYPE_TEXT)
                audioTracks = extractTracks(tracks, C.TRACK_TYPE_AUDIO)
                if (!tracks.isEmpty) {
                    hasVideoTrack = tracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && it.length > 0 }
                }
                subtitlesEnabled = !exoPlayer.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
                if (!subtitlesEnabled) {
                    activeSubtitleCues = emptyList()
                }
            }

            override fun onAudioSessionIdChanged(sessionId: Int) {
                audioSessionId = sessionId
            }

            override fun onPlayerError(error: PlaybackException) {
                playerErrorMessage = error.localizedMessage
                    ?: "This video format or codec could not be decoded. Try switching to Software Decoding in HW Settings."
            }
        }
        exoPlayer.addListener(listener)
        audioSessionId = exoPlayer.audioSessionId
        val currentSize = exoPlayer.videoSize
        if (currentSize.width > 0 && currentSize.height > 0) {
            val ratio = (currentSize.width.toFloat() * currentSize.pixelWidthHeightRatio) / currentSize.height.toFloat()
            if (ratio.isFinite() && ratio > 0.05f) {
                videoAspectRatio = ratio
            }
        }
        val initialTracks = exoPlayer.currentTracks
        subtitleTracks = extractTracks(initialTracks, C.TRACK_TYPE_TEXT)
        audioTracks = extractTracks(initialTracks, C.TRACK_TYPE_AUDIO)
        if (!initialTracks.isEmpty) {
            hasVideoTrack = initialTracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && it.length > 0 }
        }

        onDispose {
            runCatching { flushPendingPlayTime(stillPlaying = false) }
            runCatching {
                val active = session.playlist.getOrNull(currentIndex)
                if (active != null) {
                    latestOnRecordProgress(
                        active,
                        exoPlayer.currentPosition.coerceAtLeast(0L),
                        exoPlayer.duration.coerceAtLeast(active.durationMs)
                    )
                }
            }
            runCatching { BreakTimerNotificationManager.cancelBreakNotification(context) }
            runCatching { exoPlayer.removeListener(listener) }
            runCatching { exoPlayer.release() }
        }
    }

    // Listen to interactive notification actions (Resume Now / Snooze +5m)
    LaunchedEffect(exoPlayer) {
        BreakTimerCommandBus.commands.collect { command ->
            if (command.source == BreakTimerSource.VIDEO) {
                when (command.type) {
                    BreakTimerCommandType.RESUME_NOW -> {
                        if (isBreakActive) {
                            isBreakActive = false
                            accumulatedWatchMs = 0L
                            exoPlayer.seekTo(breakPausedTimestampMs.coerceAtLeast(exoPlayer.currentPosition))
                            exoPlayer.play()
                        }
                    }
                    BreakTimerCommandType.SNOOZE_5_MIN -> {
                        isBreakActive = false
                        accumulatedWatchMs = 0L
                        snoozeNextBreakIntervalMs = 5L * 60_000L
                        exoPlayer.seekTo(breakPausedTimestampMs.coerceAtLeast(exoPlayer.currentPosition))
                        exoPlayer.play()
                    }
                }
            }
        }
    }

    // Smooth adaptive playback position polling + Recurring / Single-Shot Automatic Break Timer engine
    LaunchedEffect(exoPlayer, breakSettings, currentIndex, isBreakActive) {
        while (true) {
            val playingNow = runCatching { exoPlayer.isPlaying }.getOrDefault(false)
            val pollStepMs = when {
                !playingNow -> 800L
                controlsVisible -> 250L
                latestIsLandscape && latestPlayerUi.runningTime.enabled && !overlaysHiddenByTap -> 500L
                else -> 1_000L
            }
            delay(pollStepMs)
            if (!isBreakActive && !isHorizontalScrubbing) {
                val pos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(lastPolledPositionMs)
                val buffered = runCatching { exoPlayer.bufferedPosition.coerceAtLeast(pos) }.getOrDefault(pos)
                val dur = runCatching { exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET } }.getOrNull()
                    ?: currentVideo?.durationMs ?: 0L
                val previousPos = lastPolledPositionMs
                if (currentPositionMs != pos) currentPositionMs = pos
                if (abs(bufferedPositionMs - buffered) >= 500L) bufferedPositionMs = buffered
                if (dur > 0L && durationMs != dur) durationMs = dur

                val videoId = currentVideo?.id
                val isActuallyPlaying = runCatching { exoPlayer.isPlaying }.getOrDefault(false)
                if (isActuallyPlaying) {
                    samplePlayTimeDelta(stillPlaying = true)
                    if (pendingPlayTimeMs >= 5_000L) {
                        flushPendingPlayTime(stillPlaying = true)
                    }
                } else if (lastPlayTimeSampleElapsedMs > 0L || pendingPlayTimeMs > 0L) {
                    flushPendingPlayTime(stillPlaying = false)
                }
                if (videoId != null && isActuallyPlaying && breakSettings.enabled && latestIsLandscape) {
                    if (breakSettings.triggerMode == BreakTriggerMode.RECURRING_INTERVAL) {
                        accumulatedWatchMs += pollStepMs
                        val targetIntervalMs = if (snoozeNextBreakIntervalMs > 0L) {
                            snoozeNextBreakIntervalMs
                        } else {
                            breakSettings.recurringIntervalMs
                        }
                        if (accumulatedWatchMs >= targetIntervalMs) {
                            accumulatedWatchMs = 0L
                            snoozeNextBreakIntervalMs = 0L
                            breakCycleCount += 1
                            breakPausedTimestampMs = pos
                            breakCountdownSeconds = breakSettings.durationSeconds.coerceIn(3, 120)
                            exoPlayer.pause()
                            showSpeedOverlay = false
                            showExtraVolumeOverlay = false
                            activeTrackOverlayTab = null
                            showEqualizerOverlay = false
                            isBreakActive = true
                            BreakTimerNotificationManager.showBreakPausedNotification(
                                context = context,
                                mediaTitle = currentVideo?.displayName ?: context.getString(R.string.app_name),
                                source = BreakTimerSource.VIDEO,
                                breakSettings = breakSettings,
                                breakCycleCount = breakCycleCount
                            )
                        }
                    } else if (!latestIsMiniPlayer &&
                        videoId !in triggeredBreakVideoIds &&
                        dur > 15_000L
                    ) {
                        val breakTargetMs = breakSettings.computeBreakTriggerMs(dur)
                        if (breakTargetMs != null &&
                            previousPos < breakTargetMs &&
                            pos >= breakTargetMs &&
                            (pos - previousPos) <= 3_500L
                        ) {
                            triggeredBreakVideoIds.add(videoId)
                            breakCycleCount += 1
                            breakPausedTimestampMs = pos
                            breakCountdownSeconds = breakSettings.durationSeconds.coerceIn(3, 120)
                            exoPlayer.pause()
                            showSpeedOverlay = false
                            showExtraVolumeOverlay = false
                            activeTrackOverlayTab = null
                            showEqualizerOverlay = false
                            isBreakActive = true
                            BreakTimerNotificationManager.showBreakPausedNotification(
                                context = context,
                                mediaTitle = currentVideo?.displayName ?: context.getString(R.string.app_name),
                                source = BreakTimerSource.VIDEO,
                                breakSettings = breakSettings,
                                breakCycleCount = breakCycleCount
                            )
                        }
                    }
                }
                lastPolledPositionMs = pos
            }
        }
    }

    // Countdown coroutine when Break Screen is active (only auto-resumes when autoResumeAfterBreak is enabled)
    LaunchedEffect(isBreakActive, breakSettings.autoResumeAfterBreak) {
        if (isBreakActive && breakSettings.autoResumeAfterBreak) {
            while (breakCountdownSeconds > 0 && isBreakActive) {
                delay(1_000L)
                if (isBreakActive) {
                    breakCountdownSeconds -= 1
                }
            }
            if (isBreakActive) {
                isBreakActive = false
                BreakTimerNotificationManager.cancelBreakNotification(context)
                exoPlayer.seekTo(breakPausedTimestampMs)
                exoPlayer.play()
            }
        }
    }

    // Auto-hide HUD controls
    LaunchedEffect(
        controlsVisible,
        controlsAutoHideResetToken,
        topBarOptionsExpanded,
        isPlaying,
        controlsLocked,
        showSpeedOverlay,
        showExtraVolumeOverlay,
        activeTrackOverlayTab,
        showEqualizerOverlay,
        isHorizontalScrubbing,
        isGestureInProgress,
        activeResizeMode,
        playerUi.autoHideControlsSeconds
    ) {
        if (controlsVisible &&
            isPlaying &&
            !controlsLocked &&
            !isBreakActive &&
            !showSpeedOverlay &&
            !showExtraVolumeOverlay &&
            activeTrackOverlayTab == null &&
            !showEqualizerOverlay &&
            !isHorizontalScrubbing &&
            !isGestureInProgress
        ) {
            delay(playerUi.autoHideControlsSeconds.coerceIn(2, 12) * 1000L)
            controlsVisible = false
        }
    }

    // Ensure landscape overlays are never stuck hidden when settings change or video switches
    LaunchedEffect(
        currentVideo?.id,
        playerUi.tapToHidePlayingUi,
        playerUi.tapToHideLandscapeOverlays
    ) {
        if (!playerUi.tapToHidePlayingUi || !playerUi.tapToHideLandscapeOverlays) {
            overlaysHiddenByTap = false
        }
    }

    // Safety reset if lock or break activates mid-speed-boost
    LaunchedEffect(controlsLocked, isBreakActive) {
        if ((controlsLocked || isBreakActive) && isSpeedBoostActive) {
            isSpeedBoostActive = false
            exoPlayer.setPlaybackSpeed(playbackSpeed)
        }
    }

    // Reset zoom & tap-hidden overlays cleanly when switching to another video
    LaunchedEffect(currentVideo?.id) {
        videoZoom = VideoZoomTransform.IDENTITY
        overlaysHiddenByTap = false
    }

    // Clear gesture HUD indicator smoothly after gesture ends
    LaunchedEffect(gestureFeedbackToken, isHorizontalScrubbing, isGestureInProgress) {
        if (gestureFeedback != null && !isHorizontalScrubbing && !isGestureInProgress) {
            val dismissDelayMs = if (gestureFeedback is PlayerGestureFeedback.VideoZoom) 1800L else 950L
            delay(dismissDelayMs)
            gestureFeedback = null
        }
    }

    // Auto-show interactive playback gesture onboarding once on first fullscreen playback
    LaunchedEffect(gestureTutorialCompleted, playerUi.gestureControlsEnabled, isMiniPlayer) {
        if (!gestureTutorialCompleted &&
            playerUi.gestureControlsEnabled &&
            !isMiniPlayer &&
            !tutorialAutoTriggered
        ) {
            tutorialAutoTriggered = true
            wasPlayingBeforeTutorial = exoPlayer.playWhenReady || exoPlayer.isPlaying
            if (exoPlayer.isPlaying) {
                exoPlayer.pause()
            } else {
                exoPlayer.playWhenReady = false
            }
            showGestureTutorial = true
        }
    }

    val openGestureTutorialManually: () -> Unit = {
        showSpeedOverlay = false
        showExtraVolumeOverlay = false
        activeTrackOverlayTab = null
        showEqualizerOverlay = false
        wasPlayingBeforeTutorial = exoPlayer.isPlaying || exoPlayer.playWhenReady
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            exoPlayer.playWhenReady = false
        }
        showGestureTutorial = true
    }

    val dismissGestureTutorial: () -> Unit = {
        showGestureTutorial = false
        onCompleteGestureTutorial()
        if (wasPlayingBeforeTutorial) {
            exoPlayer.play()
        }
    }

    BackHandler(enabled = !isMiniPlayer) {
        when {
            showGestureTutorial -> {
                dismissGestureTutorial()
            }
            showEqualizerOverlay -> {
                showEqualizerOverlay = false
            }
            activeTrackOverlayTab != null -> {
                activeTrackOverlayTab = null
            }
            showExtraVolumeOverlay -> {
                showExtraVolumeOverlay = false
            }
            showSpeedOverlay -> {
                showSpeedOverlay = false
            }
            isBreakActive -> {
                isBreakActive = false
                exoPlayer.seekTo(breakPausedTimestampMs)
                exoPlayer.play()
            }
            else -> {
                onClose()
            }
        }
    }

    if (isMiniPlayer) {
        FloatingVideoMiniPlayer(
            exoPlayer = exoPlayer,
            videoTitle = currentVideo?.displayName ?: stringResource(R.string.app_name),
            videoAspectRatio = videoAspectRatio,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            onTogglePlayPause = {
                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
            },
            onExpand = {
                controlsVisible = true
                onSetMiniPlayer(false)
            },
            onClose = onClose
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val containerWidthPx = constraints.maxWidth.coerceAtLeast(1)
        val containerHeightPx = constraints.maxHeight.coerceAtLeast(1)
        val metrics = remember(maxWidth, maxHeight) {
            computeAdaptivePlayerMetrics(maxWidth, maxHeight)
        }
        LaunchedEffect(metrics.isLandscape) {
            isLandscapeMode = metrics.isLandscape
            if (!metrics.isLandscape && isBreakActive) {
                isBreakActive = false
                accumulatedWatchMs = 0L
                BreakTimerNotificationManager.cancelBreakNotification(context)
                exoPlayer.seekTo(breakPausedTimestampMs)
                exoPlayer.play()
            }
        }
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val cutoutInsets = WindowInsets.displayCutout
        val systemBarInsets = WindowInsets.systemBars
        // True edge-to-edge 0dp bounds for Top-Left Now Playing, Top-Right FAZA Player Branding, and Bottom-Right Duration.
        // In fullscreen immersive mode systemBars insets are 0px so all three sit strictly flush (0dp) against screen edges;
        // in split-screen/windowed mode visible system bars are respected to avoid text clipping.
        val edgeBoundLeftPx = systemBarInsets.getLeft(density, layoutDirection)
        val edgeBoundTopPx = systemBarInsets.getTop(density)
        val edgeBoundRightPx = (containerWidthPx - systemBarInsets.getRight(density, layoutDirection))
            .coerceAtLeast(edgeBoundLeftPx + 1)
        val edgeBoundBottomPx = (containerHeightPx - systemBarInsets.getBottom(density))
            .coerceAtLeast(edgeBoundTopPx + 1)
        val edgeOverlayWidthDp = with(density) { (edgeBoundRightPx - edgeBoundLeftPx).toDp() }
        val effectiveNowPlayingMaxWidth = minOf(
            metrics.nowPlayingMaxWidth,
            (edgeOverlayWidthDp * 0.56f).coerceAtLeast(88.dp)
        )
        val effectiveChannelNameMaxWidth = minOf(
            metrics.channelNameMaxWidth,
            (edgeOverlayWidthDp * 0.36f).coerceAtLeast(64.dp)
        )

        val systemLeftPx = maxOf(
            cutoutInsets.getLeft(density, layoutDirection),
            systemBarInsets.getLeft(density, layoutDirection)
        )
        val systemRightPx = maxOf(
            cutoutInsets.getRight(density, layoutDirection),
            systemBarInsets.getRight(density, layoutDirection)
        )
        val systemTopPx = maxOf(
            cutoutInsets.getTop(density),
            systemBarInsets.getTop(density)
        )
        val systemBottomPx = maxOf(
            cutoutInsets.getBottom(density),
            systemBarInsets.getBottom(density)
        )
        val visibleVideoBounds = remember(containerWidthPx, containerHeightPx, videoAspectRatio, activeResizeMode) {
            computeVisibleVideoBounds(
                containerWidthPx = containerWidthPx,
                containerHeightPx = containerHeightPx,
                videoAspectRatio = videoAspectRatio,
                resizeMode = activeResizeMode
            )
        }
        val edgeMarginPx = with(density) { metrics.safeEdgeMarginDp.roundToPx() }
        val overlayBoundLeftPx = maxOf(visibleVideoBounds.left, systemLeftPx) + edgeMarginPx
        val overlayBoundTopPx = maxOf(visibleVideoBounds.top, systemTopPx) + edgeMarginPx
        val overlayBoundRightPx = (minOf(visibleVideoBounds.right, containerWidthPx - systemRightPx) - edgeMarginPx)
            .coerceAtLeast(overlayBoundLeftPx + 1)
        val overlayBoundBottomPx = (minOf(visibleVideoBounds.bottom, containerHeightPx - systemBottomPx) - edgeMarginPx)
            .coerceAtLeast(overlayBoundTopPx + 1)
        val usableOverlayWidthDp = with(density) { (overlayBoundRightPx - overlayBoundLeftPx).toDp() }
        val effectiveNextVideoMaxWidth = minOf(
            metrics.nextVideoMaxWidth,
            (usableOverlayWidthDp * 0.54f).coerceAtLeast(88.dp)
        )

        // Keep zoomed video clamped cleanly across orientation & multi-window viewport size changes
        LaunchedEffect(containerWidthPx, containerHeightPx) {
            if (videoZoom.isZoomed) {
                videoZoom = PlayerZoomController.clampToViewport(
                    current = videoZoom,
                    viewportWidth = containerWidthPx.toFloat(),
                    viewportHeight = containerHeightPx.toFloat()
                )
            }
        }

        val zoomAnimSpec = if (isPinchZooming) {
            snap<Float>()
        } else {
            tween(durationMillis = 220, easing = FastOutSlowInEasing)
        }
        val renderedZoomScale by animateFloatAsState(
            targetValue = videoZoom.scale,
            animationSpec = zoomAnimSpec,
            label = "video_zoom_scale"
        )
        val renderedZoomOffsetX by animateFloatAsState(
            targetValue = videoZoom.offsetX,
            animationSpec = zoomAnimSpec,
            label = "video_zoom_offset_x"
        )
        val renderedZoomOffsetY by animateFloatAsState(
            targetValue = videoZoom.offsetY,
            animationSpec = zoomAnimSpec,
            label = "video_zoom_offset_y"
        )

        // 1. Video Surface (TextureView-backed Media3 PlayerView for lag-free GPU pinch-to-zoom)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = renderedZoomScale
                        scaleY = renderedZoomScale
                        translationX = renderedZoomOffsetX
                        translationY = renderedZoomOffsetY
                    },
                factory = { ctx ->
                    (LayoutInflater.from(ctx).inflate(R.layout.faza_player_texture_view, null) as PlayerView).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.BLACK)
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                        useController = false
                        player = exoPlayer
                        resizeMode = activeResizeMode.toMedia3ResizeMode()
                        // Subtitles are rendered by our viewport-aligned SubtitleView below so ZOOM/FIT
                        // scaling, display cutouts, and bottom HUD controls never crop or overlap captions.
                        subtitleView?.visibility = View.GONE
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) view.player = exoPlayer
                    val targetResize = activeResizeMode.toMedia3ResizeMode()
                    if (view.resizeMode != targetResize) {
                        view.resizeMode = targetResize
                    }
                    if (view.subtitleView?.visibility != View.GONE) {
                        view.subtitleView?.visibility = View.GONE
                    }
                },
                onRelease = { view ->
                    view.player = null
                }
            )
        }

        // 1B. Viewport-Aligned Subtitle Layer (cutout-safe, dynamic clearance above bottom HUD controls)
        val systemBottomDp = with(density) { systemBottomPx.toDp() }
        val hudVisibleForSubtitles =
            controlsVisible &&
                !controlsLocked &&
                !isBreakActive &&
                !isMiniPlayer &&
                playerUi.showOnScreenControls
        val targetSubtitleBottomPadding = when {
            hudVisibleForSubtitles && metrics.isTablet -> 132.dp
            hudVisibleForSubtitles && metrics.isCompactHeight -> 104.dp
            hudVisibleForSubtitles -> 122.dp
            metrics.isLandscape -> maxOf(systemBottomDp + 14.dp, 20.dp)
            else -> maxOf(systemBottomDp + 22.dp, 28.dp)
        }
        val animatedSubtitleBottomPadding by animateDpAsState(
            targetValue = targetSubtitleBottomPadding,
            animationSpec = tween(durationMillis = 200),
            label = "subtitle_bottom_clearance"
        )
        val subtitleHorizontalPadding = when {
            metrics.isTablet -> 36.dp
            metrics.isLandscape -> 24.dp
            else -> 16.dp
        }
        val subtitleTextSizeSp = when {
            metrics.isTablet -> 22f
            metrics.isLandscape -> 19f
            else -> 17f
        }
        val shouldShowSubtitles = subtitlesEnabled && !isMiniPlayer && !isBreakActive
        val renderedCues = if (shouldShowSubtitles) activeSubtitleCues else emptyList()
        val lastAppliedSubtitleState = remember { arrayOfNulls<Any>(4) }

        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .padding(
                    start = subtitleHorizontalPadding,
                    end = subtitleHorizontalPadding,
                    top = 16.dp,
                    bottom = animatedSubtitleBottomPadding
                )
                .testTag("player_subtitle_viewport"),
            factory = { ctx ->
                SubtitleView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    applySubtitleStyle(this, selectedSubtitleStyle, subtitleTextSizeSp)
                    setCues(renderedCues)
                    visibility = if (shouldShowSubtitles) View.VISIBLE else View.GONE
                    lastAppliedSubtitleState[0] = selectedSubtitleStyle
                    lastAppliedSubtitleState[1] = subtitleTextSizeSp
                    lastAppliedSubtitleState[2] = renderedCues
                    lastAppliedSubtitleState[3] = shouldShowSubtitles
                }
            },
            update = { view ->
                if (lastAppliedSubtitleState[0] != selectedSubtitleStyle ||
                    lastAppliedSubtitleState[1] != subtitleTextSizeSp
                ) {
                    applySubtitleStyle(view, selectedSubtitleStyle, subtitleTextSizeSp)
                    lastAppliedSubtitleState[0] = selectedSubtitleStyle
                    lastAppliedSubtitleState[1] = subtitleTextSizeSp
                }
                if (lastAppliedSubtitleState[2] !== renderedCues) {
                    view.setCues(renderedCues)
                    lastAppliedSubtitleState[2] = renderedCues
                }
                if (lastAppliedSubtitleState[3] != shouldShowSubtitles) {
                    view.visibility = if (shouldShowSubtitles) View.VISIBLE else View.GONE
                    lastAppliedSubtitleState[3] = shouldShowSubtitles
                }
            }
        )

        // 2. Unified Single-Gesture Playing UI Layer
        // Strict one-gesture-at-a-time lock: once a gesture activates (Tap, Double-Tap, Hold-2x,
        // Horizontal Seek, Brightness, Volume, or Pinch-to-Zoom), no other gesture can trigger
        // or hijack the interaction until all fingers are lifted.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(exoPlayer) {
                    fun triggerDoubleTapSeek(isForward: Boolean) {
                        val now = System.currentTimeMillis()
                        val stacked = if (lastDoubleTapWasForward == isForward && (now - lastDoubleTapTimeMs) <= 850L) {
                            lastDoubleTapAccumSeconds + 10
                        } else {
                            10
                        }
                        lastDoubleTapWasForward = isForward
                        lastDoubleTapAccumSeconds = stacked
                        lastDoubleTapTimeMs = now

                        val target = if (isForward) {
                            (exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(0L))
                        } else {
                            (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                        }
                        exoPlayer.seekTo(target)
                        lastPolledPositionMs = target
                        currentPositionMs = target
                        gestureFeedback = PlayerGestureFeedback.DoubleTapSeek(
                            isForward = isForward,
                            totalDeltaSeconds = stacked
                        )
                        gestureFeedbackToken++
                    }

                    fun thirdZone(x: Float): Int {
                        val third = size.width / 3f
                        return when {
                            x < third -> 0
                            x > third * 2f -> 2
                            else -> 1
                        }
                    }

                    coroutineScope {
                        var pendingSingleTapJob: Job? = null
                        var lastSingleTapTimeMs = 0L
                        var lastSingleTapOffset = Offset.Zero

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = true)
                            val ui = latestPlayerUi
                            val locked = latestControlsLocked
                            val breakActive = latestIsBreakActive
                            val hasOpenOverlay = showEqualizerOverlay ||
                                activeTrackOverlayTab != null ||
                                showSpeedOverlay ||
                                showExtraVolumeOverlay
                            val canUsePlaybackGestures = !locked && ui.gestureControlsEnabled && !breakActive && !hasOpenOverlay

                            val primaryId = down.id
                            val startPos = down.position
                            val startX = down.position.x
                            val touchSlop = viewConfiguration.touchSlop
                            val longPressTimeoutMs = viewConfiguration.longPressTimeoutMillis
                            val doubleTapTimeoutMs = viewConfiguration.doubleTapTimeoutMillis.coerceIn(220L, 320L)
                            val doubleTapSlopPx = touchSlop * 4f

                            val startPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val initialSysVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol.toFloat()
                            var volFloat = if (latestExtraVolumeEnabled && latestExtraVolumePercent > 100 && initialSysVol >= 0.99f) {
                                (latestExtraVolumePercent / 100f).coerceIn(1f, 2f)
                            } else {
                                initialSysVol.coerceIn(0f, 1f)
                            }
                            var brightnessFloat = activity?.window?.attributes?.screenBrightness
                                ?.takeIf { it >= 0f }
                                ?: 0.5f

                            var lockedGesture = ActivePlayerGesture.NONE
                            var activePinchTransform = latestVideoZoom
                            var pendingSeekTargetMs: Long? = null
                            var sawMultiTouch = false
                            var lastPrimaryPos = startPos
                            var speedGestureBase = latestPlaybackSpeed
                            var speedGestureOriginPos = startPos
                            var activeGestureSpeed = latestPlaybackSpeed
                            var speedBoostWasSwiped = false

                            val nowDown = System.currentTimeMillis()
                            val isPotentialDoubleTap = !locked && !breakActive && !hasOpenOverlay &&
                                pendingSingleTapJob?.isActive == true &&
                                (nowDown - lastSingleTapTimeMs) <= doubleTapTimeoutMs &&
                                (hypot(startPos.x - lastSingleTapOffset.x, startPos.y - lastSingleTapOffset.y) <= doubleTapSlopPx ||
                                    thirdZone(startPos.x) == thirdZone(lastSingleTapOffset.x))

                            var longPressJob: Job? = if (canUsePlaybackGestures && !isPotentialDoubleTap && exoPlayer.isPlaying) {
                                launch {
                                    delay(longPressTimeoutMs)
                                    if (lockedGesture == ActivePlayerGesture.NONE && !sawMultiTouch) {
                                        pendingSingleTapJob?.cancel()
                                        pendingSingleTapJob = null
                                        lastSingleTapTimeMs = 0L
                                        speedGestureBase = 2.0f
                                        speedGestureOriginPos = lastPrimaryPos
                                        activeGestureSpeed = 2.0f
                                        speedBoostWasSwiped = false
                                        lockedGesture = ActivePlayerGesture.SPEED_BOOST
                                        isGestureInProgress = true
                                        isSpeedBoostActive = true
                                        exoPlayer.setPlaybackSpeed(2.0f)
                                    }
                                }
                            } else {
                                null
                            }

                            fun applySpeedSwipe(currentPos: Offset) {
                                val dx = currentPos.x - speedGestureOriginPos.x
                                val dy = speedGestureOriginPos.y - currentPos.y
                                val widthDenom = (size.width.toFloat().coerceAtLeast(1f) * 0.55f)
                                val heightDenom = (size.height.toFloat().coerceAtLeast(1f) * 0.55f)
                                val deltaNorm = (dx / widthDenom) + (dy / heightDenom)
                                val rawSpeed = (speedGestureBase + deltaNorm * 2.25f)
                                    .coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
                                val snapped = snapPlaybackSpeed(rawSpeed)
                                if (abs(snapped - activeGestureSpeed) >= 0.005f) {
                                    activeGestureSpeed = snapped
                                    playbackSpeed = snapped
                                    exoPlayer.setPlaybackSpeed(snapped)
                                }
                                gestureFeedback = PlayerGestureFeedback.PlaybackSpeed(
                                    speed = activeGestureSpeed,
                                    baseSpeed = speedGestureBase
                                )
                                gestureFeedbackToken++
                            }

                            fun applyHorizontalSeek(primaryX: Float) {
                                val totalDx = primaryX - startPos.x
                                val seekSpanMs = (durationMs.coerceAtLeast(60_000L) * 0.25f)
                                    .coerceIn(60_000f, 180_000f)
                                val deltaMs = ((totalDx / size.width.toFloat().coerceAtLeast(1f)) * seekSpanMs).toLong()
                                val targetMs = (startPosMs + deltaMs).coerceIn(0L, durationMs.coerceAtLeast(0L))
                                pendingSeekTargetMs = targetMs
                                currentPositionMs = targetMs
                                gestureFeedback = PlayerGestureFeedback.HorizontalSeek(
                                    targetMs = targetMs,
                                    deltaMs = targetMs - startPosMs,
                                    durationMs = durationMs
                                )
                                gestureFeedbackToken++
                            }

                            fun applyBrightnessDelta(deltaY: Float) {
                                val window = activity?.window ?: return
                                val deltaFrac = -deltaY / (size.height.toFloat().coerceAtLeast(1f)) * 1.35f
                                brightnessFloat = (brightnessFloat + deltaFrac).coerceIn(0.02f, 1.0f)
                                val lp = window.attributes
                                lp.screenBrightness = brightnessFloat
                                window.attributes = lp
                                gestureFeedback = PlayerGestureFeedback.Brightness(brightnessFloat)
                                gestureFeedbackToken++
                            }

                            fun applyVolumeDelta(deltaY: Float) {
                                val allowBoost = latestExtraVolumeEnabled
                                val maxRange = if (allowBoost) 2f else 1f
                                val sensitivity = if (allowBoost) 1.75f else 1.35f
                                val deltaFrac = -deltaY / (size.height.toFloat().coerceAtLeast(1f)) * sensitivity
                                volFloat = (volFloat + deltaFrac).coerceIn(0f, maxRange)
                                if (volFloat <= 1f) {
                                    val targetIntVol = (volFloat * maxVol).roundToInt().coerceIn(0, maxVol)
                                    AndroidCompatHelper.setSafeMediaVolume(audioManager, targetIntVol)
                                    if (extraVolumePercent > 100) {
                                        extraVolumePercent = 100
                                    }
                                    if (targetIntVol > 0 && isMuted) {
                                        isMuted = false
                                        exoPlayer.volume = 1f
                                    }
                                    gestureFeedback = PlayerGestureFeedback.Volume(
                                        fraction = volFloat,
                                        isMuted = targetIntVol == 0 || isMuted
                                    )
                                } else {
                                    AndroidCompatHelper.setSafeMediaVolume(audioManager, maxVol)
                                    if (isMuted) {
                                        isMuted = false
                                        exoPlayer.volume = 1f
                                    }
                                    val boostPct = (volFloat * 100f).roundToInt().coerceIn(100, 200)
                                    extraVolumePercent = boostPct
                                    gestureFeedback = PlayerGestureFeedback.Volume(
                                        fraction = boostPct / 100f,
                                        isMuted = false
                                    )
                                }
                                gestureFeedbackToken++
                            }

                            fun applyPinchZoom(zoom: Float, pan: Offset, centroid: Offset) {
                                if (zoom == 1f && pan == Offset.Zero) return
                                val updated = PlayerZoomController.applyPinchStep(
                                    current = activePinchTransform,
                                    zoomFactor = zoom,
                                    panDelta = pan,
                                    centroid = centroid,
                                    viewportWidth = size.width.toFloat(),
                                    viewportHeight = size.height.toFloat()
                                )
                                activePinchTransform = updated
                                videoZoom = updated
                                gestureFeedback = PlayerGestureFeedback.VideoZoom(updated.zoomPercent)
                                gestureFeedbackToken++
                            }

                            fun triggerDoubleTapZoom(tapPos: Offset) {
                                val toggled = PlayerZoomController.toggleDoubleTapZoom(
                                    current = latestVideoZoom,
                                    tapPosition = tapPos,
                                    viewportWidth = size.width.toFloat(),
                                    viewportHeight = size.height.toFloat()
                                )
                                videoZoom = toggled
                                gestureFeedback = PlayerGestureFeedback.VideoZoom(toggled.zoomPercent)
                                gestureFeedbackToken++
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) break

                                    when (lockedGesture) {
                                        ActivePlayerGesture.NONE -> {
                                            if (pressed.size >= 2) {
                                                sawMultiTouch = true
                                                longPressJob?.cancel()
                                                longPressJob = null
                                                pendingSingleTapJob?.cancel()
                                                pendingSingleTapJob = null
                                                lastSingleTapTimeMs = 0L

                                                if (canUsePlaybackGestures) {
                                                    lockedGesture = ActivePlayerGesture.PINCH_ZOOM
                                                    activePinchTransform = latestVideoZoom
                                                    isPinchZooming = true
                                                    isGestureInProgress = true
                                                    applyPinchZoom(
                                                        zoom = event.calculateZoom(),
                                                        pan = event.calculatePan(),
                                                        centroid = event.calculateCentroid(useCurrent = true)
                                                    )
                                                } else {
                                                    lockedGesture = ActivePlayerGesture.IGNORED
                                                }
                                                event.changes.forEach { it.consume() }
                                            } else {
                                                val primary = pressed.firstOrNull { it.id == primaryId } ?: pressed.first()
                                                lastPrimaryPos = primary.position
                                                val dxFromStart = primary.position.x - startPos.x
                                                val dyFromStart = primary.position.y - startPos.y
                                                if (hypot(dxFromStart, dyFromStart) > touchSlop) {
                                                    longPressJob?.cancel()
                                                    longPressJob = null
                                                    pendingSingleTapJob?.cancel()
                                                    pendingSingleTapJob = null
                                                    lastSingleTapTimeMs = 0L

                                                    if (canUsePlaybackGestures) {
                                                        val delta = primary.positionChange()
                                                        lockedGesture = if (isPotentialDoubleTap && ui.speedSwipeGestureEnabled) {
                                                            speedGestureBase = latestPlaybackSpeed
                                                            speedGestureOriginPos = startPos
                                                            activeGestureSpeed = latestPlaybackSpeed
                                                            isGestureInProgress = true
                                                            applySpeedSwipe(primary.position)
                                                            ActivePlayerGesture.SPEED_SWIPE
                                                        } else if (abs(dxFromStart) > abs(dyFromStart) * 1.2f && durationMs > 0L) {
                                                            isHorizontalScrubbing = true
                                                            isGestureInProgress = true
                                                            applyHorizontalSeek(primary.position.x)
                                                            ActivePlayerGesture.HORIZONTAL_SEEK
                                                        } else if (startX < size.width / 2f) {
                                                            isGestureInProgress = true
                                                            applyBrightnessDelta(delta.y)
                                                            ActivePlayerGesture.BRIGHTNESS
                                                        } else {
                                                            isGestureInProgress = true
                                                            applyVolumeDelta(delta.y)
                                                            ActivePlayerGesture.VOLUME
                                                        }
                                                    } else {
                                                        lockedGesture = ActivePlayerGesture.IGNORED
                                                    }
                                                    primary.consume()
                                                }
                                            }
                                        }

                                        ActivePlayerGesture.SPEED_BOOST -> {
                                            // Hold-for-2x speed; swiping while holding smoothly adjusts speed (0.5x–5x)
                                            val primary = pressed.firstOrNull { it.id == primaryId }
                                            if (primary != null && ui.speedSwipeGestureEnabled) {
                                                if (!speedBoostWasSwiped) {
                                                    val moved = hypot(
                                                        primary.position.x - speedGestureOriginPos.x,
                                                        primary.position.y - speedGestureOriginPos.y
                                                    )
                                                    if (moved > touchSlop * 1.25f) {
                                                        speedBoostWasSwiped = true
                                                        isSpeedBoostActive = false
                                                        playbackSpeed = activeGestureSpeed
                                                        applySpeedSwipe(primary.position)
                                                    }
                                                } else {
                                                    applySpeedSwipe(primary.position)
                                                }
                                            }
                                            event.changes.forEach { it.consume() }
                                        }

                                        ActivePlayerGesture.SPEED_SWIPE -> {
                                            // Locked strictly to tap-and-swipe playback speed adjustment
                                            val primary = pressed.firstOrNull { it.id == primaryId }
                                            if (primary != null) {
                                                applySpeedSwipe(primary.position)
                                            }
                                            event.changes.forEach { it.consume() }
                                        }

                                        ActivePlayerGesture.PINCH_ZOOM -> {
                                            // Locked strictly to pinch: if a finger lifts, never switch to drag
                                            if (pressed.size >= 2) {
                                                applyPinchZoom(
                                                    zoom = event.calculateZoom(),
                                                    pan = event.calculatePan(),
                                                    centroid = event.calculateCentroid(useCurrent = true)
                                                )
                                            }
                                            event.changes.forEach { it.consume() }
                                        }

                                        ActivePlayerGesture.HORIZONTAL_SEEK -> {
                                            // Locked strictly to horizontal seek: ignore 2nd finger & vertical motion
                                            val primary = pressed.firstOrNull { it.id == primaryId }
                                            if (primary != null) {
                                                applyHorizontalSeek(primary.position.x)
                                            }
                                            event.changes.forEach { it.consume() }
                                        }

                                        ActivePlayerGesture.BRIGHTNESS -> {
                                            // Locked strictly to brightness: ignore 2nd finger & horizontal motion
                                            val primary = pressed.firstOrNull { it.id == primaryId }
                                            if (primary != null) {
                                                applyBrightnessDelta(primary.positionChange().y)
                                            }
                                            event.changes.forEach { it.consume() }
                                        }

                                        ActivePlayerGesture.VOLUME -> {
                                            // Locked strictly to volume: ignore 2nd finger & horizontal motion
                                            val primary = pressed.firstOrNull { it.id == primaryId }
                                            if (primary != null) {
                                                applyVolumeDelta(primary.positionChange().y)
                                            }
                                            event.changes.forEach { it.consume() }
                                        }

                                        ActivePlayerGesture.IGNORED -> {
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                }

                                // Clean release: only handle Tap / Double-Tap if NO other gesture activated
                                longPressJob?.cancel()
                                longPressJob = null

                                if (lockedGesture == ActivePlayerGesture.NONE && !sawMultiTouch) {
                                    val nowUp = System.currentTimeMillis()
                                    if (hasOpenOverlay) {
                                        pendingSingleTapJob?.cancel()
                                        pendingSingleTapJob = null
                                        lastSingleTapTimeMs = 0L
                                        when {
                                            showEqualizerOverlay -> showEqualizerOverlay = false
                                            activeTrackOverlayTab != null -> activeTrackOverlayTab = null
                                            showSpeedOverlay -> showSpeedOverlay = false
                                            showExtraVolumeOverlay -> showExtraVolumeOverlay = false
                                        }
                                    } else if (locked || breakActive) {
                                        pendingSingleTapJob?.cancel()
                                        pendingSingleTapJob = null
                                        lastSingleTapTimeMs = 0L
                                        if (locked) {
                                            controlsVisible = !controlsVisible
                                        }
                                    } else if (isPotentialDoubleTap) {
                                        pendingSingleTapJob?.cancel()
                                        pendingSingleTapJob = null
                                        lastSingleTapTimeMs = 0L
                                        when (thirdZone(startPos.x)) {
                                            0 -> if (ui.doubleTapSeekEnabled) {
                                                triggerDoubleTapSeek(isForward = false)
                                            } else {
                                                triggerDoubleTapZoom(startPos)
                                            }
                                            2 -> if (ui.doubleTapSeekEnabled) {
                                                triggerDoubleTapSeek(isForward = true)
                                            } else {
                                                triggerDoubleTapZoom(startPos)
                                            }
                                            else -> {
                                                triggerDoubleTapZoom(startPos)
                                            }
                                        }
                                    } else if (
                                        ui.doubleTapSeekEnabled &&
                                        (nowUp - lastDoubleTapTimeMs) <= 850L &&
                                        ((thirdZone(startPos.x) == 0 && !lastDoubleTapWasForward) ||
                                            (thirdZone(startPos.x) == 2 && lastDoubleTapWasForward))
                                    ) {
                                        pendingSingleTapJob?.cancel()
                                        pendingSingleTapJob = null
                                        lastSingleTapTimeMs = 0L
                                        triggerDoubleTapSeek(isForward = thirdZone(startPos.x) == 2)
                                    } else {
                                        pendingSingleTapJob?.cancel()
                                        lastSingleTapTimeMs = nowUp
                                        lastSingleTapOffset = startPos
                                        pendingSingleTapJob = launch {
                                            delay(doubleTapTimeoutMs)
                                            lastSingleTapTimeMs = 0L
                                            if (latestControlsLocked) {
                                                controlsVisible = !controlsVisible
                                            } else if (latestPlayerUi.showOnScreenControls) {
                                                if (controlsVisible) {
                                                    if (latestPlayerUi.tapToHidePlayingUi) {
                                                        controlsVisible = false
                                                        if (latestPlayerUi.tapToHideLandscapeOverlays) {
                                                            overlaysHiddenByTap = true
                                                        }
                                                    } else {
                                                        controlsAutoHideResetToken += 1
                                                    }
                                                } else {
                                                    overlaysHiddenByTap = false
                                                    controlsVisible = true
                                                }
                                            } else if (latestPlayerUi.tapToHidePlayingUi && latestPlayerUi.tapToHideLandscapeOverlays) {
                                                overlaysHiddenByTap = !overlaysHiddenByTap
                                            }
                                        }
                                    }
                                }
                            } finally {
                                longPressJob?.cancel()
                                if (lockedGesture == ActivePlayerGesture.SPEED_BOOST || isSpeedBoostActive) {
                                    isSpeedBoostActive = false
                                    if (speedBoostWasSwiped) {
                                        playbackSpeed = activeGestureSpeed
                                        exoPlayer.setPlaybackSpeed(activeGestureSpeed)
                                    } else {
                                        exoPlayer.setPlaybackSpeed(latestPlaybackSpeed)
                                    }
                                }
                                if (lockedGesture == ActivePlayerGesture.SPEED_SWIPE) {
                                    playbackSpeed = activeGestureSpeed
                                    exoPlayer.setPlaybackSpeed(activeGestureSpeed)
                                }
                                if (lockedGesture == ActivePlayerGesture.HORIZONTAL_SEEK) {
                                    pendingSeekTargetMs?.let { target ->
                                        exoPlayer.seekTo(target)
                                        lastPolledPositionMs = target
                                        currentPositionMs = target
                                    }
                                }
                                isHorizontalScrubbing = false
                                isPinchZooming = false
                                isGestureInProgress = false
                            }
                        }
                    }
                }
        )

        // 3. PERMANENT CUSTOMIZABLE OVERLAYS (Visible even when controls auto-hide!)
        // A. Permanent Now Playing Information (Minimalist transparent NOW label + original filename)
        // Avoid overlapping the redesigned HUD Top Bar title when controls are visible in top-left.
        val hudTopBarShowing = controlsVisible &&
            !controlsLocked &&
            !isBreakActive &&
            !showGestureTutorial &&
            playerUi.showOnScreenControls
        val nowPlayingCollidesWithTopBar = hudTopBarShowing &&
            playerUi.nowPlaying.resolvedY < 0.25f &&
            playerUi.nowPlaying.resolvedX < 0.65f
        val nowPlayingVisible = metrics.isLandscape &&
            playerUi.nowPlaying.enabled &&
            currentVideo != null &&
            !nowPlayingCollidesWithTopBar &&
            !overlaysHiddenByTap
        AnimatedVisibility(
            visible = nowPlayingVisible,
            enter = fadeIn(animationSpec = tween(durationMillis = 260, easing = LinearOutSlowInEasing)),
            exit = fadeOut(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
        ) {
            val activeNowVideo = currentVideo ?: return@AnimatedVisibility
            val filenameSizeSp = (playerUi.nowPlaying.fontSizeSp * metrics.overlayScale).coerceIn(10f, 28f)
            val labelSizeSp = (filenameSizeSp * 0.78f).coerceIn(9f, 22f)
            val nowHorizontalAlignment = when {
                playerUi.nowPlaying.resolvedX < 0.33f -> Alignment.Start
                playerUi.nowPlaying.resolvedX > 0.67f -> Alignment.End
                else -> Alignment.CenterHorizontally
            }
            val nowTextAlign = when {
                playerUi.nowPlaying.resolvedX < 0.33f -> TextAlign.Start
                playerUi.nowPlaying.resolvedX > 0.67f -> TextAlign.End
                else -> TextAlign.Center
            }
            val nowGreenGradient = remember {
                Brush.linearGradient(
                    colors = listOf(
                        NowPlayingGreenHighlight,
                        NowPlayingGreenPrimary,
                        NowPlayingGreenDeep
                    )
                )
            }
            val pauseRedGradient = remember {
                Brush.linearGradient(
                    colors = listOf(
                        NowPlayingPauseRedHighlight,
                        NowPlayingPauseRedPrimary,
                        NowPlayingPauseRedDeep
                    )
                )
            }
            val isVideoStoppedOrPaused = !playWhenReady || (!isPlaying && !isBuffering)

            val compactLineHeightStyle = remember {
                LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both
                )
            }
            val noFontPaddingPlatformStyle = remember {
                PlatformTextStyle(includeFontPadding = false)
            }

            PositionedOverlayBox(
                config = playerUi.nowPlaying,
                boundLeftPx = edgeBoundLeftPx,
                boundTopPx = edgeBoundTopPx,
                boundRightPx = edgeBoundRightPx,
                boundBottomPx = edgeBoundBottomPx
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = effectiveNowPlayingMaxWidth)
                        .testTag("player_now_playing_section"),
                    horizontalAlignment = nowHorizontalAlignment,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isVideoStoppedOrPaused) "PAUSE" else "NOW",
                        style = TextStyle(
                            brush = if (isVideoStoppedOrPaused) pauseRedGradient else nowGreenGradient,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = labelSizeSp.sp,
                            lineHeight = (labelSizeSp * 1.05f).sp,
                            letterSpacing = 1.6.sp,
                            platformStyle = noFontPaddingPlatformStyle,
                            lineHeightStyle = compactLineHeightStyle
                        ),
                        textAlign = nowTextAlign,
                        maxLines = 1,
                        modifier = Modifier.testTag("player_now_label")
                    )
                    Text(
                        text = activeNowVideo.displayName,
                        style = TextStyle(
                            color = Color.White,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = filenameSizeSp.sp,
                            lineHeight = (filenameSizeSp * 1.18f).sp,
                            letterSpacing = 0.15.sp,
                            platformStyle = noFontPaddingPlatformStyle,
                            lineHeightStyle = compactLineHeightStyle
                        ),
                        textAlign = nowTextAlign,
                        softWrap = true,
                        modifier = Modifier.testTag("player_now_filename")
                    )
                }
            }
        }

        // B. Permanent Channel Watermark (Custom .png or default App Icon + optional Channel Name)
        AnimatedVisibility(
            visible = metrics.isLandscape && playerUi.appIcon.enabled && !overlaysHiddenByTap,
            enter = fadeIn(animationSpec = tween(durationMillis = 220, easing = LinearOutSlowInEasing)),
            exit = fadeOut(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing))
        ) {
            val iconDp = (playerUi.channelIconSizeDp * metrics.overlayScale).coerceIn(14f, 88f).dp
            val nameSizeSp = (playerUi.appIcon.fontSizeSp * 0.48f * metrics.overlayScale).coerceIn(10f, 28f).sp
            val customIconFile = remember(playerUi.channelCustomIconPath) {
                playerUi.channelCustomIconPath?.let { File(it) }?.takeIf { it.exists() }
            }
            val compactChannelLineHeightStyle = remember {
                LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both
                )
            }
            val noFontPaddingChannelPlatformStyle = remember {
                PlatformTextStyle(includeFontPadding = false)
            }
            PositionedOverlayBox(
                config = playerUi.appIcon,
                boundLeftPx = edgeBoundLeftPx,
                boundTopPx = edgeBoundTopPx,
                boundRightPx = edgeBoundRightPx,
                boundBottomPx = edgeBoundBottomPx
            ) {
                ChannelWatermarkLayout(
                    iconPosition = playerUi.channelIconPosition,
                    showName = playerUi.channelShowName,
                    horizontalSpacing = 4.dp,
                    verticalSpacing = 2.dp,
                    modifier = Modifier.testTag("player_channel_overlay"),
                    icon = {
                        if (customIconFile != null) {
                            AsyncImage(
                                model = customIconFile,
                                contentDescription = "Channel Icon",
                                modifier = Modifier.size(iconDp),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            // Trim the transparent outer margin baked into faza_logo.png while preserving the exact icon artwork & size
                            Box(
                                modifier = Modifier
                                    .size(iconDp * 0.62f)
                                    .clipToBounds(),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.faza_logo),
                                    contentDescription = "Channel Icon",
                                    modifier = Modifier
                                        .requiredSize(iconDp)
                                        .offset(x = iconDp * 0.025f, y = -iconDp * 0.04f),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                    },
                    name = {
                        Text(
                            text = playerUi.resolvedChannelName,
                            style = buildChannelNameTextStyle(
                                playerUi = playerUi,
                                baseFontSizeSp = nameSizeSp.value,
                                includeShadow = true,
                                platformStyle = noFontPaddingChannelPlatformStyle,
                                lineHeightStyle = compactChannelLineHeightStyle
                            ),
                            modifier = Modifier
                                .widthIn(max = effectiveChannelNameMaxWidth)
                                .testTag("player_channel_name")
                        )
                    }
                )
            }
        }

        // C. Permanent Running Time (Transparent background with configurable time theme)
        AnimatedVisibility(
            visible = metrics.isLandscape && playerUi.runningTime.enabled && !overlaysHiddenByTap,
            enter = fadeIn(animationSpec = tween(durationMillis = 220, easing = LinearOutSlowInEasing)),
            exit = fadeOut(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing))
        ) {
            val runningTimeSizeSp = (playerUi.runningTime.fontSizeSp * metrics.overlayScale).coerceIn(10f, 28f).sp
            val compactTimeLineHeightStyle = remember {
                LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both
                )
            }
            val noFontPaddingTimePlatformStyle = remember {
                PlatformTextStyle(includeFontPadding = false)
            }
            PositionedOverlayBox(
                config = playerUi.runningTime,
                boundLeftPx = edgeBoundLeftPx,
                boundTopPx = edgeBoundTopPx,
                boundRightPx = edgeBoundRightPx,
                boundBottomPx = edgeBoundBottomPx
            ) {
                Text(
                    text = formatRunningTime(
                        theme = playerUi.runningTimeTheme,
                        currentPositionMs = currentPositionMs,
                        durationMs = durationMs
                    ),
                    style = TextStyle(
                        color = Color.White,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = runningTimeSizeSp,
                        lineHeight = (runningTimeSizeSp.value * 1.05f).sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp,
                        platformStyle = noFontPaddingTimePlatformStyle,
                        lineHeightStyle = compactTimeLineHeightStyle
                    ),
                    maxLines = 1,
                    modifier = Modifier.testTag("player_running_time_overlay")
                )
            }
        }

        // D. Next Video Information (Shown only in the last 10:00 minutes in Landscape; hidden in Portrait or when no next video)
        val showNextVideo = metrics.isLandscape && !overlaysHiddenByTap && shouldShowNextVideoOverlay(
            enabled = playerUi.nextVideo.enabled,
            hasNextVideo = nextVideo != null,
            currentPositionMs = currentPositionMs,
            durationMs = durationMs
        )
        AnimatedVisibility(
            visible = showNextVideo,
            enter = fadeIn(animationSpec = tween(durationMillis = 280, easing = LinearOutSlowInEasing)),
            exit = fadeOut(animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing))
        ) {
            if (nextVideo != null) {
                val nextTextSizeSp = (playerUi.nextVideo.fontSizeSp * metrics.overlayScale).coerceIn(9f, 26f)
                PositionedOverlayBox(
                    config = playerUi.nextVideo,
                    boundLeftPx = overlayBoundLeftPx,
                    boundTopPx = overlayBoundTopPx,
                    boundRightPx = overlayBoundRightPx,
                    boundBottomPx = overlayBoundBottomPx
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.52f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NEXT: ",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = (nextTextSizeSp * 0.85f).coerceIn(8f, 22f).sp,
                                fontWeight = FontWeight.Bold
                            )
                            AutoFitText(
                                text = nextVideo.displayName,
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = nextTextSizeSp.sp,
                                minVisualSizeDp = 7.5.dp,
                                modifier = Modifier.widthIn(max = effectiveNextVideoMaxWidth)
                            )
                        }
                    }
                }
            }
        }

        // 4. Buffering Indicator
        if (isBuffering && !isBreakActive) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // 5. Redesigned Visual Gesture Feedback Overlay (Meters, Scrub HUD, Double-Tap, 2x Boost)
        if (!isBreakActive) {
            PlayerGestureFeedbackOverlay(
                feedback = gestureFeedback,
                isSpeedBoostActive = isSpeedBoostActive,
                speedSwipeEnabled = playerUi.speedSwipeGestureEnabled,
                metrics = metrics
            )
        }

        // 6. Redesigned Minimalist Cinema Transport Controls HUD
        val appFallbackTitle = stringResource(R.string.app_name)
        val (hudVideoTitle, hudVideoFormatBadge) = remember(currentVideo?.displayName, currentVideo?.mimeType, appFallbackTitle) {
            val (title, badge) = extractTitleAndFormatBadge(
                displayName = currentVideo?.displayName,
                mimeType = currentVideo?.mimeType
            )
            title.ifBlank { appFallbackTitle } to badge
        }
        PlayerTransportHud(
            visible = controlsVisible && playerUi.showOnScreenControls && !isBreakActive && !showGestureTutorial,
            controlsLocked = controlsLocked,
            videoTitle = hudVideoTitle,
            videoFormatBadge = hudVideoFormatBadge,
            isPlaying = isPlaying,
            isVideoPlayback = isVideoPlayback,
            isMuted = isMuted,
            hasNextVideo = nextVideo != null,
            currentPositionMs = currentPositionMs,
            bufferedPositionMs = bufferedPositionMs,
            durationMs = durationMs,
            playbackSpeed = playbackSpeed,
            showSpeedOverlay = showSpeedOverlay,
            extraVolumeOptionEnabled = playerUi.extraVolumeEnabled,
            extraVolumeEnabled = extraVolumeEnabled,
            extraVolumePercent = extraVolumePercent,
            showExtraVolumeOverlay = showExtraVolumeOverlay,
            subtitlesEnabled = subtitlesEnabled,
            hasSubtitles = subtitleTracks.isNotEmpty(),
            activeTrackOverlayTab = activeTrackOverlayTab,
            activeResizeMode = activeResizeMode,
            equalizerEnabled = activeEqSettings.enabled,
            equalizerPresetLabel = activeEqSettings.preset.shortLabel,
            showEqualizerOverlay = showEqualizerOverlay,
            metrics = metrics,
            onClose = onClose,
            onUnlockControls = { controlsLocked = false },
            onLockControls = {
                topBarOptionsExpanded = false
                showSpeedOverlay = false
                showExtraVolumeOverlay = false
                activeTrackOverlayTab = null
                showEqualizerOverlay = false
                controlsLocked = true
            },
            onCycleResizeMode = {
                val modes = ResizeModeOption.entries
                activeResizeMode = modes[(modes.indexOf(activeResizeMode) + 1) % modes.size]
                videoZoom = VideoZoomTransform.IDENTITY
                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = "Layout: ${activeResizeMode.label}",
                    icon = Icons.Rounded.AspectRatio
                )
                gestureFeedbackToken++
            },
            videoZoomPercent = videoZoom.zoomPercent,
            onResetVideoZoom = {
                videoZoom = VideoZoomTransform.IDENTITY
                gestureFeedback = PlayerGestureFeedback.VideoZoom(100)
                gestureFeedbackToken++
            },
            onEnterMiniPlayer = {
                topBarOptionsExpanded = false
                showSpeedOverlay = false
                showExtraVolumeOverlay = false
                activeTrackOverlayTab = null
                showEqualizerOverlay = false
                onSetMiniPlayer(true)
            },
            onOpenGestureTutorial = openGestureTutorialManually,
            onToggleOrientation = {
                val target = if (metrics.isLandscape) {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                } else if (autoRotateActive) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                }
                manualOrientationOverride = if (autoRotateActive) target else null
                lastAppliedOrientation = target
                runCatching {
                    activity?.requestedOrientation = target
                }
                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = context.getString(
                        if (metrics.isLandscape) R.string.player_orientation_portrait_badge
                        else R.string.player_orientation_landscape_badge
                    ),
                    icon = Icons.Rounded.ScreenRotation
                )
                gestureFeedbackToken++
            },
            onPreviousVideo = {
                if (exoPlayer.hasPreviousMediaItem()) exoPlayer.seekToPreviousMediaItem()
                else exoPlayer.seekTo(0L)
            },
            onRewind10 = {
                val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                exoPlayer.seekTo(target)
                lastPolledPositionMs = target
                currentPositionMs = target
            },
            onTogglePlayPause = {
                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
            },
            onForward10 = {
                val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(0L))
                exoPlayer.seekTo(target)
                lastPolledPositionMs = target
                currentPositionMs = target
            },
            onNextVideo = {
                if (exoPlayer.hasNextMediaItem()) exoPlayer.seekToNextMediaItem()
            },
            onSeekTo = { ms ->
                currentPositionMs = ms
                lastPolledPositionMs = ms
                exoPlayer.seekTo(ms)
            },
            onStartOver = {
                showQuickRestartPrompt = false
                currentPositionMs = 0L
                lastPolledPositionMs = 0L
                exoPlayer.seekTo(0L)
                exoPlayer.play()
                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = startOverLabel,
                    icon = Icons.Rounded.RestartAlt
                )
                gestureFeedbackToken++
            },
            onToggleSpeedOverlay = {
                activeTrackOverlayTab = null
                showExtraVolumeOverlay = false
                showEqualizerOverlay = false
                showSpeedOverlay = !showSpeedOverlay
            },
            onToggleEqualizerOverlay = {
                activeTrackOverlayTab = null
                showSpeedOverlay = false
                showExtraVolumeOverlay = false
                showEqualizerOverlay = !showEqualizerOverlay
            },
            onToggleExtraVolumeOverlay = {
                activeTrackOverlayTab = null
                showSpeedOverlay = false
                showEqualizerOverlay = false
                showExtraVolumeOverlay = !showExtraVolumeOverlay
            },
            onOpenSubtitlesOverlay = {
                showSpeedOverlay = false
                showExtraVolumeOverlay = false
                showEqualizerOverlay = false
                activeTrackOverlayTab = if (activeTrackOverlayTab == TrackOverlayTab.SUBTITLES) {
                    null
                } else {
                    TrackOverlayTab.SUBTITLES
                }
            },
            onOpenAudioOverlay = {
                showSpeedOverlay = false
                showExtraVolumeOverlay = false
                showEqualizerOverlay = false
                activeTrackOverlayTab = if (activeTrackOverlayTab == TrackOverlayTab.AUDIO) {
                    null
                } else {
                    TrackOverlayTab.AUDIO
                }
            },
            onToggleMute = {
                isMuted = !isMuted
                exoPlayer.volume = if (isMuted) 0f else 1f
                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = if (isMuted) "Audio Muted" else "Audio Unmuted",
                    icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp
                )
                gestureFeedbackToken++
            },
            topBarExpanded = topBarOptionsExpanded,
            onToggleTopBarExpanded = {
                topBarOptionsExpanded = !topBarOptionsExpanded
            }
        )

        // 6A-2. 5-SECOND QUICK "RESTART" PILL (Tap to restart from 00:00:00, auto-hides after 5s)
        val hasBlockingOverlay = showSpeedOverlay ||
            showExtraVolumeOverlay ||
            activeTrackOverlayTab != null ||
            showEqualizerOverlay
        val restartBottomOffset by animateDpAsState(
            targetValue = if (controlsVisible && playerUi.showOnScreenControls && !controlsLocked) {
                if (metrics.isCompactHeight) 114.dp else 132.dp
            } else {
                24.dp
            },
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            label = "quickRestartBottomOffset"
        )
        AnimatedVisibility(
            visible = showQuickRestartPrompt &&
                !controlsLocked &&
                !isBreakActive &&
                !showGestureTutorial &&
                !hasBlockingOverlay,
            enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(220)) + slideOutVertically(tween(200)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(
                    start = metrics.hudHorizontalPadding,
                    bottom = restartBottomOffset
                )
        ) {
            Surface(
                onClick = {
                    showQuickRestartPrompt = false
                    currentPositionMs = 0L
                    lastPolledPositionMs = 0L
                    exoPlayer.seekTo(0L)
                    exoPlayer.play()
                    gestureFeedback = PlayerGestureFeedback.StatusBadge(
                        label = startOverLabel,
                        icon = Icons.Rounded.RestartAlt
                    )
                    gestureFeedbackToken++
                },
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF10151F).copy(alpha = 0.88f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("player_quick_restart_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.player_quick_restart_desc),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.player_quick_restart_label),
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "${quickRestartRemainingSec}s",
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 6B. PLAYBACK SPEED CONTROL OVERLAY (0.5x to 5.0x)
        PlaybackSpeedOverlay(
            visible = showSpeedOverlay && !controlsLocked && !isBreakActive,
            currentSpeed = playbackSpeed,
            onSelectSpeed = { selectedSpeed ->
                val clamped = selectedSpeed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
                playbackSpeed = clamped
                exoPlayer.setPlaybackSpeed(clamped)
            },
            onDismiss = { showSpeedOverlay = false }
        )

        // 6B-2. OPTIONAL EXTRA VOLUME BOOST OVERLAY (100% - 200%)
        ExtraVolumeOverlay(
            visible = showExtraVolumeOverlay && playerUi.extraVolumeEnabled && !controlsLocked && !isBreakActive,
            enabled = extraVolumeEnabled,
            boostPercent = extraVolumePercent,
            onToggleEnabled = { enabled ->
                extraVolumeEnabled = enabled
                if (enabled) {
                    if (extraVolumePercent <= 100) {
                        extraVolumePercent = 125
                    }
                    if (isMuted) {
                        isMuted = false
                        exoPlayer.volume = 1f
                    }
                    gestureFeedback = PlayerGestureFeedback.StatusBadge(
                        label = "Extra Volume: $extraVolumePercent%",
                        icon = Icons.Rounded.GraphicEq
                    )
                } else {
                    extraVolumePercent = 100
                    gestureFeedback = PlayerGestureFeedback.StatusBadge(
                        label = "Extra Volume Off",
                        icon = Icons.AutoMirrored.Rounded.VolumeUp
                    )
                }
                gestureFeedbackToken++
            },
            onSelectBoostPercent = { pct ->
                val clamped = pct.coerceIn(100, 200)
                extraVolumePercent = clamped
                if (clamped > 100) {
                    extraVolumeEnabled = true
                    if (isMuted) {
                        isMuted = false
                        exoPlayer.volume = 1f
                    }
                }
            },
            onDismiss = { showExtraVolumeOverlay = false }
        )

        // 6C. SUBTITLES (ON/OFF + STYLE + CUSTOM ADD) & AUDIO LANGUAGE OVERLAY
        TrackSelectionOverlay(
            activeTab = if (!controlsLocked && !isBreakActive) activeTrackOverlayTab else null,
            subtitlesEnabled = subtitlesEnabled,
            selectedSubtitleStyle = selectedSubtitleStyle,
            subtitleTracks = subtitleTracks,
            audioTracks = audioTracks,
            onSwitchTab = { tab -> activeTrackOverlayTab = tab },
            onToggleSubtitlesEnabled = { enabled ->
                subtitlesEnabled = enabled
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
                    .build()
                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = if (enabled) "Subtitles On" else "Subtitles Off",
                    icon = if (enabled) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionDisabled
                )
                gestureFeedbackToken++
            },
            onSelectSubtitleStyle = { style ->
                selectedSubtitleStyle = style
                onSelectSubtitleStyle(style)
                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = "Style: ${style.label}",
                    icon = Icons.Rounded.ClosedCaption
                )
                gestureFeedbackToken++
            },
            onSelectSubtitleTrack = { option ->
                subtitlesEnabled = true
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .setOverrideForType(TrackSelectionOverride(option.trackGroup, option.trackIndex))
                    .build()
                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = "Subtitle: ${option.label}",
                    icon = Icons.Rounded.ClosedCaption
                )
                gestureFeedbackToken++
            },
            onPickCustomSubtitle = {
                runCatching { customSubtitlePicker.launch(arrayOf("*/*")) }
            },
            onSelectAudioTrack = { option ->
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                    .setOverrideForType(TrackSelectionOverride(option.trackGroup, option.trackIndex))
                    .build()
                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = "Audio: ${option.label}",
                    icon = Icons.Rounded.Audiotrack
                )
                gestureFeedbackToken++
            },
            onDismiss = { activeTrackOverlayTab = null }
        )

        // 6E. VIDEO AUDIO EQUALIZER OVERLAY (Presets, 5-Band Faders, Bass Boost)
        VideoEqualizerOverlay(
            visible = showEqualizerOverlay && !controlsLocked && !isBreakActive,
            settings = activeEqSettings,
            onToggleEnabled = { enabled ->
                val updated = activeEqSettings.copy(enabled = enabled)
                activeEqSettings = updated
                onUpdateVideoEqualizer(updated)
                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = if (enabled) {
                        context.getString(R.string.video_eq_toast_enabled, updated.preset.label)
                    } else {
                        context.getString(R.string.video_eq_toast_disabled)
                    },
                    icon = Icons.Rounded.Equalizer
                )
                gestureFeedbackToken++
            },
            onSelectPreset = { preset ->
                val updated = if (preset == VideoEqPreset.CUSTOM) {
                    activeEqSettings.copy(
                        enabled = true,
                        preset = VideoEqPreset.CUSTOM,
                        customBandsDb = activeEqSettings.activeBandsDb
                    )
                } else {
                    activeEqSettings.copy(
                        enabled = true,
                        preset = preset,
                        customBandsDb = preset.bandGainsDb,
                        bassBoostPercent = preset.defaultBassBoostPercent
                    )
                }
                activeEqSettings = updated
                onUpdateVideoEqualizer(updated)
                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = context.getString(R.string.video_eq_toast_enabled, preset.label),
                    icon = Icons.Rounded.Equalizer
                )
                gestureFeedbackToken++
            },
            onBandLevelChange = { bandIndex, gainDb ->
                val current = activeEqSettings.activeBandsDb.toMutableList()
                if (bandIndex in current.indices) {
                    current[bandIndex] = gainDb.coerceIn(-12f, 12f)
                }
                val updated = activeEqSettings.copy(
                    enabled = true,
                    preset = VideoEqPreset.CUSTOM,
                    customBandsDb = current
                )
                activeEqSettings = updated
                onUpdateVideoEqualizer(updated)
            },
            onBassBoostChange = { pct ->
                val clamped = pct.coerceIn(0, 100)
                val updated = activeEqSettings.copy(
                    enabled = if (clamped > 0) true else activeEqSettings.enabled,
                    bassBoostPercent = clamped
                )
                activeEqSettings = updated
                onUpdateVideoEqualizer(updated)
            },
            onResetFlat = {
                val updated = VideoEqualizerSettings(
                    enabled = activeEqSettings.enabled,
                    preset = VideoEqPreset.FLAT,
                    customBandsDb = VideoEqPreset.FLAT.bandGainsDb,
                    bassBoostPercent = 0
                )
                activeEqSettings = updated
                onUpdateVideoEqualizer(updated)
                gestureFeedback = PlayerGestureFeedback.StatusBadge(
                    label = context.getString(R.string.video_eq_toast_enabled, VideoEqPreset.FLAT.label),
                    icon = Icons.Rounded.Equalizer
                )
                gestureFeedbackToken++
            },
            onDismiss = { showEqualizerOverlay = false }
        )

        // 7. AUTOMATIC BREAK OVERLAY (Recurring & Single-Shot; shown only in Landscape Playing UI)
        AnimatedVisibility(
            visible = isBreakActive && metrics.isLandscape,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            AutomaticBreakOverlay(
                secondsRemaining = breakCountdownSeconds,
                totalDurationSeconds = breakSettings.durationSeconds.coerceAtLeast(1),
                pausedAtMs = breakPausedTimestampMs,
                autoResumeAfterBreak = breakSettings.autoResumeAfterBreak,
                isRecurring = breakSettings.triggerMode == BreakTriggerMode.RECURRING_INTERVAL,
                breakCycleCount = breakCycleCount.coerceAtLeast(1),
                recurringIntervalMinutes = breakSettings.recurringIntervalMinutes,
                onSkipBreak = {
                    isBreakActive = false
                    accumulatedWatchMs = 0L
                    BreakTimerNotificationManager.cancelBreakNotification(context)
                    exoPlayer.seekTo(breakPausedTimestampMs)
                    exoPlayer.play()
                },
                onSnoozeBreak = {
                    isBreakActive = false
                    accumulatedWatchMs = 0L
                    snoozeNextBreakIntervalMs = 5L * 60_000L
                    BreakTimerNotificationManager.cancelBreakNotification(context)
                    exoPlayer.seekTo(breakPausedTimestampMs)
                    exoPlayer.play()
                }
            )
        }

        // 8. Playback Error Card (Unsupported format / codec)
        if (playerErrorMessage != null) {
            val isLargeFont = LocalDensity.current.fontScale >= 1.35f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .displayCutoutPadding()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .widthIn(max = metrics.errorCardMaxWidth)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Playback Issue",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = playerErrorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        if (nextVideo != null) {
                            AdaptiveSplitOrStack(
                                shouldStack = metrics.isNarrowWidth || isLargeFont,
                                spacing = 10.dp,
                                first = { btnMod ->
                                    Button(
                                        onClick = {
                                            playerErrorMessage = null
                                            exoPlayer.seekToNextMediaItem()
                                            exoPlayer.prepare()
                                            exoPlayer.play()
                                        },
                                        modifier = btnMod.heightIn(min = 48.dp)
                                    ) {
                                        Text("Next Video")
                                    }
                                },
                                second = { btnMod ->
                                    OutlinedButton(
                                        onClick = onClose,
                                        modifier = btnMod.heightIn(min = 48.dp)
                                    ) {
                                        Text("Close Player")
                                    }
                                }
                            )
                        } else {
                            OutlinedButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("Close Player")
                            }
                        }
                    }
                }
            }
        }

        // 9. Interactive Playback Gesture Onboarding Overlay (first-time & on-demand)
        AnimatedVisibility(
            visible = showGestureTutorial && !isBreakActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            PlaybackGestureTutorialOverlay(
                onFinish = dismissGestureTutorial,
                onSkip = dismissGestureTutorial
            )
        }
    }
}

private data class VideoVisibleBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

private fun computeVisibleVideoBounds(
    containerWidthPx: Int,
    containerHeightPx: Int,
    videoAspectRatio: Float?,
    resizeMode: ResizeModeOption
): VideoVisibleBounds {
    val fullBounds = VideoVisibleBounds(0, 0, containerWidthPx, containerHeightPx)
    if (resizeMode != ResizeModeOption.FIT || videoAspectRatio == null || !videoAspectRatio.isFinite() || videoAspectRatio <= 0.05f) {
        return fullBounds
    }
    val containerRatio = containerWidthPx.toFloat() / containerHeightPx.toFloat()
    val bounds = if (videoAspectRatio > containerRatio) {
        // Letterboxed (black bars on top & bottom)
        val renderedHeight = (containerWidthPx / videoAspectRatio).coerceIn(1f, containerHeightPx.toFloat())
        val top = ((containerHeightPx - renderedHeight) / 2f).roundToInt().coerceIn(0, containerHeightPx)
        val bottom = (top + renderedHeight).roundToInt().coerceIn(top + 1, containerHeightPx)
        VideoVisibleBounds(left = 0, top = top, right = containerWidthPx, bottom = bottom)
    } else {
        // Pillarboxed (black bars on left & right)
        val renderedWidth = (containerHeightPx * videoAspectRatio).coerceIn(1f, containerWidthPx.toFloat())
        val left = ((containerWidthPx - renderedWidth) / 2f).roundToInt().coerceIn(0, containerWidthPx)
        val right = (left + renderedWidth).roundToInt().coerceIn(left + 1, containerWidthPx)
        VideoVisibleBounds(left = left, top = 0, right = right, bottom = containerHeightPx)
    }
    // Safety fallback for extremely narrow/short multi-window containers
    val validWidth = (bounds.right - bounds.left) >= (containerWidthPx * 0.25f)
    val validHeight = (bounds.bottom - bounds.top) >= (containerHeightPx * 0.20f)
    return if (validWidth && validHeight) bounds else fullBounds
}

@Composable
private fun PositionedOverlayBox(
    config: OverlayElementConfig,
    boundLeftPx: Int,
    boundTopPx: Int,
    boundRightPx: Int,
    boundBottomPx: Int,
    content: @Composable () -> Unit
) {
    val usableWidthPx = (boundRightPx - boundLeftPx).coerceAtLeast(1)
    val usableHeightPx = (boundBottomPx - boundTopPx).coerceAtLeast(1)

    Layout(
        content = {
            Box(
                modifier = Modifier.graphicsLayer {
                    rotationZ = config.rotationDegrees
                    alpha = config.opacity.coerceIn(0.15f, 1.0f)
                }
            ) {
                content()
            }
        }
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(
            minWidth = 0,
            minHeight = 0,
            maxWidth = usableWidthPx.coerceAtMost(constraints.maxWidth),
            maxHeight = usableHeightPx.coerceAtMost(constraints.maxHeight)
        )
        val placeable = measurables.first().measure(childConstraints)
        val maxX = (boundRightPx - placeable.width).coerceAtLeast(boundLeftPx)
        val maxY = (boundBottomPx - placeable.height).coerceAtLeast(boundTopPx)
        val xPx = (boundLeftPx + (usableWidthPx - placeable.width) * config.resolvedX)
            .roundToInt()
            .coerceIn(boundLeftPx, maxX)
        val yPx = (boundTopPx + (usableHeightPx - placeable.height) * config.resolvedY)
            .roundToInt()
            .coerceIn(boundTopPx, maxY)
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(xPx, yPx)
        }
    }
}

@Composable
private fun AutomaticBreakOverlay(
    secondsRemaining: Int,
    totalDurationSeconds: Int,
    pausedAtMs: Long,
    autoResumeAfterBreak: Boolean,
    isRecurring: Boolean,
    breakCycleCount: Int,
    recurringIntervalMinutes: Int,
    onSkipBreak: () -> Unit,
    onSnoozeBreak: () -> Unit
) {
    val progress = if (autoResumeAfterBreak) {
        (secondsRemaining.toFloat() / totalDurationSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val ringColor = MaterialTheme.colorScheme.primary
    val headerLabel = if (isRecurring) {
        "BREAK #$breakCycleCount • EVERY ${recurringIntervalMinutes}M"
    } else {
        "SHORT BREAK TIME"
    }
    val resumeStatusText = if (autoResumeAfterBreak) {
        "Resuming automatically at ${formatDuration(pausedAtMs)}"
    } else {
        "Playback paused at ${formatDuration(pausedAtMs)} • Tap Resume when ready"
    }
    val primaryButtonText = if (autoResumeAfterBreak) {
        "Skip Break & Resume Now"
    } else {
        "Resume Playback Now"
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(
                        Color(0xFF1D1021).copy(alpha = 0.96f),
                        Color(0xFF07070B).copy(alpha = 0.98f)
                    )
                )
            )
            .displayCutoutPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        val isCompactLandscape = maxHeight < 440.dp && maxWidth > maxHeight
        val isTablet = minOf(maxWidth, maxHeight) >= 600.dp
        val isLargeFont = LocalDensity.current.fontScale >= 1.35f
        val ringSize = when {
            isCompactLandscape -> 114.dp
            isTablet -> 152.dp
            else -> 132.dp
        }
        val counterFontSize = when {
            isCompactLandscape -> 36.sp
            isTablet -> 48.sp
            else -> 42.sp
        }

        Surface(
            shape = RoundedCornerShape(if (isCompactLandscape) 24.dp else 30.dp),
            color = Color(0xFF151520),
            border = BorderStroke(1.dp, ringColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isCompactLandscape) 540.dp else if (isTablet) 410.dp else 348.dp)
                .heightIn(max = (maxHeight - 24.dp).coerceAtLeast(200.dp))
        ) {
            if (isCompactLandscape) {
                Row(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(
                        modifier = Modifier.size(ringSize),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.12f),
                                style = Stroke(width = 9.dp.toPx())
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (autoResumeAfterBreak) {
                                Text(
                                    text = secondsRemaining.coerceAtLeast(1).toString(),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = counterFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "seconds",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Coffee,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Paused",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Coffee,
                                contentDescription = null,
                                tint = ringColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = headerLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = ringColor,
                                letterSpacing = 1.1.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        BreakTimerWordLoader(compact = true)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Rest your eyes for a moment",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = resumeStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (isRecurring) {
                            AdaptiveSplitOrStack(
                                shouldStack = isLargeFont,
                                spacing = 8.dp,
                                first = { btnMod ->
                                    Button(
                                        onClick = onSkipBreak,
                                        modifier = btnMod
                                            .heightIn(min = 48.dp)
                                            .testTag("skip_break_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(
                                            text = primaryButtonText,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                second = { btnMod ->
                                    OutlinedButton(
                                        onClick = onSnoozeBreak,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                        modifier = btnMod
                                            .heightIn(min = 48.dp)
                                            .testTag("snooze_break_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.break_notif_action_snooze),
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            )
                        } else {
                            Button(
                                onClick = onSkipBreak,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("skip_break_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = primaryButtonText,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Coffee,
                            contentDescription = null,
                            tint = ringColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = headerLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = ringColor,
                            letterSpacing = 1.1.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Box(
                        modifier = Modifier.size(ringSize),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.12f),
                                style = Stroke(width = 10.dp.toPx())
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (autoResumeAfterBreak) {
                                Text(
                                    text = secondsRemaining.coerceAtLeast(1).toString(),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = counterFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "seconds",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Coffee,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Paused",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    BreakTimerWordLoader(compact = false)

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Rest your eyes for a moment",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = resumeStatusText,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = onSkipBreak,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("skip_break_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = primaryButtonText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isRecurring) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onSnoozeBreak,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("snooze_break_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.break_notif_action_snooze),
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
private fun ResizeModeOption.toMedia3ResizeMode(): Int = when (this) {
    ResizeModeOption.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    ResizeModeOption.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    ResizeModeOption.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
}

internal const val NEXT_VIDEO_SHOW_WINDOW_MS = 10L * 60L * 1000L // 10:00 minutes

internal fun shouldShowNextVideoOverlay(
    enabled: Boolean,
    hasNextVideo: Boolean,
    currentPositionMs: Long,
    durationMs: Long
): Boolean {
    if (!enabled || !hasNextVideo || durationMs <= 0L) return false
    val remainingMs = (durationMs - currentPositionMs).coerceAtLeast(0L)
    return remainingMs <= NEXT_VIDEO_SHOW_WINDOW_MS
}

private fun isLandscapeOrientation(orientation: Int): Boolean =
    orientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE ||
        orientation == ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE ||
        orientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE ||
        orientation == ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE

private fun isCallAudioModeActive(audioManager: AudioManager): Boolean {
    val mode = runCatching { audioManager.mode }.getOrDefault(AudioManager.MODE_NORMAL)
    return mode == AudioManager.MODE_RINGTONE ||
        mode == AudioManager.MODE_IN_CALL ||
        mode == AudioManager.MODE_IN_COMMUNICATION
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
