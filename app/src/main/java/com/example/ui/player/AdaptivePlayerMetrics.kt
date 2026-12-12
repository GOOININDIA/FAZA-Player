package com.example.ui.player

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
internal data class AdaptivePlayerMetrics(
    val isLandscape: Boolean,
    val isCompactHeight: Boolean,
    val isNarrowWidth: Boolean,
    val isTablet: Boolean,
    val overlayScale: Float,
    val safeEdgeMarginDp: Dp,
    val nowPlayingMaxWidth: Dp,
    val channelNameMaxWidth: Dp,
    val nextVideoMaxWidth: Dp,
    val transportSpacing: Dp,
    val playButtonSize: Dp,
    val playIconSize: Dp,
    val secondaryButtonSize: Dp,
    val secondaryIconSize: Dp,
    val hudHorizontalPadding: Dp,
    val hudTopVerticalPadding: Dp,
    val hudBottomVerticalPadding: Dp,
    val hudBarMaxWidth: Dp,
    val errorCardMaxWidth: Dp,
    val speedOverlayBottomPadding: Dp,
    val speedOverlayMaxWidth: Dp
)

internal fun computeAdaptivePlayerMetrics(
    maxWidth: Dp,
    maxHeight: Dp
): AdaptivePlayerMetrics {
    val isLandscape = maxWidth > maxHeight
    val shortestSide = minOf(maxWidth, maxHeight)
    val isTablet = shortestSide >= 600.dp
    val isCompactHeight = maxHeight < 440.dp
    val isNarrowWidth = maxWidth < 380.dp

    val overlayScale = when {
        isTablet -> 1.22f
        isNarrowWidth -> 0.88f
        isCompactHeight -> 0.94f
        else -> 1.0f
    }

    val safeEdgeMarginDp = when {
        isTablet -> 16.dp
        isNarrowWidth -> 10.dp
        else -> 12.dp
    }

    val nowPlayingMaxWidth = when {
        isTablet -> (maxWidth * 0.42f).coerceIn(240.dp, 460.dp)
        isLandscape -> (maxWidth * 0.44f).coerceIn(190.dp, 360.dp)
        else -> (maxWidth * 0.56f).coerceIn(150.dp, 290.dp)
    }

    val channelNameMaxWidth = when {
        isTablet -> (maxWidth * 0.24f).coerceIn(140.dp, 240.dp)
        isLandscape -> (maxWidth * 0.24f).coerceIn(110.dp, 190.dp)
        else -> (maxWidth * 0.30f).coerceIn(84.dp, 140.dp)
    }

    val nextVideoMaxWidth = when {
        isTablet -> (maxWidth * 0.38f).coerceIn(200.dp, 340.dp)
        isLandscape -> (maxWidth * 0.40f).coerceIn(170.dp, 280.dp)
        else -> (maxWidth * 0.48f).coerceIn(130.dp, 220.dp)
    }

    val transportSpacing = when {
        isTablet -> 36.dp
        isNarrowWidth -> 10.dp
        isLandscape -> 28.dp
        else -> 16.dp
    }

    val playButtonSize = when {
        isTablet -> 64.dp
        isNarrowWidth -> 52.dp
        else -> 58.dp
    }

    val playIconSize = when {
        isTablet -> 34.dp
        isNarrowWidth -> 28.dp
        else -> 32.dp
    }

    val secondaryButtonSize = if (isTablet) 52.dp else 48.dp
    val secondaryIconSize = when {
        isTablet -> 32.dp
        isNarrowWidth -> 26.dp
        else -> 30.dp
    }

    val hudHorizontalPadding = when {
        isTablet -> 24.dp
        isLandscape -> 24.dp
        isNarrowWidth -> 12.dp
        else -> 16.dp
    }

    val hudTopVerticalPadding = when {
        isCompactHeight -> 10.dp
        isTablet -> 16.dp
        else -> 14.dp
    }

    val hudBottomVerticalPadding = when {
        isCompactHeight -> 10.dp
        isTablet -> 16.dp
        else -> 14.dp
    }

    val hudBarMaxWidth = if (isTablet) 1040.dp else maxWidth
    val errorCardMaxWidth = if (isTablet) 460.dp else 360.dp
    val speedOverlayBottomPadding = when {
        isCompactHeight -> 86.dp
        isTablet -> 112.dp
        else -> 98.dp
    }
    val speedOverlayMaxWidth = if (isTablet) 440.dp else 380.dp

    return AdaptivePlayerMetrics(
        isLandscape = isLandscape,
        isCompactHeight = isCompactHeight,
        isNarrowWidth = isNarrowWidth,
        isTablet = isTablet,
        overlayScale = overlayScale,
        safeEdgeMarginDp = safeEdgeMarginDp,
        nowPlayingMaxWidth = nowPlayingMaxWidth,
        channelNameMaxWidth = channelNameMaxWidth,
        nextVideoMaxWidth = nextVideoMaxWidth,
        transportSpacing = transportSpacing,
        playButtonSize = playButtonSize,
        playIconSize = playIconSize,
        secondaryButtonSize = secondaryButtonSize,
        secondaryIconSize = secondaryIconSize,
        hudHorizontalPadding = hudHorizontalPadding,
        hudTopVerticalPadding = hudTopVerticalPadding,
        hudBottomVerticalPadding = hudBottomVerticalPadding,
        hudBarMaxWidth = hudBarMaxWidth,
        errorCardMaxWidth = errorCardMaxWidth,
        speedOverlayBottomPadding = speedOverlayBottomPadding,
        speedOverlayMaxWidth = speedOverlayMaxWidth
    )
}
