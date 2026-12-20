package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.components.AutoFitText
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

const val MIN_PLAYBACK_SPEED = 0.5f
const val MAX_PLAYBACK_SPEED = 5.0f
private const val PLAYBACK_SPEED_STEP = 0.25f

enum class PlaybackSpeedOption(
    val speed: Float,
    val label: String,
    val caption: String
) {
    HALF(0.5f, "0.5x", "Slow"),
    THREE_QUARTER(0.75f, "0.75x", "Calm"),
    NORMAL(1.0f, "1x", "Normal"),
    ONE_QUARTER(1.25f, "1.25x", "Brisk"),
    FAST(1.5f, "1.5x", "Fast"),
    DOUBLE(2.0f, "2x", "Double"),
    TWO_HALF(2.5f, "2.5x", "Quick"),
    TRIPLE(3.0f, "3x", "Turbo"),
    QUADRUPLE(4.0f, "4x", "Hyper"),
    QUINTUPLE(5.0f, "5x", "Max")
}

internal fun snapPlaybackSpeed(speed: Float): Float {
    val clamped = speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
    val snappedSteps = ((clamped - MIN_PLAYBACK_SPEED) / PLAYBACK_SPEED_STEP).roundToInt()
    val snapped = MIN_PLAYBACK_SPEED + snappedSteps * PLAYBACK_SPEED_STEP
    return ((snapped * 100f).roundToInt() / 100f).coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
}

internal fun formatPlaybackSpeed(speed: Float): String {
    val clamped = speed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
    val roundedHundredths = (clamped * 100f).roundToInt()
    return when {
        roundedHundredths % 100 == 0 -> "${roundedHundredths / 100}x"
        roundedHundredths % 10 == 0 -> String.format(Locale.US, "%.1fx", roundedHundredths / 100f)
        else -> String.format(Locale.US, "%.2fx", roundedHundredths / 100f)
    }
}

