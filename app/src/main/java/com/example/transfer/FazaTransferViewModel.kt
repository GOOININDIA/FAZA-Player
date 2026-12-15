package com.example.transfer

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.VideoItem
import com.example.photos.PhotoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.SecureRandom
import java.util.UUID

class FazaTransferViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val client = FazaTransferClient(appContext)
    private val random = SecureRandom()

    private val _serverState = MutableStateFlow(
        TransferServerState(
            deviceName = defaultDeviceName()
        )
    )
    val serverState: StateFlow<TransferServerState> = _serverState.asStateFlow()

    private val _sendQueue = MutableStateFlow<List<TransferQueueItem>>(emptyList())
    val sendQueue: StateFlow<List<TransferQueueItem>> = _sendQueue.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _discoveredPeers = MutableStateFlow<List<DiscoveredTransferPeer>>(emptyList())
    val discoveredPeers: StateFlow<List<DiscoveredTransferPeer>> = _discoveredPeers.asStateFlow()

    private val _isScanningPeers = MutableStateFlow(false)
    val isScanningPeers: StateFlow<Boolean> = _isScanningPeers.asStateFlow()

    private val _connectedPeer = MutableStateFlow<DiscoveredTransferPeer?>(null)
    val connectedPeer: StateFlow<DiscoveredTransferPeer?> = _connectedPeer.asStateFlow()

    private val _connectedPeerItems = MutableStateFlow<List<TransferQueueItem>>(emptyList())
    val connectedPeerItems: StateFlow<List<TransferQueueItem>> = _connectedPeerItems.asStateFlow()

    private val _isConnectingPeer = MutableStateFlow(false)
    val isConnectingPeer: StateFlow<Boolean> = _isConnectingPeer.asStateFlow()

    private val _peerConnectionError = MutableStateFlow<String?>(null)
    val peerConnectionError: StateFlow<String?> = _peerConnectionError.asStateFlow()

    private val _transferHistory = MutableStateFlow<List<TransferProgressItem>>(emptyList())
    val transferHistory: StateFlow<List<TransferProgressItem>> = _transferHistory.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private val _quickShareAvailability = MutableStateFlow(
        GoogleQuickShareManager.detectAvailability(appContext)
    )
    val quickShareAvailability: StateFlow<QuickShareAvailability> = _quickShareAvailability.asStateFlow()

    private val _isPreparingQuickShare = MutableStateFlow(false)
    val isPreparingQuickShare: StateFlow<Boolean> = _isPreparingQuickShare.asStateFlow()

    private val server = FazaTransferServer(
        context = appContext,
        getQueueItems = { _sendQueue.value },
        onStatsChanged = { activeConns, totalServed, speed ->
            _serverState.update { state ->
                state.copy(
                    activeConnections = activeConns,
                    totalBytesServed = totalServed,
                    currentSpeedBytesPerSec = speed
                )
            }
        },
        onProgressUpdate = { progress ->
            upsertTransferProgress(progress)
        }
    )

    fun clearStatusToast() {
        _statusToast.value = null
    }

    fun refreshQuickShareAvailability() {
        _quickShareAvailability.value = GoogleQuickShareManager.detectAvailability(appContext)
    }

    fun sendQueueViaQuickShare(launcherContext: Context) {
        val queue = _sendQueue.value
        if (queue.isEmpty()) {
            _statusToast.value = "Add videos, photos, apps, or files first"
            return
        }
        launchQuickShareForItems(launcherContext, queue)
    }

    fun sendSingleItemViaQuickShare(launcherContext: Context, item: TransferQueueItem) {
        launchQuickShareForItems(launcherContext, listOf(item))
    }

    private fun launchQuickShareForItems(launcherContext: Context, items: List<TransferQueueItem>) {
        if (_isPreparingQuickShare.value) return
        viewModelScope.launch {
            _isPreparingQuickShare.value = true
            try {
                val prepared = GoogleQuickShareManager.prepareShareableUris(appContext, items)
                if (prepared.isEmpty()) {
                    _statusToast.value = "Could not prepare selected files for Google Quick Share"
                    return@launch
                }
                val result = withContext(Dispatchers.Main) {
                    GoogleQuickShareManager.launchQuickShareSend(launcherContext, prepared)
                }
                _statusToast.value = result.message
                if (result.launched) {
                    val channelLabel = if (result.usedDirectQuickShare) {
                        _quickShareAvailability.value.providerLabel
                    } else {
                        "Quick Share Sheet"
                    }
                    val now = System.currentTimeMillis()
                    prepared.forEachIndexed { idx, (item, _) ->
                        upsertTransferProgress(
                            TransferProgressItem(
                                id = "qs_${now}_${idx}_${item.id}",
                                fileName = item.name,
                                category = item.category,
                                bytesTransferred = item.sizeBytes,
                                totalBytes = item.sizeBytes,
                                speedBytesPerSec = 0L,
                                direction = TransferDirection.SEND,
                                status = TransferStatus.COMPLETED,
                                savedLocationLabel = channelLabel,
                                updatedAtMs = now
                            )
                        )
                    }
                }
            } finally {
                _isPreparingQuickShare.value = false
            }
        }
    }

    fun openQuickShareReceive(launcherContext: Context) {
        val opened = GoogleQuickShareManager.launchQuickShareReceive(launcherContext)
        _statusToast.value = if (opened) {
            "Opening Google Quick Share Receive"
        } else {
            "Enable Quick Share from your device Quick Settings panel to receive files"
        }
    }

    fun openQuickShareSettings(launcherContext: Context) {
        val opened = GoogleQuickShareManager.openQuickShareSettings(launcherContext)
        if (!opened) {
            _statusToast.value = "Open Android Settings → Connected devices → Quick Share"
        }
    }

    fun startServer(customDeviceName: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val deviceName = customDeviceName?.trim().takeUnless { it.isNullOrBlank() }
                ?: _serverState.value.deviceName.ifBlank { defaultDeviceName() }
            val pin = (1000 + random.nextInt(9000)).toString()
            val result = server.start(deviceName = deviceName, pin = pin)
            result.onSuccess { (ip, port) ->
                _serverState.value = TransferServerState(
                    isRunning = true,
                    hostIp = ip,
                    port = port,
                    pin = pin,
                    deviceName = deviceName,
                    activeConnections = 0,
                    totalBytesServed = 0L,
                    currentSpeedBytesPerSec = 0L,
                    errorMessage = null
                )
                client.startServerBroadcast(
                    deviceName = deviceName,
                    hostIp = ip,
                    port = port,
                    pin = pin,
                    getQueueSnapshot = {
                        val list = _sendQueue.value
                        list.size to list.sumOf { it.sizeBytes.coerceAtLeast(0L) }
                    }
                )
            }.onFailure { err ->
                _serverState.update {
                    it.copy(
                        isRunning = false,
                        errorMessage = err.message ?: "Failed to start local server"
                    )
                }
            }
        }
    }

    fun stopServer() {
        client.stopServerBroadcast()
        server.stop()
        _serverState.update {
            it.copy(
                isRunning = false,
                activeConnections = 0,
                currentSpeedBytesPerSec = 0L,
                errorMessage = null
            )
        }
    }

    fun refreshLocalIp() {
        if (!_serverState.value.isRunning) return
        viewModelScope.launch(Dispatchers.IO) {
            val ip = TransferNetworkUtils.resolveLocalLanIp()
            val current = _serverState.value
            if (ip != current.hostIp) {
                _serverState.update { it.copy(hostIp = ip) }
                client.startServerBroadcast(
                    deviceName = current.deviceName,
                    hostIp = ip,
                    port = current.port,
                    pin = current.pin,
                    getQueueSnapshot = {
                        val list = _sendQueue.value
                        list.size to list.sumOf { it.sizeBytes.coerceAtLeast(0L) }
                    }
                )
            }
        }
    }

    fun startPeerScanning() {
        if (_isScanningPeers.value) return
        _isScanningPeers.value = true
        client.startPeerDiscovery(
            localIpProvider = {
                _serverState.value.hostIp.ifBlank { TransferNetworkUtils.resolveLocalLanIp() }
            },
            onPeerDiscovered = { peer ->
                val now = System.currentTimeMillis()
                _discoveredPeers.update { current ->
                    val filtered = current.filter {
                        it.endpointKey != peer.endpointKey && (now - it.lastSeenMs) < 12_000L
                    }
                    (listOf(peer) + filtered).sortedByDescending { it.lastSeenMs }
                }
            }
        )
    }

    fun stopPeerScanning() {
        _isScanningPeers.value = false
        client.stopPeerDiscovery()
    }

    fun connectToPeer(host: String, port: Int, pin: String) {
        val cleanHost = host.trim()
        val cleanPin = pin.trim()
        if (!TransferNetworkUtils.isPrivateLanIp(cleanHost)) {
            _peerConnectionError.value = "Enter a valid local Wi-Fi or Hotspot IP (e.g. 192.168.x.x)"
            return
        }
        if (port !in 1024..65535) {
            _peerConnectionError.value = "Enter a valid port (e.g. 8787)"
            return
        }
        if (cleanPin.length != 4) {
            _peerConnectionError.value = "Enter the 4-digit PIN shown on the sender device"
            return
        }

        viewModelScope.launch {
            _isConnectingPeer.value = true
            _peerConnectionError.value = null
            val res = client.fetchPeerManifest(cleanHost, port, cleanPin)
            res.onSuccess { (deviceName, items) ->
                _connectedPeer.value = DiscoveredTransferPeer(
                    deviceName = deviceName,
                    host = cleanHost,
                    port = port,
                    pin = cleanPin,
                    fileCount = items.size,
                    totalBytes = items.sumOf { it.sizeBytes.coerceAtLeast(0L) },
                    lastSeenMs = System.currentTimeMillis()
                )
                _connectedPeerItems.value = items
            }.onFailure { err ->
                _peerConnectionError.value = err.message ?: "Could not connect to $cleanHost:$port"
            }
            _isConnectingPeer.value = false
        }
    }

    fun disconnectPeer() {
        _connectedPeer.value = null
        _connectedPeerItems.value = emptyList()
        _peerConnectionError.value = null
    }

    fun downloadPeerItem(item: TransferQueueItem) {
        val peer = _connectedPeer.value ?: return
        viewModelScope.launch {
            val res = client.downloadItem(
                host = peer.host,
                port = peer.port,
                pin = peer.pin,
                item = item,
                onProgress = { upsertTransferProgress(it) }
            )
            res.onSuccess { savedPath ->
                _statusToast.value = "Saved ${item.name} → $savedPath"
            }.onFailure { err ->
                _statusToast.value = err.message ?: "Failed to receive ${item.name}"
            }
        }
    }

    fun downloadAllFromPeer() {
        val peer = _connectedPeer.value ?: return
        val items = _connectedPeerItems.value
        if (items.isEmpty()) return
        viewModelScope.launch {
            var okCount = 0
            items.forEach { item ->
                val res = client.downloadItem(
                    host = peer.host,
                    port = peer.port,
                    pin = peer.pin,
                    item = item,
                    onProgress = { upsertTransferProgress(it) }
                )
                if (res.isSuccess) okCount++
            }
            _statusToast.value = "Received $okCount of ${items.size} file(s) into Downloads/FAZA Transfer"
        }
    }

    fun pushQueueToConnectedPeer() {
        val peer = _connectedPeer.value ?: return
        val queue = _sendQueue.value
        if (queue.isEmpty()) {
            _statusToast.value = "Add files to Send queue first"
            return
        }
        viewModelScope.launch {
            var okCount = 0
            queue.forEach { item ->
                val res = client.uploadItemToPeer(
                    host = peer.host,
                    port = peer.port,
                    pin = peer.pin,
                    item = item,
                    onProgress = { upsertTransferProgress(it) }
                )
                if (res.isSuccess) okCount++
            }
            _statusToast.value = "Sent $okCount of ${queue.size} file(s) to ${peer.deviceName}"
        }
    }

    fun addVideosToQueue(videos: List<VideoItem>) {
        if (videos.isEmpty()) return
        val added = videos.map { video ->
            TransferQueueItem(
                id = stableItemId("vid_${video.uriString}"),
                name = video.displayName.ifBlank { "${video.title}.mp4" },
                sizeBytes = video.sizeBytes,
                mimeType = video.mimeType.ifBlank { "video/mp4" },
                category = TransferCategory.VIDEO,
                uriString = video.uriString
            )
        }
        appendUniqueToQueue(added)
        _statusToast.value = "Added ${added.size} video(s) to FAZA TRANSFER"
    }

    fun addPhotosToQueue(photos: List<PhotoItem>) {
        if (photos.isEmpty()) return
        val added = photos.map { photo ->
            TransferQueueItem(
                id = stableItemId("img_${photo.uriString}"),
                name = photo.displayName.ifBlank { "photo_${photo.id.take(6)}.jpg" },
                sizeBytes = photo.sizeBytes,
                mimeType = photo.mimeType.ifBlank { "image/jpeg" },
                category = TransferCategory.PHOTO,
                uriString = photo.uriString
            )
        }
        appendUniqueToQueue(added)
        _statusToast.value = "Added ${added.size} photo(s) to FAZA TRANSFER"
    }

    fun addAppsToQueue(apps: List<InstalledAppItem>) {
        if (apps.isEmpty()) return
        val added = apps.map { app ->
            val safeLabel = TransferNetworkUtils.sanitizeFileName(app.label, app.packageName)
            TransferQueueItem(
                id = stableItemId("apk_${app.packageName}"),
                name = "${safeLabel}_v${app.versionName}.apk",
                sizeBytes = app.apkSizeBytes,
                mimeType = "application/vnd.android.package-archive",
                category = TransferCategory.APP,
                filePath = app.apkPath,
                packageName = app.packageName
            )
        }
        appendUniqueToQueue(added)
        _statusToast.value = "Added ${added.size} app APK(s) to FAZA TRANSFER"
    }

    fun addDocumentUrisToQueue(uris: List<Uri>, forcedCategory: TransferCategory? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val resolved = uris.mapNotNull { uri -> resolveUriToQueueItem(uri, forcedCategory) }
            if (resolved.isNotEmpty()) {
                appendUniqueToQueue(resolved)
                _statusToast.value = "Added ${resolved.size} file(s) to FAZA TRANSFER"
            }
        }
    }

    fun removeQueueItem(id: String) {
        _sendQueue.update { list -> list.filterNot { it.id == id } }
    }

    fun clearSendQueue() {
        _sendQueue.value = emptyList()
    }

    fun clearCompletedHistory() {
        _transferHistory.update { list ->
            list.filter { it.status == TransferStatus.TRANSFERRING || it.status == TransferStatus.QUEUED }
        }
    }

    fun loadInstalledApps() {
        if (_isLoadingApps.value) return
        viewModelScope.launch {
            _isLoadingApps.value = true
            val loaded = withContext(Dispatchers.IO) {
                val pm = appContext.packageManager
                val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(launcherIntent, 0)
                }
                val seenPackages = HashSet<String>()
                resolveInfos.mapNotNull { ri ->
                    val appInfo = ri.activityInfo?.applicationInfo ?: return@mapNotNull null
                    val pkg = appInfo.packageName ?: return@mapNotNull null
                    if (!seenPackages.add(pkg)) return@mapNotNull null
                    val apkPath = appInfo.publicSourceDir ?: appInfo.sourceDir ?: return@mapNotNull null
                    val apkFile = File(apkPath)
                    if (!apkFile.exists() || !apkFile.canRead()) return@mapNotNull null
                    val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                        .getOrDefault(pkg)
                    val version = runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L)).versionName
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getPackageInfo(pkg, 0).versionName
                        }
                    }.getOrNull().orEmpty().ifBlank { "1.0" }
                    InstalledAppItem(
                        packageName = pkg,
                        label = label,
                        versionName = version,
                        apkPath = apkPath,
                        apkSizeBytes = apkFile.length()
                    )
                }.sortedBy { it.label.lowercase() }
            }
            _installedApps.value = loaded
            _isLoadingApps.value = false
        }
    }

    private fun resolveUriToQueueItem(uri: Uri, forcedCategory: TransferCategory?): TransferQueueItem? {
        var displayName = ""
        var sizeBytes = 0L
        val mime = appContext.contentResolver.getType(uri) ?: "application/octet-stream"
        runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty()
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }
        if (sizeBytes <= 0L) {
            runCatching {
                appContext.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0L) sizeBytes = afd.length
                }
            }
        }
        val finalName = displayName.ifBlank {
            uri.lastPathSegment?.substringAfterLast('/') ?: "file_${UUID.randomUUID().toString().take(6)}"
        }
        val category = forcedCategory ?: TransferNetworkUtils.inferCategory(finalName, mime)
        return TransferQueueItem(
            id = stableItemId("uri_$uri"),
            name = finalName,
            sizeBytes = sizeBytes,
            mimeType = mime,
            category = category,
            uriString = uri.toString()
        )
    }

    private fun appendUniqueToQueue(newItems: List<TransferQueueItem>) {
        _sendQueue.update { existing ->
            val existingIds = existing.map { it.id }.toHashSet()
            existing + newItems.filter { existingIds.add(it.id) }
        }
    }

    private fun upsertTransferProgress(progress: TransferProgressItem) {
        _transferHistory.update { list ->
            val idx = list.indexOfFirst { it.id == progress.id }
            if (idx >= 0) {
                list.toMutableList().apply { this[idx] = progress }
            } else {
                (listOf(progress) + list).take(60)
            }
        }
    }

    private fun stableItemId(seed: String): String {
        return UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString().replace("-", "").take(16)
    }

    private fun defaultDeviceName(): String {
        val brand = Build.BRAND?.replaceFirstChar { it.uppercase() }.orEmpty()
        val model = Build.MODEL.orEmpty()
        return when {
            model.startsWith(brand, ignoreCase = true) && model.isNotBlank() -> model
            brand.isNotBlank() && model.isNotBlank() -> "$brand $model"
            else -> "FAZA Device"
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopPeerScanning()
        stopServer()
    }
}
