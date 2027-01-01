package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AccentPreset
import com.example.data.model.AppSettings
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.FreshActionCard
import com.example.ui.components.IridescentStatusPill
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.BoldHeadingFontFamily
import com.example.ui.theme.FazaCrimson

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onOpenLookAndFeel: () -> Unit,
    onOpenHwEngine: () -> Unit,
    onOpenPlayerUiSettings: () -> Unit,
    onOpenAppSettings: () -> Unit = {},
    onOpenProfileSettings: () -> Unit = {},
    onOpenAbout: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 110.dp)
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        ExpressiveAmbientHeaderBackdrop(
            tone = BentoTone.LAVENDER,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .statusBarsPadding()
                .displayCutoutPadding(),
            contentPadding = PaddingValues(
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding,
                top = 6.dp,
                bottom = bottomContentPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Clean AI-inspired Screen Header
            item(key = "settings_title") {
                val versionLabel = BuildConfig.VERSION_NAME.trim().let { version ->
                    when {
                        version.isEmpty() -> "v${BuildConfig.VERSION_CODE}"
                        version.startsWith("v", ignoreCase = true) -> version
                        else -> "v$version"
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_screen_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = BoldHeadingFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.settings_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!metrics.isNarrowPhone) {
                        IridescentStatusPill(
                            label = versionLabel,
                            modifier = Modifier.testTag("settings_version_pill"),
                            onClick = onOpenAbout
                        )
                    }
                }
            }

            // 1. App Identity / About & Updates Hero Card (Sky Blue)
            item(key = "bento_about_updates") {
                StaggeredEntrance(index = 0) {
                    FreshActionCard(
                        tone = BentoTone.SKY_BLUE,
                        icon = Icons.Rounded.RocketLaunch,
                        title = stringResource(R.string.settings_about_title),
                        subtitle = stringResource(R.string.settings_about_subtitle, BuildConfig.VERSION_NAME),
                        circularIconBadge = true,
                        showStatusDot = true,
                        statusDotColor = MaterialTheme.colorScheme.primary,
                        onClick = onOpenAbout,
                        testTag = "settings_about_row"
                    )
                }
            }

            // 2. Appearance & Playback Section
            item(key = "section_appearance_playback") {
                StaggeredEntrance(index = 1) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_section_appearance_playback),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = BoldHeadingFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        // Look & feel Card (Lavender) with Swatch Preview Dots
                        FreshActionCard(
                            tone = BentoTone.LAVENDER,
                            icon = Icons.Rounded.Palette,
                            title = stringResource(R.string.settings_look_and_feel_title),
                            subtitle = stringResource(R.string.settings_look_and_feel_subtitle),
                            circularIconBadge = false,
                            onClick = onOpenLookAndFeel,
                            testTag = "settings_group_appearance"
                        ) { _ ->
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (metrics.isNarrowPhone) 0.dp else 56.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val swatchEntries = listOf(
                                    Triple(AccentPreset.ELECTRIC_INDIGO, AccentIndigo, "Electric Indigo"),
                                    Triple(AccentPreset.FAZA_CRIMSON, FazaCrimson, "FAZA Crimson"),
                                    Triple(AccentPreset.EMERALD_PULSE, AccentEmerald, "Emerald Pulse")
                                )
                                swatchEntries.forEach { (preset, swatchColor, _) ->
                                    val isActiveSwatch = settings.accentPreset == preset
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .then(
                                                if (isActiveSwatch) {
                                                    Modifier
                                                        .border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                        .padding(3.dp)
                                                } else {
                                                    Modifier
                                                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                                }
                                            )
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                    )
                                }
                            }
                        }

                        // HW Engine Card (Ice Cyan) — opens dedicated HW Engine screen
                        FreshActionCard(
                            tone = BentoTone.ICE_CYAN,
                            icon = Icons.Rounded.Bolt,
                            title = stringResource(R.string.settings_hw_engine_title),
                            subtitle = stringResource(R.string.settings_hw_engine_subtitle),
                            circularIconBadge = true,
                            onClick = onOpenHwEngine,
                            testTag = "settings_group_hw_settings"
                        )

                        // Player Card (Warm Peach)
                        FreshActionCard(
                            tone = BentoTone.WARM_PEACH,
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.settings_player_title),
                            subtitle = stringResource(R.string.settings_player_subtitle),
                            circularIconBadge = false,
                            onClick = onOpenPlayerUiSettings,
                            testTag = "open_player_ui_settings_row"
                        )

                        // App Setting Card (Mint Teal)
                        FreshActionCard(
                            tone = BentoTone.MINT_TEAL,
                            icon = Icons.Rounded.SettingsApplications,
                            title = stringResource(R.string.settings_app_setting_title),
                            subtitle = stringResource(R.string.settings_app_setting_subtitle),
                            circularIconBadge = true,
                            onClick = onOpenAppSettings,
                            testTag = "settings_app_setting_row"
                        )

                        // Profile Setting Card (Sage Green) — Name Edit, DOB Edit & Profile Backup/Restore
                        FreshActionCard(
                            tone = BentoTone.SAGE_GREEN,
                            icon = Icons.Rounded.ManageAccounts,
                            title = stringResource(R.string.settings_profile_title),
                            subtitle = stringResource(R.string.settings_profile_row_subtitle),
                            circularIconBadge = true,
                            onClick = onOpenProfileSettings,
                            testTag = "settings_profile_setting_row"
                        )
                    }
                }
            }
        }
    }
}
