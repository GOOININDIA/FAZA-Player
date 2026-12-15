package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import kotlin.math.roundToLong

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
    data class PlaybackSpeed(
        val speed: Float,
        val baseSpeed: Float
    ) : PlayerGestureFeedback
    data class VideoZoom(val percent: Int) : PlayerGestureFeedback
    data class StatusBadge(val label: String, val icon: ImageVector) : PlayerGestureFeedback
}

@Composable
internal fun PlayerGestureFeedbackOverlay(
    feedback: PlayerGestureFeedback?,
    isSpeedBoostActive: Boolean,
    speedSwipeEnabled: Boolean = true,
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
                        text = if (speedSwipeEnabled) {
                            stringResource(R.string.player_speed_boost_slide_hint)
                        } else {
                            "2x Speed"
                        },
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

        // Center Tap-and-Swipe Playback Speed HUD
        val speedFeedback = feedback as? PlayerGestureFeedback.PlaybackSpeed
        AnimatedVisibility(
            visible = speedFeedback != null,
            enter = fadeIn(tween(110)) + scaleIn(tween(140), initialScale = 0.94f),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            speedFeedback?.let { speedState ->
                val clamped = speedState.speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
                val progress = ((clamped - MIN_PLAYBACK_SPEED) / (MAX_PLAYBACK_SPEED - MIN_PLAYBACK_SPEED))
                    .coerceIn(0f, 1f)
                val normalMarkFraction = ((1.0f - MIN_PLAYBACK_SPEED) / (MAX_PLAYBACK_SPEED - MIN_PLAYBACK_SPEED))
                    .coerceIn(0f, 1f)
                val speedTag = when {
                    abs(clamped - 1.0f) < 0.01f -> "Normal"
                    clamped > 1.0f -> "Faster"
                    else -> "Slower"
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF0C1017).copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 270.dp)
                        .testTag("player_speed_gesture_hud")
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
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.player_speed_title),
                                color = Color.White.copy(alpha = 0.78f),
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Medium,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = speedTag,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatPlaybackSpeed(clamped),
                            color = Color.White,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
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
                            // 1.0x Normal speed tick indicator
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(normalMarkFraction)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.85f))
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatPlaybackSpeed(MIN_PLAYBACK_SPEED),
                                color = Color.White.copy(alpha = 0.55f),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp
                            )
                            Text(
                                text = stringResource(R.string.player_speed_gesture_hud_hint),
                                color = Color.White.copy(alpha = 0.65f),
                                fontFamily = OutfitFontFamily,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = formatPlaybackSpeed(MAX_PLAYBACK_SPEED),
                                color = Color.White.copy(alpha = 0.55f),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp
                            )
                        }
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

        // Minimalist Transparent Video Zoom Percentage Indicator (e.g. 100%, 150%, 200%, 300%)
        val zoomFeedback = feedback as? PlayerGestureFeedback.VideoZoom
        var lastZoomPercent by remember { mutableIntStateOf(100) }
        if (zoomFeedback != null) {
            lastZoomPercent = zoomFeedback.percent
        }
        AnimatedVisibility(
            visible = zoomFeedback != null,
            enter = fadeIn(tween(110)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.56f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.testTag("player_zoom_percentage_hud")
            ) {
                Text(
                    text = stringResource(R.string.player_zoom_percent_format, lastZoomPercent),
                    color = Color.White,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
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

private val OverlayOnSurface = Color(0xFFF4F5F7)
private val OverlayOnSurfaceVariant = Color(0xFFA4AAB6)
private val OverlaySurfaceContainer = Color(0xFF1B1F26)
private val OverlaySurfaceContainerHigh = Color(0xFF252A34)
private val OverlayOutlineVariant = Color(0xFF2F3542)
private val OverlayLiveDotGreen = Color(0xFF22C55E)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PlayerTransportHud(
    visible: Boolean,
    controlsLocked: Boolean,
    videoTitle: String,
    videoFormatBadge: String?,
    isPlaying: Boolean,
    isVideoPlayback: Boolean,
    isMuted: Boolean,
    hasNextVideo: Boolean,
    currentPositionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    showSpeedOverlay: Boolean,
    extraVolumeOptionEnabled: Boolean = true,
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
    videoZoomPercent: Int = 100,
    onResetVideoZoom: () -> Unit = {},
    topBarExpanded: Boolean = false,
    onToggleTopBarExpanded: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val onAccentColor = MaterialTheme.colorScheme.onPrimary

    Box(modifier = modifier.fillMaxSize()) {
        // Locked-state Unlock Pill with smooth fade & subtle scale
        AnimatedVisibility(
            visible = visible && controlsLocked,
            enter = fadeIn(animationSpec = tween(durationMillis = 260, easing = LinearOutSlowInEasing)) +
                scaleIn(
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    initialScale = 0.92f
                ),
            exit = fadeOut(animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)) +
                scaleOut(
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                    targetScale = 0.94f
                ),
            modifier = Modifier.fillMaxSize()
        ) {
            // Minimalist Bottom-Right Unlock Pill matching reference design
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .displayCutoutPadding()
                    .navigationBarsPadding()
                    .padding(
                        horizontal = metrics.hudHorizontalPadding,
                        vertical = metrics.hudBottomVerticalPadding
                    )
            ) {
                Surface(
                    onClick = onUnlockControls,
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    border = null,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .testTag("player_unlock_controls_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Unlock player controls",
                            tint = OverlayOnSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Unlock",
                            color = OverlayOnSurface,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Main Cinema Transport Controls HUD with smooth fade-in / fade-out & choreographed motion
        AnimatedVisibility(
            visible = visible && !controlsLocked,
            enter = fadeIn(animationSpec = tween(durationMillis = 260, easing = LinearOutSlowInEasing)),
            exit = fadeOut(animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Subtle Top & Bottom Gradient Scrims (clean cinema framing without heavy boxes)
                val topScrimHeight by animateDpAsState(
                    targetValue = (if (metrics.isCompactHeight) 92.dp else 118.dp) +
                        if (topBarExpanded) 58.dp else 0.dp,
                    animationSpec = tween(durationMillis = 220),
                    label = "top_scrim_height"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topScrimHeight)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.84f),
                                    0.58f to Color.Black.copy(alpha = 0.42f),
                                    1.0f to Color.Transparent
                                )
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (metrics.isCompactHeight) 120.dp else 152.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.45f to Color.Black.copy(alpha = 0.50f),
                                    1.0f to Color.Black.copy(alpha = 0.90f)
                                )
                            )
                        )
                )

                // Safe-Area Interactive HUD Container
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .displayCutoutPadding()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    // 1. Minimalist Top Bar + Expandable "Show More / Show Less" Options Tray
                    val hasHiddenActiveFeature = bookmarkPositionsMs.isNotEmpty() ||
                        equalizerEnabled ||
                        (extraVolumeOptionEnabled && extraVolumeEnabled && extraVolumePercent > 100) ||
                        abs(playbackSpeed - 1.0f) >= 0.01f
                    Column(
                        modifier = Modifier
                            .widthIn(max = metrics.hudBarMaxWidth)
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .animateEnterExit(
                                enter = fadeIn(tween(durationMillis = 260, easing = LinearOutSlowInEasing)) +
                                    slideInVertically(tween(durationMillis = 280, easing = FastOutSlowInEasing)) { -it / 6 },
                                exit = fadeOut(tween(durationMillis = 300, easing = FastOutSlowInEasing)) +
                                    slideOutVertically(tween(durationMillis = 300, easing = FastOutSlowInEasing)) { -it / 6 }
                            )
                            .padding(
                                horizontal = metrics.hudHorizontalPadding,
                                vertical = metrics.hudTopVerticalPadding
                            ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Left: Back + Status Dot + Title + Format Badge
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MinimalistHudIconButton(
                                    onClick = onClose,
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Go back",
                                    size = 44.dp,
                                    iconSize = 22.dp,
                                    tint = OverlayOnSurface,
                                    modifier = Modifier.testTag("player_close_button")
                                )

                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isPlaying) OverlayLiveDotGreen else OverlayOnSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                )

                                Text(
                                    text = videoTitle,
                                    color = OverlayOnSurface,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = if (metrics.isNarrowWidth) 15.sp else 18.sp,
                                    lineHeight = if (metrics.isNarrowWidth) 20.sp else 24.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .testTag("player_header_title")
                                )

                                if (!videoFormatBadge.isNullOrBlank() && !metrics.isNarrowWidth) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = OverlaySurfaceContainerHigh.copy(alpha = 0.82f)
                                    ) {
                                        Text(
                                            text = videoFormatBadge,
                                            color = OverlayOnSurfaceVariant,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.sp,
                                            letterSpacing = 0.25.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            // Right: Quick Layout Size Adjust + Quick Rotate + Show More / Show Less Toggle
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (videoZoomPercent > 100) {
                                    Surface(
                                        onClick = onResetVideoZoom,
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.Transparent,
                                        border = null,
                                        modifier = Modifier.testTag("player_reset_zoom_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = if (metrics.isNarrowWidth) 8.dp else 10.dp,
                                                vertical = 8.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.RestartAlt,
                                                contentDescription = stringResource(R.string.player_zoom_reset_desc),
                                                tint = accentColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.player_zoom_percent_format, videoZoomPercent),
                                                color = accentColor,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = if (metrics.isNarrowWidth) 11.sp else 12.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                val isCustomLayout = activeResizeMode != ResizeModeOption.FIT
                                Surface(
                                    onClick = onCycleResizeMode,
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Transparent,
                                    border = null,
                                    modifier = Modifier.testTag("player_resize_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = if (metrics.isNarrowWidth) 8.dp else 10.dp,
                                            vertical = 8.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FitScreen,
                                            contentDescription = stringResource(R.string.player_layout_size_adjust_desc),
                                            tint = if (isCustomLayout) accentColor else OverlayOnSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = activeResizeMode.label,
                                            color = if (isCustomLayout) accentColor else OverlayOnSurface,
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = if (metrics.isNarrowWidth) 11.sp else 12.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                MinimalistHudIconButton(
                                    onClick = onToggleOrientation,
                                    icon = Icons.Rounded.ScreenRotation,
                                    contentDescription = stringResource(R.string.player_rotate_button_desc),
                                    size = 44.dp,
                                    iconSize = 20.dp,
                                    tint = OverlayOnSurface,
                                    modifier = Modifier.testTag("player_orientation_button")
                                )

                                Surface(
                                    onClick = onToggleTopBarExpanded,
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Transparent,
                                    border = null,
                                    modifier = Modifier.testTag("player_top_more_less_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (!topBarExpanded && hasHiddenActiveFeature) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(accentColor)
                                            )
                                        }
                                        Text(
                                            text = stringResource(
                                                if (topBarExpanded) R.string.player_top_show_less
                                                else R.string.player_top_show_more
                                            ),
                                            color = if (topBarExpanded) accentColor else OverlayOnSurface,
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Icon(
                                            imageVector = if (topBarExpanded) {
                                                Icons.Rounded.ExpandLess
                                            } else {
                                                Icons.Rounded.ExpandMore
                                            },
                                            contentDescription = stringResource(
                                                if (topBarExpanded) R.string.player_top_show_less_desc
                                                else R.string.player_top_show_more_desc
                                            ),
                                            tint = if (topBarExpanded) accentColor else OverlayOnSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Expandable Top Options Bar (revealed when "Show More" is tapped)
                        AnimatedVisibility(
                            visible = topBarExpanded,
                            enter = expandVertically(animationSpec = tween(220)) + fadeIn(tween(180)),
                            exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(140))
                        ) {
                            val topCcActive = activeTrackOverlayTab == TrackOverlayTab.SUBTITLES ||
                                (subtitlesEnabled && (hasSubtitles || activeTrackOverlayTab == null))
                            val topAudioActive = activeTrackOverlayTab == TrackOverlayTab.AUDIO
                            val topIsCustomSpeed = abs(playbackSpeed - 1.0f) >= 0.01f
                            val topExtraVolActive = extraVolumeEnabled && extraVolumePercent > 100

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("player_top_more_options_bar"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TopHudOptionChip(
                                    icon = Icons.Rounded.BookmarkAdd,
                                    label = stringResource(R.string.player_top_option_add_mark),
                                    contentDescription = stringResource(R.string.bookmark_quick_add_desc),
                                    highlighted = false,
                                    accentColor = accentColor,
                                    onClick = onQuickAddBookmark,
                                    modifier = Modifier.testTag("player_quick_bookmark_button")
                                )

                                TopHudOptionChip(
                                    icon = Icons.Rounded.Bookmarks,
                                    label = if (bookmarkPositionsMs.isNotEmpty()) {
                                        "${stringResource(R.string.player_top_option_marks)} (${bookmarkPositionsMs.size})"
                                    } else {
                                        stringResource(R.string.player_top_option_marks)
                                    },
                                    contentDescription = stringResource(R.string.bookmark_open_list_desc),
                                    highlighted = showBookmarksOverlay || bookmarkPositionsMs.isNotEmpty(),
                                    accentColor = accentColor,
                                    onClick = onToggleBookmarksOverlay,
                                    modifier = Modifier.testTag("player_bookmarks_button")
                                )

                                TopHudOptionChip(
                                    icon = Icons.Rounded.PictureInPictureAlt,
                                    label = stringResource(R.string.player_top_option_mini_player),
                                    contentDescription = stringResource(R.string.player_mini_enter),
                                    highlighted = false,
                                    accentColor = accentColor,
                                    onClick = onEnterMiniPlayer,
                                    modifier = Modifier.testTag("player_pip_button")
                                )

                                TopHudOptionChip(
                                    icon = Icons.Rounded.Speed,
                                    label = formatPlaybackSpeed(playbackSpeed),
                                    contentDescription = "Playback speed",
                                    highlighted = showSpeedOverlay || topIsCustomSpeed,
                                    accentColor = accentColor,
                                    onClick = onToggleSpeedOverlay,
                                    modifier = Modifier.testTag("player_top_speed_button")
                                )

                                TopHudOptionChip(
                                    icon = Icons.Rounded.GraphicEq,
                                    label = if (equalizerEnabled) {
                                        "EQ · $equalizerPresetLabel"
                                    } else {
                                        stringResource(R.string.player_top_option_equalizer)
                                    },
                                    contentDescription = stringResource(R.string.video_eq_open_desc),
                                    highlighted = showEqualizerOverlay || equalizerEnabled,
                                    accentColor = accentColor,
                                    onClick = onToggleEqualizerOverlay,
                                    modifier = Modifier.testTag("player_top_equalizer_button")
                                )

                                if (extraVolumeOptionEnabled) {
                                    TopHudOptionChip(
                                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                        label = if (topExtraVolActive) {
                                            "${stringResource(R.string.player_top_option_extra_vol)} $extraVolumePercent%"
                                        } else {
                                            stringResource(R.string.player_top_option_extra_vol)
                                        },
                                        contentDescription = stringResource(R.string.player_extra_volume_title),
                                        highlighted = showExtraVolumeOverlay || topExtraVolActive,
                                        accentColor = accentColor,
                                        onClick = onToggleExtraVolumeOverlay,
                                        modifier = Modifier.testTag("player_top_extra_volume_button")
                                    )
                                }

                                TopHudOptionChip(
                                    icon = Icons.Rounded.ClosedCaption,
                                    label = stringResource(R.string.player_top_option_subtitles),
                                    contentDescription = "Subtitles",
                                    highlighted = topCcActive,
                                    accentColor = accentColor,
                                    onClick = onOpenSubtitlesOverlay,
                                    modifier = Modifier.testTag("player_top_subtitles_button")
                                )

                                TopHudOptionChip(
                                    icon = Icons.Rounded.MusicNote,
                                    label = stringResource(R.string.player_top_option_audio),
                                    contentDescription = "Audio track",
                                    highlighted = topAudioActive,
                                    accentColor = accentColor,
                                    onClick = onOpenAudioOverlay,
                                    modifier = Modifier.testTag("player_top_audio_button")
                                )

                                TopHudOptionChip(
                                    icon = Icons.Rounded.RestartAlt,
                                    label = stringResource(R.string.player_top_option_restart),
                                    contentDescription = stringResource(R.string.player_top_option_restart),
                                    highlighted = false,
                                    accentColor = accentColor,
                                    onClick = onStartOver,
                                    modifier = Modifier.testTag("player_top_restart_button")
                                )

                                TopHudOptionChip(
                                    icon = Icons.Rounded.LockOpen,
                                    label = stringResource(R.string.player_top_option_lock),
                                    contentDescription = "Lock player controls",
                                    highlighted = false,
                                    accentColor = accentColor,
                                    onClick = onLockControls,
                                    modifier = Modifier.testTag("player_top_lock_button")
                                )

                                TopHudOptionChip(
                                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                                    label = stringResource(R.string.player_top_option_gestures),
                                    contentDescription = stringResource(R.string.gesture_tutorial_open),
                                    highlighted = false,
                                    accentColor = accentColor,
                                    onClick = onOpenGestureTutorial,
                                    modifier = Modifier.testTag("player_gesture_guide_button")
                                )
                            }
                        }
                    }

                    // 2. Open Center Transport Controls (clean bare icons + focal solid accent Play/Pause)
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .animateEnterExit(
                                enter = fadeIn(tween(durationMillis = 240, easing = LinearOutSlowInEasing)) +
                                    scaleIn(
                                        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                        initialScale = 0.94f
                                    ),
                                exit = fadeOut(tween(durationMillis = 280, easing = FastOutSlowInEasing)) +
                                    scaleOut(
                                        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                        targetScale = 0.96f
                                    )
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.transportSpacing)
                    ) {
                        MinimalistHudIconButton(
                            onClick = onPreviousVideo,
                            icon = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous video",
                            size = 48.dp,
                            iconSize = metrics.secondaryIconSize - 3.dp,
                            tint = OverlayOnSurface
                        )

                        MinimalistHudIconButton(
                            onClick = onRewind10,
                            icon = Icons.Rounded.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            size = metrics.secondaryButtonSize,
                            iconSize = metrics.secondaryIconSize,
                            tint = OverlayOnSurface
                        )

                        // Focal Solid Accent Play/Pause Button (exact focal circle from reference)
                        Surface(
                            onClick = onTogglePlayPause,
                            shape = CircleShape,
                            color = accentColor,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(metrics.playButtonSize)
                                .testTag("player_play_pause_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause video" else "Play video",
                                    tint = onAccentColor,
                                    modifier = Modifier.size(metrics.playIconSize)
                                )
                            }
                        }

                        MinimalistHudIconButton(
                            onClick = onForward10,
                            icon = Icons.Rounded.Forward10,
                            contentDescription = "Forward 10 seconds",
                            size = metrics.secondaryButtonSize,
                            iconSize = metrics.secondaryIconSize,
                            tint = OverlayOnSurface
                        )

                        MinimalistHudIconButton(
                            onClick = onNextVideo,
                            enabled = hasNextVideo,
                            icon = Icons.Rounded.SkipNext,
                            contentDescription = "Next video",
                            size = 48.dp,
                            iconSize = metrics.secondaryIconSize - 3.dp,
                            tint = if (hasNextVideo) OverlayOnSurface else OverlayOnSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }

                    // 3. Minimalist Bottom Scrubber & Utility Bar (directly over bottom gradient scrim)
                    Column(
                        modifier = Modifier
                            .widthIn(max = metrics.hudBarMaxWidth)
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .animateEnterExit(
                                enter = fadeIn(tween(durationMillis = 260, easing = LinearOutSlowInEasing)) +
                                    slideInVertically(tween(durationMillis = 280, easing = FastOutSlowInEasing)) { it / 6 },
                                exit = fadeOut(tween(durationMillis = 300, easing = FastOutSlowInEasing)) +
                                    slideOutVertically(tween(durationMillis = 300, easing = FastOutSlowInEasing)) { it / 6 }
                            )
                            .padding(
                                horizontal = metrics.hudHorizontalPadding,
                                vertical = metrics.hudBottomVerticalPadding
                            ),
                        verticalArrangement = Arrangement.spacedBy(if (metrics.isCompactHeight) 6.dp else 8.dp)
                    ) {
                        val showHours = durationMs >= 3_600_000L
                        var scrubbingFraction by remember { mutableStateOf<Float?>(null) }
                        val displayPositionMs = scrubbingFraction?.let { frac ->
                            (frac * durationMs.coerceAtLeast(0L)).roundToLong()
                        } ?: currentPositionMs

                        // Scrubber Row: Current Time — Custom Buffered Minimalist Track — Total Time
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = formatDuration(displayPositionMs, showHours),
                                color = OverlayOnSurface,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("player_time_current")
                            )

                            MinimalistVideoScrubber(
                                positionMs = displayPositionMs,
                                bufferedPositionMs = bufferedPositionMs,
                                durationMs = durationMs,
                                bookmarkPositionsMs = bookmarkPositionsMs,
                                accentColor = accentColor,
                                onScrubPreview = { frac -> scrubbingFraction = frac },
                                onSeekCommitted = { targetMs ->
                                    scrubbingFraction = null
                                    onSeekTo(targetMs)
                                },
                                onScrubCancel = { scrubbingFraction = null },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("player_scrubber_track")
                            )

                            Text(
                                text = formatDuration(durationMs, showHours),
                                color = OverlayOnSurfaceVariant,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("player_time_duration")
                            )
                        }

                        // Utility Controls Row: Subtle Gesture Hint (left) | Clean Pill & Icon Controls (right)
                        val showGestureHint = metrics.isLandscape || metrics.isTablet
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (showGestureHint) {
                                Arrangement.SpaceBetween
                            } else {
                                Arrangement.Center
                            }
                        ) {
                            if (showGestureHint) {
                                Text(
                                    text = "Swipe to seek · Tap & swipe speed · Pinch zoom",
                                    color = OverlayOnSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .padding(end = 12.dp)
                                )
                            }

                            Row(
                                modifier = if (showGestureHint) Modifier else Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = if (showGestureHint) {
                                    Arrangement.spacedBy(4.dp)
                                } else {
                                    Arrangement.SpaceBetween
                                }
                            ) {
                                // Speed Option (1x)
                                val isCustomSpeed = abs(playbackSpeed - 1.0f) >= 0.01f
                                val speedHighlighted = showSpeedOverlay || isCustomSpeed
                                Surface(
                                    onClick = onToggleSpeedOverlay,
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Transparent,
                                    border = null,
                                    modifier = Modifier.testTag("player_speed_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Speed,
                                            contentDescription = "Playback speed",
                                            tint = if (speedHighlighted) accentColor else OverlayOnSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = formatPlaybackSpeed(playbackSpeed),
                                            color = if (speedHighlighted) accentColor else OverlayOnSurface,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                // CC Option (accent tint when subtitles enabled/active, clean bare label when off)
                                val ccActive = activeTrackOverlayTab == TrackOverlayTab.SUBTITLES ||
                                    (subtitlesEnabled && (hasSubtitles || activeTrackOverlayTab == null))
                                Surface(
                                    onClick = onOpenSubtitlesOverlay,
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Transparent,
                                    border = null,
                                    modifier = Modifier.testTag("player_subtitles_button")
                                ) {
                                    Text(
                                        text = "CC",
                                        color = if (ccActive) accentColor else OverlayOnSurface,
                                        fontWeight = if (ccActive) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }

                                // Audio Track Icon
                                val audioActive = activeTrackOverlayTab == TrackOverlayTab.AUDIO
                                MinimalistHudIconButton(
                                    onClick = onOpenAudioOverlay,
                                    icon = Icons.Rounded.MusicNote,
                                    contentDescription = "Audio track",
                                    size = 40.dp,
                                    iconSize = 20.dp,
                                    tint = if (audioActive) accentColor else OverlayOnSurface,
                                    modifier = Modifier.testTag("player_audio_track_button")
                                )

                                // Equalizer Icon (with subtle active indicator dot when EQ is enabled)
                                val eqHighlight = showEqualizerOverlay || equalizerEnabled
                                Box(contentAlignment = Alignment.Center) {
                                    MinimalistHudIconButton(
                                        onClick = onToggleEqualizerOverlay,
                                        icon = Icons.Rounded.GraphicEq,
                                        contentDescription = stringResource(R.string.video_eq_open_desc),
                                        size = 40.dp,
                                        iconSize = 20.dp,
                                        tint = if (eqHighlight) accentColor else OverlayOnSurface,
                                        modifier = Modifier.testTag("player_equalizer_button")
                                    )
                                    if (equalizerEnabled && !showEqualizerOverlay) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 6.dp, end = 6.dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(accentColor)
                                        )
                                    }
                                }

                                // Volume / Mute Icon (tap = mute/unmute, long-press = Extra Volume 200% boost when enabled)
                                val extraVolActive = extraVolumeOptionEnabled && extraVolumeEnabled && extraVolumePercent > 100
                                if (extraVolActive) {
                                    val boostTint = if (extraVolumePercent > 150) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        accentColor
                                    }
                                    Surface(
                                        onClick = onToggleExtraVolumeOverlay,
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.Transparent,
                                        border = null,
                                        modifier = Modifier.testTag("player_extra_volume_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = stringResource(R.string.player_extra_volume_title),
                                                tint = boostTint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "$extraVolumePercent%",
                                                color = boostTint,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .combinedClickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(bounded = true, color = OverlayOnSurface),
                                                role = Role.Button,
                                                onClickLabel = if (isMuted) "Unmute audio" else "Mute audio",
                                                onClick = onToggleMute,
                                                onLongClick = if (extraVolumeOptionEnabled) onToggleExtraVolumeOverlay else null
                                            )
                                            .testTag("player_mute_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isMuted) {
                                                Icons.AutoMirrored.Rounded.VolumeOff
                                            } else {
                                                Icons.AutoMirrored.Rounded.VolumeUp
                                            },
                                            contentDescription = if (isMuted) "Unmute audio" else "Toggle mute",
                                            tint = when {
                                                isMuted -> MaterialTheme.colorScheme.error
                                                showExtraVolumeOverlay -> accentColor
                                                else -> OverlayOnSurface
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                // Lock Controls Icon
                                MinimalistHudIconButton(
                                    onClick = onLockControls,
                                    icon = Icons.Rounded.LockOpen,
                                    contentDescription = "Lock player controls",
                                    size = 40.dp,
                                    iconSize = 20.dp,
                                    tint = OverlayOnSurface,
                                    modifier = Modifier.testTag("player_lock_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopHudOptionChip(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    highlighted: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border = null,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) accentColor else OverlayOnSurface,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = if (highlighted) accentColor else OverlayOnSurface,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun MinimalistHudIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    tint: Color,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(size)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.45f),
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun MinimalistVideoScrubber(
    positionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    bookmarkPositionsMs: List<Long>,
    accentColor: Color,
    onScrubPreview: (Float) -> Unit,
    onSeekCommitted: (Long) -> Unit,
    onScrubCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val latestDurationMs by rememberUpdatedState(durationMs)
    val latestOnScrubPreview by rememberUpdatedState(onScrubPreview)
    val latestOnSeekCommitted by rememberUpdatedState(onSeekCommitted)
    val latestOnScrubCancel by rememberUpdatedState(onScrubCancel)

    val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
    val progressFraction = if (isDragging) {
        dragFraction
    } else {
        (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    }
    val bufferedFraction = (bufferedPositionMs.toFloat() / safeDuration)
        .coerceIn(progressFraction, 1f)
    val bookmarkColor = MaterialTheme.colorScheme.tertiary

    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 9.dp else 7.dp,
        animationSpec = tween(durationMillis = 100),
        label = "scrubber_thumb_radius"
    )

    Box(
        modifier = modifier
            .height(28.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val dur = latestDurationMs
                    if (dur <= 0L) return@awaitEachGesture

                    down.consume()
                    val primaryId = down.id
                    isDragging = true
                    var latestFrac = (down.position.x / trackWidthPx).coerceIn(0f, 1f)
                    dragFraction = latestFrac
                    latestOnScrubPreview(latestFrac)

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            val primary = pressed.firstOrNull { it.id == primaryId }
                            if (primary != null) {
                                latestFrac = (primary.position.x / trackWidthPx).coerceIn(0f, 1f)
                                dragFraction = latestFrac
                                latestOnScrubPreview(latestFrac)
                            }
                            event.changes.forEach { it.consume() }
                        }
                        val commitDur = latestDurationMs
                        if (commitDur > 0L) {
                            latestOnSeekCommitted((latestFrac * commitDur).roundToLong())
                        } else {
                            latestOnScrubCancel()
                        }
                    } finally {
                        isDragging = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackHeightPx = 5.5.dp.toPx()
            val cy = size.height / 2f
            val trackTop = cy - trackHeightPx / 2f
            val cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)

            // Base Track
            drawRoundRect(
                color = OverlayOnSurface.copy(alpha = 0.20f),
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackHeightPx),
                cornerRadius = cornerRadius
            )

            // Buffered Track
            if (bufferedFraction > 0f) {
                drawRoundRect(
                    color = OverlayOnSurface.copy(alpha = 0.25f),
                    topLeft = Offset(0f, trackTop),
                    size = Size((size.width * bufferedFraction).coerceIn(0f, size.width), trackHeightPx),
                    cornerRadius = cornerRadius
                )
            }

            // Active Accent Fill
            val fillWidth = (size.width * progressFraction).coerceIn(0f, size.width)
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(0f, trackTop),
                    size = Size(fillWidth, trackHeightPx),
                    cornerRadius = cornerRadius
                )
            }

            // Subtle Bookmark Markers
            if (bookmarkPositionsMs.isNotEmpty() && durationMs > 0L) {
                val tickHalf = 4.5.dp.toPx()
                val strokeW = 2.dp.toPx()
                bookmarkPositionsMs.forEach { posMs ->
                    val frac = (posMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    val x = size.width * frac
                    drawLine(
                        color = Color.Black.copy(alpha = 0.55f),
                        start = Offset(x, cy - tickHalf - 1.dp.toPx()),
                        end = Offset(x, cy + tickHalf + 1.dp.toPx()),
                        strokeWidth = strokeW + 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = bookmarkColor,
                        start = Offset(x, cy - tickHalf),
                        end = Offset(x, cy + tickHalf),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Crisp White Thumb with Accent Border (matches HTML thumb style)
            val thumbRadiusPx = thumbRadius.toPx()
            val thumbBorderPx = 2.dp.toPx()
            val thumbX = fillWidth.coerceIn(thumbRadiusPx, (size.width - thumbRadiusPx).coerceAtLeast(thumbRadiusPx))
            drawCircle(
                color = OverlayOnSurface,
                radius = thumbRadiusPx,
                center = Offset(thumbX, cy)
            )
            drawCircle(
                color = accentColor,
                radius = thumbRadiusPx,
                center = Offset(thumbX, cy),
                style = Stroke(width = thumbBorderPx)
            )
        }
    }
}

internal fun extractTitleAndFormatBadge(
    displayName: String?,
    mimeType: String?
): Pair<String, String?> {
    val rawName = displayName?.trim().orEmpty()
    val dotIndex = rawName.lastIndexOf('.')
    val extFromName = if (dotIndex in 1 until rawName.lastIndex) {
        rawName.substring(dotIndex + 1).trim()
    } else {
        ""
    }
    val validExt = extFromName
        .takeIf { it.length in 2..5 && it.all { ch -> ch.isLetterOrDigit() } }
        ?.uppercase()

    val cleanTitle = if (validExt != null && dotIndex > 0) {
        rawName.substring(0, dotIndex).trim().ifBlank { rawName }
    } else {
        rawName
    }

    val badge = validExt ?: when {
        mimeType == null -> null
        mimeType.contains("matroska", ignoreCase = true) -> "MKV"
        mimeType.contains("mp4", ignoreCase = true) -> "MP4"
        mimeType.contains("webm", ignoreCase = true) -> "WEBM"
        mimeType.contains("quicktime", ignoreCase = true) -> "MOV"
        mimeType.contains("msvideo", ignoreCase = true) || mimeType.contains("avi", ignoreCase = true) -> "AVI"
        mimeType.contains("mpeg", ignoreCase = true) -> "MPEG"
        mimeType.contains("3gpp", ignoreCase = true) -> "3GP"
        else -> null
    }
    return cleanTitle to badge
}
