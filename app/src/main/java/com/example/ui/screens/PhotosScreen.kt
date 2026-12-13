package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.photos.PhotoAlbum
import com.example.photos.PhotoItem
import com.example.ui.components.formatFileSize
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.AndroidCompatHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PhotosBrowseMode {
    FOLDERS,
    ALL_PHOTOS
}

@Composable
fun PhotosScreen(
    albums: List<PhotoAlbum>,
    isScanning: Boolean,
    hasPhotoPermission: Boolean,
    onRefreshScan: () -> Unit,
    onPickPhotos: (List<Uri>) -> Unit,
    onRemovePickedPhoto: (String) -> Unit,
    onAddSafFolder: (Uri) -> Unit,
    onRemoveSafFolder: (String) -> Unit,
    onBack: () -> Unit
) {
    var browseMode by rememberSaveable { mutableStateOf(PhotosBrowseMode.FOLDERS) }
    var selectedAlbumId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    var gridColumns by rememberSaveable { mutableIntStateOf(3) }
    var viewerStartIndex by remember { mutableStateOf<Int?>(null) }
    var hasAutoRequestedPermission by rememberSaveable { mutableStateOf(false) }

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

    LaunchedEffect(hasPhotoPermission) {
        if (!hasPhotoPermission && !hasAutoRequestedPermission) {
            hasAutoRequestedPermission = true
            runCatching {
                photoPermissionLauncher.launch(AndroidCompatHelper.requiredPhotoPermissions())
            }
        }
    }

    val allPhotos = remember(albums) {
        albums.flatMap { it.photos }.sortedByDescending { it.dateModifiedSeconds }
    }

    val selectedAlbum = remember(albums, selectedAlbumId) {
        albums.firstOrNull { it.id == selectedAlbumId }
    }

    LaunchedEffect(albums, selectedAlbumId) {
        if (selectedAlbumId != null && albums.none { it.id == selectedAlbumId }) {
            selectedAlbumId = null
        }
    }

    BackHandler {
        when {
            viewerStartIndex != null -> viewerStartIndex = null
            selectedAlbum != null -> selectedAlbumId = null
            else -> onBack()
        }
    }

    val filteredAlbums = remember(albums, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) albums
        else albums.filter { album ->
            album.name.lowercase().contains(q) ||
                album.photos.any { it.displayName.lowercase().contains(q) }
        }
    }

    val displayedPhotos = remember(allPhotos, selectedAlbum, searchQuery) {
        val base = selectedAlbum?.photos ?: allPhotos
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter {
            it.displayName.lowercase().contains(q) || it.albumName.lowercase().contains(q)
        }
    }

    val activeViewerIndex = viewerStartIndex
    if (activeViewerIndex != null && displayedPhotos.isNotEmpty()) {
        FullScreenPhotoViewer(
            photos = displayedPhotos,
            initialIndex = activeViewerIndex.coerceIn(0, displayedPhotos.lastIndex),
            onRemovePickedPhoto = { uriString ->
                onRemovePickedPhoto(uriString)
                if (displayedPhotos.size <= 1) viewerStartIndex = null
            },
            onClose = { viewerStartIndex = null }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .displayCutoutPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (selectedAlbum != null) {
                        selectedAlbumId = null
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.testTag("photos_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedAlbum?.name ?: stringResource(R.string.photos_screen_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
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
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selectedAlbum != null && selectedAlbum.isSafFolder && selectedAlbum.safTreeUri != null) {
                IconButton(
                    onClick = {
                        onRemoveSafFolder(selectedAlbum.safTreeUri)
                        selectedAlbumId = null
                    },
                    modifier = Modifier.testTag("photos_remove_saf_folder_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.photos_remove_folder_desc),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            if (allPhotos.isNotEmpty()) {
                IconButton(
                    onClick = {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar) searchQuery = ""
                    },
                    modifier = Modifier.testTag("photos_search_toggle_button")
                ) {
                    Icon(
                        imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.photos_search_hint)
                    )
                }
                if (selectedAlbum != null || browseMode == PhotosBrowseMode.ALL_PHOTOS) {
                    IconButton(
                        onClick = { gridColumns = if (gridColumns == 3) 2 else 3 },
                        modifier = Modifier.testTag("photos_grid_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (gridColumns == 3) Icons.Rounded.GridView else Icons.Rounded.ViewModule,
                            contentDescription = stringResource(R.string.photos_grid_toggle_desc)
                        )
                    }
                }
            }
            IconButton(
                onClick = onRefreshScan,
                modifier = Modifier.testTag("photos_rescan_button")
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.photos_rescan_desc)
                    )
                }
            }
        }

        // Permission Nudge Banner when photo storage access isn't granted
        if (!hasPhotoPermission && selectedAlbum == null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.photos_permission_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.photos_permission_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            runCatching {
                                photoPermissionLauncher.launch(AndroidCompatHelper.requiredPhotoPermissions())
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("photos_grant_access_button")
                    ) {
                        Text(
                            text = stringResource(R.string.photos_grant_action),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Mode Switcher (Folders / All Photos) + Quick Actions when at root level
        if (selectedAlbum == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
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
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.photos_scanning_folders),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            albums.isEmpty() -> {
                PhotosEmptyState(
                    hasPhotoPermission = hasPhotoPermission,
                    onGrantPermission = {
                        runCatching {
                            photoPermissionLauncher.launch(AndroidCompatHelper.requiredPhotoPermissions())
                        }
                    },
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
            selectedAlbum == null && browseMode == PhotosBrowseMode.FOLDERS -> {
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
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredAlbums, key = { it.id }) { album ->
                            PhotoFolderCard(
                                album = album,
                                onClick = { selectedAlbumId = album.id },
                                onRemoveSaf = if (album.isSafFolder && album.safTreeUri != null) {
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
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(displayedPhotos, key = { _, p -> p.id }) { index, photo ->
                        PhotoGridTile(
                            photo = photo,
                            onClick = { viewerStartIndex = index }
                        )
                    }
                }
            }
        }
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
        modifier = Modifier.testTag(testTag)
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

@Composable
private fun PhotoFolderCard(
    album: PhotoAlbum,
    onClick: () -> Unit,
    onRemoveSaf: (() -> Unit)?
) {
    val context = LocalContext.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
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
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(Uri.parse(album.coverUri))
                            .crossfade(true)
                            .build(),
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
                if (onRemoveSaf != null) {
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
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (album.photoCount == 1) "1 photo" else "${album.photoCount} photos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PhotoGridTile(
    photo: PhotoItem,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val extBadge = remember(photo.displayName) {
        val ext = photo.displayName.substringAfterLast('.', "").uppercase()
        if (ext in setOf("GIF", "PNG", "WEBP", "HEIC", "AVIF")) ext else null
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("photo_tile_${photo.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(Uri.parse(photo.uriString))
                    .crossfade(true)
                    .build(),
                contentDescription = photo.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (extBadge != null) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = extBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotosEmptyState(
    hasPhotoPermission: Boolean,
    onGrantPermission: () -> Unit,
    onPickPhotos: () -> Unit,
    onAddFolder: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.photos_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (!hasPhotoPermission) {
                        stringResource(R.string.photos_permission_desc)
                    } else {
                        stringResource(R.string.photos_empty_desc)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                if (!hasPhotoPermission) {
                    Button(
                        onClick = onGrantPermission,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photos_empty_grant_button")
                    ) {
                        Text(
                            text = stringResource(R.string.photos_grant_all_action),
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("photos_empty_pick_button")
                    ) {
                        Text(stringResource(R.string.photos_pick_action), maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onAddFolder,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("photos_empty_folder_button")
                    ) {
                        Text(stringResource(R.string.photos_add_folder_action), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenPhotoViewer(
    photos: List<PhotoItem>,
    initialIndex: Int,
    onRemovePickedPhoto: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { photos.size })
    var showChrome by remember { mutableStateOf(true) }
    var showInfoCard by remember { mutableStateOf(false) }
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
            val formattedDate = remember(currentPhoto.dateModifiedSeconds) {
                if (currentPhoto.dateModifiedSeconds > 0L) {
                    SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())
                        .format(Date(currentPhoto.dateModifiedSeconds * 1000L))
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
                    Text(
                        text = "Folder: ${currentPhoto.albumName}",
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
