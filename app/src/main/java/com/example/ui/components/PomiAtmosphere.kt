package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

enum class AtmosphereMood {
    COOL_SKY,
    WARM_SUNSET,
    SOFT_LAVENDER
}

@Immutable
data class AtmosphereColors(
    val skyTop: Color,
    val skyMid: Color,
    val horizonGlow: Color,
    val cloudBack: Color,
    val cloudFront: Color,
    val cloudFloor: Color,
    val onSkyPrimary: Color,
    val onSkySecondary: Color
)

@Composable
fun rememberAtmosphereColors(mood: AtmosphereMood): AtmosphereColors {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    val targetTop = when (mood) {
        AtmosphereMood.COOL_SKY -> if (isDark) Color(0xFF0E1B36) else Color(0xFF3E87F6)
        AtmosphereMood.WARM_SUNSET -> if (isDark) Color(0xFF2D190E) else Color(0xFFEF8E3E)
        AtmosphereMood.SOFT_LAVENDER -> if (isDark) Color(0xFF19152E) else Color(0xFF5D7CF5)
    }
    val targetMid = when (mood) {
        AtmosphereMood.COOL_SKY -> if (isDark) Color(0xFF172B4D) else Color(0xFF8EC2FF)
        AtmosphereMood.WARM_SUNSET -> if (isDark) Color(0xFF3A2315) else Color(0xFFF6B97D)
        AtmosphereMood.SOFT_LAVENDER -> if (isDark) Color(0xFF231F3E) else Color(0xFFAEC0FF)
    }
    val targetHorizon = when (mood) {
        AtmosphereMood.COOL_SKY -> if (isDark) Color(0xFF232533) else Color(0xFFFCE9CF)
        AtmosphereMood.WARM_SUNSET -> if (isDark) Color(0xFF2B201B) else Color(0xFFFBE2C6)
        AtmosphereMood.SOFT_LAVENDER -> if (isDark) Color(0xFF242034) else Color(0xFFF9E6DA)
    }
    val targetCloudBack = if (isDark) Color(0xFF181D29).copy(alpha = 0.88f) else Color(0xFFFFFFFF).copy(alpha = 0.72f)
    val targetCloudFront = if (isDark) Color(0xFF151924) else Color(0xFFFFFFFF).copy(alpha = 0.96f)
    val targetCloudFloor = if (isDark) cs.background else Color(0xFFFFFFFF)

    val skyTop by animateColorAsState(targetTop, tween(450), label = "atmo_top")
    val skyMid by animateColorAsState(targetMid, tween(450), label = "atmo_mid")
    val horizonGlow by animateColorAsState(targetHorizon, tween(450), label = "atmo_horizon")
    val cloudBack by animateColorAsState(targetCloudBack, tween(450), label = "atmo_c_back")
    val cloudFront by animateColorAsState(targetCloudFront, tween(450), label = "atmo_c_front")
    val cloudFloor by animateColorAsState(targetCloudFloor, tween(450), label = "atmo_c_floor")

    return AtmosphereColors(
        skyTop = skyTop,
        skyMid = skyMid,
        horizonGlow = horizonGlow,
        cloudBack = cloudBack,
        cloudFront = cloudFront,
        cloudFloor = cloudFloor,
        onSkyPrimary = if (isDark) Color(0xFFF5F7FC) else Color(0xFFFFFFFF),
        onSkySecondary = if (isDark) Color(0xFFD0D8EC) else Color(0xFFFFFFFF).copy(alpha = 0.90f)
    )
}

/**
 * Full-bleed atmospheric sky-to-cream-horizon backdrop with gently drifting pillowy clouds at the base.
 * Directly captures the airy, serene aesthetic from the Pomi visual direction while supporting Light & Dark modes.
 */
@Composable
fun AtmosphericSkyCloudCanvas(
    mood: AtmosphereMood = AtmosphereMood.COOL_SKY,
    modifier: Modifier = Modifier,
    cloudStartFraction: Float = 0.52f,
    solidBottomFloor: Boolean = true
) {
    val colors = rememberAtmosphereColors(mood)
    val infiniteTransition = rememberInfiniteTransition(label = "sky_clouds_drift")
    val drift by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloud_drift_phase"
    )

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to colors.skyTop,
                    0.34f to colors.skyMid,
                    0.56f to colors.horizonGlow,
                    0.78f to colors.cloudFront,
                    1.0f to colors.cloudFloor
                )
            )
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * cloudStartFraction
            val shiftPx = drift * 12.dp.toPx()

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.horizonGlow.copy(alpha = 0.70f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, horizonY - h * 0.04f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.5f, horizonY - h * 0.04f)
            )

            val backPuffs = listOf(
                Triple(w * 0.12f - shiftPx * 0.6f, horizonY + h * 0.03f, w * 0.24f),
                Triple(w * 0.36f - shiftPx * 0.4f, horizonY - h * 0.01f, w * 0.26f),
                Triple(w * 0.64f + shiftPx * 0.4f, horizonY - h * 0.005f, w * 0.27f),
                Triple(w * 0.89f + shiftPx * 0.6f, horizonY + h * 0.035f, w * 0.24f)
            )
            backPuffs.forEach { (cx, cy, r) ->
                drawCircle(
                    color = colors.cloudBack,
                    radius = r,
                    center = Offset(cx, cy)
                )
            }

            val frontPuffs = listOf(
                Triple(w * 0.04f + shiftPx * 0.5f, horizonY + h * 0.08f, w * 0.24f),
                Triple(w * 0.26f + shiftPx * 0.7f, horizonY + h * 0.055f, w * 0.23f),
                Triple(w * 0.50f + shiftPx * 0.3f, horizonY + h * 0.045f, w * 0.25f),
                Triple(w * 0.74f - shiftPx * 0.6f, horizonY + h * 0.058f, w * 0.23f),
                Triple(w * 0.96f - shiftPx * 0.5f, horizonY + h * 0.08f, w * 0.24f)
            )
            frontPuffs.forEach { (cx, cy, r) ->
                drawCircle(
                    color = colors.cloudFront,
                    radius = r,
                    center = Offset(cx, cy)
                )
            }

            if (solidBottomFloor) {
                val floorTop = horizonY + h * 0.075f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.cloudFront.copy(alpha = 0.0f),
                            colors.cloudFront.copy(alpha = 0.96f),
                            colors.cloudFloor
                        ),
                        startY = floorTop - h * 0.06f,
                        endY = floorTop + h * 0.14f
                    ),
                    topLeft = Offset(0f, floorTop - h * 0.06f),
                    size = Size(w, h - (floorTop - h * 0.06f))
                )
            }
        }
    }
}

