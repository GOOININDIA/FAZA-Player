package com.example.ai.ui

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val HoloCyan = Color(0xFF22D3EE)
private val HoloBlue = Color(0xFF3B82F6)
private val HoloViolet = Color(0xFF8B5CF6)
private val HoloPink = Color(0xFFF472B6)
private val HoloGold = Color(0xFFFCD34D)

/**
 * Animated iridescent FAZA Ai cloud emblem with flowing holographic gradients
 * (cyan, violet, pink, blue, soft gold), floating particles, glowing edges, and
 * breathing / thinking pulse animations with fluid hover and tap feedback.
 */
@Composable
fun FazaAiCloudEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    isThinking: Boolean = false,
    showParticles: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    var tapSpinTick by remember { mutableIntStateOf(0) }

    val interactiveScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.91f
            isHovered -> 1.06f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "faza_ai_emblem_scale"
    )

    val tapBurstAngle by animateFloatAsState(
        targetValue = tapSpinTick * 360f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "faza_ai_emblem_tap_burst"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "faza_ai_cloud_motion")
    val gradientOrbit by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isThinking) 2500 else 6400,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_gradient_orbit"
    )
    val breathingPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isThinking) 920 else 2500,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloud_breathing"
    )
    val particleDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isThinking) 3100 else 7200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_particles"
    )

    val containerModifier = modifier
        .then(
            if (onClick != null) {
                Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = false),
                        role = Role.Button
                    ) {
                        tapSpinTick++
                        onClick()
                    }
            } else {
                Modifier
            }
        )
        .semantics {
            contentDescription = if (isThinking) {
                "FAZA Ai animated cloud emblem thinking"
            } else {
                "FAZA Ai iridescent cloud emblem"
            }
        }
        .testTag("faza_ai_cloud_emblem")

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    val pulse = if (isThinking) 1f + 0.055f * breathingPhase else 1f + 0.025f * breathingPhase
                    scaleX = interactiveScale * pulse
                    scaleY = interactiveScale * pulse
                }
        ) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val floatY = (breathingPhase - 0.5f) * (if (isThinking) 4.dp.toPx() else 2.4.dp.toPx())
            val cy = h * 0.54f + floatY
            val orbitAngle = gradientOrbit + Math.toRadians(tapBurstAngle.toDouble()).toFloat()

            // Soft holographic breathing aura
            val auraAlpha = if (isThinking) {
                0.42f + 0.24f * breathingPhase
            } else {
                (if (isDark) 0.34f else 0.28f) + 0.10f * breathingPhase
            }
            val auraCenterA = Offset(
                cx + cos(orbitAngle) * w * 0.14f,
                cy + sin(orbitAngle) * h * 0.10f
            )
            val auraCenterB = Offset(
                cx - cos(orbitAngle) * w * 0.14f,
                cy - sin(orbitAngle) * h * 0.08f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HoloCyan.copy(alpha = auraAlpha),
                        HoloViolet.copy(alpha = auraAlpha * 0.65f),
                        Color.Transparent
                    ),
                    center = auraCenterA,
                    radius = w * 0.54f
                ),
                radius = w * 0.54f,
                center = auraCenterA
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        HoloPink.copy(alpha = auraAlpha * 0.85f),
                        HoloGold.copy(alpha = auraAlpha * 0.50f),
                        Color.Transparent
                    ),
                    center = auraCenterB,
                    radius = w * 0.46f
                ),
                radius = w * 0.46f,
                center = auraCenterB
            )

            // Sculpted volumetric 4-lobe futuristic cloud silhouette
            fun buildCloudPath(scale: Float): Path {
                val cw = w * 0.74f * scale
                val ch = h * 0.52f * scale
                val left = cx - cw * 0.5f
                val bottom = cy + ch * 0.36f
                return Path().apply {
                    moveTo(left + cw * 0.20f, bottom)
                    cubicTo(
                        left - cw * 0.02f, bottom,
                        left - cw * 0.04f, bottom - ch * 0.54f,
                        left + cw * 0.20f, bottom - ch * 0.56f
                    )
                    cubicTo(
                        left + cw * 0.24f, bottom - ch * 0.94f,
                        left + cw * 0.62f, bottom - ch * 1.02f,
                        left + cw * 0.72f, bottom - ch * 0.68f
                    )
                    cubicTo(
                        left + cw * 0.92f, bottom - ch * 0.72f,
                        left + cw * 1.06f, bottom - ch * 0.42f,
                        left + cw * 0.98f, bottom - ch * 0.16f
                    )
                    cubicTo(
                        left + cw * 0.95f, bottom,
                        left + cw * 0.84f, bottom,
                        left + cw * 0.76f, bottom
                    )
                    close()
                }
            }

            val outerGlowPath = buildCloudPath(scale = 1.06f)
            val cloudPath = buildCloudPath(scale = 1.0f)

            drawPath(
                path = outerGlowPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        HoloCyan.copy(alpha = if (isDark) 0.42f else 0.35f),
                        HoloViolet.copy(alpha = if (isDark) 0.40f else 0.30f),
                        HoloPink.copy(alpha = if (isDark) 0.38f else 0.30f),
                        HoloGold.copy(alpha = if (isDark) 0.36f else 0.28f)
                    ),
                    start = Offset(cx + cos(orbitAngle) * w * 0.45f, cy - sin(orbitAngle) * h * 0.35f),
                    end = Offset(cx - cos(orbitAngle) * w * 0.45f, cy + sin(orbitAngle) * h * 0.35f)
                )
            )

            val gradStart = Offset(
                cx + cos(orbitAngle) * w * 0.42f,
                cy + sin(orbitAngle) * h * 0.30f
            )
            val gradEnd = Offset(
                cx - cos(orbitAngle) * w * 0.42f,
                cy - sin(orbitAngle) * h * 0.30f
            )
            drawPath(
                path = cloudPath,
                brush = Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(HoloCyan, HoloBlue, HoloViolet, HoloPink, HoloGold.copy(alpha = 0.92f))
                    } else {
                        listOf(
                            Color(0xFF06B6D4),
                            Color(0xFF3B82F6),
                            Color(0xFF8B5CF6),
                            Color(0xFFEC4899),
                            Color(0xFFF59E0B)
                        )
                    },
                    start = gradStart,
                    end = gradEnd
                )
            )

            drawPath(
                path = cloudPath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.42f else 0.56f),
                        HoloGold.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx - w * 0.12f, cy - h * 0.14f),
                    radius = w * 0.44f
                )
            )

            // Crisp luminous glowing rim stroke
            drawPath(
                path = cloudPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        HoloCyan.copy(alpha = 0.85f),
                        HoloPink.copy(alpha = 0.82f),
                        HoloGold.copy(alpha = 0.90f)
                    ),
                    start = gradEnd,
                    end = gradStart
                ),
                style = Stroke(
                    width = (w * 0.028f).coerceIn(1.3.dp.toPx(), 2.8.dp.toPx()),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Neural bar motif inside cloud
            val glyphAlpha = if (isThinking) 0.96f else 0.88f
            val dotW = w * 0.055f
            val dotH = (h * 0.095f * (if (isThinking) 0.65f + 0.45f * breathingPhase else 1f))
                .coerceAtLeast(dotW)
            drawRoundRect(
                color = Color.White.copy(alpha = glyphAlpha),
                topLeft = Offset(cx - w * 0.11f - dotW / 2f, cy - dotH * 0.45f),
                size = Size(dotW, dotH),
                cornerRadius = CornerRadius(dotW / 2f, dotW / 2f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = glyphAlpha),
                topLeft = Offset(cx + w * 0.01f - dotW / 2f, cy - dotH * 0.62f),
                size = Size(dotW, dotH * 1.25f),
                cornerRadius = CornerRadius(dotW / 2f, dotW / 2f)
            )
            drawRoundRect(
                color = HoloGold.copy(alpha = glyphAlpha),
                topLeft = Offset(cx + w * 0.13f - dotW / 2f, cy - dotH * 0.45f),
                size = Size(dotW, dotH),
                cornerRadius = CornerRadius(dotW / 2f, dotW / 2f)
            )

            // Floating holographic particles
            if (showParticles && w >= 36.dp.toPx()) {
                val particleSpecs = listOf(
                    Triple(0.0f, 0.44f, HoloCyan),
                    Triple(1.55f, 0.46f, HoloPink),
                    Triple(3.15f, 0.45f, HoloGold),
                    Triple(4.70f, 0.43f, HoloViolet)
                )
                particleSpecs.forEachIndexed { idx, (baseAngle, radiusFactor, color) ->
                    val angle = baseAngle + particleDrift * (if (idx % 2 == 0) 1f else -0.75f)
                    val px = cx + cos(angle) * w * radiusFactor
                    val py = cy + sin(angle) * h * (radiusFactor * 0.78f) - h * 0.04f
                    val pRadius = (w * (0.022f + 0.010f * sin(particleDrift + idx)))
                        .coerceIn(1.3.dp.toPx(), 3.4.dp.toPx())
                    drawCircle(
                        color = color.copy(alpha = if (isThinking) 0.95f else 0.76f),
                        radius = pRadius,
                        center = Offset(px, py)
                    )
                }
            }
        }
    }
}

