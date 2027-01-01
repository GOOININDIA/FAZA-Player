package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AdaptiveSplitOrStack
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class GestureTutorialStep(
    val title: String,
    val subtitle: String,
    val hintAction: String,
    val icon: ImageVector,
    val accentColor: Color
) {
    BRIGHTNESS(
        title = "Slide Left for Brightness",
        subtitle = "Swipe up or down on the left half of the video to adjust screen brightness smoothly (0%–100%).",
        hintAction = "Try sliding up or down on the left zone",
        icon = Icons.Rounded.BrightnessHigh,
        accentColor = Color(0xFFFFB74D)
    ),
    VOLUME(
        title = "Slide Right for Volume",
        subtitle = "Swipe up or down on the right half for volume — unlock up to 200% boost inside Extra Volume settings.",
        hintAction = "Try sliding up or down on the right zone",
        icon = Icons.AutoMirrored.Rounded.VolumeUp,
        accentColor = Color(0xFF4FC3F7)
    ),
    HORIZONTAL_SEEK(
        title = "Swipe Horizontally to Seek",
        subtitle = "Drag left or right anywhere across the video to scrub the timeline with live timestamp & delta preview.",
        hintAction = "Try dragging left or right anywhere",
        icon = Icons.Rounded.SwapHoriz,
        accentColor = Color(0xFF81C784)
    ),
    DOUBLE_TAP(
        title = "Tap Playing UI & Double-Tap Seek",
        subtitle = "Single-tap shows or hides controls (with optional Tap-to-Hide Playing UI & landscape overlays). Double-tap sides for stackable ±10s seek, center to Play/Pause, or tap the 5s Restart pill when resuming.",
        hintAction = "Try double-tapping left, center, or right",
        icon = Icons.Rounded.TouchApp,
        accentColor = Color(0xFFCE93D8)
    ),
    SPEED_AND_ZOOM(
        title = "Speed Swipe, Zoom (100%–300%) & Quick Bar",
        subtitle = "Tap & swipe (or hold & swipe) for 0.5×–5.0× speed. Pinch to zoom 100%–300% with live % HUD; double-tap center to reset. Use Show More in the top bar for Aspect, PiP, Rotate, Lock, CC, Audio Tracks & 5-band Video EQ.",
        hintAction = "Try holding for 2× speed or pinching 100%–300%",
        icon = Icons.Rounded.Speed,
        accentColor = Color(0xFFFF7043)
    )
}

