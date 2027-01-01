package com.example.ui.screens.playersettings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.OverlayAnchor
import com.example.data.model.OverlayElementConfig
import com.example.data.model.PlayerUiSettings
import com.example.ui.components.ChannelLogoGraphic
import com.example.ui.components.ChannelWatermarkLayout
import com.example.ui.components.buildChannelNameTextStyle
import com.example.ui.components.formatRunningTime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NowPlayingGreenDeep
import com.example.ui.theme.NowPlayingGreenHighlight
import com.example.ui.theme.NowPlayingGreenPrimary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaSansFamily
import java.io.File
import kotlin.math.roundToInt

/**
 * Interactive 16:9 landscape cinema preview mirroring VideoPlayerScreen overlay rendering 1:1.
 * Supports tap-to-select and drag-to-position directly on the canvas.
 */
@Composable
internal fun PlayerOverlayLivePreview(
    playerUi: PlayerUiSettings,
    focusedOverlayIndex: Int,
    onSelectOverlay: (Int) -> Unit = {},
    onUpdateOverlayConfig: (Int, OverlayElementConfig) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val activeHighlightBorder = cs.primary.copy(alpha = 0.9f)
    val activeHighlightBg = cs.primary.copy(alpha = 0.16f)

    // Keep video frame dark in both light/dark themes to faithfully preview real playback
    val monitorEdge = Color(0xFF070A10)
    val monitorCenter = cs.primary.copy(alpha = 0.18f)

    val compactLineHeightStyle = remember {
        LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both
        )
    }
    val noFontPaddingPlatformStyle = remember {
        PlatformTextStyle(includeFontPadding = false)
    }
    val nowGreenGradient = remember {
        Brush.linearGradient(
            colors = listOf(
                NowPlayingGreenHighlight,
                NowPlayingGreenPrimary,
                NowPlayingGreenDeep
            )
        )
    }

    val currentPlayerUi by rememberUpdatedState(playerUi)
    val currentUpdateConfig by rememberUpdatedState(onUpdateOverlayConfig)
    val currentSelectOverlay by rememberUpdatedState(onSelectOverlay)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(monitorEdge)
                    .border(1.dp, cs.primary.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(monitorCenter, Color(0xFF0C101A), monitorEdge)
                            )
                        )
                ) {
                    val density = LocalDensity.current
                    val widthPx = constraints.maxWidth.coerceAtLeast(1)
                    val heightPx = constraints.maxHeight.coerceAtLeast(1)

                    // Scale overlay sizes proportionally to a ~760dp landscape phone viewport
                    val previewScale = (maxWidth / 760.dp).coerceIn(0.45f, 0.78f)
                    val safePadPx = with(density) { 8.dp.roundToPx() }
                    val nextEdgePx = with(density) { 12.dp.roundToPx() }
                    val maxNowWidth = (maxWidth * 0.48f).coerceAtLeast(88.dp)
                    val maxChannelWidth = (maxWidth * 0.36f).coerceAtLeast(68.dp)
                    val maxNextWidth = (maxWidth * 0.5f).coerceAtLeast(96.dp)

                    // Subtle alignment guide lines (center crosshairs) for easier positioning
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        val lineColor = Color.White.copy(alpha = 0.08f)
                        drawLine(
                            color = lineColor,
                            start = Offset(size.width / 2f, 0f),
                            end = Offset(size.width / 2f, size.height),
                            strokeWidth = 1f,
                            pathEffect = dash
                        )
                        drawLine(
                            color = lineColor,
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 1f,
                            pathEffect = dash
                        )
                    }

                    // Minimal scrubber silhouette near bottom edge
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .alpha(0.24f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.38f)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(cs.primary)
                            )
                        }
                    }

                    // 0. Now Playing (matches VideoPlayerScreen gradient & typography)
                    if (playerUi.nowPlaying.enabled) {
                        val cfg = playerUi.nowPlaying
                        val isFocused = focusedOverlayIndex == 0
                        val filenameSizeSp = (cfg.fontSizeSp * previewScale).coerceIn(7f, 16f)
                        val labelSizeSp = (filenameSizeSp * 0.78f).coerceIn(6f, 12f)
                        val nowHorizontalAlignment = when {
                            cfg.resolvedX < 0.33f -> Alignment.Start
                            cfg.resolvedX > 0.67f -> Alignment.End
                            else -> Alignment.CenterHorizontally
                        }
                        val nowTextAlign = when {
                            cfg.resolvedX < 0.33f -> TextAlign.Start
                            cfg.resolvedX > 0.67f -> TextAlign.End
                            else -> TextAlign.Center
                        }
                        PreviewOverlayPositionedBox(
                            config = cfg,
                            containerWidthPx = widthPx,
                            containerHeightPx = heightPx,
                            edgePaddingPx = safePadPx,
                            onTap = { currentSelectOverlay(0) },
                            onDragDelta = { dxNorm, dyNorm ->
                                currentSelectOverlay(0)
                                val cur = currentPlayerUi.nowPlaying
                                currentUpdateConfig(
                                    0,
                                    cur.copy(
                                        anchor = OverlayAnchor.CUSTOM,
                                        customXPercent = (cur.resolvedX + dxNorm).coerceIn(0f, 1f),
                                        customYPercent = (cur.resolvedY + dyNorm).coerceIn(0f, 1f)
                                    )
                                )
                            }
                        ) {
                            Column(
                                horizontalAlignment = nowHorizontalAlignment,
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                                modifier = Modifier
                                    .widthIn(max = maxNowWidth)
                                    .then(
                                        if (isFocused) {
                                            Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(activeHighlightBg)
                                                .border(1.dp, activeHighlightBorder, RoundedCornerShape(6.dp))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        } else Modifier
                                    )
                            ) {
                                Text(
                                    text = "NOW",
                                    style = TextStyle(
                                        brush = nowGreenGradient,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = labelSizeSp.sp,
                                        lineHeight = (labelSizeSp * 1.05f).sp,
                                        letterSpacing = 1.2.sp,
                                        platformStyle = noFontPaddingPlatformStyle,
                                        lineHeightStyle = compactLineHeightStyle
                                    ),
                                    textAlign = nowTextAlign,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Cinema_Sample_4K.mp4",
                                    style = TextStyle(
                                        color = Color.White,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = filenameSizeSp.sp,
                                        lineHeight = (filenameSizeSp * 1.18f).sp,
                                        letterSpacing = 0.1.sp,
                                        platformStyle = noFontPaddingPlatformStyle,
                                        lineHeightStyle = compactLineHeightStyle
                                    ),
                                    textAlign = nowTextAlign,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 1. Channel Watermark (matches VideoPlayerScreen scaling & shadow)
                    if (playerUi.appIcon.enabled) {
                        val cfg = playerUi.appIcon
                        val isFocused = focusedOverlayIndex == 1
                        val iconSizeDp = (playerUi.channelIconSizeDp * previewScale).coerceIn(12f, 44f).dp
                        val nameSizeSp = (cfg.fontSizeSp * 0.48f * previewScale).coerceIn(7f, 16f)
                        val customIconFile = remember(playerUi.channelCustomIconPath) {
                            playerUi.channelCustomIconPath?.let { File(it) }?.takeIf { it.exists() }
                        }
                        PreviewOverlayPositionedBox(
                            config = cfg,
                            containerWidthPx = widthPx,
                            containerHeightPx = heightPx,
                            edgePaddingPx = safePadPx,
                            onTap = { currentSelectOverlay(1) },
                            onDragDelta = { dxNorm, dyNorm ->
                                currentSelectOverlay(1)
                                val cur = currentPlayerUi.appIcon
                                currentUpdateConfig(
                                    1,
                                    cur.copy(
                                        anchor = OverlayAnchor.CUSTOM,
                                        customXPercent = (cur.resolvedX + dxNorm).coerceIn(0f, 1f),
                                        customYPercent = (cur.resolvedY + dyNorm).coerceIn(0f, 1f)
                                    )
                                )
                            }
                        ) {
                            ChannelWatermarkLayout(
                                iconPosition = playerUi.channelIconPosition,
                                showName = playerUi.channelShowName,
                                horizontalSpacing = 3.dp,
                                verticalSpacing = 2.dp,
                                modifier = Modifier.then(
                                    if (isFocused) {
                                        Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(activeHighlightBg)
                                            .border(1.dp, activeHighlightBorder, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    } else Modifier
                                ),
                                icon = {
                                    ChannelLogoGraphic(
                                        logoStyle = playerUi.channelLogoStyle,
                                        customIconFile = customIconFile,
                                        iconSize = iconSizeDp,
                                        contentDescription = "Channel Icon Preview",
                                        trimDefaultLogoMargin = true
                                    )
                                },
                                name = {
                                    Text(
                                        text = playerUi.resolvedChannelName,
                                        style = buildChannelNameTextStyle(
                                            playerUi = playerUi,
                                            baseFontSizeSp = nameSizeSp,
                                            includeShadow = true,
                                            platformStyle = noFontPaddingPlatformStyle,
                                            lineHeightStyle = compactLineHeightStyle
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = maxChannelWidth)
                                    )
                                }
                            )
                        }
                    }

                    // 2. Running Time Clock (matches VideoPlayerScreen monospace styling)
                    if (playerUi.runningTime.enabled) {
                        val cfg = playerUi.runningTime
                        val isFocused = focusedOverlayIndex == 2
                        val runningTimeSizeSp = (cfg.fontSizeSp * previewScale).coerceIn(7f, 15f)
                        val sampleText = formatRunningTime(
                            theme = playerUi.runningTimeTheme,
                            currentPositionMs = 600_000L,
                            durationMs = 1_800_000L
                        )
                        PreviewOverlayPositionedBox(
                            config = cfg,
                            containerWidthPx = widthPx,
                            containerHeightPx = heightPx,
                            edgePaddingPx = safePadPx,
                            onTap = { currentSelectOverlay(2) },
                            onDragDelta = { dxNorm, dyNorm ->
                                currentSelectOverlay(2)
                                val cur = currentPlayerUi.runningTime
                                currentUpdateConfig(
                                    2,
                                    cur.copy(
                                        anchor = OverlayAnchor.CUSTOM,
                                        customXPercent = (cur.resolvedX + dxNorm).coerceIn(0f, 1f),
                                        customYPercent = (cur.resolvedY + dyNorm).coerceIn(0f, 1f)
                                    )
                                )
                            }
                        ) {
                            Text(
                                text = sampleText,
                                style = TextStyle(
                                    color = Color.White,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = runningTimeSizeSp.sp,
                                    lineHeight = (runningTimeSizeSp * 1.05f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.3.sp,
                                    platformStyle = noFontPaddingPlatformStyle,
                                    lineHeightStyle = compactLineHeightStyle
                                ),
                                maxLines = 1,
                                modifier = Modifier.then(
                                    if (isFocused) {
                                        Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(activeHighlightBg)
                                            .border(1.dp, activeHighlightBorder, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    } else Modifier
                                )
                            )
                        }
                    }

                    // 3. Next Video Prompt (matches VideoPlayerScreen pill & primary "NEXT:" accent)
                    if (playerUi.nextVideo.enabled) {
                        val cfg = playerUi.nextVideo
                        val isFocused = focusedOverlayIndex == 3
                        val nextTextSizeSp = (cfg.fontSizeSp * previewScale).coerceIn(6.5f, 13f)
                        PreviewOverlayPositionedBox(
                            config = cfg,
                            containerWidthPx = widthPx,
                            containerHeightPx = heightPx,
                            edgePaddingPx = nextEdgePx,
                            onTap = { currentSelectOverlay(3) },
                            onDragDelta = { dxNorm, dyNorm ->
                                currentSelectOverlay(3)
                                val cur = currentPlayerUi.nextVideo
                                currentUpdateConfig(
                                    3,
                                    cur.copy(
                                        anchor = OverlayAnchor.CUSTOM,
                                        customXPercent = (cur.resolvedX + dxNorm).coerceIn(0f, 1f),
                                        customYPercent = (cur.resolvedY + dyNorm).coerceIn(0f, 1f)
                                    )
                                )
                            }
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isFocused) activeHighlightBorder else Color.White.copy(alpha = 0.14f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .then(if (isFocused) Modifier.background(activeHighlightBg) else Modifier)
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "NEXT: ",
                                        color = cs.primary,
                                        fontSize = (nextTextSizeSp * 0.85f).coerceIn(6f, 11f).sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Episode_02.mkv",
                                        color = Color.White.copy(alpha = 0.92f),
                                        fontSize = nextTextSizeSp.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = maxNextWidth)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Compact footer outside the video frame so center stays completely clear
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(cs.primary)
                    )
                    Text(
                        text = stringResource(R.string.player_settings_preview_landscape_only),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val activeCount = listOf(
                    playerUi.nowPlaying.enabled,
                    playerUi.appIcon.enabled,
                    playerUi.runningTime.enabled,
                    playerUi.nextVideo.enabled
                ).count { it }
                Text(
                    text = "Drag to move • $activeCount/4 on",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.primary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PreviewOverlayPositionedBox(
    config: OverlayElementConfig,
    containerWidthPx: Int,
    containerHeightPx: Int,
    edgePaddingPx: Int = 0,
    onTap: () -> Unit,
    onDragDelta: (dxNorm: Float, dyNorm: Float) -> Unit,
    content: @Composable () -> Unit
) {
    val boundLeftPx = edgePaddingPx.coerceIn(0, containerWidthPx)
    val boundTopPx = edgePaddingPx.coerceIn(0, containerHeightPx)
    val boundRightPx = (containerWidthPx - edgePaddingPx).coerceAtLeast(boundLeftPx + 1)
    val boundBottomPx = (containerHeightPx - edgePaddingPx).coerceAtLeast(boundTopPx + 1)
    val usableWidthPx = (boundRightPx - boundLeftPx).coerceAtLeast(1)
    val usableHeightPx = (boundBottomPx - boundTopPx).coerceAtLeast(1)

    val currentOnDrag by rememberUpdatedState(onDragDelta)
    val currentOnTap by rememberUpdatedState(onTap)

    Layout(
        content = {
            Box(
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { currentOnTap() }
                    )
                    .pointerInput(usableWidthPx, usableHeightPx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            currentOnDrag(
                                dragAmount.x / usableWidthPx.toFloat(),
                                dragAmount.y / usableHeightPx.toFloat()
                            )
                        }
                    }
                    .graphicsLayer {
                        rotationZ = config.rotationDegrees
                        alpha = config.opacity.coerceIn(0.15f, 1.0f)
                    }
            ) {
                content()
            }
        }
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(
            minWidth = 0,
            minHeight = 0,
            maxWidth = usableWidthPx.coerceAtMost(constraints.maxWidth),
            maxHeight = usableHeightPx.coerceAtMost(constraints.maxHeight)
        )
        val placeable = measurables.first().measure(childConstraints)
        val maxX = (boundRightPx - placeable.width).coerceAtLeast(boundLeftPx)
        val maxY = (boundBottomPx - placeable.height).coerceAtLeast(boundTopPx)
        val xPx = (boundLeftPx + (usableWidthPx - placeable.width) * config.resolvedX)
            .roundToInt()
            .coerceIn(boundLeftPx, maxX)
        val yPx = (boundTopPx + (usableHeightPx - placeable.height) * config.resolvedY)
            .roundToInt()
            .coerceIn(boundTopPx, maxY)
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(xPx, yPx)
        }
    }
}
