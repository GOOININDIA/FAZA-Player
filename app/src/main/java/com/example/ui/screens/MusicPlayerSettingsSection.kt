package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.music.MusicPlayerSettings
import com.example.ui.components.SettingsToggleRow
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full Local Music Settings tab rendered exclusively inside LocalMusicScreen.
 * Houses the 5-Band Equalizer + Bass Boost, Crossfade, Playback Speed, Smooth Fade,
 * Skip Silence, Headset Auto-Pause, Sleep Timer, Short-Clip Filter, and Default Sort.
 */
@Composable
internal fun LocalMusicSettingsTabContent(
    musicSettings: MusicPlayerSettings,
    sleepTimerRemainingSeconds: Int,
    bottomPadding: Dp,
    onUpdateMusicSettings: (MusicPlayerSettings) -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onResetMusicSettings: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("local_music_settings_list"),
            contentPadding = PaddingValues(
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding,
                top = 6.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        // Card 1: 5-Band Graphic Equalizer & Extra Bass Boost
        item(key = "local_music_eq_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("local_music_settings_eq_card"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                MusicEqualizerSettingsContent(
                    musicSettings = musicSettings,
                    onUpdateMusicSettings = onUpdateMusicSettings
                )
            }
        }

        // Card 2: Crossfade, Playback Engine, Sleep Timer & Library Preferences
        item(key = "local_music_playback_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("local_music_settings_playback_card"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                MusicPlayerSettingsContent(
                    musicSettings = musicSettings,
                    sleepTimerRemainingSeconds = sleepTimerRemainingSeconds,
                    onUpdateMusicSettings = onUpdateMusicSettings,
                    onSetSleepTimerMinutes = onSetSleepTimerMinutes,
                    onResetMusicSettings = onResetMusicSettings
                )
            }
        }
    }
    }
}

