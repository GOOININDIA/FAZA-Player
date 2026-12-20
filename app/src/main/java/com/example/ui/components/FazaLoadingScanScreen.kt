package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.InstrumentSansFamily
import com.example.ui.theme.MulishFontFamily
import com.example.ui.theme.SplineSansMonoFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

enum class FazaScanContext {
    VIDEOS,
    PHOTOS,
    MUSIC,
    STATUS_SAVER,
    VAULT,
    PHOTO_RESIZE,
    GENERAL
}

private enum class LoadingMascot {
    SLEEPY,
    PALETTE,
    BOLT,
    ROCKET,
    PARTY
}

@Immutable
private data class LoadingStageSpec(
    val minPct: Int,
    val maxPct: Int,
    val mascot: LoadingMascot,
    val titleRes: Int,
    val subRes: Int,
    val badgeRes: Int,
    val stepIndex: Int, // 0..3 for the 4 stage pills
    val stepNumber: Int // 1..4, or 5 when complete
)

private fun stagesForContext(context: FazaScanContext): List<LoadingStageSpec> = when (context) {
    FazaScanContext.VIDEOS -> listOf(
        LoadingStageSpec(0, 24, LoadingMascot.SLEEPY, R.string.scan_videos_stage1_title, R.string.scan_videos_stage1_sub, R.string.scan_badge_starting, 0, 1),
        LoadingStageSpec(25, 49, LoadingMascot.PALETTE, R.string.scan_videos_stage2_title, R.string.scan_videos_stage2_sub, R.string.scan_badge_discovering, 1, 2),
        LoadingStageSpec(50, 84, LoadingMascot.BOLT, R.string.scan_videos_stage3_title, R.string.scan_videos_stage3_sub, R.string.scan_badge_organizing, 2, 3),
        LoadingStageSpec(85, 99, LoadingMascot.ROCKET, R.string.scan_videos_stage4_title, R.string.scan_videos_stage4_sub, R.string.scan_badge_finishing, 2, 4),
        LoadingStageSpec(100, 100, LoadingMascot.PARTY, R.string.scan_videos_stage5_title, R.string.scan_videos_stage5_sub, R.string.scan_badge_complete, 3, 5)
    )
    FazaScanContext.PHOTOS -> listOf(
        LoadingStageSpec(0, 24, LoadingMascot.SLEEPY, R.string.scan_photos_stage1_title, R.string.scan_photos_stage1_sub, R.string.scan_badge_starting, 0, 1),
        LoadingStageSpec(25, 49, LoadingMascot.PALETTE, R.string.scan_photos_stage2_title, R.string.scan_photos_stage2_sub, R.string.scan_badge_discovering, 1, 2),
        LoadingStageSpec(50, 84, LoadingMascot.BOLT, R.string.scan_photos_stage3_title, R.string.scan_photos_stage3_sub, R.string.scan_badge_organizing, 2, 3),
        LoadingStageSpec(85, 99, LoadingMascot.ROCKET, R.string.scan_photos_stage4_title, R.string.scan_photos_stage4_sub, R.string.scan_badge_finishing, 2, 4),
        LoadingStageSpec(100, 100, LoadingMascot.PARTY, R.string.scan_photos_stage5_title, R.string.scan_photos_stage5_sub, R.string.scan_badge_complete, 3, 5)
    )
    FazaScanContext.MUSIC -> listOf(
        LoadingStageSpec(0, 24, LoadingMascot.SLEEPY, R.string.scan_music_stage1_title, R.string.scan_music_stage1_sub, R.string.scan_badge_starting, 0, 1),
        LoadingStageSpec(25, 49, LoadingMascot.PALETTE, R.string.scan_music_stage2_title, R.string.scan_music_stage2_sub, R.string.scan_badge_discovering, 1, 2),
        LoadingStageSpec(50, 84, LoadingMascot.BOLT, R.string.scan_music_stage3_title, R.string.scan_music_stage3_sub, R.string.scan_badge_organizing, 2, 3),
        LoadingStageSpec(85, 99, LoadingMascot.ROCKET, R.string.scan_music_stage4_title, R.string.scan_music_stage4_sub, R.string.scan_badge_finishing, 2, 4),
        LoadingStageSpec(100, 100, LoadingMascot.PARTY, R.string.scan_music_stage5_title, R.string.scan_music_stage5_sub, R.string.scan_badge_complete, 3, 5)
    )
    FazaScanContext.STATUS_SAVER -> listOf(
        LoadingStageSpec(0, 24, LoadingMascot.SLEEPY, R.string.scan_status_stage1_title, R.string.scan_status_stage1_sub, R.string.scan_badge_starting, 0, 1),
        LoadingStageSpec(25, 49, LoadingMascot.PALETTE, R.string.scan_status_stage2_title, R.string.scan_status_stage2_sub, R.string.scan_badge_discovering, 1, 2),
        LoadingStageSpec(50, 84, LoadingMascot.BOLT, R.string.scan_status_stage3_title, R.string.scan_status_stage3_sub, R.string.scan_badge_organizing, 2, 3),
        LoadingStageSpec(85, 99, LoadingMascot.ROCKET, R.string.scan_status_stage4_title, R.string.scan_status_stage4_sub, R.string.scan_badge_finishing, 2, 4),
        LoadingStageSpec(100, 100, LoadingMascot.PARTY, R.string.scan_status_stage5_title, R.string.scan_status_stage5_sub, R.string.scan_badge_complete, 3, 5)
    )
    FazaScanContext.VAULT -> listOf(
        LoadingStageSpec(0, 24, LoadingMascot.SLEEPY, R.string.scan_vault_stage1_title, R.string.scan_vault_stage1_sub, R.string.scan_badge_starting, 0, 1),
        LoadingStageSpec(25, 49, LoadingMascot.PALETTE, R.string.scan_vault_stage2_title, R.string.scan_vault_stage2_sub, R.string.scan_badge_discovering, 1, 2),
        LoadingStageSpec(50, 84, LoadingMascot.BOLT, R.string.scan_vault_stage3_title, R.string.scan_vault_stage3_sub, R.string.scan_badge_organizing, 2, 3),
        LoadingStageSpec(85, 99, LoadingMascot.ROCKET, R.string.scan_vault_stage4_title, R.string.scan_vault_stage4_sub, R.string.scan_badge_finishing, 2, 4),
        LoadingStageSpec(100, 100, LoadingMascot.PARTY, R.string.scan_vault_stage5_title, R.string.scan_vault_stage5_sub, R.string.scan_badge_complete, 3, 5)
    )
    FazaScanContext.PHOTO_RESIZE -> listOf(
        LoadingStageSpec(0, 24, LoadingMascot.SLEEPY, R.string.scan_photo_resize_stage1_title, R.string.scan_photo_resize_stage1_sub, R.string.scan_badge_starting, 0, 1),
        LoadingStageSpec(25, 49, LoadingMascot.PALETTE, R.string.scan_photo_resize_stage2_title, R.string.scan_photo_resize_stage2_sub, R.string.scan_badge_discovering, 1, 2),
        LoadingStageSpec(50, 84, LoadingMascot.BOLT, R.string.scan_photo_resize_stage3_title, R.string.scan_photo_resize_stage3_sub, R.string.scan_badge_organizing, 2, 3),
        LoadingStageSpec(85, 99, LoadingMascot.ROCKET, R.string.scan_photo_resize_stage4_title, R.string.scan_photo_resize_stage4_sub, R.string.scan_badge_finishing, 2, 4),
        LoadingStageSpec(100, 100, LoadingMascot.PARTY, R.string.scan_photo_resize_stage5_title, R.string.scan_photo_resize_stage5_sub, R.string.scan_badge_complete, 3, 5)
    )
    FazaScanContext.GENERAL -> listOf(
        LoadingStageSpec(0, 24, LoadingMascot.SLEEPY, R.string.scan_general_stage1_title, R.string.scan_general_stage1_sub, R.string.scan_badge_starting, 0, 1),
        LoadingStageSpec(25, 49, LoadingMascot.PALETTE, R.string.scan_general_stage2_title, R.string.scan_general_stage2_sub, R.string.scan_badge_discovering, 1, 2),
        LoadingStageSpec(50, 84, LoadingMascot.BOLT, R.string.scan_general_stage3_title, R.string.scan_general_stage3_sub, R.string.scan_badge_organizing, 2, 3),
        LoadingStageSpec(85, 99, LoadingMascot.ROCKET, R.string.scan_general_stage4_title, R.string.scan_general_stage4_sub, R.string.scan_badge_finishing, 2, 4),
        LoadingStageSpec(100, 100, LoadingMascot.PARTY, R.string.scan_general_stage5_title, R.string.scan_general_stage5_sub, R.string.scan_badge_complete, 3, 5)
    )
}

