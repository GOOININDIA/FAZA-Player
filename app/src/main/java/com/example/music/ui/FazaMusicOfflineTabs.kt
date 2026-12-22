package com.example.music.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.music.model.MusicAlbum
import com.example.music.model.MusicArtist
import com.example.music.model.MusicFolder
import com.example.music.model.MusicPlaylist
import com.example.music.model.MusicTrack
import com.example.music.model.OfflineMusicTab
import com.example.music.viewmodel.FazaMusicUiState

@Composable
fun FazaMusicOfflineContent(
    state: FazaMusicUiState,
    selectedTab: OfflineMusicTab,
    selectedAlbum: MusicAlbum?,
    selectedArtist: MusicArtist?,
    selectedFolder: MusicFolder?,
    selectedPlaylist: MusicPlaylist?,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onSelectAlbum: (MusicAlbum?) -> Unit,
    onSelectArtist: (MusicArtist?) -> Unit,
    onSelectFolder: (MusicFolder?) -> Unit,
    onSelectPlaylist: (MusicPlaylist?) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    onAddToQueue: (MusicTrack) -> Unit,
    onAddToPlaylist: (MusicTrack) -> Unit = {},
    onRequestPermission: () -> Unit,
    onPickSafFolder: () -> Unit,
    onRemoveSafFolder: (String) -> Unit,
    onRescan: () -> Unit
) {
    val query = state.searchQuery.trim().lowercase()

    // Detail sub-views
    if (selectedAlbum != null) {
        OfflineTrackListDetail(
            title = selectedAlbum.title,
            subtitle = "${selectedAlbum.artist} • ${selectedAlbum.tracks.size} song${if (selectedAlbum.tracks.size == 1) "" else "s"}",
            artworkUri = selectedAlbum.artworkUri,
            fallbackIcon = Icons.Rounded.Album,
            tracks = selectedAlbum.tracks,
            currentTrackId = state.currentTrack?.id,
            isPlaying = state.isPlaying,
            favoriteIds = state.favoriteIds,
            bottomContentPadding = bottomContentPadding,
            onBack = { onSelectAlbum(null) },
            onPlayTrack = onPlayTrack,
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onAddToPlaylist = onAddToPlaylist
        )
        return
    }

    if (selectedPlaylist != null) {
        OfflineTrackListDetail(
            title = selectedPlaylist.name,
            subtitle = selectedPlaylist.subtitle.ifBlank { "${selectedPlaylist.tracks.size} songs" },
            artworkUri = selectedPlaylist.artworkUri,
            fallbackIcon = Icons.Rounded.LibraryMusic,
            tracks = selectedPlaylist.tracks,
            currentTrackId = state.currentTrack?.id,
            isPlaying = state.isPlaying,
            favoriteIds = state.favoriteIds,
            bottomContentPadding = bottomContentPadding,
            onBack = { onSelectPlaylist(null) },
            onPlayTrack = onPlayTrack,
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onAddToPlaylist = onAddToPlaylist
        )
        return
    }

    if (selectedFolder != null) {
        OfflineTrackListDetail(
            title = selectedFolder.name,
            subtitle = "${selectedFolder.tracks.size} song${if (selectedFolder.tracks.size == 1) "" else "s"}" +
                if (selectedFolder.isSafFolder) " • Added folder" else "",
            artworkUri = selectedFolder.artworkUri,
            fallbackIcon = Icons.Rounded.FolderOpen,
            tracks = selectedFolder.tracks,
            currentTrackId = state.currentTrack?.id,
            isPlaying = state.isPlaying,
            favoriteIds = state.favoriteIds,
            bottomContentPadding = bottomContentPadding,
            onBack = { onSelectFolder(null) },
            onPlayTrack = onPlayTrack,
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            trailingAction = if (selectedFolder.isSafFolder && selectedFolder.safTreeUri != null) {
                {
                    IconButton(onClick = {
                        onRemoveSafFolder(selectedFolder.safTreeUri)
                        onSelectFolder(null)
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove added folder",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else null
        )
        return
    }

    if (selectedArtist != null) {
        OfflineTrackListDetail(
            title = selectedArtist.name,
            subtitle = "${selectedArtist.tracks.size} song${if (selectedArtist.tracks.size == 1) "" else "s"} • ${selectedArtist.albums.size} album${if (selectedArtist.albums.size == 1) "" else "s"}",
            artworkUri = selectedArtist.artworkUri,
            fallbackIcon = Icons.Rounded.Person,
            tracks = selectedArtist.tracks,
            currentTrackId = state.currentTrack?.id,
            isPlaying = state.isPlaying,
            favoriteIds = state.favoriteIds,
            bottomContentPadding = bottomContentPadding,
            onBack = { onSelectArtist(null) },
            onPlayTrack = onPlayTrack,
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue
        )
        return
    }

    // Active search filter inside Offline mode
    if (query.isNotEmpty()) {
        val matches = state.offlineTracks.filter {
            it.title.lowercase().contains(query) ||
                it.artist.lowercase().contains(query) ||
                it.album.lowercase().contains(query)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                MusicSectionHeader(
                    title = "Offline Search",
                    subtitle = "${matches.size} local match${if (matches.size == 1) "" else "es"}"
                )
            }
            if (matches.isEmpty()) {
                item {
                    MusicStateCard(
                        icon = Icons.Rounded.LibraryMusic,
                        title = "No matching local songs",
                        message = "Try another keyword or scan another music folder."
                    )
                }
            } else {
                items(matches, key = { it.id }) { track ->
                    MusicTrackRow(
                        track = track,
                        isCurrent = state.currentTrack?.id == track.id,
                        isPlaying = state.isPlaying,
                        isFavorite = track.id in state.favoriteIds,
                        onPlay = { onPlayTrack(track, matches) },
                        onToggleFavorite = { onToggleFavorite(track.id) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) }
                    )
                }
            }
        }
        return
    }

    if (state.isScanning && state.offlineTracks.isEmpty()) {
        MusicLoadingState("Scanning device music library…")
        return
    }

    when (selectedTab) {
        OfflineMusicTab.HOME -> OfflineHomeView(
            state = state,
            bottomContentPadding = bottomContentPadding,
            onSelectPlaylist = onSelectPlaylist,
            onPlayTrack = onPlayTrack,
            onToggleFavorite = onToggleFavorite,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onAddToPlaylist = onAddToPlaylist,
            onRequestPermission = onRequestPermission,
            onPickSafFolder = onPickSafFolder,
            onRescan = onRescan
        )
        OfflineMusicTab.ALBUM -> OfflineAlbumView(
            state = state,
            bottomContentPadding = bottomContentPadding,
            onSelectAlbum = onSelectAlbum,
            onRequestPermission = onRequestPermission,
            onPickSafFolder = onPickSafFolder
        )
        OfflineMusicTab.ARTIST -> OfflineArtistView(
            state = state,
            bottomContentPadding = bottomContentPadding,
            onSelectArtist = onSelectArtist,
            onRequestPermission = onRequestPermission,
            onPickSafFolder = onPickSafFolder
        )
        OfflineMusicTab.FOLDER -> OfflineFolderView(
            state = state,
            bottomContentPadding = bottomContentPadding,
            onSelectFolder = onSelectFolder,
            onRequestPermission = onRequestPermission,
            onPickSafFolder = onPickSafFolder
        )
    }
}

@Composable
private fun OfflinePermissionCard(
    onRequestPermission: () -> Unit,
    onPickSafFolder: () -> Unit
) {
    MusicStateCard(
        icon = Icons.Rounded.Security,
        title = "Access Your Local Music",
        message = "Allow audio access to detect songs, albums, artists, and folders automatically — or add a specific folder manually.",
        primaryActionLabel = "Allow Audio Access",
        onPrimaryAction = onRequestPermission,
        secondaryActionLabel = "Choose Music Folder",
        onSecondaryAction = onPickSafFolder
    )
}

@Composable
private fun OfflineHomeView(
    state: FazaMusicUiState,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onSelectPlaylist: (MusicPlaylist) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    onAddToQueue: (MusicTrack) -> Unit,
    onAddToPlaylist: (MusicTrack) -> Unit = {},
    onRequestPermission: () -> Unit,
    onPickSafFolder: () -> Unit,
    onRescan: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (!state.hasAudioPermission && state.offlineTracks.isEmpty()) {
            item {
                OfflinePermissionCard(onRequestPermission, onPickSafFolder)
            }
            return@LazyColumn
        }

        if (state.offlineTracks.isEmpty()) {
            item {
                MusicStateCard(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "No Local Songs Found",
                    message = "Add a music folder from your device or rescan storage to see your offline library here.",
                    primaryActionLabel = "Add Music Folder",
                    onPrimaryAction = onPickSafFolder,
                    secondaryActionLabel = "Rescan Device",
                    onSecondaryAction = onRescan
                )
            }
            return@LazyColumn
        }

        // Local library stats pill card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offline Library",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${state.offlineTracks.size} songs • ${state.offlineAlbums.size} albums • ${state.offlineFolders.size} folders",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { onPlayTrack(state.offlineTracks.first(), state.offlineTracks) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play All")
                    }
                }
            }
        }

        // Combined custom & recommended playlists
        val allPlaylists = (state.userPlaylists + state.offlinePlaylists).distinctBy { it.id }
        if (allPlaylists.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MusicSectionHeader(
                        title = if (state.userPlaylists.isNotEmpty()) "Your Playlists" else "Recommended Playlists",
                        subtitle = "Custom playlists & listening mixes"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(allPlaylists, key = { it.id }) { pl ->
                            MusicPlaylistCard(
                                playlist = pl,
                                onClick = { onSelectPlaylist(pl) }
                            )
                        }
                    }
                }
            }
        }

        // Recently played songs
        if (state.recentlyPlayedOffline.isNotEmpty()) {
            item {
                MusicSectionHeader(
                    title = "Recently Played",
                    subtitle = "Pick up where you left off"
                )
            }
            items(state.recentlyPlayedOffline.take(6), key = { "rec_${it.id}" }) { track ->
                MusicTrackRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying,
                    isFavorite = track.id in state.favoriteIds,
                    onPlay = { onPlayTrack(track, state.recentlyPlayedOffline) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) }
                )
            }
        }

        // Most played songs
        if (state.mostPlayedOffline.isNotEmpty()) {
            item {
                MusicSectionHeader(
                    title = "Most Played Songs",
                    subtitle = "Your top device favorites"
                )
            }
            items(state.mostPlayedOffline.take(6), key = { "most_${it.id}" }) { track ->
                MusicTrackRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying,
                    isFavorite = track.id in state.favoriteIds,
                    onPlay = { onPlayTrack(track, state.mostPlayedOffline) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) }
                )
            }
        }

        // Recently added music
        if (state.offlineRecentlyAdded.isNotEmpty()) {
            item {
                MusicSectionHeader(
                    title = "Recently Added Music",
                    subtitle = "Newest audio files on your device"
                )
            }
            items(state.offlineRecentlyAdded.take(15), key = { "add_${it.id}" }) { track ->
                MusicTrackRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying,
                    isFavorite = track.id in state.favoriteIds,
                    onPlay = { onPlayTrack(track, state.offlineRecentlyAdded) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onAddToPlaylist = { onAddToPlaylist(track) }
                )
            }
        }
    }
}