@Composable
internal fun MusicPlayerSettingsContent(
    musicSettings: MusicPlayerSettings,
    sleepTimerRemainingSeconds: Int,
    onUpdateMusicSettings: (MusicPlayerSettings) -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onResetMusicSettings: () -> Unit
) {
    val crossfadePresets = listOf(0, 3, 5, 8, 12)
    val speedOptions = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f, 3.0f, 4.0f, 5.0f)
    val sleepOptions = listOf(0, 15, 30, 45, 60, 90)
    val minDurationOptions = listOf(0, 15, 30, 60)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 14.dp)
    ) {
        // 1. Crossfade Between Songs
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            MusicSettingSectionHeader(
                icon = Icons.Rounded.GraphicEq,
                title = "Crossfade Between Songs",
                badgeText = if (musicSettings.crossfadeSeconds == 0) "Off" else "${musicSettings.crossfadeSeconds}s",
                badgeHighlighted = musicSettings.crossfadeSeconds > 0
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Seamlessly blend the end of one song into the start of the next.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FazaSlider(
                value = musicSettings.crossfadeSeconds.toFloat(),
                onValueChange = { raw ->
                    val sec = raw.roundToInt().coerceIn(0, 12)
                    if (sec != musicSettings.crossfadeSeconds) {
                        onUpdateMusicSettings(musicSettings.copy(crossfadeSeconds = sec))
                    }
                },
                valueRange = 0f..12f,
                steps = 11,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_music_crossfade_slider")
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(crossfadePresets) { preset ->
                    MusicOptionChip(
                        label = if (preset == 0) "Off" else "${preset}s",
                        selected = musicSettings.crossfadeSeconds == preset,
                        onClick = { onUpdateMusicSettings(musicSettings.copy(crossfadeSeconds = preset)) },
                        testTag = "settings_crossfade_chip_$preset"
                    )
                }
            }
        }

        MusicSectionDivider()

        // 2. Playback Speed
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            MusicSettingSectionHeader(
                icon = Icons.Rounded.Speed,
                title = "Music Playback Speed",
                badgeText = formatSpeedLabel(musicSettings.playbackSpeed),
                badgeHighlighted = abs(musicSettings.playbackSpeed - 1.0f) > 0.01f
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(speedOptions) { speed ->
                    MusicOptionChip(
                        label = formatSpeedLabel(speed),
                        selected = abs(musicSettings.playbackSpeed - speed) < 0.02f,
                        onClick = { onUpdateMusicSettings(musicSettings.copy(playbackSpeed = speed)) },
                        testTag = "settings_music_speed_${(speed * 100).roundToInt()}"
                    )
                }
            }
        }

        MusicSectionDivider()

        // 3. Playback Behavior Toggles
        SettingsToggleRow(
            title = stringResource(R.string.continue_audio_playing_title),
            subtitle = stringResource(R.string.continue_audio_playing_subtitle),
            icon = Icons.Rounded.PlayCircleOutline,
            checked = musicSettings.continueAudioPlaying,
            onCheckedChange = {
                onUpdateMusicSettings(musicSettings.copy(continueAudioPlaying = it))
            },
            testTag = "settings_music_continue_audio_toggle"
        )
        SettingsToggleRow(
            title = "Smooth Fade on Play / Pause",
            subtitle = "Gently ramp audio volume when resuming music playback",
            icon = Icons.Rounded.AutoFixHigh,
            checked = musicSettings.fadeOnPausePlay,
            onCheckedChange = {
                onUpdateMusicSettings(musicSettings.copy(fadeOnPausePlay = it))
            },
            testTag = "settings_music_fade_toggle"
        )
        SettingsToggleRow(
            title = "Skip Silence",
            subtitle = "Automatically trim quiet or silent gaps during playback",
            icon = Icons.Rounded.GraphicEq,
            checked = musicSettings.skipSilenceEnabled,
            onCheckedChange = {
                onUpdateMusicSettings(musicSettings.copy(skipSilenceEnabled = it))
            },
            testTag = "settings_music_skip_silence_toggle"
        )
        SettingsToggleRow(
            title = "Pause on Headset Disconnect",
            subtitle = "Auto-pause when Bluetooth or wired headphones unplug",
            icon = Icons.Rounded.Headphones,
            checked = musicSettings.pauseOnHeadsetDisconnect,
            onCheckedChange = {
                onUpdateMusicSettings(musicSettings.copy(pauseOnHeadsetDisconnect = it))
            },
            testTag = "settings_music_headset_pause_toggle"
        )

        MusicSectionDivider()

        // 4. Sleep Timer
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            val sleepBadge = if (sleepTimerRemainingSeconds > 0) {
                "${formatTimerCountdown(sleepTimerRemainingSeconds)} left"
            } else {
                "Off"
            }
            MusicSettingSectionHeader(
                icon = Icons.Rounded.Bedtime,
                title = "Sleep Timer",
                badgeText = sleepBadge,
                badgeHighlighted = sleepTimerRemainingSeconds > 0
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Automatically pause local music after the selected duration.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sleepOptions) { mins ->
                    val isSelected = if (mins == 0) {
                        sleepTimerRemainingSeconds <= 0
                    } else {
                        sleepTimerRemainingSeconds > 0 &&
                            ((sleepTimerRemainingSeconds + 59) / 60) == mins
                    }
                    MusicOptionChip(
                        label = if (mins == 0) "Off" else "${mins}m",
                        selected = isSelected,
                        onClick = { onSetSleepTimerMinutes(mins) },
                        testTag = "settings_music_sleep_$mins"
                    )
                }
            }
        }

        MusicSectionDivider()

        // 5. Library Filter & Default Sort
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            MusicSettingSectionHeader(
                icon = Icons.Rounded.FilterAlt,
                title = "Hide Short Audio Clips",
                badgeText = if (musicSettings.minTrackDurationSeconds == 0) {
                    "Show All"
                } else {
                    "< ${musicSettings.minTrackDurationSeconds}s hidden"
                },
                badgeHighlighted = musicSettings.minTrackDurationSeconds > 0
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Filter out short ringtones, chimes, and voice snippets from your music library.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(minDurationOptions) { sec ->
                    MusicOptionChip(
                        label = if (sec == 0) "Show All" else "< ${sec}s",
                        selected = musicSettings.minTrackDurationSeconds == sec,
                        onClick = { onUpdateMusicSettings(musicSettings.copy(minTrackDurationSeconds = sec)) },
                        testTag = "settings_music_min_dur_$sec"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = onResetMusicSettings,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_reset_music_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Reset All Music Settings",
                    fontFamily = OutfitFontFamily,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MusicSettingSectionHeader(
    icon: ImageVector,
    title: String,
    badgeText: String,
    badgeHighlighted: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (badgeHighlighted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier.widthIn(max = 140.dp)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                color = if (badgeHighlighted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun MusicOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = OutfitFontFamily,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MusicSectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 12.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )
}

private fun formatSpeedLabel(speed: Float): String {
    val hundredths = (speed * 100f).roundToInt()
    return when {
        hundredths % 100 == 0 -> "${hundredths / 100}.0x"
        hundredths % 10 == 0 -> "${hundredths / 100}.${(hundredths % 100) / 10}x"
        else -> "${hundredths / 100}.${hundredths % 100}x"
    }
}

private fun formatTimerCountdown(totalSeconds: Int): String {
    val clamped = totalSeconds.coerceAtLeast(0)
    val mins = clamped / 60
    val secs = clamped % 60
    return "%02d:%02d".format(mins, secs)
}
