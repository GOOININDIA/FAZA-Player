package com.example.ui.player

import android.view.Gravity
import android.view.TextureView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.ui.components.AutoFitText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * In-app draggable Picture-in-Picture / Floating Video Mini-Player.
 * Uses a TextureView attached directly to the active ExoPlayer instance so video
 * plays seamlessly in any corner with crisp rounded edges while users browse folders.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun FloatingVideoMiniPlayer(
    exoPlayer: ExoPlayer,
    videoTitle: String,
    videoAspectRatio: Float?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var controlsShown by remember { mutableStateOf(true) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(controlsShown, isPlaying) {
        if (controlsShown && isPlaying) {
            delay(3_200L)
            controlsShown = false
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val systemBars = WindowInsets.systemBars

        val isTablet = maxWidth >= 600.dp
        val maxUsableWidth = (maxWidth - 24.dp).coerceAtLeast(172.dp)
        val miniWidthDp = minOf(if (isTablet) 256.dp else 212.dp, maxUsableWidth)
        val miniHeightDp = miniWidthDp * (9f / 16f)

        val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val miniW = with(density) { miniWidthDp.toPx() }
        val miniH = with(density) { miniHeightDp.toPx() }
        val edgeMargin = with(density) { 12.dp.toPx() }
        val topInset = systemBars.getTop(density).toFloat() + edgeMargin
        val leftInset = systemBars.getLeft(density, layoutDirection).toFloat() + edgeMargin
        val rightInset = systemBars.getRight(density, layoutDirection).toFloat() + edgeMargin
        // Leave clear breathing room above the FloatingBottomNavBar
        val bottomInset = systemBars.getBottom(density).toFloat() + with(density) { 96.dp.toPx() }

        val minX = leftInset
        val maxX = (containerW - miniW - rightInset).coerceAtLeast(minX)
        val minY = topInset
        val maxY = (containerH - miniH - bottomInset).coerceAtLeast(minY)

        val offsetX = remember { Animatable(maxX) }
        val offsetY = remember { Animatable(maxY) }
        var initialized by remember { mutableStateOf(false) }

        LaunchedEffect(minX, maxX, minY, maxY) {
            if (!initialized) {
                offsetX.snapTo(maxX)
                offsetY.snapTo(maxY)
                initialized = true
            } else {
                offsetX.snapTo(offsetX.value.coerceIn(minX, maxX))
                offsetY.snapTo(offsetY.value.coerceIn(minY, maxY))
            }
        }

        val progress = if (durationMs > 0L) {
            (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                .width(miniWidthDp)
                .aspectRatio(16f / 9f)
                .pointerInput(minX, maxX, minY, maxY) {
                    detectDragGestures(
                        onDragEnd = {
                            val targetX = if ((offsetX.value + miniW / 2f) < containerW / 2f) minX else maxX
                            val targetY = if ((offsetY.value + miniH / 2f) < containerH / 2f) minY else maxY
                            coroutineScope.launch {
                                launch {
                                    offsetX.animateTo(
                                        targetValue = targetX,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                                launch {
                                    offsetY.animateTo(
                                        targetValue = targetY,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            coroutineScope.launch {
                                offsetX.snapTo((offsetX.value + dragAmount.x).coerceIn(minX, maxX))
                                offsetY.snapTo((offsetY.value + dragAmount.y).coerceIn(minY, maxY))
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { controlsShown = !controlsShown },
                        onDoubleTap = { onExpand() }
                    )
                }
                .testTag("video_mini_player_window"),
            shape = RoundedCornerShape(18.dp),
            color = Color.Black,
            shadowElevation = 14.dp,
            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.22f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black)
            ) {
                // Live Hardware-Accelerated TextureView bound to the exact same ExoPlayer
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val aspectLayout = AspectRatioFrameLayout(ctx).apply {
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                Gravity.CENTER
                            )
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            videoAspectRatio?.takeIf { it.isFinite() && it > 0.1f }?.let {
                                setAspectRatio(it)
                            }
                        }
                        val textureView = TextureView(ctx).apply {
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                Gravity.CENTER
                            )
                        }
                        aspectLayout.addView(textureView)
                        aspectLayout.tag = textureView
                        exoPlayer.setVideoTextureView(textureView)
                        aspectLayout
                    },
                    update = { aspectLayout ->
                        videoAspectRatio?.takeIf { it.isFinite() && it > 0.1f }?.let {
                            aspectLayout.setAspectRatio(it)
                        }
                        val tv = aspectLayout.tag as? TextureView
                        if (tv != null) {
                            exoPlayer.setVideoTextureView(tv)
                        }
                    },
                    onRelease = { aspectLayout ->
                        val tv = aspectLayout.tag as? TextureView
                        if (tv != null) {
                            exoPlayer.clearVideoTextureView(tv)
                        }
                    }
                )

                if (isBuffering) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier
                            .size(26.dp)
                            .align(Alignment.Center)
                    )
                }

                // Compact Frosted Mini-Player Controls Overlay
                AnimatedVisibility(
                    visible = controlsShown || !isPlaying,
                    enter = fadeIn(animationSpec = tween(durationMillis = 240, easing = LinearOutSlowInEasing)),
                    exit = fadeOut(animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.72f),
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Black.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    ) {
                        // Top Row: Title + Expand + Close
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onExpand,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("video_mini_expand_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = stringResource(R.string.player_mini_expand),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            AutoFitText(
                                text = videoTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                minVisualSizeDp = 7.5.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                            )
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("video_mini_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.player_mini_close),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Center Play / Pause Button
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(48.dp)
                                .align(Alignment.Center)
                        ) {
                            IconButton(
                                onClick = onTogglePlayPause,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("video_mini_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Playback Progress Bar (always visible)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomStart)
                        .background(Color.White.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}
