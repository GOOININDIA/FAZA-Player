package com.example.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.FazaDatabase
import com.example.data.local.MusicPlaylistEntity
import com.example.data.local.MusicPlaylistItemEntity
import com.example.data.local.MusicRecentEntity
import com.example.data.local.SettingsDataStore
import com.example.music.LocalMusicRepository
import com.example.music.MusicAlbumGroup
import com.example.music.MusicFolderGroup
import com.example.music.MusicPlaybackService
import com.example.music.MusicPlaybackState
import com.example.music.MusicPlayerSettings
import com.example.music.MusicPlaylistWithTracks
import com.example.music.MusicRepeatMode
import com.example.music.MusicSortOption
import com.example.music.MusicTrack
import com.example.util.AndroidCompatHelper
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val musicRepo = LocalMusicRepository(appContext)
    private val musicDao = FazaDatabase.getInstance(appContext).musicLibraryDao()
    private val settingsStore = SettingsDataStore(appContext)

    val musicSettings: StateFlow<MusicPlayerSettings> = settingsStore.musicSettingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MusicPlayerSettings()
        )

    val crossfadeSeconds: StateFlow<Int> = settingsStore.musicCrossfadeSecondsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    private val _sleepTimerRemainingSeconds = MutableStateFlow(0)
    val sleepTimerRemainingSeconds: StateFlow<Int> = _sleepTimerRemainingSeconds.asStateFlow()
    private var sleepTimerJob: Job? = null

    private val _allSongs = MutableStateFlow<List<MusicTrack>>(emptyList())
    private val _pickedSongs = MutableStateFlow<List<MusicTrack>>(emptyList())

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasAudioPermission = MutableStateFlow(AndroidCompatHelper.hasAudioLibraryAccess(appContext))
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(MusicSortOption.NAME)
    val sortOption: StateFlow<MusicSortOption> = _sortOption.asStateFlow()

    private val _playbackState = MutableStateFlow(MusicPlaybackState())
    val playbackState: StateFlow<MusicPlaybackState> = _playbackState.asStateFlow()

    val hasActiveTrack: StateFlow<Boolean> = _playbackState
        .map { it.hasActiveTrack }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    val isMusicPlaying: StateFlow<Boolean> = _playbackState
        .map { it.isPlaying }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    val songs: StateFlow<List<MusicTrack>> = combine(
        _allSongs,
        _pickedSongs,
        _searchQuery,
        _sortOption,
        musicSettings
    ) { scanned, picked, query, sort, mSettings ->
        val minDurationMs = mSettings.minTrackDurationSeconds.coerceAtLeast(0) * 1000L
        val merged = LinkedHashMap<String, MusicTrack>()
        scanned.forEach { track ->
            val passesDurationFilter = minDurationMs <= 0L || track.durationMs <= 0L || track.durationMs >= minDurationMs
            if (passesDurationFilter) {
                merged[track.uriString] = track
            }
        }
        picked.forEach { merged.putIfAbsent(it.uriString, it) }

        val trimmed = query.trim()
        val filtered = if (trimmed.isEmpty()) {
            merged.values.toList()
        } else {
            merged.values.filter { track ->
                track.title.contains(trimmed, ignoreCase = true) ||
                    track.artist.contains(trimmed, ignoreCase = true) ||
                    track.album.contains(trimmed, ignoreCase = true) ||
                    track.folderName.contains(trimmed, ignoreCase = true)
            }
        }

        when (sort) {
            MusicSortOption.NAME -> filtered.sortedBy { it.title.lowercase() }
            MusicSortOption.ARTIST -> filtered.sortedWith(
                compareBy<MusicTrack> { it.artist.lowercase() }.thenBy { it.title.lowercase() }
            )
            MusicSortOption.DATE -> filtered.sortedByDescending { it.dateAddedSeconds }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val albums: StateFlow<List<MusicAlbumGroup>> = combine(songs, _sortOption) { trackList, sort ->
        val grouped = trackList.groupBy { it.album.lowercase() }
        val albumList = grouped.map { (key, albumTracks) ->
            val first = albumTracks.first()
            val artwork = albumTracks.firstNotNullOfOrNull { it.artworkUriString }
            MusicAlbumGroup(
                id = "album_$key",
                name = first.album,
                artist = first.artist,
                artworkUriString = artwork,
                tracks = albumTracks
            )
        }
        when (sort) {
            MusicSortOption.NAME -> albumList.sortedBy { it.name.lowercase() }
            MusicSortOption.ARTIST -> albumList.sortedWith(
                compareBy<MusicAlbumGroup> { it.artist.lowercase() }.thenBy { it.name.lowercase() }
            )
            MusicSortOption.DATE -> albumList.sortedByDescending { grp ->
                grp.tracks.maxOfOrNull { it.dateAddedSeconds } ?: 0L
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val folders: StateFlow<List<MusicFolderGroup>> = combine(songs, _sortOption) { trackList, sort ->
        val grouped = trackList.groupBy { it.folderPath.lowercase() }
        val folderList = grouped.map { (key, folderTracks) ->
            val first = folderTracks.first()
            MusicFolderGroup(
                id = "folder_$key",
                name = first.folderName,
                path = first.folderPath,
                tracks = folderTracks
            )
        }
        when (sort) {
            MusicSortOption.DATE -> folderList.sortedByDescending { grp ->
                grp.tracks.maxOfOrNull { it.dateAddedSeconds } ?: 0L
            }
            else -> folderList.sortedBy { it.name.lowercase() }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val totalSongCount: StateFlow<Int> = combine(_allSongs, _pickedSongs) { scanned, picked ->
        val uris = HashSet<String>(scanned.size + picked.size)
        scanned.forEach { uris.add(it.uriString) }
        picked.forEach { uris.add(it.uriString) }
        uris.size
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val recentSongs: StateFlow<List<MusicTrack>> = musicDao.observeRecentSongs()
        .map { entities -> entities.map { it.toMusicTrack() } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val playlists: StateFlow<List<MusicPlaylistWithTracks>> = combine(
        musicDao.observePlaylists(),
        musicDao.observeAllPlaylistItems()
    ) { playlistEntities, itemEntities ->
        val itemsByPlaylist = itemEntities.groupBy { it.playlistId }
        playlistEntities.map { pl ->
            MusicPlaylistWithTracks(
                id = pl.id,
                name = pl.name,
                createdAtMs = pl.createdAtMs,
                tracks = itemsByPlaylist[pl.id].orEmpty().map { it.toMusicTrack() }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private val pendingControllerActions = mutableListOf<(MediaController) -> Unit>()
    private val _isPollingActive = MutableStateFlow(false)
    private var hasScannedOnce = false
    private var hasRestoredLastAudio = false
    private var lastRecordedRecentUri: String? = null
    private var pendingPlayTimeMs: Long = 0L
    private var lastPlayTimeSampleElapsedMs: Long = 0L

    private fun samplePlayTimeDelta(stillPlaying: Boolean) {
        val nowElapsed = SystemClock.elapsedRealtime()
        val prev = lastPlayTimeSampleElapsedMs
        if (prev > 0L) {
            val delta = (nowElapsed - prev).coerceIn(0L, 5_000L)
            if (delta > 0L) {
                pendingPlayTimeMs += delta
            }
        }
        lastPlayTimeSampleElapsedMs = if (stillPlaying) nowElapsed else 0L
    }

    private fun flushPendingPlayTime(stillPlaying: Boolean) {
        samplePlayTimeDelta(stillPlaying)
        val toFlush = pendingPlayTimeMs
        if (toFlush > 0L) {
            pendingPlayTimeMs = 0L
            viewModelScope.launch {
                settingsStore.addDailyPlayTime(toFlush)
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPollingActive.value = isPlaying
            if (isPlaying) {
                samplePlayTimeDelta(stillPlaying = true)
            } else {
                flushPendingPlayTime(stillPlaying = false)
            }
            syncPlaybackState(includeQueue = false)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncPlaybackState(includeQueue = false)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncPlaybackState(includeQueue = false)
            mediaItem?.toMusicTrackOrNull()?.let { recordRecentTrack(it) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncPlaybackState(includeQueue = false)
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncPlaybackState(includeQueue = false)
        }

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            syncPlaybackState(includeQueue = true)
        }
    }

    init {
        connectController()
        startPositionPolling()
        viewModelScope.launch {
            settingsStore.musicSettingsFlow.collect { saved ->
                if (_sortOption.value != saved.defaultSortOption) {
                    _sortOption.value = saved.defaultSortOption
                }
            }
        }
        if (_hasAudioPermission.value) {
            scanMusicLibrary(force = false)
        }
    }

    private fun connectController() {
        val token = SessionToken(appContext, ComponentName(appContext, MusicPlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val controller = runCatching { future.get() }.getOrNull() ?: return@addListener
                mediaController = controller
                controller.addListener(playerListener)
                _isPollingActive.value = controller.isPlaying
                syncPlaybackState(includeQueue = true)
                if (pendingControllerActions.isNotEmpty()) {
                    val queued = pendingControllerActions.toList()
                    pendingControllerActions.clear()
                    queued.forEach { action -> action(controller) }
                }
                maybeRestoreLastAudioSession()
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    private fun maybeRestoreLastAudioSession() {
        if (hasRestoredLastAudio) return
        val controller = mediaController ?: return
        if (controller.mediaItemCount > 0) {
            hasRestoredLastAudio = true
            return
        }
        viewModelScope.launch {
            if (hasRestoredLastAudio) return@launch
            val savedSettings = settingsStore.musicSettingsFlow.first()
            if (!savedSettings.continueAudioPlaying) {
                hasRestoredLastAudio = true
                return@launch
            }
            val lastPlayback = settingsStore.getLastMusicPlayback() ?: return@launch
            val libraryTracks = _allSongs.value + _pickedSongs.value
            val matchingIndex = libraryTracks.indexOfFirst { it.uriString == lastPlayback.uriString }
            val restoreQueue: List<MusicTrack>
            val restoreIndex: Int
            if (matchingIndex >= 0) {
                restoreQueue = libraryTracks
                restoreIndex = matchingIndex
            } else {
                val recentMatch = musicDao.observeRecentSongs().first()
                    .firstOrNull { it.uriString == lastPlayback.uriString }
                    ?.toMusicTrack()
                    ?: return@launch
                restoreQueue = listOf(recentMatch)
                restoreIndex = 0
            }

            val latestController = mediaController ?: return@launch
            if (latestController.mediaItemCount > 0) {
                hasRestoredLastAudio = true
                return@launch
            }

            val targetTrack = restoreQueue[restoreIndex]
            val safePos = lastPlayback.positionMs.takeIf {
                it > 0L && (targetTrack.durationMs <= 0L || it < targetTrack.durationMs - 3_000L)
            } ?: 0L

            hasRestoredLastAudio = true
            latestController.setMediaItems(
                restoreQueue.map { it.toMediaItem() },
                restoreIndex,
                safePos
            )
            latestController.playWhenReady = false
            latestController.prepare()
            syncPlaybackState(includeQueue = true)
        }
    }

    private fun startPositionPolling() {
        viewModelScope.launch {
            _isPollingActive.collectLatest { playing ->
                if (!playing) return@collectLatest
                while (true) {
                    delay(500L)
                    val controller = mediaController ?: break
                    if (controller.mediaItemCount > 0 && controller.isPlaying) {
                        val pos = controller.currentPosition.coerceAtLeast(0L)
                        val dur = controller.duration.takeIf { it > 0L && it != C.TIME_UNSET }
                            ?: _playbackState.value.currentTrack?.durationMs
                            ?: 0L
                        val current = _playbackState.value
                        if (current.positionMs != pos || current.durationMs != dur || !current.isPlaying) {
                            _playbackState.value = current.copy(
                                isPlaying = true,
                                positionMs = pos,
                                durationMs = dur
                            )
                        }
                        samplePlayTimeDelta(stillPlaying = true)
                        if (pendingPlayTimeMs >= 5_000L) {
                            flushPendingPlayTime(stillPlaying = true)
                        }
                    } else {
                        flushPendingPlayTime(stillPlaying = false)
                        break
                    }
                }
            }
        }
    }

    private fun withController(action: (MediaController) -> Unit) {
        val controller = mediaController
        if (controller != null) {
            action(controller)
        } else {
            pendingControllerActions.add(action)
            if (controllerFuture == null) connectController()
        }
    }

    fun refreshPermissionAndScan(force: Boolean = true) {
        val granted = AndroidCompatHelper.hasAudioLibraryAccess(appContext)
        _hasAudioPermission.value = granted
        if (granted) {
            scanMusicLibrary(force = force)
        }
    }

    fun scanMusicLibrary(force: Boolean = false) {
        if (_isScanning.value) return
        if (hasScannedOnce && !force && _allSongs.value.isNotEmpty()) return
        if (!AndroidCompatHelper.hasAudioLibraryAccess(appContext)) return

        viewModelScope.launch {
            _isScanning.value = true
            try {
                val discovered = musicRepo.scanDeviceMusic()
                _allSongs.value = discovered
                hasScannedOnce = true
                maybeRestoreLastAudioSession()
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun addPickedAudioFile(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val track = musicRepo.resolveSingleAudioUri(uri)
            val existing = _pickedSongs.value
            if (existing.none { it.uriString == track.uriString }) {
                _pickedSongs.value = listOf(track) + existing
            }
            playQueue(listOf(track), 0)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: MusicSortOption) {
        _sortOption.value = option
        val current = musicSettings.value
        if (current.defaultSortOption != option) {
            updateMusicSettings(current.copy(defaultSortOption = option))
        }
    }

    fun playQueue(tracks: List<MusicTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val targetTrack = tracks[safeIndex]
        val mediaItems = tracks.map { it.toMediaItem() }
        hasRestoredLastAudio = true
        viewModelScope.launch {
            val savedSettings = settingsStore.musicSettingsFlow.first()
            val resumePos = if (savedSettings.continueAudioPlaying) {
                val saved = settingsStore.getLastMusicPlayback()
                if (saved != null &&
                    saved.uriString == targetTrack.uriString &&
                    saved.positionMs > 2_000L &&
                    (targetTrack.durationMs <= 0L || saved.positionMs < targetTrack.durationMs - 3_000L)
                ) {
                    saved.positionMs
                } else {
                    0L
                }
            } else {
                0L
            }
            withController { controller ->
                controller.setMediaItems(mediaItems, safeIndex, resumePos)
                controller.prepare()
                controller.play()
                syncPlaybackState()
                recordRecentTrack(targetTrack)
                if (savedSettings.continueAudioPlaying) {
                    viewModelScope.launch {
                        settingsStore.saveLastMusicPlayback(targetTrack.uriString, resumePos)
                    }
                }
            }
        }
    }

    fun playNextInQueue(track: MusicTrack) {
        withController { controller ->
            if (controller.mediaItemCount == 0) {
                playQueue(listOf(track), 0)
            } else {
                val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(controller.mediaItemCount)
                controller.addMediaItem(insertIndex, track.toMediaItem())
                syncPlaybackState()
            }
        }
    }

    fun playNextTracks(tracks: List<MusicTrack>) {
        if (tracks.isEmpty()) return
        withController { controller ->
            if (controller.mediaItemCount == 0) {
                playQueue(tracks, 0)
            } else {
                val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(controller.mediaItemCount)
                controller.addMediaItems(insertIndex, tracks.map { it.toMediaItem() })
                syncPlaybackState(includeQueue = true)
            }
        }
    }

    fun togglePlayPause() {
        withController { controller ->
            if (controller.isPlaying) {
                val trackUri = _playbackState.value.currentTrack?.uriString
                val pos = controller.currentPosition.coerceAtLeast(0L)
                controller.pause()
                if (musicSettings.value.continueAudioPlaying && !trackUri.isNullOrBlank()) {
                    viewModelScope.launch {
                        settingsStore.saveLastMusicPlayback(trackUri, pos)
                    }
                }
            } else {
                if (controller.playbackState == Player.STATE_ENDED) {
                    controller.seekTo(0L)
                }
                controller.play()
            }
            syncPlaybackState()
        }
    }

    fun skipNext() {
        withController { controller ->
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
                controller.play()
            } else if (controller.mediaItemCount > 0) {
                controller.seekTo(0, 0L)
                controller.play()
            }
            syncPlaybackState()
        }
    }

    fun skipPrevious() {
        withController { controller ->
            if (controller.currentPosition > 3_500L) {
                controller.seekTo(0L)
            } else if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
                controller.play()
            } else {
                controller.seekTo(0L)
            }
            syncPlaybackState()
        }
    }

    fun seekTo(positionMs: Long) {
        val safePos = positionMs.coerceAtLeast(0L)
        _playbackState.value = _playbackState.value.copy(positionMs = safePos)
        val trackUri = _playbackState.value.currentTrack?.uriString
        if (musicSettings.value.continueAudioPlaying && !trackUri.isNullOrBlank()) {
            viewModelScope.launch {
                settingsStore.saveLastMusicPlayback(trackUri, safePos)
            }
        }
        withController { controller ->
            controller.seekTo(safePos)
        }
    }

    fun toggleShuffle() {
        withController { controller ->
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
            syncPlaybackState()
        }
    }

    fun cycleRepeatMode() {
        withController { controller ->
            controller.repeatMode = when (controller.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            syncPlaybackState()
        }
    }

    fun stopAndClearMiniPlayer() {
        hasRestoredLastAudio = true
        viewModelScope.launch {
            settingsStore.clearLastMusicPlayback()
        }
        withController { controller ->
            controller.stop()
            controller.clearMediaItems()
            _playbackState.value = MusicPlaybackState()
        }
    }

    fun clearRecentSongs() {
        viewModelScope.launch {
            musicDao.clearRecentSongs()
        }
    }

    fun createPlaylist(name: String, initialTrack: MusicTrack? = null) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val playlistId = musicDao.insertPlaylist(
                MusicPlaylistEntity(
                    name = cleanName,
                    createdAtMs = System.currentTimeMillis()
                )
            )
            if (initialTrack != null) {
                musicDao.addSongToPlaylist(initialTrack.toPlaylistItemEntity(playlistId))
            }
        }
    }

    fun createPlaylistWithTracks(name: String, initialTracks: List<MusicTrack>) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val playlistId = musicDao.insertPlaylist(
                MusicPlaylistEntity(
                    name = cleanName,
                    createdAtMs = System.currentTimeMillis()
                )
            )
            initialTracks.forEach { track ->
                musicDao.addSongToPlaylist(track.toPlaylistItemEntity(playlistId))
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            musicDao.deletePlaylist(playlistId)
        }
    }

    fun deletePlaylists(playlistIds: Set<Long>) {
        if (playlistIds.isEmpty()) return
        viewModelScope.launch {
            playlistIds.forEach { id ->
                musicDao.deletePlaylist(id)
            }
        }
    }

    fun addSongToPlaylist(playlistId: Long, track: MusicTrack) {
        viewModelScope.launch {
            musicDao.addSongToPlaylist(track.toPlaylistItemEntity(playlistId))
        }
    }

    fun addSongsToPlaylist(playlistId: Long, tracks: List<MusicTrack>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            tracks.forEach { track ->
                musicDao.addSongToPlaylist(track.toPlaylistItemEntity(playlistId))
            }
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, uriString: String) {
        viewModelScope.launch {
            musicDao.removeSongFromPlaylist(playlistId, uriString)
        }
    }

    fun removeSongsFromPlaylist(playlistId: Long, uriStrings: Set<String>) {
        if (uriStrings.isEmpty()) return
        viewModelScope.launch {
            uriStrings.forEach { uri ->
                musicDao.removeSongFromPlaylist(playlistId, uri)
            }
        }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        viewModelScope.launch {
            settingsStore.setMusicCrossfadeSeconds(seconds)
        }
    }

    fun updateMusicSettings(updated: MusicPlayerSettings) {
        _sortOption.value = updated.defaultSortOption
        viewModelScope.launch {
            settingsStore.updateMusicSettings(updated)
        }
    }

    fun resetMusicSettings() {
        setSleepTimerMinutes(0)
        _sortOption.value = MusicSortOption.NAME
        viewModelScope.launch {
            settingsStore.resetMusicSettings()
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        val totalSeconds = minutes.coerceAtLeast(0) * 60
        _sleepTimerRemainingSeconds.value = totalSeconds
        if (totalSeconds <= 0) return

        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1_000L)
                remaining--
                _sleepTimerRemainingSeconds.value = remaining
            }
            withController { controller ->
                if (controller.isPlaying) {
                    controller.pause()
                }
                syncPlaybackState()
            }
        }
    }

    private fun recordRecentTrack(track: MusicTrack) {
        if (lastRecordedRecentUri == track.uriString && _playbackState.value.isPlaying) return
        lastRecordedRecentUri = track.uriString
        viewModelScope.launch {
            musicDao.upsertRecentSong(
                MusicRecentEntity(
                    uriString = track.uriString,
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    durationMs = track.durationMs,
                    dateAddedSeconds = track.dateAddedSeconds,
                    sizeBytes = track.sizeBytes,
                    mimeType = track.mimeType,
                    artworkUriString = track.artworkUriString,
                    lastPlayedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    private fun syncPlaybackState(includeQueue: Boolean = false) {
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        if (count == 0) {
            _isPollingActive.value = false
            _playbackState.value = MusicPlaybackState()
            return
        }

        val existingQueue = _playbackState.value.queue
        val queue = if (includeQueue || existingQueue.size != count) {
            ArrayList<MusicTrack>(count).apply {
                for (i in 0 until count) {
                    controller.getMediaItemAt(i).toMusicTrackOrNull()?.let { add(it) }
                }
            }
        } else {
            existingQueue
        }
        val idx = controller.currentMediaItemIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0))
        val currentTrack = controller.currentMediaItem?.toMusicTrackOrNull() ?: queue.getOrNull(idx)
        val duration = controller.duration.takeIf { it > 0L && it != C.TIME_UNSET }
            ?: currentTrack?.durationMs
            ?: 0L

        val repeat = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> MusicRepeatMode.ALL
            Player.REPEAT_MODE_ONE -> MusicRepeatMode.ONE
            else -> MusicRepeatMode.OFF
        }

        _playbackState.value = MusicPlaybackState(
            currentTrack = currentTrack,
            queue = queue,
            currentIndex = idx,
            isPlaying = controller.isPlaying,
            positionMs = controller.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            shuffleEnabled = controller.shuffleModeEnabled,
            repeatMode = repeat
        )
    }

    override fun onCleared() {
        samplePlayTimeDelta(stillPlaying = false)
        val remaining = pendingPlayTimeMs
        pendingPlayTimeMs = 0L
        if (remaining > 0L) {
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                runCatching { settingsStore.addDailyPlayTime(remaining) }
            }
        }
        sleepTimerJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        super.onCleared()
    }
}

private const val EXTRA_TRACK_ID = "track_id"
private const val EXTRA_URI_STRING = "uri_string"
private const val EXTRA_DURATION_MS = "duration_ms"
private const val EXTRA_DATE_ADDED = "date_added"
private const val EXTRA_SIZE_BYTES = "size_bytes"
private const val EXTRA_MIME_TYPE = "mime_type"
private const val EXTRA_ARTWORK_URI = "artwork_uri"

private fun MusicTrack.toMediaItem(): MediaItem {
    val extras = Bundle().apply {
        putString(EXTRA_TRACK_ID, id)
        putString(EXTRA_URI_STRING, uriString)
        putLong(EXTRA_DURATION_MS, durationMs)
        putLong(EXTRA_DATE_ADDED, dateAddedSeconds)
        putLong(EXTRA_SIZE_BYTES, sizeBytes)
        putString(EXTRA_MIME_TYPE, mimeType)
        if (!artworkUriString.isNullOrBlank()) {
            putString(EXTRA_ARTWORK_URI, artworkUriString)
        }
    }
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setArtworkUri(artworkUriString?.let { Uri.parse(it) })
        .setExtras(extras)
        .build()

    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(Uri.parse(uriString))
        .setMediaMetadata(metadata)
        .build()
}

private fun MediaItem.toMusicTrackOrNull(): MusicTrack? {
    val meta = mediaMetadata
    val extras = meta.extras
    val uriString = extras?.getString(EXTRA_URI_STRING)
        ?: localConfiguration?.uri?.toString()
        ?: return null
    val title = meta.title?.toString()?.takeIf { it.isNotBlank() } ?: "Untitled Track"
    val artist = meta.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
    val album = meta.albumTitle?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown Album"
    val artwork = extras?.getString(EXTRA_ARTWORK_URI) ?: meta.artworkUri?.toString()

    return MusicTrack(
        id = extras?.getString(EXTRA_TRACK_ID) ?: mediaId.ifBlank { uriString },
        uriString = uriString,
        title = title,
        artist = artist,
        album = album,
        durationMs = extras?.getLong(EXTRA_DURATION_MS) ?: 0L,
        dateAddedSeconds = extras?.getLong(EXTRA_DATE_ADDED) ?: 0L,
        sizeBytes = extras?.getLong(EXTRA_SIZE_BYTES) ?: 0L,
        mimeType = extras?.getString(EXTRA_MIME_TYPE) ?: "audio/*",
        artworkUriString = artwork
    )
}

private fun MusicRecentEntity.toMusicTrack(): MusicTrack = MusicTrack(
    id = trackId,
    uriString = uriString,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    dateAddedSeconds = dateAddedSeconds,
    sizeBytes = sizeBytes,
    mimeType = mimeType,
    artworkUriString = artworkUriString
)

private fun MusicPlaylistItemEntity.toMusicTrack(): MusicTrack = MusicTrack(
    id = trackId,
    uriString = uriString,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    dateAddedSeconds = dateAddedSeconds,
    sizeBytes = sizeBytes,
    mimeType = mimeType,
    artworkUriString = artworkUriString
)

private fun MusicTrack.toPlaylistItemEntity(playlistId: Long): MusicPlaylistItemEntity = MusicPlaylistItemEntity(
    playlistId = playlistId,
    uriString = uriString,
    trackId = id,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    dateAddedSeconds = dateAddedSeconds,
    sizeBytes = sizeBytes,
    mimeType = mimeType,
    artworkUriString = artworkUriString,
    addedAtMs = System.currentTimeMillis()
)
