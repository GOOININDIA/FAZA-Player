// From Uiverse.io by kennyotsu - https://uiverse.io/kennyotsu/fresh-lizard-20
// MIT License, Copyright (c) kennyotsu (kotsu)

package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

private val BreakLoaderCinemaCardBg = Color(0xFF111111)
private val BreakLoaderCinemaLabelColor = Color(0xFF9E9E9E)
private val BreakLoaderCinemaWordColor = Color(0xFFB794FF)

private val BreakLoaderDefaultWords = listOf(
    "chill",
    "your",
    "eye",
    "cool",
    "Wait"
)

/**
 * Animated vertical-word-cycling loader adapted from Uiverse.io by kennyotsu
 * (fresh-lizard-20) for the Automatic Break Timer screen.
 */
@Composable
fun BreakTimerWordLoader(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    forceDarkCinema: Boolean = false,
    label: String = "loading",
    words: List<String> = BreakLoaderDefaultWords
) {
    val cs = MaterialTheme.colorScheme
    val isDark = forceDarkCinema || cs.background.luminance() < 0.5f
    val cardBg = if (forceDarkCinema) BreakLoaderCinemaCardBg else cs.surfaceContainerLowest
    val labelColor = if (forceDarkCinema) BreakLoaderCinemaLabelColor else cs.onSurfaceVariant
    val wordColor = if (forceDarkCinema) BreakLoaderCinemaWordColor else cs.primary
    val borderStroke = if (isDark) {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    } else {
        BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.85f))
    }
    val poppinsFamily = remember {
        FontFamily(Font(R.font.poppins, FontWeight.Normal))
    }

    val safeWords = remember(words) {
        words.ifEmpty { BreakLoaderDefaultWords }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "break_timer_loader_transition")
    val offsetSteps by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4000
                0f at 0 using FastOutSlowInEasing
                -1.02f at 400 using FastOutSlowInEasing   // 10%
                -1.00f at 1000 using FastOutSlowInEasing  // 25%
                -2.02f at 1400 using FastOutSlowInEasing  // 35%
                -2.00f at 2000 using FastOutSlowInEasing  // 50%
                -3.02f at 2400 using FastOutSlowInEasing  // 60%
                -3.00f at 3000 using FastOutSlowInEasing  // 75%
                -4.02f at 3400 using FastOutSlowInEasing  // 85%
                -4.00f at 4000 using FastOutSlowInEasing  // 100%
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "break_timer_word_spin"
    )

    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .semantics { contentDescription = "Break timer active: chill your eye, cool, wait" }
            .testTag("break_timer_uiverse_loader"),
        contentAlignment = Alignment.Center
    ) {
        val useCompactSizing = compact || maxWidth < 290.dp
        val cardHorizontalPadding = if (useCompactSizing) 18.dp else 32.dp
        val cardVerticalPadding = if (useCompactSizing) 10.dp else 16.dp
        val innerPadding = if (useCompactSizing) 6.dp else 10.dp
        val wordFontSize = if (useCompactSizing) 18.sp else 24.sp
        val wordLineHeight = (wordFontSize.value * 1.28f).sp
        val baseSlotHeight = if (useCompactSizing) 32.dp else 40.dp
        val slotHeight = maxOf(
            baseSlotHeight,
            (wordFontSize.value * density.fontScale * 1.48f).dp
        )
        val slotHeightPx = with(density) { slotHeight.toPx() }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(cardBg)
                .border(borderStroke, RoundedCornerShape(20.dp))
                .padding(horizontal = cardHorizontalPadding, vertical = cardVerticalPadding)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .padding(innerPadding)
                    .height(slotHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = label,
                    color = labelColor,
                    fontFamily = poppinsFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = wordFontSize,
                    lineHeight = wordLineHeight,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .height(slotHeight)
                        .clipToBounds()
                ) {
                    Column(
                        modifier = Modifier.graphicsLayer {
                            translationY = offsetSteps * slotHeightPx
                        }
                    ) {
                        safeWords.forEach { word ->
                            Box(
                                modifier = Modifier
                                    .height(slotHeight)
                                    .padding(start = 6.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = word,
                                    color = wordColor,
                                    fontFamily = poppinsFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = wordFontSize,
                                    lineHeight = wordLineHeight,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Top and bottom fade mask matching CSS .words::after
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.10f to cardBg,
                                    0.30f to Color.Transparent,
                                    0.70f to Color.Transparent,
                                    0.90f to cardBg
                                )
                            )
                    )
                }
            }
        }
    }
}