/**
 * Material You Expressive Scalloped Emoji Loading & Scan Screen.
 * Supports both full-screen scanning/loading overlay mode and compact inline card mode.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FazaLoadingScanScreen(
    scanContext: FazaScanContext,
    modifier: Modifier = Modifier,
    fullScreen: Boolean = true,
    isComplete: Boolean = false,
    progressFraction: Float? = null,
    testTag: String = "faza_loading_scan_screen"
) {
    val stages = remember(scanContext) { stagesForContext(scanContext) }
    var autoPct by remember(scanContext) { mutableIntStateOf(12) }

    LaunchedEffect(scanContext, isComplete, progressFraction) {
        if (progressFraction != null) return@LaunchedEffect
        if (isComplete) {
            autoPct = 100
            return@LaunchedEffect
        }
        // Smooth, realistic multi-stage scan progression while background work runs
        while (!isComplete) {
            val stepDelay = when {
                autoPct < 30 -> 55L
                autoPct < 65 -> 75L
                autoPct < 86 -> 110L
                else -> 240L
            }
            delay(stepDelay)
            if (autoPct < 94) {
                autoPct += 1
            } else {
                break
            }
        }
    }

    val targetPct = when {
        progressFraction != null -> (progressFraction.coerceIn(0f, 1f) * 100f).roundToInt()
        isComplete -> 100
        else -> autoPct
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetPct / 100f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "scan_progress_fraction"
    )
    val displayPct = (animatedProgress * 100f).roundToInt().coerceIn(0, 100)
    val currentStage = remember(stages, displayPct) {
        stages.firstOrNull { displayPct in it.minPct..it.maxPct } ?: stages.first()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "scalloped_scan_motion")
    val scallopedRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scalloped_spin"
    )
    val floatPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_float"
    )
    val dotPulse by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "status_dot_pulse"
    )

    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val floatOffsetPx = with(density) { (-6f * floatPhase).dp.toPx() }
    val floatScale = 1f + (0.05f * floatPhase)
    val floatRotation = -2f + (4f * floatPhase)

    val innerContent: @Composable (AdaptiveMetrics) -> Unit = { metrics ->
        val compactHero = metrics.isCompactHeight || (fullScreen && metrics.isExtraLargeFont && metrics.availableHeight < 680.dp)
        val heroOuterSize = when {
            compactHero -> 148.dp
            fullScreen -> 216.dp
            else -> 172.dp
        }
        val ringSize = when {
            compactHero -> 118.dp
            fullScreen -> 172.dp
            else -> 138.dp
        }
        val centerCircleSize = when {
            compactHero -> 78.dp
            fullScreen -> 108.dp
            else -> 88.dp
        }
        val mascotSize = when {
            compactHero -> 44.dp
            fullScreen -> 62.dp
            else -> 50.dp
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .then(if (fullScreen) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(
                    horizontal = if (metrics.isNarrowPhone) 14.dp else if (fullScreen) 24.dp else 18.dp,
                    vertical = if (compactHero) 14.dp else if (fullScreen) 24.dp else 22.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactHero) 14.dp else if (fullScreen) 22.dp else 16.dp)
        ) {
            // Top Status Pill Badge (with pulsing dot)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = cs.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .graphicsLayer { alpha = dotPulse }
                            .clip(CircleShape)
                            .background(cs.tertiary)
                    )
                    Text(
                        text = stringResource(currentStage.badgeRes),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InstrumentSansFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = cs.onSurface
                    )
                }
            }

            // Center Hero: Rotating Scalloped Material 3 Shape + Progress Ring + Floating Vector Mascot
            Box(
                modifier = Modifier.size(heroOuterSize),
                contentAlignment = Alignment.Center
            ) {
                // Rotating 12-lobe Scalloped Backdrop
                ScallopedBackdropCanvas(
                    color = cs.surfaceContainer,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = scallopedRotation }
                )

                // Determinate Circular Progress Ring
                Canvas(modifier = Modifier.size(ringSize)) {
                    val strokePx = (if (fullScreen) 10.dp else 8.dp).toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = cs.surfaceContainerHighest,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = cs.primary,
                        startAngle = -90f,
                        sweepAngle = (animatedProgress * 360f).coerceIn(6f, 360f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                // Inner Circular Backdrop + Floating Expressive Vector Mascot
                Box(
                    modifier = Modifier
                        .size(centerCircleSize)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLowest),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = currentStage.mascot,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.86f, animationSpec = tween(220)))
                                .togetherWith(fadeOut(tween(150)))
                        },
                        label = "hero_mascot_switch"
                    ) { mascot ->
                        ExpressiveMascotIcon(
                            mascot = mascot,
                            size = mascotSize,
                            modifier = Modifier.graphicsLayer {
                                translationY = floatOffsetPx
                                scaleX = floatScale
                                scaleY = floatScale
                                rotationZ = floatRotation
                            }
                        )
                    }
                }
            }

            // Percentage & Friendly Stage Copy
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "$displayPct%",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MulishFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (fullScreen) 34.sp else 28.sp,
                        letterSpacing = (-0.5).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = cs.onSurface
                )
                Text(
                    text = stringResource(currentStage.titleRes),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = MulishFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (fullScreen) 22.sp else 19.sp,
                        lineHeight = if (fullScreen) 28.sp else 25.sp
                    ),
                    color = cs.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(currentStage.subRes),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = InstrumentSansFamily
                    ),
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp)
                )
            }

            // Material You Pill Linear Progress Card + 4-Stage Mini Mascot Pills
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Two-part Expressive Linear Bar with End Stop Dot
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val clamped = animatedProgress.coerceIn(0.06f, 1f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(clamped)
                                    .clip(CircleShape)
                                    .background(cs.primary)
                            )
                            if (clamped < 0.99f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .weight((1f - clamped).coerceAtLeast(0.02f))
                                        .clip(CircleShape)
                                        .background(cs.surfaceContainerHighest)
                                        .padding(end = 3.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(cs.primary)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (currentStage.stepNumber >= 5) {
                                    stringResource(R.string.scan_step_ready)
                                } else {
                                    stringResource(R.string.scan_step_format, currentStage.stepNumber)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = "$displayPct%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = SplineSansMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = cs.primary
                            )
                        }
                    }

                    // 4 Material You Stage Pills (18%, 42%, 64%, 100%)
                    val pillSpecs = remember {
                        listOf(
                            Triple(0, LoadingMascot.SLEEPY, "18%"),
                            Triple(1, LoadingMascot.PALETTE, "42%"),
                            Triple(2, LoadingMascot.BOLT, "64%"),
                            Triple(3, LoadingMascot.PARTY, "100%")
                        )
                    }
                    val wrapPillsTwoPerRow = metrics.isLargeFont || metrics.isNarrowPhone
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = if (wrapPillsTwoPerRow) 2 else 4
                    ) {
                        pillSpecs.forEach { (idx, mascot, pctText) ->
                            val isActive = currentStage.stepIndex == idx
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isActive) cs.secondaryContainer else cs.surfaceContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 60.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ExpressiveMascotIcon(
                                        mascot = mascot,
                                        size = 26.dp,
                                        invertedOnContainer = isActive
                                    )
                                    Text(
                                        text = pctText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = SplineSansMonoFamily,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 11.sp
                                        ),
                                        color = if (isActive) cs.onSecondaryContainer else cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (fullScreen) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(cs.background)
                .testTag(testTag)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) {
            AmbientMaterialYouWallpaper(
                primary = cs.primary,
                secondary = cs.secondary,
                tertiary = cs.tertiary,
                surface = cs.background,
                modifier = Modifier.fillMaxSize()
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
                innerContent(metrics)
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cs.surfaceContainerLowest,
            tonalElevation = 1.dp,
            modifier = modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
                AmbientMaterialYouWallpaper(
                    primary = cs.primary,
                    secondary = cs.secondary,
                    tertiary = cs.tertiary,
                    surface = cs.surfaceContainerLowest,
                    modifier = Modifier.matchParentSize()
                )
                innerContent(metrics)
            }
        }
    }
}

/**
 * Full-screen animated scan overlay for user-triggered rescans.
 * Ensures the scan screen completes smoothly to 100% without flickering even on fast scans.
 */
