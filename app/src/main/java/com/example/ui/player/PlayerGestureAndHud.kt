package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionDisabled
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ResizeModeOption
import com.example.ui.components.formatDuration
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
internal sealed interface PlayerGestureFeedback {
    data class Brightness(val fraction: Float) : PlayerGestureFeedback
    data class Volume(val fraction: Float, val isMuted: Boolean) : PlayerGestureFeedback
    data class HorizontalSeek(
        val targetMs: Long,
        val deltaMs: Long,
        val durationMs: Long
    ) : PlayerGestureFeedback
    data class DoubleTapSeek(
        val isForward: Boolean,
        val totalDeltaSeconds: Int
    ) : PlayerGestureFeedback
    data class StatusBadge(val label: String, val icon: ImageVector) : PlayerGestureFeedback
}

@Composable
internal fun PlayerGestureFeedbackOverlay(
    feedback: PlayerGestureFeedback?,
    isSpeedBoostActive: Boolean,
    metrics: AdaptivePlayerMetrics,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .displayCutoutPadding()
    ) {
        // Hold-to-2x Speed Boost Pill (Top Center)
        AnimatedVisibility(
            visible = isSpeedBoostActive,
            enter = fadeIn(tween(120)) + slideInVertically(tween(150)) { -it / 2 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (metrics.isCompactHeight) 14.dp else 22.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                shadowElevation = 8.dp,
                modifier = Modifier.testTag("player_speed_boost_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "2x Speed",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Left Vertical Brightness Meter
        val brightnessFeedback = feedback as? PlayerGestureFeedback.Brightness
        AnimatedVisibility(
            visible = brightnessFeedback != null,
            enter = fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.92f),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = metrics.hudHorizontalPadding + 8.dp)
        ) {
            brightnessFeedback?.let {
                VerticalGestureMeter(
                    icon = Icons.Rounded.Brightness6,
                    fraction = it.fraction,
                    label = "${(it.fraction * 100).roundToInt()}%",
                    accentColor = MaterialTheme.colorScheme.primary,
                    compact = metrics.isCompactHeight,
                    testTag = "player_brightness_meter"
                )
            }
        }

        // Right Vertical Volume Meter
        val volumeFeedback = feedback as? PlayerGestureFeedback.Volume
        AnimatedVisibility(
            visible = volumeFeedback != null,
            enter = fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.92f),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = metrics.hudHorizontalPadding + 8.dp)
        ) {
            volumeFeedback?.let {
                val isBoosted = !it.isMuted && it.fraction > 1.005f
                val maxFraction = if (isBoosted) 2f else 1f
                VerticalGestureMeter(
                    icon = when {
                        it.isMuted || it.fraction <= 0.001f -> Icons.AutoMirrored.Rounded.VolumeOff
                        isBoosted -> Icons.Rounded.GraphicEq
                        else -> Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    fraction = (it.fraction / maxFraction).coerceIn(0f, 1f),
                    label = "${(it.fraction * 100).roundToInt()}%",
                    subLabel = if (isBoosted) "BOOST" else null,
                    accentColor = if (isBoosted) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    compact = metrics.isCompactHeight,
                    testTag = "player_volume_meter"
                )
            }
        }

        // Center Horizontal Scrub Seek Preview HUD
        val seekFeedback = feedback as? PlayerGestureFeedback.HorizontalSeek
        AnimatedVisibility(
            visible = seekFeedback != null,
            enter = fadeIn(tween(110)) + scaleIn(tween(140), initialScale = 0.94f),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            seekFeedback?.let { seek ->
                val showHours = seek.durationMs >= 3_600_000L
                val sign = if (seek.deltaMs >= 0L) "+" else "-"
                val deltaText = "$sign${formatDuration(abs(seek.deltaMs))}"
                val progress = if (seek.durationMs > 0L) {
                    (seek.targetMs.toFloat() / seek.durationMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF0C1017).copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(min = 196.dp, max = 260.dp)
                        .testTag("player_horizontal_seek_hud")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (seek.deltaMs >= 0L) {
                                    Icons.Rounded.FastForward
                                } else {
                                    Icons.Rounded.FastRewind
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = deltaText,
                                color = MaterialTheme.colorScheme.primary,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${formatDuration(seek.targetMs, showHours)} / ${formatDuration(seek.durationMs, showHours)}",
                            color = Color.White,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
        }

        // Side Double-Tap Seek Indicator (Left Rewind / Right Forward)
        val doubleTapFeedback = feedback as? PlayerGestureFeedback.DoubleTapSeek
        AnimatedVisibility(
            visible = doubleTapFeedback != null,
            enter = fadeIn(tween(110)) + scaleIn(tween(150), initialScale = 0.88f),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(
                    if (doubleTapFeedback?.isForward == true) Alignment.CenterEnd else Alignment.CenterStart
                )
                .padding(horizontal = metrics.hudHorizontalPadding + 22.dp)
        ) {
            doubleTapFeedback?.let { tap ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF0C1017).copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.testTag("player_double_tap_seek_hud")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (tap.isForward) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (tap.isForward) "+${tap.totalDeltaSeconds}s" else "-${tap.totalDeltaSeconds}s",
                            color = Color.White,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Center Status Pill (Pinch Resize Mode / Quick Mute / Layout)
        val statusFeedback = feedback as? PlayerGestureFeedback.StatusBadge
        AnimatedVisibility(
            visible = statusFeedback != null,
            enter = fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.94f),
            exit = fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            statusFeedback?.let { badge ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0C1017).copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = badge.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = badge.label,
                            color = Color.White,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalGestureMeter(
    icon: ImageVector,
    fraction: Float,
    label: String,
    accentColor: Color,
    compact: Boolean,
    testTag: String,
    subLabel: String? = null
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(70),
        label = "gestureMeterProgress"
    )
    val trackHeight = if (compact) 96.dp else 132.dp

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0C1017).copy(alpha = 0.84f),
        border = BorderStroke(
            1.dp,
            if (subLabel != null) accentColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f)
        ),
        shadowElevation = 8.dp,
        modifier = Modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (subLabel != null) accentColor else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(trackHeight)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(animatedFraction)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Text(
                text = label,
                color = if (subLabel != null) accentColor else Color.White,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    color = accentColor,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
internal fun PlayerTransportHud(
    visible: Boolean,
    controlsLocked: Boolean,
    isPlaying: Boolean,
    isVideoPlayback: Boolean,
    isMuted: Boolean,
    hasNextVideo: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    showSpeedOverlay: Boolean,
    extraVolumeEnabled: Boolean,
    extraVolumePercent: Int,
    showExtraVolumeOverlay: Boolean,
    subtitlesEnabled: Boolean,
    hasSubtitles: Boolean,
    activeTrackOverlayTab: TrackOverlayTab?,
    activeResizeMode: ResizeModeOption,
    bookmarkPositionsMs: List<Long>,
    showBookmarksOverlay: Boolean,
    equalizerEnabled: Boolean,
    equalizerPresetLabel: String,
    showEqualizerOverlay: Boolean,
    metrics: AdaptivePlayerMetrics,
    onClose: () -> Unit,
    onUnlockControls: () -> Unit,
    onLockControls: () -> Unit,
    onEnterMiniPlayer: () -> Unit,
    onOpenGestureTutorial: () -> Unit,
    onQuickAddBookmark: () -> Unit,
    onToggleBookmarksOverlay: () -> Unit,
    onCycleResizeMode: () -> Unit,
    onToggleOrientation: () -> Unit,
    onPreviousVideo: () -> Unit,
    onRewind10: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onForward10: () -> Unit,
    onNextVideo: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onStartOver: () -> Unit,
    onToggleSpeedOverlay: () -> Unit,
    onToggleEqualizerOverlay: () -> Unit,
    onToggleExtraVolumeOverlay: () -> Unit,
    onOpenSubtitlesOverlay: () -> Unit,
    onOpenAudioOverlay: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(180)),
        modifier = modifier.fillMaxSize()
    ) {
        if (controlsLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .displayCutoutPadding()
                    .padding(horizontal = metrics.hudHorizontalPadding, vertical = 12.dp)
            ) {
                Surface(
                    onClick = onUnlockControls,
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF0C1017).copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("player_unlock_controls_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Unlock Player Controls",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Locked",
                            color = Color.White,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.72f),
                                0.28f to Color.Transparent,
                                0.68f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.84f)
                            )
                        )
                    )
                    .displayCutoutPadding()
            ) {
                // 1. Redesigned Top Floating Action Bar
                Row(
                    modifier = Modifier
                        .widthIn(max = metrics.hudBarMaxWidth)
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(
                            horizontal = metrics.hudHorizontalPadding,
                            vertical = metrics.hudTopVerticalPadding
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassCircleIconButton(
                        onClick = onClose,
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Exit Player",
                        size = 44.dp,
                        iconSize = 22.dp,
                        modifier = Modifier.testTag("player_close_button")
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    GlassCircleIconButton(
                        onClick = onOpenGestureTutorial,
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = stringResource(R.string.gesture_tutorial_open),
                        size = 44.dp,
                        iconSize = 21.dp,
                        modifier = Modifier.testTag("player_gesture_guide_button")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // One-Tap Save Current Timestamp + Open Bookmarks Drawer Pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (showBookmarksOverlay) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                        } else {
                            Color(0xFF0C1017).copy(alpha = 0.56f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (showBookmarksOverlay || bookmarkPositionsMs.isNotEmpty()) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                            } else {
                                Color.White.copy(alpha = 0.14f)
                            }
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = onQuickAddBookmark,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("player_quick_bookmark_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = stringResource(R.string.bookmark_quick_add_desc),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Surface(
                                onClick = onToggleBookmarksOverlay,
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Transparent,
                                modifier = Modifier.testTag("player_bookmarks_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bookmarks,
                                        contentDescription = stringResource(R.string.bookmark_open_list_desc),
                                        tint = if (showBookmarksOverlay || bookmarkPositionsMs.isNotEmpty()) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.White
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    if (bookmarkPositionsMs.isNotEmpty()) {
                                        Text(
                                            text = "${bookmarkPositionsMs.size}",
                                            color = Color.White,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF0C1017).copy(alpha = 0.56f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Surface(
                                onClick = onCycleResizeMode,
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Transparent,
                                modifier = Modifier.testTag("player_resize_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AspectRatio,
                                        contentDescription = "Switch Aspect Ratio",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = activeResizeMode.label,
                                        color = Color.White,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            IconButton(
                                onClick = onEnterMiniPlayer,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("player_pip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = stringResource(R.string.player_mini_enter),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = onToggleOrientation,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("player_orientation_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ScreenRotation,
                                    contentDescription = "Toggle Orientation",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // 2. Redesigned Center Cinema Transport Cluster
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.transportSpacing)
                ) {
                    GlassCircleIconButton(
                        onClick = onPreviousVideo,
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous Video",
                        size = metrics.secondaryButtonSize,
                        iconSize = metrics.secondaryIconSize - 2.dp
                    )

                    GlassCircleIconButton(
                        onClick = onRewind10,
                        icon = Icons.Rounded.Replay10,
                        contentDescription = "Rewind 10 seconds",
                        size = metrics.secondaryButtonSize,
                        iconSize = metrics.secondaryIconSize - 2.dp
                    )

                    // Hero Primary Play/Pause Circle with Subtle Luminous Ring
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        modifier = Modifier.size(metrics.playButtonSize + 10.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 10.dp,
                                modifier = Modifier.size(metrics.playButtonSize)
                            ) {
                                IconButton(
                                    onClick = onTogglePlayPause,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("player_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(metrics.playIconSize)
                                    )
                                }
                            }
                        }
                    }

                    GlassCircleIconButton(
                        onClick = onForward10,
                        icon = Icons.Rounded.Forward10,
                        contentDescription = "Forward 10 seconds",
                        size = metrics.secondaryButtonSize,
                        iconSize = metrics.secondaryIconSize - 2.dp
                    )

                    GlassCircleIconButton(
                        onClick = onNextVideo,
                        enabled = hasNextVideo,
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next Video",
                        size = metrics.secondaryButtonSize,
                        iconSize = metrics.secondaryIconSize - 2.dp
                    )
                }

                // 3. Redesigned Bottom Frosted Cinema Control Dock
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF0C1017).copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.13f)),
                    modifier = Modifier
                        .widthIn(max = metrics.hudBarMaxWidth)
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(
                            horizontal = metrics.hudHorizontalPadding,
                            vertical = metrics.hudBottomVerticalPadding
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = if (metrics.isTablet) 16.dp else 12.dp,
                            vertical = if (metrics.isCompactHeight) 4.dp else 8.dp
                        )
                    ) {
                        val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
                        val showHours = durationMs >= 3_600_000L

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatDuration(currentPositionMs, showHours),
                                color = Color.White,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                style = if (metrics.isTablet) {
                                    MaterialTheme.typography.labelMedium
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                maxLines = 1,
                                softWrap = false
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (metrics.isCompactHeight) 24.dp else 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Slider(
                                    value = currentPositionMs.coerceIn(0L, durationMs.coerceAtLeast(1L)).toFloat(),
                                    onValueChange = { onSeekTo(it.toLong()) },
                                    valueRange = 0f..sliderMax,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                                    ),
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Visual timeline bookmark markers along the seek bar
                                if (bookmarkPositionsMs.isNotEmpty() && durationMs > 0L) {
                                    val markerColor = MaterialTheme.colorScheme.tertiary
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 10.dp)
                                    ) {
                                        val cy = size.height / 2f
                                        val tickHalf = 5.5.dp.toPx()
                                        val strokeW = 2.6.dp.toPx()
                                        bookmarkPositionsMs.forEach { posMs ->
                                            val frac = (posMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                            val x = size.width * frac
                                            drawLine(
                                                color = Color.Black.copy(alpha = 0.55f),
                                                start = Offset(x, cy - tickHalf - 1.dp.toPx()),
                                                end = Offset(x, cy + tickHalf + 1.dp.toPx()),
                                                strokeWidth = strokeW + 2.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                            drawLine(
                                                color = markerColor,
                                                start = Offset(x, cy - tickHalf),
                                                end = Offset(x, cy + tickHalf),
                                                strokeWidth = strokeW,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = formatDuration(durationMs, showHours),
                                color = Color.White.copy(alpha = 0.78f),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Medium,
                                style = if (metrics.isTablet) {
                                    MaterialTheme.typography.labelMedium
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Spacer(modifier = Modifier.height(if (metrics.isCompactHeight) 2.dp else 4.dp))

                        val showGestureHint = metrics.isLandscape || metrics.isTablet
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (showGestureHint) {
                                Arrangement.SpaceBetween
                            } else {
                                Arrangement.SpaceEvenly
                            }
                        ) {
                            if (showGestureHint) {
                                Text(
                                    text = "Swipe to seek • Hold 2x • Pinch zoom",
                                    color = Color.White.copy(alpha = 0.56f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .padding(end = 10.dp)
                                )
                            }

                            Row(
                                modifier = if (showGestureHint) Modifier else Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = if (showGestureHint) {
                                    Arrangement.spacedBy(if (metrics.isNarrowWidth) 6.dp else 8.dp)
                                } else {
                                    Arrangement.SpaceBetween
                                }
                            ) {
                                val isCustomSpeed = abs(playbackSpeed - 1.0f) >= 0.01f
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (showSpeedOverlay || isCustomSpeed) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
                                    } else {
                                        Color.White.copy(alpha = 0.11f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (showSpeedOverlay || isCustomSpeed) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        } else {
                                            Color.White.copy(alpha = 0.14f)
                                        }
                                    ),
                                    onClick = onToggleSpeedOverlay,
                                    modifier = Modifier.testTag("player_speed_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = if (metrics.isTablet) 14.dp else 10.dp,
                                            vertical = if (metrics.isTablet) 8.dp else 6.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Speed,
                                            contentDescription = "Playback Speed",
                                            tint = if (showSpeedOverlay || isCustomSpeed) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.White
                                            },
                                            modifier = Modifier.size(if (metrics.isTablet) 17.dp else 15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = formatPlaybackSpeed(playbackSpeed),
                                            color = Color.White,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            style = if (metrics.isTablet) {
                                                MaterialTheme.typography.labelMedium
                                            } else {
                                                MaterialTheme.typography.labelSmall
                                            },
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                if (isVideoPlayback) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.11f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier.size(if (metrics.isTablet) 44.dp else 38.dp)
                                    ) {
                                        IconButton(
                                            onClick = onStartOver,
                                            modifier = Modifier.testTag("player_start_over_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Replay,
                                                contentDescription = stringResource(R.string.player_start_over),
                                                tint = Color.White,
                                                modifier = Modifier.size(if (metrics.isTablet) 21.dp else 18.dp)
                                            )
                                        }
                                    }
                                }

                                val subtitleActive = activeTrackOverlayTab == TrackOverlayTab.SUBTITLES ||
                                    (subtitlesEnabled && hasSubtitles)
                                Surface(
                                    shape = CircleShape,
                                    color = if (subtitleActive) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
                                    } else {
                                        Color.White.copy(alpha = 0.11f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (subtitleActive) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        } else {
                                            Color.White.copy(alpha = 0.14f)
                                        }
                                    ),
                                    modifier = Modifier.size(if (metrics.isTablet) 44.dp else 38.dp)
                                ) {
                                    IconButton(
                                        onClick = onOpenSubtitlesOverlay,
                                        modifier = Modifier.testTag("player_subtitles_button")
                                    ) {
                                        Icon(
                                            imageVector = if (subtitlesEnabled) {
                                                Icons.Rounded.ClosedCaption
                                            } else {
                                                Icons.Rounded.ClosedCaptionDisabled
                                            },
                                            contentDescription = "Subtitles",
                                            tint = if (subtitleActive) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.White
                                            },
                                            modifier = Modifier.size(if (metrics.isTablet) 21.dp else 18.dp)
                                        )
                                    }
                                }

                                val audioActive = activeTrackOverlayTab == TrackOverlayTab.AUDIO
                                Surface(
                                    shape = CircleShape,
                                    color = if (audioActive) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
                                    } else {
                                        Color.White.copy(alpha = 0.11f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (audioActive) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        } else {
                                            Color.White.copy(alpha = 0.14f)
                                        }
                                    ),
                                    modifier = Modifier.size(if (metrics.isTablet) 44.dp else 38.dp)
                                ) {
                                    IconButton(
                                        onClick = onOpenAudioOverlay,
                                        modifier = Modifier.testTag("player_audio_track_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Audiotrack,
                                            contentDescription = "Audio Language",
                                            tint = if (audioActive) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.White
                                            },
                                            modifier = Modifier.size(if (metrics.isTablet) 21.dp else 18.dp)
                                        )
                                    }
                                }

                                val eqHighlight = showEqualizerOverlay || equalizerEnabled
                                if (equalizerEnabled && (metrics.isLandscape || metrics.isTablet)) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.26f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)),
                                        onClick = onToggleEqualizerOverlay,
                                        modifier = Modifier.testTag("player_equalizer_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = if (metrics.isTablet) 12.dp else 9.dp,
                                                vertical = if (metrics.isTablet) 8.dp else 6.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Equalizer,
                                                contentDescription = stringResource(R.string.video_eq_open_desc),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(if (metrics.isTablet) 17.dp else 15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = equalizerPresetLabel,
                                                color = Color.White,
                                                fontFamily = OutfitFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                style = if (metrics.isTablet) {
                                                    MaterialTheme.typography.labelMedium
                                                } else {
                                                    MaterialTheme.typography.labelSmall
                                                },
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (eqHighlight) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
                                        } else {
                                            Color.White.copy(alpha = 0.11f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (eqHighlight) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                            } else {
                                                Color.White.copy(alpha = 0.14f)
                                            }
                                        ),
                                        modifier = Modifier.size(if (metrics.isTablet) 44.dp else 38.dp)
                                    ) {
                                        IconButton(
                                            onClick = onToggleEqualizerOverlay,
                                            modifier = Modifier.testTag("player_equalizer_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Equalizer,
                                                contentDescription = stringResource(R.string.video_eq_open_desc),
                                                tint = if (eqHighlight) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    Color.White
                                                },
                                                modifier = Modifier.size(if (metrics.isTablet) 21.dp else 18.dp)
                                            )
                                        }
                                    }
                                }

                                val extraVolActive = extraVolumeEnabled && extraVolumePercent > 100
                                val extraVolHighlight = showExtraVolumeOverlay || extraVolActive
                                val extraVolTint = if (extraVolActive && extraVolumePercent > 150) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                                if (extraVolActive) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = extraVolTint.copy(alpha = 0.26f),
                                        border = BorderStroke(1.dp, extraVolTint.copy(alpha = 0.8f)),
                                        onClick = onToggleExtraVolumeOverlay,
                                        modifier = Modifier.testTag("player_extra_volume_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = if (metrics.isTablet) 12.dp else 8.dp,
                                                vertical = if (metrics.isTablet) 8.dp else 6.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = stringResource(R.string.player_extra_volume_title),
                                                tint = extraVolTint,
                                                modifier = Modifier.size(if (metrics.isTablet) 17.dp else 15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "$extraVolumePercent%",
                                                color = Color.White,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                style = if (metrics.isTablet) {
                                                    MaterialTheme.typography.labelMedium
                                                } else {
                                                    MaterialTheme.typography.labelSmall
                                                },
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (extraVolHighlight) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
                                        } else {
                                            Color.White.copy(alpha = 0.11f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (extraVolHighlight) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                            } else {
                                                Color.White.copy(alpha = 0.14f)
                                            }
                                        ),
                                        modifier = Modifier.size(if (metrics.isTablet) 44.dp else 38.dp)
                                    ) {
                                        IconButton(
                                            onClick = onToggleExtraVolumeOverlay,
                                            modifier = Modifier.testTag("player_extra_volume_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = stringResource(R.string.player_extra_volume_title),
                                                tint = if (extraVolHighlight) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    Color.White
                                                },
                                                modifier = Modifier.size(if (metrics.isTablet) 21.dp else 18.dp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = if (isMuted) {
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                                    } else {
                                        Color.White.copy(alpha = 0.11f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isMuted) {
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                                        } else {
                                            Color.White.copy(alpha = 0.14f)
                                        }
                                    ),
                                    modifier = Modifier.size(if (metrics.isTablet) 44.dp else 38.dp)
                                ) {
                                    IconButton(
                                        onClick = onToggleMute,
                                        modifier = Modifier.testTag("player_mute_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isMuted) {
                                                Icons.AutoMirrored.Rounded.VolumeOff
                                            } else {
                                                Icons.AutoMirrored.Rounded.VolumeUp
                                            },
                                            contentDescription = if (isMuted) "Unmute Audio" else "Mute Audio",
                                            tint = if (isMuted) MaterialTheme.colorScheme.error else Color.White,
                                            modifier = Modifier.size(if (metrics.isTablet) 21.dp else 18.dp)
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.11f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                    modifier = Modifier.size(if (metrics.isTablet) 44.dp else 38.dp)
                                ) {
                                    IconButton(
                                        onClick = onLockControls,
                                        modifier = Modifier.testTag("player_lock_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LockOpen,
                                            contentDescription = "Lock Controls",
                                            tint = Color.White,
                                            modifier = Modifier.size(if (metrics.isTablet) 21.dp else 18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCircleIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color(0xFF0C1017).copy(alpha = if (enabled) 0.56f else 0.30f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (enabled) 0.16f else 0.08f)),
        modifier = modifier.size(size)
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) Color.White else Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
