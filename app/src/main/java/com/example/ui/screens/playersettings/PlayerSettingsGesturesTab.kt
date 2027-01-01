package com.example.ui.screens.playersettings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PlayerUiSettings
import com.example.ui.components.SettingsToggleRow

/**
 * Focused Gestures tab with an interactive guide hero card, touch switches, and a 2×2 cheat sheet.
 */
@Composable
internal fun PlayerSettingsGesturesTab(
    playerUi: PlayerUiSettings,
    horizontalPadding: Dp,
    onUpdatePlayerUi: (PlayerUiSettings) -> Unit,
    onOpenGestureTutorial: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = 12.dp,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero CTA: Interactive Gesture Guide
        item(key = "gestures_tutorial_cta") {
            Surface(
                onClick = onOpenGestureTutorial,
                shape = RoundedCornerShape(24.dp),
                color = cs.primaryContainer.copy(alpha = if (isDark) 0.58f else 0.72f),
                border = BorderStroke(1.dp, cs.primary.copy(alpha = if (isDark) 0.34f else 0.2f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_open_gesture_tutorial_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.primary,
                        modifier = Modifier.size(48.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = cs.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.gesture_tutorial_settings_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.gesture_tutorial_settings_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cs.primary
                    ) {
                        Text(
                            text = stringResource(R.string.gesture_tutorial_settings_cta),
                            color = cs.onPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // 2. Touch Gesture Switches
        item(key = "gestures_toggles") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerSettingsSectionLabel(
                    text = stringResource(R.string.player_settings_section_touch_gestures),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                PlayerSettingsGroupCard {
                    SettingsToggleRow(
                        title = stringResource(R.string.player_settings_gestures_toggle_title),
                        subtitle = stringResource(R.string.player_settings_gestures_toggle_desc),
                        icon = Icons.Rounded.Swipe,
                        checked = playerUi.gestureControlsEnabled,
                        onCheckedChange = { onUpdatePlayerUi(playerUi.copy(gestureControlsEnabled = it)) }
                    )
                    PlayerSettingsDivider()
                    SettingsToggleRow(
                        title = stringResource(R.string.player_settings_double_tap_title),
                        subtitle = stringResource(R.string.player_settings_double_tap_desc),
                        icon = Icons.Rounded.FastForward,
                        checked = playerUi.doubleTapSeekEnabled,
                        onCheckedChange = { onUpdatePlayerUi(playerUi.copy(doubleTapSeekEnabled = it)) }
                    )
                    PlayerSettingsDivider()
                    SettingsToggleRow(
                        title = stringResource(R.string.player_speed_gesture_title),
                        subtitle = stringResource(R.string.player_speed_gesture_subtitle),
                        icon = Icons.Rounded.Speed,
                        checked = playerUi.speedSwipeGestureEnabled,
                        onCheckedChange = { onUpdatePlayerUi(playerUi.copy(speedSwipeGestureEnabled = it)) },
                        testTag = "player_ui_speed_gesture_toggle"
                    )
                }
            }
        }

        // 3. Quick Cheat-Sheet Grid (2x2)
        item(key = "gestures_cheat_sheet") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PlayerSettingsSectionLabel(
                    text = stringResource(R.string.player_settings_section_gesture_guide),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GestureHintCard(
                        icon = Icons.Rounded.Brightness6,
                        title = stringResource(R.string.player_settings_gesture_left_title),
                        description = stringResource(R.string.player_settings_gesture_left_desc),
                        modifier = Modifier.weight(1f)
                    )
                    GestureHintCard(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = stringResource(R.string.player_settings_gesture_right_title),
                        description = stringResource(R.string.player_settings_gesture_right_desc),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GestureHintCard(
                        icon = Icons.Rounded.Swipe,
                        title = stringResource(R.string.player_settings_gesture_horiz_title),
                        description = stringResource(R.string.player_settings_gesture_horiz_desc),
                        modifier = Modifier.weight(1f)
                    )
                    GestureHintCard(
                        icon = Icons.Rounded.Speed,
                        title = stringResource(R.string.player_settings_gesture_hold_title),
                        description = stringResource(R.string.player_settings_gesture_hold_desc),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GestureHintCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.62f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerSettingsIconBadge(icon = icon, active = true)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
