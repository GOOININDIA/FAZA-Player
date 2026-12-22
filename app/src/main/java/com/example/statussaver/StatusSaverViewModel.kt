package com.example.statussaver

import android.app.Application
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class StatusSaverViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StatusSaverRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        StatusSaverUiState(isDisclaimerAccepted = repository.isDisclaimerAccepted())
    )
    val uiState: StateFlow<StatusSaverUiState> = _uiState.asStateFlow()

    private fun tabForSource(source: WhatsAppSource): StatusSourceTab = when (source) {
        WhatsAppSource.WHATSAPP_BUSINESS -> StatusSourceTab.WHATSAPP_BUSINESS
        else -> StatusSourceTab.WHATSAPP
    }

    private var scanJob: Job? = null
    private var observerDebounceJob: Job? = null
    private var activeAutoWatchJob: Job? = null
    private var isScreenActive = false
    private var lastSnapshotSignature: String? = null
    private var lastAppForegroundCheckMs: Long = 0L
    private var knownDedupeKeys: Set<String> = emptySet()

    private var observedSafUris: List<Uri> = emptyList()
    private val activeFileObservers = mutableListOf<FileObserver>()

    private val mainHandler = Handler(Looper.getMainLooper())

    private val mediaObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            if (!_uiState.value.autoScanEnabled) return
            if (!isScreenActive) return
            scheduleDebouncedRescan()
        }
    }

    private val safTreeObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            if (!_uiState.value.autoScanEnabled) return
            scheduleDebouncedRescan()
        }
    }

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val savedSource = repository.getSelectedStatusSource()
            val sources = repository.detectInstalledSources()
            val autoScan = repository.isAutoScanEnabled()
            _uiState.update {
                it.copy(
                    selectedSource = savedSource,
                    selectedSourceTab = tabForSource(savedSource),
                    installedSources = sources,
                    autoScanEnabled = autoScan
                )
            }
            registerMediaObservers()
            if (autoScan) {
                delay(400L)
                refreshStatuses(silent = true, markNew = false)
            }
        }
    }

    private fun registerMediaObservers() {
        val resolver = getApplication<Application>().contentResolver
        runCatching {
            resolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaObserver
            )
            resolver.registerContentObserver(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaObserver
            )
        }
    }

    /**
     * Triggered when the app opens or returns to the foreground (e.g., right after viewing
     * WhatsApp / WhatsApp Business statuses). Uses a lightweight signature check to stay
     * battery-efficient and avoid redundant scans.
     */
    fun onAppForegrounded() {
        if (!_uiState.value.autoScanEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastAppForegroundCheckMs < APP_RESUME_THROTTLE_MS && _uiState.value.hasScannedOnce) {
            return
        }
        lastAppForegroundCheckMs = now
        if (!_uiState.value.hasScannedOnce) {
            refreshStatuses(silent = true, markNew = false)
        } else {
            checkForChangesAndRescan(markNew = true)
        }
    }

    fun onScreenActive(active: Boolean) {
        isScreenActive = active
        if (active) {
            val hasScanned = _uiState.value.hasScannedOnce
            refreshStatuses(silent = hasScanned, markNew = hasScanned)
            if (_uiState.value.autoScanEnabled) {
                startLiveAutoWatcher()
            }
        } else {
            stopLiveAutoWatcher()
            stopDirectFileObservers()
            unregisterSafObservers()
        }
    }

    fun setAutoScanEnabled(enabled: Boolean) {
        repository.setAutoScanEnabled(enabled)
        _uiState.update {
            it.copy(
                autoScanEnabled = enabled,
                isAutoScanWatching = enabled && isScreenActive,
                statusMessage = if (enabled) {
                    "Automatic Status Scanner enabled"
                } else {
                    "Automatic Status Scanner paused"
                }
            )
        }
        if (enabled && isScreenActive) {
            refreshStatuses(silent = true, markNew = true)
            startLiveAutoWatcher()
        } else if (!enabled) {
            stopLiveAutoWatcher()
            stopDirectFileObservers()
            unregisterSafObservers()
        }
    }

    fun buildFolderPickerIntent(source: WhatsAppSource): Intent {
        return repository.buildFolderPickerIntent(source)
    }

    fun onFolderGranted(uri: Uri, requestedSource: WhatsAppSource) {
        val connectedSource = repository.persistGrantedFolder(uri, requestedSource)
        val shouldSwitch = connectedSource == WhatsAppSource.WHATSAPP ||
            connectedSource == WhatsAppSource.WHATSAPP_BUSINESS
        if (shouldSwitch) {
            repository.setSelectedStatusSource(connectedSource)
        }
        _uiState.update { state ->
            state.copy(
                selectedSource = if (shouldSwitch) connectedSource else state.selectedSource,
                selectedSourceTab = if (shouldSwitch) tabForSource(connectedSource) else state.selectedSourceTab,
                revokedSources = state.revokedSources - connectedSource,
                missingFolderSources = state.missingFolderSources - connectedSource,
                statusMessage = "${connectedSource.displayName} connected — Auto-Scanner active"
            )
        }
        lastSnapshotSignature = null
        refreshStatuses(silent = false, markNew = false)
    }

    fun disconnectFolder(source: WhatsAppSource) {
        repository.removePersistedFolder(source)
        _uiState.update {
            it.copy(
                revokedSources = it.revokedSources - source,
                connectedSources = it.connectedSources - source,
                connectedFolderPaths = it.connectedFolderPaths - source,
                statusMessage = "${source.displayName} folder disconnected"
            )
        }
        lastSnapshotSignature = null
        refreshStatuses(silent = false, markNew = false)
    }

    fun selectStatusSource(source: WhatsAppSource) {
        val normalized = if (source == WhatsAppSource.WHATSAPP_BUSINESS) {
            WhatsAppSource.WHATSAPP_BUSINESS
        } else {
            WhatsAppSource.WHATSAPP
        }
        val previous = _uiState.value.selectedSource
        repository.setSelectedStatusSource(normalized)
        _uiState.update {
            it.copy(
                selectedSource = normalized,
                selectedSourceTab = tabForSource(normalized)
            )
        }
        if (previous != normalized) {
            // Immediately refresh selected source silently so newly received statuses appear fast
            refreshStatuses(silent = true, markNew = true)
        }
    }

    fun selectSourceTab(tab: StatusSourceTab) {
        val mapped = tab.toWhatsAppSourceOrNull()
        if (mapped != null) {
            repository.setSelectedStatusSource(mapped)
        }
        _uiState.update {
            it.copy(
                selectedSource = mapped ?: it.selectedSource,
                selectedSourceTab = tab
            )
        }
    }

    fun selectMediaFilter(filter: StatusMediaFilter) {
        _uiState.update { it.copy(selectedMediaFilter = filter) }
    }

    fun selectMainTab(tab: StatusMainTab) {
        _uiState.update { it.copy(selectedMainTab = tab) }
    }

    fun acceptDisclaimer() {
        repository.setDisclaimerAccepted(true)
        _uiState.update { it.copy(isDisclaimerAccepted = true) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun refreshStatuses(silent: Boolean = false, markNew: Boolean = true) {
        if (scanJob?.isActive == true && silent) return
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isScanning = true) }
            }
            val result = repository.scanStatuses()
            val previousKeys = knownDedupeKeys
            val currentKeys = result.items.map { it.dedupeKey }.toSet()
            val newlyAddedKeys = if (markNew && _uiState.value.hasScannedOnce && previousKeys.isNotEmpty()) {
                currentKeys - previousKeys
            } else {
                emptySet()
            }
            knownDedupeKeys = currentKeys
            lastSnapshotSignature = result.snapshotSignature

            // Update live observers if screen is currently open & auto-scan is enabled
            if (isScreenActive && _uiState.value.autoScanEnabled) {
                updateSafObservers(result.observableSafUris)
                updateDirectFileObservers(result.observableDirectDirs)
            }

            _uiState.update { state ->
                val mergedNewKeys = if (newlyAddedKeys.isNotEmpty()) {
                    (state.newlyDetectedKeys + newlyAddedKeys).intersect(currentKeys)
                } else {
                    state.newlyDetectedKeys.intersect(currentKeys)
                }
                val autoNotice = if (isScreenActive && newlyAddedKeys.isNotEmpty() && state.statusMessage == null) {
                    val count = newlyAddedKeys.size
                    if (count == 1) "1 new status detected" else "$count new statuses detected"
                } else {
                    state.statusMessage
                }
                state.copy(
                    items = result.items,
                    savedGalleryItems = result.savedGalleryItems,
                    connectedSources = result.connectedSources,
                    revokedSources = result.revokedSources,
                    missingFolderSources = result.missingFolderSources,
                    installedSources = result.installedSources,
                    connectedFolderPaths = result.connectedFolderPaths,
                    directAccessAvailable = result.directAccessAvailable,
                    isAutoScanWatching = state.autoScanEnabled && isScreenActive,
                    lastScannedAtMs = System.currentTimeMillis(),
                    newlyDetectedKeys = mergedNewKeys,
                    isScanning = false,
                    hasScannedOnce = true,
                    statusMessage = autoNotice
                )
            }
        }
    }

    private fun checkForChangesAndRescan(markNew: Boolean) {
        if (scanJob?.isActive == true) return
        viewModelScope.launch {
            val newSignature = repository.computeQuickSignature()
            if (newSignature != lastSnapshotSignature) {
                refreshStatuses(silent = true, markNew = markNew)
            }
        }
    }

    private fun scheduleDebouncedRescan() {
        observerDebounceJob?.cancel()
        observerDebounceJob = viewModelScope.launch {
            delay(OBSERVER_DEBOUNCE_MS)
            refreshStatuses(silent = true, markNew = true)
        }
    }

    private fun startLiveAutoWatcher() {
        activeAutoWatchJob?.cancel()
        _uiState.update { it.copy(isAutoScanWatching = true) }
        activeAutoWatchJob = viewModelScope.launch {
            while (isActive && isScreenActive && _uiState.value.autoScanEnabled) {
                delay(ACTIVE_POLL_INTERVAL_MS)
                if (!isScreenActive || !_uiState.value.autoScanEnabled) break
                val quickSig = repository.computeQuickSignature()
                if (quickSig != lastSnapshotSignature) {
                    refreshStatuses(silent = true, markNew = true)
                }
            }
        }
    }

    private fun stopLiveAutoWatcher() {
        activeAutoWatchJob?.cancel()
        activeAutoWatchJob = null
        observerDebounceJob?.cancel()
        observerDebounceJob = null
        _uiState.update { it.copy(isAutoScanWatching = false) }
    }

    private fun updateSafObservers(uris: List<Uri>) {
        if (uris == observedSafUris) return
        unregisterSafObservers()
        val resolver = getApplication<Application>().contentResolver
        val registered = mutableListOf<Uri>()
        uris.forEach { uri ->
            runCatching {
                resolver.registerContentObserver(uri, true, safTreeObserver)
                registered.add(uri)
            }
        }
        observedSafUris = registered
    }

    private fun unregisterSafObservers() {
        if (observedSafUris.isEmpty()) return
        runCatching {
            getApplication<Application>().contentResolver.unregisterContentObserver(safTreeObserver)
        }
        observedSafUris = emptyList()
    }

    private fun updateDirectFileObservers(dirs: List<File>) {
        stopDirectFileObservers()
        val mask = FileObserver.CREATE or
            FileObserver.CLOSE_WRITE or
            FileObserver.MOVED_TO or
            FileObserver.DELETE or
            FileObserver.MOVED_FROM

        dirs.forEach { dir ->
            if (!dir.exists() || !dir.isDirectory || !dir.canRead()) return@forEach
            val observer = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    object : FileObserver(dir, mask) {
                        override fun onEvent(event: Int, path: String?) {
                            if (path == null || path.startsWith(".")) return
                            if (_uiState.value.autoScanEnabled && isScreenActive) {
                                mainHandler.post { scheduleDebouncedRescan() }
                            }
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    object : FileObserver(dir.absolutePath, mask) {
                        override fun onEvent(event: Int, path: String?) {
                            if (path == null || path.startsWith(".")) return
                            if (_uiState.value.autoScanEnabled && isScreenActive) {
                                mainHandler.post { scheduleDebouncedRescan() }
                            }
                        }
                    }
                }
            }.getOrNull()

            if (observer != null) {
                runCatching {
                    observer.startWatching()
                    activeFileObservers.add(observer)
                }
            }
        }
    }

    private fun stopDirectFileObservers() {
        activeFileObservers.forEach { observer ->
            runCatching { observer.stopWatching() }
        }
        activeFileObservers.clear()
    }

    fun saveStatus(item: StatusMediaItem) {
        if (item.id in _uiState.value.savingItemIds) return
        viewModelScope.launch {
            _uiState.update { it.copy(savingItemIds = it.savingItemIds + item.id) }
            val result = repository.saveStatusItem(item)
            val refreshedSaved = if (result is StatusSaveResult.Saved || result is StatusSaveResult.AlreadySaved) {
                repository.loadSavedGalleryItems()
            } else {
                _uiState.value.savedGalleryItems
            }
            _uiState.update { state ->
                val updatedItems = when (result) {
                    is StatusSaveResult.Saved,
                    is StatusSaveResult.AlreadySaved -> state.items.map {
                        if (it.dedupeKey == item.dedupeKey) it.copy(isSaved = true) else it
                    }
                    is StatusSaveResult.Error -> state.items
                }
                val message = when (result) {
                    is StatusSaveResult.Saved -> "Saved to ${result.destinationFolder}"
                    is StatusSaveResult.AlreadySaved -> "Already saved in ${result.destinationFolder}"
                    is StatusSaveResult.Error -> result.message
                }
                state.copy(
                    items = updatedItems,
                    savedGalleryItems = refreshedSaved,
                    savingItemIds = state.savingItemIds - item.id,
                    statusMessage = message
                )
            }
        }
    }

    fun shareStatus(item: StatusMediaItem, onReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val shareUri = repository.prepareShareUri(item)
            if (shareUri == null) {
                _uiState.update { it.copy(statusMessage = "Unable to prepare status for sharing") }
                return@launch
            }
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = item.mimeType
                putExtra(Intent.EXTRA_STREAM, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onReady(Intent.createChooser(shareIntent, "Share status"))
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopLiveAutoWatcher()
        stopDirectFileObservers()
        unregisterSafObservers()
        runCatching {
            getApplication<Application>().contentResolver.unregisterContentObserver(mediaObserver)
        }
    }

    companion object {
        private const val OBSERVER_DEBOUNCE_MS = 650L
        private const val ACTIVE_POLL_INTERVAL_MS = 8_000L
        private const val APP_RESUME_THROTTLE_MS = 8_000L
    }
}