@Composable
fun PlaybackSpeedOverlay(
    visible: Boolean,
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(150)),
        modifier = modifier.fillMaxSize()
    ) {
        val clampedSpeed = currentSpeed.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED)
        val isNormalSpeed = abs(clampedSpeed - 1.0f) < 0.01f
        val canDecrease = clampedSpeed > MIN_PLAYBACK_SPEED + 0.01f
        val canIncrease = clampedSpeed < MAX_PLAYBACK_SPEED - 0.01f

        val backdropInteraction = remember { MutableInteractionSource() }
        val cardInteraction = remember { MutableInteractionSource() }
        val presetListState = rememberLazyListState()

        LaunchedEffect(visible) {
            if (visible) {
                val activeIndex = PlaybackSpeedOption.entries
                    .indexOfFirst { abs(it.speed - clampedSpeed) < 0.01f }
                if (activeIndex >= 0) {
                    presetListState.scrollToItem((activeIndex - 1).coerceAtLeast(0))
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = backdropInteraction,
                    indication = null,
                    onClick = onDismiss
                )
                .displayCutoutPadding()
        ) {
            val metrics = remember(maxWidth, maxHeight) {
                computeAdaptivePlayerMetrics(maxWidth, maxHeight)
            }
            val cardMaxHeight = (maxHeight - metrics.speedOverlayBottomPadding - 16.dp).coerceAtLeast(180.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = metrics.hudHorizontalPadding,
                        end = metrics.hudHorizontalPadding,
                        top = 12.dp,
                        bottom = metrics.speedOverlayBottomPadding
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    modifier = Modifier
                        .animateEnterExit(
                            enter = slideInVertically(
                                animationSpec = tween(200),
                                initialOffsetY = { it / 3 }
                            ) + scaleIn(
                                animationSpec = tween(200),
                                initialScale = 0.95f
                            ),
                            exit = slideOutVertically(
                                animationSpec = tween(150),
                                targetOffsetY = { it / 3 }
                            ) + scaleOut(
                                animationSpec = tween(150),
                                targetScale = 0.95f
                            )
                        )
                        .fillMaxWidth()
                        .widthIn(max = metrics.speedOverlayMaxWidth + 40.dp)
                        .heightIn(max = cardMaxHeight)
                        .clickable(
                            interactionSource = cardInteraction,
                            indication = null,
                            onClick = {}
                        )
                        .testTag("player_speed_overlay"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                    tonalElevation = 8.dp,
                    shadowElevation = 12.dp,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        // Header row: Title + Active Speed Badge + Quick Reset 1x + Close
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            AutoFitText(
                                text = stringResource(R.string.player_speed_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                minVisualSizeDp = 9.dp,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = formatPlaybackSpeed(clampedSpeed),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("player_speed_active_badge")
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            if (!isNormalSpeed) {
                                Surface(
                                    onClick = { onSelectSpeed(1.0f) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .widthIn(min = 48.dp)
                                        .heightIn(min = 48.dp)
                                        .testTag("player_speed_reset_button")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "1x",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("player_speed_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.player_speed_close),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Precision Slider with -0.25x / +0.25x Step Buttons (0.5x to 5.0x)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                                    alpha = if (canDecrease) 0.9f else 0.4f
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            ) {
                                IconButton(
                                    onClick = {
                                        onSelectSpeed(snapPlaybackSpeed(clampedSpeed - PLAYBACK_SPEED_STEP))
                                    },
                                    enabled = canDecrease,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("player_speed_decrease_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = stringResource(R.string.player_speed_decrease),
                                        tint = if (canDecrease) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            FazaSlider(
                                value = clampedSpeed,
                                onValueChange = { raw ->
                                    onSelectSpeed(snapPlaybackSpeed(raw))
                                },
                                valueRange = MIN_PLAYBACK_SPEED..MAX_PLAYBACK_SPEED,
                                steps = 17,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("player_speed_slider")
                            )

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                                    alpha = if (canIncrease) 0.9f else 0.4f
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            ) {
                                IconButton(
                                    onClick = {
                                        onSelectSpeed(snapPlaybackSpeed(clampedSpeed + PLAYBACK_SPEED_STEP))
                                    },
                                    enabled = canIncrease,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("player_speed_increase_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.player_speed_increase),
                                        tint = if (canIncrease) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 54.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AutoFitText(
                                text = "0.5x",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                minVisualSizeDp = 7.5.dp
                            )
                            AutoFitText(
                                text = "2.5x",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                minVisualSizeDp = 7.5.dp
                            )
                            AutoFitText(
                                text = "5.0x",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                minVisualSizeDp = 7.5.dp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick Speed Preset Toggle Chips (0.5x -> 5.0x)
                        LazyRow(
                            state = presetListState,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            itemsIndexed(
                                items = PlaybackSpeedOption.entries,
                                key = { _, option -> option.name }
                            ) { _, option ->
                                val isSelected = abs(clampedSpeed - option.speed) < 0.01f
                                val containerColor by animateColorAsState(
                                    targetValue = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                                    },
                                    animationSpec = tween(160),
                                    label = "speedOptionContainer"
                                )
                                val contentColor by animateColorAsState(
                                    targetValue = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    animationSpec = tween(160),
                                    label = "speedOptionContent"
                                )
                                val captionColor by animateColorAsState(
                                    targetValue = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    animationSpec = tween(160),
                                    label = "speedOptionCaption"
                                )

                                Surface(
                                    onClick = { onSelectSpeed(option.speed) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = containerColor,
                                    border = if (isSelected) {
                                        null
                                    } else {
                                        BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        )
                                    },
                                    modifier = Modifier
                                        .widthIn(min = 66.dp)
                                        .heightIn(min = 50.dp)
                                        .semantics { selected = isSelected }
                                        .testTag("player_speed_option_${option.label}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = contentColor,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        AutoFitText(
                                            text = option.caption,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = captionColor,
                                            textAlign = TextAlign.Center,
                                            minVisualSizeDp = 7.dp,
                                            modifier = Modifier.fillMaxWidth()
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
