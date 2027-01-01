package com.example.ui.screens.playersettings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PlayerUiSettings
import com.example.data.model.ResizeModeOption
import com.example.ui.components.SettingsToggleRow
import kotlin.math.roundToInt

/**
 * Easy-to-use everyday playback tab: one-tap toggles, screen fit & timing, and Extra Volume boost.
 * Eliminates duplicate Auto-Rotate and Tap-to-Hide entries from the old accordion list.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerSettingsPlaybackTab(
    playerUi: PlayerUiSettings,
    continueVideoPlaying: Boolean,
    continueVideoDuringCall: Boolean,
    horizontalPadding: Dp,
    onUpdatePlayerUi: (PlayerUiSettings) -> Unit,
    onSetContinueVideoPlaying: (Boolean) -> Unit,
    onSetContinueVideoDuringCall: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme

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
        // 1. Everyday Playback Toggles
        item(key = "playback_quick_toggles") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerSettingsSectionLabel(
                    text = stringResource(R.string.player_settings_section_quick_toggles),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                PlayerSettingsGroupCard {
                    SettingsToggleRow(
                        title = stringResource(R.string.player_settings_controls_toggle_title),
                        subtitle = stringResource(R.string.player_settings_controls_toggle_desc),
                        icon = Icons.Rounded.Visibility,
                        checked = playerUi.showOnScreenControls,
                        onCheckedChange = { onUpdatePlayerUi(playerUi.copy(showOnScreenControls = it)) }
                    )
                    PlayerSettingsDivider()
                    SettingsToggleRow(
                        title = stringResource(R.string.continue_video_playing_title),
                        subtitle = stringResource(R.string.continue_video_playing_subtitle),
                        icon = Icons.Rounded.PlayCircleOutline,
                        checked = continueVideoPlaying,
                        onCheckedChange = onSetContinueVideoPlaying,
                        testTag = "player_ui_continue_video_toggle"
                    )
                    PlayerSettingsDivider()
                    SettingsToggleRow(
                        title = stringResource(R.string.continue_video_during_call_title),
                        subtitle = stringResource(R.string.continue_video_during_call_subtitle),
                        icon = Icons.Rounded.PhoneInTalk,
                        checked = continueVideoDuringCall,
                        onCheckedChange = onSetContinueVideoDuringCall,
                        testTag = "player_ui_continue_video_call_toggle"
                    )
                    PlayerSettingsDivider()
                    SettingsToggleRow(
                        title = stringResource(R.string.player_auto_rotate_title),
                        subtitle = stringResource(R.string.player_auto_rotate_subtitle),
                        icon = if (playerUi.autoRotateEnabled) {
                            Icons.Rounded.ScreenRotation
                        } else {
                            Icons.Rounded.ScreenLockRotation
                        },
                        checked = playerUi.autoRotateEnabled,
                        onCheckedChange = { onUpdatePlayerUi(playerUi.copy(autoRotateEnabled = it)) },
                        testTag = "player_ui_auto_rotate_toggle"
                    )
                    PlayerSettingsDivider()
                    SettingsToggleRow(
                        title = stringResource(R.string.player_tap_to_hide_toggle_title),
                        subtitle = stringResource(R.string.player_tap_to_hide_toggle_subtitle),
                        icon = if (playerUi.tapToHidePlayingUi) {
                            Icons.Rounded.VisibilityOff
                        } else {
                            Icons.Rounded.Visibility
                        },
                        checked = playerUi.tapToHidePlayingUi,
                        onCheckedChange = { onUpdatePlayerUi(playerUi.copy(tapToHidePlayingUi = it)) },
                        testTag = "player_ui_tap_to_hide_controls_toggle"
                    )

                    AnimatedVisibility(
                        visible = playerUi.tapToHidePlayingUi,
                        enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        Column {
                            PlayerSettingsDivider()
                            SettingsToggleRow(
                                title = stringResource(R.string.player_tap_to_hide_overlays_title),
                                subtitle = stringResource(R.string.player_tap_to_hide_overlays_subtitle),
                                icon = Icons.Rounded.TouchApp,
                                checked = playerUi.tapToHideLandscapeOverlays,
                                onCheckedChange = {
                                    onUpdatePlayerUi(playerUi.copy(tapToHideLandscapeOverlays = it))
                                },
                                testTag = "player_ui_tap_to_hide_overlays_toggle"
                            )
                        }
                    }
                }
            }
        }

        // 2. Screen Fit & Auto-Hide Timing
        item(key = "playback_display_timing") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerSettingsSectionLabel(
                    text = stringResource(R.string.player_settings_section_display),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                PlayerSettingsGroupCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlayerSettingsMetricSlider(
                            label = stringResource(R.string.player_settings_auto_hide_label),
                            valueBadge = "${playerUi.autoHideControlsSeconds}s",
                            value = playerUi.autoHideControlsSeconds.toFloat(),
                            valueRange = 2f..10f,
                            steps = 7,
                            onValueChange = {
                                onUpdatePlayerUi(playerUi.copy(autoHideControlsSeconds = it.roundToInt()))
                            }
                        )
                    }
                    PlayerSettingsDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PlayerSettingsIconBadge(icon = Icons.Rounded.AspectRatio)
                            Text(
                                text = stringResource(R.string.player_settings_screen_fit_label),
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ResizeModeOption.entries.forEach { option ->
                                PlayerSettingsChoicePill(
                                    label = option.label,
                                    selected = playerUi.resizeMode == option,
                                    showCheck = true,
                                    onClick = { onUpdatePlayerUi(playerUi.copy(resizeMode = option)) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Extra Volume Boost (Optional)
        item(key = "playback_extra_volume") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerSettingsSectionLabel(
                    text = stringResource(R.string.player_settings_section_volume),
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                PlayerSettingsGroupCard {
                    SettingsToggleRow(
                        title = stringResource(R.string.player_ui_extra_volume_toggle_title),
                        subtitle = stringResource(R.string.player_ui_extra_volume_toggle_subtitle),
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        checked = playerUi.extraVolumeEnabled,
                        onCheckedChange = { enabled ->
                            val nextPercent = if (enabled && playerUi.extraVolumePercent <= 100) {
                                125
                            } else {
                                playerUi.extraVolumePercent
                            }
                            onUpdatePlayerUi(
                                playerUi.copy(
                                    extraVolumeEnabled = enabled,
                                    extraVolumePercent = nextPercent
                                )
                            )
                        },
                        testTag = "player_ui_extra_volume_toggle"
                    )

                    AnimatedVisibility(
                        visible = playerUi.extraVolumeEnabled,
                        enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PlayerSettingsDivider(modifier = Modifier.padding(horizontal = 0.dp))
                            PlayerSettingsMetricSlider(
                                label = stringResource(R.string.player_ui_extra_volume_default_boost),
                                valueBadge = "${playerUi.extraVolumePercent}%",
                                value = playerUi.extraVolumePercent.coerceIn(100, 200).toFloat(),
                                valueRange = 100f..200f,
                                steps = 19,
                                sliderTestTag = "player_ui_extra_volume_slider",
                                onValueChange = { raw ->
                                    val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(100, 200)
                                    onUpdatePlayerUi(playerUi.copy(extraVolumePercent = snapped))
                                }
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(100, 125, 150, 175, 200).forEach { pct ->
                                    PlayerSettingsChoicePill(
                                        label = "$pct%",
                                        selected = playerUi.extraVolumePercent == pct,
                                        testTag = "player_ui_extra_volume_preset_$pct",
                                        onClick = { onUpdatePlayerUi(playerUi.copy(extraVolumePercent = pct)) }
                                    )
                                }
                            }
                            if (playerUi.extraVolumePercent > 150) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.player_extra_volume_caution),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.tertiary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
