package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.music.MusicAlbumGroup
import com.example.music.MusicFolderGroup
import com.example.music.MusicPlaybackState
import com.example.music.MusicTrack
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.MediaQuickSearchBar
import com.example.ui.components.MusicArtworkThumb
import com.example.ui.components.SelectionCheckBadge
import com.example.ui.components.formatDuration
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun MusicAlbumsTabContent(
    albums: List<MusicAlbumGroup>,
    searchQuery: String,
    bottomPadding: Dp,
    onSelectAlbum: (MusicAlbumGroup) -> Unit,
    onPlayAlbum: (MusicAlbumGroup) -> Unit,
    isSelectionMode: Boolean = false,
    selectedAlbumIds: Set<String> = emptySet(),
    onToggleAlbumSelection: (MusicAlbumGroup) -> Unit = {},
    onLongPressAlbum: (MusicAlbumGroup) -> Unit = {}
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val columns = metrics.adaptiveGridColumns(
            minCellWidth = 148.dp,
            minCols = if (metrics.isNarrowPhone && metrics.isExtraLargeFont) 1 else 2,
            maxCols = 4
        )
        val rows = remember(albums, columns) { albums.chunked(columns) }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("music_albums_list"),
            contentPadding = PaddingValues(
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding,
                top = 6.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (albums.isEmpty()) {
                item(key = "empty_albums") {
                    MusicEmptyStateCard(
                        icon = Icons.Rounded.Album,
                        title = if (searchQuery.isNotBlank()) "No Matching Albums" else "No Albums Found",
                        subtitle = if (searchQuery.isNotBlank()) {
                            "Try searching with a different album or artist name."
                        } else {
                            "Your device music albums will be organized here automatically."
                        },
                        actionLabel = null,
                        onAction = null
                    )
                }
            } else {
                items(rows, key = { pair -> pair.joinToString("|") { it.id } }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { album ->
                            val isSelected = album.id in selectedAlbumIds
                            MusicAlbumGridCard(
                                album = album,
                                isSelectionMode = isSelectionMode,
                                isSelected = isSelected,
                                onClick = {
                                    if (isSelectionMode) onToggleAlbumSelection(album) else onSelectAlbum(album)
                                },
                                onLongClick = { onLongPressAlbum(album) },
                                onQuickPlay = { onPlayAlbum(album) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat((columns - pair.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MusicAlbumGridCard(
    album: MusicAlbumGroup,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onQuickPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape(20.dp)
    Surface(
        shape = cardShape,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
            }
        ),
        modifier = modifier
            .clip(cardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .testTag("music_album_card_${album.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                MusicArtworkThumb(
                    artworkUriString = album.artworkUriString,
                    title = album.name,
                    size = 180.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                ) {
                    Text(
                        text = "${album.tracks.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                if (isSelectionMode) {
                    SelectionCheckBadge(
                        selected = isSelected,
                        onMediaOverlay = true,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                    )
                } else {
                    Surface(
                        onClick = onQuickPlay,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play Album",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = album.name,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = album.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MusicFoldersTabContent(
    folders: List<MusicFolderGroup>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit = {},
    bottomPadding: Dp,
    onSelectFolder: (MusicFolderGroup) -> Unit,
    onPlayFolder: (MusicFolderGroup) -> Unit,
    isSelectionMode: Boolean = false,
    selectedFolderIds: Set<String> = emptySet(),
    onToggleFolderSelection: (MusicFolderGroup) -> Unit = {},
    onLongPressFolder: (MusicFolderGroup) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("music_folders_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 6.dp,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!isSelectionMode && (folders.isNotEmpty() || searchQuery.isNotBlank())) {
            item(key = "music_folders_quick_search") {
                MediaQuickSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = stringResource(R.string.folder_search_audio_folders_hint),
                    testTag = "music_folders_search_input"
                )
            }
        }

        if (folders.isEmpty()) {
            item(key = "empty_folders") {
                MusicEmptyStateCard(
                    icon = if (searchQuery.isNotBlank()) Icons.Rounded.SearchOff else Icons.Rounded.Folder,
                    title = if (searchQuery.isNotBlank()) "No Matching Folders" else "No Music Folders Found",
                    subtitle = if (searchQuery.isNotBlank()) {
                        "Try searching with a different folder or song name."
                    } else {
                        "Audio folders on your device storage will appear here once scanned."
                    },
                    actionLabel = if (searchQuery.isNotBlank()) stringResource(R.string.folder_search_clear_action) else null,
                    onAction = if (searchQuery.isNotBlank()) ({ onSearchQueryChange("") }) else null
                )
            }
        } else {
            items(folders, key = { it.id }) { folder ->
                val totalDurationMs = remember(folder.tracks) { folder.tracks.sumOf { it.durationMs } }
                val isSelected = folder.id in selectedFolderIds
                val cardShape = RoundedCornerShape(18.dp)
                Surface(
                    shape = cardShape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .combinedClickable(
                            onClick = {
                                if (isSelectionMode) onToggleFolderSelection(folder) else onSelectFolder(folder)
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPressFolder(folder)
                            }
                        )
                        .testTag("music_folder_card_${folder.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = if (isSelectionMode) 14.dp else 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${folder.tracks.size} song(s) • ${formatDuration(totalDurationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (folder.path.isNotBlank() && !folder.path.equals(folder.name, ignoreCase = true)) {
                                Text(
                                    text = folder.path,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                )
                            }
                        }

                        if (isSelectionMode) {
                            Spacer(modifier = Modifier.width(10.dp))
                            SelectionCheckBadge(selected = isSelected)
                        } else {
                            IconButton(onClick = { onPlayFolder(folder) }) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play Folder",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MusicCollectionDetailContent(
    headerArtworkUri: String?,
    headerTitle: String,
    headerSubtitle: String,
    tracks: List<MusicTrack>,
    playbackState: MusicPlaybackState,
    bottomPadding: Dp,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onPlayTrack: (Int) -> Unit,
    onPlayFilteredQueue: ((List<MusicTrack>, Boolean) -> Unit)? = null,
    onAddToPlaylist: (MusicTrack) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    isSelectionMode: Boolean = false,
    selectedTrackUris: Set<String> = emptySet(),
    onToggleTrackSelection: (MusicTrack) -> Unit = {},
    onLongPressTrack: (MusicTrack) -> Unit = {}
) {
    var quickSearchQuery by remember(headerTitle) { mutableStateOf("") }

    BackHandler(enabled = !isSelectionMode && quickSearchQuery.isNotBlank()) {
        quickSearchQuery = ""
    }

    val filteredIndexedTracks = remember(tracks, quickSearchQuery) {
        val q = quickSearchQuery.trim()
        if (q.isEmpty()) {
            tracks.mapIndexed { idx, track -> idx to track }
        } else {
            tracks.mapIndexedNotNull { idx, track ->
                val matches = track.title.contains(q, ignoreCase = true) ||
                    track.artist.contains(q, ignoreCase = true) ||
                    track.album.contains(q, ignoreCase = true)
                if (matches) idx to track else null
            }
        }
    }
    val filteredTracks = remember(filteredIndexedTracks) {
        filteredIndexedTracks.map { it.second }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("music_collection_detail_list"),
            contentPadding = PaddingValues(start = metrics.horizontalPadding, end = metrics.horizontalPadding, top = 6.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "collection_header") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MusicArtworkThumb(
                            artworkUriString = headerArtworkUri,
                            title = headerTitle,
                            size = 64.dp,
                            cornerRadius = 16.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = headerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!isSelectionMode && tracks.isNotEmpty()) {
                item(key = "collection_quick_search") {
                    MediaQuickSearchBar(
                        query = quickSearchQuery,
                        onQueryChange = { quickSearchQuery = it },
                        placeholder = stringResource(R.string.folder_search_audio_hint),
                        matchCount = filteredIndexedTracks.size,
                        totalCount = tracks.size,
                        testTag = "music_folder_tracks_search_input"
                    )
                }
            }

            if (!isSelectionMode) {
                item(key = "collection_actions") {
                    AdaptiveSplitOrStack(
                        shouldStack = metrics.isNarrowPhone || metrics.isLargeFont,
                        spacing = 10.dp,
                        first = { itemModifier ->
                            Button(
                                onClick = {
                                    if (quickSearchQuery.isNotBlank() && onPlayFilteredQueue != null) {
                                        onPlayFilteredQueue(filteredTracks, false)
                                    } else {
                                        onPlayAll()
                                    }
                                },
                                enabled = filteredTracks.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = itemModifier.heightIn(min = 48.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Play All",
                                    fontFamily = OutfitFontFamily,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        second = { itemModifier ->
                            FilledTonalButton(
                                onClick = {
                                    if (quickSearchQuery.isNotBlank() && onPlayFilteredQueue != null) {
                                        onPlayFilteredQueue(filteredTracks, true)
                                    } else {
                                        onShufflePlay()
                                    }
                                },
                                enabled = filteredTracks.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = itemModifier.heightIn(min = 48.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Shuffle",
                                    fontFamily = OutfitFontFamily,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    )
                }
            }

            if (filteredIndexedTracks.isEmpty() && quickSearchQuery.isNotBlank()) {
                item(key = "collection_empty_search") {
                    MusicEmptyStateCard(
                        icon = Icons.Rounded.SearchOff,
                        title = stringResource(R.string.folder_search_no_audio_title),
                        subtitle = stringResource(
                            R.string.folder_search_no_audio_desc,
                            quickSearchQuery.trim()
                        ),
                        actionLabel = stringResource(R.string.folder_search_clear_action),
                        onAction = { quickSearchQuery = "" }
                    )
                }
            } else {
                items(
                    items = filteredIndexedTracks,
                    key = { (_, t) -> "col_${t.uriString}" }
                ) { (originalIndex, track) ->
                    val isSelected = track.uriString in selectedTrackUris
                    MusicTrackRow(
                        track = track,
                        isCurrentTrack = playbackState.currentTrack?.uriString == track.uriString,
                        isPlaying = playbackState.isPlaying,
                        isSelectionMode = isSelectionMode,
                        isSelected = isSelected,
                        onClick = {
                            if (isSelectionMode) onToggleTrackSelection(track) else onPlayTrack(originalIndex)
                        },
                        onLongClick = { onLongPressTrack(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onPlayNext = { onPlayNext(track) }
                    )
                }
            }
        }
    }
}
