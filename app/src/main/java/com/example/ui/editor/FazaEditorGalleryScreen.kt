package com.example.ui.editor

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.editor.EditorGalleryFilter
import com.example.editor.EditorProjectRecord
import com.example.photos.PhotoAlbum
import com.example.photos.PhotoItem
import com.example.ui.components.AutoFitText
import com.example.ui.components.BentoTone
import com.example.ui.components.FazaImageLoader
import com.example.ui.components.FazaLoadingScanScreen
import com.example.ui.components.FazaScanContext
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.rememberBentoPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.AndroidCompatHelper
import com.example.util.PhotoAccessLevel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FazaEditorGalleryScreen(
    albums: List<PhotoAlbum>,
    isScanning: Boolean,
    photoAccessLevel: PhotoAccessLevel,
    favoriteUris: Set<String>,
    savedProjects: List<EditorProjectRecord>,
    recoverableDraft: EditorProjectRecord?,
    onToggleFavorite: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onResumeDraft: () -> Unit,
    onDismissDraft: () -> Unit,
    onRefreshScan: () -> Unit,
    onOpenPhoto: (Uri) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var activeFilter by rememberSaveable { mutableStateOf(EditorGalleryFilter.ALL) }
    var selectedAlbumId by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }

    val importPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onOpenPhoto(uri)
        }
    }

    val photoPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        onRefreshScan()
    }

    BackHandler {
        if (selectedAlbumId != null) {
            selectedAlbumId = null
        } else {
            onBack()
        }
    }

    val allPhotos = remember(albums) {
        albums.flatMap { it.photos }
            .distinctBy { it.uriString }
            .sortedByDescending { it.effectiveDateSeconds }
    }
    val projectUriSet = remember(savedProjects) {
        savedProjects.map { it.photoUriString }.toSet()
    }
    val selectedAlbum = remember(albums, selectedAlbumId) {
        albums.firstOrNull { it.id == selectedAlbumId }
    }

    val displayedPhotos = remember(
        activeFilter,
        selectedAlbum,
        allPhotos,
        favoriteUris,
        searchQuery
    ) {
        val base = when {
            selectedAlbum != null -> selectedAlbum.photos
            activeFilter == EditorGalleryFilter.RECENT -> allPhotos.take(80)
            activeFilter == EditorGalleryFilter.FAVORITES -> allPhotos.filter { it.uriString in favoriteUris }
            else -> allPhotos
        }
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) base else base.filter {
            it.displayName.lowercase().contains(q) || it.albumName.lowercase().contains(q)
        }
    }

    val filteredAlbums = remember(albums, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) albums else albums.filter { it.name.lowercase().contains(q) }
    }

    val filteredProjects = remember(savedProjects, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) savedProjects else savedProjects.filter { it.displayName.lowercase().contains(q) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val gridCols = when {
            metrics.availableWidth >= 900.dp -> 5
            metrics.isTabletOrFoldable -> 4
            metrics.isNarrowPhone -> 2
            else -> 3
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
        ) {
            FreshSubScreenHeader(
                title = selectedAlbum?.name ?: stringResource(R.string.faza_editor_title),
                subtitle = selectedAlbum?.let { "${it.photoCount} photo(s)" }
                    ?: stringResource(R.string.faza_editor_gallery_subtitle),
                onBack = {
                    if (selectedAlbum != null) selectedAlbumId = null else onBack()
                },
                backTestTag = "faza_editor_gallery_back_button",
                trailingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { showSearchBar = !showSearchBar },
                            modifier = Modifier.testTag("faza_editor_search_toggle")
                        ) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.faza_editor_search_desc)
                            )
                        }
                        IconButton(
                            onClick = onRefreshScan,
                            modifier = Modifier.testTag("faza_editor_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.faza_editor_refresh_desc)
                            )
                        }
                        Surface(
                            onClick = {
                                runCatching {
                                    importPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("faza_editor_import_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = stringResource(R.string.faza_editor_import_photo),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                AutoFitText(
                                    text = stringResource(R.string.faza_editor_import_short),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    minVisualSizeDp = 8.dp
                                )
                            }
                        }
                    }
                }
            )

            if (showSearchBar) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.faza_editor_search_hint)) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.folder_search_clear_desc)
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp)
                        .testTag("faza_editor_search_input")
                )
            }

            // Category Filter Chips (when not drilled into an album)
            if (selectedAlbum == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditorGalleryFilter.entries.forEach { filter ->
                        val countSuffix = when (filter) {
                            EditorGalleryFilter.ALL -> if (allPhotos.isNotEmpty()) " (${allPhotos.size})" else ""
                            EditorGalleryFilter.FAVORITES -> if (favoriteUris.isNotEmpty()) " (${favoriteUris.size})" else ""
                            EditorGalleryFilter.PROJECTS -> if (savedProjects.isNotEmpty()) " (${savedProjects.size})" else ""
                            EditorGalleryFilter.ALBUMS -> if (albums.isNotEmpty()) " (${albums.size})" else ""
                            EditorGalleryFilter.RECENT -> ""
                        }
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = {
                                Text(
                                    text = "${filter.label}$countSuffix",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("faza_editor_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (isScanning && allPhotos.isEmpty()) {
                FazaLoadingScanScreen(
                    scanContext = FazaScanContext.PHOTOS,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridCols),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = metrics.horizontalPadding,
                        end = metrics.horizontalPadding,
                        top = 6.dp,
                        bottom = 24.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Crash Recovery Draft Banner
                    if (recoverableDraft != null) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "draft_recovery") {
                            val tone = rememberBentoPalette(BentoTone.WARM_PEACH)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = tone.container,
                                border = BorderStroke(1.dp, tone.onContainer.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Restore,
                                        contentDescription = "Recover unsaved edit",
                                        tint = tone.onContainer,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Recover Unsaved Edit",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = tone.onContainer
                                        )
                                        AutoFitText(
                                            text = recoverableDraft.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tone.subtitle,
                                            minVisualSizeDp = 8.dp,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Button(
                                        onClick = onResumeDraft,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Resume")
                                    }
                                    IconButton(onClick = onDismissDraft) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss draft",
                                            tint = tone.onContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Permission prompt card if gallery hasn't been granted yet
                    if (photoAccessLevel == PhotoAccessLevel.NONE && selectedAlbum == null) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "permission_banner") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.widthIn(min = 180.dp, max = 440.dp)) {
                                        Text(
                                            text = stringResource(R.string.faza_editor_perm_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = stringResource(R.string.faza_editor_perm_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    importPhotoLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(stringResource(R.string.faza_editor_import_short))
                                        }
                                        Button(
                                            onClick = {
                                                runCatching {
                                                    photoPermissionLauncher.launch(AndroidCompatHelper.requiredPhotoPermissions())
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Allow Gallery")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Content depending on filter
                    when {
                        selectedAlbum == null && activeFilter == EditorGalleryFilter.ALBUMS -> {
                            items(filteredAlbums, key = { it.id }) { album ->
                                EditorAlbumCard(
                                    album = album,
                                    onClick = { selectedAlbumId = album.id }
                                )
                            }
                        }
                        selectedAlbum == null && activeFilter == EditorGalleryFilter.PROJECTS -> {
                            if (filteredProjects.isEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "empty_projects") {
                                    EditorEmptyPanel(
                                        title = "No Edited Projects Yet",
                                        subtitle = "Your non-destructive edits appear here automatically so you can tweak parameters anytime.",
                                        onImportClick = {
                                            runCatching {
                                                importPhotoLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                        }
                                    )
                                }
                            } else {
                                items(filteredProjects, key = { it.photoUriString }) { project ->
                                    EditorProjectTile(
                                        project = project,
                                        onOpen = { onOpenPhoto(Uri.parse(project.photoUriString)) },
                                        onDelete = { onDeleteProject(project.photoUriString) }
                                    )
                                }
                            }
                        }
                        else -> {
                            if (displayedPhotos.isEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "empty_photos") {
                                    EditorEmptyPanel(
                                        title = if (activeFilter == EditorGalleryFilter.FAVORITES) {
                                            "No Favorite Photos Yet"
                                        } else {
                                            "No Photos Loaded"
                                        },
                                        subtitle = if (activeFilter == EditorGalleryFilter.FAVORITES) {
                                            "Tap the heart icon on any photo to bookmark it for fast studio access."
                                        } else {
                                            "Import a high-resolution photo directly or allow device gallery access."
                                        },
                                        onImportClick = {
                                            runCatching {
                                                importPhotoLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                        }
                                    )
                                }
                            } else {
                                items(displayedPhotos, key = { it.uriString }) { photo ->
                                    EditorPhotoGridTile(
                                        photo = photo,
                                        isFavorite = photo.uriString in favoriteUris,
                                        isEditedProject = photo.uriString in projectUriSet,
                                        onToggleFavorite = { onToggleFavorite(photo.uriString) },
                                        onClick = { onOpenPhoto(Uri.parse(photo.uriString)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorPhotoGridTile(
    photo: PhotoItem,
    isFavorite: Boolean,
    isEditedProject: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (isEditedProject) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.88f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = remember(photo.uriString) {
                    ImageRequest.Builder(context)
                        .data(Uri.parse(photo.uriString))
                        .crossfade(true)
                        .size(420)
                        .build()
                },
                imageLoader = imageLoader,
                contentDescription = photo.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AutoFitText(
                        text = photo.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        minVisualSizeDp = 7.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (photo.width > 0 && photo.height > 0) {
                        Text(
                            text = "${photo.width}×${photo.height}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                    }
                }
            }

            if (isEditedProject) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Edited",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "EDITED",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                        tint = if (isFavorite) Color(0xFFFF4D6D) else Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorAlbumCard(
    album: PhotoAlbum,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.95f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val cover = album.coverUri
            if (cover != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(Uri.parse(cover))
                        .size(420)
                        .build(),
                    imageLoader = imageLoader,
                    contentDescription = album.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = album.name,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                        )
                    )
                    .padding(10.dp)
            ) {
                Column {
                    AutoFitText(
                        text = album.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        minVisualSizeDp = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "${album.photoCount} photos",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorProjectTile(
    project: EditorProjectRecord,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.88f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(Uri.parse(project.photoUriString))
                    .size(420)
                    .build(),
                imageLoader = imageLoader,
                contentDescription = project.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                        )
                    )
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AutoFitText(
                        text = project.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        minVisualSizeDp = 7.5.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Tap to continue editing",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete project",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorEmptyPanel(
    title: String,
    subtitle: String,
    onImportClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onImportClick,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.faza_editor_import_photo))
            }
        }
    }
}
