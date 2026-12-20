package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenLockRotation
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BreakSettings
import com.example.data.model.BreakTriggerMode
import com.example.data.model.OverlayAnchor
import com.example.data.model.OverlayElementConfig
import com.example.data.model.PlayerUiSettings
import com.example.data.model.ResizeModeOption
import com.example.data.model.RunningTimeTheme
import com.example.ui.components.BentoTone
import com.example.ui.components.ChannelIconPositionSelector
import com.example.ui.components.ChannelIconSizeEditor
import com.example.ui.components.ChannelNameStyleEditor
import com.example.ui.components.ChannelWatermarkLayout
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.SettingsToggleRow
import com.example.ui.components.buildChannelNameTextStyle
import com.example.ui.components.formatDuration
import com.example.ui.components.formatRunningTime
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.rememberBentoPalette
import com.example.ui.player.PlaybackGestureTutorialOverlay
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.util.BreakTimerNotificationManager
import java.io.File
import kotlin.math.roundToInt

private data class PlayingUiSectionSpec(
    val index: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isActiveFeature: Boolean?
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerUiSettingsScreen(
    playerUi: PlayerUiSettings,
    breakSettings: BreakSettings,
    initialTabIndex: Int = 0,
    onUpdatePlayerUi: (PlayerUiSettings) -> Unit,
    onUpdateBreakSettings: (BreakSettings) -> Unit,
    onSelectChannelIconPng: (Uri) -> Unit = {},
    onResetChannelIcon: () -> Unit = {},
    continueVideoPlaying: Boolean = true,
    onSetContinueVideoPlaying: (Boolean) -> Unit = {},
    continueVideoDuringCall: Boolean = false,
    continueAudioDuringCall: Boolean = false,
    onSetContinueVideoDuringCall: (Boolean) -> Unit = {},
    onSetContinueAudioDuringCall: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current

    // Zero-permission SAF picker restricted strictly to .png images
    val pngPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onSelectChannelIconPng(uri)
        }
    }

    // Instant local mirror of PlayerUiSettings for 60fps zero-lag slider & live preview updates
    // while persisting every change immediately to SettingsDataStore without thumb rubber-banding.
    var livePlayerUi by remember { mutableStateOf(playerUi) }
    var pendingLocalEdit by remember { mutableStateOf(false) }

    LaunchedEffect(playerUi) {
        if (!pendingLocalEdit || playerUi == livePlayerUi) {
            livePlayerUi = playerUi
            pendingLocalEdit = false
        } else if (playerUi.channelCustomIconPath != livePlayerUi.channelCustomIconPath) {
            livePlayerUi = livePlayerUi.copy(channelCustomIconPath = playerUi.channelCustomIconPath)
        }
    }

    val applyPlayerUiChange: (PlayerUiSettings) -> Unit = { updated ->
        livePlayerUi = updated
        pendingLocalEdit = true
        onUpdatePlayerUi(updated)
    }

    val sectionSpecs = listOf(
        PlayingUiSectionSpec(
            index = 0,
            title = "Now Playing",
            subtitle = if (livePlayerUi.nowPlaying.enabled) {
                "${livePlayerUi.nowPlaying.anchor.label} • ${livePlayerUi.nowPlaying.fontSizeSp.roundToInt()}sp"
            } else {
                "Hidden in Landscape Playing UI"
            },
            icon = Icons.Rounded.SmartDisplay,
            isActiveFeature = livePlayerUi.nowPlaying.enabled
        ),
        PlayingUiSectionSpec(
            index = 1,
            title = "Channel",
            subtitle = if (livePlayerUi.appIcon.enabled) {
                val namePart = if (livePlayerUi.channelShowName) livePlayerUi.resolvedChannelName else "Icon only"
                "$namePart • ${livePlayerUi.appIcon.anchor.label}"
            } else {
                "Hidden in Landscape Playing UI"
            },
            icon = Icons.Rounded.Tv,
            isActiveFeature = livePlayerUi.appIcon.enabled
        ),
        PlayingUiSectionSpec(
            index = 2,
            title = "Running Time",
            subtitle = if (livePlayerUi.runningTime.enabled) {
                "${livePlayerUi.runningTimeTheme.label} • ${livePlayerUi.runningTime.anchor.label}"
            } else {
                "Hidden in Landscape Playing UI"
            },
            icon = Icons.Rounded.Schedule,
            isActiveFeature = livePlayerUi.runningTime.enabled
        ),
        PlayingUiSectionSpec(
            index = 3,
            title = "Next Video",
            subtitle = if (livePlayerUi.nextVideo.enabled) {
                "Last 10 min • ${livePlayerUi.nextVideo.anchor.label}"
            } else {
                "Hidden in Landscape Playing UI"
            },
            icon = Icons.Rounded.SkipNext,
            isActiveFeature = livePlayerUi.nextVideo.enabled
        ),
        PlayingUiSectionSpec(
            index = 4,
            title = "Controls",
            subtitle = buildString {
                append(if (livePlayerUi.gestureControlsEnabled) "Gestures On" else "Gestures Off")
                append(" • ")
                append(if (livePlayerUi.autoRotateEnabled) "Auto-Rotate On" else "Auto-Rotate Off")
                append(" • ")
                append(livePlayerUi.resizeMode.label)
            },
            icon = Icons.Rounded.Tune,
            isActiveFeature = null
        ),
        PlayingUiSectionSpec(
            index = 5,
            title = "Auto Break",
            subtitle = breakSettings.summaryLabel(),
            icon = Icons.Rounded.Timer,
            isActiveFeature = breakSettings.enabled
        ),
        PlayingUiSectionSpec(
            index = 6,
            title = stringResource(R.string.continue_during_call_section_title),
            subtitle = when {
                continueVideoDuringCall && continueAudioDuringCall -> "Video & Audio stay playing • Optional"
                continueVideoDuringCall -> "Video stays playing • Optional"
                continueAudioDuringCall -> "Audio stays playing • Optional"
                else -> "Pause on call (default) • Optional"
            },
            icon = Icons.Rounded.PhoneInTalk,
            isActiveFeature = continueVideoDuringCall || continueAudioDuringCall
        ),
        PlayingUiSectionSpec(
            index = 7,
            title = stringResource(R.string.player_ui_extra_volume_section_title),
            subtitle = if (livePlayerUi.extraVolumeEnabled) {
                "Boost ${livePlayerUi.extraVolumePercent}% • Optional"
            } else {
                "Off (100% max) • Optional"
            },
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            isActiveFeature = livePlayerUi.extraVolumeEnabled
        ),
        PlayingUiSectionSpec(
            index = 8,
            title = stringResource(R.string.player_auto_rotate_section_title),
            subtitle = if (livePlayerUi.autoRotateEnabled) {
                "On • Rotates with device tilt"
            } else {
                "Off • Orientation locked"
            },
            icon = if (livePlayerUi.autoRotateEnabled) {
                Icons.Rounded.ScreenRotation
            } else {
                Icons.Rounded.ScreenLockRotation
            },
            isActiveFeature = livePlayerUi.autoRotateEnabled
        ),
        PlayingUiSectionSpec(
            index = 9,
            title = stringResource(R.string.player_tap_to_hide_section_title),
            subtitle = when {
                !livePlayerUi.tapToHidePlayingUi -> "Off • Auto-hide only • Optional"
                livePlayerUi.tapToHideLandscapeOverlays -> "On (Controls & Overlays) • Optional"
                else -> "On (Controls) • Optional"
            },
            icon = if (livePlayerUi.tapToHidePlayingUi) {
                Icons.Rounded.VisibilityOff
            } else {
                Icons.Rounded.Visibility
            },
            isActiveFeature = livePlayerUi.tapToHidePlayingUi
        )
    )
    var expandedSection by rememberSaveable {
        mutableStateOf(if (initialTabIndex > 0) initialTabIndex.coerceIn(0, sectionSpecs.lastIndex) else null)
    }
    val sectionsListState = rememberLazyListState()
    var showGestureTutorial by remember { mutableStateOf(false) }

    LaunchedEffect(expandedSection) {
        val target = expandedSection
        if (target != null) {
            sectionsListState.animateScrollToItem(target + 1)
        }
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
                .widthIn(max = 720.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .imePadding()
        ) {
            // Fresh & Clean Studio Top Bar
            FreshSubScreenHeader(
                title = "Player",
                subtitle = "Overlays, gestures, controls & break timer",
                onBack = onBack,
                backTestTag = "player_ui_back_button",
                trailingContent = {
                    Surface(
                        onClick = {
                            onResetChannelIcon()
                            applyPlayerUiChange(PlayerUiSettings())
                            onUpdateBreakSettings(BreakSettings())
                            onSetContinueVideoDuringCall(false)
                            onSetContinueAudioDuringCall(false)
                            Toast.makeText(context, "Playing UI reset to defaults", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("player_ui_reset_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Reset Playing UI",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            )

            // Live 16:9 Cinema Monitor Preview (scaled gracefully on compact landscape viewports)
            PlayerOverlayLivePreview(
                playerUi = livePlayerUi,
                breakSettings = breakSettings,
                selectedTab = expandedSection ?: -1,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = metrics.horizontalPadding, vertical = 4.dp)
                    .widthIn(max = if (metrics.isCompactHeight) 240.dp else 520.dp)
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(top = 8.dp)
            )

            // Vertical List-by-List Settings
            LazyColumn(
                state = sectionsListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Now Playing
                item(key = "section_now_playing") {
                    val spec = sectionSpecs[0]
                    PlayingUiExpandableSectionCard(
                        spec = spec,
                        expanded = expandedSection == 0,
                        onToggle = { expandedSection = if (expandedSection == 0) null else 0 }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LandscapeOnlyNoticeBanner(isBreakTab = false)
                            OverlayConfigEditor(
                                elementTitle = "Permanent Now Playing Info",
                                elementSubtitle = "Displays \"NOW PLAYING\" and the active video filename automatically.",
                                icon = Icons.Rounded.SmartDisplay,
                                config = livePlayerUi.nowPlaying,
                                sizeRange = 9f..24f,
                                sizeLabel = "Font Size",
                                sizeUnit = "sp",
                                alwaysShowPositionSliders = true,
                                testTagPrefix = "now_playing",
                                onConfigChange = { applyPlayerUiChange(livePlayerUi.copy(nowPlaying = it)) }
                            )
                        }
                    }
                }

                // 2. Channel
                item(key = "section_channel") {
                    val spec = sectionSpecs[1]
                    PlayingUiExpandableSectionCard(
                        spec = spec,
                        expanded = expandedSection == 1,
                        onToggle = { expandedSection = if (expandedSection == 1) null else 1 }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LandscapeOnlyNoticeBanner(isBreakTab = false)
                            val customIconFile = remember(livePlayerUi.channelCustomIconPath) {
                                livePlayerUi.channelCustomIconPath?.let { File(it) }?.takeIf { it.exists() }
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 16.dp)
                                            .alpha(if (livePlayerUi.appIcon.enabled) 1f else 0.45f)
                                    ) {
                                        SettingsToggleRow(
                                            title = "Show Channel Name (Optional)",
                                            subtitle = "Display channel name beside the icon. Turn off for icon only.",
                                            icon = Icons.Rounded.Tv,
                                            checked = livePlayerUi.channelShowName,
                                            onCheckedChange = { enabled ->
                                                if (livePlayerUi.appIcon.enabled) {
                                                    applyPlayerUiChange(livePlayerUi.copy(channelShowName = enabled))
                                                }
                                            },
                                            testTag = "channel_show_name_toggle"
                                        )

                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                        )

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                        ) {
                                            StudioSectionLabel("CHANNEL ICON (.PNG)")
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = if (customIconFile != null) {
                                                    "Using custom transparent .png channel icon."
                                                } else {
                                                    "Using default FAZA Player icon. Upload any transparent .png logo."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))

                                            FlowRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = Color(0xFF0E1118),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                                    )
                                                ) {
                                                    val inlineIconDp = (livePlayerUi.channelIconSizeDp * 0.85f)
                                                        .coerceIn(16f, 48f)
                                                        .dp
                                                    ChannelWatermarkLayout(
                                                        iconPosition = livePlayerUi.channelIconPosition,
                                                        showName = livePlayerUi.channelShowName,
                                                        horizontalSpacing = 8.dp,
                                                        verticalSpacing = 4.dp,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                        icon = {
                                                            if (customIconFile != null) {
                                                                AsyncImage(
                                                                    model = customIconFile,
                                                                    contentDescription = "Selected Channel Icon",
                                                                    modifier = Modifier.size(inlineIconDp),
                                                                    contentScale = ContentScale.Fit
                                                                )
                                                            } else {
                                                                Image(
                                                                    painter = painterResource(id = R.drawable.faza_logo),
                                                                    contentDescription = "Default Channel Icon",
                                                                    modifier = Modifier.size(inlineIconDp),
                                                                    contentScale = ContentScale.Fit
                                                                )
                                                            }
                                                        },
                                                        name = {
                                                            Text(
                                                                text = livePlayerUi.resolvedChannelName,
                                                                style = buildChannelNameTextStyle(
                                                                    playerUi = livePlayerUi,
                                                                    baseFontSizeSp = 13.5f
                                                                ),
                                                                modifier = Modifier.widthIn(max = 128.dp)
                                                            )
                                                        }
                                                    )
                                                }

                                                Button(
                                                    onClick = { pngPickerLauncher.launch(arrayOf("image/png")) },
                                                    enabled = livePlayerUi.appIcon.enabled,
                                                    shape = RoundedCornerShape(14.dp),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("channel_pick_png_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Image,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Pick .PNG",
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            if (customIconFile != null) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                OutlinedButton(
                                                    onClick = onResetChannelIcon,
                                                    enabled = livePlayerUi.appIcon.enabled,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("channel_reset_png_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.RestartAlt,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Use Default App Icon")
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(14.dp))
                                            ChannelIconSizeEditor(
                                                iconSizeDp = livePlayerUi.channelIconSizeDp,
                                                enabled = livePlayerUi.appIcon.enabled,
                                                onSizeChange = { newSize ->
                                                    applyPlayerUiChange(livePlayerUi.copy(channelIconSizeDp = newSize))
                                                }
                                            )

                                            Spacer(modifier = Modifier.height(14.dp))
                                            ChannelIconPositionSelector(
                                                selectedPosition = livePlayerUi.channelIconPosition,
                                                enabled = livePlayerUi.appIcon.enabled && livePlayerUi.channelShowName,
                                                onSelect = { position ->
                                                    applyPlayerUiChange(livePlayerUi.copy(channelIconPosition = position))
                                                }
                                            )

                                            Spacer(modifier = Modifier.height(14.dp))
                                            OutlinedTextField(
                                                value = livePlayerUi.channelCustomName,
                                                onValueChange = { updated ->
                                                    applyPlayerUiChange(livePlayerUi.copy(channelCustomName = updated.take(36)))
                                                },
                                                enabled = livePlayerUi.appIcon.enabled && livePlayerUi.channelShowName,
                                                label = { Text("Channel Name (Optional)") },
                                                placeholder = { Text("FAZA Player") },
                                                supportingText = {
                                                    Text("Leave blank to show default \"FAZA Player\"")
                                                },
                                                singleLine = true,
                                                trailingIcon = if (livePlayerUi.channelCustomName.isNotEmpty()) {
                                                    {
                                                        IconButton(
                                                            onClick = {
                                                                applyPlayerUiChange(livePlayerUi.copy(channelCustomName = ""))
                                                            },
                                                            modifier = Modifier.testTag("channel_clear_name_button")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Close,
                                                                contentDescription = "Reset Channel Name"
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    null
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("channel_name_input")
                                            )

                                            Spacer(modifier = Modifier.height(14.dp))
                                            ChannelNameStyleEditor(
                                                playerUi = livePlayerUi,
                                                enabled = livePlayerUi.appIcon.enabled && livePlayerUi.channelShowName,
                                                onUpdate = { applyPlayerUiChange(it) }
                                            )
                                        }
                                    }
                            }

                            OverlayConfigEditor(
                                elementTitle = "Permanent Channel Overlay",
                                elementSubtitle = "Shows your custom or default channel icon and optional name on the playback canvas.",
                                icon = Icons.Rounded.Tv,
                                config = livePlayerUi.appIcon,
                                sizeRange = 20f..64f,
                                sizeLabel = "Channel Name Size",
                                sizeUnit = "pt",
                                alwaysShowPositionSliders = true,
                                testTagPrefix = "channel",
                                onConfigChange = { applyPlayerUiChange(livePlayerUi.copy(appIcon = it)) }
                            )
                        }
                    }
                }

                // 3. Running Time
                item(key = "section_running_time") {
                    val spec = sectionSpecs[2]
                    PlayingUiExpandableSectionCard(
                        spec = spec,
                        expanded = expandedSection == 2,
                        onToggle = { expandedSection = if (expandedSection == 2) null else 2 }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LandscapeOnlyNoticeBanner(isBreakTab = false)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp)
                                            .alpha(if (livePlayerUi.runningTime.enabled) 1f else 0.45f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            StudioIconBadge(icon = Icons.Rounded.Schedule)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Clock Display Format",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Choose how the transparent playback timer appears",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            RunningTimeTheme.entries.forEach { theme ->
                                                val isSelected = livePlayerUi.runningTimeTheme == theme
                                                Surface(
                                                    onClick = {
                                                        if (livePlayerUi.runningTime.enabled) {
                                                            applyPlayerUiChange(livePlayerUi.copy(runningTimeTheme = theme))
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                                                    },
                                                    border = BorderStroke(
                                                        width = if (isSelected) 1.5.dp else 1.dp,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                        }
                                                    ),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("running_time_theme_${theme.name.lowercase()}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Column {
                                                            Text(
                                                                text = theme.example,
                                                                fontFamily = JetBrainsMonoFamily,
                                                                fontWeight = FontWeight.SemiBold,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = if (isSelected) {
                                                                    MaterialTheme.colorScheme.primary
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurface
                                                                },
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = theme.label,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                            }
                            OverlayConfigEditor(
                                elementTitle = "Permanent Running Time",
                                elementSubtitle = "Transparent live playback clock updated automatically during playback.",
                                icon = Icons.Rounded.Schedule,
                                config = livePlayerUi.runningTime,
                                sizeRange = 9f..24f,
                                sizeLabel = "Clock Size",
                                sizeUnit = "sp",
                                alwaysShowPositionSliders = true,
                                testTagPrefix = "running_time",
                                onConfigChange = { applyPlayerUiChange(livePlayerUi.copy(runningTime = it)) }
                            )
                        }
                    }
                }

                // 4. Next Video
                item(key = "section_next_video") {
                    val spec = sectionSpecs[3]
                    PlayingUiExpandableSectionCard(
                        spec = spec,
                        expanded = expandedSection == 3,
                        onToggle = { expandedSection = if (expandedSection == 3) null else 3 }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LandscapeOnlyNoticeBanner(isBreakTab = false)
                            OverlayConfigEditor(
                                elementTitle = "Next Video Information",
                                elementSubtitle = "Shows the upcoming playlist video only in the last 10:00 minutes; hidden on the last video.",
                                icon = Icons.Rounded.SkipNext,
                                config = livePlayerUi.nextVideo,
                                sizeRange = 9f..22f,
                                sizeLabel = "Text Size",
                                sizeUnit = "sp",
                                alwaysShowPositionSliders = false,
                                testTagPrefix = "next_video",
                                onConfigChange = { applyPlayerUiChange(livePlayerUi.copy(nextVideo = it)) }
                            )
                        }
                    }
                }

                // 5. Controls
                item(key = "section_controls") {
                    val spec = sectionSpecs[4]
                    PlayingUiExpandableSectionCard(
                        spec = spec,
                        expanded = expandedSection == 4,
                        onToggle = { expandedSection = if (expandedSection == 4) null else 4 }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                    Column(modifier = Modifier.padding(top = 14.dp, bottom = 10.dp)) {
                                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                            StudioSectionLabel("INTERACTION & ORIENTATION")
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        SettingsToggleRow(
                                            title = "Show On-Screen Controls",
                                            subtitle = "Display transport controls when tapping the screen",
                                            icon = Icons.Rounded.Visibility,
                                            checked = livePlayerUi.showOnScreenControls,
                                            onCheckedChange = {
                                                applyPlayerUiChange(livePlayerUi.copy(showOnScreenControls = it))
                                            }
                                        )
                                        SettingsToggleRow(
                                            title = stringResource(R.string.player_tap_to_hide_toggle_title),
                                            subtitle = stringResource(R.string.player_tap_to_hide_toggle_subtitle),
                                            icon = if (livePlayerUi.tapToHidePlayingUi) {
                                                Icons.Rounded.VisibilityOff
                                            } else {
                                                Icons.Rounded.Visibility
                                            },
                                            checked = livePlayerUi.tapToHidePlayingUi,
                                            onCheckedChange = { enabled ->
                                                applyPlayerUiChange(
                                                    livePlayerUi.copy(tapToHidePlayingUi = enabled)
                                                )
                                            },
                                            testTag = "player_ui_tap_to_hide_controls_toggle"
                                        )
                                        SettingsToggleRow(
                                            title = "Playing UI Gestures",
                                            subtitle = "Swipe to seek, brightness & volume, tap & swipe for speed, hold for 2x, pinch to zoom",
                                            icon = Icons.Rounded.Swipe,
                                            checked = livePlayerUi.gestureControlsEnabled,
                                            onCheckedChange = {
                                                applyPlayerUiChange(livePlayerUi.copy(gestureControlsEnabled = it))
                                            }
                                        )
                                        SettingsToggleRow(
                                            title = "Double-Tap Seek (±10s) & Play/Pause",
                                            subtitle = "Double-tap left/right to seek (±10s stacked) or center to play/pause",
                                            icon = Icons.Rounded.FastForward,
                                            checked = livePlayerUi.doubleTapSeekEnabled,
                                            onCheckedChange = {
                                                applyPlayerUiChange(livePlayerUi.copy(doubleTapSeekEnabled = it))
                                            }
                                        )
                                        SettingsToggleRow(
                                            title = stringResource(R.string.player_speed_gesture_title),
                                            subtitle = stringResource(R.string.player_speed_gesture_subtitle),
                                            icon = Icons.Rounded.Speed,
                                            checked = livePlayerUi.speedSwipeGestureEnabled,
                                            onCheckedChange = {
                                                applyPlayerUiChange(livePlayerUi.copy(speedSwipeGestureEnabled = it))
                                            },
                                            testTag = "player_ui_speed_gesture_toggle"
                                        )
                                        SettingsToggleRow(
                                            title = stringResource(R.string.player_auto_rotate_title),
                                            subtitle = stringResource(R.string.player_auto_rotate_subtitle),
                                            icon = if (livePlayerUi.autoRotateEnabled) {
                                                Icons.Rounded.ScreenRotation
                                            } else {
                                                Icons.Rounded.ScreenLockRotation
                                            },
                                            checked = livePlayerUi.autoRotateEnabled,
                                            onCheckedChange = { enabled ->
                                                applyPlayerUiChange(
                                                    livePlayerUi.copy(autoRotateEnabled = enabled)
                                                )
                                            },
                                            testTag = "player_ui_auto_rotate_toggle"
                                        )
                                        SettingsToggleRow(
                                            title = stringResource(R.string.continue_video_playing_title),
                                            subtitle = stringResource(R.string.continue_video_playing_subtitle),
                                            icon = Icons.Rounded.PlayCircleOutline,
                                            checked = continueVideoPlaying,
                                            onCheckedChange = onSetContinueVideoPlaying,
                                            testTag = "player_ui_continue_video_toggle"
                                        )

                                        Surface(
                                            onClick = { showGestureTutorial = true },
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                                .testTag("settings_open_gesture_tutorial_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                StudioIconBadge(icon = Icons.Rounded.TouchApp)
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = stringResource(R.string.gesture_tutorial_settings_title),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.gesture_tutorial_settings_subtitle),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.primary
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.gesture_tutorial_settings_cta),
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp)
                                    ) {
                                        StudioSectionLabel("TIMING & SCREEN FIT")
                                        Spacer(modifier = Modifier.height(10.dp))

                                        SliderMetricHeader(
                                            label = "Auto-Hide Controls Delay",
                                            valueBadge = "${livePlayerUi.autoHideControlsSeconds}s"
                                        )
                                        FazaSlider(
                                            value = livePlayerUi.autoHideControlsSeconds.toFloat(),
                                            onValueChange = {
                                                applyPlayerUiChange(
                                                    livePlayerUi.copy(autoHideControlsSeconds = it.roundToInt())
                                                )
                                            },
                                            valueRange = 2f..10f,
                                            steps = 7,
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                            modifier = Modifier.padding(vertical = 10.dp)
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AspectRatio,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Default Playback Screen Layout",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ResizeModeOption.entries.forEach { option ->
                                                val selected = livePlayerUi.resizeMode == option
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = { applyPlayerUiChange(livePlayerUi.copy(resizeMode = option)) },
                                                    leadingIcon = if (selected) {
                                                        {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    } else {
                                                        null
                                                    },
                                                    label = {
                                                        Text(
                                                            text = option.label,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                )
                                            }
                                        }
                                    }
                            }
                        }
                    }
                }

                // 6. Auto Break
                item(key = "section_auto_break") {
                    val spec = sectionSpecs[5]
                    PlayingUiExpandableSectionCard(
                        spec = spec,
                        expanded = expandedSection == 5,
                        onToggle = { expandedSection = if (expandedSection == 5) null else 5 }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LandscapeOnlyNoticeBanner(isBreakTab = true)
                            BreakSettingsEditor(
                                breakSettings = breakSettings,
                                onUpdate = onUpdateBreakSettings
                            )
                        }
                    }
                }

                // 7. Continue Video & Audio Playing During Call (Optional)
                item(key = "section_continue_during_call") {
                    val spec = sectionSpecs[6]
                    PlayingUiExpandableSectionCard(
                        spec = spec,
                        expanded = expandedSection == 6,
                        onToggle = { expandedSection = if (expandedSection == 6) null else 6 }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhoneInTalk,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.continue_during_call_optional_note),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        StudioSectionLabel("DURING CALL (OPTIONAL)")
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    SettingsToggleRow(
                                        title = stringResource(R.string.continue_video_during_call_title),
                                        subtitle = stringResource(R.string.continue_video_during_call_subtitle),
                                        icon = Icons.Rounded.SmartDisplay,
                                        checked = continueVideoDuringCall,
                                        onCheckedChange = onSetContinueVideoDuringCall,
                                        testTag = "player_ui_continue_video_call_toggle"
                                    )
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                                    )
                                    SettingsToggleRow(
                                        title = stringResource(R.string.continue_audio_during_call_title),
                                        subtitle = stringResource(R.string.continue_audio_during_call_subtitle),
                                        icon = Icons.Rounded.LibraryMusic,
                                        checked = continueAudioDuringCall,
                                        onCheckedChange = onSetContinueAudioDuringCall,
                                        testTag = "player_ui_continue_audio_call_toggle"
                                    )
                                }
                            }
                        }
                    }
                }

                // 8. Extra Volume in Playing UI (Optional)
                item(key = "section_extra_volume") {
                    val spec = sectionSpecs[7]
                    PlayingUiExpandableSectionCard(
                        spec = spec,
                        expanded = expandedSection == 7,
                        onToggle = { expandedSection = if (expandedSection == 7) null else 7 }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.player_ui_extra_volume_optional_note),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(top = 12.dp, bottom = 10.dp)) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        StudioSectionLabel("EXTRA VOLUME (OPTIONAL)")
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    SettingsToggleRow(
                                        title = stringResource(R.string.player_ui_extra_volume_toggle_title),
                                        subtitle = stringResource(R.string.player_ui_extra_volume_toggle_subtitle),
                                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                        checked = livePlayerUi.extraVolumeEnabled,
                                        onCheckedChange = { enabled ->
                                            val nextPercent = if (enabled && livePlayerUi.extraVolumePercent <= 100) {
                                                125
                                            } else {
                                                livePlayerUi.extraVolumePercent
                                            }
                                            applyPlayerUiChange(
                                                livePlayerUi.copy(
                                                    extraVolumeEnabled = enabled,
                                                    extraVolumePercent = nextPercent
                                                )
                                            )
                                        },
                                        testTag = "player_ui_extra_volume_toggle"
                                    )

                                    AnimatedVisibility(
                                        visible = livePlayerUi.extraVolumeEnabled,
                                        enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                        ) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                            SliderMetricHeader(
                                                label = stringResource(R.string.player_ui_extra_volume_default_boost),
                                                valueBadge = "${livePlayerUi.extraVolumePercent}%"
                                            )
                                            FazaSlider(
                                                value = livePlayerUi.extraVolumePercent.coerceIn(100, 200).toFloat(),
                                                onValueChange = { raw ->
                                                    val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(100, 200)
                                                    applyPlayerUiChange(
                                                        livePlayerUi.copy(extraVolumePercent = snapped)
                                                    )
                                                },
                                                valueRange = 100f..200f,
                                                steps = 19,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("player_ui_extra_volume_slider")
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(100, 125, 150, 175, 200).forEach { pct ->
                                                    val selected = livePlayerUi.extraVolumePercent == pct
                                                    FilterChip(
                                                        selected = selected,
                                                        onClick = {
                                                            applyPlayerUiChange(
                                                                livePlayerUi.copy(extraVolumePercent = pct)
                                                            )
                                                        },
                                                        leadingIcon = if (selected) {
                                                            {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        } else {
                                                            null
                                                        },
                                                        label = {
                                                            Text(
                                                                text = "$pct%",
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        },
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("player_ui_extra_volume_preset_$pct")
                                                    )
                                                }
                                            }
                                            if (livePlayerUi.extraVolumePercent > 150) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = stringResource(R.string.player_extra_volume_caution),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 9. Auto-Rotate in Player Settings
                item(key = "section_auto_rotate") {
                    val spec = sectionSpecs[8]
                    PlayingUiExpandableSectionCard(
                        spec = spec,
                        expanded = expandedSection == 8,
                        onToggle = { expandedSection = if (expandedSection == 8) null else 8 }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ScreenRotation,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.player_auto_rotate_optional_note),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(top = 12.dp, bottom = 10.dp)) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        StudioSectionLabel("AUTO-ROTATE")
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    SettingsToggleRow(
                                        title = stringResource(R.string.player_auto_rotate_title),
                                        subtitle = stringResource(R.string.player_auto_rotate_subtitle),
                                        icon = if (livePlayerUi.autoRotateEnabled) {
                                            Icons.Rounded.ScreenRotation
                                        } else {
                                            Icons.Rounded.ScreenLockRotation
                                        },
                                        checked = livePlayerUi.autoRotateEnabled,
                                        onCheckedChange = { enabled ->
                                            applyPlayerUiChange(
                                                livePlayerUi.copy(autoRotateEnabled = enabled)
                                            )
                                        },
                                        testTag = "player_ui_auto_rotate_section_toggle"
                                    )
                                }
                            }
                        }
                    }
                }

                // 10. Tap to Hide Playing UI (Optional)
                item(key = "section_tap_to_hide_playing_ui") {
                    val spec = sectionSpecs[9]
                    PlayingUiExpandableSectionCard(
                        spec = spec,
                        expanded = expandedSection == 9,
                        onToggle = { expandedSection = if (expandedSection == 9) null else 9 }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.player_tap_to_hide_optional_note),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(top = 12.dp, bottom = 10.dp)) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        StudioSectionLabel("TAP TO HIDE PLAYING UI (OPTIONAL)")
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    SettingsToggleRow(
                                        title = stringResource(R.string.player_tap_to_hide_toggle_title),
                                        subtitle = stringResource(R.string.player_tap_to_hide_toggle_subtitle),
                                        icon = if (livePlayerUi.tapToHidePlayingUi) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        checked = livePlayerUi.tapToHidePlayingUi,
                                        onCheckedChange = { enabled ->
                                            applyPlayerUiChange(
                                                livePlayerUi.copy(tapToHidePlayingUi = enabled)
                                            )
                                        },
                                        testTag = "player_ui_tap_to_hide_section_toggle"
                                    )

                                    AnimatedVisibility(
                                        visible = livePlayerUi.tapToHidePlayingUi,
                                        enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                                    ) {
                                        Column {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                                            )
                                            SettingsToggleRow(
                                                title = stringResource(R.string.player_tap_to_hide_overlays_title),
                                                subtitle = stringResource(R.string.player_tap_to_hide_overlays_subtitle),
                                                icon = Icons.Rounded.TouchApp,
                                                checked = livePlayerUi.tapToHideLandscapeOverlays,
                                                onCheckedChange = { hideOverlays ->
                                                    applyPlayerUiChange(
                                                        livePlayerUi.copy(tapToHideLandscapeOverlays = hideOverlays)
                                                    )
                                                },
                                                testTag = "player_ui_tap_to_hide_overlays_toggle"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        AnimatedVisibility(
            visible = showGestureTutorial,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            PlaybackGestureTutorialOverlay(
                onFinish = { showGestureTutorial = false },
                onSkip = { showGestureTutorial = false }
            )
        }
    }
}