/**
 * Interactive fullscreen onboarding overlay that lets new users practice every
 * playback gesture live (brightness, volume, timeline scrubbing, tap/double-tap seek,
 * hold/swipe speed, and continuous 100%-300% pinch-to-zoom) with instant feedback.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaybackGestureTutorialOverlay(
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = GestureTutorialStep.entries
    var currentStepIndex by remember { mutableIntStateOf(0) }
    val currentStep = steps[currentStepIndex]
    val haptic = LocalHapticFeedback.current

    // Track which steps the user has interactively tried
    var completedSteps by remember { mutableStateOf(setOf<GestureTutorialStep>()) }
    val isCurrentMastered = currentStep in completedSteps

    // Interactive practice states
    var demoBrightness by remember { mutableFloatStateOf(0.55f) }
    var demoVolume by remember { mutableFloatStateOf(0.65f) } // 0f..1.4f to preview boost zone
    var demoPositionMs by remember { mutableLongStateOf(260_000L) } // 04:20
    val demoDurationMs = 720_000L // 12:00
    var demoSeekDeltaMs by remember { mutableLongStateOf(0L) }
    var demoIsPlaying by remember { mutableStateOf(true) }
    var demoDoubleTapLabel by remember { mutableStateOf<String?>(null) }
    var demoDoubleTapZone by remember { mutableIntStateOf(1) } // 0=left, 1=center, 2=right
    var demoDoubleTapToken by remember { mutableIntStateOf(0) }
    var demoHoldSpeedActive by remember { mutableStateOf(false) }
    var demoZoomPercent by remember { mutableIntStateOf(100) }

    fun markMastered(step: GestureTutorialStep) {
        if (step !in completedSteps) {
            completedSteps = completedSteps + step
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(demoDoubleTapToken) {
        if (demoDoubleTapLabel != null) {
            delay(1_100L)
            demoDoubleTapLabel = null
        }
    }

    BackHandler {
        if (currentStepIndex > 0) {
            currentStepIndex -= 1
        } else {
            onSkip()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "gesture_tutorial_motion")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_progress"
    )
    val rippleExpand by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple_expand"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF060910).copy(alpha = 0.88f))
            .testTag("gesture_tutorial_overlay")
    ) {
        val isLandscape = maxWidth > maxHeight
        val isCompactHeight = maxHeight < 460.dp
        val fontScale = LocalDensity.current.fontScale
        val isNarrowOrLargeFont = maxWidth < 360.dp || fontScale >= 1.35f
        val accent = currentStep.accentColor

        // Ambient radial cinema glow tailored to the active gesture zone
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowCenter = when (currentStep) {
                GestureTutorialStep.BRIGHTNESS -> Offset(size.width * 0.22f, size.height * 0.50f)
                GestureTutorialStep.VOLUME -> Offset(size.width * 0.78f, size.height * 0.50f)
                else -> Offset(size.width * 0.50f, size.height * 0.48f)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.22f),
                        accent.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = glowCenter,
                    radius = size.minDimension * 0.65f
                ),
                center = glowCenter,
                radius = size.minDimension * 0.65f
            )

            // Draw subtle zone dividers depending on active step
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
            when (currentStep) {
                GestureTutorialStep.BRIGHTNESS, GestureTutorialStep.VOLUME -> {
                    val midX = size.width * 0.5f
                    drawLine(
                        color = Color.White.copy(alpha = 0.16f),
                        start = Offset(midX, size.height * 0.16f),
                        end = Offset(midX, size.height * 0.80f),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                }
                GestureTutorialStep.DOUBLE_TAP -> {
                    val third = size.width / 3f
                    drawLine(
                        color = Color.White.copy(alpha = 0.15f),
                        start = Offset(third, size.height * 0.18f),
                        end = Offset(third, size.height * 0.78f),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.15f),
                        start = Offset(third * 2f, size.height * 0.18f),
                        end = Offset(third * 2f, size.height * 0.78f),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                }
                else -> Unit
            }
        }

        // Interactive live gesture practice layer (captures the actual gesture for the active step)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(currentStep) {
                    if (currentStep == GestureTutorialStep.DOUBLE_TAP || currentStep == GestureTutorialStep.SPEED_AND_ZOOM) {
                        detectTapGestures(
                            onPress = {
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    if (demoHoldSpeedActive) {
                                        demoHoldSpeedActive = false
                                    }
                                }
                            },
                            onLongPress = {
                                if (currentStep == GestureTutorialStep.SPEED_AND_ZOOM) {
                                    demoHoldSpeedActive = true
                                    markMastered(GestureTutorialStep.SPEED_AND_ZOOM)
                                }
                            },
                            onDoubleTap = { offset ->
                                if (currentStep == GestureTutorialStep.DOUBLE_TAP) {
                                    val third = size.width / 3f
                                    when {
                                        offset.x < third -> {
                                            demoDoubleTapZone = 0
                                            demoPositionMs = (demoPositionMs - 10_000L).coerceAtLeast(0L)
                                            demoDoubleTapLabel = "-10s Rewind"
                                        }
                                        offset.x > third * 2f -> {
                                            demoDoubleTapZone = 2
                                            demoPositionMs = (demoPositionMs + 10_000L).coerceAtMost(demoDurationMs)
                                            demoDoubleTapLabel = "+10s Forward"
                                        }
                                        else -> {
                                            demoDoubleTapZone = 1
                                            demoIsPlaying = !demoIsPlaying
                                            demoDoubleTapLabel = if (demoIsPlaying) "Playing" else "Paused"
                                        }
                                    }
                                    demoDoubleTapToken++
                                    markMastered(GestureTutorialStep.DOUBLE_TAP)
                                }
                            }
                        )
                    }
                }
                .pointerInput(currentStep) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startX = down.position.x
                        val startPosMs = demoPositionMs
                        val startBrightness = demoBrightness
                        val startVolume = demoVolume
                        var totalDx = 0f
                        var totalDy = 0f
                        var demoZoomFloat = demoZoomPercent.toFloat()

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) {
                                demoSeekDeltaMs = 0L
                                break
                            }

                            if (currentStep == GestureTutorialStep.SPEED_AND_ZOOM && pressed.size >= 2) {
                                val zoom = event.calculateZoom()
                                if (zoom != 1f && zoom.isFinite()) {
                                    demoZoomFloat = (demoZoomFloat * zoom).coerceIn(100f, 300f)
                                    val nextPercent = demoZoomFloat.roundToInt().coerceIn(100, 300)
                                    if (nextPercent != demoZoomPercent) {
                                        demoZoomPercent = nextPercent
                                    }
                                    if (abs(demoZoomPercent - 100) >= 8) {
                                        markMastered(GestureTutorialStep.SPEED_AND_ZOOM)
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                            } else if (pressed.size == 1) {
                                val change = pressed.first()
                                val delta = change.positionChange()
                                totalDx += delta.x
                                totalDy += delta.y

                                when (currentStep) {
                                    GestureTutorialStep.BRIGHTNESS -> {
                                        if (startX <= size.width * 0.56f && abs(totalDy) > touchSlop) {
                                            val deltaFrac = -delta.y / size.height.toFloat().coerceAtLeast(1f) * 1.45f
                                            demoBrightness = (demoBrightness + deltaFrac).coerceIn(0.05f, 1.0f)
                                            if (abs(demoBrightness - startBrightness) >= 0.08f) {
                                                markMastered(GestureTutorialStep.BRIGHTNESS)
                                            }
                                            change.consume()
                                        }
                                    }
                                    GestureTutorialStep.VOLUME -> {
                                        if (startX >= size.width * 0.44f && abs(totalDy) > touchSlop) {
                                            val deltaFrac = -delta.y / size.height.toFloat().coerceAtLeast(1f) * 1.65f
                                            demoVolume = (demoVolume + deltaFrac).coerceIn(0f, 1.4f)
                                            if (abs(demoVolume - startVolume) >= 0.08f) {
                                                markMastered(GestureTutorialStep.VOLUME)
                                            }
                                            change.consume()
                                        }
                                    }
                                    GestureTutorialStep.HORIZONTAL_SEEK -> {
                                        if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 0.85f) {
                                            val deltaMs = ((totalDx / size.width.toFloat().coerceAtLeast(1f)) * 120_000f).toLong()
                                            val nextPos = (startPosMs + deltaMs).coerceIn(0L, demoDurationMs)
                                            demoPositionMs = nextPos
                                            demoSeekDeltaMs = nextPos - startPosMs
                                            if (abs(demoSeekDeltaMs) >= 4_000L) {
                                                markMastered(GestureTutorialStep.HORIZONTAL_SEEK)
                                            }
                                            change.consume()
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
        ) {
            // Interactive Stage Visuals tailored to each step
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                },
                label = "tutorial_stage",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = if (isLandscape) 62.dp else 96.dp,
                        bottom = if (isLandscape) 128.dp else 210.dp
                    )
            ) { step ->
                when (step) {
                    GestureTutorialStep.BRIGHTNESS -> {
                        VerticalEdgePracticeStage(
                            isLeft = true,
                            label = "BRIGHTNESS",
                            valueText = "${(demoBrightness * 100).roundToInt()}%",
                            fillFraction = demoBrightness,
                            accentColor = step.accentColor,
                            icon = Icons.Rounded.BrightnessHigh,
                            pulseProgress = pulseProgress,
                            isMastered = isCurrentMastered,
                            compactHeight = isCompactHeight || isLandscape
                        )
                    }

                    GestureTutorialStep.VOLUME -> {
                        val isBoosted = demoVolume > 1.0f
                        VerticalEdgePracticeStage(
                            isLeft = false,
                            label = if (isBoosted) "EXTRA BOOST" else "VOLUME",
                            valueText = "${(demoVolume * 100).roundToInt()}%",
                            fillFraction = (demoVolume / 1.4f).coerceIn(0f, 1f),
                            accentColor = if (isBoosted) Color(0xFFFF9800) else step.accentColor,
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            pulseProgress = pulseProgress,
                            isMastered = isCurrentMastered,
                            compactHeight = isCompactHeight || isLandscape
                        )
                    }

                    GestureTutorialStep.HORIZONTAL_SEEK -> {
                        HorizontalSeekPracticeStage(
                            positionMs = demoPositionMs,
                            durationMs = demoDurationMs,
                            deltaMs = demoSeekDeltaMs,
                            accentColor = step.accentColor,
                            pulseProgress = pulseProgress
                        )
                    }

                    GestureTutorialStep.DOUBLE_TAP -> {
                        DoubleTapPracticeStage(
                            isPlaying = demoIsPlaying,
                            lastLabel = demoDoubleTapLabel,
                            lastZone = demoDoubleTapZone,
                            accentColor = step.accentColor,
                            rippleExpand = rippleExpand
                        )
                    }

                    GestureTutorialStep.SPEED_AND_ZOOM -> {
                        SpeedAndZoomPracticeStage(
                            isSpeedBoostActive = demoHoldSpeedActive,
                            zoomPercent = demoZoomPercent,
                            accentColor = step.accentColor,
                            pulseProgress = pulseProgress,
                            onCycleDemoZoom = {
                                demoZoomPercent = when {
                                    demoZoomPercent < 140 -> 150
                                    demoZoomPercent < 210 -> 225
                                    else -> 100
                                }
                                markMastered(GestureTutorialStep.SPEED_AND_ZOOM)
                            }
                        )
                    }
                }
            }
        }

        // Top Header Bar (Step Counter + Progress Dots + Skip)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 14.dp, vertical = if (isLandscape) 8.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF121824).copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.gesture_tutorial_step_counter,
                            currentStepIndex + 1,
                            steps.size
                        ),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Interactive step pills (tap any dot to inspect that gesture)
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Spacer(modifier = Modifier.weight(1f))
                steps.forEachIndexed { idx, step ->
                    val isSelected = idx == currentStepIndex
                    val isDone = step in completedSteps
                    val dotWidth by animateFloatAsState(
                        targetValue = if (isSelected) 22f else 8f,
                        animationSpec = spring(stiffness = 500f),
                        label = "dot_width"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(dotWidth.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> accent
                                    isDone -> Color(0xFF4ADE80)
                                    else -> Color.White.copy(alpha = 0.28f)
                                }
                            )
                            .clickable { currentStepIndex = idx }
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
            }

            TextButton(
                onClick = onSkip,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("gesture_tutorial_skip_button")
            ) {
                Text(
                    text = stringResource(R.string.gesture_tutorial_skip),
                    color = Color.White.copy(alpha = 0.82f),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Bottom Frosted Cinema Instruction Card + Navigation Controls
        val bottomCardMaxHeight = (maxHeight * if (isLandscape) 0.58f else 0.50f).coerceAtLeast(180.dp)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF101520).copy(alpha = 0.92f),
            border = BorderStroke(
                1.dp,
                if (isCurrentMastered) Color(0xFF4ADE80).copy(alpha = 0.45f)
                else Color.White.copy(alpha = 0.14f)
            ),
            shadowElevation = 14.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 16.dp, vertical = if (isLandscape) 10.dp else 16.dp)
                .widthIn(max = 560.dp)
                .heightIn(max = bottomCardMaxHeight)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = 18.dp,
                        vertical = if (isLandscape) 12.dp else 16.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier.size(if (isLandscape) 40.dp else 46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = currentStep.icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = currentStep.title,
                                color = Color.White,
                                style = if (isLandscape) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            AnimatedVisibility(
                                visible = isCurrentMastered,
                                enter = fadeIn() + scaleIn(),
                                exit = fadeOut() + scaleOut()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFF14532D).copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF4ADE80),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.gesture_tutorial_mastered),
                                            color = Color(0xFFBBF7D0),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentStep.subtitle,
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // Bottom action row: Back, interactive status hint, Next / Start Watching
                val isLastStep = currentStepIndex == steps.lastIndex
                if (isNarrowOrLargeFont && currentStepIndex > 0) {
                    AdaptiveSplitOrStack(
                        shouldStack = true,
                        spacing = 8.dp,
                        first = { btnMod ->
                            OutlinedButton(
                                onClick = { currentStepIndex -= 1 },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = btnMod
                                    .heightIn(min = 48.dp)
                                    .testTag("gesture_tutorial_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.gesture_tutorial_back),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        second = { btnMod ->
                            Button(
                                onClick = {
                                    if (isLastStep) {
                                        onFinish()
                                    } else {
                                        currentStepIndex += 1
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCurrentMastered || isLastStep) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        accent
                                    },
                                    contentColor = if (isCurrentMastered || isLastStep) {
                                        Color.White
                                    } else {
                                        Color(0xFF0A0D14)
                                    }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = btnMod
                                    .heightIn(min = 48.dp)
                                    .testTag(
                                        if (isLastStep) "gesture_tutorial_finish_button"
                                        else "gesture_tutorial_next_button"
                                    )
                            ) {
                                Text(
                                    text = if (isLastStep) {
                                        stringResource(R.string.gesture_tutorial_start_watching)
                                    } else {
                                        stringResource(R.string.gesture_tutorial_next)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!isLastStep) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (currentStepIndex > 0) {
                            OutlinedButton(
                                onClick = { currentStepIndex -= 1 },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("gesture_tutorial_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.gesture_tutorial_back),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = if (isCurrentMastered) {
                                    stringResource(R.string.gesture_tutorial_nice_work)
                                } else {
                                    currentStep.hintAction
                                },
                                color = if (isCurrentMastered) Color(0xFF4ADE80) else accent.copy(alpha = 0.92f),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (currentStepIndex > 0) {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        Button(
                            onClick = {
                                if (isLastStep) {
                                    onFinish()
                                } else {
                                    currentStepIndex += 1
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCurrentMastered || isLastStep) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    accent
                                },
                                contentColor = if (isCurrentMastered || isLastStep) {
                                    Color.White
                                } else {
                                    Color(0xFF0A0D14)
                                }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(
                                    if (isLastStep) "gesture_tutorial_finish_button"
                                    else "gesture_tutorial_next_button"
                                )
                        ) {
                            Text(
                                text = if (isLastStep) {
                                    stringResource(R.string.gesture_tutorial_start_watching)
                                } else {
                                    stringResource(R.string.gesture_tutorial_next)
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isLastStep) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalEdgePracticeStage(
    isLeft: Boolean,
    label: String,
    valueText: String,
    fillFraction: Float,
    accentColor: Color,
    icon: ImageVector,
    pulseProgress: Float,
    isMastered: Boolean,
    compactHeight: Boolean = false
) {
    Row(modifier = Modifier.fillMaxSize()) {
        if (!isLeft) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight())
        }

        // Highlighted active interactive half
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = accentColor.copy(alpha = 0.09f),
                border = BorderStroke(
                    1.5.dp,
                    if (isMastered) Color(0xFF4ADE80).copy(alpha = 0.55f)
                    else accentColor.copy(alpha = 0.42f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .widthIn(max = 220.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Live interactive vertical cinema meter
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(if (compactHeight) 68.dp else 116.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(fillFraction.coerceIn(0.04f, 1f))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(accentColor)
                            )
                        }
                        Text(
                            text = valueText,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = label,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Animated finger-slide cue
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val offsetY = ((0.5f - pulseProgress) * 56f).roundToInt()
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.22f),
                            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .offset { IntOffset(0, offsetY) }
                                .size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SwipeVertical,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLeft) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun HorizontalSeekPracticeStage(
    positionMs: Long,
    durationMs: Long,
    deltaMs: Long,
    accentColor: Color,
    pulseProgress: Float
) {
    val progress = (positionMs.toFloat() / durationMs.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
    val deltaSec = (deltaMs / 1000L).toInt()
    val deltaText = when {
        deltaSec > 0 -> "+${deltaSec}s"
        deltaSec < 0 -> "${deltaSec}s"
        else -> "Drag ← / →"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF101623).copy(alpha = 0.82f),
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastRewind,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = deltaText,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Live interactive scrub bar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(accentColor)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTutorialTime(positionMs),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatTutorialTime(durationMs),
                            color = Color.White.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                // Animated horizontal swipe indicator
                val offsetX = ((pulseProgress - 0.5f) * 90f).roundToInt()
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.22f),
                    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .offset { IntOffset(offsetX, 0) }
                        .size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DoubleTapPracticeStage(
    isPlaying: Boolean,
    lastLabel: String?,
    lastZone: Int,
    accentColor: Color,
    rippleExpand: Float
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DoubleTapZoneCard(
            title = "-10s",
            subtitle = "Double-tap",
            icon = Icons.Rounded.FastRewind,
            accentColor = accentColor,
            isActive = lastLabel != null && lastZone == 0,
            activeBadge = if (lastZone == 0) lastLabel else null,
            rippleExpand = rippleExpand,
            modifier = Modifier.weight(1f)
        )
        DoubleTapZoneCard(
            title = if (isPlaying) "Pause" else "Play",
            subtitle = "Double-tap",
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            accentColor = Color(0xFF4ADE80),
            isActive = lastLabel != null && lastZone == 1,
            activeBadge = if (lastZone == 1) lastLabel else null,
            rippleExpand = rippleExpand,
            modifier = Modifier.weight(1f)
        )
        DoubleTapZoneCard(
            title = "+10s",
            subtitle = "Double-tap",
            icon = Icons.Rounded.FastForward,
            accentColor = accentColor,
            isActive = lastLabel != null && lastZone == 2,
            activeBadge = if (lastZone == 2) lastLabel else null,
            rippleExpand = rippleExpand,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DoubleTapZoneCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    isActive: Boolean,
    activeBadge: String?,
    rippleExpand: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(76.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension * 0.5f * rippleExpand
                drawCircle(
                    color = accentColor.copy(alpha = (1f - rippleExpand) * 0.42f),
                    radius = radius,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 3f,
                        cap = StrokeCap.Round
                    )
                )
            }
            Surface(
                shape = CircleShape,
                color = if (isActive) accentColor.copy(alpha = 0.36f) else Color(0xFF141B29).copy(alpha = 0.85f),
                border = BorderStroke(
                    1.5.dp,
                    if (isActive) accentColor else Color.White.copy(alpha = 0.22f)
                ),
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isActive) Color.White else accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
        Text(
            text = activeBadge ?: title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            color = Color.White.copy(alpha = 0.66f),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SpeedAndZoomPracticeStage(
    isSpeedBoostActive: Boolean,
    zoomPercent: Int,
    accentColor: Color,
    pulseProgress: Float,
    onCycleDemoZoom: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live 2x Hold Speed Indicator
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isSpeedBoostActive) accentColor.copy(alpha = 0.92f) else Color(0xFF131A26).copy(alpha = 0.86f),
                border = BorderStroke(
                    1.5.dp,
                    if (isSpeedBoostActive) Color.White else accentColor.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = if (isSpeedBoostActive) Color(0xFF0A0D14) else accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (isSpeedBoostActive) "2.0× Speed Active!" else "Press & Hold / Swipe for 0.5×–5× Speed",
                        color = if (isSpeedBoostActive) Color(0xFF0A0D14) else Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Live Pinch-to-Zoom percentage preview pill (also tappable on single-touch devices)
            Surface(
                onClick = onCycleDemoZoom,
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF131A26).copy(alpha = 0.84f),
                border = BorderStroke(
                    1.dp,
                    if (zoomPercent > 100) Color(0xFF4FC3F7).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.18f)
                ),
                modifier = Modifier.testTag("gesture_tutorial_demo_zoom_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AspectRatio,
                        contentDescription = null,
                        tint = Color(0xFF4FC3F7),
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Pinch Zoom: $zoomPercent% (100%–300%)",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (zoomPercent > 100) {
                                "Pinch or tap to reset back to 100%"
                            } else {
                                "Pinch with 2 fingers or tap to preview zoom"
                            },
                            color = Color.White.copy(alpha = 0.68f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            // Subtle breathing dot cue
            Box(
                modifier = Modifier
                    .size((10 + (pulseProgress * 8f)).dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.35f + (pulseProgress * 0.45f)))
            )
        }
    }
}

private fun formatTutorialTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return "%02d:%02d".format(mins, secs)
}