/**
 * Celebratory floating confetti burst rendered cleanly via Compose Canvas,
 * matching the cheerful confetti shower in the Pomi completion screen.
 */
@Composable
fun PomiCelebrationConfetti(
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pomi_confetti_loop")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_phase"
    )

    val specs = remember {
        listOf(
            ConfettiSpec(0.10f, 0.14f, 1.0f, 24f, Color(0xFF4F8FF7), true),
            ConfettiSpec(0.22f, 0.06f, 0.85f, -35f, Color(0xFFF6B93B), false),
            ConfettiSpec(0.33f, 0.20f, 1.15f, 45f, Color(0xFFFF6B81), true),
            ConfettiSpec(0.45f, 0.08f, 0.95f, -18f, Color(0xFF2ED573), false),
            ConfettiSpec(0.58f, 0.16f, 1.1f, 32f, Color(0xFF9B59B6), true),
            ConfettiSpec(0.71f, 0.07f, 0.9f, -42f, Color(0xFFFF9F43), true),
            ConfettiSpec(0.84f, 0.15f, 1.05f, 20f, Color(0xFF1E90FF), false),
            ConfettiSpec(0.92f, 0.24f, 0.88f, -26f, Color(0xFFFF4757), true),
            ConfettiSpec(0.17f, 0.34f, 0.92f, 52f, Color(0xFF1DD1A1), false),
            ConfettiSpec(0.78f, 0.32f, 1.02f, -38f, Color(0xFFFFD32A), true)
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        specs.forEachIndexed { idx, spec ->
            val driftOffset = sin((phase * 2.0 * PI + idx).toDouble()).toFloat() * 8.dp.toPx()
            val yProgress = ((spec.baseY + phase * spec.speed * 0.55f) % 0.85f)
            val cx = w * spec.xFraction + driftOffset
            val cy = h * yProgress
            val angle = spec.baseRotation + phase * 180f * if (idx % 2 == 0) 1f else -1f
            val alpha = (0.85f * intensity * (1f - (yProgress / 0.85f).coerceIn(0f, 1f) * 0.45f)).coerceIn(0f, 1f)

            rotate(degrees = angle, pivot = Offset(cx, cy)) {
                if (spec.isRibbon) {
                    val rw = 10.dp.toPx()
                    val rh = 4.5.dp.toPx()
                    drawRoundRect(
                        color = spec.color.copy(alpha = alpha),
                        topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
                        size = Size(rw, rh),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = spec.color.copy(alpha = alpha),
                        radius = 3.5.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

private data class ConfettiSpec(
    val xFraction: Float,
    val baseY: Float,
    val speed: Float,
    val baseRotation: Float,
    val color: Color,
    val isRibbon: Boolean
)

/**
 * Tactile high-contrast pill button inspired by the Pomi video:
 * solid obsidian ink in Light mode (or crisp primary Cobalt when accented), luminous Cobalt in Dark mode,
 * delicate top rim highlight, and responsive spring press-scale.
 */
@Composable
fun PomiPrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    useBrandPrimary: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val containerColor = when {
        useBrandPrimary -> cs.primary
        isDark -> cs.primary
        else -> Color(0xFF14161D)
    }
    val contentColor = when {
        useBrandPrimary -> cs.onPrimary
        isDark -> cs.onPrimary
        else -> Color.White
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.968f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pomi_pill_scale"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = cs.surfaceContainerHighest,
            disabledContentColor = cs.onSurfaceVariant.copy(alpha = 0.6f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.22f)
        ),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
        modifier = modifier
            .heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Clean elevated white/surface secondary pill button matching the Pomi "Continue with..." card buttons.
 */
@Composable
fun PomiSecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.972f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pomi_secondary_pill_scale"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(999.dp),
        color = if (isDark) cs.surfaceContainerHigh else Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = cs.outlineVariant.copy(alpha = if (isDark) 0.72f else 0.85f)
        ),
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(min = 50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = cs.onSurface,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