@Composable
private fun OfflineAlbumView(
    state: FazaMusicUiState,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onSelectAlbum: (MusicAlbum) -> Unit,
    onRequestPermission: () -> Unit,
    onPickSafFolder: () -> Unit
) {
    if (!state.hasAudioPermission && state.offlineAlbums.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
            OfflinePermissionCard(onRequestPermission, onPickSafFolder)
        }
        return
    }
    if (state.offlineAlbums.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
            MusicStateCard(
                icon = Icons.Rounded.Album,
                title = "No Albums Detected",
                message = "Add music files with album tags or choose a folder to browse albums.",
                primaryActionLabel = "Add Music Folder",
                onPrimaryAction = onPickSafFolder
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomContentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(state.offlineAlbums, key = { it.id }) { album ->
            MusicAlbumCard(
                album = album,
                width = null,
                onClick = { onSelectAlbum(album) }
            )
        }
    }
}

@Composable
private fun OfflineArtistView(
    state: FazaMusicUiState,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onSelectArtist: (MusicArtist) -> Unit,
    onRequestPermission: () -> Unit,
    onPickSafFolder: () -> Unit
) {
    if (!state.hasAudioPermission && state.offlineArtists.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
            OfflinePermissionCard(onRequestPermission, onPickSafFolder)
        }
        return
    }
    if (state.offlineArtists.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
            MusicStateCard(
                icon = Icons.Rounded.Person,
                title = "No Artists Detected",
                message = "Your device audio artists will appear here automatically once audio files are scanned.",
                primaryActionLabel = "Add Music Folder",
                onPrimaryAction = onPickSafFolder
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 128.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomContentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(state.offlineArtists, key = { it.id }) { artist ->
            MusicArtistCard(
                artist = artist,
                width = null,
                onClick = { onSelectArtist(artist) }
            )
        }
    }
}