@Composable
fun FazaScanOverlayHost(
    visible: Boolean,
    isScanning: Boolean,
    scanContext: FazaScanContext,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var markComplete by remember(visible) { mutableStateOf(false) }

    LaunchedEffect(visible, isScanning) {
        if (!visible) {
            markComplete = false
            return@LaunchedEffect
        }
        if (!isScanning) {
            delay(850L)
            markComplete = true
            delay(420L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)),
        exit = fadeOut(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)),
        modifier = modifier
    ) {
        FazaLoadingScanScreen(
            scanContext = scanContext,
            fullScreen = true,
            isComplete = markComplete,
            testTag = "faza_scan_overlay_${scanContext.name.lowercase()}"
        )
    }
}

@Composable
private fun ScallopedBackdropCanvas(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension * 0.48f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val petals = 12
        val steps = 144
        val path = Path()
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = radius * (0.91f + 0.085f * cos(petals * theta).toFloat())
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = color)
    }
}

@Composable
private fun AmbientMaterialYouWallpaper(
    primary: Color,
    secondary: Color,
    tertiary: Color,
    surface: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val alpha = 0.14f

        // 1. 4-point Sparkle (top-left)
        drawSparkle(
            center = Offset(w * 0.14f, h * 0.13f),
            radius = 20.dp.toPx(),
            rotationDeg = -12f,
            color = primary.copy(alpha = alpha)
        )

        // 2. Squircle Bubble (top-right)
        rotate(12f, pivot = Offset(w * 0.85f, h * 0.17f)) {
            val s = 32.dp.toPx()
            drawRoundRect(
                color = tertiary.copy(alpha = alpha),
                topLeft = Offset(w * 0.85f - s / 2f, h * 0.17f - s / 2f),
                size = Size(s, s),
                cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx())
            )
        }

        // 3. Material You Smiley (mid-left)
        val smileyCenter = Offset(w * 0.11f, h * 0.36f)
        val smileyR = 18.dp.toPx()
        rotate(6f, pivot = smileyCenter) {
            drawCircle(color = secondary.copy(alpha = alpha), radius = smileyR, center = smileyCenter)
            drawCircle(color = surface, radius = 2.2.dp.toPx(), center = Offset(smileyCenter.x - 6.dp.toPx(), smileyCenter.y - 3.dp.toPx()))
            drawCircle(color = surface, radius = 2.2.dp.toPx(), center = Offset(smileyCenter.x + 6.dp.toPx(), smileyCenter.y - 3.dp.toPx()))
            val smilePath = Path().apply {
                moveTo(smileyCenter.x - 7.dp.toPx(), smileyCenter.y + 4.dp.toPx())
                quadraticTo(
                    smileyCenter.x, smileyCenter.y + 10.dp.toPx(),
                    smileyCenter.x + 7.dp.toPx(), smileyCenter.y + 4.dp.toPx()
                )
            }
            drawPath(smilePath, color = surface, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
        }

        // 4. Pill Capsule (mid-right)
        rotate(-12f, pivot = Offset(w * 0.88f, h * 0.38f)) {
            val pw = 32.dp.toPx()
            val ph = 15.dp.toPx()
            drawRoundRect(
                color = primary.copy(alpha = alpha),
                topLeft = Offset(w * 0.88f - pw / 2f, h * 0.38f - ph / 2f),
                size = Size(pw, ph),
                cornerRadius = CornerRadius(ph / 2f, ph / 2f)
            )
        }

        // 5. Starburst (bottom-left)
        drawStarburst(
            center = Offset(w * 0.15f, h * 0.84f),
            outerR = 19.dp.toPx(),
            innerR = 11.dp.toPx(),
            points = 7,
            rotationDeg = -6f,
            color = tertiary.copy(alpha = alpha)
        )

        // 6. 4-leaf Clover (bottom-right)
        val cloverCenter = Offset(w * 0.85f, h * 0.86f)
        val leafR = 8.5.dp.toPx()
        val leafOffset = 5.5.dp.toPx()
        rotate(12f, pivot = cloverCenter) {
            val c = secondary.copy(alpha = alpha)
            drawCircle(c, leafR, Offset(cloverCenter.x - leafOffset, cloverCenter.y - leafOffset))
            drawCircle(c, leafR, Offset(cloverCenter.x + leafOffset, cloverCenter.y - leafOffset))
            drawCircle(c, leafR, Offset(cloverCenter.x - leafOffset, cloverCenter.y + leafOffset))
            drawCircle(c, leafR, Offset(cloverCenter.x + leafOffset, cloverCenter.y + leafOffset))
        }
    }
}

