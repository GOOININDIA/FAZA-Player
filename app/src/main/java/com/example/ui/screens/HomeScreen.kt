package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PlaybackHistoryEntity
import com.example.data.model.VideoFolder
import com.example.data.model.VideoItem
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.AutoFitText
import com.example.ui.components.BentoOrganicShape
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.ExpressiveEmptyStateCard
import com.example.ui.components.ExpressiveIconBadge
import com.example.ui.components.FazaLoadingScanScreen
import com.example.ui.components.FazaLogoBadge
import com.example.ui.components.FazaScanContext
import com.example.ui.components.FazaScanOverlayHost
import com.example.ui.components.FreshCardSurface
import com.example.ui.components.FreshSelectionActionBar
import com.example.ui.components.FreshSelectionTopBar
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.MediaQuickSearchBar
import com.example.ui.components.MeshBentoToolCard
import com.example.ui.components.MeshGradientHeroCard
import com.example.ui.components.MultiSelectMediaHelper
import com.example.ui.components.NewTagBadge
import com.example.ui.components.NewTagPeriodDialog
import com.example.ui.components.PomiPrimaryPillButton
import com.example.ui.components.PomiSecondaryPillButton
import com.example.ui.components.SelectionBarAction
import com.example.ui.components.SelectionCheckBadge
import com.example.ui.components.VideoThumbnail
import com.example.ui.components.extractMediaTitleAndFormat
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.rememberBentoPalette
import com.example.ui.components.formatDuration
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatNewTagPeriodShortLabel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveStatusGreen
import com.example.util.AndroidCompatHelper

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    folders: List<VideoFolder>,
    isScanning: Boolean,
    hasVideoPermission: Boolean,
    onRefreshScan: () -> Unit,
    onAddSafFolder: (Uri) -> Unit,
    onRemoveSafFolder: (String) -> Unit,
    onPlayFolderVideo: (VideoFolder, Int) -> Unit,
    onPlaySelectedVideos: (List<VideoItem>) -> Unit = {},
    onRemoveSafFolders: (Collection<String>) -> Unit = { uris -> uris.forEach(onRemoveSafFolder) },
    onPickSingleVideo: (Uri) -> Unit,
    onOpenPhotos: (() -> Unit)? = null,
    onOpenPrivateVault: (() -> Unit)? = null,
    photoCount: Int = 0,
    hasActiveVideoSession: Boolean = false,
    continueVideoPlaying: Boolean = true,
    onContinuePlaying: () -> Unit = {},
    newTagPeriodDays: Int = 7,
    seenNewVideoKeys: Set<String> = emptySet(),
    seenNewFolderKeys: Set<String> = emptySet(),
    onMarkFolderOpened: (VideoFolder) -> Unit = {},
    onSetNewTagPeriodDays: (Int) -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 110.dp)
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var showNewTagPeriodDialog by remember { mutableStateOf(false) }
    var showManualScanOverlay by remember { mutableStateOf(false) }
    var folderSearchQuery by remember { mutableStateOf("") }

    // Multi-selection state for folders list
    var isFolderSelectionMode by remember { mutableStateOf(false) }
    var selectedFolderIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val selectedFolder = remember(folders, selectedFolderId) {
        folders.firstOrNull { it.id == selectedFolderId }
    }

    LaunchedEffect(folders) {
        val validIds = folders.map { it.id }.toSet()
        val pruned = selectedFolderIds.intersect(validIds)
        if (pruned != selectedFolderIds) {
            selectedFolderIds = pruned
        }
        if (folders.isEmpty() && isFolderSelectionMode) {
            isFolderSelectionMode = false
        }
    }

    val exitFolderSelection: () -> Unit = {
        isFolderSelectionMode = false
        selectedFolderIds = emptySet()
    }

    val addFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onAddSafFolder(uri)
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickSingleVideo(uri)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        onRefreshScan()
    }

    if (showNewTagPeriodDialog) {
        NewTagPeriodDialog(
            currentDays = newTagPeriodDays,
            onDismiss = { showNewTagPeriodDialog = false },
            onSave = onSetNewTagPeriodDays
        )
    }

    if (selectedFolder != null) {
        BackHandler { selectedFolderId = null }
        FolderVideosScreen(
            folder = selectedFolder,
            newTagPeriodDays = newTagPeriodDays,
            seenNewVideoKeys = seenNewVideoKeys,
            onOpenNewTagPeriod = { showNewTagPeriodDialog = true },
            onBack = { selectedFolderId = null },
            onPlayVideo = { index -> onPlayFolderVideo(selectedFolder, index) },
            onPlaySelectedVideos = onPlaySelectedVideos,
            onRefreshScan = onRefreshScan,
            onRemoveSafFolder = if (selectedFolder.isSafFolder && selectedFolder.safTreeUri != null) {
                {
                    onRemoveSafFolder(selectedFolder.safTreeUri)
                    selectedFolderId = null
                }
            } else null,
            bottomContentPadding = bottomContentPadding
        )
        return
    }

    BackHandler(enabled = isFolderSelectionMode) {
        exitFolderSelection()
    }
    BackHandler(enabled = !isFolderSelectionMode && folderSearchQuery.isNotBlank()) {
        folderSearchQuery = ""
    }

    val filteredFolders = remember(folders, folderSearchQuery) {
        val q = folderSearchQuery.trim()
        if (q.isEmpty()) {
            folders
        } else {
            folders.filter { folder ->
                folder.name.contains(q, ignoreCase = true) ||
                    folder.videos.any { it.title.contains(q, ignoreCase = true) }
            }
        }
    }

    val selectedFoldersList = remember(folders, selectedFolderIds) {
        folders.filter { it.id in selectedFolderIds }
    }
    val selectedFolderVideos = remember(selectedFoldersList) {
        selectedFoldersList.flatMap { it.videos }
    }
    val selectedSafUris = remember(selectedFoldersList) {
        selectedFoldersList.mapNotNull { if (it.isSafFolder) it.safTreeUri else null }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val contentHorizontalPadding = metrics.horizontalPadding

        ExpressiveAmbientHeaderBackdrop(
            modifier = Modifier.align(Alignment.TopCenter)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .statusBarsPadding()
                .displayCutoutPadding()
        ) {
            if (isFolderSelectionMode) {
                FreshSelectionTopBar(
                    selectedCount = selectedFolderIds.size,
                    totalCount = folders.size,
                    allSelected = folders.isNotEmpty() && selectedFolderIds.size == folders.size,
                    onClearSelection = exitFolderSelection,
                    onToggleSelectAll = {
                        selectedFolderIds = if (selectedFolderIds.size == folders.size) {
                            emptySet()
                        } else {
                            folders.map { it.id }.toSet()
                        }
                    },
                    testTagPrefix = "home_folders",
                    includeStatusBarsPadding = false
                )
            } else {
                // Modern Play Store Top Header: Brand Icon, Name, Library Meta & Circular Rescan Button
                val totalVideos = remember(folders) { folders.sumOf { it.videoCount } }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = contentHorizontalPadding, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        FazaLogoBadge(size = 40.dp, withCardBackdrop = true)
                        if (hasActiveVideoSession) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(1.5.dp)
                                    .clip(CircleShape)
                                    .background(LiveStatusGreen)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        AutoFitText(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            minVisualSizeDp = 11.dp,
                            maxLinesWhenWrapped = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = if (folders.isEmpty()) "Offline Video & Audio Studio" else "${folders.size} folders • $totalVideos videos",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    IconButton(
                        onClick = { runCatching { pickVideoLauncher.launch(arrayOf("video/*")) } },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_pick_video_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.VideoFile,
                                    contentDescription = "Open Video File",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { runCatching { addFolderLauncher.launch(null) } },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_add_folder_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = stringResource(R.string.slide_bar_add_folder_title),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            showManualScanOverlay = true
                            onRefreshScan()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_refresh_scan_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Rescan Device Videos",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

        val totalVideos = remember(folders) { folders.sumOf { it.videoCount } }
        val totalSizeBytes = remember(folders) {
            folders.sumOf { folder -> folder.videos.sumOf { it.sizeBytes } }
        }
        val totalDurationMs = remember(folders) { folders.sumOf { it.totalDurationMs } }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = contentHorizontalPadding,
                end = contentHorizontalPadding,
                top = 4.dp,
                bottom = bottomContentPadding.calculateBottomPadding() +
                    if (!isFolderSelectionMode && (hasActiveVideoSession || continueVideoPlaying)) 60.dp else 4.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Permission nudge banner if MediaStore permission isn't granted
            if (!hasVideoPermission) {
                item(key = "permission_banner") {
                    val bannerPalette = rememberBentoPalette(BentoTone.WARM_PEACH)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = bannerPalette.container,
                        border = BorderStroke(1.dp, bannerPalette.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExpressiveIconBadge(
                                    icon = Icons.Rounded.VideoLibrary,
                                    shape = BentoOrganicShape.CLOUD_CLOVER,
                                    containerColor = bannerPalette.badgeBg,
                                    iconTint = bannerPalette.badgeIcon,
                                    size = 44.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-Scan Device Videos",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = bannerPalette.onContainer
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Grant video access to automatically discover all device folders.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = bannerPalette.subtitle
                                    )
                                }
                                if (!metrics.isNarrowPhone && !metrics.isLargeFont) {
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Button(
                                        onClick = {
                                            permissionLauncher.launch(AndroidCompatHelper.requiredVideoPermissions())
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = bannerPalette.pillBg,
                                            contentColor = bannerPalette.pillText
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("home_grant_access_button")
                                    ) {
                                        AutoFitText(text = "Grant", minVisualSizeDp = 8.dp)
                                    }
                                }
                            }
                            if (metrics.isNarrowPhone || metrics.isLargeFont) {
                                Button(
                                    onClick = {
                                        permissionLauncher.launch(AndroidCompatHelper.requiredVideoPermissions())
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = bannerPalette.pillBg,
                                        contentColor = bannerPalette.pillText
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("home_grant_access_button")
                                ) {
                                    AutoFitText(text = "Grant Video Access", minVisualSizeDp = 8.5.dp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }

            if (!isFolderSelectionMode) {
                item(key = "home_mesh_hero") {
                    MeshGradientHeroCard(
                        eyebrow = if (folders.isEmpty()) "Media Library" else "Library Storage",
                        headlineValue = when {
                            totalSizeBytes > 0L -> formatFileSize(totalSizeBytes)
                            totalVideos > 0 -> "$totalVideos Videos"
                            else -> "0 Videos"
                        },
                        subtitle = when {
                            folders.isEmpty() -> "Add folders or pick a local video to begin"
                            totalDurationMs > 0L -> "${folders.size} folders • $totalVideos videos • ${formatDuration(totalDurationMs)}"
                            else -> "${folders.size} folders • $totalVideos videos ready offline"
                        },
                        onClick = if (folders.isEmpty()) {
                            { runCatching { addFolderLauncher.launch(null) } }
                        } else null
                    )
                }

                if (onOpenPhotos != null && onOpenPrivateVault != null && !metrics.isCompactHeight) {
                    item(key = "home_quick_bento_spaces") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MeshBentoToolCard(
                                tone = BentoTone.SKY_BLUE,
                                icon = Icons.Rounded.PhotoLibrary,
                                title = "Photos",
                                subtitle = "$photoCount Photos",
                                bottomPillText = "Gallery",
                                onClick = onOpenPhotos,
                                modifier = Modifier.weight(1f),
                                testTag = "home_quick_photos_card"
                            )
                            MeshBentoToolCard(
                                tone = BentoTone.MINT_TEAL,
                                icon = Icons.Rounded.Lock,
                                title = "Private Vault",
                                subtitle = "PIN Encrypted",
                                bottomPillText = "Open Vault",
                                onClick = onOpenPrivateVault,
                                modifier = Modifier.weight(1f),
                                testTag = "home_quick_vault_card"
                            )
                        }
                    }
                }
            }

            // Clean Section Header Row with right-aligned folder count & select button
            item(key = "folders_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Video Folders",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (folders.size == 1) "1 folder" else "${folders.size} folders",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (folders.isNotEmpty() && !isFolderSelectionMode) {
                            IconButton(
                                onClick = {
                                    isFolderSelectionMode = true
                                    selectedFolderIds = emptySet()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_folders_select_mode_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Checklist,
                                    contentDescription = stringResource(R.string.multi_select_enter_desc),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (folders.isNotEmpty() && !isFolderSelectionMode) {
                item(key = "home_folders_quick_search") {
                    MediaQuickSearchBar(
                        query = folderSearchQuery,
                        onQueryChange = { folderSearchQuery = it },
                        placeholder = stringResource(R.string.folder_search_video_folders_hint),
                        matchCount = filteredFolders.size,
                        totalCount = folders.size,
                        testTag = "home_folders_search_input"
                    )
                }
            }

            if (isScanning && folders.isEmpty()) {
                item(key = "scanning_state") {
                    FazaLoadingScanScreen(
                        scanContext = FazaScanContext.VIDEOS,
                        fullScreen = false,
                        testTag = "home_scanning_state"
                    )
                }
            } else if (folders.isEmpty()) {
                item(key = "empty_videos_state") {
                    EmptyVideosCard(
                        shouldStackSecondary = metrics.isNarrowPhone || metrics.isLargeFont,
                        onAddFolder = { runCatching { addFolderLauncher.launch(null) } },
                        onPickVideo = { runCatching { pickVideoLauncher.launch(arrayOf("video/*")) } },
                        onRescan = onRefreshScan
                    )
                }
            } else if (filteredFolders.isEmpty()) {
                item(key = "empty_folder_search_state") {
                    ExpressiveEmptyStateCard(
                        tone = BentoTone.ICE_CYAN,
                        organicShape = BentoOrganicShape.CLOUD_CLOVER,
                        icon = Icons.Rounded.SearchOff,
                        title = stringResource(R.string.folder_search_no_video_folders_title),
                        description = stringResource(
                            R.string.folder_search_no_video_folders_desc,
                            folderSearchQuery.trim()
                        ),
                        actions = { palette ->
                            Button(
                                onClick = { folderSearchQuery = "" },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.pillBg,
                                    contentColor = palette.pillText
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_folders_clear_search_button")
                            ) {
                                Text(stringResource(R.string.folder_search_clear_action))
                            }
                        }
                    )
                }
            } else {
                items(
                    items = filteredFolders,
                    key = { it.id },
                    contentType = { "video_folder" }
                ) { folder ->
                    val isSelected = folder.id in selectedFolderIds
                    VideoFolderCard(
                        folder = folder,
                        newTagPeriodDays = newTagPeriodDays,
                        seenNewFolderKeys = seenNewFolderKeys,
                        seenNewVideoKeys = seenNewVideoKeys,
                        compactThumb = metrics.isNarrowPhone || metrics.isLargeFont,
                        selectionMode = isFolderSelectionMode,
                        selected = isSelected,
                        onClick = {
                            if (isFolderSelectionMode) {
                                selectedFolderIds = if (isSelected) {
                                    selectedFolderIds - folder.id
                                } else {
                                    selectedFolderIds + folder.id
                                }
                            } else {
                                onMarkFolderOpened(folder)
                                selectedFolderId = folder.id
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isFolderSelectionMode = true
                            selectedFolderIds = if (isSelected) {
                                selectedFolderIds - folder.id
                            } else {
                                selectedFolderIds + folder.id
                            }
                        }
                    )
                }
            }
        }
        }

        if (!isFolderSelectionMode && (hasActiveVideoSession || continueVideoPlaying)) {
            FloatingContinuePlayingButton(
                isActiveSession = hasActiveVideoSession,
                onClick = onContinuePlaying,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .displayCutoutPadding()
                    .padding(
                        end = 18.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 4.dp
                    )
            )
        }

        val folderActions = buildList {
            add(
                SelectionBarAction(
                    id = "play",
                    label = stringResource(R.string.multi_select_action_play),
                    icon = Icons.Rounded.PlayArrow,
                    enabled = selectedFolderVideos.isNotEmpty(),
                    onClick = {
                        onPlaySelectedVideos(selectedFolderVideos)
                        exitFolderSelection()
                    }
                )
            )
            add(
                SelectionBarAction(
                    id = "share",
                    label = stringResource(R.string.multi_select_action_share),
                    icon = Icons.Rounded.Share,
                    enabled = selectedFolderVideos.isNotEmpty(),
                    onClick = {
                        val uris = selectedFolderVideos.map { Uri.parse(it.uriString) }
                        MultiSelectMediaHelper.shareUris(
                            context = context,
                            uris = uris,
                            mimeType = "video/*",
                            chooserTitle = "Share Videos"
                        )
                        exitFolderSelection()
                    }
                )
            )
            if (selectedSafUris.isNotEmpty()) {
                add(
                    SelectionBarAction(
                        id = "unlink",
                        label = stringResource(R.string.multi_select_action_unlink),
                        icon = Icons.Rounded.LinkOff,
                        isDestructive = true,
                        onClick = {
                            onRemoveSafFolders(selectedSafUris)
                            exitFolderSelection()
                        }
                    )
                )
            }
        }

        FreshSelectionActionBar(
            visible = isFolderSelectionMode,
            actions = folderActions,
            testTagPrefix = "home_folders",
            includeNavigationBarsPadding = false,
            bottomPadding = bottomContentPadding.calculateBottomPadding() + 6.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        FazaScanOverlayHost(
            visible = showManualScanOverlay,
            isScanning = isScanning,
            scanContext = FazaScanContext.VIDEOS,
            onDismiss = { showManualScanOverlay = false },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun VideoFolderCard(
    folder: VideoFolder,
    newTagPeriodDays: Int,
    seenNewFolderKeys: Set<String>,
    seenNewVideoKeys: Set<String>,
    compactThumb: Boolean = false,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val showNewTag = remember(folder, newTagPeriodDays, seenNewFolderKeys, seenNewVideoKeys) {
        folder.shouldShowNewTag(
            periodDays = newTagPeriodDays,
            seenFolderKeys = seenNewFolderKeys,
            seenVideoKeys = seenNewVideoKeys
        )
    }
    val newCount = remember(folder, newTagPeriodDays, seenNewVideoKeys) {
        folder.newVideoCount(newTagPeriodDays, seenNewVideoKeys)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "folder_card_press_scale"
    )
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(26.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("video_folder_card_${folder.id}"),
        shape = RoundedCornerShape(26.dp),
        color = if (selected) cs.primaryContainer.copy(alpha = 0.35f) else cs.surfaceContainerLowest,
        shadowElevation = 0.dp,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = if (isDark) 0.72f else 0.70f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(if (compactThumb) 88.dp else 102.dp)
                    .aspectRatio(1.55f)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                VideoThumbnail(
                    uriString = folder.thumbnailUri,
                    contentDescription = folder.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f))
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.64f))
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AutoFitText(
                        text = folder.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        minVisualSizeDp = 9.5.dp,
                        maxLinesWhenWrapped = 2,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    if (showNewTag && newCount > 0) {
                        NewTagBadge(
                            label = if (newCount == 1) {
                                stringResource(R.string.folder_new_tag_badge)
                            } else {
                                "${stringResource(R.string.folder_new_tag_badge)} · $newCount"
                            },
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .testTag("folder_new_badge_${folder.id}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        AutoFitText(
                            text = if (folder.videoCount == 1) "1 video" else "${folder.videoCount} videos",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            minVisualSizeDp = 7.5.dp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (folder.isSafFolder) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            AutoFitText(
                                text = "SAF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                minVisualSizeDp = 7.5.dp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (folder.totalDurationMs > 0L) {
                        AutoFitText(
                            text = formatDuration(folder.totalDurationMs),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            minVisualSizeDp = 7.5.dp,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            if (selectionMode) {
                SelectionCheckBadge(selected = selected)
            } else {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyVideosCard(
    shouldStackSecondary: Boolean = false,
    onAddFolder: () -> Unit,
    onPickVideo: () -> Unit,
    onRescan: () -> Unit
) {
    ExpressiveEmptyStateCard(
        tone = BentoTone.SKY_BLUE,
        organicShape = BentoOrganicShape.SCALLOP_FLOWER,
        icon = Icons.Rounded.VideoLibrary,
        badgeLabel = "Offline Library",
        title = stringResource(R.string.empty_videos_title),
        description = stringResource(R.string.empty_videos_desc)
    ) { _ ->
        PomiPrimaryPillButton(
            text = "Add Video Folder",
            leadingIcon = Icons.Rounded.CreateNewFolder,
            onClick = onAddFolder,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("empty_add_folder_button")
        )
        Spacer(modifier = Modifier.height(10.dp))
        AdaptiveSplitOrStack(
            shouldStack = shouldStackSecondary,
            spacing = 10.dp,
            first = { btnMod ->
                PomiSecondaryPillButton(
                    text = "Pick Video",
                    onClick = onPickVideo,
                    modifier = btnMod.testTag("empty_pick_video_button")
                )
            },
            second = { btnMod ->
                PomiSecondaryPillButton(
                    text = "Rescan",
                    onClick = onRescan,
                    modifier = btnMod.testTag("empty_rescan_button")
                )
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderVideosScreen(
    folder: VideoFolder,
    newTagPeriodDays: Int,
    seenNewVideoKeys: Set<String>,
    onOpenNewTagPeriod: () -> Unit,
    onBack: () -> Unit,
    onPlayVideo: (Int) -> Unit,
    onPlaySelectedVideos: (List<VideoItem>) -> Unit,
    onRefreshScan: () -> Unit,
    onRemoveSafFolder: (() -> Unit)?,
    bottomContentPadding: PaddingValues
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val newCount = remember(folder, newTagPeriodDays, seenNewVideoKeys) {
        folder.newVideoCount(newTagPeriodDays, seenNewVideoKeys)
    }

    var isVideoSelectionMode by remember(folder.id) { mutableStateOf(false) }
    var selectedVideoIds by remember(folder.id) { mutableStateOf<Set<String>>(emptySet()) }
    var videoSearchQuery by remember(folder.id) { mutableStateOf("") }

    val filteredIndexedVideos = remember(folder.videos, videoSearchQuery) {
        val q = videoSearchQuery.trim()
        if (q.isEmpty()) {
            folder.videos.mapIndexed { idx, video -> idx to video }
        } else {
            folder.videos.mapIndexedNotNull { idx, video ->
                if (video.title.contains(q, ignoreCase = true)) idx to video else null
            }
        }
    }

    val exitVideoSelection: () -> Unit = {
        isVideoSelectionMode = false
        selectedVideoIds = emptySet()
    }

    LaunchedEffect(folder.videos) {
        val valid = folder.videos.map { it.id }.toSet()
        val pruned = selectedVideoIds.intersect(valid)
        if (pruned != selectedVideoIds) selectedVideoIds = pruned
        if (folder.videos.isEmpty() && isVideoSelectionMode) isVideoSelectionMode = false
    }

    val mediaDeleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onRefreshScan()
            exitVideoSelection()
        }
    }

    BackHandler(enabled = isVideoSelectionMode) {
        exitVideoSelection()
    }
    BackHandler(enabled = !isVideoSelectionMode && videoSearchQuery.isNotBlank()) {
        videoSearchQuery = ""
    }

    val selectedVideos = remember(folder.videos, selectedVideoIds) {
        folder.videos.filter { it.id in selectedVideoIds }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val contentHorizontalPadding = metrics.horizontalPadding

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .statusBarsPadding()
                .displayCutoutPadding()
        ) {
            if (isVideoSelectionMode) {
                FreshSelectionTopBar(
                    selectedCount = selectedVideoIds.size,
                    totalCount = folder.videos.size,
                    allSelected = folder.videos.isNotEmpty() && selectedVideoIds.size == folder.videos.size,
                    onClearSelection = exitVideoSelection,
                    onToggleSelectAll = {
                        selectedVideoIds = if (selectedVideoIds.size == folder.videos.size) {
                            emptySet()
                        } else {
                            folder.videos.map { it.id }.toSet()
                        }
                    },
                    testTagPrefix = "folder_videos",
                    includeStatusBarsPadding = false
                )
            } else {
                FreshSubScreenHeader(
                    title = folder.name,
                    subtitle = if (newCount > 0) {
                        "${folder.videoCount} videos • $newCount new"
                    } else {
                        "${folder.videoCount} videos"
                    },
                    onBack = onBack,
                    backTestTag = "folder_back_button",
                    trailingContent = {
                        if (folder.videos.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            ) {
                                IconButton(
                                    onClick = {
                                        isVideoSelectionMode = true
                                        selectedVideoIds = emptySet()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("folder_videos_select_mode_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Checklist,
                                        contentDescription = stringResource(R.string.multi_select_enter_desc),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = onOpenNewTagPeriod,
                            shape = RoundedCornerShape(999.dp),
                            color = if (newTagPeriodDays > 0) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            border = BorderStroke(
                                1.dp,
                                if (newTagPeriodDays > 0) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                }
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("folder_new_tag_period_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NewReleases,
                                    contentDescription = stringResource(R.string.folder_new_tag_period_title),
                                    tint = if (newTagPeriodDays > 0) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                AutoFitText(
                                    text = "NEW · ${formatNewTagPeriodShortLabel(newTagPeriodDays)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (newTagPeriodDays > 0) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    minVisualSizeDp = 7.5.dp
                                )
                            }
                        }
                        if (onRemoveSafFolder != null) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            ) {
                                IconButton(
                                    onClick = onRemoveSafFolder,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove SAF folder",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                )
            }

            if (!isVideoSelectionMode && folder.videos.isNotEmpty()) {
                MediaQuickSearchBar(
                    query = videoSearchQuery,
                    onQueryChange = { videoSearchQuery = it },
                    placeholder = stringResource(R.string.folder_search_videos_hint),
                    matchCount = filteredIndexedVideos.size,
                    totalCount = folder.videos.size,
                    testTag = "folder_videos_search_input",
                    modifier = Modifier.padding(horizontal = contentHorizontalPadding, vertical = 6.dp)
                )
            }

            if (folder.videos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentHorizontalPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveEmptyStateCard(
                        tone = BentoTone.ICE_CYAN,
                        organicShape = BentoOrganicShape.CLOUD_CLOVER,
                        icon = Icons.Rounded.VideoLibrary,
                        badgeLabel = folder.name,
                        title = "Empty Folder",
                        description = "No supported video files were found inside this folder yet."
                    )
                }
            } else if (filteredIndexedVideos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentHorizontalPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveEmptyStateCard(
                        tone = BentoTone.ICE_CYAN,
                        organicShape = BentoOrganicShape.CLOUD_CLOVER,
                        icon = Icons.Rounded.SearchOff,
                        badgeLabel = folder.name,
                        title = stringResource(R.string.folder_search_no_videos_title),
                        description = stringResource(
                            R.string.folder_search_no_videos_desc,
                            videoSearchQuery.trim()
                        ),
                        actions = { palette ->
                            Button(
                                onClick = { videoSearchQuery = "" },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.pillBg,
                                    contentColor = palette.pillText
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("folder_videos_clear_search_button")
                            ) {
                                Text(stringResource(R.string.folder_search_clear_action))
                            }
                        }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = contentHorizontalPadding,
                        end = contentHorizontalPadding,
                        top = 4.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + if (isVideoSelectionMode) 76.dp else 4.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = filteredIndexedVideos,
                        key = { (_, v) -> v.id }
                    ) { (originalIndex, video) ->
                        val isSelected = video.id in selectedVideoIds
                        VideoListItemRow(
                            video = video,
                            isNew = remember(video, newTagPeriodDays, seenNewVideoKeys) {
                                video.isTaggedNew(newTagPeriodDays, seenNewVideoKeys)
                            },
                            compactThumb = metrics.isNarrowPhone || metrics.isLargeFont,
                            selectionMode = isVideoSelectionMode,
                            selected = isSelected,
                            onClick = {
                                if (isVideoSelectionMode) {
                                    selectedVideoIds = if (isSelected) {
                                        selectedVideoIds - video.id
                                    } else {
                                        selectedVideoIds + video.id
                                    }
                                } else {
                                    onPlayVideo(originalIndex)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isVideoSelectionMode = true
                                selectedVideoIds = if (isSelected) {
                                    selectedVideoIds - video.id
                                } else {
                                    selectedVideoIds + video.id
                                }
                            }
                        )
                    }
                }
            }
        }

        val videoActions = listOf(
            SelectionBarAction(
                id = "play",
                label = stringResource(R.string.multi_select_action_play),
                icon = Icons.Rounded.PlayArrow,
                enabled = selectedVideos.isNotEmpty(),
                onClick = {
                    onPlaySelectedVideos(selectedVideos)
                    exitVideoSelection()
                }
            ),
            SelectionBarAction(
                id = "share",
                label = stringResource(R.string.multi_select_action_share),
                icon = Icons.Rounded.Share,
                enabled = selectedVideos.isNotEmpty(),
                onClick = {
                    MultiSelectMediaHelper.shareUris(
                        context = context,
                        uris = selectedVideos.map { Uri.parse(it.uriString) },
                        mimeType = "video/*",
                        chooserTitle = "Share Videos"
                    )
                    exitVideoSelection()
                }
            ),
            SelectionBarAction(
                id = "delete",
                label = stringResource(R.string.multi_select_action_delete),
                icon = Icons.Rounded.DeleteOutline,
                isDestructive = true,
                enabled = selectedVideos.isNotEmpty(),
                onClick = {
                    val uris = selectedVideos.map { Uri.parse(it.uriString) }
                    val deleteSender = MultiSelectMediaHelper.createMediaStoreDeleteSender(context, uris)
                    if (deleteSender != null) {
                        runCatching {
                            mediaDeleteLauncher.launch(IntentSenderRequest.Builder(deleteSender).build())
                        }.onFailure {
                            Toast.makeText(
                                context,
                                context.getString(R.string.multi_select_delete_unsupported),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        var deletedSaf = 0
                        uris.forEach { uri ->
                            runCatching {
                                if (DocumentsContract.deleteDocument(context.contentResolver, uri)) {
                                    deletedSaf++
                                }
                            }
                        }
                        if (deletedSaf > 0) {
                            onRefreshScan()
                            exitVideoSelection()
                        } else {
                            Toast.makeText(
                                context,
                                context.getString(R.string.multi_select_delete_unsupported),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            )
        )

        FreshSelectionActionBar(
            visible = isVideoSelectionMode,
            actions = videoActions,
            testTagPrefix = "folder_videos",
            includeNavigationBarsPadding = false,
            bottomPadding = bottomContentPadding.calculateBottomPadding() + 6.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun VideoListItemRow(
    video: VideoItem,
    isNew: Boolean,
    compactThumb: Boolean = false,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val (cleanTitle, formatBadge) = remember(video.displayName, video.mimeType) {
        extractMediaTitleAndFormat(video.displayName, video.mimeType)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "video_row_press_scale"
    )
    val cs = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("video_item_${video.id}"),
        shape = RoundedCornerShape(24.dp),
        color = if (selected) cs.primaryContainer.copy(alpha = 0.35f) else cs.surfaceContainerLowest,
        shadowElevation = 0.dp,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.70f)
        )
    ) {
        Row(
            modifier = Modifier.padding(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(if (compactThumb) 96.dp else 116.dp)
                    .aspectRatio(1.68f)
                    .clip(RoundedCornerShape(13.dp))
            ) {
                VideoThumbnail(
                    uriString = video.uriString,
                    contentDescription = video.displayName,
                    modifier = Modifier.fillMaxSize()
                )
                if (selectionMode) {
                    SelectionCheckBadge(
                        selected = selected,
                        onMediaOverlay = true,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    )
                }
                if (video.durationMs > 0L) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.78f)
                    ) {
                        AutoFitText(
                            text = formatDuration(video.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = Color.White,
                            minVisualSizeDp = 7.dp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AutoFitText(
                    text = cleanTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    minVisualSizeDp = 9.dp,
                    maxLinesWhenWrapped = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isNew) {
                        NewTagBadge(
                            label = stringResource(R.string.folder_new_tag_badge),
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .testTag("video_new_badge_${video.id}")
                        )
                    }
                    if (formatBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            AutoFitText(
                                text = formatBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                minVisualSizeDp = 7.dp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (video.width > 0 && video.height > 0) {
                        val badge = when {
                            video.height >= 2160 -> "4K"
                            video.height >= 1080 -> "1080p"
                            video.height >= 720 -> "720p"
                            else -> "${video.height}p"
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            AutoFitText(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                minVisualSizeDp = 7.dp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    val sizeLabel = formatFileSize(video.sizeBytes)
                    if (sizeLabel.isNotEmpty()) {
                        AutoFitText(
                            text = sizeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            minVisualSizeDp = 7.dp,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingContinuePlayingButton(
    isActiveSession: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "continue_playing_press_scale"
    )

    Box(modifier = modifier.size(56.dp)) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background.copy(alpha = 0.85f)),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(54.dp)
                .align(Alignment.Center)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .testTag("home_continue_playing_fab")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.home_continue_playing_desc),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        if (isActiveSession) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(LiveStatusGreen)
            )
        }
    }
}

