package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.calendar.CalendarFilterType
import com.example.data.local.FazaDatabase
import com.example.data.local.PlaybackHistoryEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.VideoBookmarkEntity
import com.example.data.model.AccentPreset
import com.example.data.model.AppSettings
import com.example.data.model.BreakSettings
import com.example.data.model.HwSettings
import com.example.data.model.PlayerUiSettings
import com.example.data.model.SubtitleStylePreset
import com.example.data.model.ThemeMode
import com.example.data.model.UpdateInfo
import com.example.data.model.VideoEqualizerSettings
import com.example.data.model.VideoFolder
import com.example.data.model.VideoItem
import com.example.data.repository.MediaLibraryRepository
import com.example.data.repository.UpdateRepository
import com.example.data.repository.VideoBookmarkRepository
import com.example.photos.PhotoAlbum
import com.example.photos.PhotoLibraryRepository
import com.example.util.AndroidCompatHelper
import com.example.util.ApkDownloadState
import com.example.util.AppUpdateDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "FazaViewModel"

data class PlaybackSession(
    val playlist: List<VideoItem>,
    val startIndex: Int,
    val resumePositionMs: Long = 0L
)

class FazaViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val settingsStore = SettingsDataStore(appContext)
    private val database = FazaDatabase.getInstance(appContext)
    private val historyDao = database.playbackHistoryDao()
    private val bookmarkRepo = VideoBookmarkRepository(database.videoBookmarkDao())
    private val mediaRepo = MediaLibraryRepository(appContext)
    private val photoRepo = PhotoLibraryRepository(appContext)
    private val updateRepo = UpdateRepository()
    private val updateDownloader = AppUpdateDownloader(appContext)

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppSettings()
        )

    val recentVideos: StateFlow<List<PlaybackHistoryEntity>> = historyDao.observeRecentVideos()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allBookmarks: StateFlow<List<VideoBookmarkEntity>> = bookmarkRepo.observeAllBookmarks()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val watchedCount: StateFlow<Int> = historyDao.observeWatchedCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val totalWatchedMs: StateFlow<Long> = historyDao.observeTotalWatchedMs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0L
        )

    private val _folders = MutableStateFlow<List<VideoFolder>>(emptyList())
    val folders: StateFlow<List<VideoFolder>> = _folders.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _photoAlbums = MutableStateFlow<List<PhotoAlbum>>(emptyList())
    val photoAlbums: StateFlow<List<PhotoAlbum>> = _photoAlbums.asStateFlow()

    private val _isScanningPhotos = MutableStateFlow(false)
    val isScanningPhotos: StateFlow<Boolean> = _isScanningPhotos.asStateFlow()

    private var hasCompletedInitialPhotoScan = false

    private val _hasVideoPermission = MutableStateFlow(checkVideoPermission())
    val hasVideoPermission: StateFlow<Boolean> = _hasVideoPermission.asStateFlow()

    private val _hasPhotoPermission = MutableStateFlow(checkPhotoPermission())
    val hasPhotoPermission: StateFlow<Boolean> = _hasPhotoPermission.asStateFlow()

    private val _activeSession = MutableStateFlow<PlaybackSession?>(null)
    val activeSession: StateFlow<PlaybackSession?> = _activeSession.asStateFlow()

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _updateInfo = MutableStateFlow<UpdateInfo?>(null)
    val updateInfo: StateFlow<UpdateInfo?> = _updateInfo.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _showUpdatePopup = MutableStateFlow(false)
    val showUpdatePopup: StateFlow<Boolean> = _showUpdatePopup.asStateFlow()

    private val _apkDownloadState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val apkDownloadState: StateFlow<ApkDownloadState> = _apkDownloadState.asStateFlow()

    private val _showWhatsNewDialog = MutableStateFlow(false)
    val showWhatsNewDialog: StateFlow<Boolean> = _showWhatsNewDialog.asStateFlow()

    private var hasCompletedInitialScan = false
    private var lastSuccessfulUpdateCheckMs = 0L
    private var lastPopupShownVersion: String? = null
    private var downloadPollJob: Job? = null
    private val isCheckingUpdateAtomic = AtomicBoolean(false)
    private var lastRecordedProgressUri: String? = null
    private var lastRecordedProgressAtMs: Long = 0L

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val wasOffline = !_isOnline.value
            _isOnline.value = true
            if (wasOffline) {
                checkForUpdatesIfStale(forceIfNeverChecked = true)
            }
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentConnectivity()
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val wasOffline = !_isOnline.value
            _isOnline.value = online
            if (online && wasOffline) {
                checkForUpdatesIfStale(forceIfNeverChecked = true)
            }
        }
    }

    init {
        registerConnectivityCallback()
        viewModelScope.launch {
            val initialSettings = settingsStore.settingsFlow.first()
            _hasVideoPermission.value = checkVideoPermission()
            _hasPhotoPermission.value = checkPhotoPermission()

            if (initialSettings.onboardingCompleted &&
                initialSettings.lastSeenWhatsNewVersionCode < BuildConfig.VERSION_CODE
            ) {
                _showWhatsNewDialog.value = true
            }

            if (_hasVideoPermission.value || initialSettings.savedFolderUris.isNotEmpty()) {
                scanLibrary(force = false)
            }

            if (_hasPhotoPermission.value ||
                initialSettings.savedPhotoFolderUris.isNotEmpty() ||
                initialSettings.savedPickedPhotoUris.isNotEmpty()
            ) {
                scanPhotos(force = false)
            }

            // Quietly check for updates on launch if online
            if (_isOnline.value) {
                checkForUpdates(showPopupIfAvailable = true)
            }
        }
    }

    private fun registerConnectivityCallback() {
        runCatching {
            // registerDefaultNetworkCallback is available natively on Android 7.0 (API 24) through Android 17 (API 37+)
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
        }.onFailure {
            runCatching {
                val req = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                connectivityManager.registerNetworkCallback(req, networkCallback)
            }
        }
    }

    private fun checkCurrentConnectivity(): Boolean {
        return runCatching {
            val active = connectivityManager.activeNetwork ?: return false
            val caps = connectivityManager.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    fun checkVideoPermission(): Boolean = AndroidCompatHelper.hasVideoLibraryAccess(appContext)

    fun checkPhotoPermission(): Boolean = AndroidCompatHelper.hasPhotoLibraryAccess(appContext)

    fun refreshPermissionAndScan() {
        val granted = checkVideoPermission()
        _hasVideoPermission.value = granted
        scanLibrary(force = true)
    }

    fun refreshPhotoPermissionAndScan() {
        val granted = checkPhotoPermission()
        _hasPhotoPermission.value = granted
        scanPhotos(force = true)
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsStore.setOnboardingCompleted(true)
            settingsStore.setLastSeenWhatsNewVersionCode(BuildConfig.VERSION_CODE)
            _hasVideoPermission.value = checkVideoPermission()
            scanLibrary(force = true)
        }
    }

    fun completeGestureTutorial() {
        viewModelScope.launch {
            settingsStore.setGestureTutorialCompleted(true)
        }
    }

    fun scanLibrary(force: Boolean = false) {
        if (_isScanning.value) return
        if (!force && hasCompletedInitialScan) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val currentSettings = settingsStore.settingsFlow.first()
                val includeMediaStore = checkVideoPermission()
                _hasVideoPermission.value = includeMediaStore
                val scanned = mediaRepo.scanAllFolders(
                    includeMediaStore = includeMediaStore,
                    safTreeUris = currentSettings.savedFolderUris
                )
                _folders.value = scanned
                hasCompletedInitialScan = true
            } catch (e: Exception) {
                Log.e(TAG, "Failed scanning device videos", e)
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun addSafFolder(treeUri: Uri) {
        viewModelScope.launch {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            settingsStore.addSavedFolderUri(treeUri.toString())
            scanLibrary(force = true)
        }
    }

    fun removeSafFolder(treeUriString: String) {
        viewModelScope.launch {
            settingsStore.removeSavedFolderUri(treeUriString)
            scanLibrary(force = true)
        }
    }

    fun scanPhotos(force: Boolean = false) {
        if (_isScanningPhotos.value) return
        if (!force && hasCompletedInitialPhotoScan) return
        viewModelScope.launch {
            _isScanningPhotos.value = true
            try {
                val currentSettings = settingsStore.settingsFlow.first()
                val includeMediaStore = checkPhotoPermission()
                _hasPhotoPermission.value = includeMediaStore
                _photoAlbums.value = photoRepo.scanPhotoAlbums(
                    includeMediaStore = includeMediaStore,
                    savedFolderUris = currentSettings.savedPhotoFolderUris,
                    savedPickedUris = currentSettings.savedPickedPhotoUris
                )
                hasCompletedInitialPhotoScan = true
            } catch (e: Exception) {
                Log.e(TAG, "Failed scanning photo library", e)
            } finally {
                _isScanningPhotos.value = false
            }
        }
    }

    fun addPickedPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isScanningPhotos.value = true
            try {
                val imported = photoRepo.importPickedPhotos(uris)
                if (imported.isNotEmpty()) {
                    settingsStore.addSavedPickedPhotoUris(imported)
                }
                val currentSettings = settingsStore.settingsFlow.first()
                val includeMediaStore = checkPhotoPermission()
                _hasPhotoPermission.value = includeMediaStore
                _photoAlbums.value = photoRepo.scanPhotoAlbums(
                    includeMediaStore = includeMediaStore,
                    savedFolderUris = currentSettings.savedPhotoFolderUris,
                    savedPickedUris = currentSettings.savedPickedPhotoUris
                )
                hasCompletedInitialPhotoScan = true
            } catch (e: Exception) {
                Log.e(TAG, "Failed importing picked photos", e)
            } finally {
                _isScanningPhotos.value = false
            }
        }
    }

    fun removePickedPhoto(uriString: String) {
        viewModelScope.launch {
            photoRepo.removePickedPhoto(uriString)
            settingsStore.removeSavedPickedPhotoUri(uriString)
            scanPhotos(force = true)
        }
    }

    fun addPhotoSafFolder(treeUri: Uri) {
        viewModelScope.launch {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            settingsStore.addSavedPhotoFolderUri(treeUri.toString())
            scanPhotos(force = true)
        }
    }

    fun removePhotoSafFolder(treeUriString: String) {
        viewModelScope.launch {
            settingsStore.removeSavedPhotoFolderUri(treeUriString)
            scanPhotos(force = true)
        }
    }

    fun playVideoFromFolder(folder: VideoFolder, videoIndex: Int) {
        if (folder.videos.isEmpty()) return
        val safeIndex = videoIndex.coerceIn(0, folder.videos.lastIndex)
        val target = folder.videos[safeIndex]
        markVideoOpened(target)
        val shouldContinue = settings.value.continueVideoPlaying
        viewModelScope.launch {
            val resumePos = if (shouldContinue) {
                val history = historyDao.getByUri(target.uriString)
                history?.lastPositionMs?.takeIf {
                    target.durationMs <= 0L || it < target.durationMs - 3_000L
                } ?: 0L
            } else {
                0L
            }
            _activeSession.value = PlaybackSession(
                playlist = folder.videos,
                startIndex = safeIndex,
                resumePositionMs = resumePos
            )
        }
    }

    fun playRecentVideo(entry: PlaybackHistoryEntity) {
        val allVideos = _folders.value.flatMap { it.videos }
        val matchingIndex = allVideos.indexOfFirst { it.uriString == entry.uriString }
        val resumePos = if (settings.value.continueVideoPlaying) {
            entry.lastPositionMs.takeIf {
                entry.durationMs <= 0L || it < entry.durationMs - 3_000L
            } ?: 0L
        } else {
            0L
        }

        if (matchingIndex >= 0) {
            val video = allVideos[matchingIndex]
            markVideoOpened(video)
            val folder = _folders.value.firstOrNull { it.id == video.folderId }
            if (folder != null) {
                val idx = folder.videos.indexOfFirst { it.uriString == entry.uriString }.coerceAtLeast(0)
                _activeSession.value = PlaybackSession(
                    playlist = folder.videos,
                    startIndex = idx,
                    resumePositionMs = resumePos
                )
                return
            }
        }

        val standalone = VideoItem(
            id = "recent_${entry.uriString.hashCode()}",
            uriString = entry.uriString,
            title = entry.title,
            displayName = entry.displayName,
            folderId = "recent",
            folderName = entry.folderName,
            durationMs = entry.durationMs,
            sizeBytes = entry.sizeBytes,
            dateAddedSeconds = entry.lastPlayedAtMs / 1000L,
            lastPositionMs = resumePos
        )
        markVideoOpened(standalone)
        _activeSession.value = PlaybackSession(
            playlist = listOf(standalone),
            startIndex = 0,
            resumePositionMs = resumePos
        )
    }

    fun playExternalVideoUri(uri: Uri) {
        val shouldContinue = settings.value.continueVideoPlaying
        viewModelScope.launch {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val item = mediaRepo.resolveSingleVideo(uri)
            markVideoOpened(item)
            val resumePos = if (shouldContinue) {
                val history = historyDao.getByUri(item.uriString)
                history?.lastPositionMs?.takeIf {
                    item.durationMs <= 0L || it < item.durationMs - 3_000L
                } ?: 0L
            } else {
                0L
            }
            _activeSession.value = PlaybackSession(
                playlist = listOf(item),
                startIndex = 0,
                resumePositionMs = resumePos
            )
        }
    }

    fun closePlayer() {
        _activeSession.value = null
    }

    fun recordPlaybackProgress(video: VideoItem, positionMs: Long, durationMs: Long) {
        markVideoOpened(video)
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = historyDao.getByUri(video.uriString)
            val safeDuration = if (durationMs > 0L) durationMs else video.durationMs
            val safePosition = positionMs.coerceAtLeast(0L).let { pos ->
                if (pos == 0L && existing != null && existing.lastPositionMs > 0L) {
                    existing.lastPositionMs
                } else {
                    pos
                }
            }
            val isDuplicateRecentSave = lastRecordedProgressUri == video.uriString &&
                (now - lastRecordedProgressAtMs) < 10_000L
            lastRecordedProgressUri = video.uriString
            lastRecordedProgressAtMs = now
            val nextPlayCount = when {
                existing == null -> 1
                isDuplicateRecentSave -> existing.playCount
                else -> existing.playCount + 1
            }
            historyDao.upsert(
                PlaybackHistoryEntity(
                    uriString = video.uriString,
                    title = video.title,
                    displayName = video.displayName,
                    folderName = video.folderName,
                    durationMs = safeDuration,
                    lastPositionMs = safePosition,
                    lastPlayedAtMs = now,
                    playCount = nextPlayCount,
                    sizeBytes = video.sizeBytes
                )
            )
        }
    }

    fun clearPlaybackHistory() {
        viewModelScope.launch { historyDao.clearAll() }
    }

    // Video timestamp bookmarks
    fun addVideoBookmark(
        video: VideoItem,
        positionMs: Long,
        durationMs: Long,
        label: String = ""
    ) {
        viewModelScope.launch {
            val safeDuration = if (durationMs > 0L) durationMs else video.durationMs
            val safePos = positionMs.coerceAtLeast(0L).let { pos ->
                if (safeDuration > 0L) pos.coerceAtMost(safeDuration) else pos
            }
            bookmarkRepo.addBookmark(
                VideoBookmarkEntity(
                    uriString = video.uriString,
                    videoTitle = video.title,
                    displayName = video.displayName,
                    folderName = video.folderName,
                    positionMs = safePos,
                    durationMs = safeDuration,
                    label = label.trim(),
                    createdAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun renameVideoBookmark(bookmarkId: Long, newLabel: String) {
        viewModelScope.launch {
            bookmarkRepo.renameBookmark(bookmarkId, newLabel.trim())
        }
    }

    fun deleteVideoBookmark(bookmarkId: Long) {
        viewModelScope.launch {
            bookmarkRepo.deleteBookmark(bookmarkId)
        }
    }

    fun clearBookmarksForVideo(uriString: String) {
        viewModelScope.launch {
            bookmarkRepo.deleteAllForVideo(uriString)
        }
    }

    fun playBookmark(bookmark: VideoBookmarkEntity) {
        val targetPos = bookmark.positionMs.coerceAtLeast(0L)
        val allVideos = _folders.value.flatMap { it.videos }
        val matchingVideo = allVideos.firstOrNull { it.uriString == bookmark.uriString }
        if (matchingVideo != null) {
            markVideoOpened(matchingVideo)
            val folder = _folders.value.firstOrNull { it.id == matchingVideo.folderId }
            if (folder != null) {
                val idx = folder.videos.indexOfFirst { it.uriString == bookmark.uriString }.coerceAtLeast(0)
                _activeSession.value = PlaybackSession(
                    playlist = folder.videos,
                    startIndex = idx,
                    resumePositionMs = targetPos
                )
                return
            }
        }

        val standalone = VideoItem(
            id = "bookmark_${bookmark.id}_${bookmark.uriString.hashCode()}",
            uriString = bookmark.uriString,
            title = bookmark.videoTitle,
            displayName = bookmark.displayName,
            folderId = "bookmarks",
            folderName = bookmark.folderName,
            durationMs = bookmark.durationMs,
            sizeBytes = 0L,
            dateAddedSeconds = bookmark.createdAtMs / 1000L,
            lastPositionMs = targetPos
        )
        markVideoOpened(standalone)
        _activeSession.value = PlaybackSession(
            playlist = listOf(standalone),
            startIndex = 0,
            resumePositionMs = targetPos
        )
    }

    // Settings updates
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch { settingsStore.setAccentPreset(preset) }
    }

    fun setDynamicWallpaperAccent(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDynamicWallpaperAccent(enabled) }
    }

    fun setCustomAccentColor(argb: Long) {
        viewModelScope.launch { settingsStore.setCustomAccentColor(argb) }
    }

    fun setProfileName(name: String) {
        viewModelScope.launch { settingsStore.setProfileName(name) }
    }

    fun setProfileCalendarFilter(filter: CalendarFilterType) {
        viewModelScope.launch { settingsStore.setProfileCalendarFilter(filter) }
    }

    fun setNewTagPeriodDays(days: Int) {
        viewModelScope.launch { settingsStore.setNewTagPeriodDays(days) }
    }

    fun markFolderOpened(folder: VideoFolder) {
        val seenKey = folder.newTagSeenKey()
        if (seenKey in settings.value.seenNewFolderKeys) return
        viewModelScope.launch {
            settingsStore.markNewFolderSeen(folderId = folder.id, seenKey = seenKey)
        }
    }

    fun markVideoOpened(video: VideoItem) {
        val matchedLibraryVideo = _folders.value
            .asSequence()
            .flatMap { it.videos.asSequence() }
            .firstOrNull { it.uriString == video.uriString }
        val targetVideo = matchedLibraryVideo ?: video
        val seenKey = targetVideo.newTagSeenKey()
        if (seenKey in settings.value.seenNewVideoKeys) return
        viewModelScope.launch {
            settingsStore.markNewVideoSeen(uriString = targetVideo.uriString, seenKey = seenKey)
        }
    }

    fun setContinueVideoPlaying(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setContinueVideoPlaying(enabled) }
    }

    fun setContinueAudioPlaying(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setContinueAudioPlaying(enabled) }
    }

    fun setContinueVideoDuringCall(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setContinueVideoDuringCall(enabled) }
    }

    fun setContinueAudioDuringCall(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setContinueAudioDuringCall(enabled) }
    }

    fun saveProfilePhoto(sourceUri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val destFile = File(appContext.filesDir, "faza_profile_avatar_${System.currentTimeMillis()}.jpg")
                    // Clean up previous avatar files
                    appContext.filesDir.listFiles()?.filter { it.name.startsWith("faza_profile_avatar_") }
                        ?.forEach { it.delete() }
                    appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    destFile.absolutePath
                }.getOrNull()
            }
            if (savedPath != null) {
                settingsStore.setProfileAvatarPath(savedPath)
            }
        }
    }

    fun removeProfilePhoto() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                appContext.filesDir.listFiles()?.filter { it.name.startsWith("faza_profile_avatar_") }
                    ?.forEach { it.delete() }
            }
            settingsStore.setProfileAvatarPath(null)
        }
    }

    fun updatePlayerUi(ui: PlayerUiSettings) {
        viewModelScope.launch { settingsStore.updatePlayerUi(ui) }
    }

    fun setSubtitleStyle(style: SubtitleStylePreset) {
        viewModelScope.launch { settingsStore.setSubtitleStyle(style) }
    }

    fun saveChannelIconPng(sourceUri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = appContext.contentResolver.getType(sourceUri)?.lowercase().orEmpty()
                    val isPngMime = mime.isEmpty() || mime == "image/png" || sourceUri.toString().lowercase().endsWith(".png")
                    if (!isPngMime) return@runCatching null

                    val destFile = File(appContext.filesDir, "faza_channel_icon_${System.currentTimeMillis()}.png")
                    appContext.filesDir.listFiles()
                        ?.filter { it.name.startsWith("faza_channel_icon_") }
                        ?.forEach { it.delete() }
                    appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
                }.getOrNull()
            }
            if (savedPath != null) {
                settingsStore.setChannelCustomIconPath(savedPath)
            }
        }
    }

    fun resetChannelIcon() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                appContext.filesDir.listFiles()
                    ?.filter { it.name.startsWith("faza_channel_icon_") }
                    ?.forEach { it.delete() }
            }
            settingsStore.setChannelCustomIconPath(null)
        }
    }

    fun updateBreakSettings(breakSettings: BreakSettings) {
        viewModelScope.launch { settingsStore.updateBreakSettings(breakSettings) }
    }

    fun updateHwSettings(hwSettings: HwSettings) {
        viewModelScope.launch { settingsStore.updateHwSettings(hwSettings) }
    }

    fun updateVideoEqualizer(eqSettings: VideoEqualizerSettings) {
        viewModelScope.launch { settingsStore.updateVideoEqualizer(eqSettings) }
    }

    fun checkForUpdatesIfStale(forceIfNeverChecked: Boolean = false) {
        if (!_isOnline.value || _isCheckingUpdate.value) return
        val now = System.currentTimeMillis()
        val staleWindowMs = 10L * 60L * 1000L // 10 minutes
        val neverSucceeded = lastSuccessfulUpdateCheckMs == 0L
        if ((forceIfNeverChecked && neverSucceeded) || (now - lastSuccessfulUpdateCheckMs >= staleWindowMs)) {
            checkForUpdates(showPopupIfAvailable = true)
        }
    }

    fun checkForUpdates(showPopupIfAvailable: Boolean = false) {
        if (!isCheckingUpdateAtomic.compareAndSet(false, true)) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            try {
                val info = updateRepo.checkForUpdates()
                _updateInfo.value = info
                if (!info.isError) {
                    lastSuccessfulUpdateCheckMs = System.currentTimeMillis()
                }
                if (showPopupIfAvailable && info.isUpdateAvailable) {
                    if (lastPopupShownVersion != info.latestVersionName) {
                        lastPopupShownVersion = info.latestVersionName
                        _showUpdatePopup.value = true
                    }
                }
            } finally {
                _isCheckingUpdate.value = false
                isCheckingUpdateAtomic.set(false)
            }
        }
    }

    fun startDirectApkDownload(
        downloadUrl: String,
        fileName: String?,
        versionName: String
    ) {
        val current = _apkDownloadState.value
        if (current is ApkDownloadState.Downloading) return

        val startResult = updateDownloader.startApkDownload(
            downloadUrl = downloadUrl,
            fileName = fileName,
            versionName = versionName
        )

        startResult.onSuccess { (downloadId, safeFileName) ->
            _apkDownloadState.value = ApkDownloadState.Downloading(
                downloadId = downloadId,
                fileName = safeFileName,
                versionName = versionName
            )
            startPollingDownload(downloadId, safeFileName, versionName)
        }.onFailure { err ->
            _apkDownloadState.value = ApkDownloadState.Failed(
                fileName = fileName ?: "FAZA-Player.apk",
                versionName = versionName,
                errorMessage = err.message ?: "Unable to start download."
            )
        }
    }

    private fun startPollingDownload(downloadId: Long, fileName: String, versionName: String) {
        downloadPollJob?.cancel()
        downloadPollJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                val state = updateDownloader.queryDownloadState(downloadId, fileName, versionName)
                _apkDownloadState.value = state
                when (state) {
                    is ApkDownloadState.Downloading -> delay(350L)
                    is ApkDownloadState.Completed,
                    is ApkDownloadState.Failed,
                    ApkDownloadState.Idle -> break
                }
            }
        }
    }

    fun cancelApkDownload() {
        val current = _apkDownloadState.value
        if (current is ApkDownloadState.Downloading) {
            downloadPollJob?.cancel()
            updateDownloader.cancelDownload(current.downloadId)
        }
        _apkDownloadState.value = ApkDownloadState.Idle
    }

    fun resetApkDownloadState() {
        if (_apkDownloadState.value !is ApkDownloadState.Downloading) {
            _apkDownloadState.value = ApkDownloadState.Idle
        }
    }

    fun dismissUpdatePopup() {
        _showUpdatePopup.value = false
    }

    fun dismissWhatsNew() {
        _showWhatsNewDialog.value = false
        viewModelScope.launch {
            settingsStore.setLastSeenWhatsNewVersionCode(BuildConfig.VERSION_CODE)
        }
    }

    fun openWhatsNewManually() {
        _showWhatsNewDialog.value = true
    }

    override fun onCleared() {
        super.onCleared()
        downloadPollJob?.cancel()
        runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
    }
}
