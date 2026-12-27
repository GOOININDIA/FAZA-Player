package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.birthday.DobBackupCodec
import com.example.birthday.DobBackupPayload
import com.example.birthday.DobRestoreResult
import com.example.birthday.DobSaveResult
import com.example.BuildConfig
import com.example.calendar.CalendarFilterType
import com.example.data.local.FazaDatabase
import com.example.data.local.PlaybackHistoryEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.currentLocalDateKey
import com.example.data.local.millisUntilNextMidnight
import com.example.data.local.startOfLocalDayMillis
import com.example.data.model.AccentPreset
import com.example.data.model.AppSettings
import com.example.data.model.BreakSettings
import com.example.data.model.HwSettings
import com.example.data.model.PhotosSettings
import com.example.data.model.PlayerUiSettings
import com.example.data.model.SubtitleStylePreset
import com.example.data.model.ThemeMode
import com.example.data.model.UpdateInfo
import com.example.data.model.VideoEqualizerSettings
import com.example.data.model.VideoFolder
import com.example.data.model.VideoItem
import com.example.data.repository.MediaLibraryRepository
import com.example.data.repository.UpdateRepository
import com.example.photos.PhotoAlbum
import com.example.photos.PhotoLibraryRepository
import com.example.util.AndroidCompatHelper
import com.example.util.ApkDownloadState
import com.example.util.AppUpdateDownloader
import com.example.util.PhotoAccessLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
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

    private val _todayDateKey = MutableStateFlow(currentLocalDateKey())
    private val _todayStartMs = MutableStateFlow(startOfLocalDayMillis())

    @OptIn(ExperimentalCoroutinesApi::class)
    val watchedCount: StateFlow<Int> = _todayStartMs
        .flatMapLatest { dayStartMs ->
            historyDao.observeWatchedCountSince(dayStartMs)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val totalWatchedMs: StateFlow<Long> = combine(
        settingsStore.dailyPlayTimeFlow,
        _todayDateKey
    ) { daily, today ->
        if (daily.dateKey == today) daily.durationMs else 0L
    }.stateIn(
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

    private val _photoAccessLevel = MutableStateFlow(checkPhotoAccessLevel())
    val photoAccessLevel: StateFlow<PhotoAccessLevel> = _photoAccessLevel.asStateFlow()

    private val _hasPhotoPermission = MutableStateFlow(checkPhotoPermission())
    val hasPhotoPermission: StateFlow<Boolean> = _hasPhotoPermission.asStateFlow()

    private val _activeSession = MutableStateFlow<PlaybackSession?>(null)
    val activeSession: StateFlow<PlaybackSession?> = _activeSession.asStateFlow()

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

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
    private var photoObserverDebounceJob: Job? = null
    private val isCheckingUpdateAtomic = AtomicBoolean(false)
    private var lastRecordedProgressUri: String? = null
    private var lastRecordedProgressAtMs: Long = 0L

    @Volatile
    private var photoMediaDirty = true

    @Volatile
    private var pendingPhotoRescan = false
    private var lastScannedPhotoAccessLevel: PhotoAccessLevel? = null
    private var lastMediaStorePhotoSignature: String? = null

    private val _hasAutoRequestedPhotoPermission = MutableStateFlow(false)
    val hasAutoRequestedPhotoPermission: StateFlow<Boolean> = _hasAutoRequestedPhotoPermission.asStateFlow()

    fun markAutoRequestedPhotoPermission() {
        _hasAutoRequestedPhotoPermission.value = true
    }

    private val photoMediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            super.onChange(selfChange, uri)
            photoMediaDirty = true
            if (checkPhotoPermission()) {
                photoObserverDebounceJob?.cancel()
                photoObserverDebounceJob = viewModelScope.launch {
                    delay(750L)
                    if (_isScanningPhotos.value) {
                        pendingPhotoRescan = true
                    } else {
                        scanPhotos(force = true)
                    }
                }
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val online = connectivityManager?.getNetworkCapabilities(network)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                ?: true
            val wasOffline = !_isOnline.value
            _isOnline.value = online
            if (online && wasOffline) {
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
        registerPhotoMediaObserver()
        startMidnightResetWatcher()
        viewModelScope.launch {
            val initialSettings = settingsStore.settingsFlow.first()
            _hasVideoPermission.value = checkVideoPermission()
            _photoAccessLevel.value = checkPhotoAccessLevel()
            _hasPhotoPermission.value = _photoAccessLevel.value != PhotoAccessLevel.NONE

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
        val cm = connectivityManager ?: return
        runCatching {
            // registerDefaultNetworkCallback is available natively on Android 7.0 (API 24) through Android 17 (API 37+)
            cm.registerDefaultNetworkCallback(networkCallback)
        }.onFailure {
            runCatching {
                val req = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(req, networkCallback)
            }
        }
    }

    private fun checkCurrentConnectivity(): Boolean {
        val cm = connectivityManager ?: return false
        return runCatching {
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    private fun registerPhotoMediaObserver() {
        runCatching {
            appContext.contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                photoMediaObserver
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val volumeUri = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                if (volumeUri != MediaStore.Images.Media.EXTERNAL_CONTENT_URI) {
                    appContext.contentResolver.registerContentObserver(
                        volumeUri,
                        true,
                        photoMediaObserver
                    )
                }
            }
        }
    }

    fun checkVideoPermission(): Boolean = AndroidCompatHelper.hasVideoLibraryAccess(appContext)

    fun checkPhotoAccessLevel(): PhotoAccessLevel = AndroidCompatHelper.getPhotoAccessLevel(appContext)

    fun checkPhotoPermission(): Boolean = AndroidCompatHelper.hasPhotoLibraryAccess(appContext)

    fun refreshPermissionAndScan() {
        val granted = checkVideoPermission()
        _hasVideoPermission.value = granted
        scanLibrary(force = true)
        refreshPhotoPermissionAndScan()
    }

    fun refreshPhotoPermissionAndScan() {
        val level = checkPhotoAccessLevel()
        _photoAccessLevel.value = level
        _hasPhotoPermission.value = level != PhotoAccessLevel.NONE
        photoMediaDirty = true
        scanPhotos(force = true)
    }

    /**
     * Checks whether photo permissions or MediaStore contents actually changed before triggering
     * a scan, preventing unnecessary repeated full-device scans on tab switches or ON_RESUME.
     */
    fun syncPhotosIfNeeded() {
        val level = checkPhotoAccessLevel()
        val levelChanged = level != lastScannedPhotoAccessLevel
        _photoAccessLevel.value = level
        _hasPhotoPermission.value = level != PhotoAccessLevel.NONE

        if (levelChanged || !hasCompletedInitialPhotoScan || photoMediaDirty) {
            scanPhotos(force = true)
            return
        }

        if (level == PhotoAccessLevel.NONE) return
        if (_isScanningPhotos.value) return

        viewModelScope.launch {
            val currentSig = photoRepo.queryMediaStoreSignature()
            if (currentSig != lastMediaStorePhotoSignature) {
                photoMediaDirty = true
                scanPhotos(force = true)
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsStore.setOnboardingCompleted(true)
            settingsStore.setLastSeenWhatsNewVersionCode(BuildConfig.VERSION_CODE)
            _hasVideoPermission.value = checkVideoPermission()
            val photoLevel = checkPhotoAccessLevel()
            _photoAccessLevel.value = photoLevel
            _hasPhotoPermission.value = photoLevel != PhotoAccessLevel.NONE
            scanLibrary(force = true)
            scanPhotos(force = true)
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

    fun removeSafFolders(treeUriStrings: Collection<String>) {
        if (treeUriStrings.isEmpty()) return
        viewModelScope.launch {
            treeUriStrings.forEach { uri ->
                settingsStore.removeSavedFolderUri(uri)
            }
            scanLibrary(force = true)
        }
    }

    fun scanPhotos(force: Boolean = false) {
        if (_isScanningPhotos.value) {
            if (force) pendingPhotoRescan = true
            return
        }
        if (!force && hasCompletedInitialPhotoScan && !photoMediaDirty) return
        viewModelScope.launch {
            _isScanningPhotos.value = true
            try {
                val currentSettings = settingsStore.settingsFlow.first()
                val level = checkPhotoAccessLevel()
                _photoAccessLevel.value = level
                val includeMediaStore = level != PhotoAccessLevel.NONE
                _hasPhotoPermission.value = includeMediaStore
                val signature = if (includeMediaStore) photoRepo.queryMediaStoreSignature() else ""
                val scanned = photoRepo.scanPhotoAlbums(
                    includeMediaStore = includeMediaStore,
                    savedFolderUris = currentSettings.savedPhotoFolderUris,
                    savedPickedUris = currentSettings.savedPickedPhotoUris
                )
                if (_photoAlbums.value != scanned) {
                    _photoAlbums.value = scanned
                }
                lastScannedPhotoAccessLevel = level
                lastMediaStorePhotoSignature = signature
                photoMediaDirty = false
                hasCompletedInitialPhotoScan = true
            } catch (e: Exception) {
                Log.e(TAG, "Failed scanning photo library", e)
            } finally {
                _isScanningPhotos.value = false
                if (pendingPhotoRescan) {
                    pendingPhotoRescan = false
                    scanPhotos(force = true)
                }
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

    fun removePickedPhotos(uriStrings: Collection<String>) {
        if (uriStrings.isEmpty()) return
        viewModelScope.launch {
            uriStrings.forEach { uri ->
                photoRepo.removePickedPhoto(uri)
                settingsStore.removeSavedPickedPhotoUri(uri)
            }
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

    fun removePhotoSafFolders(treeUriStrings: Collection<String>) {
        if (treeUriStrings.isEmpty()) return
        viewModelScope.launch {
            treeUriStrings.forEach { uri ->
                settingsStore.removeSavedPhotoFolderUri(uri)
            }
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

    fun playSelectedVideos(videos: List<VideoItem>, startIndex: Int = 0) {
        if (videos.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, videos.lastIndex)
        val target = videos[safeIndex]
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
                playlist = videos,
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

    private fun startMidnightResetWatcher() {
        viewModelScope.launch {
            syncDailyPlayTimeDate()
            while (isActive) {
                val waitMs = millisUntilNextMidnight() + 150L
                delay(waitMs)
                syncDailyPlayTimeDate()
            }
        }
    }

    fun syncDailyPlayTimeDate() {
        val today = currentLocalDateKey()
        if (_todayDateKey.value != today) {
            _todayDateKey.value = today
        }
        val dayStartMs = startOfLocalDayMillis()
        if (_todayStartMs.value != dayStartMs) {
            _todayStartMs.value = dayStartMs
        }
        viewModelScope.launch {
            settingsStore.resetDailyPlayTimeIfNewDay()
        }
    }

    fun addDailyPlayTime(deltaMs: Long) {
        if (deltaMs <= 0L) return
        val today = currentLocalDateKey()
        if (_todayDateKey.value != today) {
            _todayDateKey.value = today
        }
        val dayStartMs = startOfLocalDayMillis()
        if (_todayStartMs.value != dayStartMs) {
            _todayStartMs.value = dayStartMs
        }
        viewModelScope.launch {
            settingsStore.addDailyPlayTime(deltaMs)
        }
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

    fun saveProfileDob(newDobIso: String, onResult: (DobSaveResult) -> Unit) {
        viewModelScope.launch {
            val result = settingsStore.saveProfileDob(newDobIso)
            onResult(result)
        }
    }

    fun markBirthdayCelebrated(year: Int) {
        viewModelScope.launch { settingsStore.markBirthdayCelebrated(year) }
    }

    fun exportDobBackup(destinationUri: Uri, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = runCatching {
                val profile = settings.value.profile
                val json = DobBackupCodec.encode(
                    DobBackupPayload(
                        displayName = profile.displayName,
                        dobIso = profile.dobIso?.takeIf { it.isNotBlank() },
                        changesUsed = profile.dobChangesUsed,
                        lastBirthdayCelebratedYear = profile.lastBirthdayCelebratedYear,
                        exportedAtMs = System.currentTimeMillis()
                    )
                )
                val out = getApplication<Application>().contentResolver.openOutputStream(destinationUri, "w")
                    ?: error("Could not open backup destination.")
                out.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                    stream.flush()
                }
            }
            withContext(Dispatchers.Main) { onResult(res) }
        }
    }

    fun restoreDobBackup(sourceUri: Uri, onResult: (Result<DobBackupPayload>) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = runCatching {
                val input = getApplication<Application>().contentResolver.openInputStream(sourceUri)
                    ?: error("Could not read selected backup file.")
                val raw = input.bufferedReader(Charsets.UTF_8).use { reader ->
                    val content = reader.readText()
                    if (content.length > 64 * 1024) error("Backup file is too large.")
                    content
                }
                when (val decoded = DobBackupCodec.decode(raw)) {
                    is DobRestoreResult.Valid -> settingsStore.restoreDobFromBackup(decoded.payload)
                    is DobRestoreResult.Error -> error(decoded.message)
                }
            }
            withContext(Dispatchers.Main) { onResult(res) }
        }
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

    fun setContinueVideoDuringCall(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setContinueVideoDuringCall(enabled) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoCheckUpdates(enabled) }
    }

    fun setDefaultStartTab(tab: com.example.data.model.MainTab) {
        viewModelScope.launch { settingsStore.setDefaultStartTab(tab) }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setSoundEffectsEnabled(enabled) }
    }

    fun setMuteSoundEffectsInSilentOrDnd(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setMuteSoundEffectsInSilentOrDnd(enabled) }
    }

    fun setSoundEffectsVolume(volume: Float) {
        viewModelScope.launch { settingsStore.setSoundEffectsVolume(volume) }
    }

    fun resetGeneralAppSettings() {
        viewModelScope.launch { settingsStore.resetGeneralAppSettings() }
    }

    fun saveProfilePhoto(sourceUri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val destFile = File(appContext.filesDir, "faza_profile_avatar_${System.currentTimeMillis()}.jpg")
                    val copied = appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                        true
                    } ?: false
                    if (!copied || !destFile.exists() || destFile.length() <= 0L) {
                        destFile.delete()
                        return@runCatching null
                    }
                    // Clean up older avatar files only after the new file is safely stored
                    appContext.filesDir.listFiles()
                        ?.filter { it.name.startsWith("faza_profile_avatar_") && it.name != destFile.name }
                        ?.forEach { it.delete() }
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

    fun selectProfileEmoji(emoji: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                appContext.filesDir.listFiles()?.filter { it.name.startsWith("faza_profile_avatar_") }
                    ?.forEach { it.delete() }
            }
            settingsStore.setProfileAvatarEmoji(emoji)
            settingsStore.setProfileAvatarPath(null)
        }
    }

    fun selectProfileEmojiTone(tone: com.example.data.model.MaterialYouEmojiTone) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                appContext.filesDir.listFiles()?.filter { it.name.startsWith("faza_profile_avatar_") }
                    ?.forEach { it.delete() }
            }
            settingsStore.setProfileAvatarEmojiTone(tone)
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

    fun updatePhotosSettings(photosSettings: PhotosSettings) {
        viewModelScope.launch { settingsStore.updatePhotosSettings(photosSettings) }
    }

    fun updateVideoEqualizer(eqSettings: VideoEqualizerSettings) {
        viewModelScope.launch { settingsStore.updateVideoEqualizer(eqSettings) }
    }

    fun checkForUpdatesIfStale(forceIfNeverChecked: Boolean = false) {
        if (!settings.value.autoCheckUpdates) return
        val onlineNow = checkCurrentConnectivity()
        _isOnline.value = onlineNow
        if (!onlineNow || _isCheckingUpdate.value) return
        val now = System.currentTimeMillis()
        val staleWindowMs = 10L * 60L * 1000L // 10 minutes
        val neverSucceeded = lastSuccessfulUpdateCheckMs == 0L
        if ((forceIfNeverChecked && neverSucceeded) || (now - lastSuccessfulUpdateCheckMs >= staleWindowMs)) {
            checkForUpdates(showPopupIfAvailable = true)
        }
    }

    fun checkForUpdates(showPopupIfAvailable: Boolean = false) {
        val onlineNow = checkCurrentConnectivity()
        _isOnline.value = onlineNow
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
                val state = runCatching {
                    updateDownloader.queryDownloadState(downloadId, fileName, versionName)
                }.getOrElse { err ->
                    ApkDownloadState.Failed(
                        fileName = fileName,
                        versionName = versionName,
                        errorMessage = err.message ?: "Unable to monitor download progress."
                    )
                }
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
        photoObserverDebounceJob?.cancel()
        runCatching { appContext.contentResolver.unregisterContentObserver(photoMediaObserver) }
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
    }
}
