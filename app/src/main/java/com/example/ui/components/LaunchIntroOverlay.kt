package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.InstrumentSansFamily
import com.example.ui.theme.MulishFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-screen launch intro animation shown strictly once when the user opens FAZA Player.
 * Uses GPU-accelerated graphicsLayer transforms and critically-damped motion for smooth 60/120fps playback.
 */
@Composable
fun LaunchIntroOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val outlineVariantColor = MaterialTheme.colorScheme.outlineVariant
    val onBackgroundColor = MaterialTheme.colorScheme.onBackground
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant

    val density = LocalDensity.current
    val slideOffsetPx = remember(density) { with(density) { 16.dp.toPx() } }

    val glowAlpha = remember { Animatable(0f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.78f) }
    val ringProgress = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleSlideY = remember { Animatable(slideOffsetPx) }
    val accentBarScaleX = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Phase 1: Ambient glow, emblem arrival, and concentric pulse sweep
        val glowJob = launch {
            glowAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        val logoFadeJob = launch {
            logoAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
        val logoScaleJob = launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        val ringJob = launch {
            delay(80L)
            ringProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 760, easing = LinearOutSlowInEasing)
            )
        }

        // Phase 2: Staggered brand wordmark, accent rule, and tagline
        delay(200L)
        val titleFadeJob = launch {
            titleAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
        val titleSlideJob = launch {
            titleSlideY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        delay(130L)
        val accentJob = launch {
            accentBarScaleX.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
            )
        }
        val taglineJob = launch {
            taglineAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }

        // Wait for entrance choreography to settle cleanly, then hold briefly
        glowJob.join()
        logoFadeJob.join()
        logoScaleJob.join()
        ringJob.join()
        titleFadeJob.join()
        titleSlideJob.join()
        accentJob.join()
        taglineJob.join()

        delay(420L)

        // Phase 3: Smooth seamless fade-out with gentle scale lift
        val exitFadeJob = launch {
            exitAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
        val exitScaleJob = launch {
            exitScale.animateTo(
                targetValue = 1.045f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
        exitFadeJob.join()
        exitScaleJob.join()

        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("launch_intro_overlay")
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(backgroundColor)
            .drawBehind {
                val auraStrength = glowAlpha.value
                if (auraStrength > 0.001f) {
                    val center = Offset(size.width * 0.5f, size.height * 0.46f)
                    val primaryRadius = size.minDimension * 0.62f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.16f * auraStrength),
                                primaryColor.copy(alpha = 0.05f * auraStrength),
                                Color.Transparent
                            ),
                            center = center,
                            radius = primaryRadius
                        ),
                        radius = primaryRadius,
                        center = center
                    )

                    val accentCenter = Offset(size.width * 0.54f, size.height * 0.54f)
                    val accentRadius = size.minDimension * 0.45f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tertiaryColor.copy(alpha = 0.10f * auraStrength),
                                Color.Transparent
                            ),
                            center = accentCenter,
                            radius = accentRadius
                        ),
                        radius = accentRadius,
                        center = accentCenter
                    )
                }
            }
            // Absorb taps during the launch intro so nothing underneath is triggered prematurely
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
            val isTightHeight = metrics.isCompactHeight || (metrics.isExtraLargeFont && maxHeight < 680.dp)
            val ringContainerSize = if (isTightHeight) 112.dp else 156.dp
            val emblemSize = if (isTightHeight) 74.dp else 96.dp
            val emblemRadius = if (isTightHeight) 22.dp else 28.dp

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (metrics.isNarrowPhone) 20.dp else 32.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(ringContainerSize),
                    contentAlignment = Alignment.Center
                ) {
                    // Single crisp concentric pulse ring sweeping outward behind the emblem
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val progress = ringProgress.value
                        if (progress in 0.001f..0.999f) {
                            val ringAlpha = (1f - progress) * (1f - progress) * 0.42f
                            val radius = (size.minDimension * 0.28f) + (size.minDimension * 0.24f * progress)
                            drawCircle(
                                color = primaryColor.copy(alpha = ringAlpha),
                                radius = radius,
                                center = center,
                                style = Stroke(width = (2.4f - 1.4f * progress).dp.toPx())
                            )
                        }
                    }

                    // Official FAZA Player Emblem
                    Surface(
                        modifier = Modifier
                            .size(emblemSize)
                            .graphicsLayer {
                                alpha = logoAlpha.value
                                scaleX = logoScale.value
                                scaleY = logoScale.value
                            },
                        shape = RoundedCornerShape(emblemRadius),
                        color = Color.White,
                        border = BorderStroke(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.55f),
                                    tertiaryColor.copy(alpha = 0.35f),
                                    outlineVariantColor.copy(alpha = 0.45f)
                                )
                            )
                        ),
                        shadowElevation = 10.dp
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.faza_logo),
                            contentDescription = stringResource(R.string.launch_intro_logo_desc),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (isTightHeight) 9.dp else 12.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MulishFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (metrics.isNarrowPhone) 26.sp else 30.sp,
                        lineHeight = if (metrics.isNarrowPhone) 32.sp else 36.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = onBackgroundColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        alpha = titleAlpha.value
                        translationY = titleSlideY.value
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(3.dp)
                        .graphicsLayer {
                            scaleX = accentBarScaleX.value
                            alpha = accentBarScaleX.value
                        }
                        .clip(CircleShape)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(primaryColor, tertiaryColor)
                            )
                        )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.launch_intro_tagline),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = InstrumentSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        letterSpacing = 0.6.sp
                    ),
                    color = subtitleColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        alpha = taglineAlpha.value
                    }
                )
            }
        }
    }
}
