package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class AmbientParticle(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val driftAmplitude: Float,
    val phase: Float,
    val isSparkle: Boolean,
    val toneSlot: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FazaPlayer2ComingSoonCard(
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.45f
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    // Entrance reveal triggered whenever About & Update is opened
    var entered by remember { mutableStateOf(false) }
    var tapPulseToken by remember { mutableIntStateOf(0) }
    var showStayTunedHint by remember { mutableStateOf(false) }
    val shockwave = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        entered = true
    }

    LaunchedEffect(tapPulseToken) {
        if (tapPulseToken > 0) {
            showStayTunedHint = true
            shockwave.snapTo(0f)
            shockwave.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
            )
            delay(2200L)
            showStayTunedHint = false
        }
    }

    val entranceAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "v2_card_alpha"
    )
    val entranceScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.93f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "v2_card_scale"
    )
    val entranceOffsetPx by animateFloatAsState(
        targetValue = if (entered) 0f else with(density) { 20.dp.toPx() },
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "v2_card_offset"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.978f else 1f,
        animationSpec = spring(
            dampingRatio = 0.6f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "v2_press_scale"
    )

    // Lightweight continuous motion drivers
    val infiniteTransition = rememberInfiniteTransition(label = "v2_ambient_motion")
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "v2_particles"
    )
    val borderSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "v2_border_sweep"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "v2_glow_pulse"
    )
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "v2_text_shimmer"
    )
    val badgePulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "v2_dot_pulse"
    )

    // Deterministic lightweight particles (no allocation inside draw loop)
    val particles = remember {
        listOf(
            AmbientParticle(0.08f, 0.12f, 1.0f, 2.2f, 0.025f, 0.2f, false, 0),
            AmbientParticle(0.16f, 0.68f, 1.0f, 3.8f, 0.018f, 1.4f, true, 1),
            AmbientParticle(0.24f, 0.34f, 2.0f, 1.8f, 0.020f, 2.8f, false, 2),
            AmbientParticle(0.32f, 0.85f, 1.0f, 2.6f, 0.016f, 0.9f, false, 0),
            AmbientParticle(0.42f, 0.22f, 1.0f, 3.2f, 0.022f, 3.7f, true, 2),
            AmbientParticle(0.51f, 0.56f, 2.0f, 1.7f, 0.014f, 4.9f, false, 1),
            AmbientParticle(0.60f, 0.78f, 1.0f, 2.9f, 0.024f, 1.8f, true, 0),
            AmbientParticle(0.68f, 0.18f, 1.0f, 2.1f, 0.019f, 5.1f, false, 1),
            AmbientParticle(0.76f, 0.62f, 2.0f, 3.5f, 0.015f, 2.3f, true, 2),
            AmbientParticle(0.84f, 0.40f, 1.0f, 2.4f, 0.021f, 0.5f, false, 0),
            AmbientParticle(0.91f, 0.82f, 1.0f, 3.1f, 0.018f, 4.1f, true, 1),
            AmbientParticle(0.13f, 0.90f, 1.0f, 2.0f, 0.017f, 3.1f, false, 2),
            AmbientParticle(0.47f, 0.95f, 1.0f, 2.5f, 0.019f, 5.8f, false, 0),
            AmbientParticle(0.88f, 0.12f, 2.0f, 2.0f, 0.015f, 2.0f, true, 2)
        )
    }

    val cardShape = RoundedCornerShape(28.dp)
    val baseSurface = if (isDark) cs.surfaceContainerHigh else cs.surfaceContainerLow
    val cardBorderBrush = Brush.linearGradient(
        colors = listOf(
            cs.primary.copy(alpha = 0.28f + 0.42f * glowPulse),
            cs.tertiary.copy(alpha = 0.62f),
            cs.secondary.copy(alpha = 0.34f),
            cs.primary.copy(alpha = 0.25f)
        ),
        start = Offset(
            x = -200f + borderSweep * 900f,
            y = -80f + sin(borderSweep * 2f * PI.toFloat()) * 140f
        ),
        end = Offset(
            x = 260f + borderSweep * 900f,
            y = 420f
        )
    )

    val cdText = stringResource(R.string.faza_v2_card_cd)
    val comingSoonText = stringResource(R.string.faza_v2_coming_soon)

    val primaryColor = cs.primary
    val secondaryColor = cs.secondary
    val tertiaryColor = cs.tertiary
    val primaryContainerColor = cs.primaryContainer
    val tertiaryContainerColor = cs.tertiaryContainer

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            tapPulseToken += 1
        },
        interactionSource = interactionSource,
        shape = cardShape,
        color = baseSurface,
        border = BorderStroke(1.5.dp, cardBorderBrush),
        tonalElevation = if (isDark) 6.dp else 3.dp,
        shadowElevation = if (isDark) 8.dp else 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = entranceAlpha
                scaleX = entranceScale * pressScale
                scaleY = entranceScale * pressScale
                translationY = entranceOffsetPx
            }
            .semantics(mergeDescendants = true) {
                contentDescription = cdText
            }
            .testTag("about_v2_coming_soon_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Animated gradient backdrop, halo rings, sweeping beam, floating particles & tap shockwave
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                // Base subtle diagonal wash derived from Material 3 theme colors
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            primaryContainerColor.copy(alpha = if (isDark) 0.42f else 0.56f),
                            tertiaryContainerColor.copy(alpha = if (isDark) 0.24f else 0.36f),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )

                // Drifting ambient radial orb (top-right)
                val orb1X = w * (0.80f + 0.08f * sin(particlePhase * 2f * PI.toFloat()))
                val orb1Y = h * (0.20f + 0.08f * cos(particlePhase * 2f * PI.toFloat()))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = (if (isDark) 0.32f else 0.22f) * (0.8f + 0.2f * glowPulse)),
                            Color.Transparent
                        ),
                        center = Offset(orb1X, orb1Y),
                        radius = w * 0.56f
                    ),
                    center = Offset(orb1X, orb1Y),
                    radius = w * 0.56f
                )

                // Drifting ambient radial orb (bottom-left)
                val orb2X = w * (0.18f + 0.09f * cos(particlePhase * 2f * PI.toFloat()))
                val orb2Y = h * (0.84f - 0.06f * sin(particlePhase * 2f * PI.toFloat()))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tertiaryColor.copy(alpha = (if (isDark) 0.28f else 0.19f) * (0.75f + 0.25f * glowPulse)),
                            Color.Transparent
                        ),
                        center = Offset(orb2X, orb2Y),
                        radius = w * 0.50f
                    ),
                    center = Offset(orb2X, orb2Y),
                    radius = w * 0.50f
                )

                // Subtle futuristic halo rings centered behind headline
                val haloCenter = Offset(w * 0.5f, h * 0.42f)
                val minSide = minOf(w, h)
                drawCircle(
                    color = primaryColor.copy(alpha = 0.09f + 0.06f * glowPulse),
                    radius = minSide * 0.48f,
                    center = haloCenter,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawCircle(
                    color = tertiaryColor.copy(alpha = 0.07f + 0.04f * glowPulse),
                    radius = minSide * 0.72f,
                    center = haloCenter,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Subtle sweeping highlight sheen
                val sheenX = -w * 0.4f + borderSweep * (w * 1.8f)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (isDark) 0.055f else 0.22f),
                            Color.Transparent
                        ),
                        start = Offset(sheenX - w * 0.18f, 0f),
                        end = Offset(sheenX + w * 0.18f, h)
                    )
                )

                // Floating luminous particles & tiny sparkles
                val boost = if (shockwave.value > 0f && shockwave.value < 1f) {
                    1f + (1f - shockwave.value) * 0.8f
                } else {
                    1f
                }
                particles.forEach { p ->
                    val yProgress = (p.yOffset - particlePhase * p.speed + 4f) % 1f
                    val px = w * (p.xFraction + sin((particlePhase * 2f * PI + p.phase).toDouble()).toFloat() * p.driftAmplitude)
                    val py = h * yProgress
                    val twinkle = 0.45f + 0.55f * (0.5f + 0.5f * sin((particlePhase * 6f * PI + p.phase).toDouble()).toFloat())
                    val alpha = (if (isDark) 0.48f else 0.34f) * twinkle * boost.coerceAtMost(1.3f)
                    val tint = when (p.toneSlot) {
                        0 -> primaryColor
                        1 -> tertiaryColor
                        else -> secondaryColor
                    }.copy(alpha = alpha.coerceIn(0f, 0.85f))
                    val r = p.radiusDp.dp.toPx()
                    if (p.isSparkle) {
                        drawMiniSparkle(Offset(px, py), r * 1.25f, tint)
                    } else {
                        drawCircle(color = tint, radius = r, center = Offset(px, py))
                    }
                }

                // Interactive radial shockwave burst on tap
                val sw = shockwave.value
                if (sw > 0f && sw < 1f) {
                    drawCircle(
                        color = primaryColor.copy(alpha = (1f - sw) * 0.45f),
                        radius = w * (0.12f + sw * 0.72f),
                        center = Offset(w * 0.5f, h * 0.5f),
                        style = Stroke(width = (3.dp.toPx() * (1f - sw)).coerceAtLeast(1f))
                    )
                    drawCircle(
                        color = tertiaryColor.copy(alpha = (1f - sw) * 0.30f),
                        radius = w * (0.04f + sw * 0.52f),
                        center = Offset(w * 0.5f, h * 0.5f),
                        style = Stroke(width = (2.dp.toPx() * (1f - sw)).coerceAtLeast(1f))
                    )
                }
            }

            // Content Column
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Eyebrow status chip with pulsing indicator dot
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cs.surface.copy(alpha = if (isDark) 0.58f else 0.78f),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .graphicsLayer {
                                    scaleX = badgePulseScale
                                    scaleY = badgePulseScale
                                }
                                .clip(CircleShape)
                                .background(cs.primary)
                        )
                        Text(
                            text = stringResource(R.string.faza_v2_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = cs.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Title with futuristic accent emblem
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                val s = 0.94f + 0.10f * glowPulse
                                scaleX = s
                                scaleY = s
                            }
                    )
                    Text(
                        text = stringResource(R.string.faza_v2_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = cs.onSurface,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Glowing "🚀 COMING SOON" pill centerpiece with shimmering gradient text
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    // Soft radial glow halo behind badge
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                val g = 0.98f + 0.06f * glowPulse
                                scaleX = g * 1.06f
                                scaleY = g * 1.24f
                                alpha = 0.28f + 0.28f * glowPulse
                            }
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        cs.primary.copy(alpha = 0.55f),
                                        cs.tertiary.copy(alpha = 0.28f),
                                        Color.Transparent
                                    )
                                ),
                                shape = RoundedCornerShape(999.dp)
                            )
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cs.primaryContainer.copy(alpha = if (isDark) 0.72f else 0.88f),
                        border = BorderStroke(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    cs.primary.copy(alpha = 0.45f + 0.45f * glowPulse),
                                    cs.tertiary.copy(alpha = 0.75f),
                                    cs.primary.copy(alpha = 0.45f + 0.45f * glowPulse)
                                )
                            )
                        )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            // Subtle pulsing glow underlay for crisp cross-API glow effect
                            Text(
                                text = comingSoonText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.6.sp
                                ),
                                color = cs.primary.copy(alpha = 0.22f + 0.28f * glowPulse),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = 1.02f + 0.025f * glowPulse
                                    scaleY = 1.02f + 0.025f * glowPulse
                                }
                            )
                            // Shimmering foreground text
                            val shimmerBrush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.0f to cs.primary,
                                    (shimmerShift - 0.22f).coerceIn(0f, 1f) to cs.primary,
                                    shimmerShift.coerceIn(0f, 1f) to if (isDark) cs.onPrimaryContainer else cs.tertiary,
                                    (shimmerShift + 0.22f).coerceIn(0f, 1f) to cs.primary,
                                    1.0f to cs.primary
                                )
                            )
                            Text(
                                text = comingSoonText,
                                style = TextStyle(
                                    brush = shimmerBrush,
                                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                                    lineHeight = MaterialTheme.typography.titleMedium.lineHeight,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.6.sp
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Excitement tagline
                Text(
                    text = stringResource(R.string.faza_v2_tagline),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = cs.onSurface.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Animated upcoming version & build badges (strictly separate from installed build)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UpcomingMetaPill(
                        icon = Icons.Rounded.NewReleases,
                        text = stringResource(R.string.faza_v2_version_code),
                        accent = cs.primary,
                        glowPulse = glowPulse,
                        isDark = isDark
                    )
                    UpcomingMetaPill(
                        icon = Icons.Rounded.Verified,
                        text = stringResource(R.string.faza_v2_build_type),
                        accent = cs.tertiary,
                        glowPulse = 1f - (glowPulse - 0.35f) * 0.4f,
                        isDark = isDark
                    )
                }

                // Subtle feedback message on tap (no dead link or unavailable download redirect)
                AnimatedVisibility(
                    visible = showStayTunedHint,
                    enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.94f),
                    exit = fadeOut(tween(300))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = cs.surface.copy(alpha = if (isDark) 0.68f else 0.86f),
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = stringResource(R.string.faza_v2_tap_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingMetaPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    accent: Color,
    glowPulse: Float,
    isDark: Boolean
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surface.copy(alpha = if (isDark) 0.66f else 0.86f),
        border = BorderStroke(
            width = 1.dp,
            color = accent.copy(alpha = (0.28f + 0.30f * glowPulse).coerceIn(0f, 1f))
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun DrawScope.drawMiniSparkle(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
