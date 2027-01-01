package com.example.ui.screens.playersettings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ChannelLogoStyle
import com.example.data.model.OverlayAnchor
import com.example.data.model.OverlayElementConfig
import com.example.data.model.PlayerUiSettings
import com.example.data.model.RunningTimeTheme
import com.example.ui.components.ChannelIconPositionSelector
import com.example.ui.components.ChannelIconSizeEditor
import com.example.ui.components.ChannelLogoGraphic
import com.example.ui.components.ChannelLogoStyleSelector
import com.example.ui.components.ChannelNameStyleEditor
import com.example.ui.components.ChannelWatermarkLayout
import com.example.ui.components.SettingsToggleRow
import com.example.ui.components.buildChannelNameTextStyle
import com.example.ui.theme.JetBrainsMonoFamily
import java.io.File
import kotlin.math.roundToInt

/**
 * Overlays tab: Live 16:9 Preview at the top, clean chip selector for the 4 overlays, and focused editor below.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerSettingsOverlaysTab(
    playerUi: PlayerUiSettings,
    selectedOverlayIndex: Int,
    horizontalPadding: Dp,
    isCompactHeight: Boolean,
    onSelectOverlay: (Int) -> Unit,
    onUpdatePlayerUi: (PlayerUiSettings) -> Unit,
    onPickChannelPng: () -> Unit,
    onResetChannelIcon: () -> Unit
) {
    val overlayItems = listOf(
        Triple(stringResource(R.string.player_settings_overlay_now_playing), playerUi.nowPlaying.enabled, Icons.Rounded.SmartDisplay),
        Triple(stringResource(R.string.player_settings_overlay_channel), playerUi.appIcon.enabled, Icons.Rounded.Tv),
        Triple(stringResource(R.string.player_settings_overlay_clock), playerUi.runningTime.enabled, Icons.Rounded.Schedule),
        Triple(stringResource(R.string.player_settings_overlay_next), playerUi.nextVideo.enabled, Icons.Rounded.SkipNext)
    )

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Pinned live 16:9 preview so edits stay visible while dragging sliders
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            PlayerOverlayLivePreview(
                playerUi = playerUi,
                focusedOverlayIndex = selectedOverlayIndex,
                onSelectOverlay = onSelectOverlay,
                onUpdateOverlayConfig = { index, updatedCfg ->
                    when (index) {
                        0 -> onUpdatePlayerUi(playerUi.copy(nowPlaying = updatedCfg))
                        1 -> onUpdatePlayerUi(playerUi.copy(appIcon = updatedCfg))
                        2 -> onUpdatePlayerUi(playerUi.copy(runningTime = updatedCfg))
                        3 -> onUpdatePlayerUi(playerUi.copy(nextVideo = updatedCfg))
                    }
                },
                modifier = Modifier.widthIn(max = if (isCompactHeight) 240.dp else 520.dp)
            )
        }

        // Pinned overlay selector chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(overlayItems) { index, (label, isEnabled, icon) ->
                val cs = MaterialTheme.colorScheme
                val selected = selectedOverlayIndex == index
                Surface(
                    onClick = { onSelectOverlay(index) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) cs.primary else cs.surfaceContainerLowest,
                    contentColor = if (selected) cs.onPrimary else cs.onSurface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("player_ui_tab_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        selected && isEnabled -> cs.onPrimary
                                        selected -> cs.onPrimary.copy(alpha = 0.35f)
                                        isEnabled -> cs.primary
                                        else -> cs.outlineVariant
                                    }
                                )
                        )
                    }
                }
            }
        }

        // Scrollable editor below the pinned preview
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 8.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Focused Overlay Editor
            item(key = "overlays_editor") {
            AnimatedContent(
                targetState = selectedOverlayIndex,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "overlay_editor_content"
            ) { index ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (index) {
                        0 -> OverlayConfigCard(
                            title = "Now Playing Title",
                            subtitle = "Displays active video filename automatically in landscape mode.",
                            icon = Icons.Rounded.SmartDisplay,
                            config = playerUi.nowPlaying,
                            sizeRange = 9f..24f,
                            sizeLabel = "Font Size",
                            sizeUnit = "sp",
                            alwaysShowPositionSliders = true,
                            testTagPrefix = "now_playing",
                            onConfigChange = { onUpdatePlayerUi(playerUi.copy(nowPlaying = it)) }
                        )

                        1 -> {
                            OverlayConfigCard(
                                title = "Channel Watermark",
                                subtitle = "Show your custom or default icon and optional name on video.",
                                icon = Icons.Rounded.Tv,
                                config = playerUi.appIcon,
                                sizeRange = 20f..64f,
                                sizeLabel = "Channel Name Size",
                                sizeUnit = "pt",
                                alwaysShowPositionSliders = true,
                                testTagPrefix = "channel",
                                onConfigChange = { onUpdatePlayerUi(playerUi.copy(appIcon = it)) }
                            )
                            ChannelAppearanceCard(
                                playerUi = playerUi,
                                onUpdatePlayerUi = onUpdatePlayerUi,
                                onPickChannelPng = onPickChannelPng,
                                onResetChannelIcon = onResetChannelIcon
                            )
                        }

                        2 -> {
                            OverlayConfigCard(
                                title = "Running Time Clock",
                                subtitle = "Transparent live playback clock updated during playback.",
                                icon = Icons.Rounded.Schedule,
                                config = playerUi.runningTime,
                                sizeRange = 9f..24f,
                                sizeLabel = "Clock Size",
                                sizeUnit = "sp",
                                alwaysShowPositionSliders = true,
                                testTagPrefix = "running_time",
                                onConfigChange = { onUpdatePlayerUi(playerUi.copy(runningTime = it)) }
                            )
                            ClockFormatCard(
                                playerUi = playerUi,
                                onUpdatePlayerUi = onUpdatePlayerUi
                            )
                        }

                        else -> OverlayConfigCard(
                            title = "Next Video Prompt",
                            subtitle = "Appears in the last 10:00 minutes; hidden on the last video.",
                            icon = Icons.Rounded.SkipNext,
                            config = playerUi.nextVideo,
                            sizeRange = 9f..22f,
                            sizeLabel = "Text Size",
                            sizeUnit = "sp",
                            alwaysShowPositionSliders = false,
                            testTagPrefix = "next_video",
                            onConfigChange = { onUpdatePlayerUi(playerUi.copy(nextVideo = it)) }
                        )
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverlayConfigCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    config: OverlayElementConfig,
    sizeRange: ClosedFloatingPointRange<Float>,
    sizeLabel: String,
    sizeUnit: String,
    alwaysShowPositionSliders: Boolean,
    testTagPrefix: String,
    onConfigChange: (OverlayElementConfig) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val currentX = config.resolvedX.coerceIn(0f, 1f)
    val currentY = config.resolvedY.coerceIn(0f, 1f)

    PlayerSettingsGroupCard {
        SettingsToggleRow(
            title = title,
            subtitle = subtitle,
            icon = icon,
            checked = config.enabled,
            onCheckedChange = { onConfigChange(config.copy(enabled = it)) }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (config.enabled) 1f else 0.45f)
                .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlayerSettingsDivider(modifier = Modifier.padding(horizontal = 0.dp))

            PlayerSettingsSectionLabel("POSITION")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OverlayAnchor.entries.forEach { anchor ->
                    PlayerSettingsChoicePill(
                        label = anchor.label,
                        selected = config.anchor == anchor,
                        enabled = config.enabled,
                        onClick = {
                            if (anchor == OverlayAnchor.CUSTOM) {
                                onConfigChange(
                                    config.copy(
                                        anchor = OverlayAnchor.CUSTOM,
                                        customXPercent = currentX,
                                        customYPercent = currentY
                                    )
                                )
                            } else {
                                onConfigChange(
                                    config.copy(
                                        anchor = anchor,
                                        customXPercent = anchor.xPercent,
                                        customYPercent = anchor.yPercent
                                    )
                                )
                            }
                        }
                    )
                }
            }

            if (alwaysShowPositionSliders || config.anchor == OverlayAnchor.CUSTOM) {
                PlayerSettingsMetricSlider(
                    label = "Horizontal (X)",
                    valueBadge = "${(currentX * 100).roundToInt()}%",
                    value = currentX,
                    valueRange = 0f..1f,
                    enabled = config.enabled,
                    labelTestTag = "${testTagPrefix}_pos_x_label",
                    sliderTestTag = "${testTagPrefix}_pos_x_slider",
                    onValueChange = { newX ->
                        onConfigChange(
                            config.copy(
                                anchor = OverlayAnchor.CUSTOM,
                                customXPercent = newX.coerceIn(0f, 1f),
                                customYPercent = currentY
                            )
                        )
                    }
                )
                PlayerSettingsMetricSlider(
                    label = "Vertical (Y)",
                    valueBadge = "${(currentY * 100).roundToInt()}%",
                    value = currentY,
                    valueRange = 0f..1f,
                    enabled = config.enabled,
                    labelTestTag = "${testTagPrefix}_pos_y_label",
                    sliderTestTag = "${testTagPrefix}_pos_y_slider",
                    onValueChange = { newY ->
                        onConfigChange(
                            config.copy(
                                anchor = OverlayAnchor.CUSTOM,
                                customXPercent = currentX,
                                customYPercent = newY.coerceIn(0f, 1f)
                            )
                        )
                    }
                )
            }

            PlayerSettingsDivider(modifier = Modifier.padding(horizontal = 0.dp))
            PlayerSettingsSectionLabel("STYLE")

            PlayerSettingsMetricSlider(
                label = sizeLabel,
                valueBadge = "${config.fontSizeSp.roundToInt()} $sizeUnit",
                value = config.fontSizeSp,
                valueRange = sizeRange,
                enabled = config.enabled,
                onValueChange = { onConfigChange(config.copy(fontSizeSp = it)) }
            )
            PlayerSettingsMetricSlider(
                label = "Opacity",
                valueBadge = "${(config.opacity * 100).roundToInt()}%",
                value = config.opacity,
                valueRange = 0.2f..1.0f,
                enabled = config.enabled,
                onValueChange = { onConfigChange(config.copy(opacity = it)) }
            )
            PlayerSettingsMetricSlider(
                label = "Rotation",
                valueBadge = "${config.rotationDegrees.roundToInt()}°",
                value = config.rotationDegrees,
                valueRange = -180f..180f,
                enabled = config.enabled,
                onValueChange = { onConfigChange(config.copy(rotationDegrees = it)) },
                trailingAction = if (config.rotationDegrees != 0f) {
                    {
                        Surface(
                            onClick = { onConfigChange(config.copy(rotationDegrees = 0f)) },
                            enabled = config.enabled,
                            shape = RoundedCornerShape(999.dp),
                            color = cs.surfaceContainerHigh
                        ) {
                            Text(
                                text = "Reset 0°",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                } else null
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChannelAppearanceCard(
    playerUi: PlayerUiSettings,
    onUpdatePlayerUi: (PlayerUiSettings) -> Unit,
    onPickChannelPng: () -> Unit,
    onResetChannelIcon: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val customIconFile = remember(playerUi.channelCustomIconPath) {
        playerUi.channelCustomIconPath?.let { File(it) }?.takeIf { it.exists() }
    }

    PlayerSettingsGroupCard(
        modifier = Modifier.alpha(if (playerUi.appIcon.enabled) 1f else 0.45f)
    ) {
        SettingsToggleRow(
            title = "Show Channel Name",
            subtitle = "Turn off to show only the logo icon.",
            icon = Icons.Rounded.Tv,
            checked = playerUi.channelShowName,
            onCheckedChange = { enabled ->
                if (playerUi.appIcon.enabled) {
                    onUpdatePlayerUi(playerUi.copy(channelShowName = enabled))
                }
            },
            testTag = "channel_show_name_toggle"
        )
        PlayerSettingsDivider()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlayerSettingsSectionLabel("LOGO & TEXT")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0E1118),
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f))
                ) {
                    val inlineIconDp = (playerUi.channelIconSizeDp * 0.85f).coerceIn(16f, 48f).dp
                    ChannelWatermarkLayout(
                        iconPosition = playerUi.channelIconPosition,
                        showName = playerUi.channelShowName,
                        horizontalSpacing = 8.dp,
                        verticalSpacing = 4.dp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        icon = {
                            ChannelLogoGraphic(
                                logoStyle = playerUi.channelLogoStyle,
                                customIconFile = customIconFile,
                                iconSize = inlineIconDp,
                                contentDescription = "Selected Channel Icon"
                            )
                        },
                        name = {
                            Text(
                                text = playerUi.resolvedChannelName,
                                style = buildChannelNameTextStyle(playerUi, baseFontSizeSp = 13.5f),
                                modifier = Modifier.widthIn(max = 128.dp)
                            )
                        }
                    )
                }

                Button(
                    onClick = onPickChannelPng,
                    enabled = playerUi.appIcon.enabled,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("channel_pick_png_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick .PNG", maxLines = 1)
                }

                if (customIconFile != null || playerUi.channelLogoStyle != ChannelLogoStyle.DEFAULT_LOGO) {
                    OutlinedButton(
                        onClick = onResetChannelIcon,
                        enabled = playerUi.appIcon.enabled,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("channel_reset_png_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Default Icon")
                    }
                }
            }

            ChannelLogoStyleSelector(
                selectedStyle = playerUi.channelLogoStyle,
                customIconFile = customIconFile,
                enabled = playerUi.appIcon.enabled,
                onSelectDefault = {
                    onUpdatePlayerUi(playerUi.copy(channelLogoStyle = ChannelLogoStyle.DEFAULT_LOGO))
                },
                onSelectCloudEmblem = {
                    onUpdatePlayerUi(playerUi.copy(channelLogoStyle = ChannelLogoStyle.IRIDESCENT_CLOUD))
                },
                onSelectCustomPng = {
                    if (customIconFile != null) {
                        onUpdatePlayerUi(playerUi.copy(channelLogoStyle = ChannelLogoStyle.CUSTOM_PNG))
                    } else {
                        onPickChannelPng()
                    }
                }
            )

            ChannelIconSizeEditor(
                iconSizeDp = playerUi.channelIconSizeDp,
                enabled = playerUi.appIcon.enabled,
                onSizeChange = { onUpdatePlayerUi(playerUi.copy(channelIconSizeDp = it)) }
            )

            ChannelIconPositionSelector(
                selectedPosition = playerUi.channelIconPosition,
                enabled = playerUi.appIcon.enabled && playerUi.channelShowName,
                onSelect = { onUpdatePlayerUi(playerUi.copy(channelIconPosition = it)) }
            )

            OutlinedTextField(
                value = playerUi.channelCustomName,
                onValueChange = { onUpdatePlayerUi(playerUi.copy(channelCustomName = it.take(36))) },
                enabled = playerUi.appIcon.enabled && playerUi.channelShowName,
                label = { Text("Channel Name (Optional)") },
                placeholder = { Text("FAZA Player") },
                singleLine = true,
                trailingIcon = if (playerUi.channelCustomName.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { onUpdatePlayerUi(playerUi.copy(channelCustomName = "")) },
                            modifier = Modifier.testTag("channel_clear_name_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Reset Channel Name")
                        }
                    }
                } else null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("channel_name_input")
            )

            ChannelNameStyleEditor(
                playerUi = playerUi,
                enabled = playerUi.appIcon.enabled && playerUi.channelShowName,
                onUpdate = onUpdatePlayerUi
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClockFormatCard(
    playerUi: PlayerUiSettings,
    onUpdatePlayerUi: (PlayerUiSettings) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    PlayerSettingsGroupCard(
        modifier = Modifier.alpha(if (playerUi.runningTime.enabled) 1f else 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlayerSettingsSectionLabel("CLOCK FORMAT")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RunningTimeTheme.entries.forEach { theme ->
                    val isSelected = playerUi.runningTimeTheme == theme
                    Surface(
                        onClick = {
                            if (playerUi.runningTime.enabled) {
                                onUpdatePlayerUi(playerUi.copy(runningTimeTheme = theme))
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) cs.primaryContainer else cs.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("running_time_theme_${theme.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column {
                                Text(
                                    text = theme.example,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) cs.primary else cs.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = theme.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
