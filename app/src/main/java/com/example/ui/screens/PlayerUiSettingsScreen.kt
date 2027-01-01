package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BreakSettings
import com.example.data.model.PlayerUiSettings
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.player.PlaybackGestureTutorialOverlay
import com.example.ui.screens.playersettings.PlayerSettingsBreakTab
import com.example.ui.screens.playersettings.PlayerSettingsGesturesTab
import com.example.ui.screens.playersettings.PlayerSettingsOverlaysTab
import com.example.ui.screens.playersettings.PlayerSettingsPlaybackTab

private enum class PlayerSettingsTab(val index: Int, val labelRes: Int) {
    PLAYBACK(0, R.string.player_settings_tab_playback),
    GESTURES(1, R.string.player_settings_tab_gestures),
    OVERLAYS(2, R.string.player_settings_tab_overlays),
    BREAK(3, R.string.player_settings_tab_break)
}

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
    onSetContinueVideoDuringCall: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    // Zero-permission SAF picker restricted to .png images
    val pngPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onSelectChannelIconPng(uri)
        }
    }

    // Smooth local mirror for zero-lag sliders while persisting immediately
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

    // Map legacy initialTabIndex cleanly into the new 4-tab layout
    val initialTab = remember(initialTabIndex) {
        when (initialTabIndex) {
            1, 2, 3 -> PlayerSettingsTab.OVERLAYS
            4 -> PlayerSettingsTab.GESTURES
            5 -> PlayerSettingsTab.BREAK
            else -> PlayerSettingsTab.PLAYBACK
        }
    }
    var activeTabIndex by rememberSaveable { mutableIntStateOf(initialTab.index) }
    var selectedOverlayIndex by rememberSaveable {
        mutableIntStateOf(if (initialTabIndex in 1..3) initialTabIndex else 0)
    }
    var showResetDialog by remember { mutableStateOf(false) }
    var showGestureTutorial by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        ExpressiveAmbientHeaderBackdrop(
            modifier = Modifier.align(Alignment.TopCenter)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .imePadding()
        ) {
            // Minimalist header matching the app's modern design
            FreshSubScreenHeader(
                title = stringResource(R.string.player_settings_title),
                subtitle = stringResource(R.string.player_settings_subtitle),
                onBack = onBack,
                backTestTag = "player_ui_back_button",
                trailingContent = {
                    IconButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("player_ui_reset_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = cs.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                cs.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f)
                            ),
                            shadowElevation = if (isDark) 0.dp else 1.dp,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = stringResource(R.string.player_settings_reset_cd),
                                    tint = cs.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            )

            // Segmented capsule tab bar matching the floating bottom nav language
            PlayerSettingsTabBar(
                activeTabIndex = activeTabIndex,
                onSelectTab = { activeTabIndex = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp)
            )

            // Smooth animated tab content
            AnimatedContent(
                targetState = activeTabIndex,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 10 * direction }) togetherWith
                        (fadeOut(tween(140)) + slideOutHorizontally(tween(180)) { -it / 10 * direction })
                },
                label = "player_settings_tab_content",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { tabIdx ->
                when (tabIdx) {
                    PlayerSettingsTab.PLAYBACK.index -> PlayerSettingsPlaybackTab(
                        playerUi = livePlayerUi,
                        continueVideoPlaying = continueVideoPlaying,
                        continueVideoDuringCall = continueVideoDuringCall,
                        horizontalPadding = metrics.horizontalPadding,
                        onUpdatePlayerUi = applyPlayerUiChange,
                        onSetContinueVideoPlaying = onSetContinueVideoPlaying,
                        onSetContinueVideoDuringCall = onSetContinueVideoDuringCall
                    )

                    PlayerSettingsTab.GESTURES.index -> PlayerSettingsGesturesTab(
                        playerUi = livePlayerUi,
                        horizontalPadding = metrics.horizontalPadding,
                        onUpdatePlayerUi = applyPlayerUiChange,
                        onOpenGestureTutorial = { showGestureTutorial = true }
                    )

                    PlayerSettingsTab.OVERLAYS.index -> PlayerSettingsOverlaysTab(
                        playerUi = livePlayerUi,
                        selectedOverlayIndex = selectedOverlayIndex,
                        horizontalPadding = metrics.horizontalPadding,
                        isCompactHeight = metrics.isCompactHeight,
                        onSelectOverlay = { selectedOverlayIndex = it },
                        onUpdatePlayerUi = applyPlayerUiChange,
                        onPickChannelPng = { pngPickerLauncher.launch(arrayOf("image/png")) },
                        onResetChannelIcon = onResetChannelIcon
                    )

                    else -> PlayerSettingsBreakTab(
                        breakSettings = breakSettings,
                        horizontalPadding = metrics.horizontalPadding,
                        onUpdateBreakSettings = onUpdateBreakSettings
                    )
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

        if (showResetDialog) {
            val resetToastMsg = stringResource(R.string.player_settings_reset_toast)
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
                title = {
                    Text(
                        text = stringResource(R.string.player_settings_reset_dialog_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(text = stringResource(R.string.player_settings_reset_dialog_body))
                },
                dismissButton = {
                    TextButton(onClick = { showResetDialog = false }) {
                        Text(text = stringResource(R.string.player_settings_cancel))
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showResetDialog = false
                            onResetChannelIcon()
                            applyPlayerUiChange(PlayerUiSettings())
                            onUpdateBreakSettings(BreakSettings())
                            onSetContinueVideoDuringCall(false)
                            Toast.makeText(context, resetToastMsg, Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(text = stringResource(R.string.player_settings_reset_confirm))
                    }
                },
                shape = RoundedCornerShape(24.dp)
            )
        }
    }
}

@Composable
private fun PlayerSettingsTabBar(
    activeTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.5f else 0.65f)),
        shadowElevation = if (isDark) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerSettingsTab.entries.forEach { tab ->
                val selected = activeTabIndex == tab.index
                val pillColor by animateColorAsState(
                    targetValue = if (selected) cs.primaryContainer else cs.surfaceContainerLowest.copy(alpha = 0f),
                    animationSpec = tween(180),
                    label = "player_tab_bg_${tab.index}"
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "player_tab_fg_${tab.index}"
                )
                Surface(
                    onClick = { onSelectTab(tab.index) },
                    shape = RoundedCornerShape(999.dp),
                    color = pillColor,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("player_settings_tab_${tab.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
