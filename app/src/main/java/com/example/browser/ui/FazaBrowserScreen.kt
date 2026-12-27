package com.example.browser.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveModerator
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.browser.engine.BrowserAdBlockEngine
import com.example.browser.engine.BrowserUrlHelper
import com.example.browser.model.BrowserOverlayScreen
import com.example.browser.model.DownloadStatus
import com.example.browser.viewmodel.BrowserViewModel

@Composable
fun FazaBrowserScreen(
    viewModel: BrowserViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeTab = uiState.activeTab

    var omnibarText by remember(activeTab.id, activeTab.url, activeTab.isHome) {
        mutableStateOf(if (activeTab.isHome) "" else activeTab.url)
    }
    var menuExpanded by remember { mutableStateOf(false) }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    var showSiteAdBlockDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.confirmPendingDownload()
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler {
        if (!viewModel.goBack()) {
            onBack()
        }
    }

    val activeDownloadsCount = remember(uiState.downloads) {
        uiState.downloads.count {
            it.status == DownloadStatus.DOWNLOADING ||
                it.status == DownloadStatus.QUEUED ||
                it.status == DownloadStatus.PAUSED
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("faza_browser_screen")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Omnibar & Browser Header
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("browser_exit_to_work")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.browser_back_to_work_cd)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    0.5.dp,
                                    MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (activeTab.isSecureHttps && !activeTab.isHome) {
                                            Icons.Rounded.Lock
                                        } else {
                                            Icons.Rounded.Public
                                        },
                                        contentDescription = null,
                                        tint = if (activeTab.isSecureHttps && !activeTab.isHome) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )

                                    Box(modifier = Modifier.weight(1f)) {
                                        if (omnibarText.isEmpty()) {
                                            Text(
                                                text = stringResource(
                                                    R.string.browser_search_hint_with_engine,
                                                    uiState.settings.searchEngine.displayName
                                                ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = omnibarText,
                                            onValueChange = { omnibarText = it },
                                            singleLine = true,
                                            textStyle = LocalTextStyle.current.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = MaterialTheme.typography.bodyMedium.fontSize
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                            keyboardActions = KeyboardActions(
                                                onGo = {
                                                    focusManager.clearFocus()
                                                    viewModel.submitInputOrUrl(omnibarText)
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("browser_omnibar_input")
                                        )
                                    }

                                    if (!activeTab.isHome) {
                                        val isProtectionActive = uiState.settings.adBlockEnabled && !uiState.isCurrentSiteWhitelisted
                                        Surface(
                                            onClick = { showSiteAdBlockDialog = true },
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isProtectionActive) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("browser_adblock_badge")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = when {
                                                        !uiState.settings.adBlockEnabled -> Icons.Rounded.Shield
                                                        uiState.isCurrentSiteWhitelisted -> Icons.Rounded.RemoveModerator
                                                        else -> Icons.Rounded.GppGood
                                                    },
                                                    contentDescription = stringResource(
                                                        R.string.browser_adblock_badge_cd,
                                                        activeTab.blockedAdsOnPage
                                                    ),
                                                    tint = if (isProtectionActive) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                if (isProtectionActive && activeTab.blockedAdsOnPage > 0) {
                                                    Text(
                                                        text = "${activeTab.blockedAdsOnPage}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (activeTab.isDesktopMode) {
                                        Icon(
                                            imageVector = Icons.Rounded.DesktopWindows,
                                            contentDescription = stringResource(R.string.browser_menu_desktop_site),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            if (!activeTab.isHome) {
                                IconButton(
                                    onClick = { viewModel.refreshOrStop() },
                                    modifier = Modifier.testTag("browser_refresh_stop_btn")
                                ) {
                                    Icon(
                                        imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                        contentDescription = stringResource(
                                            if (activeTab.isLoading) R.string.browser_action_stop else R.string.browser_action_refresh
                                        )
                                    )
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.testTag("browser_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.browser_menu_cd)
                                    )
                                }

                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.browser_menu_new_tab)) },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.openNewTab()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.browser_menu_bookmarks)) },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.openOverlay(BrowserOverlayScreen.BOOKMARKS)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.browser_menu_history)) },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.openOverlay(BrowserOverlayScreen.HISTORY)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.browser_menu_downloads)) },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.openOverlay(BrowserOverlayScreen.DOWNLOADS)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            val suffix = if (activeTab.isDesktopMode) " ✓" else ""
                                            Text("${stringResource(R.string.browser_menu_desktop_site)}$suffix")
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.toggleDesktopModeForActiveTab()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.browser_menu_find_in_page)) },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.openFindInPage()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.browser_menu_share_page)) },
                                        enabled = !activeTab.isHome && BrowserUrlHelper.isSafeWebViewUrl(activeTab.url),
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.buildShareCurrentPageIntent()?.let { intent ->
                                                runCatching { context.startActivity(intent) }
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            val suffix = if (uiState.settings.adBlockEnabled) " ✓" else ""
                                            Text("${stringResource(R.string.browser_adblock_menu_toggle)}$suffix")
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.setAdBlockEnabled(!uiState.settings.adBlockEnabled)
                                        },
                                        modifier = Modifier.testTag("browser_menu_ad_block_toggle")
                                    )
                                    if (!activeTab.isHome) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    stringResource(
                                                        if (uiState.isCurrentSiteWhitelisted) {
                                                            R.string.browser_adblock_menu_enable_site
                                                        } else {
                                                            R.string.browser_adblock_menu_disable_site
                                                        }
                                                    )
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                viewModel.toggleWhitelistCurrentSite()
                                            },
                                            modifier = Modifier.testTag("browser_menu_site_whitelist_toggle")
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.browser_menu_settings)) },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.openOverlay(BrowserOverlayScreen.SETTINGS)
                                        }
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.browser_menu_clear_data),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            showClearDataConfirm = true
                                        }
                                    )
                                }
                            }
                        }

                        if (!activeTab.isHome && activeTab.isLoading) {
                            LinearProgressIndicator(
                                progress = { (activeTab.progress.coerceIn(5, 100)) / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                            )
                        }
                    }
                }

                // Find-in-page strip
                if (uiState.findInPageVisible && !activeTab.isHome) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("browser_find_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = activeTab.findInPageQuery,
                                onValueChange = viewModel::updateFindInPageQuery,
                                singleLine = true,
                                placeholder = { Text(stringResource(R.string.browser_find_hint)) },
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${activeTab.findMatchActiveIndex}/${activeTab.findMatchTotal}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            IconButton(onClick = { viewModel.findNextMatch(false) }) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(R.string.browser_find_prev_cd))
                            }
                            IconButton(onClick = { viewModel.findNextMatch(true) }) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.browser_find_next_cd))
                            }
                            IconButton(onClick = viewModel::closeFindInPage) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.browser_action_close))
                            }
                        }
                    }
                }

                // Main Content Area (WebView kept alive below overlays/home when any tab has loaded content)
                Box(modifier = Modifier.weight(1f)) {
                    if (uiState.tabs.any { !it.isHome }) {
                        BrowserWebViewContainer(
                            tabs = uiState.tabs,
                            activeTabId = activeTab.id,
                            settings = uiState.settings,
                            adBlockSnapshot = uiState.adBlockSnapshot,
                            commands = viewModel.commands,
                            onPageStarted = viewModel::onPageStarted,
                            onProgressChanged = viewModel::onProgressChanged,
                            onTitleReceived = viewModel::onTitleReceived,
                            onPageFinished = viewModel::onPageFinished,
                            onPageError = viewModel::onPageError,
                            onSslCertificateError = viewModel::onSslCertificateError,
                            onDownloadRequested = viewModel::onWebDownloadRequested,
                            onExternalLinkRequested = viewModel::onExternalLinkRequested,
                            onFindMatchesUpdated = viewModel::onFindMatchesUpdated,
                            onBlockedResource = viewModel::recordBlockedResource,
                            onBlockedWebsiteNavigation = viewModel::onBlockedWebsiteNavigation,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    when {
                        activeTab.isHome -> {
                            BrowserHomeView(
                                searchEngine = uiState.settings.searchEngine,
                                recentSites = uiState.recentSites,
                                bookmarkCount = uiState.bookmarks.size,
                                activeDownloadsCount = activeDownloadsCount,
                                onSearchOrOpenUrl = { input ->
                                    focusManager.clearFocus()
                                    viewModel.submitInputOrUrl(input)
                                },
                                onOpenQuickSite = { url -> viewModel.openUrlInActiveTab(url) },
                                onOpenDownloads = { viewModel.openOverlay(BrowserOverlayScreen.DOWNLOADS) },
                                onOpenHistory = { viewModel.openOverlay(BrowserOverlayScreen.HISTORY) },
                                onOpenBookmarks = { viewModel.openOverlay(BrowserOverlayScreen.BOOKMARKS) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        activeTab.sslErrorHost != null -> {
                            BrowserBlockingErrorView(
                                icon = Icons.Rounded.Security,
                                title = stringResource(R.string.browser_ssl_error_title),
                                message = stringResource(
                                    R.string.browser_ssl_error_body,
                                    activeTab.sslErrorHost
                                ),
                                primaryLabel = stringResource(R.string.browser_action_back_safety),
                                onPrimaryClick = viewModel::navigateHome,
                                secondaryLabel = null,
                                onSecondaryClick = null
                            )
                        }
                        activeTab.errorMessage != null -> {
                            BrowserBlockingErrorView(
                                icon = Icons.Rounded.ErrorOutline,
                                title = stringResource(R.string.browser_network_error_title),
                                message = activeTab.errorMessage,
                                primaryLabel = stringResource(R.string.browser_action_retry),
                                onPrimaryClick = viewModel::refreshOrStop,
                                secondaryLabel = stringResource(R.string.browser_home_label),
                                onSecondaryClick = viewModel::navigateHome
                            )
                        }
                    }
                }

                // Bottom Browser Controls
                HorizontalDivider()
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.goBack() },
                            enabled = !activeTab.isHome,
                            modifier = Modifier.testTag("browser_nav_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.browser_back_cd)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.goForward() },
                            enabled = !activeTab.isHome && activeTab.canGoForward,
                            modifier = Modifier.testTag("browser_nav_forward")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = stringResource(R.string.browser_forward_cd)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.navigateHome() },
                            modifier = Modifier.testTag("browser_nav_home")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = stringResource(R.string.browser_home_label)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.toggleBookmarkCurrentPage() },
                            enabled = !activeTab.isHome,
                            modifier = Modifier.testTag("browser_nav_bookmark")
                        ) {
                            Icon(
                                imageVector = if (uiState.isCurrentPageBookmarked) {
                                    Icons.Rounded.Bookmark
                                } else {
                                    Icons.Rounded.BookmarkBorder
                                },
                                contentDescription = stringResource(R.string.browser_toggle_bookmark_cd),
                                tint = if (uiState.isCurrentPageBookmarked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }

                        IconButton(
                            onClick = { viewModel.openOverlay(BrowserOverlayScreen.DOWNLOADS) },
                            modifier = Modifier.testTag("browser_nav_downloads")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.browser_menu_downloads)
                            )
                        }

                        Surface(
                            onClick = { viewModel.openOverlay(BrowserOverlayScreen.TABS) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("browser_nav_tabs")
                        ) {
                            Text(
                                text = "${uiState.tabs.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Overlay Screens
        when (uiState.overlayScreen) {
            BrowserOverlayScreen.DOWNLOADS -> {
                BrowserDownloadsOverlay(
                    downloads = uiState.downloads,
                    downloadFolderLabel = uiState.settings.resolvedDownloadLocationLabel,
                    showDownloadSpeed = uiState.settings.showDownloadSpeed,
                    showRemainingTime = uiState.settings.showRemainingTime,
                    onBack = viewModel::closeOverlay,
                    onPause = viewModel::pauseDownload,
                    onResume = viewModel::resumeDownload,
                    onRetry = viewModel::retryDownload,
                    onCancel = viewModel::cancelDownload,
                    onOpen = { item ->
                        if (item.fileName.endsWith(".apk", ignoreCase = true)) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.browser_apk_saved_notice, item.displayFolder),
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            val intent = viewModel.buildOpenDownloadIntent(item)
                            if (intent != null) {
                                val launched = runCatching {
                                    context.startActivity(intent)
                                    true
                                }.getOrDefault(false)
                                if (!launched) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.browser_no_app_to_open),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    },
                    onShare = { item ->
                        viewModel.buildShareDownloadIntent(item)?.let { intent ->
                            runCatching { context.startActivity(intent) }
                        }
                    },
                    onDelete = viewModel::deleteDownload,
                    onClearFinished = viewModel::clearFinishedDownloads
                )
            }
            BrowserOverlayScreen.BOOKMARKS -> {
                BrowserBookmarksOverlay(
                    bookmarks = uiState.bookmarks,
                    onBack = viewModel::closeOverlay,
                    onOpenUrl = viewModel::openUrlInActiveTab,
                    onDeleteBookmark = viewModel::removeBookmark
                )
            }
            BrowserOverlayScreen.HISTORY -> {
                BrowserHistoryOverlay(
                    history = uiState.history,
                    onBack = viewModel::closeOverlay,
                    onOpenUrl = viewModel::openUrlInActiveTab,
                    onDeleteItem = viewModel::deleteHistoryItem,
                    onClearAll = viewModel::clearHistory
                )
            }
            BrowserOverlayScreen.TABS -> {
                BrowserTabsOverlay(
                    tabs = uiState.tabs,
                    activeTabId = uiState.activeTabId,
                    onBack = viewModel::closeOverlay,
                    onNewTab = { viewModel.openNewTab() },
                    onSelectTab = viewModel::switchTab,
                    onCloseTab = viewModel::closeTab
                )
            }
            BrowserOverlayScreen.SETTINGS -> {
                BrowserSettingsOverlay(
                    settings = uiState.settings,
                    adBlockStats = uiState.adBlockStats,
                    customBlockRuleCount = uiState.adBlockRules.size,
                    onBack = viewModel::closeOverlay,
                    onSelectSearchEngine = viewModel::setSearchEngine,
                    onUpdateHomepage = viewModel::setHomepageSettings,
                    onResetDefaultDownloadFolder = viewModel::resetDefaultDownloadLocation,
                    onSetCustomDownloadFolder = viewModel::setCustomDownloadLocation,
                    onSetJavaScriptEnabled = viewModel::setJavaScriptEnabled,
                    onSetDesktopSiteDefault = viewModel::setDesktopSiteDefault,
                    onSetHttpsFirstEnabled = viewModel::setHttpsFirstEnabled,
                    onSetSafeBrowsingEnabled = viewModel::setSafeBrowsingEnabled,
                    onSetAdBlockEnabled = viewModel::setAdBlockEnabled,
                    onOpenCustomBlock = { viewModel.openOverlay(BrowserOverlayScreen.CUSTOM_BLOCK) },
                    onResetAdBlockStats = viewModel::resetAdBlockStats,
                    onClearHistory = viewModel::clearHistory,
                    onClearCacheAndCookies = viewModel::clearCacheAndCookies,
                    onClearAllData = viewModel::clearAllBrowsingData,
                    onSetDownloadAccelerationMode = viewModel::setDownloadAccelerationMode,
                    onSetParallelDownloadsEnabled = viewModel::setParallelDownloadsEnabled,
                    onSetMaxSimultaneousDownloads = viewModel::setMaxSimultaneousDownloads,
                    onSetWifiOnlyDownloads = viewModel::setWifiOnlyDownloads,
                    onSetShowDownloadSpeed = viewModel::setShowDownloadSpeed,
                    onSetShowRemainingTime = viewModel::setShowRemainingTime
                )
            }
            BrowserOverlayScreen.CUSTOM_BLOCK -> {
                BrowserCustomBlockOverlay(
                    rules = uiState.adBlockRules,
                    onBack = { viewModel.openOverlay(BrowserOverlayScreen.SETTINGS) },
                    onSaveRule = viewModel::saveCustomBlockRule,
                    onToggleRule = viewModel::toggleCustomBlockRule,
                    onDeleteRule = viewModel::deleteCustomBlockRule
                )
            }
            BrowserOverlayScreen.NONE -> Unit
        }
    }

    if (showSiteAdBlockDialog) {
        BrowserSiteAdBlockDialog(
            siteHost = BrowserAdBlockEngine.extractHost(activeTab.url),
            blockedOnPage = activeTab.blockedAdsOnPage,
            adBlockEnabled = uiState.settings.adBlockEnabled,
            isSiteWhitelisted = uiState.isCurrentSiteWhitelisted,
            onDismiss = { showSiteAdBlockDialog = false },
            onToggleGlobalAdBlock = viewModel::setAdBlockEnabled,
            onToggleWhitelistCurrentSite = viewModel::toggleWhitelistCurrentSite,
            onOpenCustomBlock = {
                showSiteAdBlockDialog = false
                viewModel.openOverlay(BrowserOverlayScreen.CUSTOM_BLOCK)
            }
        )
    }

    // Pending Download Confirmation & Safety Warning Dialog
    uiState.pendingDownload?.let { req ->
        AlertDialog(
            onDismissRequest = viewModel::dismissPendingDownload,
            icon = {
                Icon(
                    imageVector = if (req.isPotentiallyUnsafe) Icons.Rounded.Warning else Icons.Rounded.Download,
                    contentDescription = null,
                    tint = if (req.isPotentiallyUnsafe) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            },
            title = {
                Text(
                    text = stringResource(
                        if (req.isPotentiallyUnsafe) {
                            R.string.browser_download_unsafe_title
                        } else {
                            R.string.browser_download_confirm_title
                        }
                    )
                )
            },
            text = {
                val sizeText = if (req.contentLength > 0L) {
                    BrowserUrlHelper.formatBytes(req.contentLength)
                } else {
                    stringResource(R.string.browser_size_unknown)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${req.suggestedFileName} ($sizeText)",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(
                            R.string.browser_downloads_saved_in,
                            uiState.settings.resolvedDownloadLocationLabel
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (req.isPotentiallyUnsafe) {
                        Text(
                            text = stringResource(R.string.browser_download_unsafe_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.confirmPendingDownload()
                        }
                    }
                ) {
                    Text(stringResource(R.string.browser_action_download))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissPendingDownload) {
                    Text(stringResource(R.string.browser_action_cancel))
                }
            }
        )
    }

    // External App Link Confirmation Dialog
    uiState.externalLinkPrompt?.let { ext ->
        AlertDialog(
            onDismissRequest = viewModel::dismissExternalLinkPrompt,
            title = { Text(stringResource(R.string.browser_external_link_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.browser_external_link_body,
                        ext.hostOrScheme,
                        ext.url
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissExternalLinkPrompt()
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ext.url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        val opened = runCatching {
                            context.startActivity(intent)
                            true
                        }.getOrDefault(false)
                        if (!opened) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.browser_no_app_to_open),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(stringResource(R.string.browser_action_open))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissExternalLinkPrompt) {
                    Text(stringResource(R.string.browser_action_cancel))
                }
            }
        )
    }

    // Clear Browsing Data Confirmation Dialog
    if (showClearDataConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDataConfirm = false },
            title = { Text(stringResource(R.string.browser_menu_clear_data)) },
            text = { Text(stringResource(R.string.browser_clear_data_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDataConfirm = false
                        viewModel.clearAllBrowsingData()
                    }
                ) {
                    Text(stringResource(R.string.browser_action_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataConfirm = false }) {
                    Text(stringResource(R.string.browser_action_cancel))
                }
            }
        )
    }
}

@Composable
private fun BrowserBlockingErrorView(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String?,
    onSecondaryClick: (() -> Unit)?
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("browser_error_view")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (secondaryLabel != null && onSecondaryClick != null) {
                    OutlinedButton(onClick = onSecondaryClick) {
                        Text(secondaryLabel)
                    }
                }
                Button(onClick = onPrimaryClick) {
                    Text(primaryLabel)
                }
            }
        }
    }
}
