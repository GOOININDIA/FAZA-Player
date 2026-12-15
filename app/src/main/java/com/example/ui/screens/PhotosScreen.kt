package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.model.PhotosSettings
import com.example.data.model.PhotosSortOption
import com.example.photos.PhotoAlbum
import com.example.photos.PhotoItem
import com.example.ui.components.FazaImageLoader
import com.example.ui.components.FazaLoadingScanScreen
import com.example.ui.components.FazaScanContext
import com.example.ui.components.FazaScanOverlayHost
import com.example.ui.components.BentoOrganicShape
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveEmptyStateCard
import com.example.ui.components.FreshSelectionActionBar
import com.example.ui.components.FreshSelectionTopBar
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.MultiSelectMediaHelper
import com.example.ui.components.SelectionBarAction
import com.example.ui.components.SelectionCheckBadge
import com.example.ui.components.TabPopUpContent
import com.example.ui.components.formatFileSize
import com.example.ui.components.tabPopScale
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.AndroidCompatHelper
import com.example.util.PhotoAccessLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PhotosBrowseMode {
    FOLDERS,
    ALL_PHOTOS
}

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
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var browseMode by rememberSaveable {
        mutableStateOf(
            if (photosSettings.defaultAllPhotosTab) PhotosBrowseMode.ALL_PHOTOS
            else PhotosBrowseMode.FOLDERS
        )
    }
    var selectedAlbumId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    var showPhotosSettings by rememberSaveable { mutableStateOf(false) }
    var showManualPhotoScanOverlay by remember { mutableStateOf(false) }
    var dismissPartialBanner by rememberSaveable { mutableStateOf(false) }
    var viewerStartIndex by remember { mutableStateOf<Int?>(null) }
    var showResizeScreen by rememberSaveable { mutableStateOf(false) }
    var resizePhotoUriString by rememberSaveable { mutableStateOf<String?>(null) }
    val gridColumns = photosSettings.gridColumns.coerceIn(2, 4)

    // Multi-selection state
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedPhotoIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedAlbumIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val exitSelectionMode: () -> Unit = {
        isSelectionMode = false
        selectedPhotoIds = emptySet()
        selectedAlbumIds = emptySet()
    }

    LaunchedEffect(browseMode, selectedAlbumId) {
        if (isSelectionMode) {
            exitSelectionMode()
        }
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

    val pickPhotoToResizeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            resizePhotoUriString = uri.toString()
            showResizeScreen = true
        }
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
        }
    }

    // Sync permission state or MediaStore changes when returning from System Settings without redundant scans
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onSyncIfNeeded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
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
                    compareByDescending<PhotoAlbum> { it.latestDateSeconds }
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

    if (showResizeScreen) {
        PhotoResizeScreen(
            initialPhotoUri = resizePhotoUriString?.let { runCatching { Uri.parse(it) }.getOrNull() },
            onPhotoSaved = { onRefreshScan() },
            onClose = {
                showResizeScreen = false
                resizePhotoUriString = null
            }
        )
        return
    }

    BackHandler {
        when {
            viewerStartIndex != null -> viewerStartIndex = null
            isSelectionMode -> exitSelectionMode()
            selectedAlbum != null -> selectedAlbumId = null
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

    val isViewingFoldersGrid = selectedAlbum == null && browseMode == PhotosBrowseMode.FOLDERS

    LaunchedEffect(filteredAlbums, displayedPhotos) {
        val validAlbums = filteredAlbums.map { it.id }.toSet()
        val validPhotos = displayedPhotos.map { it.id }.toSet()
        if (selectedAlbumIds.any { it !in validAlbums }) {
            selectedAlbumIds = selectedAlbumIds.intersect(validAlbums)
        }
        if (selectedPhotoIds.any { it !in validPhotos }) {
            selectedPhotoIds = selectedPhotoIds.intersect(validPhotos)
        }
    }

    val selectedPhotosList = remember(displayedPhotos, selectedPhotoIds) {
        displayedPhotos.filter { it.id in selectedPhotoIds }
    }
    val selectedAlbumsList = remember(filteredAlbums, selectedAlbumIds) {
        filteredAlbums.filter { it.id in selectedAlbumIds }
    }

    val activeViewerIndex = viewerStartIndex
    if (activeViewerIndex != null && displayedPhotos.isNotEmpty()) {
        FullScreenPhotoViewer(
            photos = displayedPhotos,
            initialIndex = activeViewerIndex.coerceIn(0, displayedPhotos.lastIndex),
            autoShowInfoCard = photosSettings.autoShowViewerInfo,
            onResizePhoto = { photo ->
                resizePhotoUriString = photo.uriString
                showResizeScreen = true
            },
            onRemovePickedPhoto = { uriString ->
                onRemovePickedPhoto(uriString)
                if (displayedPhotos.size <= 1) viewerStartIndex = null
            },
            onClose = { viewerStartIndex = null }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .displayCutoutPadding()
            .navigationBarsPadding()
    ) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        if (isSelectionMode) {
            val totalCount = if (isViewingFoldersGrid) filteredAlbums.size else displayedPhotos.size
            val selectedCount = if (isViewingFoldersGrid) selectedAlbumIds.size else selectedPhotoIds.size
            FreshSelectionTopBar(
                selectedCount = selectedCount,
                totalCount = totalCount,
                allSelected = totalCount > 0 && selectedCount == totalCount,
                onClearSelection = exitSelectionMode,
                onToggleSelectAll = {
                    if (isViewingFoldersGrid) {
                        selectedAlbumIds = if (selectedAlbumIds.size == filteredAlbums.size) {
                            emptySet()
                        } else {
                            filteredAlbums.map { it.id }.toSet()
                        }
                    } else {
                        selectedPhotoIds = if (selectedPhotoIds.size == displayedPhotos.size) {
                            emptySet()
                        } else {
                            displayedPhotos.map { it.id }.toSet()
                        }
                    }
                },
                testTagPrefix = "photos",
                includeStatusBarsPadding = false
            )
        } else {
            // Fresh & Clean Top Header
            FreshSubScreenHeader(
                title = selectedAlbum?.name ?: stringResource(R.string.photos_screen_title),
                subtitle = when {
                    selectedAlbum != null -> {
                        val photoWord = if (selectedAlbum.photoCount == 1) "photo" else "photos"
                        "${selectedAlbum.photoCount} $photoWord"
                    }
                    allPhotos.isEmpty() -> stringResource(R.string.slide_bar_photos_subtitle)
                    else -> {
                        val photoWord = if (allPhotos.size == 1) "photo" else "photos"
                        val folderWord = if (albums.size == 1) "folder" else "folders"
                        "${albums.size} $folderWord • ${allPhotos.size} $photoWord"
                    }
                },
                onBack = {
                    if (selectedAlbum != null) {
                        selectedAlbumId = null
                    } else {
                        onBack()
                    }
                },
                backTestTag = "photos_back_button",
                trailingContent = {
                    if (selectedAlbum != null && selectedAlbum.isSafFolder && selectedAlbum.safTreeUri != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            shadowElevation = 1.dp
                        ) {
                            IconButton(
                                onClick = {
                                    onRemoveSafFolder(selectedAlbum.safTreeUri)
                                    selectedAlbumId = null
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("photos_remove_saf_folder_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.photos_remove_folder_desc),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    if (allPhotos.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            shadowElevation = 1.dp
                        ) {
                            IconButton(
                                onClick = {
                                    isSelectionMode = true
                                    selectedPhotoIds = emptySet()
                                    selectedAlbumIds = emptySet()
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("photos_select_mode_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Checklist,
                                    contentDescription = stringResource(R.string.multi_select_enter_desc),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            shadowElevation = 1.dp
                        ) {
                            IconButton(
                                onClick = {
                                    showSearchBar = !showSearchBar
                                    if (!showSearchBar) searchQuery = ""
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("photos_search_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.photos_search_hint),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        if (selectedAlbum != null || browseMode == PhotosBrowseMode.ALL_PHOTOS) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                shadowElevation = 1.dp
                            ) {
                                IconButton(
                                    onClick = {
                                        val nextCols = when (gridColumns) {
                                            2 -> 3
                                            3 -> 4
                                            else -> 2
                                        }
                                        onUpdatePhotosSettings(photosSettings.copy(gridColumns = nextCols))
                                    },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("photos_grid_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (gridColumns == 3) Icons.Rounded.GridView else Icons.Rounded.ViewModule,
                                        contentDescription = stringResource(R.string.photos_grid_toggle_desc),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        shadowElevation = 1.dp
                    ) {
                        IconButton(
                            onClick = {
                                showManualPhotoScanOverlay = true
                                onRefreshScan()
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("photos_rescan_button")
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.photos_rescan_desc),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        shadowElevation = 1.dp
                    ) {
                        IconButton(
                            onClick = { showPhotosSettings = true },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("photos_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.photos_settings_desc),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            )
        }

        // System Photo Access Banner when full automatic access isn't granted (NONE or Android 14+ PARTIAL)
        val showAccessBanner = selectedAlbum == null && (
            photoAccessLevel == PhotoAccessLevel.NONE ||
                (photoAccessLevel == PhotoAccessLevel.PARTIAL && !dismissPartialBanner)
            )
        if (showAccessBanner) {
            val isPartial = photoAccessLevel == PhotoAccessLevel.PARTIAL
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    if (isPartial) R.string.photos_partial_permission_title
                                    else R.string.photos_permission_title
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = stringResource(
                                    if (isPartial) R.string.photos_partial_permission_desc
                                    else R.string.photos_permission_desc
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isPartial) {
                            IconButton(
                                onClick = { dismissPartialBanner = true },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("photos_dismiss_partial_banner")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                runCatching {
                                    photoPermissionLauncher.launch(AndroidCompatHelper.requiredPhotoPermissions())
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("photos_grant_access_button")
                        ) {
                            Text(
                                text = stringResource(
                                    if (isPartial) R.string.photos_manage_selected_action
                                    else R.string.photos_grant_action
                                ),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        OutlinedButton(
                            onClick = { AndroidCompatHelper.openAppSystemSettings(context) },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("photos_open_system_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.photos_system_settings_action),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Mode Switcher (Folders / All Photos) + Quick Actions when at root level
        if (selectedAlbum == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (albums.isNotEmpty()) {
                    PhotosModePill(
                        label = "${stringResource(R.string.photos_folders_tab)} (${albums.size})",
                        selected = browseMode == PhotosBrowseMode.FOLDERS,
                        onClick = { browseMode = PhotosBrowseMode.FOLDERS },
                        testTag = "photos_mode_folders"
                    )
                    PhotosModePill(
                        label = "${stringResource(R.string.photos_all_tab)} (${allPhotos.size})",
                        selected = browseMode == PhotosBrowseMode.ALL_PHOTOS,
                        onClick = { browseMode = PhotosBrowseMode.ALL_PHOTOS },
                        testTag = "photos_mode_all"
                    )
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                IconButton(
                    onClick = {
                        runCatching {
                            pickMultiplePhotosLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    modifier = Modifier.testTag("photos_pick_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.photos_pick_action),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = { runCatching { addPhotoFolderLauncher.launch(null) } },
                    modifier = Modifier.testTag("photos_add_folder_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = stringResource(R.string.photos_add_folder_action),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Clearly visible Resize Photo & Share Studio quick bar
            Surface(
                onClick = {
                    runCatching {
                        pickPhotoToResizeLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }.onFailure {
                        resizePhotoUriString = null
                        showResizeScreen = true
                    }
                },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .testTag("photos_resize_photo_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoSizeSelectLarge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.photos_resize_action),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Custom W×H, 480p–4K, JPG/PNG/WebP & Share",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = stringResource(R.string.photos_resize_short),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Quick Sort Bar (Newest, Oldest, Folder, Name, Size)
        if (albums.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = stringResource(R.string.photos_sort_label),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                PhotosSortOption.entries.forEach { option ->
                    val isSelected = photosSettings.sortOption == option
                    Surface(
                        onClick = {
                            onUpdatePhotosSettings(photosSettings.copy(sortOption = option))
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.testTag("photos_quick_sort_${option.name.lowercase()}")
                    ) {
                        Text(
                            text = option.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = showSearchBar) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.photos_search_hint)) },
                singleLine = true,
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                } else null,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("photos_search_input")
            )
        }

        // Main Content Area
        when {
            isScanning && albums.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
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
                PhotosEmptyState(
                    photoAccessLevel = photoAccessLevel,
                    onGrantPermission = {
                        runCatching {
                            photoPermissionLauncher.launch(AndroidCompatHelper.requiredPhotoPermissions())
                        }
                    },
                    onOpenSystemSettings = {
                        AndroidCompatHelper.openAppSystemSettings(context)
                    },
                    onPickPhotos = {
                        runCatching {
                            pickMultiplePhotosLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    onAddFolder = { runCatching { addPhotoFolderLauncher.launch(null) } },
                    onResizePhoto = {
                        runCatching {
                            pickPhotoToResizeLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }.onFailure {
                            resizePhotoUriString = null
                            showResizeScreen = true
                        }
                    }
                )
            }
            else -> {
                val photoTabKey = selectedAlbum?.id ?: browseMode.name
                TabPopUpContent(
                    targetState = photoTabKey,
                    modifier = Modifier.weight(1f),
                    label = "photos_tab_pop_up"
                ) { activeKey ->
                    val showFoldersGrid = activeKey == PhotosBrowseMode.FOLDERS.name && selectedAlbum == null
                    when {
                        showFoldersGrid -> {
                if (filteredAlbums.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.photos_no_search_results),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("photos_folders_grid"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = if (isSelectionMode) 104.dp else 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredAlbums, key = { it.id }) { album ->
                            val isSelected = album.id in selectedAlbumIds
                            PhotoFolderCard(
                                album = album,
                                showPhotoCount = photosSettings.showFolderPhotoCount,
                                selectionMode = isSelectionMode,
                                selected = isSelected,
                                onClick = {
                                    if (isSelectionMode) {
                                        selectedAlbumIds = if (isSelected) {
                                            selectedAlbumIds - album.id
                                        } else {
                                            selectedAlbumIds + album.id
                                        }
                                    } else {
                                        selectedAlbumId = album.id
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    isSelectionMode = true
                                    selectedAlbumIds = if (isSelected) {
                                        selectedAlbumIds - album.id
                                    } else {
                                        selectedAlbumIds + album.id
                                    }
                                },
                                onRemoveSaf = if (!isSelectionMode && album.isSafFolder && album.safTreeUri != null) {
                                    { onRemoveSafFolder(album.safTreeUri) }
                                } else null
                            )
                        }
                    }
                }
            }
            displayedPhotos.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.photos_no_search_results),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("photos_grid"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = if (isSelectionMode) 104.dp else 16.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(displayedPhotos, key = { _, p -> p.id }) { index, photo ->
                        val isSelected = photo.id in selectedPhotoIds
                        PhotoGridTile(
                            photo = photo,
                            gridColumns = gridColumns,
                            showFormatBadge = photosSettings.showFormatBadges,
                            showFolderBadge = selectedAlbum == null,
                            selectionMode = isSelectionMode,
                            selected = isSelected,
                            onClick = {
                                if (isSelectionMode) {
                                    selectedPhotoIds = if (isSelected) {
                                        selectedPhotoIds - photo.id
                                    } else {
                                        selectedPhotoIds + photo.id
                                    }
                                } else {
                                    viewerStartIndex = index
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isSelectionMode = true
                                selectedPhotoIds = if (isSelected) {
                                    selectedPhotoIds - photo.id
                                } else {
                                    selectedPhotoIds + photo.id
                                }
                            }
                        )
                    }
                }
            }
                    }
                }
            }
        }
    }

        val photoBarActions = if (isViewingFoldersGrid) {
            val albumPhotos = selectedAlbumsList.flatMap { it.photos }
            val safUris = selectedAlbumsList.mapNotNull { if (it.isSafFolder) it.safTreeUri else null }
            buildList {
                add(
                    SelectionBarAction(
                        id = "share",
                        label = stringResource(R.string.multi_select_action_share),
                        icon = Icons.Rounded.Share,
                        enabled = albumPhotos.isNotEmpty(),
                        onClick = {
                            MultiSelectMediaHelper.shareUris(
                                context = context,
                                uris = albumPhotos.map { Uri.parse(it.uriString) },
                                mimeType = "image/*",
                                chooserTitle = "Share Photos"
                            )
                            exitSelectionMode()
                        }
                    )
                )
                if (safUris.isNotEmpty()) {
                    add(
                        SelectionBarAction(
                            id = "unlink",
                            label = stringResource(R.string.multi_select_action_unlink),
                            icon = Icons.Rounded.LinkOff,
                            isDestructive = true,
                            onClick = {
                                onRemoveSafFolders(safUris)
                                exitSelectionMode()
                            }
                        )
                    )
                }
            }
        } else {
            listOf(
                SelectionBarAction(
                    id = "share",
                    label = stringResource(R.string.multi_select_action_share),
                    icon = Icons.Rounded.Share,
                    enabled = selectedPhotosList.isNotEmpty(),
                    onClick = {
                        MultiSelectMediaHelper.shareUris(
                            context = context,
                            uris = selectedPhotosList.map { Uri.parse(it.uriString) },
                            mimeType = "image/*",
                            chooserTitle = "Share Photos"
                        )
                        exitSelectionMode()
                    }
                ),
                SelectionBarAction(
                    id = "delete",
                    label = stringResource(R.string.multi_select_action_delete),
                    icon = Icons.Rounded.DeleteOutline,
                    isDestructive = true,
                    enabled = selectedPhotosList.isNotEmpty(),
                    onClick = {
                        val pickedUris = selectedPhotosList
                            .filter { it.isPickedPhoto }
                            .map { it.uriString }
                        val externalUris = selectedPhotosList
                            .filterNot { it.isPickedPhoto }
                            .map { Uri.parse(it.uriString) }

                        if (pickedUris.isNotEmpty()) {
                            onRemovePickedPhotos(pickedUris)
                        }

                        if (externalUris.isEmpty()) {
                            exitSelectionMode()
                        } else {
                            val sender = MultiSelectMediaHelper.createMediaStoreDeleteSender(context, externalUris)
                            if (sender != null) {
                                runCatching {
                                    mediaDeleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.multi_select_delete_unsupported),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } else {
                                var deletedSaf = 0
                                externalUris.forEach { uri ->
                                    runCatching {
                                        if (DocumentsContract.deleteDocument(context.contentResolver, uri)) {
                                            deletedSaf++
                                        }
                                    }
                                }
                                if (deletedSaf > 0 || pickedUris.isNotEmpty()) {
                                    onRefreshScan()
                                    exitSelectionMode()
                                } else {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.multi_select_delete_unsupported),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    }
                )
            )
        }

        FreshSelectionActionBar(
            visible = isSelectionMode,
            actions = photoBarActions,
            testTagPrefix = "photos",
            includeNavigationBarsPadding = false,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        FazaScanOverlayHost(
            visible = showManualPhotoScanOverlay,
            isScanning = isScanning,
            scanContext = FazaScanContext.PHOTOS,
            onDismiss = { showManualPhotoScanOverlay = false },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun PhotosModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .tabPopScale(selected = selected)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoFolderCard(
    album: PhotoAlbum,
    showPhotoCount: Boolean = true,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onRemoveSaf: (() -> Unit)?
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }
    val cs = MaterialTheme.colorScheme
    val latestDateLabel = remember(album.latestDateSeconds) {
        formatShortPhotoDate(album.latestDateSeconds)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) cs.primaryContainer.copy(alpha = 0.35f) else cs.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("photo_folder_card_${album.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                if (album.coverUri != null) {
                    val coverRequest = remember(context, album.coverUri, album.latestDateSeconds) {
                        val cacheKey = "pfolder_${album.id}_${album.coverUri.hashCode()}_${album.latestDateSeconds}"
                        ImageRequest.Builder(context)
                            .data(Uri.parse(album.coverUri))
                            .size(420, 420)
                            .precision(Precision.INEXACT)
                            .memoryCacheKey(cacheKey)
                            .diskCacheKey(cacheKey)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = coverRequest,
                        imageLoader = imageLoader,
                        contentDescription = album.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        if (album.isSafFolder) {
                            Text(
                                text = "SAF",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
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
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.68f))
                            .clickable(onClick = onRemoveSaf),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.photos_remove_folder_desc),
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaText = buildList {
                    if (showPhotoCount) {
                        add(if (album.photoCount == 1) "1 photo" else "${album.photoCount} photos")
                    }
                    if (latestDateLabel.isNotEmpty()) {
                        add(latestDateLabel)
                    }
                }.joinToString(" • ")
                if (metaText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoGridTile(
    photo: PhotoItem,
    gridColumns: Int = 3,
    showFormatBadge: Boolean = true,
    showFolderBadge: Boolean = true,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }
    val cs = MaterialTheme.colorScheme
    val thumbSizePx = if (gridColumns <= 2) 480 else 340
    val extBadge = remember(photo.displayName, photo.mimeType, showFormatBadge) {
        if (!showFormatBadge) null
        else {
            val ext = photo.displayName.substringAfterLast('.', "").uppercase()
            when {
                ext in setOf("JPG", "JPEG", "PNG", "WEBP", "GIF", "HEIC", "HEIF", "BMP", "AVIF") -> ext
                photo.mimeType.startsWith("image/") -> photo.mimeType.substringAfter('/').uppercase().take(4)
                else -> null
            }
        }
    }
    val dateLabel = remember(photo.effectiveDateSeconds, gridColumns) {
        formatShortPhotoDate(photo.effectiveDateSeconds, compact = gridColumns >= 3)
    }
    val thumbRequest = remember(context, photo.id, photo.uriString, photo.dateModifiedSeconds, thumbSizePx) {
        val cacheKey = "pthumb_${photo.id}_${photo.dateModifiedSeconds}_$thumbSizePx"
        ImageRequest.Builder(context)
            .data(Uri.parse(photo.uriString))
            .size(thumbSizePx, thumbSizePx)
            .precision(Precision.INEXACT)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(true)
            .build()
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("photo_tile_${photo.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = thumbRequest,
                imageLoader = imageLoader,
                contentDescription = "${photo.displayName} in ${photo.albumName}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(cs.primary.copy(alpha = 0.22f))
                )
            }
            if (selectionMode) {
                SelectionCheckBadge(
                    selected = selected,
                    onMediaOverlay = true,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }
            if (extBadge != null) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                ) {
                    Text(
                        text = extBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            if (dateLabel.isNotEmpty() || (showFolderBadge && photo.albumName.isNotBlank())) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    if (showFolderBadge && photo.albumName.isNotBlank()) {
                        Text(
                            text = photo.albumName,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = if (gridColumns >= 4) 9.sp else 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (dateLabel.isNotEmpty()) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = if (gridColumns >= 4) 8.sp else 9.sp,
                            fontFamily = JetBrainsMonoFamily,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun formatShortPhotoDate(epochSeconds: Long, compact: Boolean = false): String {
    if (epochSeconds <= 0L) return ""
    val pattern = if (compact) "dd MMM yy" else "dd MMM yyyy"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochSeconds * 1000L))
}

@Composable
private fun PhotosEmptyState(
    photoAccessLevel: PhotoAccessLevel,
    onGrantPermission: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onPickPhotos: () -> Unit,
    onAddFolder: () -> Unit,
    onResizePhoto: () -> Unit
) {
    val isFull = photoAccessLevel == PhotoAccessLevel.FULL
    val isPartial = photoAccessLevel == PhotoAccessLevel.PARTIAL
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        ExpressiveEmptyStateCard(
            tone = BentoTone.MINT_TEAL,
            organicShape = BentoOrganicShape.CLOUD_CLOVER,
            icon = Icons.Rounded.PhotoLibrary,
            badgeLabel = "Offline Gallery",
            title = stringResource(R.string.photos_empty_title),
            description = when {
                isPartial -> stringResource(R.string.photos_partial_permission_desc)
                !isFull -> stringResource(R.string.photos_permission_desc)
                else -> stringResource(R.string.photos_empty_desc)
            }
        ) { palette ->
            if (!isFull) {
                Button(
                    onClick = onGrantPermission,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.pillBg,
                        contentColor = palette.pillText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("photos_empty_grant_button")
                ) {
                    Text(
                        text = stringResource(
                            if (isPartial) R.string.photos_manage_selected_action
                            else R.string.photos_grant_all_action
                        ),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenSystemSettings,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, palette.onContainer.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.onContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("photos_empty_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.photos_system_settings_action),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPickPhotos,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, palette.onContainer.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.onContainer),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("photos_empty_pick_button")
                ) {
                    Text(stringResource(R.string.photos_pick_action), maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onAddFolder,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, palette.onContainer.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.onContainer),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("photos_empty_folder_button")
                ) {
                    Text(stringResource(R.string.photos_add_folder_action), maxLines = 1, softWrap = false)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onResizePhoto,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.pillBg,
                    contentColor = palette.pillText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("photos_empty_resize_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoSizeSelectLarge,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.photos_resize_action),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun FullScreenPhotoViewer(
    photos: List<PhotoItem>,
    initialIndex: Int,
    autoShowInfoCard: Boolean = false,
    onResizePhoto: (PhotoItem) -> Unit,
    onRemovePickedPhoto: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { photos.size })
    var showChrome by remember { mutableStateOf(true) }
    var showInfoCard by remember { mutableStateOf(autoShowInfoCard) }
    var activeZoomScale by remember { mutableFloatStateOf(1f) }

    val currentPhoto = photos.getOrNull(pagerState.currentPage) ?: return
    val canShare = currentPhoto.uriString.startsWith("content://")

    LaunchedEffect(pagerState.currentPage) {
        activeZoomScale = 1f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("photos_fullscreen_viewer")
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = activeZoomScale <= 1.02f,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val photo = photos[page]
            var scale by remember(photo.id) { mutableFloatStateOf(1f) }
            var offset by remember(photo.id) { mutableStateOf(Offset.Zero) }

            LaunchedEffect(pagerState.currentPage) {
                if (pagerState.currentPage != page) {
                    scale = 1f
                    offset = Offset.Zero
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(photo.id) {
                        detectTapGestures(
                            onTap = { showChrome = !showChrome },
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                }
                                activeZoomScale = scale
                            }
                        )
                    }
                    .pointerInput(photo.id) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val isMultiTouch = event.changes.count { it.pressed } >= 2
                                if (isMultiTouch || scale > 1.02f) {
                                    val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                                    val maxOffset = if (newScale > 1f) (newScale - 1f) * 520f else 0f
                                    val newOffset = if (newScale > 1f) {
                                        Offset(
                                            x = (offset.x + panChange.x).coerceIn(-maxOffset, maxOffset),
                                            y = (offset.y + panChange.y).coerceIn(-maxOffset, maxOffset)
                                        )
                                    } else {
                                        Offset.Zero
                                    }
                                    scale = newScale
                                    offset = newOffset
                                    activeZoomScale = newScale
                                    if (isMultiTouch || newScale > 1.02f) {
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(Uri.parse(photo.uriString))
                        .crossfade(true)
                        .build(),
                    imageLoader = imageLoader,
                    contentDescription = photo.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                )
            }
        }

        // Top Bar Chrome
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("photo_viewer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Close viewer",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentPhoto.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pagerState.currentPage + 1} / ${photos.size} • ${currentPhoto.albumName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = { onResizePhoto(currentPhoto) },
                    modifier = Modifier.testTag("photo_viewer_resize_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoSizeSelectLarge,
                        contentDescription = stringResource(R.string.photos_resize_desc),
                        tint = Color.White
                    )
                }
                if (canShare) {
                    IconButton(
                        onClick = {
                            runCatching {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = currentPhoto.mimeType.ifBlank { "image/*" }
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(currentPhoto.uriString))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, currentPhoto.displayName))
                            }
                        },
                        modifier = Modifier.testTag("photo_viewer_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.photos_share_desc),
                            tint = Color.White
                        )
                    }
                }
                IconButton(
                    onClick = { showInfoCard = !showInfoCard },
                    modifier = Modifier.testTag("photo_viewer_info_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = stringResource(R.string.photos_info_desc),
                        tint = if (showInfoCard) MaterialTheme.colorScheme.primary else Color.White
                    )
                }
                if (currentPhoto.isPickedPhoto) {
                    IconButton(
                        onClick = { onRemovePickedPhoto(currentPhoto.uriString) },
                        modifier = Modifier.testTag("photo_viewer_remove_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.photos_remove_photo_desc),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Optional Photo Details Card
        AnimatedVisibility(
            visible = showChrome && showInfoCard,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            val formattedDate = remember(currentPhoto.effectiveDateSeconds) {
                if (currentPhoto.effectiveDateSeconds > 0L) {
                    SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())
                        .format(Date(currentPhoto.effectiveDateSeconds * 1000L))
                } else "—"
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF161920).copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = currentPhoto.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val folderLabel = currentPhoto.relativePath.takeIf { it.isNotBlank() } ?: currentPhoto.albumName
                    Text(
                        text = "Folder: $folderLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    val metaParts = buildList {
                        if (currentPhoto.width > 0 && currentPhoto.height > 0) {
                            add("${currentPhoto.width}×${currentPhoto.height}")
                        }
                        if (currentPhoto.sizeBytes > 0L) add(formatFileSize(currentPhoto.sizeBytes))
                        if (currentPhoto.mimeType.isNotBlank()) add(currentPhoto.mimeType)
                        add(formattedDate)
                    }
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }
            }
        }
    }
}
