package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor

/**
 * Window width breakpoints following Material 3 adaptive layout guidelines.
 */
enum class WindowWidthTier {
    COMPACT,
    MEDIUM,
    EXPANDED
}

/**
 * Window height breakpoints for distinguishing compact landscape phones from portrait/tablets.
 */
enum class WindowHeightTier {
    COMPACT,
    MEDIUM,
    EXPANDED
}

/**
 * Container-measured adaptive layout metrics derived from [BoxWithConstraints] bounds and
 * [LocalDensity.current.fontScale] — compatible with multi-window, foldables, tablets, and
 * 16:9 / 18:9 / 19.5:9 / 20:9 aspect ratios without relying on LocalConfiguration.
 */
@Immutable
data class AdaptiveMetrics(
    val availableWidth: Dp,
    val availableHeight: Dp,
    val widthTier: WindowWidthTier,
    val heightTier: WindowHeightTier,
    val fontScale: Float
) {
    val isNarrowPhone: Boolean get() = availableWidth < 360.dp
    val isCompactHeight: Boolean get() = availableHeight < 480.dp
    val isTabletOrFoldable: Boolean get() = widthTier != WindowWidthTier.COMPACT
    val isExpandedWidth: Boolean get() = widthTier == WindowWidthTier.EXPANDED
    val isLargeFont: Boolean get() = fontScale >= 1.3f
    val isExtraLargeFont: Boolean get() = fontScale >= 1.75f
    val shouldStackDenseControls: Boolean get() = isNarrowPhone && fontScale >= 1.25f

    val horizontalPadding: Dp
        get() = when {
            isNarrowPhone -> 12.dp
            widthTier == WindowWidthTier.EXPANDED -> 28.dp
            widthTier == WindowWidthTier.MEDIUM -> 24.dp
            else -> 16.dp
        }

    val contentMaxWidth: Dp
        get() = when (widthTier) {
            WindowWidthTier.EXPANDED -> 780.dp
            WindowWidthTier.MEDIUM -> 640.dp
            WindowWidthTier.COMPACT -> Dp.Unspecified
        }

    fun adaptiveGridColumns(minCellWidth: Dp = 152.dp, minCols: Int = 2, maxCols: Int = 4): Int {
        val usableWidth = (availableWidth - horizontalPadding * 2).coerceAtLeast(120.dp)
        val rawCols = floor((usableWidth.value / minCellWidth.value)).toInt()
        return rawCols.coerceIn(minCols, maxCols)
    }
}

@Composable
fun rememberAdaptiveMetrics(
    maxWidth: Dp,
    maxHeight: Dp
): AdaptiveMetrics {
    val fontScale = LocalDensity.current.fontScale
    return remember(maxWidth, maxHeight, fontScale) {
        val widthTier = when {
            maxWidth >= 840.dp -> WindowWidthTier.EXPANDED
            maxWidth >= 600.dp -> WindowWidthTier.MEDIUM
            else -> WindowWidthTier.COMPACT
        }
        val heightTier = when {
            maxHeight >= 900.dp -> WindowHeightTier.EXPANDED
            maxHeight >= 480.dp -> WindowHeightTier.MEDIUM
            else -> WindowHeightTier.COMPACT
        }
        AdaptiveMetrics(
            availableWidth = maxWidth,
            availableHeight = maxHeight,
            widthTier = widthTier,
            heightTier = heightTier,
            fontScale = fontScale
        )
    }
}

/**
 * Centers content cleanly on tablets and foldables while remaining edge-to-edge on compact phones.
 */
fun Modifier.adaptiveContentWidth(maxWidth: Dp = 680.dp): Modifier =
    this
        .fillMaxWidth()
        .widthIn(max = maxWidth)

/**
 * Applies safe system bar and display cutout insets cleanly without clipping edge-to-edge backgrounds.
 */
fun Modifier.safeScreenInsets(
    includeStatusBars: Boolean = true,
    includeNavigationBars: Boolean = false,
    includeDisplayCutout: Boolean = true
): Modifier {
    var mod = this
    if (includeStatusBars) {
        mod = mod.statusBarsPadding()
    }
    if (includeNavigationBars) {
        mod = mod.navigationBarsPadding()
    }
    if (includeDisplayCutout) {
        mod = mod.displayCutoutPadding()
    }
    return mod
}

/**
 * Wraps screen content in a [BoxWithConstraints] and provides [AdaptiveMetrics] + centered max-width
 * support on tablets and unfolded foldables.
 */
@Composable
fun AdaptiveScreenContainer(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = 760.dp,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable (AdaptiveMetrics) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = contentAlignment
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth),
            contentAlignment = Alignment.TopCenter
        ) {
            content(metrics)
        }
    }
}

/**
 * Automatically wraps horizontal action pills/chips into rows so none ever clip or truncate
 * on 320dp screens or at 150%-200% system font scale.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdaptiveActionWrapRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    maxItemsInEachRow: Int = Int.MAX_VALUE,
    content: @Composable FlowRowScope.() -> Unit
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        maxItemsInEachRow = maxItemsInEachRow,
        content = content
    )
}

/**
 * Displays two equal-weight panes side-by-side when width and font scale allow, and gracefully stacks
 * them vertically on narrow screens or high font scales so nothing crushes or clips.
 */
@Composable
fun AdaptiveSplitOrStack(
    shouldStack: Boolean,
    modifier: Modifier = Modifier,
    spacing: Dp = 10.dp,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit
) {
    if (shouldStack) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            first(Modifier.weight(1f))
            second(Modifier.weight(1f))
        }
    }
}

/**
 * Minimum 48dp accessible button height modifier that lets text grow vertically under 150%-200%
 * font scaling instead of clipping at fixed height.
 */
fun Modifier.adaptiveButtonMinHeight(minHeight: Dp = 48.dp): Modifier =
    this.heightIn(min = minHeight)
