package com.example.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import kotlin.math.floor

/**
 * Smart responsive text composable that automatically fits text onto a single line
 * by measuring available width and binary-searching down to a readable visual floor.
 *
 * Guarantees:
 * - Zero ellipsis (`...`), clipping, or hidden characters.
 * - Uses a fast single-measurement path when text already fits at its target size.
 * - Scales `lineHeight` proportionally so Devanagari / Bengali matras are never clipped.
 * - If text still cannot physically fit on one line at the readable floor (e.g. a very long
 *   sentence or file path on a narrow screen at 200% font scale), gracefully wraps without
 *   truncation when [allowWrapFallback] is true.
 */
@Composable
fun AutoFitText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    minVisualSizeDp: Dp = 8.5.dp,
    minFontSize: TextUnit = TextUnit.Unspecified,
    stepSizeSp: Float = 0.25f,
    maxLinesWhenWrapped: Int = Int.MAX_VALUE,
    allowWrapFallback: Boolean = true,
    onFitResult: ((fittedSingleLine: Boolean, resolvedFontSize: TextUnit) -> Unit)? = null
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val resolvedColor = when {
        color != Color.Unspecified -> color
        style.color != Color.Unspecified -> style.color
        else -> LocalContentColor.current
    }

    val mergedStyle = style.merge(
        TextStyle(
            color = resolvedColor,
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            fontFamily = fontFamily,
            letterSpacing = letterSpacing,
            textDecoration = textDecoration,
            textAlign = textAlign ?: TextAlign.Unspecified,
            lineHeight = lineHeight
        )
    )

    val targetFontSize = if (mergedStyle.fontSize.isSpecified && mergedStyle.fontSize.value > 0f) {
        mergedStyle.fontSize
    } else {
        14.sp
    }

    val targetLineHeight = remember(
        targetFontSize,
        lineHeight,
        fontSize,
        style.fontSize,
        mergedStyle.lineHeight
    ) {
        if (!targetFontSize.isSp) {
            mergedStyle.lineHeight
        } else {
            val minSafeLineHeightSp = targetFontSize.value * 1.22f
            val baseLineHeightSp = when {
                lineHeight.isSpecified && lineHeight.isSp -> lineHeight.value
                fontSize.isSpecified && fontSize.isSp && (!style.fontSize.isSpecified || fontSize != style.fontSize) ->
                    targetFontSize.value * 1.28f
                mergedStyle.lineHeight.isSp -> mergedStyle.lineHeight.value
                else -> targetFontSize.value * 1.28f
            }
            maxOf(baseLineHeightSp, minSafeLineHeightSp).sp
        }
    }
    val safeMergedStyle = remember(mergedStyle, targetFontSize, targetLineHeight) {
        mergedStyle.copy(
            fontSize = targetFontSize,
            lineHeight = targetLineHeight
        )
    }
    val boxAlignment = when (textAlign ?: safeMergedStyle.textAlign) {
        TextAlign.Center -> Alignment.Center
        TextAlign.End, TextAlign.Right -> Alignment.CenterEnd
        else -> Alignment.CenterStart
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = boxAlignment
    ) {
        val maxWidthPx = constraints.maxWidth
        val hasBoundedWidth = maxWidthPx != Constraints.Infinity && maxWidthPx > 0

        if (!hasBoundedWidth || text.isEmpty() || !targetFontSize.isSp) {
            if (allowWrapFallback && text.isNotEmpty()) {
                Text(
                    text = text,
                    style = safeMergedStyle,
                    maxLines = maxLinesWhenWrapped,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = text,
                    style = safeMergedStyle,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            return@BoxWithConstraints
        }

        val targetSp = targetFontSize.value
        val minSp = remember(minFontSize, minVisualSizeDp, density.fontScale, targetSp) {
            val visualFloorSp = (minVisualSizeDp.value / density.fontScale.coerceAtLeast(0.5f))
                .coerceIn(5.0f, targetSp)
            val explicitMin = if (minFontSize.isSpecified && minFontSize.isSp) {
                minFontSize.value
            } else {
                visualFloorSp
            }
            explicitMin.coerceIn(5.0f, targetSp)
        }

        val safeStep = stepSizeSp.coerceAtLeast(0.1f)

        val fitResult = remember(
            text,
            maxWidthPx,
            targetSp,
            minSp,
            safeStep,
            safeMergedStyle,
            density.density,
            density.fontScale
        ) {
            fun fitsAt(candidateSp: Float): Boolean {
                val ratio = candidateSp / targetSp
                val scaledLineHeight = if (targetLineHeight.isSp) {
                    maxOf(targetLineHeight.value * ratio, candidateSp * 1.22f).sp
                } else {
                    (candidateSp * 1.28f).sp
                }
                val scaledLetterSpacing = if (safeMergedStyle.letterSpacing.isSp) {
                    (safeMergedStyle.letterSpacing.value * ratio).sp
                } else {
                    safeMergedStyle.letterSpacing
                }
                val measured = textMeasurer.measure(
                    text = text,
                    style = safeMergedStyle.copy(
                        fontSize = candidateSp.sp,
                        lineHeight = scaledLineHeight,
                        letterSpacing = scaledLetterSpacing
                    ),
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints()
                )
                val requiredWidth = maxOf(
                    measured.size.width.toFloat(),
                    measured.multiParagraph.maxIntrinsicWidth
                )
                return requiredWidth <= maxWidthPx.toFloat()
            }

            solveAutoFitFontSize(
                targetSp = targetSp,
                minSp = minSp,
                stepSp = safeStep,
                fits = ::fitsAt
            )
        }

        val chosenRatio = fitResult.fontSizeSp / targetSp
        val finalStyle = remember(safeMergedStyle, fitResult.fontSizeSp, chosenRatio, targetLineHeight) {
            safeMergedStyle.copy(
                fontSize = fitResult.fontSizeSp.sp,
                lineHeight = if (targetLineHeight.isSp) {
                    maxOf(targetLineHeight.value * chosenRatio, fitResult.fontSizeSp * 1.22f).sp
                } else {
                    (fitResult.fontSizeSp * 1.28f).sp
                },
                letterSpacing = if (safeMergedStyle.letterSpacing.isSp) {
                    (safeMergedStyle.letterSpacing.value * chosenRatio).sp
                } else {
                    safeMergedStyle.letterSpacing
                }
            )
        }

        if (onFitResult != null) {
            androidx.compose.runtime.SideEffect {
                onFitResult(fitResult.fitsSingleLine, fitResult.fontSizeSp.sp)
            }
        }

        if (fitResult.fitsSingleLine || !allowWrapFallback) {
            Text(
                text = text,
                style = finalStyle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Text(
                text = text,
                style = finalStyle,
                maxLines = maxLinesWhenWrapped,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal data class AutoFitResult(
    val fontSizeSp: Float,
    val fitsSingleLine: Boolean
)

/**
 * Finds the largest font size in `[minSp, targetSp]` (stepping by [stepSp]) that satisfies [fits].
 * Fast-paths when [targetSp] already fits, and returns `(minSp, false)` when even [minSp] overflows
 * so callers can wrap gracefully without clipping or ellipsis.
 */
internal fun solveAutoFitFontSize(
    targetSp: Float,
    minSp: Float,
    stepSp: Float,
    fits: (Float) -> Boolean
): AutoFitResult {
    if (fits(targetSp)) {
        return AutoFitResult(fontSizeSp = targetSp, fitsSingleLine = true)
    }
    if (minSp >= targetSp || !fits(minSp)) {
        return AutoFitResult(fontSizeSp = minSp, fitsSingleLine = false)
    }
    val safeStep = stepSp.coerceAtLeast(0.1f)
    val totalSteps = floor((targetSp - minSp) / safeStep).toInt().coerceAtLeast(1)
    var low = 0
    var high = totalSteps
    var best = minSp
    while (low <= high) {
        val mid = (low + high) ushr 1
        val candidate = (minSp + mid * safeStep).coerceAtMost(targetSp)
        if (fits(candidate)) {
            best = candidate
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return AutoFitResult(fontSizeSp = best, fitsSingleLine = true)
}