@Composable
private fun OfflineFolderView(
    state: FazaMusicUiState,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onSelectFolder: (MusicFolder) -> Unit,
    onRequestPermission: () -> Unit,
    onPickSafFolder: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPickSafFolder,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("music_add_folder_btn")
                ) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Folder")
                }
                if (!state.hasAudioPermission) {
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Allow Audio")
                    }
                }
            }
        }

        if (state.offlineFolders.isEmpty()) {
            item {
                MusicStateCard(
                    icon = Icons.Rounded.FolderOpen,
                    title = "No Music Folders Yet",
                    message = "Grant audio access to scan device folders automatically or pick a custom folder.",
                    primaryActionLabel = "Choose Music Folder",
                    onPrimaryAction = onPickSafFolder
                )
            }
        } else {
            items(state.offlineFolders, key = { it.path }) { folder ->
                MusicFolderRow(
                    folder = folder,
                    onClick = { onSelectFolder(folder) }
                )
            }
        }
    }
}

@Composable
private fun OfflineTrackListDetail(
    title: String,
    subtitle: String,
    artworkUri: String?,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    tracks: List<MusicTrack>,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayNext: (MusicTrack) -> Unit,
    onAddToQueue: (MusicTrack) -> Unit,
    onAddToPlaylist: (MusicTrack) -> Unit = {},
    trailingAction: (@Composable () -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                MusicArtwork(
                    artworkUri = artworkUri,
                    fallbackIcon = fallbackIcon,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                trailingAction?.invoke()
            }
        }

        if (tracks.isNotEmpty()) {
            item {
                Button(
                    onClick = { onPlayTrack(tracks.first(), tracks) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play All (${tracks.size})")
                }
            }
        }

        items(tracks, key = { it.id }) { track ->
            MusicTrackRow(
                track = track,
                isCurrent = currentTrackId == track.id,
                isPlaying = isPlaying,
                isFavorite = track.id in favoriteIds,
                onPlay = { onPlayTrack(track, tracks) },
                onToggleFavorite = { onToggleFavorite(track.id) },
                onPlayNext = { onPlayNext(track) },
                onAddToQueue = { onAddToQueue(track) },
                onAddToPlaylist = { onAddToPlaylist(track) }
            )
        }
    }
}
