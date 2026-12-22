package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.model.PhotosSettings
import com.example.data.model.PhotosSortOption
import com.example.photos.PhotoAlbum
import com.example.photos.PhotoItem
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.AutoFitText
import com.example.ui.components.FazaImageLoader
import com.example.ui.components.FazaLoadingScanScreen
import com.example.ui.components.FazaScanContext
import com.example.ui.components.FazaScanOverlayHost
import com.example.ui.components.FreshSelectionActionBar
import com.example.ui.components.FreshSelectionTopBar
import com.example.ui.components.MultiSelectMediaHelper
import com.example.ui.components.SelectionBarAction
import com.example.ui.components.SelectionCheckBadge
import com.example.ui.components.TabPopUpContent
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.photos.DuplicatePhotosDialog
import com.example.ui.photos.PhotoCollageDialog
import com.example.ui.photos.PhotosBottomNavBar
import com.example.ui.photos.PhotosFilterSheet
import com.example.ui.photos.PhotosMenuSheet
import com.example.ui.photos.PhotosMoreCollageCard
import com.example.ui.photos.PhotosMoreDefaultSettingsBadge
import com.example.ui.photos.PhotosMoreDuplicateCard
import com.example.ui.photos.PhotosPalette
import com.example.ui.photos.PhotosShortcutRow
import com.example.ui.photos.PhotosTab
import com.example.ui.photos.PhotosTopBar
import com.example.ui.photos.PhotosViewerScreen
import com.example.ui.photos.rememberPhotosPalette
import com.example.ui.theme.OutfitFontFamily
import com.example.util.AndroidCompatHelper
import com.example.util.PhotoAccessLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PreferredAlbumPriority = listOf(
    "image", "images", "camera", "screenshot", "screenshots",
    "downloads", "download", "pictures", "whatsapp", "whatsapp images",
    "custom", "wallpaper", "wallpapers", "internal image", "internal images"
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotosScreen(
    albums: List<PhotoAlbum>,
    isScanning: Boolean,
    hasPhotoPermission: Boolean,
    photoAccessLevel: PhotoAccessLevel,
    photosSettings: PhotosSettings = PhotosSettings(),
    hasAutoRequestedPermission: Boolean = false,
    onMarkAutoRequestedPermission: () -> Unit = {},
    onUpdatePhotosSettings: (PhotosSettings) -> Unit = {},
    onSyncIfNeeded: () -> Unit = {},
    onRefreshScan: () -> Unit,
    onPickPhotos: (List<Uri>) -> Unit,
    onRemovePickedPhoto: (String) -> Unit,
    onRemovePickedPhotos: (Collection<String>) -> Unit = { uris -> uris.forEach(onRemovePickedPhoto) },
    onAddSafFolder: (Uri) -> Unit,
    onRemoveSafFolder: (String) -> Unit,
    onRemoveSafFolders: (Collection<String>) -> Unit = { uris -> uris.forEach(onRemoveSafFolder) },
    onOpenVideos: () -> Unit = {},
    onEditPhoto: (String) -> Unit = {},
    onEditPhotos: (List<String>) -> Unit = { uris -> uris.firstOrNull()?.let(onEditPhoto) },
    onHidePhoto: (PhotoItem) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = rememberPhotosPalette()

    var activeTabName by rememberSaveable {
        mutableStateOf(
            if (photosSettings.defaultAllPhotosTab) PhotosTab.PHOTOS.name else PhotosTab.ALBUMS.name
        )
    }
    val activeTab = remember(activeTabName) {
        PhotosTab.entries.firstOrNull { it.name == activeTabName } ?: PhotosTab.ALBUMS
    }
    var isMasonryLayout by rememberSaveable { mutableStateOf(true) }
    var selectedAlbumId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showCollageDialog by remember { mutableStateOf(false) }
    var showDuplicateDialog by remember { mutableStateOf(false) }
    var showPhotosSettings by rememberSaveable { mutableStateOf(false) }
    var showManualPhotoScanOverlay by remember { mutableStateOf(false) }
    var dismissPartialBanner by rememberSaveable { mutableStateOf(false) }
    var viewerStartIndex by remember { mutableStateOf<Int?>(null) }

    // Multi-selection state
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedPhotoIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedAlbumIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val exitSelectionMode: () -> Unit = {
        isSelectionMode = false
        selectedPhotoIds = emptySet()
        selectedAlbumIds = emptySet()
    }

    LaunchedEffect(activeTab, selectedAlbumId) {
        if (isSelectionMode) exitSelectionMode()
    }

    val photoPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        onRefreshScan()
    }

    val pickMultiplePhotosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) onPickPhotos(uris)
    }

    val addPhotoFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onAddSafFolder(uri)
    }

    val mediaDeleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onRefreshScan()
            exitSelectionMode()
            viewerStartIndex = null
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onSyncIfNeeded()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(photoAccessLevel, hasAutoRequestedPermission) {
        if (photoAccessLevel == PhotoAccessLevel.NONE && !hasAutoRequestedPermission) {
            onMarkAutoRequestedPermission()
            runCatching {
                photoPermissionLauncher.launch(AndroidCompatHelper.requiredPhotoPermissions())
            }
        }
    }

    val sortPhotos: (List<PhotoItem>) -> List<PhotoItem> = remember(photosSettings.sortOption) {
        { list ->
            when (photosSettings.sortOption) {
                PhotosSortOption.NEWEST -> list.sortedByDescending { it.effectiveDateSeconds }
                PhotosSortOption.OLDEST -> list.sortedBy {
                    if (it.effectiveDateSeconds > 0L) it.effectiveDateSeconds else Long.MAX_VALUE
                }
                PhotosSortOption.FOLDER -> list.sortedWith(
                    compareBy<PhotoItem> { it.albumName.lowercase() }
                        .thenByDescending { it.effectiveDateSeconds }
                )
                PhotosSortOption.NAME_ASC -> list.sortedBy { it.displayName.lowercase() }
                PhotosSortOption.SIZE_DESC -> list.sortedByDescending { it.sizeBytes }
            }
        }
    }

    val sortAlbums: (List<PhotoAlbum>) -> List<PhotoAlbum> = remember(photosSettings.sortOption) {
        { list ->
            when (photosSettings.sortOption) {
                PhotosSortOption.NEWEST -> list.sortedWith(
                    compareBy<PhotoAlbum> { album ->
                        val idx = PreferredAlbumPriority.indexOf(album.name.trim().lowercase())
                        if (idx >= 0) idx else PreferredAlbumPriority.size
                    }.thenByDescending { it.latestDateSeconds }
                        .thenBy { it.name.lowercase() }
                )
                PhotosSortOption.OLDEST -> list.sortedWith(
                    compareBy<PhotoAlbum> {
                        if (it.oldestDateSeconds > 0L) it.oldestDateSeconds else Long.MAX_VALUE
                    }.thenBy { it.name.lowercase() }
                )
                PhotosSortOption.FOLDER,
                PhotosSortOption.NAME_ASC -> list.sortedBy { it.name.lowercase() }
                PhotosSortOption.SIZE_DESC -> list.sortedWith(
                    compareByDescending<PhotoAlbum> { it.totalSizeBytes }
                        .thenByDescending { it.photoCount }
                )
            }
        }
    }

    val allPhotos = remember(albums, sortPhotos) {
        sortPhotos(albums.flatMap { it.photos })
    }

    val selectedAlbum = remember(albums, selectedAlbumId) {
        albums.firstOrNull { it.id == selectedAlbumId }
    }

    LaunchedEffect(albums, selectedAlbumId) {
        if (selectedAlbumId != null && albums.none { it.id == selectedAlbumId }) {
            selectedAlbumId = null
        }
    }

    if (showPhotosSettings) {
        PhotosSettingsScreen(
            photosSettings = photosSettings,
            photoAccessLevel = photoAccessLevel,
            folderCount = albums.size,
            photoCount = allPhotos.size,
            onUpdatePhotosSettings = onUpdatePhotosSettings,
            onRequestPhotoPermission = {
                runCatching {
                    photoPermissionLauncher.launch(AndroidCompatHelper.requiredPhotoPermissions())
                }
            },
            onRefreshScan = onRefreshScan,
            onBack = { showPhotosSettings = false }
        )
        return
    }

    val deletePhotosAction: (List<PhotoItem>) -> Unit = { targets ->
        if (targets.isNotEmpty()) {
            val pickedUris = targets.filter { it.isPickedPhoto }.map { it.uriString }
            if (pickedUris.isNotEmpty()) {
                onRemovePickedPhotos(pickedUris)
            }
            val mediaUris = targets
                .filter { !it.isPickedPhoto && it.uriString.startsWith("content://media/") }
                .map { Uri.parse(it.uriString) }
            val safUris = targets
                .filter { !it.isPickedPhoto && !it.uriString.startsWith("content://media/") && it.uriString.startsWith("content://") }
                .map { Uri.parse(it.uriString) }

            if (mediaUris.isNotEmpty()) {
                val sender = MultiSelectMediaHelper.createMediaStoreDeleteSender(context, mediaUris)
                if (sender != null) {
                    runCatching {
                        mediaDeleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
                    }
                } else {
                    Toast.makeText(context, context.getString(R.string.multi_select_delete_unsupported), Toast.LENGTH_SHORT).show()
                }
            } else {
                var deletedSaf = 0
                safUris.forEach { uri ->
                    if (runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }.getOrDefault(false)) {
                        deletedSaf++
                    }
                }
                if (deletedSaf > 0 || pickedUris.isNotEmpty()) {
                    onRefreshScan()
                    exitSelectionMode()
                    viewerStartIndex = null
                } else {
                    Toast.makeText(context, context.getString(R.string.multi_select_delete_unsupported), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    BackHandler {
        when {
            viewerStartIndex != null -> viewerStartIndex = null
            isSelectionMode -> exitSelectionMode()
            selectedAlbum != null -> selectedAlbumId = null
            activeTab != PhotosTab.ALBUMS -> activeTabName = PhotosTab.ALBUMS.name
            else -> onBack()
        }
    }

    val filteredAlbums = remember(albums, searchQuery, sortAlbums) {
        val q = searchQuery.trim().lowercase()
        val matched = if (q.isEmpty()) albums
        else albums.filter { album ->
            album.name.lowercase().contains(q) ||
                album.relativePath.lowercase().contains(q) ||
                album.photos.any { it.displayName.lowercase().contains(q) }
        }
        sortAlbums(matched)
    }

    val displayedPhotos = remember(allPhotos, selectedAlbum, searchQuery, sortPhotos) {
        val base = selectedAlbum?.let { sortPhotos(it.photos) } ?: allPhotos
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter {
            it.displayName.lowercase().contains(q) ||
                it.albumName.lowercase().contains(q) ||
                it.relativePath.lowercase().contains(q)
        }
    }

    val groupedByDate = remember(displayedPhotos) {
        val fmt = SimpleDateFormat("dd MMM, yyyy", Locale.getDefault())
        displayedPhotos.groupBy { photo ->
            if (photo.effectiveDateSeconds > 0L) fmt.format(Date(photo.effectiveDateSeconds * 1000L))
            else "Unknown Date"
        }.entries.map { it.key to it.value }
    }

    val isViewingAlbumsGrid = selectedAlbum == null && activeTab == PhotosTab.ALBUMS
    val selectedPhotosList = remember(displayedPhotos, selectedPhotoIds) {
        displayedPhotos.filter { it.id in selectedPhotoIds }
    }
    val selectedAlbumsList = remember(filteredAlbums, selectedAlbumIds) {
        filteredAlbums.filter { it.id in selectedAlbumIds }
    }

    val activeViewerIndex = viewerStartIndex
    if (activeViewerIndex != null && displayedPhotos.isNotEmpty()) {
        PhotosViewerScreen(
            photos = displayedPhotos,
            initialIndex = activeViewerIndex.coerceIn(0, displayedPhotos.lastIndex),
            autoShowInfoCard = photosSettings.autoShowViewerInfo,
            onRefresh = { onRefreshScan() },
            onEditPhoto = { photo ->
                viewerStartIndex = null
                onEditPhoto(photo.uriString)
            },
            onDeletePhoto = { photo -> deletePhotosAction(listOf(photo)) },
            onHidePhoto = { photo -> onHidePhoto(photo) },
            onClose = { viewerStartIndex = null }
        )
        return
    }

    val openVideosAction: () -> Unit = {
        onOpenVideos()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.backgroundBrush)
            .statusBarsPadding()
            .displayCutoutPadding()
            .imePadding()
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val stackDualActions = metrics.isNarrowPhone || metrics.isLargeFont
        val compactGridCols = metrics.adaptiveGridColumns(minCellWidth = 104.dp, minCols = 3, maxCols = 5)
        val timelineCols = when {
            metrics.isExpandedWidth -> 6
            metrics.isTabletOrFoldable -> 5
            else -> 4
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar or Selection Header
            if (isSelectionMode) {
                val totalCount = if (isViewingAlbumsGrid) filteredAlbums.size else displayedPhotos.size
                val selectedCount = if (isViewingAlbumsGrid) selectedAlbumIds.size else selectedPhotoIds.size
                FreshSelectionTopBar(
                    selectedCount = selectedCount,
                    totalCount = totalCount,
                    allSelected = totalCount > 0 && selectedCount == totalCount,
                    onClearSelection = exitSelectionMode,
                    onToggleSelectAll = {
                        if (isViewingAlbumsGrid) {
                            selectedAlbumIds = if (selectedAlbumIds.size == filteredAlbums.size) emptySet()
                            else filteredAlbums.map { it.id }.toSet()
                        } else {
                            selectedPhotoIds = if (selectedPhotoIds.size == displayedPhotos.size) emptySet()
                            else displayedPhotos.map { it.id }.toSet()
                        }
                    },
                    testTagPrefix = "photos",
                    includeStatusBarsPadding = false
                )
            } else {
                val topTitle = when {
                    selectedAlbum != null -> selectedAlbum.name
                    activeTab == PhotosTab.ALBUMS -> "Albums"
                    else -> "Photos"
                }
                PhotosTopBar(
                    title = topTitle,
                    palette = palette,
                    showLayoutToggle = selectedAlbum == null && activeTab == PhotosTab.ALBUMS,
                    isMasonryLayout = isMasonryLayout,
                    onToggleLayout = { isMasonryLayout = !isMasonryLayout },
                    showFilter = true,
                    onFilterClick = { showFilterSheet = true },
                    showSettings = selectedAlbum == null && activeTab == PhotosTab.MORE,
                    onSettingsClick = { showPhotosSettings = true },
                    isMenuBack = selectedAlbum != null,
                    onMenuClick = {
                        if (selectedAlbum != null) selectedAlbumId = null
                        else showMenuSheet = true
                    }
                )
            }

            // Search Field (expandable from Filter / Menu sheet)
            AnimatedVisibility(visible = showSearchBar) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.photos_search_hint), color = palette.inkSecondary) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.inkSecondary) },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (searchQuery.isNotEmpty()) searchQuery = ""
                            else showSearchBar = false
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close search", tint = palette.inkSecondary)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.card,
                        unfocusedContainerColor = palette.card,
                        focusedBorderColor = palette.navActivePill,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("photos_search_input")
                )
            }

            // System Photo Access Banner (when permission is NONE or PARTIAL)
            val showAccessBanner = selectedAlbum == null && (
                photoAccessLevel == PhotoAccessLevel.NONE ||
                    (photoAccessLevel == PhotoAccessLevel.PARTIAL && !dismissPartialBanner)
                )
            if (showAccessBanner) {
                val isPartial = photoAccessLevel == PhotoAccessLevel.PARTIAL
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.border),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        if (isPartial) R.string.photos_partial_permission_title
                                        else R.string.photos_permission_title
                                    ),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = stringResource(
                                        if (isPartial) R.string.photos_partial_permission_desc
                                        else R.string.photos_permission_desc
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            }
                            if (isPartial) {
                                IconButton(
                                    onClick = { dismissPartialBanner = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("photos_dismiss_partial_banner")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = palette.inkSecondary)
                                }
                            }
                        }
                        AdaptiveSplitOrStack(
                            shouldStack = stackDualActions,
                            spacing = 8.dp,
                            first = { btnMod ->
                                Button(
                                    onClick = {
                                        runCatching {
                                            photoPermissionLauncher.launch(AndroidCompatHelper.requiredPhotoPermissions())
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.navActivePill,
                                        contentColor = palette.navActiveContent
                                    ),
                                    modifier = btnMod
                                        .heightIn(min = 48.dp)
                                        .testTag("photos_grant_access_button")
                                ) {
                                    AutoFitText(
                                        text = stringResource(
                                            if (isPartial) R.string.photos_manage_selected_action
                                            else R.string.photos_grant_action
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        minVisualSizeDp = 8.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            },
                            second = { btnMod ->
                                OutlinedButton(
                                    onClick = { AndroidCompatHelper.openAppSystemSettings(context) },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = btnMod
                                        .heightIn(min = 48.dp)
                                        .testTag("photos_open_system_settings_button")
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    AutoFitText(text = stringResource(R.string.photos_system_settings_action), minVisualSizeDp = 8.dp)
                                }
                            }
                        )
                    }
                }
            }

            // Active Content Area
            val contentKey = selectedAlbum?.id ?: activeTab.name
            TabPopUpContent(
                targetState = contentKey,
                modifier = Modifier.weight(1f),
                label = "photos_redesign_tab"
            ) { _ ->
                when {
                    selectedAlbum != null -> {
                        val albumPhotos = displayedPhotos
                        if (albumPhotos.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "No images in this album yet",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.inkSecondary
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(compactGridCols),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("photos_album_detail_grid")
                            ) {
                                itemsIndexed(albumPhotos, key = { _, p -> p.id }) { idx, photo ->
                                    val isSelected = photo.id in selectedPhotoIds
                                    RoundedGalleryThumb(
                                        photo = photo,
                                        palette = palette,
                                        selectionMode = isSelectionMode,
                                        selected = isSelected,
                                        onClick = {
                                            if (isSelectionMode) {
                                                selectedPhotoIds = if (isSelected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                                            } else {
                                                viewerStartIndex = idx
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isSelectionMode = true
                                            selectedPhotoIds = if (isSelected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                                        }
                                    )
                                }
                            }
                        }
                    }

                    activeTab == PhotosTab.MORE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp)
                                .padding(top = 6.dp, bottom = 116.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            PhotosShortcutRow(
                                palette = palette,
                                onVideoClick = openVideosAction,
                                onCollageClick = { showCollageDialog = true },
                                onDuplicateClick = { showDuplicateDialog = true }
                            )

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = palette.morePanel,
                                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.85f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "More",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = palette.inkPrimary
                                    )
                                    PhotosMoreDefaultSettingsBadge(
                                        palette = palette,
                                        onClick = { showPhotosSettings = true }
                                    )
                                    PhotosMoreDuplicateCard(
                                        palette = palette,
                                        onClick = { showDuplicateDialog = true }
                                    )
                                    PhotosMoreCollageCard(
                                        palette = palette,
                                        onClick = { showCollageDialog = true }
                                    )
                                }
                            }
                        }
                    }

                    isScanning && albums.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            FazaLoadingScanScreen(
                                scanContext = FazaScanContext.PHOTOS,
                                fullScreen = false,
                                testTag = "photos_scanning_state"
                            )
                        }
                    }

                    albums.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 116.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            PhotosShortcutRow(
                                palette = palette,
                                onVideoClick = openVideosAction,
                                onCollageClick = { showCollageDialog = true },
                                onDuplicateClick = { showDuplicateDialog = true }
                            )
                            PhotosEmptyCard(
                                palette = palette,
                                photoAccessLevel = photoAccessLevel,
                                onGrantPermission = {
                                    runCatching {
                                        photoPermissionLauncher.launch(AndroidCompatHelper.requiredPhotoPermissions())
                                    }
                                },
                                onOpenSystemSettings = { AndroidCompatHelper.openAppSystemSettings(context) },
                                onPickPhotos = {
                                    runCatching {
                                        pickMultiplePhotosLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                },
                                onAddFolder = { runCatching { addPhotoFolderLauncher.launch(null) } }
                            )
                        }
                    }

                    activeTab == PhotosTab.PHOTOS -> {
                        // Photos Timeline Screen grouped inside rounded soft-lavender date cards
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 116.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("photos_timeline_list")
                        ) {
                            item(key = "shortcuts") {
                                PhotosShortcutRow(
                                    palette = palette,
                                    onVideoClick = openVideosAction,
                                    onCollageClick = { showCollageDialog = true },
                                    onDuplicateClick = { showDuplicateDialog = true }
                                )
                            }
                            item(key = "section_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "All Albums",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = palette.inkPrimary
                                    )
                                    Text(
                                        text = "See all",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = TextDecoration.Underline
                                        ),
                                        color = palette.accentLink,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { activeTabName = PhotosTab.ALBUMS.name }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            items(groupedByDate, key = { it.first }) { (dateLabel, itemsForDate) ->
                                DateGroupCard(
                                    dateLabel = dateLabel,
                                    photos = itemsForDate,
                                    columns = timelineCols,
                                    palette = palette,
                                    selectionMode = isSelectionMode,
                                    selectedIds = selectedPhotoIds,
                                    onPhotoClick = { photo ->
                                        if (isSelectionMode) {
                                            selectedPhotoIds = if (photo.id in selectedPhotoIds) {
                                                selectedPhotoIds - photo.id
                                            } else {
                                                selectedPhotoIds + photo.id
                                            }
                                        } else {
                                            val globalIdx = displayedPhotos.indexOfFirst { it.id == photo.id }
                                            if (globalIdx >= 0) viewerStartIndex = globalIdx
                                        }
                                    },
                                    onPhotoLongClick = { photo ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        isSelectionMode = true
                                        selectedPhotoIds = if (photo.id in selectedPhotoIds) {
                                            selectedPhotoIds - photo.id
                                        } else {
                                            selectedPhotoIds + photo.id
                                        }
                                    }
                                )
                            }
                        }
                    }

                    else -> {
                        // Albums Home Screen — Screen 1 (2-col Masonry) or Screen 2 (3-col Compact Grid)
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 116.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("photos_folders_grid")
                        ) {
                            item(key = "shortcuts") {
                                PhotosShortcutRow(
                                    palette = palette,
                                    onVideoClick = openVideosAction,
                                    onCollageClick = { showCollageDialog = true },
                                    onDuplicateClick = { showDuplicateDialog = true }
                                )
                            }
                            item(key = "header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "All Albums",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = palette.inkPrimary
                                    )
                                    Text(
                                        text = "See all",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = TextDecoration.Underline
                                        ),
                                        color = palette.accentLink,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { isMasonryLayout = !isMasonryLayout }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                            .testTag("photos_see_all_albums")
                                    )
                                }
                            }

                            if (filteredAlbums.isEmpty()) {
                                item(key = "empty_search") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.photos_no_search_results),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.inkSecondary
                                        )
                                    }
                                }
                            } else if (isMasonryLayout) {
                                // Reference Screen 1 — Staggered 2-column Masonry Albums Layout
                                item(key = "masonry_grid") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        val leftItems = filteredAlbums.filterIndexed { i, _ -> i % 2 == 0 }
                                        val rightItems = filteredAlbums.filterIndexed { i, _ -> i % 2 == 1 }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            leftItems.forEachIndexed { idx, album ->
                                                val ratio = if (idx % 2 == 0) 1.0f else 0.78f
                                                MasonryAlbumCard(
                                                    album = album,
                                                    aspectRatio = ratio,
                                                    palette = palette,
                                                    showPhotoCount = photosSettings.showFolderPhotoCount,
                                                    selectionMode = isSelectionMode,
                                                    selected = album.id in selectedAlbumIds,
                                                    onClick = {
                                                        if (isSelectionMode) {
                                                            selectedAlbumIds = if (album.id in selectedAlbumIds) selectedAlbumIds - album.id else selectedAlbumIds + album.id
                                                        } else {
                                                            selectedAlbumId = album.id
                                                        }
                                                    },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        isSelectionMode = true
                                                        selectedAlbumIds = if (album.id in selectedAlbumIds) selectedAlbumIds - album.id else selectedAlbumIds + album.id
                                                    },
                                                    onRemoveSaf = album.safTreeUri?.takeIf { album.isSafFolder }?.let { uri ->
                                                        { onRemoveSafFolder(uri) }
                                                    }
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            rightItems.forEachIndexed { idx, album ->
                                                val ratio = if (idx % 2 == 0) 0.76f else 1.0f
                                                MasonryAlbumCard(
                                                    album = album,
                                                    aspectRatio = ratio,
                                                    palette = palette,
                                                    showPhotoCount = photosSettings.showFolderPhotoCount,
                                                    selectionMode = isSelectionMode,
                                                    selected = album.id in selectedAlbumIds,
                                                    onClick = {
                                                        if (isSelectionMode) {
                                                            selectedAlbumIds = if (album.id in selectedAlbumIds) selectedAlbumIds - album.id else selectedAlbumIds + album.id
                                                        } else {
                                                            selectedAlbumId = album.id
                                                        }
                                                    },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        isSelectionMode = true
                                                        selectedAlbumIds = if (album.id in selectedAlbumIds) selectedAlbumIds - album.id else selectedAlbumIds + album.id
                                                    },
                                                    onRemoveSaf = album.safTreeUri?.takeIf { album.isSafFolder }?.let { uri ->
                                                        { onRemoveSafFolder(uri) }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Reference Screen 2 — 3-column Compact Rounded Albums Grid
                                val rows = filteredAlbums.chunked(compactGridCols)
                                items(rows.size) { rowIdx ->
                                    val rowAlbums = rows[rowIdx]
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        rowAlbums.forEach { album ->
                                            Box(modifier = Modifier.weight(1f)) {
                                                MasonryAlbumCard(
                                                    album = album,
                                                    aspectRatio = 1f,
                                                    palette = palette,
                                                    showPhotoCount = photosSettings.showFolderPhotoCount,
                                                    compact = true,
                                                    selectionMode = isSelectionMode,
                                                    selected = album.id in selectedAlbumIds,
                                                    onClick = {
                                                        if (isSelectionMode) {
                                                            selectedAlbumIds = if (album.id in selectedAlbumIds) selectedAlbumIds - album.id else selectedAlbumIds + album.id
                                                        } else {
                                                            selectedAlbumId = album.id
                                                        }
                                                    },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        isSelectionMode = true
                                                        selectedAlbumIds = if (album.id in selectedAlbumIds) selectedAlbumIds - album.id else selectedAlbumIds + album.id
                                                    },
                                                    onRemoveSaf = album.safTreeUri?.takeIf { album.isSafFolder }?.let { uri ->
                                                        { onRemoveSafFolder(uri) }
                                                    }
                                                )
                                            }
                                        }
                                        repeat(compactGridCols - rowAlbums.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Floating Pill Navigation (hidden while multi-selecting so action bar takes its place cleanly)
        if (!isSelectionMode) {
            PhotosBottomNavBar(
                selectedTab = activeTab,
                palette = palette,
                onSelectTab = { tab ->
                    selectedAlbumId = null
                    activeTabName = tab.name
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        } else {
            val activeSelectionActions = if (isViewingAlbumsGrid) {
                val safUris = selectedAlbumsList.mapNotNull { it.safTreeUri?.takeIf { _ -> it.isSafFolder } }
                val albumPhotos = selectedAlbumsList.flatMap { it.photos }
                buildList {
                    add(
                        SelectionBarAction(
                            id = "resize",
                            label = stringResource(R.string.multi_select_action_resize),
                            icon = Icons.Rounded.PhotoSizeSelectLarge,
                            enabled = albumPhotos.isNotEmpty(),
                            onClick = {
                                val uris = albumPhotos.map { it.uriString }.distinct().take(50)
                                exitSelectionMode()
                                onEditPhotos(uris)
                            }
                        )
                    )
                    add(
                        SelectionBarAction(
                            id = "share",
                            label = stringResource(R.string.photos_share_desc),
                            icon = Icons.Rounded.Share,
                            enabled = albumPhotos.isNotEmpty(),
                            onClick = {
                                MultiSelectMediaHelper.shareUris(
                                    context = context,
                                    uris = albumPhotos.mapNotNull { runCatching { Uri.parse(it.uriString) }.getOrNull() },
                                    mimeType = "image/*",
                                    chooserTitle = "Share ${selectedAlbumsList.size} album(s)"
                                )
                            }
                        )
                    )
                    if (safUris.isNotEmpty()) {
                        add(
                            SelectionBarAction(
                                id = "remove_saf",
                                label = stringResource(R.string.multi_select_action_remove),
                                icon = Icons.Rounded.LinkOff,
                                isDestructive = true,
                                onClick = {
                                    onRemoveSafFolders(safUris)
                                    exitSelectionMode()
                                }
                            )
                        )
                    }
                    add(
                        SelectionBarAction(
                            id = "delete",
                            label = stringResource(R.string.multi_select_action_delete),
                            icon = Icons.Rounded.DeleteOutline,
                            isDestructive = true,
                            enabled = albumPhotos.isNotEmpty(),
                            onClick = { deletePhotosAction(albumPhotos) }
                        )
                    )
                }
            } else {
                listOf(
                    SelectionBarAction(
                        id = "resize",
                        label = stringResource(R.string.multi_select_action_resize),
                        icon = Icons.Rounded.PhotoSizeSelectLarge,
                        enabled = selectedPhotosList.isNotEmpty(),
                        onClick = {
                            val uris = selectedPhotosList.map { it.uriString }.distinct().take(50)
                            exitSelectionMode()
                            onEditPhotos(uris)
                        }
                    ),
                    SelectionBarAction(
                        id = "share",
                        label = stringResource(R.string.photos_share_desc),
                        icon = Icons.Rounded.Share,
                        enabled = selectedPhotosList.isNotEmpty(),
                        onClick = {
                            MultiSelectMediaHelper.shareUris(
                                context = context,
                                uris = selectedPhotosList.mapNotNull { runCatching { Uri.parse(it.uriString) }.getOrNull() },
                                mimeType = "image/*",
                                chooserTitle = "Share ${selectedPhotosList.size} photo(s)"
                            )
                        }
                    ),
                    SelectionBarAction(
                        id = "delete",
                        label = stringResource(R.string.multi_select_action_delete),
                        icon = Icons.Rounded.DeleteOutline,
                        isDestructive = true,
                        enabled = selectedPhotosList.isNotEmpty(),
                        onClick = { deletePhotosAction(selectedPhotosList) }
                    )
                )
            }
            FreshSelectionActionBar(
                visible = true,
                actions = activeSelectionActions,
                testTagPrefix = "photos",
                includeNavigationBarsPadding = true,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        FazaScanOverlayHost(
            visible = showManualPhotoScanOverlay,
            isScanning = isScanning,
            scanContext = FazaScanContext.PHOTOS,
            onDismiss = { showManualPhotoScanOverlay = false },
            modifier = Modifier.fillMaxSize()
        )
    }

    if (showFilterSheet) {
        PhotosFilterSheet(
            palette = palette,
            currentSort = photosSettings.sortOption,
            isMasonryLayout = isMasonryLayout,
            onSelectSort = { option -> onUpdatePhotosSettings(photosSettings.copy(sortOption = option)) },
            onToggleMasonryLayout = { masonry ->
                isMasonryLayout = masonry
                activeTabName = PhotosTab.ALBUMS.name
                selectedAlbumId = null
            },
            onOpenSearch = { showSearchBar = true },
            onEnterSelection = {
                isSelectionMode = true
                selectedPhotoIds = emptySet()
                selectedAlbumIds = emptySet()
            },
            onDismiss = { showFilterSheet = false }
        )
    }

    if (showMenuSheet) {
        PhotosMenuSheet(
            palette = palette,
            albumCount = albums.size,
            photoCount = allPhotos.size,
            onPickPhotos = {
                runCatching {
                    pickMultiplePhotosLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            },
            onAddFolder = { runCatching { addPhotoFolderLauncher.launch(null) } },
            onRescan = {
                showManualPhotoScanOverlay = true
                onRefreshScan()
            },
            onOpenSearch = { showSearchBar = true },
            onOpenSettings = { showPhotosSettings = true },
            onBackToFaza = onBack,
            onDismiss = { showMenuSheet = false }
        )
    }

    if (showCollageDialog) {
        PhotoCollageDialog(
            photos = allPhotos,
            palette = palette,
            onCollageSaved = { onRefreshScan() },
            onDismiss = { showCollageDialog = false }
        )
    }

    if (showDuplicateDialog) {
        DuplicatePhotosDialog(
            photos = allPhotos,
            palette = palette,
            onDeletePhotos = deletePhotosAction,
            onDismiss = { showDuplicateDialog = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MasonryAlbumCard(
    album: PhotoAlbum,
    aspectRatio: Float,
    palette: PhotosPalette,
    showPhotoCount: Boolean,
    compact: Boolean = false,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRemoveSaf: (() -> Unit)?
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }
    val cornerRadius = if (compact) 16.dp else 20.dp
    val shape = RoundedCornerShape(cornerRadius)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("photo_folder_card_${album.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(shape)
                .background(palette.chipBg)
                .then(
                    if (selected) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    else Modifier
                )
        ) {
            val coverUri = album.coverUri
            if (coverUri != null) {
                val request = remember(context, album.id, coverUri, album.latestDateSeconds, compact) {
                    val px = if (compact) 320 else 520
                    val key = "pfolder_v2_${album.id}_${coverUri.hashCode()}_${album.latestDateSeconds}_$px"
                    ImageRequest.Builder(context)
                        .data(Uri.parse(coverUri))
                        .size(px, px)
                        .precision(Precision.INEXACT)
                        .memoryCacheKey(key)
                        .diskCacheKey(key)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(true)
                        .build()
                }
                AsyncImage(
                    model = request,
                    imageLoader = imageLoader,
                    contentDescription = album.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = palette.inkSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            if (selectionMode) {
                SelectionCheckBadge(
                    selected = selected,
                    onMediaOverlay = true,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                )
            } else if (onRemoveSaf != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .clickable(onClick = onRemoveSaf),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.photos_remove_folder_desc),
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = album.name,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (compact) 12.5.sp else 14.sp
            ),
            color = palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        if (showPhotoCount) {
            Text(
                text = if (album.photoCount == 1) "1 image" else "${album.photoCount} images",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = OutfitFontFamily,
                    fontSize = if (compact) 10.5.sp else 11.5.sp
                ),
                color = palette.inkSecondary,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
private fun DateGroupCard(
    dateLabel: String,
    photos: List<PhotoItem>,
    columns: Int,
    palette: PhotosPalette,
    selectionMode: Boolean,
    selectedIds: Set<String>,
    onPhotoClick: (PhotoItem) -> Unit,
    onPhotoLongClick: (PhotoItem) -> Unit
) {
    val rows = remember(photos, columns) { photos.chunked(columns) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.dateCard,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.85f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.inkPrimary
                )
                rows.forEach { rowPhotos ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPhotos.forEach { photo ->
                            Box(modifier = Modifier.weight(1f)) {
                                RoundedGalleryThumb(
                                    photo = photo,
                                    palette = palette,
                                    selectionMode = selectionMode,
                                    selected = photo.id in selectedIds,
                                    onClick = { onPhotoClick(photo) },
                                    onLongClick = { onPhotoLongClick(photo) }
                                )
                            }
                        }
                        repeat(columns - rowPhotos.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            // Subtle right-edge accent rail matching reference timeline cards
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(palette.accentLink.copy(alpha = 0.22f))
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RoundedGalleryThumb(
    photo: PhotoItem,
    palette: PhotosPalette,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }
    val thumbRequest = remember(context, photo.id, photo.uriString, photo.dateModifiedSeconds) {
        val key = "pthumb_v2_${photo.id}_${photo.dateModifiedSeconds}"
        ImageRequest.Builder(context)
            .data(Uri.parse(photo.uriString))
            .size(300, 300)
            .precision(Precision.INEXACT)
            .memoryCacheKey(key)
            .diskCacheKey(key)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(palette.chipBg)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("photo_tile_${photo.id}")
    ) {
        AsyncImage(
            model = thumbRequest,
            imageLoader = imageLoader,
            contentDescription = photo.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            )
        }
        if (selectionMode) {
            SelectionCheckBadge(
                selected = selected,
                onMediaOverlay = true,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            )
        }
    }
}

@Composable
private fun PhotosEmptyCard(
    palette: PhotosPalette,
    photoAccessLevel: PhotoAccessLevel,
    onGrantPermission: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onPickPhotos: () -> Unit,
    onAddFolder: () -> Unit
) {
    val isFull = photoAccessLevel == PhotoAccessLevel.FULL
    val isPartial = photoAccessLevel == PhotoAccessLevel.PARTIAL
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.morePanel,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(palette.chipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = palette.accentLink,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = stringResource(R.string.photos_empty_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.inkPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = when {
                    isPartial -> stringResource(R.string.photos_partial_permission_desc)
                    !isFull -> stringResource(R.string.photos_permission_desc)
                    else -> stringResource(R.string.photos_empty_desc)
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary,
                textAlign = TextAlign.Center
            )
            if (!isFull) {
                Button(
                    onClick = onGrantPermission,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.navActivePill,
                        contentColor = palette.navActiveContent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("photos_empty_grant_button")
                ) {
                    Text(
                        stringResource(
                            if (isPartial) R.string.photos_manage_selected_action
                            else R.string.photos_grant_all_action
                        )
                    )
                }
                OutlinedButton(
                    onClick = onOpenSystemSettings,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("photos_empty_settings_button")
                ) {
                    Text(stringResource(R.string.photos_system_settings_action))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onPickPhotos,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("photos_empty_pick_button")
                ) {
                    Text(stringResource(R.string.photos_pick_action), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onAddFolder,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("photos_empty_folder_button")
                ) {
                    Text(stringResource(R.string.photos_add_folder_action), maxLines = 1)
                }
            }
        }
    }
}
