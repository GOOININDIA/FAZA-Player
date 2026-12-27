package com.example.birthday

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ConfettiSpec(
    val xFraction: Float,
    val startOffset: Float,
    val speed: Float,
    val drift: Float,
    val widthDp: Float,
    val heightDp: Float,
    val spinSpeed: Float,
    val colorIndex: Int,
    val isCircle: Boolean
)

private data class BalloonSpec(
    val xFraction: Float,
    val startPhase: Float,
    val speed: Float,
    val swayAmplitude: Float,
    val radiusFactor: Float,
    val colorIndex: Int
)

private data class SparkleSpec(
    val xFraction: Float,
    val yFraction: Float,
    val phase: Float,
    val scale: Float
)

@Composable
fun BirthdayCelebrationOverlay(
    userName: String,
    turningAge: Int?,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var visible by remember { mutableStateOf(false) }
    val cardScale = remember { Animatable(0.86f) }
    val greetingBounce = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        visible = true
        cardScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
        greetingBounce.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
    }

    val colorScheme = MaterialTheme.colorScheme
    val celebrationColors = remember(colorScheme) {
        listOf(
            colorScheme.primary,
            colorScheme.tertiary,
            colorScheme.secondary,
            Color(0xFFFFB74D),
            Color(0xFFFF6F91),
            Color(0xFF4DD0E1)
        )
    }

    val confetti = remember {
        List(46) { idx ->
            val seed = (idx * 37 + 13) % 100
            ConfettiSpec(
                xFraction = (seed / 100f).coerceIn(0.03f, 0.97f),
                startOffset = ((idx * 23) % 100) / 100f,
                speed = 0.55f + (idx % 5) * 0.14f,
                drift = ((idx % 7) - 3) * 14f,
                widthDp = 6f + (idx % 4) * 2.5f,
                heightDp = 10f + (idx % 3) * 4f,
                spinSpeed = if (idx % 2 == 0) 360f else -280f,
                colorIndex = idx % 6,
                isCircle = idx % 5 == 0
            )
        }
    }

    val balloons = remember {
        listOf(
            BalloonSpec(0.11f, 0.10f, 0.45f, 18f, 1.0f, 0),
            BalloonSpec(0.24f, 0.62f, 0.38f, 14f, 0.82f, 4),
            BalloonSpec(0.76f, 0.34f, 0.42f, 20f, 0.92f, 1),
            BalloonSpec(0.89f, 0.78f, 0.48f, 15f, 1.05f, 3),
            BalloonSpec(0.50f, 0.46f, 0.34f, 12f, 0.78f, 5)
        )
    }

    val sparkles = remember {
        List(14) { idx ->
            SparkleSpec(
                xFraction = ((idx * 19 + 11) % 92 + 4) / 100f,
                yFraction = ((idx * 29 + 7) % 86 + 6) / 100f,
                phase = idx * 0.48f,
                scale = 0.65f + (idx % 4) * 0.25f
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "birthday_celebration_loop")
    val fallProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_fall"
    )
    val balloonProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "balloon_float"
    )
    val flamePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "candle_flicker"
    )
    val sparklePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_twinkle"
    )

    val safeName = remember(userName) {
        userName.trim().ifEmpty { "FAZA User" }.uppercase()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colorScheme.primaryContainer.copy(alpha = 0.96f),
                        colorScheme.surface.copy(alpha = 0.98f),
                        colorScheme.tertiaryContainer.copy(alpha = 0.96f)
                    )
                )
            )
            .testTag("birthday_celebration_overlay")
    ) {
        // Lightweight Canvas layer: floating balloons, sparkles & falling confetti
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Floating balloons behind card
            for (balloon in balloons) {
                val p = (balloonProgress * balloon.speed + balloon.startPhase) % 1f
                val baseX = size.width * balloon.xFraction
                val sway = sin(p * 2 * PI).toFloat() * balloon.swayAmplitude
                val cx = baseX + sway
                val cy = size.height * (1.18f - p * 1.42f)
                val r = (size.minDimension * 0.068f) * balloon.radiusFactor
                val color = celebrationColors[balloon.colorIndex % celebrationColors.size]
                drawBalloon(Offset(cx, cy), r, color, colorScheme.onSurface.copy(alpha = 0.25f))
            }

            // Sparkling four-point stars
            for (sp in sparkles) {
                val twinkle = ((sin(sparklePhase + sp.phase) + 1f) / 2f).coerceIn(0.15f, 1f)
                val center = Offset(size.width * sp.xFraction, size.height * sp.yFraction)
                val arm = (10.dp.toPx() * sp.scale) * (0.55f + twinkle * 0.6f)
                drawSparkle(center, arm, colorScheme.primary.copy(alpha = twinkle * 0.7f))
            }

            // Confetti pieces
            for (piece in confetti) {
                val p = (fallProgress * piece.speed + piece.startOffset) % 1f
                val cx = size.width * piece.xFraction + sin(p * 2 * PI).toFloat() * piece.drift
                val cy = size.height * (-0.08f + p * 1.16f)
                val angle = p * piece.spinSpeed
                val color = celebrationColors[piece.colorIndex % celebrationColors.size].copy(alpha = 0.88f)
                if (piece.isCircle) {
                    drawCircle(
                        color = color,
                        radius = piece.widthDp.dp.toPx() * 0.5f,
                        center = Offset(cx, cy)
                    )
                } else {
                    rotate(degrees = angle, pivot = Offset(cx, cy)) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(cx - piece.widthDp.dp.toPx() / 2f, cy - piece.heightDp.dp.toPx() / 2f),
                            size = Size(piece.widthDp.dp.toPx(), piece.heightDp.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
            }
        }

        // Foreground Material 3 Celebration Card
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(420)) + slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                initialOffsetY = { it / 4 }
            ),
            exit = fadeOut(tween(240)),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, colorScheme.primary.copy(alpha = 0.30f)),
                    tonalElevation = 8.dp,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .graphicsLayer {
                            scaleX = cardScale.value
                            scaleY = cardScale.value
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Animated Cake with flickering candles
                        BirthdayCakeAnimation(
                            flamePhase = flamePhase,
                            primaryColor = colorScheme.primary,
                            tertiaryColor = colorScheme.tertiary,
                            frostingColor = colorScheme.surfaceContainerHighest,
                            cakeBaseColor = colorScheme.secondaryContainer,
                            modifier = Modifier
                                .size(width = 176.dp, height = 148.dp)
                                .testTag("birthday_cake_animation")
                        )

                        if (turningAge != null && turningAge > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.birthday_turning_age, turningAge),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Animated personalized greeting text
                        Text(
                            text = "HAPPY BIRTHDAY, $safeName! \uD83C\uDF82\uD83C\uDF89",
                            fontFamily = OutfitFontFamily,
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .graphicsLayer {
                                    val pulse = 1f + sin(sparklePhase).toFloat() * 0.025f
                                    scaleX = pulse * (0.92f + 0.08f * greetingBounce.value)
                                    scaleY = pulse * (0.92f + 0.08f * greetingBounce.value)
                                }
                                .testTag("birthday_greeting_title")
                        )

                        Text(
                            text = stringResource(R.string.birthday_wish_message),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 23.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("birthday_dismiss_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Celebration,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = stringResource(R.string.birthday_dismiss_cta),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BirthdayCakeAnimation(
    flamePhase: Float,
    primaryColor: Color,
    tertiaryColor: Color,
    frostingColor: Color,
    cakeBaseColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Warm glow behind candles
        val glowPulse = 0.22f + ((sin(flamePhase) + 1f) * 0.08f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFD54F).copy(alpha = glowPulse), Color.Transparent),
                center = Offset(w / 2f, h * 0.28f),
                radius = w * 0.34f
            ),
            radius = w * 0.34f,
            center = Offset(w / 2f, h * 0.28f)
        )

        // Cake plate
        drawRoundRect(
            color = frostingColor,
            topLeft = Offset(w * 0.08f, h * 0.87f),
            size = Size(w * 0.84f, h * 0.07f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )

        // Bottom cake tier
        drawRoundRect(
            color = cakeBaseColor,
            topLeft = Offset(w * 0.16f, h * 0.62f),
            size = Size(w * 0.68f, h * 0.26f),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )

        // Bottom frosting stripe
        drawRoundRect(
            color = primaryColor.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.16f, h * 0.62f),
            size = Size(w * 0.68f, h * 0.075f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )

        // Top cake tier
        drawRoundRect(
            color = tertiaryColor.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.26f, h * 0.42f),
            size = Size(w * 0.48f, h * 0.21f),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )

        // Frosting drips on top tier
        val dripColor = Color.White.copy(alpha = 0.92f)
        drawRoundRect(
            color = dripColor,
            topLeft = Offset(w * 0.26f, h * 0.42f),
            size = Size(w * 0.48f, h * 0.065f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        val dripCount = 5
        for (i in 0 until dripCount) {
            val dx = w * (0.31f + i * 0.095f)
            val dripLen = h * (if (i % 2 == 0) 0.075f else 0.048f)
            drawRoundRect(
                color = dripColor,
                topLeft = Offset(dx - 5.dp.toPx(), h * 0.45f),
                size = Size(10.dp.toPx(), dripLen),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
        }

        // Cute sprinkles on bottom tier
        val sprinkleColors = listOf(primaryColor, Color(0xFFFFCA28), Color(0xFF4DD0E1), tertiaryColor)
        for (i in 0 until 6) {
            val sx = w * (0.24f + i * 0.105f)
            val sy = h * (if (i % 2 == 0) 0.76f else 0.80f)
            drawCircle(
                color = sprinkleColors[i % sprinkleColors.size],
                radius = 3.dp.toPx(),
                center = Offset(sx, sy)
            )
        }

        // 3 Candles with animated flickering flames
        val candleXs = listOf(w * 0.37f, w * 0.50f, w * 0.63f)
        candleXs.forEachIndexed { idx, cx ->
            val candleW = 8.dp.toPx()
            val candleH = h * (if (idx == 1) 0.18f else 0.145f)
            val candleTop = h * 0.42f - candleH
            drawRoundRect(
                color = if (idx == 1) primaryColor else Color(0xFFFFF8E1),
                topLeft = Offset(cx - candleW / 2f, candleTop),
                size = Size(candleW, candleH + 2.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // Flame sway & flicker
            val sway = sin(flamePhase + idx * 1.1f).toFloat() * 2.2.dp.toPx()
            val flameH = (16.dp.toPx() + sin(flamePhase * 2f + idx).toFloat() * 2.5.dp.toPx())
            val flameCenter = Offset(cx + sway * 0.5f, candleTop - flameH * 0.55f)
            val flamePath = Path().apply {
                moveTo(cx + sway, candleTop - flameH)
                quadraticTo(cx + 8.dp.toPx(), candleTop - flameH * 0.3f, cx, candleTop - 1.dp.toPx())
                quadraticTo(cx - 8.dp.toPx(), candleTop - flameH * 0.3f, cx + sway, candleTop - flameH)
                close()
            }
            drawPath(path = flamePath, color = Color(0xFFFF9800))
            drawCircle(
                color = Color(0xFFFFF59D),
                radius = 3.2.dp.toPx(),
                center = Offset(flameCenter.x, candleTop - 5.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawBalloon(
    center: Offset,
    radius: Float,
    color: Color,
    stringColor: Color
) {
    // String
    val stringPath = Path().apply {
        moveTo(center.x, center.y + radius * 1.18f)
        cubicTo(
            center.x - radius * 0.35f, center.y + radius * 1.8f,
            center.x + radius * 0.35f, center.y + radius * 2.4f,
            center.x, center.y + radius * 3.1f
        )
    }
    drawPath(path = stringPath, color = stringColor, style = Stroke(width = 1.4.dp.toPx()))

    // Knot
    val knot = Path().apply {
        moveTo(center.x - radius * 0.14f, center.y + radius * 1.24f)
        lineTo(center.x + radius * 0.14f, center.y + radius * 1.24f)
        lineTo(center.x, center.y + radius * 1.08f)
        close()
    }
    drawPath(knot, color = color.copy(alpha = 0.85f))

    // Oval body
    drawOval(
        color = color.copy(alpha = 0.72f),
        topLeft = Offset(center.x - radius * 0.92f, center.y - radius * 1.1f),
        size = Size(radius * 1.84f, radius * 2.2f)
    )

    // Highlight gloss
    drawOval(
        color = Color.White.copy(alpha = 0.38f),
        topLeft = Offset(center.x - radius * 0.48f, center.y - radius * 0.72f),
        size = Size(radius * 0.36f, radius * 0.62f)
    )
}

private fun DrawScope.drawSparkle(center: Offset, arm: Float, color: Color) {
    val inner = arm * 0.24f
    val path = Path().apply {
        moveTo(center.x, center.y - arm)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + arm, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + arm)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - arm, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