private fun DrawScope.drawSparkle(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color
) {
    rotate(rotationDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - radius)
            quadraticTo(center.x + radius * 0.18f, center.y - radius * 0.18f, center.x + radius, center.y)
            quadraticTo(center.x + radius * 0.18f, center.y + radius * 0.18f, center.x, center.y + radius)
            quadraticTo(center.x - radius * 0.18f, center.y + radius * 0.18f, center.x - radius, center.y)
            quadraticTo(center.x - radius * 0.18f, center.y - radius * 0.18f, center.x, center.y - radius)
            close()
        }
        drawPath(path = path, color = color)
    }
}

private fun DrawScope.drawStarburst(
    center: Offset,
    outerR: Float,
    innerR: Float,
    points: Int,
    rotationDeg: Float,
    color: Color
) {
    rotate(rotationDeg, pivot = center) {
        val path = Path()
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = -PI / 2.0 + (2.0 * PI * i) / total
            val x = center.x + r * cos(angle).toFloat()
            val y = center.y + r * sin(angle).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = color)
    }
}

@Composable
private fun ExpressiveMascotIcon(
    mascot: LoadingMascot,
    size: Dp,
    modifier: Modifier = Modifier,
    invertedOnContainer: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val primary = cs.primary
    val primaryContainer = cs.primaryContainer
    val onPrimaryContainer = cs.onPrimaryContainer
    val secondaryContainer = if (invertedOnContainer) cs.surfaceContainerLowest else cs.secondaryContainer
    val onSecondaryContainer = cs.onSecondaryContainer
    val tertiary = cs.tertiary
    val onTertiary = cs.onTertiary
    val surfaceLowest = cs.surfaceContainerLowest

    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / 64f
        when (mascot) {
            LoadingMascot.SLEEPY -> {
                drawRoundRect(
                    color = secondaryContainer,
                    topLeft = Offset(8f * s, 10f * s),
                    size = Size(48f * s, 46f * s),
                    cornerRadius = CornerRadius(22f * s, 22f * s)
                )
                val leftEye = Path().apply {
                    moveTo(19f * s, 30f * s)
                    quadraticTo(23.5f * s, 34f * s, 28f * s, 30f * s)
                }
                val rightEye = Path().apply {
                    moveTo(36f * s, 30f * s)
                    quadraticTo(40.5f * s, 34f * s, 45f * s, 30f * s)
                }
                drawPath(leftEye, onSecondaryContainer, style = Stroke(3.5f * s, cap = StrokeCap.Round))
                drawPath(rightEye, onSecondaryContainer, style = Stroke(3.5f * s, cap = StrokeCap.Round))
                drawCircle(primary, 4.5f * s, Offset(32f * s, 42f * s))
                drawCircle(tertiary, 3.5f * s, Offset(50f * s, 14f * s))
                drawCircle(tertiary, 2f * s, Offset(56f * s, 8f * s))
            }

            LoadingMascot.PALETTE -> {
                drawCircle(color = secondaryContainer, radius = 23f * s, center = Offset(32f * s, 32f * s))
                drawCircle(color = surfaceLowest, radius = 7.5f * s, center = Offset(45f * s, 43f * s))
                drawCircle(primary, 4.5f * s, Offset(20f * s, 28f * s))
                drawCircle(tertiary, 4.5f * s, Offset(29f * s, 18f * s))
                drawCircle(primaryContainer, 4.5f * s, Offset(42f * s, 22f * s))
                drawCircle(onPrimaryContainer.copy(alpha = 0.75f), 4f * s, Offset(21f * s, 41f * s))
            }

            LoadingMascot.BOLT -> {
                drawRoundRect(
                    color = secondaryContainer,
                    topLeft = Offset(8f * s, 8f * s),
                    size = Size(48f * s, 48f * s),
                    cornerRadius = CornerRadius(20f * s, 20f * s)
                )
                val bolt = Path().apply {
                    moveTo(35f * s, 14f * s)
                    lineTo(20f * s, 35f * s)
                    lineTo(31f * s, 35f * s)
                    lineTo(28f * s, 50f * s)
                    lineTo(44f * s, 28f * s)
                    lineTo(33f * s, 28f * s)
                    close()
                }
                drawPath(bolt, primary)
                drawCircle(tertiary, 3f * s, Offset(48f * s, 18f * s))
                drawCircle(tertiary, 2.5f * s, Offset(16f * s, 46f * s))
            }

            LoadingMascot.ROCKET -> {
                val leftFin = Path().apply {
                    moveTo(21f * s, 28f * s)
                    lineTo(12f * s, 36f * s)
                    lineTo(12f * s, 42f * s)
                    lineTo(21f * s, 39f * s)
                    close()
                }
                val rightFin = Path().apply {
                    moveTo(43f * s, 28f * s)
                    lineTo(52f * s, 36f * s)
                    lineTo(52f * s, 42f * s)
                    lineTo(43f * s, 39f * s)
                    close()
                }
                drawPath(leftFin, tertiary)
                drawPath(rightFin, tertiary)

                val body = Path().apply {
                    moveTo(32f * s, 8f * s)
                    quadraticTo(21f * s, 18f * s, 21f * s, 36f * s)
                    lineTo(43f * s, 36f * s)
                    quadraticTo(43f * s, 18f * s, 32f * s, 8f * s)
                    close()
                }
                drawPath(body, primary)
                drawCircle(surfaceLowest, 5f * s, Offset(32f * s, 24f * s))
                drawRoundRect(
                    color = secondaryContainer,
                    topLeft = Offset(27f * s, 40f * s),
                    size = Size(10f * s, 14f * s),
                    cornerRadius = CornerRadius(5f * s, 5f * s)
                )
            }

            LoadingMascot.PARTY -> {
                drawCircle(tertiary, 22f * s, Offset(32f * s, 34f * s))
                val leftEye = Path().apply {
                    moveTo(21f * s, 30f * s)
                    quadraticTo(24f * s, 26f * s, 27f * s, 30f * s)
                }
                val rightEye = Path().apply {
                    moveTo(37f * s, 30f * s)
                    quadraticTo(40f * s, 26f * s, 43f * s, 30f * s)
                }
                val smile = Path().apply {
                    moveTo(22f * s, 39f * s)
                    quadraticTo(32f * s, 47f * s, 42f * s, 39f * s)
                }
                drawPath(leftEye, onTertiary, style = Stroke(3.5f * s, cap = StrokeCap.Round))
                drawPath(rightEye, onTertiary, style = Stroke(3.5f * s, cap = StrokeCap.Round))
                drawPath(smile, onTertiary, style = Stroke(3.5f * s, cap = StrokeCap.Round))

                rotate(-25f, pivot = Offset(16f * s, 12f * s)) {
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(12f * s, 10f * s),
                        size = Size(8f * s, 4f * s),
                        cornerRadius = CornerRadius(2f * s, 2f * s)
                    )
                }
                rotate(25f, pivot = Offset(50f * s, 10f * s)) {
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(46f * s, 8f * s),
                        size = Size(8f * s, 4f * s),
                        cornerRadius = CornerRadius(2f * s, 2f * s)
                    )
                }
                drawCircle(secondaryContainer, 2.5f * s, Offset(32f * s, 8f * s))
            }
        }
    }
}
