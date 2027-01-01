package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.ui.theme.InstrumentSansFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Full-screen fast boot launch intro shown once on cold app start.
 *
 * Uses the unified Clean AI Mint-Cyan-Sky palette in Light Mode and Obsidian-Teal-Sky
 * ambient mesh in Dark Mode, avoiding nested graphicsLayers and elevation shadows so
 * software/SwiftShader compositing renders without seams or flicker.
 */
@Composable
fun LaunchIntroOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    val density = LocalDensity.current
    val slideOffsetPx = remember(density) { with(density) { 14.dp.toPx() } }

    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.86f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleSlideY = remember { Animatable(slideOffsetPx) }
    val taglineAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        val logoFadeJob = launch {
            logoAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        }
        val logoScaleJob = launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }

        delay(120L)
        val titleFadeJob = launch {
            titleAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        }
        val titleSlideJob = launch {
            titleSlideY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }

        delay(90L)
        val taglineJob = launch {
            taglineAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        }

        logoFadeJob.join()
        logoScaleJob.join()
        titleFadeJob.join()
        titleSlideJob.join()
        taglineJob.join()

        delay(320L)

        exitAlpha.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
        onFinished()
    }

    val titleInk = if (isDark) Color(0xFFF3F8FF) else Color(0xFF0D1520)
    val emblemBg = if (isDark) Color(0xFFF6F9FF) else Color.White
    val emblemBorder = if (isDark) Color(0xFF5EEAD4).copy(alpha = 0.34f) else Color(0xFFE1E8F0)

    val pillGradient = if (isDark) {
        listOf(Color(0xFF1F5D66), Color(0xFF1D6B57))
    } else {
        listOf(Color(0xFF7BE8EE), Color(0xFF7DF4C6))
    }
    val pillBorderColor = if (isDark) {
        Color(0xFF5EEAD4).copy(alpha = 0.38f)
    } else {
        Color.White.copy(alpha = 0.85f)
    }
    val pillTextColor = if (isDark) Color(0xFFE7FFFA) else Color(0xFF0E1D23)

    val currentExitAlpha = exitAlpha.value
    val rootModifier = modifier
        .fillMaxSize()
        .testTag("launch_intro_overlay")
        .then(
            if (currentExitAlpha < 0.999f) {
                Modifier.graphicsLayer { alpha = currentExitAlpha }
            } else {
                Modifier
            }
        )
        .drawBehind {
            val w = size.width
            val h = size.height
            drawRect(color = cs.background)

            val mintBloom = if (isDark) Color(0xFF133B37).copy(alpha = 0.82f) else Color(0xFFAEFCE0).copy(alpha = 0.72f)
            val cyanBloom = if (isDark) Color(0xFF143554).copy(alpha = 0.78f) else Color(0xFF93F2FA).copy(alpha = 0.62f)
            val skyBloom = if (isDark) Color(0xFF17274D).copy(alpha = 0.56f) else Color(0xFF8DCEFF).copy(alpha = 0.42f)
            val centerHalo = if (isDark) Color(0xFF28D6A4).copy(alpha = 0.14f) else Color(0xFFDDF6FF).copy(alpha = 0.72f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(mintBloom, Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.20f),
                    radius = maxOf(w, h) * 0.62f
                ),
                radius = maxOf(w, h) * 0.62f,
                center = Offset(w * 0.18f, h * 0.20f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cyanBloom, Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.26f),
                    radius = maxOf(w, h) * 0.58f
                ),
                radius = maxOf(w, h) * 0.58f,
                center = Offset(w * 0.85f, h * 0.26f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(skyBloom, Color.Transparent),
                    center = Offset(w * 0.52f, h * 0.56f),
                    radius = maxOf(w, h) * 0.54f
                ),
                radius = maxOf(w, h) * 0.54f,
                center = Offset(w * 0.52f, h * 0.56f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(centerHalo, Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.44f),
                    radius = minOf(w, h) * 0.44f
                ),
                radius = minOf(w, h) * 0.44f,
                center = Offset(w * 0.50f, h * 0.44f)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.68f to Color.Transparent,
                        1.0f to cs.background
                    )
                )
            )
        }
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {}
        )

    Box(
        modifier = rootModifier,
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
            val isTightHeight = metrics.isCompactHeight || (metrics.isExtraLargeFont && maxHeight < 680.dp)
            val emblemSize = if (isTightHeight) 74.dp else 94.dp
            val emblemRadius = if (isTightHeight) 22.dp else 28.dp
            val currentLogoAlpha = logoAlpha.value.coerceIn(0f, 1f)
            val currentLogoScale = logoScale.value.coerceIn(0.75f, 1.05f)
            val currentTitleAlpha = titleAlpha.value.coerceIn(0f, 1f)
            val currentTaglineAlpha = taglineAlpha.value.coerceIn(0f, 1f)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (metrics.isNarrowPhone) 20.dp else 32.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(emblemSize),
                    contentAlignment = Alignment.Center
                ) {
                    val shape = RoundedCornerShape(emblemRadius * currentLogoScale)
                    Box(
                        modifier = Modifier
                            .size(emblemSize * currentLogoScale)
                            .clip(shape)
                            .background(emblemBg.copy(alpha = currentLogoAlpha))
                            .border(
                                width = 1.5.dp,
                                color = emblemBorder.copy(alpha = emblemBorder.alpha * currentLogoAlpha),
                                shape = shape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.faza_logo),
                            contentDescription = stringResource(R.string.launch_intro_logo_desc),
                            alpha = currentLogoAlpha,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (isTightHeight) 9.dp else 12.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = BoldHeadingFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (metrics.isNarrowPhone) 28.sp else 34.sp,
                        lineHeight = if (metrics.isNarrowPhone) 34.sp else 40.sp,
                        letterSpacing = (-0.6).sp
                    ),
                    color = titleInk.copy(alpha = currentTitleAlpha),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.offset {
                        IntOffset(x = 0, y = titleSlideY.value.roundToInt())
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                pillGradient.map { it.copy(alpha = currentTaglineAlpha) }
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = pillBorderColor.copy(alpha = pillBorderColor.alpha * currentTaglineAlpha),
                            shape = CircleShape
                        )
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.launch_intro_tagline),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = InstrumentSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            letterSpacing = 0.35.sp
                        ),
                        color = pillTextColor.copy(alpha = currentTaglineAlpha),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(if (isTightHeight) 28.dp else 52.dp))
            }
        }
    }
}