@Composable
fun FazaAiBrandHeader(
    isThinking: Boolean,
    statusBadgeLabel: String,
    isReady: Boolean,
    emblemSize: Dp = 74.dp,
    onBadgeClick: (() -> Unit)? = null,
    onEmblemClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    val titleBrush = remember(isDark) {
        Brush.horizontalGradient(
            colors = if (isDark) {
                listOf(HoloCyan, HoloViolet, HoloPink, HoloGold)
            } else {
                listOf(Color(0xFF0284C7), Color(0xFF6D28D9), Color(0xFFDB2777))
            }
        )
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        FazaAiCloudEmblem(
            size = emblemSize,
            isThinking = isThinking,
            onClick = onEmblemClick
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "FAZA Ai",
                    style = TextStyle(
                        brush = titleBrush,
                        fontFamily = BoldHeadingFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        letterSpacing = 0.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isDark) HoloViolet.copy(alpha = 0.22f) else Color(0xFFEEF2FF),
                    border = BorderStroke(
                        1.dp,
                        if (isDark) HoloCyan.copy(alpha = 0.42f) else Color(0xFF8B5CF6).copy(alpha = 0.30f)
                    ),
                    modifier = Modifier
                        .then(
                            if (onBadgeClick != null) {
                                Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onBadgeClick)
                            } else {
                                Modifier
                            }
                        )
                        .testTag("faza_ai_status_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isThinking -> HoloGold
                                        isReady -> Color(0xFF10B981)
                                        else -> Color(0xFFF59E0B)
                                    }
                                )
                        )
                        Text(
                            text = if (isThinking) "THINKING" else statusBadgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SplineSansMonoFamily,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Text(
                text = "Your Intelligence. Your Creative Universe.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                ),
                color = cs.onSurfaceVariant,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FazaAiTypingIndicator(
    statusText: String? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "faza_ai_typing")
    val dotPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "typing_dot_phase"
    )

    val dotColors = listOf(HoloCyan, HoloViolet, HoloPink)

    Row(
        modifier = modifier.testTag("faza_ai_typing_indicator"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            dotColors.forEachIndexed { idx, color ->
                val wave = (sin(dotPhase - idx * 0.9f) + 1f) * 0.5f
                val dotSize = (6f + 3f * wave).dp
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.55f + 0.45f * wave))
                )
            }
        }
        Text(
            text = statusText?.takeIf { it.isNotBlank() } ?: "FAZA Ai is thinking…",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Medium
            ),
            color = cs.onSurfaceVariant,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Ellipsis
        )
    }
}