@Composable
private fun PlayingUiExpandableSectionCard(
    spec: PlayingUiSectionSpec,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "playing_ui_chevron_${spec.index}"
    )

    val sectionTone = remember(spec.index) {
        val tones = listOf(
            BentoTone.SKY_BLUE,
            BentoTone.LAVENDER,
            BentoTone.ICE_CYAN,
            BentoTone.WARM_PEACH,
            BentoTone.MINT_TEAL,
            BentoTone.SOFT_ORCHID,
            BentoTone.SAGE_GREEN,
            BentoTone.SKY_BLUE,
            BentoTone.LAVENDER
        )
        tones[spec.index % tones.size]
    }
    val tonePalette = rememberBentoPalette(sectionTone)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_ui_tab_${spec.index}"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) {
                tonePalette.onContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = if (spec.index % 2 == 0) CircleShape else RoundedCornerShape(14.dp),
                    color = tonePalette.container,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = spec.title,
                            tint = tonePalette.onContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = spec.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (spec.isActiveFeature != null) {
                    val isOn = spec.isActiveFeature
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isOn) {
                            Color(0xFF22C55E).copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isOn) Color(0xFF22C55E)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                    )
                            )
                            Text(
                                text = if (isOn) "On" else "Off",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isOn) Color(0xFF22C55E) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse ${spec.title}" else "Expand ${spec.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(160)),
                exit = shrinkVertically(animationSpec = tween(190)) + fadeOut(animationSpec = tween(140))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    )
                    content()
                }
            }
        }
    }
}

