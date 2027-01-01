package com.example.ui.screens.playersettings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BreakSettings
import com.example.data.model.BreakTriggerMode
import com.example.ui.components.SettingsToggleRow
import com.example.ui.components.formatDuration
import com.example.util.BreakTimerNotificationManager
import kotlin.math.roundToInt

/**
 * Clean Auto Break tab with a live schedule summary hero card, quick preset pills, and notification controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerSettingsBreakTab(
    breakSettings: BreakSettings,
    horizontalPadding: Dp,
    onUpdateBreakSettings: (BreakSettings) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val context = LocalContext.current
    var hasNotifPermission by remember {
        mutableStateOf(BreakTimerNotificationManager.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || BreakTimerNotificationManager.hasNotificationPermission(context)
        if (hasNotifPermission) {
            onUpdateBreakSettings(breakSettings.copy(notificationsEnabled = true))
            BreakTimerNotificationManager.showTestBreakNotification(context, breakSettings)
        } else {
            Toast.makeText(
                context,
                "Notification permission denied — break overlay will still pause playback in-app.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val intervalPresets = remember { listOf(1, 10, 15, 20, 30, 45, 60) }
    val pauseDurationPresets = remember { listOf(10, 20, 30, 60) }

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
        // 1. Live Summary Hero Card
        item(key = "break_hero") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (breakSettings.enabled) {
                    cs.primaryContainer.copy(alpha = if (isDark) 0.56f else 0.72f)
                } else {
                    cs.surfaceContainerLowest
                },
                border = BorderStroke(
                    1.dp,
                    if (breakSettings.enabled) {
                        cs.primary.copy(alpha = if (isDark) 0.34f else 0.22f)
                    } else {
                        cs.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.62f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    PlayerSettingsIconBadge(icon = Icons.Rounded.Timer, active = breakSettings.enabled)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when {
                                    !breakSettings.enabled -> "Break Timer Off"
                                    breakSettings.triggerMode == BreakTriggerMode.RECURRING_INTERVAL ->
                                        "Every ${breakSettings.recurringIntervalMinutes} min • ${breakSettings.durationSeconds}s"
                                    breakSettings.triggerMode == BreakTriggerMode.VIDEO_PERCENTAGE ->
                                        "At ${breakSettings.positionPercent}% • ${breakSettings.durationSeconds}s"
                                    else ->
                                        "At ${formatDuration(breakSettings.customTimestampSeconds * 1000L)}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            PlayerSettingsStatusPill(isOn = breakSettings.enabled)
                        }
                        Text(
                            text = when {
                                !breakSettings.enabled ->
                                    "Turn on to pause playback automatically for mindful viewing breaks."
                                breakSettings.triggerMode == BreakTriggerMode.RECURRING_INTERVAL -> {
                                    val resume = if (breakSettings.autoResumeAfterBreak) "auto-resumes" else "waits for Resume"
                                    "Pauses every ${breakSettings.recurringIntervalMinutes}m for ${breakSettings.durationSeconds}s, then $resume."
                                }
                                else -> {
                                    val sampleMs = breakSettings.computeBreakTriggerMs(3_600_000L)
                                    if (sampleMs != null) {
                                        "On a 1-hour video, pauses at ${formatDuration(sampleMs, alwaysShowHours = true)} for ${breakSettings.durationSeconds}s."
                                    } else {
                                        "Break timer is currently off."
                                    }
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Landscape note
        item(key = "break_landscape_note") {
            PlayerSettingsCallout(
                icon = Icons.Rounded.StayCurrentLandscape,
                text = "Auto Break runs in Landscape Playing UI only."
            )
        }

        // 3. Master Switch & Schedule Card
        item(key = "break_schedule_card") {
            PlayerSettingsGroupCard {
                SettingsToggleRow(
                    title = stringResource(R.string.break_settings_enable_title),
                    subtitle = stringResource(R.string.break_settings_enable_subtitle),
                    icon = Icons.Rounded.Timer,
                    checked = breakSettings.enabled,
                    onCheckedChange = { enabled ->
                        onUpdateBreakSettings(breakSettings.copy(enabled = enabled))
                        if (enabled && breakSettings.notificationsEnabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    testTag = "break_enable_toggle"
                )

                AnimatedVisibility(
                    visible = breakSettings.enabled,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlayerSettingsDivider(modifier = Modifier.padding(horizontal = 0.dp))
                        PlayerSettingsSectionLabel("TRIGGER MODE")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BreakTriggerMode.entries.forEach { mode ->
                                PlayerSettingsChoicePill(
                                    label = mode.label,
                                    selected = breakSettings.triggerMode == mode,
                                    showCheck = true,
                                    testTag = "break_mode_${mode.name.lowercase()}",
                                    onClick = {
                                        onUpdateBreakSettings(
                                            breakSettings.copy(
                                                triggerMode = mode,
                                                useCustomTimestamp = mode == BreakTriggerMode.CUSTOM_TIMESTAMP
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        when (breakSettings.triggerMode) {
                            BreakTriggerMode.RECURRING_INTERVAL -> {
                                PlayerSettingsMetricSlider(
                                    label = "Pause Playback Every",
                                    valueBadge = "${breakSettings.recurringIntervalMinutes} min",
                                    value = breakSettings.recurringIntervalMinutes.toFloat(),
                                    valueRange = 1f..120f,
                                    sliderTestTag = "break_interval_slider",
                                    onValueChange = {
                                        onUpdateBreakSettings(
                                            breakSettings.copy(
                                                recurringIntervalMinutes = it.roundToInt().coerceIn(1, 120)
                                            )
                                        )
                                    }
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    intervalPresets.forEach { minutes ->
                                        PlayerSettingsChoicePill(
                                            label = "${minutes}m",
                                            selected = breakSettings.recurringIntervalMinutes == minutes,
                                            testTag = "break_interval_preset_${minutes}m",
                                            onClick = {
                                                onUpdateBreakSettings(
                                                    breakSettings.copy(recurringIntervalMinutes = minutes)
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            BreakTriggerMode.VIDEO_PERCENTAGE -> {
                                PlayerSettingsMetricSlider(
                                    label = "Break Position in Video",
                                    valueBadge = "${breakSettings.positionPercent}%",
                                    value = breakSettings.positionPercent.toFloat(),
                                    valueRange = 10f..90f,
                                    steps = 15,
                                    onValueChange = {
                                        onUpdateBreakSettings(
                                            breakSettings.copy(positionPercent = it.roundToInt())
                                        )
                                    }
                                )
                            }

                            BreakTriggerMode.CUSTOM_TIMESTAMP -> {
                                PlayerSettingsMetricSlider(
                                    label = "Custom Break Timestamp",
                                    valueBadge = formatDuration(breakSettings.customTimestampSeconds * 1000L),
                                    value = breakSettings.customTimestampSeconds.toFloat(),
                                    valueRange = 15f..5400f,
                                    onValueChange = {
                                        onUpdateBreakSettings(
                                            breakSettings.copy(customTimestampSeconds = it.roundToInt())
                                        )
                                    }
                                )
                            }
                        }

                        PlayerSettingsDivider(modifier = Modifier.padding(horizontal = 0.dp))
                        PlayerSettingsMetricSlider(
                            label = "Break Pause Duration",
                            valueBadge = "${breakSettings.durationSeconds}s",
                            value = breakSettings.durationSeconds.toFloat(),
                            valueRange = 5f..120f,
                            onValueChange = {
                                onUpdateBreakSettings(breakSettings.copy(durationSeconds = it.roundToInt()))
                            }
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pauseDurationPresets.forEach { secs ->
                                PlayerSettingsChoicePill(
                                    label = "${secs}s",
                                    selected = breakSettings.durationSeconds == secs,
                                    onClick = {
                                        onUpdateBreakSettings(breakSettings.copy(durationSeconds = secs))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Notifications & Auto-Resume Card
        item(key = "break_notifications_card") {
            PlayerSettingsGroupCard(
                modifier = Modifier.alpha(if (breakSettings.enabled) 1f else 0.60f)
            ) {
                SettingsToggleRow(
                    title = stringResource(R.string.break_settings_notif_title),
                    subtitle = stringResource(R.string.break_settings_notif_subtitle),
                    icon = Icons.Rounded.NotificationsActive,
                    checked = breakSettings.notificationsEnabled,
                    onCheckedChange = { enabled ->
                        if (!breakSettings.enabled) return@SettingsToggleRow
                        onUpdateBreakSettings(breakSettings.copy(notificationsEnabled = enabled))
                        if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    testTag = "break_notifications_toggle"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp)
                ) {
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            enabled = breakSettings.enabled,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("break_allow_notifications_button")
                        ) {
                            Text(
                                text = stringResource(R.string.break_settings_allow_notifications),
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                hasNotifPermission = BreakTimerNotificationManager.hasNotificationPermission(context)
                                if (hasNotifPermission) {
                                    BreakTimerNotificationManager.showTestBreakNotification(context, breakSettings)
                                    Toast.makeText(context, "Test break notification sent!", Toast.LENGTH_SHORT).show()
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Enable FAZA Player notifications in system settings.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            enabled = breakSettings.enabled && breakSettings.notificationsEnabled,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("break_test_notification_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.break_settings_test_notification),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                PlayerSettingsDivider(modifier = Modifier.padding(top = 8.dp))
                SettingsToggleRow(
                    title = stringResource(R.string.break_settings_auto_resume_title),
                    subtitle = stringResource(R.string.break_settings_auto_resume_subtitle),
                    icon = Icons.Rounded.PlayCircleOutline,
                    checked = breakSettings.autoResumeAfterBreak,
                    onCheckedChange = { enabled ->
                        if (!breakSettings.enabled) return@SettingsToggleRow
                        onUpdateBreakSettings(breakSettings.copy(autoResumeAfterBreak = enabled))
                    },
                    testTag = "break_auto_resume_toggle"
                )
            }
        }
    }
}
