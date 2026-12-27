package com.example.music.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.music.data.FazaMusicPreferences
import com.example.music.data.LrcLibLyrics
import com.example.music.data.LrcLibRepository
import com.example.music.data.LyricsUiState
import com.example.music.data.MusicCountries
import com.example.music.data.MusicDownloadResult
import com.example.music.data.MusicTrackDownloader
import com.example.music.data.OfflineMusicRepository
import com.example.music.data.OnlineFetchResult
import com.example.music.data.OnlineNetworkHelper
import com.example.music.model.AudioEffectsSupport
import com.example.music.model.AudioQualityOption
import com.example.music.model.MusicAlbum
import com.example.music.model.MusicArtist
import com.example.music.model.MusicCountry
import com.example.music.model.MusicDownloadProgress
import com.example.music.model.MusicEqPreset
import com.example.music.model.MusicEqualizerBandInfo
import com.example.music.model.MusicFolder
import com.example.music.model.MusicMode
import com.example.music.model.MusicPlaylist
import com.example.music.model.MusicRepeatMode
import com.example.music.model.MusicSearchResults
import com.example.music.model.MusicSettings
import com.example.music.model.MusicTrack
import com.example.music.model.MusicTrackDownloadStatus
import com.example.music.model.OfflineMusicTab
import com.example.music.model.OnlineHomeContent
import com.example.music.model.OnlineLoadState
import com.example.music.model.OnlineMusicTab
import com.example.music.playback.FazaMusicActionBus
import com.example.music.playback.FazaMusicEqualizerManager
import com.example.music.playback.FazaMusicNotificationHelper
import com.example.music.playback.FazaStereoBalanceAudioProcessor
import com.example.music.provider.AudiusMusicProvider
import com.example.music.provider.OnlineMusicDataManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FazaMusicUiState(
    // Dual mode & navigation
    val activeMode: MusicMode = MusicMode.OFFLINE,
    val offlineTab: OfflineMusicTab = OfflineMusicTab.HOME,
    val onlineTab: OnlineMusicTab = OnlineMusicTab.HOME,

    // Settings & region
    val settings: MusicSettings = MusicSettings(),
    val selectedCountry: MusicCountry = MusicCountries.byCode(MusicCountries.DEFAULT_COUNTRY_CODE),
    val eqBands: List<MusicEqualizerBandInfo> = emptyList(),
    val eqSupported: Boolean = false,
    val audioEffectsSupport: AudioEffectsSupport = AudioEffectsSupport(),

    // Search
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val onlineSearchResults: MusicSearchResults = MusicSearchResults(),
    val trackDownloads: Map<String, MusicDownloadProgress> = emptyMap(),

    // Offline library
    val hasAudioPermission: Boolean = false,
    val offlineTracks: List<MusicTrack> = emptyList(),
    val offlineRecentlyAdded: List<MusicTrack> = emptyList(),
    val offlineAlbums: List<MusicAlbum> = emptyList(),
    val offlineArtists: List<MusicArtist> = emptyList(),
    val offlineFolders: List<MusicFolder> = emptyList(),
    val safFolderUris: Set<String> = emptySet(),
    val offlinePlaylists: List<MusicPlaylist> = emptyList(),
    val isScanning: Boolean = false,

    // Online discovery
    val onlineHome: OnlineHomeContent = OnlineHomeContent(),
    val onlineLoadState: OnlineLoadState = OnlineLoadState.Idle,
    val selectedOnlineAlbum: MusicAlbum? = null,
    val selectedOnlineAlbumTracks: List<MusicTrack> = emptyList(),
    val isLoadingOnlineAlbum: Boolean = false,
    val onlineAlbumError: String? = null,
    val selectedOnlineArtist: MusicArtist? = null,
    val isLoadingOnlineArtist: Boolean = false,
    val onlineArtistError: String? = null,
    val activeOnlineProviderName: String = "None",

    // Shared playback & library history
    val recentlyPlayed: List<MusicTrack> = emptyList(),
    val playCounts: Map<String, Int> = emptyMap(),
    val favoriteIds: Set<String> = emptySet(),
    val userPlaylists: List<MusicPlaylist> = emptyList(),
    val playlistTargetTrack: MusicTrack? = null,
    val currentTrack: MusicTrack? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queue: List<MusicTrack> = emptyList(),
    val queueIndex: Int = 0,
    val repeatMode: MusicRepeatMode = MusicRepeatMode.ALL,
    val isShuffleEnabled: Boolean = false,
    val playbackError: String? = null,
    val showNowPlayingSheet: Boolean = false,
    val lyricsState: LyricsUiState = LyricsUiState.Idle,
    val lyricsSearchResults: List<LrcLibLyrics> = emptyList(),
    val isSearchingLyrics: Boolean = false,
    val lyricsSearchError: String? = null
) {
    val recentlyPlayedOffline: List<MusicTrack>
        get() = recentlyPlayed.filter { !it.isOnline }

    val recentlyPlayedOnline: List<MusicTrack>
        get() = recentlyPlayed.filter { it.isOnline }

    val mostPlayedOffline: List<MusicTrack>
        get() = offlineTracks
            .map { it.copy(playCount = playCounts[it.id] ?: 0) }
            .filter { it.playCount > 0 }
            .sortedByDescending { it.playCount }
            .ifEmpty { offlineTracks.take(10) }

    val localTracks: List<MusicTrack>
        get() = offlineTracks

    val onlineTracks: List<MusicTrack>
        get() = onlineHome.trendingSongs
}

class FazaMusicViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferences = FazaMusicPreferences(appContext)
    private val offlineRepository = OfflineMusicRepository(appContext)
    private val onlineDataManager = OnlineMusicDataManager(
        providers = listOf(AudiusMusicProvider(appContext))
    )
    private val trackDownloader = MusicTrackDownloader(appContext)
    private val notificationHelper = FazaMusicNotificationHelper(appContext)
    private val equalizerManager = FazaMusicEqualizerManager()
    private val lrcLibRepository = LrcLibRepository()

    @OptIn(UnstableApi::class)
    private val balanceAudioProcessor = FazaStereoBalanceAudioProcessor()

    private val _uiState = MutableStateFlow(FazaMusicUiState())
    val uiState: StateFlow<FazaMusicUiState> = _uiState.asStateFlow()

    @OptIn(UnstableApi::class)
    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(
        appContext,
        object : DefaultRenderersFactory(appContext) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(balanceAudioProcessor))
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
        }
    )
        .setMediaSourceFactory(
            DefaultMediaSourceFactory(
                DefaultDataSource.Factory(
                    appContext,
                    DefaultHttpDataSource.Factory()
                        .setUserAgent("FAZA-Music/1.9 (Android; Audius Open Music Client)")
                        .setAllowCrossProtocolRedirects(true)
                        .setConnectTimeoutMs(12_000)
                        .setReadTimeoutMs(15_000)
                )
            )
        )
        .build().apply {
        setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        setHandleAudioBecomingNoisy(true)
        addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
                syncNotification()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        _uiState.update { it.copy(isBuffering = true) }
                    }
                    Player.STATE_READY -> {
                        onlineRetryCount = 0
                        retryJob?.cancel()
                        val currentSettings = _uiState.value.settings
                        val eqOk = equalizerManager.attachToSession(audioSessionId)
                        applyAllAudioEffects(currentSettings)
                        _uiState.update {
                            it.copy(
                                isBuffering = false,
                                durationMs = duration.coerceAtLeast(it.currentTrack?.durationMs ?: 0L),
                                eqSupported = eqOk,
                                audioEffectsSupport = equalizerManager.support,
                                eqBands = equalizerManager.getBands(currentSettings),
                                playbackError = null
                            )
                        }
                        syncNotification()
                    }
                    Player.STATE_ENDED -> {
                        _uiState.update { it.copy(isBuffering = false) }
                        playNextTrackAutomatically()
                    }
                    Player.STATE_IDLE -> {
                        _uiState.update { it.copy(isBuffering = false) }
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val track = _uiState.value.currentTrack
                if (track?.isOnline == true && OnlineNetworkHelper.isNetworkAvailable(appContext) && onlineRetryCount < 1) {
                    onlineRetryCount += 1
                    _uiState.update { it.copy(isBuffering = true, playbackError = null) }
                    retryJob?.cancel()
                    retryJob = viewModelScope.launch {
                        delay(600L)
                        val refreshed = runCatching { onlineDataManager.resolveFreshTrack(track) }.getOrNull()
                        val targetUri = refreshed?.uriString?.takeIf { it.isNotBlank() } ?: track.uriString
                        if (refreshed != null && refreshed.uriString != track.uriString && refreshed.uriString.isNotBlank()) {
                            _uiState.update { state ->
                                state.copy(
                                    currentTrack = state.currentTrack?.let { cur ->
                                        if (cur.id == track.id) cur.copy(uriString = refreshed.uriString) else cur
                                    },
                                    queue = state.queue.map { q ->
                                        if (q.id == track.id) q.copy(uriString = refreshed.uriString) else q
                                    }
                                )
                            }
                        }
                        runCatching {
                            exoPlayer.stop()
                            exoPlayer.clearMediaItems()
                            exoPlayer.setMediaItem(MediaItem.fromUri(targetUri))
                            exoPlayer.prepare()
                            exoPlayer.play()
                        }
                    }
                    return
                }
                _uiState.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        playbackError = if (track?.isOnline == true) {
                            "Online stream unavailable right now. Please try another track."
                        } else {
                            "Could not play this local audio file."
                        }
                    )
                }
                syncNotification()
            }
        })
    }

    private var progressJob: Job? = null
    private var searchJob: Job? = null
    private var retryJob: Job? = null
    private var lyricsJob: Job? = null
    private var lyricsSearchJob: Job? = null
    private var onlineRetryCount: Int = 0

    init {
        val savedSettings = preferences.loadSettings()
        val lastMode = preferences.loadLastMode()
        val country = MusicCountries.byCode(savedSettings.countryCode)
        val favorites = preferences.loadFavoriteIds()
        val safUris = preferences.loadSafFolderUris()
        val playCounts = preferences.loadPlayCounts()
        val recent = preferences.loadRecentlyPlayed().filterNot { it.isOnline && it.isPreview }
        val userPlaylists = preferences.loadUserPlaylists()

        _uiState.update {
            it.copy(
                activeMode = lastMode,
                settings = savedSettings,
                selectedCountry = country,
                favoriteIds = favorites,
                safFolderUris = safUris,
                playCounts = playCounts,
                recentlyPlayed = recent,
                userPlaylists = userPlaylists,
                hasAudioPermission = offlineRepository.hasAudioPermission(),
                eqBands = equalizerManager.getBands(savedSettings),
                audioEffectsSupport = equalizerManager.support,
                activeOnlineProviderName = onlineDataManager.activeProvider?.displayName ?: "None"
            )
        }
        applyAllAudioEffects(savedSettings)

        FazaMusicActionBus.listener = { action ->
            when (action) {
                FazaMusicNotificationHelper.ACTION_TOGGLE_PLAY -> togglePlayPause()
                FazaMusicNotificationHelper.ACTION_NEXT -> playNext()
                FazaMusicNotificationHelper.ACTION_PREV -> playPrevious()
                FazaMusicNotificationHelper.ACTION_CLOSE -> stopAndDismissNotification()
            }
        }

        scanLocalMusic()
        refreshOnlineMusic(force = false)
        startProgressTicker()
    }

    fun requiredAudioPermission(): String = offlineRepository.requiredAudioPermission()

    fun setActiveMode(mode: MusicMode) {
        if (_uiState.value.activeMode == mode) return
        preferences.saveLastMode(mode)
        _uiState.update {
            it.copy(
                activeMode = mode,
                searchQuery = "",
                isSearchActive = false,
                onlineSearchResults = MusicSearchResults()
            )
        }
        if (mode == MusicMode.ONLINE && _uiState.value.onlineHome.trendingSongs.isEmpty()) {
            refreshOnlineMusic(force = false)
        } else if (mode == MusicMode.OFFLINE && _uiState.value.offlineTracks.isEmpty()) {
            scanLocalMusic()
        }
    }

    fun setOfflineTab(tab: OfflineMusicTab) {
        _uiState.update { it.copy(offlineTab = tab) }
    }

    fun setOnlineTab(tab: OnlineMusicTab) {
        _uiState.update { it.copy(onlineTab = tab) }
    }

    fun setSearchActive(active: Boolean) {
        _uiState.update {
            if (!active) {
                searchJob?.cancel()
                it.copy(
                    isSearchActive = false,
                    searchQuery = "",
                    onlineSearchResults = MusicSearchResults()
                )
            } else {
                it.copy(isSearchActive = true)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        if (_uiState.value.activeMode == MusicMode.ONLINE) {
            searchJob?.cancel()
            val trimmed = query.trim()
            if (trimmed.isEmpty()) {
                _uiState.update { it.copy(onlineSearchResults = MusicSearchResults()) }
                return
            }
            triggerOnlineSearch(trimmed, debounceMs = 420L)
        }
    }

    fun retryOnlineSearch() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isEmpty()) return
        triggerOnlineSearch(query, debounceMs = 0L)
    }

    private fun triggerOnlineSearch(
        query: String,
        debounceMs: Long
    ) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    onlineSearchResults = it.onlineSearchResults.copy(
                        query = query,
                        isLoading = true,
                        error = null
                    )
                )
            }
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            val results = onlineDataManager.search(
                query = query,
                countryCode = _uiState.value.selectedCountry.code
            )
            _uiState.update { it.copy(onlineSearchResults = results) }
        }
    }

    fun downloadTrack(track: MusicTrack) {
        if (!track.isDownloadable) {
            Toast.makeText(appContext, "Download not authorized for this source.", Toast.LENGTH_SHORT).show()
            return
        }
        val existing = _uiState.value.trackDownloads[track.id]
        if (existing?.status == MusicTrackDownloadStatus.DOWNLOADING) {
            Toast.makeText(appContext, "Download already in progress.", Toast.LENGTH_SHORT).show()
            return
        }
        _uiState.update { state ->
            state.copy(
                trackDownloads = state.trackDownloads + (
                    track.id to MusicDownloadProgress(
                        trackId = track.id,
                        status = MusicTrackDownloadStatus.DOWNLOADING
                    )
                )
            )
        }
        viewModelScope.launch {
            val result = trackDownloader.downloadTrack(
                track = track,
                safFolderUris = _uiState.value.safFolderUris,
                onProgress = { progress ->
                    _uiState.update { state ->
                        state.copy(trackDownloads = state.trackDownloads + (track.id to progress))
                    }
                }
            )
            when (result) {
                is MusicDownloadResult.Success -> {
                    Toast.makeText(
                        appContext,
                        "Saved \"${result.displayName}\" to ${result.savedLocation}",
                        Toast.LENGTH_SHORT
                    ).show()
                    scanLocalMusic()
                }
                is MusicDownloadResult.AlreadyExists -> {
                    _uiState.update { state ->
                        state.copy(
                            trackDownloads = state.trackDownloads + (
                                track.id to MusicDownloadProgress(
                                    trackId = track.id,
                                    status = MusicTrackDownloadStatus.COMPLETED
                                )
                            )
                        )
                    }
                    Toast.makeText(
                        appContext,
                        "Already downloaded: ${result.displayName}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                is MusicDownloadResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            trackDownloads = state.trackDownloads + (
                                track.id to MusicDownloadProgress(
                                    trackId = track.id,
                                    status = MusicTrackDownloadStatus.FAILED,
                                    errorMessage = result.message
                                )
                            )
                        )
                    }
                    Toast.makeText(appContext, result.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun scanLocalMusic() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val snapshot = offlineRepository.scanOfflineLibrary(_uiState.value.safFolderUris)
            _uiState.update { state ->
                val playlists = offlineRepository.buildRecommendedPlaylists(
                    allOfflineTracks = snapshot.tracks,
                    recentlyPlayedOffline = state.recentlyPlayedOffline,
                    mostPlayedOffline = snapshot.tracks
                        .map { it.copy(playCount = state.playCounts[it.id] ?: 0) }
                        .filter { it.playCount > 0 }
                        .sortedByDescending { it.playCount },
                    favoriteIds = state.favoriteIds
                )
                state.copy(
                    hasAudioPermission = snapshot.hasMediaPermission,
                    offlineTracks = snapshot.tracks,
                    offlineRecentlyAdded = snapshot.recentlyAdded,
                    offlineAlbums = snapshot.albums,
                    offlineArtists = snapshot.artists,
                    offlineFolders = snapshot.folders,
                    offlinePlaylists = playlists,
                    isScanning = false
                )
            }
        }
    }

    fun addSafFolder(treeUri: Uri) {
        runCatching {
            val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            appContext.contentResolver.takePersistableUriPermission(treeUri, rwFlags)
        }.onFailure {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        val updated = _uiState.value.safFolderUris + treeUri.toString()
        preferences.saveSafFolderUris(updated)
        _uiState.update { it.copy(safFolderUris = updated) }
        scanLocalMusic()
    }

    fun removeSafFolder(treeUriStr: String) {
        val updated = _uiState.value.safFolderUris - treeUriStr
        preferences.saveSafFolderUris(updated)
        _uiState.update { it.copy(safFolderUris = updated) }
        scanLocalMusic()
    }

    fun refreshOnlineMusic(force: Boolean = false) {
        val countryCode = _uiState.value.selectedCountry.code
        viewModelScope.launch {
            _uiState.update { it.copy(onlineLoadState = OnlineLoadState.Loading) }
            when (val result = onlineDataManager.fetchHomeContent(countryCode, forceRefresh = force)) {
                is OnlineFetchResult.Success -> {
                    _uiState.update {
                        it.copy(
                            onlineHome = result.data,
                            onlineLoadState = OnlineLoadState.Success(isFromCache = result.isFromCache)
                        )
                    }
                }
                is OnlineFetchResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            onlineLoadState = OnlineLoadState.Error(
                                message = result.message,
                                isOffline = result.isOffline
                            )
                        )
                    }
                }
            }
        }
    }

    fun openOnlineAlbum(album: MusicAlbum) {
        _uiState.update {
            it.copy(
                selectedOnlineAlbum = album,
                selectedOnlineAlbumTracks = album.tracks,
                isLoadingOnlineAlbum = album.tracks.isEmpty(),
                onlineAlbumError = null
            )
        }
        if (album.tracks.isNotEmpty()) return
        viewModelScope.launch {
            when (val res = onlineDataManager.fetchAlbumTracks(album.id, _uiState.value.selectedCountry.code)) {
                is OnlineFetchResult.Success -> {
                    _uiState.update {
                        it.copy(
                            selectedOnlineAlbumTracks = res.data,
                            isLoadingOnlineAlbum = false,
                            onlineAlbumError = null
                        )
                    }
                }
                is OnlineFetchResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoadingOnlineAlbum = false,
                            onlineAlbumError = res.message
                        )
                    }
                }
            }
        }
    }

    fun closeOnlineAlbum() {
        _uiState.update {
            it.copy(
                selectedOnlineAlbum = null,
                selectedOnlineAlbumTracks = emptyList(),
                isLoadingOnlineAlbum = false,
                onlineAlbumError = null
            )
        }
    }

    fun openOnlineArtist(artist: MusicArtist) {
        _uiState.update {
            it.copy(
                selectedOnlineArtist = artist,
                isLoadingOnlineArtist = true,
                onlineArtistError = null
            )
        }
        viewModelScope.launch {
            when (val res = onlineDataManager.fetchArtistDetails(artist, _uiState.value.selectedCountry.code)) {
                is OnlineFetchResult.Success -> {
                    _uiState.update {
                        it.copy(
                            selectedOnlineArtist = res.data,
                            isLoadingOnlineArtist = false,
                            onlineArtistError = null
                        )
                    }
                }
                is OnlineFetchResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoadingOnlineArtist = false,
                            onlineArtistError = res.message
                        )
                    }
                }
            }
        }
    }

    fun closeOnlineArtist() {
        _uiState.update {
            it.copy(
                selectedOnlineArtist = null,
                isLoadingOnlineArtist = false,
                onlineArtistError = null
            )
        }
    }

    fun setShowNowPlayingSheet(show: Boolean) {
        _uiState.update { it.copy(showNowPlayingSheet = show) }
    }

    fun playTrack(track: MusicTrack, newQueue: List<MusicTrack>? = null) {
        if (track.uriString.isBlank()) {
            _uiState.update {
                it.copy(
                    currentTrack = track,
                    playbackError = "Direct stream unavailable for this track."
                )
            }
            Toast.makeText(appContext, "Stream unavailable for this track", Toast.LENGTH_SHORT).show()
            return
        }

        val currentQueue = newQueue ?: run {
            val existing = _uiState.value.queue
            if (existing.any { it.id == track.id }) existing else listOf(track) + existing
        }
        val index = currentQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        val now = System.currentTimeMillis()
        val updatedCount = (_uiState.value.playCounts[track.id] ?: 0) + 1
        val recordedTrack = track.copy(playCount = updatedCount, lastPlayedAtMs = now)

        val updatedCounts = _uiState.value.playCounts.toMutableMap().apply {
            put(track.id, updatedCount)
        }
        val updatedRecent = (listOf(recordedTrack) + _uiState.value.recentlyPlayed.filterNot { it.id == track.id }).take(50)

        preferences.savePlayCounts(updatedCounts)
        preferences.saveRecentlyPlayed(updatedRecent)

        _uiState.update { state ->
            val updatedPlaylists = if (!track.isOnline) {
                offlineRepository.buildRecommendedPlaylists(
                    allOfflineTracks = state.offlineTracks,
                    recentlyPlayedOffline = updatedRecent.filter { !it.isOnline },
                    mostPlayedOffline = state.offlineTracks
                        .map { it.copy(playCount = updatedCounts[it.id] ?: 0) }
                        .filter { it.playCount > 0 }
                        .sortedByDescending { it.playCount },
                    favoriteIds = state.favoriteIds
                )
            } else state.offlinePlaylists

            state.copy(
                currentTrack = recordedTrack,
                queue = currentQueue,
                queueIndex = index,
                isPlaying = true,
                isBuffering = track.isOnline,
                currentPositionMs = 0L,
                durationMs = track.durationMs.coerceAtLeast(0L),
                playbackError = null,
                playCounts = updatedCounts,
                recentlyPlayed = updatedRecent,
                offlinePlaylists = updatedPlaylists
            )
        }

        onlineRetryCount = 0
        retryJob?.cancel()
        runCatching {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.setMediaItem(MediaItem.fromUri(track.uriString))
            exoPlayer.prepare()
            exoPlayer.play()
        }
        syncNotification()
        fetchLyricsForTrack(recordedTrack)
    }

    fun togglePlayPause() {
        val state = _uiState.value
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.playbackState == Player.STATE_IDLE || exoPlayer.currentMediaItem == null) {
                state.currentTrack?.let { playTrack(it, state.queue.ifEmpty { null }) }
            } else {
                exoPlayer.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        exoPlayer.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.update { it.copy(currentPositionMs = positionMs.coerceAtLeast(0L)) }
        syncNotification()
    }

    fun stopPlayback() {
        retryJob?.cancel()
        runCatching {
            exoPlayer.stop()
            exoPlayer.seekTo(0L)
        }
        notificationHelper.cancel()
        _uiState.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                currentPositionMs = 0L,
                playbackError = null
            )
        }
    }

    fun retryCurrentTrack() {
        val current = _uiState.value.currentTrack ?: return
        playTrack(current, _uiState.value.queue.ifEmpty { null })
    }

    fun playNext() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return
        val playable = state.queue.filter { it.uriString.isNotBlank() }
        if (playable.isEmpty()) return
        val nextIdx = if (state.isShuffleEnabled && state.queue.size > 1) {
            var pick = state.queue.indices.random()
            if (pick == state.queueIndex) pick = (pick + 1) % state.queue.size
            pick
        } else {
            (state.queueIndex + 1) % state.queue.size
        }
        playTrack(state.queue[nextIdx], state.queue)
    }

    fun playPrevious() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return
        if (exoPlayer.currentPosition > 3500L) {
            seekTo(0L)
            return
        }
        val prevIdx = if (state.queueIndex > 0) state.queueIndex - 1 else state.queue.lastIndex
        playTrack(state.queue[prevIdx], state.queue)
    }

    private fun playNextTrackAutomatically() {
        val state = _uiState.value
        if (state.repeatMode == MusicRepeatMode.ONE) {
            state.currentTrack?.let { playTrack(it, state.queue) }
            return
        }
        if (state.queueIndex < state.queue.lastIndex || state.repeatMode == MusicRepeatMode.ALL) {
            playNext()
        } else {
            _uiState.update { it.copy(isPlaying = false, currentPositionMs = 0L) }
            syncNotification()
        }
    }

    fun toggleRepeatMode() {
        _uiState.update {
            val next = when (it.repeatMode) {
                MusicRepeatMode.OFF -> MusicRepeatMode.ALL
                MusicRepeatMode.ALL -> MusicRepeatMode.ONE
                MusicRepeatMode.ONE -> MusicRepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(isShuffleEnabled = !it.isShuffleEnabled) }
    }

    fun toggleFavorite(trackId: String) {
        val updated = _uiState.value.favoriteIds.toMutableSet()
        if (trackId in updated) updated.remove(trackId) else updated.add(trackId)
        preferences.saveFavoriteIds(updated)
        _uiState.update { state ->
            val updatedPlaylists = offlineRepository.buildRecommendedPlaylists(
                allOfflineTracks = state.offlineTracks,
                recentlyPlayedOffline = state.recentlyPlayedOffline,
                mostPlayedOffline = state.mostPlayedOffline,
                favoriteIds = updated
            )
            state.copy(favoriteIds = updated, offlinePlaylists = updatedPlaylists)
        }
    }

    fun requestAddToPlaylist(track: MusicTrack) {
        _uiState.update { it.copy(playlistTargetTrack = track) }
    }

    fun dismissPlaylistSheet() {
        _uiState.update { it.copy(playlistTargetTrack = null) }
    }

    fun createPlaylistAndAddTrack(name: String, track: MusicTrack) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val newPlaylist = MusicPlaylist(
            id = "user_pl_${System.currentTimeMillis()}",
            name = trimmed,
            subtitle = "1 song",
            coverEmoji = "♪",
            artworkUri = track.artworkUri,
            tracks = listOf(track)
        )
        val updated = listOf(newPlaylist) + _uiState.value.userPlaylists
        preferences.saveUserPlaylists(updated)
        _uiState.update { it.copy(userPlaylists = updated, playlistTargetTrack = null) }
        Toast.makeText(appContext, "Saved to \"$trimmed\"", Toast.LENGTH_SHORT).show()
    }

    fun addTrackToPlaylist(playlistId: String, track: MusicTrack) {
        var playlistName = ""
        val updated = _uiState.value.userPlaylists.map { pl ->
            if (pl.id == playlistId) {
                playlistName = pl.name
                if (pl.tracks.any { it.id == track.id }) {
                    pl
                } else {
                    val newTracks = pl.tracks + track
                    pl.copy(
                        tracks = newTracks,
                        subtitle = "${newTracks.size} song${if (newTracks.size == 1) "" else "s"}",
                        artworkUri = pl.artworkUri ?: track.artworkUri
                    )
                }
            } else pl
        }
        preferences.saveUserPlaylists(updated)
        _uiState.update { it.copy(userPlaylists = updated, playlistTargetTrack = null) }
        if (playlistName.isNotBlank()) {
            Toast.makeText(appContext, "Added to \"$playlistName\"", Toast.LENGTH_SHORT).show()
        }
    }

    // Queue management
    fun addToQueue(track: MusicTrack) {
        _uiState.update { state ->
            if (state.queue.any { it.id == track.id }) {
                state
            } else {
                state.copy(queue = state.queue + track)
            }
        }
        Toast.makeText(appContext, "Added to queue", Toast.LENGTH_SHORT).show()
    }

    fun playNextInQueue(track: MusicTrack) {
        _uiState.update { state ->
            val mutable = state.queue.filterNot { it.id == track.id }.toMutableList()
            val insertAt = (state.queueIndex + 1).coerceIn(0, mutable.size)
            mutable.add(insertAt, track)
            state.copy(queue = mutable)
        }
        Toast.makeText(appContext, "Will play next", Toast.LENGTH_SHORT).show()
    }

    fun removeFromQueue(index: Int) {
        _uiState.update { state ->
            if (index !in state.queue.indices) return@update state
            val mutable = state.queue.toMutableList()
            mutable.removeAt(index)
            val newIndex = when {
                mutable.isEmpty() -> 0
                index < state.queueIndex -> (state.queueIndex - 1).coerceAtLeast(0)
                state.queueIndex >= mutable.size -> mutable.lastIndex
                else -> state.queueIndex
            }
            state.copy(queue = mutable, queueIndex = newIndex)
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            if (fromIndex !in state.queue.indices || toIndex !in state.queue.indices || fromIndex == toIndex) {
                return@update state
            }
            val mutable = state.queue.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            val newCurrentIndex = mutable.indexOfFirst { it.id == state.currentTrack?.id }.coerceAtLeast(0)
            state.copy(queue = mutable, queueIndex = newCurrentIndex)
        }
    }

    fun clearQueue() {
        val current = _uiState.value.currentTrack
        _uiState.update {
            it.copy(
                queue = if (current != null) listOf(current) else emptyList(),
                queueIndex = 0
            )
        }
    }

    // Settings
    fun updateDefaultMode(mode: MusicMode) {
        val updated = _uiState.value.settings.copy(defaultMode = mode)
        preferences.saveSettings(updated)
        preferences.saveLastMode(mode)
        _uiState.update { it.copy(settings = updated, activeMode = mode) }
    }

    fun updateCountry(country: MusicCountry) {
        val updated = _uiState.value.settings.copy(countryCode = country.code)
        preferences.saveSettings(updated)
        _uiState.update {
            it.copy(
                settings = updated,
                selectedCountry = country,
                onlineHome = OnlineHomeContent(countryCode = country.code)
            )
        }
        refreshOnlineMusic(force = true)
    }

    fun updateAudioQuality(quality: AudioQualityOption) {
        val updated = _uiState.value.settings.copy(audioQuality = quality)
        preferences.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun updateBackgroundPlayback(enabled: Boolean) {
        val updated = _uiState.value.settings.copy(backgroundPlaybackEnabled = enabled)
        preferences.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
        syncNotification()
    }

    @OptIn(UnstableApi::class)
    private fun applyAllAudioEffects(settings: MusicSettings) {
        equalizerManager.applySettings(settings)
        balanceAudioProcessor.updateParams(
            enabled = settings.eqEnabled,
            balance = settings.eqBalance,
            preampDb = settings.eqPreampDb,
            hardwareLoudnessHandlesBoost = equalizerManager.support.loudnessSupported
        )
    }

    private fun commitEqSettings(updated: MusicSettings) {
        preferences.saveSettings(updated)
        applyAllAudioEffects(updated)
        _uiState.update {
            it.copy(
                settings = updated,
                eqBands = equalizerManager.getBands(updated),
                eqSupported = equalizerManager.isSupported,
                audioEffectsSupport = equalizerManager.support
            )
        }
    }

    fun updateEqEnabled(enabled: Boolean) {
        commitEqSettings(_uiState.value.settings.copy(eqEnabled = enabled))
    }

    fun updateEqPreset(preset: MusicEqPreset) {
        val current = _uiState.value.settings
        val levels = if (preset == MusicEqPreset.CUSTOM) {
            List(10) { idx -> current.eqBandLevels.getOrElse(idx) { 0 } }
        } else {
            preset.dbValues.map { it * 100 }
        }
        commitEqSettings(
            current.copy(
                eqEnabled = true,
                eqPreset = preset,
                eqBandLevels = levels
            )
        )
    }

    fun updateEqBand(index: Int, levelMb: Int) {
        val current = _uiState.value.settings
        val baseLevels = if (current.eqPreset == MusicEqPreset.CUSTOM) {
            List(10) { idx -> current.eqBandLevels.getOrElse(idx) { 0 } }.toMutableList()
        } else {
            current.eqPreset.dbValues.map { it * 100 }.toMutableList()
        }
        if (index in baseLevels.indices) {
            baseLevels[index] = levelMb.coerceIn(-1200, 1200)
        }
        commitEqSettings(
            current.copy(
                eqEnabled = true,
                eqPreset = MusicEqPreset.CUSTOM,
                eqBandLevels = baseLevels
            )
        )
    }

    fun updateBassBoost(strength: Int) {
        commitEqSettings(
            _uiState.value.settings.copy(
                eqEnabled = true,
                eqBassBoostStrength = strength.coerceIn(0, 1000)
            )
        )
    }

    fun updateVirtualizer(strength: Int) {
        commitEqSettings(
            _uiState.value.settings.copy(
                eqEnabled = true,
                eqVirtualizerStrength = strength.coerceIn(0, 1000)
            )
        )
    }

    fun updateBalance(balance: Float) {
        commitEqSettings(
            _uiState.value.settings.copy(
                eqEnabled = true,
                eqBalance = balance.coerceIn(-1f, 1f)
            )
        )
    }

    fun updatePreamp(db: Float) {
        commitEqSettings(
            _uiState.value.settings.copy(
                eqEnabled = true,
                eqPreampDb = db.coerceIn(-12f, 12f)
            )
        )
    }

    fun resetEqualizer() {
        val current = _uiState.value.settings
        val updated = current.copy(
            eqEnabled = false,
            eqPreset = MusicEqPreset.NORMAL,
            eqBandLevels = List(10) { 0 },
            eqBassBoostStrength = 0,
            eqVirtualizerStrength = 0,
            eqBalance = 0f,
            eqPreampDb = 0f
        )
        commitEqSettings(updated)
        Toast.makeText(appContext, "Equalizer reset to defaults", Toast.LENGTH_SHORT).show()
    }

    fun clearHistory() {
        preferences.clearHistory()
        _uiState.update { state ->
            val playlists = offlineRepository.buildRecommendedPlaylists(
                allOfflineTracks = state.offlineTracks,
                recentlyPlayedOffline = emptyList(),
                mostPlayedOffline = emptyList(),
                favoriteIds = state.favoriteIds
            )
            state.copy(
                recentlyPlayed = emptyList(),
                playCounts = emptyMap(),
                offlinePlaylists = playlists
            )
        }
        Toast.makeText(appContext, "Recently played history cleared", Toast.LENGTH_SHORT).show()
    }

    fun resetSettings() {
        val defaults = preferences.resetSettings()
        val defaultCountry = MusicCountries.byCode(defaults.countryCode)
        applyAllAudioEffects(defaults)
        _uiState.update {
            it.copy(
                settings = defaults,
                selectedCountry = defaultCountry,
                activeMode = defaults.defaultMode,
                eqBands = equalizerManager.getBands(defaults),
                audioEffectsSupport = equalizerManager.support
            )
        }
        refreshOnlineMusic(force = true)
        Toast.makeText(appContext, "FAZA Music settings reset", Toast.LENGTH_SHORT).show()
    }

    fun onAppBackgrounded() {
        if (!_uiState.value.settings.backgroundPlaybackEnabled && exoPlayer.isPlaying) {
            exoPlayer.pause()
        }
    }

    private fun stopAndDismissNotification() {
        exoPlayer.pause()
        _uiState.update { it.copy(isPlaying = false) }
        notificationHelper.cancel()
    }

    fun clearMiniPlayer() {
        runCatching {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
        equalizerManager.release()
        notificationHelper.cancel()
        _uiState.update {
            it.copy(
                currentTrack = null,
                isPlaying = false,
                isBuffering = false,
                currentPositionMs = 0L,
                durationMs = 0L,
                playbackError = null,
                showNowPlayingSheet = false
            )
        }
    }

    private fun syncNotification() {
        val state = _uiState.value
        val shouldShow = state.currentTrack != null &&
            (state.isPlaying || state.settings.backgroundPlaybackEnabled)
        notificationHelper.updateNotification(
            track = state.currentTrack,
            isPlaying = state.isPlaying,
            positionMs = state.currentPositionMs,
            durationMs = state.durationMs,
            showNotification = shouldShow && state.currentTrack != null
        )
    }

    private fun startProgressTicker() {
        progressJob = viewModelScope.launch {
            while (true) {
                if (exoPlayer.isPlaying) {
                    _uiState.update {
                        it.copy(
                            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                            durationMs = exoPlayer.duration.coerceAtLeast(it.currentTrack?.durationMs ?: 0L)
                        )
                    }
                }
                delay(300L)
            }
        }
    }

    private fun fetchLyricsForTrack(track: MusicTrack) {
        lyricsJob?.cancel()
        lyricsSearchJob?.cancel()
        _uiState.update {
            it.copy(
                lyricsState = LyricsUiState.Loading,
                lyricsSearchResults = emptyList(),
                isSearchingLyrics = false,
                lyricsSearchError = null
            )
        }
        lyricsJob = viewModelScope.launch {
            val result = lrcLibRepository.fetchLyricsForTrack(
                title = track.title,
                artist = track.artist,
                album = track.album,
                durationMs = track.durationMs
            )
            _uiState.update { it.copy(lyricsState = result) }
        }
    }

    fun refreshCurrentLyrics() {
        val current = _uiState.value.currentTrack ?: return
        fetchLyricsForTrack(current)
    }

    fun searchLyrics(query: String) {
        lyricsSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update {
                it.copy(
                    lyricsSearchResults = emptyList(),
                    isSearchingLyrics = false,
                    lyricsSearchError = null
                )
            }
            return
        }
        lyricsSearchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingLyrics = true, lyricsSearchError = null) }
            delay(380L)
            val result = lrcLibRepository.searchLyrics(trimmed)
            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            lyricsSearchResults = list,
                            isSearchingLyrics = false,
                            lyricsSearchError = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSearchingLyrics = false,
                            lyricsSearchError = err.localizedMessage ?: "Failed to search LRCLIB."
                        )
                    }
                }
            )
        }
    }

    fun selectLyricsResult(lyrics: LrcLibLyrics) {
        _uiState.update {
            it.copy(
                lyricsState = LyricsUiState.Loaded(lyrics),
                lyricsSearchResults = emptyList(),
                isSearchingLyrics = false,
                lyricsSearchError = null
            )
        }
    }

    fun clearLyricsSearch() {
        lyricsSearchJob?.cancel()
        _uiState.update {
            it.copy(
                lyricsSearchResults = emptyList(),
                isSearchingLyrics = false,
                lyricsSearchError = null
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        FazaMusicActionBus.listener = null
        progressJob?.cancel()
        searchJob?.cancel()
        retryJob?.cancel()
        lyricsJob?.cancel()
        lyricsSearchJob?.cancel()
        equalizerManager.release()
        notificationHelper.release()
        exoPlayer.release()
    }
}