@Composable
private fun LandscapeOnlyNoticeBanner(isBreakTab: Boolean) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.StayCurrentLandscape,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = if (isBreakTab) {
                    "Auto Break runs in Landscape Playing UI only (hidden in Portrait)."
                } else {
                    "Visible in Landscape Playing UI only (hidden in Portrait)."
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StudioSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun StudioIconBadge(icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        modifier = Modifier.size(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SliderMetricHeader(
    label: String,
    valueBadge: String,
    labelTestTag: String? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .let { if (labelTestTag != null) it.testTag(labelTestTag) else it }
        )
        trailingAction?.invoke()
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = valueBadge,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun PlayerOverlayLivePreview(
    playerUi: PlayerUiSettings,
    breakSettings: BreakSettings,
    selectedTab: Int,
    modifier: Modifier = Modifier
) {
    val activeHighlightBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
    val activeHighlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF090A10))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFF241429),
                                Color(0xFF0C0D15),
                                Color(0xFF07080D)
                            )
                        )
                    )
            ) {
                val widthPx = constraints.maxWidth.coerceAtLeast(1)
                val heightPx = constraints.maxHeight.coerceAtLeast(1)
                val nextEdgePx = with(LocalDensity.current) { 10.dp.roundToPx() }

                // Subtle center cinema live indicator
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                    )
                    Text(
                        text = "LIVE • 16:9 LANDSCAPE",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.8.sp,
                        color = Color.White.copy(alpha = 0.28f)
                    )
                }

                // Subtle cinema scrubber silhouette at bottom (slightly clearer on Controls tab)
                val controlsAlpha = if (selectedTab == 4 && playerUi.showOnScreenControls) 0.48f else 0.14f
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .alpha(controlsAlpha),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.28f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.36f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        if (selectedTab == 4) {
                            Text(
                                text = playerUi.resizeMode.label.uppercase(),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Auto Break preview pill when editing Auto Break tab
                if (selectedTab == 5 && breakSettings.enabled) {
                    val breakChipText = when (breakSettings.triggerMode) {
                        BreakTriggerMode.RECURRING_INTERVAL ->
                            "AUTO BREAK • EVERY ${breakSettings.recurringIntervalMinutes}M (${breakSettings.durationSeconds}S)"
                        BreakTriggerMode.VIDEO_PERCENTAGE ->
                            "AUTO BREAK • AT ${breakSettings.positionPercent}% (${breakSettings.durationSeconds}S)"
                        BreakTriggerMode.CUSTOM_TIMESTAMP ->
                            "AUTO BREAK • AT ${formatDuration(breakSettings.customTimestampSeconds * 1000L)}"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, activeHighlightBorder),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 26.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = breakChipText,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Permanent Now Playing Preview
                if (playerUi.nowPlaying.enabled) {
                    val cfg = playerUi.nowPlaying
                    val isFocused = selectedTab == 0
                    val nowHorizontalAlignment = when {
                        cfg.resolvedX < 0.33f -> Alignment.Start
                        cfg.resolvedX > 0.67f -> Alignment.End
                        else -> Alignment.CenterHorizontally
                    }
                    val nowTextAlign = when {
                        cfg.resolvedX < 0.33f -> TextAlign.Start
                        cfg.resolvedX > 0.67f -> TextAlign.End
                        else -> TextAlign.Center
                    }
                    PreviewOverlayPositionedBox(
                        config = cfg,
                        containerWidthPx = widthPx,
                        containerHeightPx = heightPx,
                        edgePaddingPx = 0
                    ) {
                        Column(
                            horizontalAlignment = nowHorizontalAlignment,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                            modifier = Modifier.let {
                                if (isFocused) {
                                    it
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(activeHighlightBg)
                                        .border(1.dp, activeHighlightBorder, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                } else {
                                    it
                                }
                            }
                        ) {
                            Text(
                                text = "NOW",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = (cfg.fontSizeSp * 0.6f).coerceIn(7f, 12f).sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = nowTextAlign,
                                maxLines = 1
                            )
                            Text(
                                text = "Cinema_Sample_4K.mp4",
                                color = Color.White,
                                fontSize = (cfg.fontSizeSp * 0.72f).coerceIn(8f, 15f).sp,
                                textAlign = nowTextAlign
                            )
                        }
                    }
                }

                // Permanent Channel Preview (Custom .png or default App Icon + optional Name)
                if (playerUi.appIcon.enabled) {
                    val cfg = playerUi.appIcon
                    val isFocused = selectedTab == 1
                    val iconSizeDp = (playerUi.channelIconSizeDp * 0.72f).coerceIn(12f, 52f).dp
                    val nameSizeSp = (cfg.fontSizeSp * 0.36f).coerceIn(9f, 16f).sp
                    val customIconFile = remember(playerUi.channelCustomIconPath) {
                        playerUi.channelCustomIconPath?.let { File(it) }?.takeIf { it.exists() }
                    }
                    PreviewOverlayPositionedBox(
                        config = cfg,
                        containerWidthPx = widthPx,
                        containerHeightPx = heightPx,
                        edgePaddingPx = 0
                    ) {
                        ChannelWatermarkLayout(
                            iconPosition = playerUi.channelIconPosition,
                            showName = playerUi.channelShowName,
                            horizontalSpacing = 4.dp,
                            verticalSpacing = 2.dp,
                            modifier = Modifier.let {
                                if (isFocused) {
                                    it
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(activeHighlightBg)
                                        .border(1.dp, activeHighlightBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 5.dp, vertical = 3.dp)
                                } else {
                                    it
                                }
                            },
                            icon = {
                                if (customIconFile != null) {
                                    AsyncImage(
                                        model = customIconFile,
                                        contentDescription = "Channel Icon Preview",
                                        modifier = Modifier.size(iconSizeDp),
                                        contentScale = ContentScale.Fit
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(iconSizeDp * 0.62f)
                                            .clipToBounds(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.faza_logo),
                                            contentDescription = "Channel Icon Preview",
                                            modifier = Modifier
                                                .requiredSize(iconSizeDp)
                                                .offset(x = iconSizeDp * 0.025f, y = -iconSizeDp * 0.04f),
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                }
                            },
                            name = {
                                Text(
                                    text = playerUi.resolvedChannelName,
                                    style = buildChannelNameTextStyle(
                                        playerUi = playerUi,
                                        baseFontSizeSp = nameSizeSp.value
                                    ),
                                    modifier = Modifier.widthIn(max = 110.dp)
                                )
                            }
                        )
                    }
                }

                // Permanent Running Time Preview (Transparent background)
                if (playerUi.runningTime.enabled) {
                    val cfg = playerUi.runningTime
                    val isFocused = selectedTab == 2
                    val samplePreviewText = formatRunningTime(
                        theme = playerUi.runningTimeTheme,
                        currentPositionMs = 600_000L, // 10:00 elapsed
                        durationMs = 1_800_000L       // 30:00 total
                    )
                    PreviewOverlayPositionedBox(
                        config = cfg,
                        containerWidthPx = widthPx,
                        containerHeightPx = heightPx,
                        edgePaddingPx = 0
                    ) {
                        Text(
                            text = samplePreviewText,
                            color = Color.White,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (cfg.fontSizeSp * 0.72f).coerceIn(8f, 14f).sp,
                            maxLines = 1,
                            modifier = Modifier.let {
                                if (isFocused) {
                                    it
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(activeHighlightBg)
                                        .border(1.dp, activeHighlightBorder, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                } else {
                                    it
                                }
                            }
                        )
                    }
                }

                // Next Video Preview
                if (playerUi.nextVideo.enabled) {
                    val cfg = playerUi.nextVideo
                    val isFocused = selectedTab == 3
                    PreviewOverlayPositionedBox(
                        config = cfg,
                        containerWidthPx = widthPx,
                        containerHeightPx = heightPx,
                        edgePaddingPx = nextEdgePx
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.58f))
                                .let {
                                    if (isFocused) {
                                        it.border(1.dp, activeHighlightBorder, RoundedCornerShape(8.dp))
                                    } else {
                                        it
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "NEXT: Episode_02.mkv",
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = (cfg.fontSizeSp * 0.72f).coerceIn(8f, 14f).sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewOverlayPositionedBox(
    config: OverlayElementConfig,
    containerWidthPx: Int,
    containerHeightPx: Int,
    edgePaddingPx: Int = 0,
    content: @Composable () -> Unit
) {
    val boundLeftPx = edgePaddingPx.coerceIn(0, containerWidthPx)
    val boundTopPx = edgePaddingPx.coerceIn(0, containerHeightPx)
    val boundRightPx = (containerWidthPx - edgePaddingPx).coerceAtLeast(boundLeftPx + 1)
    val boundBottomPx = (containerHeightPx - edgePaddingPx).coerceAtLeast(boundTopPx + 1)
    val usableWidthPx = (boundRightPx - boundLeftPx).coerceAtLeast(1)
    val usableHeightPx = (boundBottomPx - boundTopPx).coerceAtLeast(1)

    Layout(
        content = {
            Box(
                modifier = Modifier.graphicsLayer {
                    rotationZ = config.rotationDegrees
                    alpha = config.opacity.coerceIn(0.15f, 1.0f)
                }
            ) {
                content()
            }
        }
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(
            minWidth = 0,
            minHeight = 0,
            maxWidth = usableWidthPx.coerceAtMost(constraints.maxWidth),
            maxHeight = usableHeightPx.coerceAtMost(constraints.maxHeight)
        )
        val placeable = measurables.first().measure(childConstraints)
        val maxX = (boundRightPx - placeable.width).coerceAtLeast(boundLeftPx)
        val maxY = (boundBottomPx - placeable.height).coerceAtLeast(boundTopPx)
        val xPx = (boundLeftPx + (usableWidthPx - placeable.width) * config.resolvedX)
            .roundToInt()
            .coerceIn(boundLeftPx, maxX)
        val yPx = (boundTopPx + (usableHeightPx - placeable.height) * config.resolvedY)
            .roundToInt()
            .coerceIn(boundTopPx, maxY)
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(xPx, yPx)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverlayConfigEditor(
    elementTitle: String,
    elementSubtitle: String,
    icon: ImageVector,
    config: OverlayElementConfig,
    sizeRange: ClosedFloatingPointRange<Float>,
    sizeLabel: String,
    sizeUnit: String = "",
    alwaysShowPositionSliders: Boolean = false,
    testTagPrefix: String = "overlay",
    onConfigChange: (OverlayElementConfig) -> Unit
) {
    val currentX = config.resolvedX.coerceIn(0f, 1f)
    val currentY = config.resolvedY.coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(bottom = 16.dp)) {
            SettingsToggleRow(
                title = elementTitle,
                subtitle = elementSubtitle,
                icon = icon,
                checked = config.enabled,
                onCheckedChange = { onConfigChange(config.copy(enabled = it)) }
            )

            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .alpha(if (config.enabled) 1f else 0.45f)
            ) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                StudioSectionLabel("SCREEN ANCHOR")
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OverlayAnchor.entries.forEach { anchor ->
                        val isSelected = config.anchor == anchor
                        FilterChip(
                            selected = isSelected,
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
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            label = {
                                Text(
                                    text = anchor.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (alwaysShowPositionSliders || config.anchor == OverlayAnchor.CUSTOM) {
                    Spacer(modifier = Modifier.height(14.dp))
                    StudioSectionLabel("COORDINATES")
                    Spacer(modifier = Modifier.height(8.dp))
                    SliderMetricHeader(
                        label = "Horizontal Position (X)",
                        valueBadge = "${(currentX * 100).roundToInt()}%",
                        labelTestTag = "${testTagPrefix}_pos_x_label"
                    )
                    FazaSlider(
                        value = currentX,
                        enabled = config.enabled,
                        onValueChange = { newX ->
                            val clampedX = newX.coerceIn(0f, 1f)
                            onConfigChange(
                                config.copy(
                                    anchor = OverlayAnchor.CUSTOM,
                                    customXPercent = clampedX,
                                    customYPercent = currentY
                                )
                            )
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagPrefix}_pos_x_slider")
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    SliderMetricHeader(
                        label = "Vertical Position (Y)",
                        valueBadge = "${(currentY * 100).roundToInt()}%",
                        labelTestTag = "${testTagPrefix}_pos_y_label"
                    )
                    FazaSlider(
                        value = currentY,
                        enabled = config.enabled,
                        onValueChange = { newY ->
                            val clampedY = newY.coerceIn(0f, 1f)
                            onConfigChange(
                                config.copy(
                                    anchor = OverlayAnchor.CUSTOM,
                                    customXPercent = currentX,
                                    customYPercent = clampedY
                                )
                            )
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagPrefix}_pos_y_slider")
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                StudioSectionLabel("APPEARANCE")
                Spacer(modifier = Modifier.height(8.dp))

                SliderMetricHeader(
                    label = "Rotation Angle",
                    valueBadge = "${config.rotationDegrees.roundToInt()}°",
                    trailingAction = if (config.rotationDegrees != 0f) {
                        {
                            Surface(
                                onClick = { onConfigChange(config.copy(rotationDegrees = 0f)) },
                                enabled = config.enabled,
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = "Reset 0°",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    } else {
                        null
                    }
                )
                FazaSlider(
                    value = config.rotationDegrees,
                    enabled = config.enabled,
                    onValueChange = { onConfigChange(config.copy(rotationDegrees = it)) },
                    valueRange = -180f..180f,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))
                val formattedSize = if (sizeUnit.isNotEmpty()) {
                    "${config.fontSizeSp.roundToInt()} $sizeUnit"
                } else {
                    "${config.fontSizeSp.roundToInt()}"
                }
                SliderMetricHeader(
                    label = sizeLabel,
                    valueBadge = formattedSize
                )
                FazaSlider(
                    value = config.fontSizeSp.coerceIn(sizeRange.start, sizeRange.endInclusive),
                    enabled = config.enabled,
                    onValueChange = { onConfigChange(config.copy(fontSizeSp = it)) },
                    valueRange = sizeRange,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))
                SliderMetricHeader(
                    label = "Opacity",
                    valueBadge = "${(config.opacity * 100).roundToInt()}%"
                )
                FazaSlider(
                    value = config.opacity,
                    enabled = config.enabled,
                    onValueChange = { onConfigChange(config.copy(opacity = it)) },
                    valueRange = 0.2f..1.0f,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreakSettingsEditor(
    breakSettings: BreakSettings,
    onUpdate: (BreakSettings) -> Unit
) {
    val context = LocalContext.current
    var hasNotifPermission by remember {
        mutableStateOf(BreakTimerNotificationManager.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || BreakTimerNotificationManager.hasNotificationPermission(context)
        if (hasNotifPermission) {
            onUpdate(breakSettings.copy(notificationsEnabled = true))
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

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(bottom = 16.dp)) {
            SettingsToggleRow(
                title = stringResource(R.string.break_settings_enable_title),
                subtitle = stringResource(R.string.break_settings_enable_subtitle),
                icon = Icons.Rounded.Timer,
                checked = breakSettings.enabled,
                onCheckedChange = { enabled ->
                    onUpdate(breakSettings.copy(enabled = enabled))
                    if (enabled && breakSettings.notificationsEnabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                testTag = "break_enable_toggle"
            )

            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .alpha(if (breakSettings.enabled) 1f else 0.45f)
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Live Schedule Summary Callout
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        StudioIconBadge(icon = Icons.Rounded.Timer)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    !breakSettings.enabled -> "Automatic Break Timer Off"
                                    breakSettings.triggerMode == BreakTriggerMode.RECURRING_INTERVAL ->
                                        "Every ${breakSettings.recurringIntervalMinutes} min • ${breakSettings.durationSeconds}s pause"
                                    else -> "1-Hour Video Preview (01:00:00)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            val summaryBody = when {
                                !breakSettings.enabled -> "Automatic break timer is currently turned off."
                                breakSettings.triggerMode == BreakTriggerMode.RECURRING_INTERVAL -> {
                                    val resumeDesc = if (breakSettings.autoResumeAfterBreak) {
                                        "for ${breakSettings.durationSeconds}s then resumes automatically"
                                    } else {
                                        "until you tap Resume"
                                    }
                                    val notifDesc = if (breakSettings.notificationsEnabled) {
                                        "with a recurring Android notification (Resume & Snooze +5m)"
                                    } else {
                                        "with the in-app break screen"
                                    }
                                    val scopeDesc = if (breakSettings.applyToMusicPlayback) {
                                        "Applies to both Video & Local Music playback."
                                    } else {
                                        "Applies to Video playback."
                                    }
                                    "Pauses playback every ${breakSettings.recurringIntervalMinutes} min $resumeDesc $notifDesc, and repeats automatically. $scopeDesc"
                                }
                                else -> {
                                    val sampleBreakMs = breakSettings.computeBreakTriggerMs(3_600_000L)
                                    if (sampleBreakMs != null) {
                                        val ts = formatDuration(sampleBreakMs, alwaysShowHours = true)
                                        "Break triggers once at $ts for ${breakSettings.durationSeconds} seconds (countdown ${breakSettings.durationSeconds} → 1), then resumes at $ts."
                                    } else {
                                        "Automatic break is currently turned off."
                                    }
                                }
                            }
                            Text(
                                text = summaryBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                StudioSectionLabel("BREAK TRIGGER MODE")
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BreakTriggerMode.entries.forEach { mode ->
                        FilterChip(
                            selected = breakSettings.triggerMode == mode,
                            enabled = breakSettings.enabled,
                            onClick = {
                                onUpdate(
                                    breakSettings.copy(
                                        triggerMode = mode,
                                        useCustomTimestamp = mode == BreakTriggerMode.CUSTOM_TIMESTAMP
                                    )
                                )
                            },
                            label = {
                                Text(
                                    text = mode.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("break_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (breakSettings.triggerMode) {
                    BreakTriggerMode.RECURRING_INTERVAL -> {
                        SliderMetricHeader(
                            label = "Pause Playback Every",
                            valueBadge = "${breakSettings.recurringIntervalMinutes} min"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            intervalPresets.forEach { minutes ->
                                FilterChip(
                                    selected = breakSettings.recurringIntervalMinutes == minutes,
                                    enabled = breakSettings.enabled,
                                    onClick = {
                                        onUpdate(breakSettings.copy(recurringIntervalMinutes = minutes))
                                    },
                                    label = {
                                        Text(
                                            text = "${minutes}m",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("break_interval_preset_${minutes}m")
                                )
                            }
                        }
                        FazaSlider(
                            value = breakSettings.recurringIntervalMinutes.toFloat().coerceIn(1f, 120f),
                            enabled = breakSettings.enabled,
                            onValueChange = {
                                onUpdate(breakSettings.copy(recurringIntervalMinutes = it.roundToInt().coerceIn(1, 120)))
                            },
                            valueRange = 1f..120f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("break_interval_slider")
                        )
                    }

                    BreakTriggerMode.VIDEO_PERCENTAGE -> {
                        SliderMetricHeader(
                            label = "Break Position in Video",
                            valueBadge = "${breakSettings.positionPercent}%"
                        )
                        FazaSlider(
                            value = breakSettings.positionPercent.toFloat(),
                            enabled = breakSettings.enabled,
                            onValueChange = { onUpdate(breakSettings.copy(positionPercent = it.roundToInt())) },
                            valueRange = 10f..90f,
                            steps = 15,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    BreakTriggerMode.CUSTOM_TIMESTAMP -> {
                        val customMinutes = breakSettings.customTimestampSeconds / 60
                        val customSecs = breakSettings.customTimestampSeconds % 60
                        SliderMetricHeader(
                            label = "Custom Break Timestamp",
                            valueBadge = "${formatDuration(breakSettings.customTimestampSeconds * 1000L)} (${customMinutes}m ${customSecs}s)"
                        )
                        FazaSlider(
                            value = breakSettings.customTimestampSeconds.toFloat().coerceIn(15f, 5400f),
                            enabled = breakSettings.enabled,
                            onValueChange = { onUpdate(breakSettings.copy(customTimestampSeconds = it.roundToInt())) },
                            valueRange = 15f..5400f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                SliderMetricHeader(
                    label = "Break Pause Duration",
                    valueBadge = "${breakSettings.durationSeconds}s"
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pauseDurationPresets.forEach { secs ->
                        FilterChip(
                            selected = breakSettings.durationSeconds == secs,
                            enabled = breakSettings.enabled,
                            onClick = { onUpdate(breakSettings.copy(durationSeconds = secs)) },
                            label = {
                                Text(
                                    text = "${secs}s",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                FazaSlider(
                    value = breakSettings.durationSeconds.toFloat().coerceIn(5f, 120f),
                    enabled = breakSettings.enabled,
                    onValueChange = { onUpdate(breakSettings.copy(durationSeconds = it.roundToInt())) },
                    valueRange = 5f..120f,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.height(10.dp))
                StudioSectionLabel("NOTIFICATIONS & BEHAVIOR")
            }

            // Notification & Behavior Toggles
            Column(modifier = Modifier.alpha(if (breakSettings.enabled) 1f else 0.45f)) {
                SettingsToggleRow(
                    title = stringResource(R.string.break_settings_notif_title),
                    subtitle = stringResource(R.string.break_settings_notif_subtitle),
                    icon = Icons.Rounded.NotificationsActive,
                    checked = breakSettings.notificationsEnabled,
                    onCheckedChange = { enabled ->
                        if (!breakSettings.enabled) return@SettingsToggleRow
                        onUpdate(breakSettings.copy(notificationsEnabled = enabled))
                        if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    testTag = "break_notifications_toggle"
                )

                // Notification Permission & Live Test Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            enabled = breakSettings.enabled,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("break_allow_notifications_button")
                        ) {
                            Text(
                                text = stringResource(R.string.break_settings_allow_notifications),
                                maxLines = 2,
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
                                    Toast.makeText(
                                        context,
                                        "Test break notification sent!",
                                        Toast.LENGTH_SHORT
                                    ).show()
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
                            shape = RoundedCornerShape(14.dp),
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
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                SettingsToggleRow(
                    title = stringResource(R.string.break_settings_auto_resume_title),
                    subtitle = stringResource(R.string.break_settings_auto_resume_subtitle),
                    icon = Icons.Rounded.PlayCircleOutline,
                    checked = breakSettings.autoResumeAfterBreak,
                    onCheckedChange = { enabled ->
                        if (!breakSettings.enabled) return@SettingsToggleRow
                        onUpdate(breakSettings.copy(autoResumeAfterBreak = enabled))
                    },
                    testTag = "break_auto_resume_toggle"
                )

                if (breakSettings.triggerMode == BreakTriggerMode.RECURRING_INTERVAL) {
                    SettingsToggleRow(
                        title = stringResource(R.string.break_settings_music_title),
                        subtitle = stringResource(R.string.break_settings_music_subtitle),
                        icon = Icons.Rounded.LibraryMusic,
                        checked = breakSettings.applyToMusicPlayback,
                        onCheckedChange = { enabled ->
                            if (!breakSettings.enabled) return@SettingsToggleRow
                            onUpdate(breakSettings.copy(applyToMusicPlayback = enabled))
                        },
                        testTag = "break_apply_music_toggle"
                    )
                }
            }
        }
    }
}
