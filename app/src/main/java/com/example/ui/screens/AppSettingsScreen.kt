package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.audio.FazaUiSoundEngine
import com.example.audio.UiSoundCue
import com.example.data.model.AppSettings
import kotlin.math.roundToInt
import com.example.data.model.MainTab
import com.example.ui.components.AutoFitText
import com.example.ui.components.BentoTone
import com.example.ui.components.FreshCardSurface
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.rememberBentoPalette
import com.example.ui.components.tabPopScale
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily
import com.example.util.AppLanguage
import com.example.util.AppLocaleManager
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppSettingsScreen(
    settings: AppSettings,
    recentVideoCount: Int,
    recentMusicCount: Int,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onSetDefaultStartTab: (MainTab) -> Unit,
    onSetNewTagPeriodDays: (Int) -> Unit,
    onSetContinueVideoPlaying: (Boolean) -> Unit,
    onSetContinueAudioPlaying: (Boolean) -> Unit,
    onRescanAllLibraries: () -> Unit,
    onClearVideoHistory: () -> Unit,
    onClearMusicHistory: () -> Unit,
    onResetAppSettings: () -> Unit,
    onOpenSoundsSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mintPalette = rememberBentoPalette(BentoTone.MINT_TEAL)

    var cacheSizeBytes by remember { mutableLongStateOf(0L) }
    var isClearingCache by remember { mutableStateOf(false) }
    var showClearVideoHistoryConfirm by remember { mutableStateOf(false) }
    var showClearMusicHistoryConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf(AppLocaleManager.getSelectedLanguage(context)) }

    LaunchedEffect(Unit) {
        cacheSizeBytes = withContext(Dispatchers.IO) { computeAppCacheSizeBytes(context) }
    }

    val newTagOptions = remember {
        listOf(
            0 to "Off",
            3 to "3d",
            7 to "7d",
            14 to "14d",
            30 to "30d"
        )
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
        ) {
            FreshSubScreenHeader(
                title = stringResource(R.string.settings_app_setting_title),
                subtitle = stringResource(R.string.settings_app_setting_subtitle),
                onBack = onBack,
                backTestTag = "app_settings_back_button"
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("app_settings_list"),
                contentPadding = PaddingValues(
                    start = metrics.horizontalPadding,
                    end = metrics.horizontalPadding,
                    top = 6.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Status Pill Card
                item(key = "app_setting_hero") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = mintPalette.container,
                        border = BorderStroke(1.dp, mintPalette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(mintPalette.badgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SettingsApplications,
                                    contentDescription = null,
                                    tint = mintPalette.badgeIcon,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "FAZA Player",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = mintPalette.onContainer
                                )
                                Text(
                                    text = BuildConfig.VERSION_NAME,
                                    fontFamily = SplineSansMonoFamily,
                                    fontSize = 12.sp,
                                    color = mintPalette.subtitle
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = mintPalette.badgeBg,
                                modifier = Modifier.widthIn(max = 120.dp)
                            ) {
                                AutoFitText(
                                    text = stringResource(settings.defaultStartTab.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mintPalette.onContainer,
                                    minVisualSizeDp = 7.5.dp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // 0. Audio & Feedback Section (Sounds)
                item(key = "section_audio_feedback") {
                    val soundsBadge = when {
                        !settings.soundEffectsEnabled -> stringResource(R.string.common_off)
                        settings.soundEffectsVolume <= 0.005f -> stringResource(R.string.common_muted)
                        else -> "${(settings.soundEffectsVolume * 100f).roundToInt()}%"
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FreshSectionLabel(title = stringResource(R.string.app_setting_section_audio))

                        FreshCardSurface(cornerRadius = 22.dp) {
                            AppSettingActionRow(
                                icon = Icons.Rounded.MusicNote,
                                title = stringResource(R.string.app_setting_sounds_title),
                                subtitle = stringResource(R.string.app_setting_sounds_subtitle),
                                trailingBadge = soundsBadge,
                                onClick = {
                                    FazaUiSoundEngine.play(context, settings, UiSoundCue.TAP)
                                    onOpenSoundsSettings()
                                },
                                testTag = "app_setting_sounds_row"
                            )
                        }
                    }
                }

                // 1. Startup & Launch Section
                item(key = "section_startup") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FreshSectionLabel(title = stringResource(R.string.app_setting_section_startup))

                        FreshCardSurface(cornerRadius = 22.dp) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AppSettingToggleRow(
                                    icon = Icons.Rounded.SystemUpdate,
                                    title = stringResource(R.string.app_setting_auto_updates_title),
                                    subtitle = stringResource(R.string.app_setting_auto_updates_subtitle),
                                    checked = settings.autoCheckUpdates,
                                    onCheckedChange = onSetAutoCheckUpdates,
                                    testTag = "app_setting_auto_updates_toggle"
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stringResource(R.string.app_setting_default_tab_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.app_setting_default_tab_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val startTabRows = if (metrics.isNarrowPhone || metrics.isLargeFont) {
                                        MainTab.entries.chunked(2)
                                    } else {
                                        listOf(MainTab.entries)
                                    }
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        startTabRows.forEach { rowTabs ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                rowTabs.forEach { tab ->
                                                    val selected = settings.defaultStartTab == tab
                                                    Surface(
                                                        onClick = { onSetDefaultStartTab(tab) },
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .defaultMinSize(minHeight = 48.dp)
                                                            .tabPopScale(selected = selected)
                                                            .testTag("app_setting_start_tab_${tab.name.lowercase()}")
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                        ) {
                                                            AutoFitText(
                                                                text = stringResource(tab.labelRes),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = if (selected) {
                                                                    MaterialTheme.colorScheme.onPrimary
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurface
                                                                },
                                                                textAlign = TextAlign.Center,
                                                                minVisualSizeDp = 8.dp,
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
                }

                // 2. Library & Playback Section
                item(key = "section_library") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FreshSectionLabel(title = stringResource(R.string.app_setting_section_library))

                        FreshCardSurface(cornerRadius = 22.dp) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AppSettingIconBox(icon = Icons.Rounded.NewReleases)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.folder_new_tag_period_title),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (settings.newTagPeriodDays == 0) {
                                                    "NEW badges are disabled"
                                                } else {
                                                    "Mark files added within ${settings.newTagPeriodDays} days as NEW"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        newTagOptions.forEach { (days, label) ->
                                            val selected = settings.newTagPeriodDays == days
                                            Surface(
                                                onClick = { onSetNewTagPeriodDays(days) },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
                                                    .testTag("app_setting_new_tag_$days")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                                ) {
                                                    AutoFitText(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        minVisualSizeDp = 8.dp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                AppSettingToggleRow(
                                    icon = Icons.Rounded.PlayCircleOutline,
                                    title = stringResource(R.string.continue_video_playing_title),
                                    subtitle = stringResource(R.string.continue_video_playing_subtitle),
                                    checked = settings.continueVideoPlaying,
                                    onCheckedChange = onSetContinueVideoPlaying,
                                    testTag = "app_setting_continue_video_toggle"
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                AppSettingToggleRow(
                                    icon = Icons.Rounded.LibraryMusic,
                                    title = stringResource(R.string.continue_audio_playing_title),
                                    subtitle = stringResource(R.string.continue_audio_playing_subtitle),
                                    checked = settings.continueAudioPlaying,
                                    onCheckedChange = onSetContinueAudioPlaying,
                                    testTag = "app_setting_continue_audio_toggle"
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                AppSettingActionRow(
                                    icon = Icons.Rounded.Refresh,
                                    title = stringResource(R.string.app_setting_rescan_all_title),
                                    subtitle = stringResource(R.string.app_setting_rescan_all_subtitle),
                                    trailingBadge = "Sync",
                                    onClick = {
                                        onRescanAllLibraries()
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.app_setting_rescan_all_toast),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    testTag = "app_setting_rescan_all_row"
                                )
                            }
                        }
                    }
                }

                // 3. Storage & History Section
                item(key = "section_storage") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FreshSectionLabel(title = stringResource(R.string.app_setting_section_storage))

                        FreshCardSurface(cornerRadius = 22.dp) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AppSettingActionRow(
                                    icon = Icons.Rounded.CleaningServices,
                                    title = stringResource(R.string.app_setting_clear_cache_title),
                                    subtitle = if (isClearingCache) {
                                        "Cleaning temporary files…"
                                    } else {
                                        "Temporary thumbnails, exports & staging files"
                                    },
                                    trailingBadge = formatCompactBytes(cacheSizeBytes),
                                    onClick = {
                                        if (!isClearingCache) {
                                            isClearingCache = true
                                            scope.launch {
                                                withContext(Dispatchers.IO) {
                                                    clearAppCache(context)
                                                }
                                                cacheSizeBytes = withContext(Dispatchers.IO) {
                                                    computeAppCacheSizeBytes(context)
                                                }
                                                isClearingCache = false
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.app_setting_clear_cache_toast),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                    testTag = "app_setting_clear_cache_row"
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                AppSettingActionRow(
                                    icon = Icons.Rounded.History,
                                    title = stringResource(R.string.app_setting_clear_video_history_title),
                                    subtitle = if (recentVideoCount == 0) {
                                        "No saved video resume points"
                                    } else {
                                        "$recentVideoCount recently watched video(s)"
                                    },
                                    trailingBadge = if (recentVideoCount > 0) "$recentVideoCount" else "Empty",
                                    enabled = recentVideoCount > 0,
                                    onClick = { showClearVideoHistoryConfirm = true },
                                    testTag = "app_setting_clear_video_history_row"
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                AppSettingActionRow(
                                    icon = Icons.Rounded.LibraryMusic,
                                    title = stringResource(R.string.app_setting_clear_music_history_title),
                                    subtitle = if (recentMusicCount == 0) {
                                        "No recently played music tracks"
                                    } else {
                                        "$recentMusicCount recently played track(s)"
                                    },
                                    trailingBadge = if (recentMusicCount > 0) "$recentMusicCount" else "Empty",
                                    enabled = recentMusicCount > 0,
                                    onClick = { showClearMusicHistoryConfirm = true },
                                    testTag = "app_setting_clear_music_history_row"
                                )
                            }
                        }
                    }
                }

                // 4. System & Maintenance Section
                item(key = "section_system") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FreshSectionLabel(title = stringResource(R.string.app_setting_section_system))

                        FreshCardSurface(cornerRadius = 22.dp) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AppSettingActionRow(
                                    icon = Icons.Rounded.Security,
                                    title = stringResource(R.string.app_setting_system_info_title),
                                    subtitle = stringResource(R.string.app_setting_system_info_subtitle),
                                    onClick = { openSystemAppDetails(context) },
                                    testTag = "app_setting_system_info_row"
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                AppSettingActionRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    title = stringResource(R.string.app_setting_notifications_title),
                                    subtitle = stringResource(R.string.app_setting_notifications_subtitle),
                                    onClick = { openSystemNotificationSettings(context) },
                                    testTag = "app_setting_notifications_row"
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                val activeLanguageName = when (selectedLanguage) {
                                    AppLanguage.SYSTEM -> stringResource(R.string.app_setting_language_system)
                                    AppLanguage.ENGLISH -> stringResource(R.string.app_setting_language_english)
                                    AppLanguage.HINDI -> stringResource(R.string.app_setting_language_hindi)
                                    AppLanguage.BENGALI -> stringResource(R.string.app_setting_language_bengali)
                                }
                                val activeLanguageBadge = when (selectedLanguage) {
                                    AppLanguage.SYSTEM -> stringResource(R.string.app_setting_language_auto_badge)
                                    else -> selectedLanguage.badgeLabel
                                }
                                AppSettingActionRow(
                                    icon = Icons.Rounded.Language,
                                    title = stringResource(R.string.app_setting_language_title),
                                    subtitle = stringResource(R.string.app_setting_language_current_format, activeLanguageName),
                                    trailingBadge = activeLanguageBadge,
                                    onClick = { showLanguageDialog = true },
                                    testTag = "app_setting_language_row"
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                AppSettingActionRow(
                                    icon = Icons.Rounded.RestartAlt,
                                    title = stringResource(R.string.app_setting_reset_title),
                                    subtitle = stringResource(R.string.app_setting_reset_subtitle),
                                    isDestructive = true,
                                    onClick = { showResetConfirm = true },
                                    testTag = "app_setting_reset_row"
                                )
                            }
                        }
                    }
                }

                item(key = "app_settings_bottom_spacer") {
                    Spacer(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .height(12.dp)
                    )
                }
            }
        }
    }

    if (showClearVideoHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearVideoHistoryConfirm = false },
            title = {
                Text(
                    text = stringResource(R.string.app_setting_clear_video_history_title),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Clear all $recentVideoCount video watch history entries and saved resume timestamps?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearVideoHistory()
                        showClearVideoHistoryConfirm = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.app_setting_clear_video_history_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_setting_confirm_clear_video_history")
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearVideoHistoryConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearMusicHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearMusicHistoryConfirm = false },
            title = {
                Text(
                    text = stringResource(R.string.app_setting_clear_music_history_title),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Clear all $recentMusicCount recently played local music entries?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearMusicHistory()
                        showClearMusicHistoryConfirm = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.app_setting_clear_music_history_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_setting_confirm_clear_music_history")
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearMusicHistoryConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = {
                Text(
                    text = stringResource(R.string.app_setting_reset_confirm_title),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(stringResource(R.string.app_setting_reset_confirm_body))
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAppSettings()
                        showResetConfirm = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.app_setting_reset_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_setting_confirm_reset")
                ) {
                    Text(stringResource(R.string.common_reset))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (showLanguageDialog) {
        val activity = context as? Activity
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.app_setting_language_dialog_title),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.app_setting_language_dialog_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { language ->
                        val isSelected = selectedLanguage == language
                        val optionTitle = when (language) {
                            AppLanguage.SYSTEM -> stringResource(R.string.app_setting_language_system)
                            AppLanguage.ENGLISH -> stringResource(R.string.app_setting_language_english)
                            AppLanguage.HINDI -> stringResource(R.string.app_setting_language_hindi)
                            AppLanguage.BENGALI -> stringResource(R.string.app_setting_language_bengali)
                        }
                        val optionSubtitle = when (language) {
                            AppLanguage.SYSTEM -> stringResource(R.string.app_setting_language_system_desc)
                            AppLanguage.ENGLISH -> stringResource(R.string.app_setting_language_english_desc)
                            AppLanguage.HINDI -> stringResource(R.string.app_setting_language_hindi_desc)
                            AppLanguage.BENGALI -> stringResource(R.string.app_setting_language_bengali_desc)
                        }
                        val cs = MaterialTheme.colorScheme
                        Surface(
                            onClick = {
                                showLanguageDialog = false
                                if (selectedLanguage != language) {
                                    selectedLanguage = language
                                    AppLocaleManager.applyLanguage(
                                        context = context,
                                        activity = activity,
                                        language = language
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                cs.primaryContainer.copy(alpha = 0.72f)
                            } else {
                                cs.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) {
                                    cs.primary.copy(alpha = 0.55f)
                                } else {
                                    cs.outlineVariant.copy(alpha = 0.4f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .testTag(
                                    "app_language_option_${
                                        language.languageTag.ifEmpty { "system" }
                                    }"
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (isSelected) cs.primary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = optionTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) cs.onPrimaryContainer else cs.onSurface
                                    )
                                    Text(
                                        text = optionSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) {
                                            cs.onPrimaryContainer.copy(alpha = 0.8f)
                                        } else {
                                            cs.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showLanguageDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.app_setting_language_close))
                }
            },
            dismissButton = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                {
                    TextButton(
                        onClick = {
                            showLanguageDialog = false
                            openSystemLanguageSettings(context)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.app_setting_language_system_settings))
                    }
                }
            } else {
                null
            }
        )
    }
}

@Composable
private fun AppSettingIconBox(
    icon: ImageVector,
    isDestructive: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val containerColor = if (isDestructive) {
        cs.errorContainer.copy(alpha = 0.55f)
    } else {
        cs.primaryContainer.copy(alpha = 0.5f)
    }
    val tintColor = if (isDestructive) cs.error else cs.primary

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tintColor,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun AppSettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppSettingIconBox(icon = icon)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun AppSettingActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingBadge: String? = null,
    isDestructive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    val alpha = if (enabled) 1f else 0.45f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 62.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppSettingIconBox(icon = icon, isDestructive = isDestructive)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = (if (isDestructive) cs.error else cs.onSurface).copy(alpha = alpha)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant.copy(alpha = alpha),
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (trailingBadge != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.widthIn(max = 104.dp)
            ) {
                AutoFitText(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = SplineSansMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurfaceVariant.copy(alpha = alpha),
                    minVisualSizeDp = 7.5.dp,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = cs.onSurfaceVariant.copy(alpha = alpha),
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun computeAppCacheSizeBytes(context: Context): Long {
    fun dirSize(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }
    return dirSize(context.cacheDir) + dirSize(context.externalCacheDir)
}

private fun clearAppCache(context: Context) {
    fun clearDirChildren(dir: File?) {
        dir?.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
    }
    clearDirChildren(context.cacheDir)
    clearDirChildren(context.externalCacheDir)
}

private fun formatCompactBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return "%.1f MB".format(mb)
    return "%.2f GB".format(mb / 1024.0)
}

private fun openSystemAppDetails(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun openSystemNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { context.startActivity(intent) }
}

private fun openSystemLanguageSettings(context: Context) {
    val primaryIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } else {
        Intent(Settings.ACTION_LOCALE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { context.startActivity(primaryIntent) }.onFailure {
        val fallback = Intent(Settings.ACTION_LOCALE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}
