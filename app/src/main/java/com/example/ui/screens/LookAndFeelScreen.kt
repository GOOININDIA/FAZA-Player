package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccentPreset
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import com.example.ui.components.AutoFitText
import com.example.ui.components.BentoTone
import com.example.ui.components.DynamicColorThemePicker
import com.example.ui.components.FreshActionCard
import com.example.ui.components.FreshCardSurface
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.ThemeModeSunMoonSwitch
import com.example.ui.components.emojiModeLabel
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.shortModeLabel
import com.example.ui.components.tabPopScale
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.FazaCrimson
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookAndFeelScreen(
    settings: AppSettings,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetDynamicWallpaperAccent: (Boolean) -> Unit,
    onSetCustomAccentColor: (Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val systemIsDark = isSystemInDarkTheme()
    val themeModeLabel = settings.themeMode.shortModeLabel()
    val activeModeBadge = settings.themeMode.emojiModeLabel()
    val modeHelperText = when (settings.themeMode) {
        ThemeMode.LIGHT -> "Bright surfaces & dark readable text"
        ThemeMode.DARK -> "Dark surfaces & crisp light text"
        ThemeMode.SYSTEM -> "Following device theme (${if (systemIsDark) "Dark" else "Light"})"
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
        ) {
            FreshSubScreenHeader(
                title = "Look & feel",
                subtitle = "Theme mode, Material You & accent palette",
                onBack = onBack,
                backTestTag = "look_and_feel_back_button",
                badgeText = themeModeLabel
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Live Appearance Preview Hero Card (Lavender FreshActionCard)
                item(key = "look_and_feel_preview_hero") {
                    FreshActionCard(
                        tone = BentoTone.LAVENDER,
                        icon = Icons.Rounded.Palette,
                        title = settings.activeAccentSummary(),
                        subtitle = "Active theme adapts cards, accents & controls across FAZA Player",
                        circularIconBadge = false,
                        trailingBadgeText = themeModeLabel,
                        showChevron = false,
                        onClick = null
                    ) { _ ->
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = if (metrics.isNarrowPhone) 0.dp else 56.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val swatches = listOf(
                                MaterialTheme.colorScheme.primary,
                                FazaCrimson,
                                AccentIndigo,
                                AccentEmerald
                            )
                            swatches.forEachIndexed { index, color ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .then(
                                            if (index == 0) {
                                                Modifier
                                                    .border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                    .padding(3.dp)
                                            } else {
                                                Modifier.border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                            }
                                        )
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            }
                        }
                    }
                }

                // 2. Theme Mode Selection Card (Uiverse Sun & Moon switch + Light / Dark / Auto)
                item(key = "look_and_feel_theme_mode") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FreshSectionLabel(title = "Theme Mode")
                        FreshCardSurface {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "APPEARANCE",
                                            fontFamily = SplineSansMonoFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.6.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = activeModeBadge,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.testTag("theme_mode_active_indicator")
                                        )
                                        Text(
                                            text = "$modeHelperText • Tap switch to cycle",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    ThemeModeSunMoonSwitch(
                                        themeMode = settings.themeMode,
                                        onSelectThemeMode = onSetThemeMode,
                                        systemIsDark = systemIsDark
                                    )
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                if (metrics.isExtraLargeFont) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ThemeModeTile(
                                            label = ThemeMode.LIGHT.emojiModeLabel(),
                                            accessibilityLabel = "Light mode",
                                            selected = settings.themeMode == ThemeMode.LIGHT,
                                            onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                                            testTag = "theme_mode_light",
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        ThemeModeTile(
                                            label = ThemeMode.DARK.emojiModeLabel(),
                                            accessibilityLabel = "Dark mode",
                                            selected = settings.themeMode == ThemeMode.DARK,
                                            onClick = { onSetThemeMode(ThemeMode.DARK) },
                                            testTag = "theme_mode_dark",
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        ThemeModeTile(
                                            label = ThemeMode.SYSTEM.emojiModeLabel(),
                                            accessibilityLabel = "Auto mode, follow system theme",
                                            selected = settings.themeMode == ThemeMode.SYSTEM,
                                            onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                                            testTag = "theme_mode_system",
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                } else if (metrics.isNarrowPhone || metrics.isLargeFont) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            ThemeModeTile(
                                                label = ThemeMode.LIGHT.emojiModeLabel(),
                                                accessibilityLabel = "Light mode",
                                                selected = settings.themeMode == ThemeMode.LIGHT,
                                                onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                                                testTag = "theme_mode_light",
                                                modifier = Modifier.weight(1f)
                                            )
                                            ThemeModeTile(
                                                label = ThemeMode.DARK.emojiModeLabel(),
                                                accessibilityLabel = "Dark mode",
                                                selected = settings.themeMode == ThemeMode.DARK,
                                                onClick = { onSetThemeMode(ThemeMode.DARK) },
                                                testTag = "theme_mode_dark",
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        ThemeModeTile(
                                            label = ThemeMode.SYSTEM.emojiModeLabel(),
                                            accessibilityLabel = "Auto mode, follow system theme",
                                            selected = settings.themeMode == ThemeMode.SYSTEM,
                                            onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                                            testTag = "theme_mode_system",
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ThemeModeTile(
                                            label = ThemeMode.LIGHT.emojiModeLabel(),
                                            accessibilityLabel = "Light mode",
                                            selected = settings.themeMode == ThemeMode.LIGHT,
                                            onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                                            testTag = "theme_mode_light",
                                            modifier = Modifier.weight(1f)
                                        )
                                        ThemeModeTile(
                                            label = ThemeMode.DARK.emojiModeLabel(),
                                            accessibilityLabel = "Dark mode",
                                            selected = settings.themeMode == ThemeMode.DARK,
                                            onClick = { onSetThemeMode(ThemeMode.DARK) },
                                            testTag = "theme_mode_dark",
                                            modifier = Modifier.weight(1f)
                                        )
                                        ThemeModeTile(
                                            label = ThemeMode.SYSTEM.emojiModeLabel(),
                                            accessibilityLabel = "Auto mode, follow system theme",
                                            selected = settings.themeMode == ThemeMode.SYSTEM,
                                            onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                                            testTag = "theme_mode_system",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Full Accent Color Studio Card (Material You, Presets & Custom Picker)
                item(key = "look_and_feel_accent_studio") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FreshSectionLabel(title = "Accent Palette")
                        FreshCardSurface {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "COLOR STUDIO",
                                        fontFamily = SplineSansMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.6.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Dynamic wallpaper colors, curated presets & custom picker",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )

                                DynamicColorThemePicker(
                                    accentPreset = settings.accentPreset,
                                    accentColorSource = settings.accentColorSource,
                                    customAccentArgb = settings.customAccentArgb,
                                    onSelectPreset = onSetAccentPreset,
                                    onToggleDynamicWallpaper = onSetDynamicWallpaperAccent,
                                    onSelectCustomAccent = onSetCustomAccentColor
                                )
                            }
                        }
                    }
                }

                item(key = "look_and_feel_bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ThemeModeTile(
    label: String,
    accessibilityLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(durationMillis = 160),
        label = "theme_tile_bg_$accessibilityLabel"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(durationMillis = 160),
        label = "theme_tile_content_$accessibilityLabel"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = if (selected) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .tabPopScale(selected = selected)
            .clip(RoundedCornerShape(18.dp))
            .semantics {
                this.role = Role.RadioButton
                this.selected = selected
                this.contentDescription = accessibilityLabel
            }
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            AutoFitText(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                textAlign = TextAlign.Center,
                minVisualSizeDp = 9.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
