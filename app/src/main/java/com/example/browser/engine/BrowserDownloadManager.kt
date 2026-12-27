package com.example.browser.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.example.R
import com.example.browser.data.BrowserDownloadDao
import com.example.browser.data.BrowserDownloadEntity
import com.example.browser.data.BrowserSettingsStore
import com.example.browser.di.BrowserHttpClient
import com.example.browser.model.BrowserDownloadItem
import com.example.browser.model.BrowserSettings
import com.example.browser.model.DownloadAccelerationMode
import com.example.browser.model.DownloadLiveMetrics
import com.example.browser.model.DownloadLocationMode
import com.example.browser.model.DownloadStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request

@Singleton
class BrowserDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadDao: BrowserDownloadDao,
    private val settingsStore: BrowserSettingsStore,
    @BrowserHttpClient private val okHttpClient: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeCalls = ConcurrentHashMap<String, MutableList<Call>>()
    private val stopSignals = ConcurrentHashMap<String, DownloadStatus>()
    private val byteCounters = ConcurrentHashMap<String, AtomicLong>()
    private val totalByteTrackers = ConcurrentHashMap<String, AtomicLong>()
    private val sessionTrackers = ConcurrentHashMap<String, SessionSpeedTracker>()
    private val liveMetricsMap = MutableStateFlow<Map<String, DownloadLiveMetrics>>(emptyMap())
    private var telemetryJob: Job? = null

    init {
        BrowserDownloadActionBus.listener = { action, downloadId ->
            when (action) {
                BrowserDownloadActionReceiver.ACTION_PAUSE -> pauseDownload(downloadId)
                BrowserDownloadActionReceiver.ACTION_RESUME -> resumeDownload(downloadId)
                BrowserDownloadActionReceiver.ACTION_CANCEL -> cancelDownload(downloadId)
            }
        }
    }

    val downloadsFlow: Flow<List<BrowserDownloadItem>> =
        combine(downloadDao.observeAll(), liveMetricsMap) { entities, metricsById ->
            entities.map { entity ->
                val base = entity.toModel()
                val m = metricsById[entity.id]
                if (m != null) {
                    base.copy(
                        currentSpeedBytesPerSec = m.currentSpeedBytesPerSec,
                        averageSpeedBytesPerSec = m.averageSpeedBytesPerSec,
                        etaSeconds = m.etaSeconds,
                        completedDurationMs = m.completedDurationMs,
                        isParallel = m.isParallel,
                        segmentsActive = m.segmentsActive,
                        isResumable = m.isResumable,
                        hasSpeedSample = m.hasSpeedSample,
                        waitingForWifi = m.waitingForWifi
                    )
                } else {
                    base
                }
            }
        }

    suspend fun enqueueDownload(
        url: String,
        suggestedFileName: String,
        mimeType: String,
        expectedTotalBytes: Long = -1L
    ): Result<BrowserDownloadItem> {
        if (!BrowserUrlHelper.isSafeWebViewUrl(url)) {
            return Result.failure(
                IllegalArgumentException(context.getString(R.string.browser_download_unsupported_url))
            )
        }

        // Prevent duplicate active downloads for the exact same URL
        val normalizedUrl = url.trim()
        val existingActive = downloadDao.getAllOnce().firstOrNull {
            it.url.trim().equals(normalizedUrl, ignoreCase = false) &&
                (it.statusName == DownloadStatus.QUEUED.name ||
                    it.statusName == DownloadStatus.DOWNLOADING.name ||
                    it.statusName == DownloadStatus.PAUSED.name)
        }
        if (existingActive != null) {
            return Result.failure(
                IllegalStateException(context.getString(R.string.browser_download_duplicate_error))
            )
        }

        val settings = settingsStore.settingsFlow.first()
        val sanitized = BrowserUrlHelper.sanitizeFileName(suggestedFileName, mimeType)
        val resolvedMime = BrowserUrlHelper.resolveMimeType(sanitized, mimeType)
        val existingNames = collectExistingDownloadNames(settings)
        val uniqueFileName = BrowserUrlHelper.deduplicateFileName(sanitized, existingNames)

        val id = UUID.randomUUID().toString()
        val stagingFile = File(stagingDir(), "$id.part")
        val now = System.currentTimeMillis()
        val entity = BrowserDownloadEntity(
            id = id,
            url = normalizedUrl,
            fileName = uniqueFileName,
            mimeType = resolvedMime,
            totalBytes = expectedTotalBytes.coerceAtLeast(0L),
            downloadedBytes = 0L,
            statusName = DownloadStatus.QUEUED.name,
            localUriString = null,
            stagingPath = stagingFile.absolutePath,
            displayFolder = settings.resolvedDownloadLocationLabel,
            errorMessage = null,
            createdAtMs = now,
            updatedAtMs = now
        )
        downloadDao.upsert(entity)
        scheduleNextDownloads()
        return Result.success(entity.toModel())
    }

    fun pauseDownload(id: String) {
        stopSignals[id] = DownloadStatus.PAUSED
        cancelCallsFor(id)
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            if (current.statusName == DownloadStatus.DOWNLOADING.name ||
                current.statusName == DownloadStatus.QUEUED.name
            ) {
                val stagedBytes = measureStagedBytes(id, current.stagingPath, current.downloadedBytes)
                downloadDao.upsert(
                    current.copy(
                        downloadedBytes = stagedBytes,
                        statusName = DownloadStatus.PAUSED.name,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
                updateMetrics(id) {
                    it.copy(currentSpeedBytesPerSec = 0L, hasSpeedSample = false, waitingForWifi = false)
                }
                val pct = if (current.totalBytes > 0L) {
                    ((stagedBytes * 100L) / current.totalBytes).toInt().coerceIn(0, 100)
                } else -1
                BrowserNotificationHelper.showDownloadProgress(
                    context = context,
                    downloadId = id,
                    fileName = current.fileName,
                    body = "Paused • ${BrowserUrlHelper.formatBytes(stagedBytes)}",
                    progressPercent = pct,
                    isPaused = true
                )
            }
            scheduleNextDownloads()
        }
    }

    fun resumeDownload(id: String) {
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            if (current.statusName == DownloadStatus.COMPLETED.name) return@launch
            stopSignals.remove(id)
            downloadDao.upsert(
                current.copy(
                    statusName = DownloadStatus.QUEUED.name,
                    errorMessage = null,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            updateMetrics(id) { it.copy(waitingForWifi = false) }
            scheduleNextDownloads()
        }
    }

    fun retryDownload(id: String) {
        resumeDownload(id)
    }

    fun cancelDownload(id: String) {
        stopSignals[id] = DownloadStatus.CANCELLED
        cancelCallsFor(id)
        activeJobs.remove(id)?.cancel()
        BrowserNotificationHelper.cancelDownloadNotification(context, id)
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            cleanupTempFiles(id, current.stagingPath)
            downloadDao.upsert(
                current.copy(
                    statusName = DownloadStatus.CANCELLED.name,
                    stagingPath = null,
                    errorMessage = null,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            clearTrackingState(id)
            scheduleNextDownloads()
        }
    }

    fun deleteDownload(id: String) {
        stopSignals[id] = DownloadStatus.CANCELLED
        cancelCallsFor(id)
        activeJobs.remove(id)?.cancel()
        BrowserNotificationHelper.cancelDownloadNotification(context, id)
        scope.launch {
            val current = downloadDao.getById(id)
            if (current != null) {
                cleanupTempFiles(id, current.stagingPath)
                deletePersistedFile(current.localUriString)
            }
            downloadDao.deleteById(id)
            clearTrackingState(id)
            scheduleNextDownloads()
        }
    }

    fun clearFinished() {
        scope.launch {
            downloadDao.clearFinished()
        }
    }

    fun buildOpenFileIntent(item: BrowserDownloadItem): Intent? {
        val uriString = item.localUriString ?: return null
        val uri = resolvePlayableContentUri(uriString) ?: return null
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, item.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildShareFileIntent(item: BrowserDownloadItem): Intent? {
        val uriString = item.localUriString ?: return null
        val uri = resolvePlayableContentUri(uriString) ?: return null
        val share = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, item.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(share, context.getString(R.string.browser_share_file_chooser)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun scheduleNextDownloads() {
        scope.launch {
            val settings = settingsStore.settingsFlow.first()
            val network = detectNetworkState()

            // Respect Wi-Fi only mode
            if (settings.wifiOnlyDownloads && network == NetworkType.METERED_MOBILE) {
                val queued = downloadDao.getAllOnce().filter {
                    it.statusName == DownloadStatus.QUEUED.name
                }
                queued.forEach { entity ->
                    updateMetrics(entity.id) { it.copy(waitingForWifi = true) }
                }
                return@launch
            }

            val maxAllowed = when {
                settings.downloadAccelerationMode == DownloadAccelerationMode.AUTOMATIC &&
                    network == NetworkType.METERED_MOBILE -> {
                    settings.maxSimultaneousDownloads.coerceIn(1, 2)
                }
                else -> settings.maxSimultaneousDownloads.coerceIn(1, 5)
            }

            val runningCount = activeJobs.values.count { it.isActive }
            val availableSlots = (maxAllowed - runningCount).coerceAtLeast(0)
            if (availableSlots == 0) {
                ensureTelemetryLoop()
                return@launch
            }

            val queued = downloadDao.getAllOnce()
                .filter { it.statusName == DownloadStatus.QUEUED.name }
                .sortedBy { it.createdAtMs }
                .filter { activeJobs[it.id]?.isActive != true }

            queued.take(availableSlots).forEach { entity ->
                updateMetrics(entity.id) { it.copy(waitingForWifi = false) }
                launchDownloadJob(entity, settings, network)
            }
            ensureTelemetryLoop()
        }
    }

    private fun launchDownloadJob(
        initialEntity: BrowserDownloadEntity,
        settings: BrowserSettings,
        network: NetworkType
    ) {
        if (activeJobs[initialEntity.id]?.isActive == true) return
        stopSignals.remove(initialEntity.id)

        val job = scope.launch {
            val stagingFile = File(
                initialEntity.stagingPath ?: File(stagingDir(), "${initialEntity.id}.part").absolutePath
            )
            stagingFile.parentFile?.mkdirs()

            var current = initialEntity.copy(
                stagingPath = stagingFile.absolutePath,
                statusName = DownloadStatus.DOWNLOADING.name,
                errorMessage = null,
                updatedAtMs = System.currentTimeMillis()
            )
            downloadDao.upsert(current)

            val counter = AtomicLong(measureStagedBytes(current.id, stagingFile.absolutePath, current.downloadedBytes))
            val totalTracker = AtomicLong(current.totalBytes)
            val startWallMs = System.currentTimeMillis()
            byteCounters[current.id] = counter
            totalByteTrackers[current.id] = totalTracker
            sessionTrackers[current.id] = SessionSpeedTracker(
                startBytes = counter.get(),
                startTimeMs = startWallMs
            )
            ensureTelemetryLoop()

            try {
                // Step 1: Probe server capabilities (Content-Length, Accept-Ranges) when starting fresh
                val existingSingleBytes = if (stagingFile.exists()) stagingFile.length() else 0L
                val existingSegments = listSegmentFiles(current.id)
                val useAuto = settings.downloadAccelerationMode == DownloadAccelerationMode.AUTOMATIC
                val allowParallel = useAuto && settings.parallelDownloadsEnabled && existingSingleBytes == 0L

                val probe = if (allowParallel && existingSegments.isEmpty()) {
                    probeServer(current.url)
                } else {
                    null
                }

                if (probe != null && probe.contentLength > 0L) {
                    totalTracker.set(probe.contentLength)
                    current = current.copy(totalBytes = probe.contentLength)
                    downloadDao.upsert(current)
                }

                // Storage pre-flight check
                val expectedSize = totalTracker.get()
                if (expectedSize > 0L && !hasEnoughStorage(expectedSize - counter.get())) {
                    throw InsufficientStorageException(context.getString(R.string.browser_download_insufficient_storage))
                }

                val canRunParallel = existingSegments.isNotEmpty() || (
                    allowParallel &&
                        probe != null &&
                        probe.supportsRanges &&
                        probe.contentLength >= MIN_PARALLEL_FILE_BYTES
                    )

                if (canRunParallel) {
                    val totalSize = probe?.contentLength ?: current.totalBytes
                    val segmentCount = if (existingSegments.isNotEmpty()) {
                        existingSegments.size
                    } else {
                        chooseSegmentCount(totalSize, network)
                    }
                    totalTracker.set(totalSize)
                    updateMetrics(current.id) {
                        it.copy(
                            isParallel = true,
                            segmentsActive = segmentCount,
                            isResumable = true
                        )
                    }
                    val parallelOk = downloadParallelWithFallback(
                        entity = current,
                        totalBytes = totalSize,
                        segmentCount = segmentCount,
                        stagingFile = stagingFile,
                        counter = counter
                    )
                    if (!parallelOk) {
                        // Clean fallback to single-stream download
                        deleteSegmentFiles(current.id)
                        counter.set(0L)
                        sessionTrackers[current.id] = SessionSpeedTracker(0L, System.currentTimeMillis())
                        updateMetrics(current.id) {
                            it.copy(isParallel = false, segmentsActive = 1)
                        }
                        current = downloadSingleStreamWithRetry(
                            entity = current,
                            stagingFile = stagingFile,
                            counter = counter,
                            totalTracker = totalTracker
                        )
                    }
                } else {
                    updateMetrics(current.id) {
                        it.copy(
                            isParallel = false,
                            segmentsActive = 1,
                            isResumable = probe?.supportsRanges ?: false
                        )
                    }
                    current = downloadSingleStreamWithRetry(
                        entity = current,
                        stagingFile = stagingFile,
                        counter = counter,
                        totalTracker = totalTracker
                    )
                }

                if (stopSignals[current.id] != null) {
                    throw CancellationException(stopSignals[current.id]!!.name)
                }

                // Integrity check when Content-Length was explicitly declared
                val finalStagedSize = stagingFile.length().takeIf { it > 0L } ?: counter.get()
                val declaredTotal = totalTracker.get()
                if (declaredTotal > 0L && finalStagedSize < declaredTotal) {
                    throw IOException("Incomplete file received (${BrowserUrlHelper.formatBytes(finalStagedSize)} / ${BrowserUrlHelper.formatBytes(declaredTotal)})")
                }

                val savedUri = persistCompletedFile(
                    stagingFile = stagingFile,
                    fileName = current.fileName,
                    mimeType = current.mimeType,
                    settings = settings
                )
                cleanupTempFiles(current.id, stagingFile.absolutePath)

                val elapsedMs = (System.currentTimeMillis() - startWallMs).coerceAtLeast(1000L)
                val avgSpeed = if (elapsedMs > 0L) ((finalStagedSize * 1000L) / elapsedMs) else 0L

                current = current.copy(
                    statusName = DownloadStatus.COMPLETED.name,
                    downloadedBytes = finalStagedSize,
                    totalBytes = if (declaredTotal > 0L) declaredTotal else finalStagedSize,
                    localUriString = savedUri,
                    stagingPath = null,
                    errorMessage = null,
                    updatedAtMs = System.currentTimeMillis()
                )
                downloadDao.upsert(current)
                updateMetrics(current.id) {
                    it.copy(
                        currentSpeedBytesPerSec = 0L,
                        averageSpeedBytesPerSec = avgSpeed,
                        etaSeconds = 0L,
                        completedDurationMs = elapsedMs,
                        hasSpeedSample = avgSpeed > 0L,
                        waitingForWifi = false
                    )
                }
                BrowserNotificationHelper.showDownloadCompleted(
                    context = context,
                    downloadId = current.id,
                    fileName = current.fileName,
                    folderLabel = current.displayFolder,
                    durationLabel = BrowserUrlHelper.formatDurationWords(elapsedMs)
                )
            } catch (ce: CancellationException) {
                val signal = stopSignals.remove(current.id)
                when (signal) {
                    DownloadStatus.PAUSED -> {
                        val bytes = measureStagedBytes(current.id, stagingFile.absolutePath, counter.get())
                        downloadDao.upsert(
                            current.copy(
                                downloadedBytes = bytes,
                                totalBytes = totalTracker.get(),
                                statusName = DownloadStatus.PAUSED.name,
                                updatedAtMs = System.currentTimeMillis()
                            )
                        )
                        updateMetrics(current.id) {
                            it.copy(currentSpeedBytesPerSec = 0L, hasSpeedSample = false)
                        }
                    }
                    DownloadStatus.CANCELLED -> {
                        cleanupTempFiles(current.id, stagingFile.absolutePath)
                        downloadDao.upsert(
                            current.copy(
                                statusName = DownloadStatus.CANCELLED.name,
                                stagingPath = null,
                                updatedAtMs = System.currentTimeMillis()
                            )
                        )
                        clearTrackingState(current.id)
                        BrowserNotificationHelper.cancelDownloadNotification(context, current.id)
                    }
                    else -> Unit
                }
            } catch (error: Throwable) {
                val bytes = measureStagedBytes(current.id, stagingFile.absolutePath, counter.get())
                val errorText = when (error) {
                    is InsufficientStorageException -> error.message
                    else -> error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: context.getString(R.string.browser_download_failed_generic)
                }
                downloadDao.upsert(
                    current.copy(
                        downloadedBytes = bytes,
                        totalBytes = totalTracker.get(),
                        statusName = DownloadStatus.FAILED.name,
                        errorMessage = errorText,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
                updateMetrics(current.id) {
                    it.copy(currentSpeedBytesPerSec = 0L, hasSpeedSample = false, waitingForWifi = false)
                }
                BrowserNotificationHelper.showDownloadFailed(
                    context = context,
                    downloadId = current.id,
                    fileName = current.fileName,
                    reason = errorText
                )
            } finally {
                activeCalls.remove(current.id)
                activeJobs.remove(current.id)
                byteCounters.remove(current.id)
                totalByteTrackers.remove(current.id)
                sessionTrackers.remove(current.id)
                scheduleNextDownloads()
            }
        }

        activeJobs[initialEntity.id] = job
    }

    private suspend fun downloadParallelWithFallback(
        entity: BrowserDownloadEntity,
        totalBytes: Long,
        segmentCount: Int,
        stagingFile: File,
        counter: AtomicLong
    ): Boolean {
        if (totalBytes <= 0L || segmentCount < 2) return false
        val partSize = totalBytes / segmentCount
        val ranges = (0 until segmentCount).map { idx ->
            val start = idx * partSize
            val end = if (idx == segmentCount - 1) totalBytes - 1L else ((idx + 1) * partSize - 1L)
            SegmentSpec(
                index = idx,
                startByte = start,
                endByte = end,
                file = File(stagingDir(), "${entity.id}.seg$idx.part")
            )
        }

        // Seed counter with any already-downloaded segment bytes (resumed parallel download)
        val initialBytes = ranges.sumOf { if (it.file.exists()) it.file.length() else 0L }
        counter.set(initialBytes)
        sessionTrackers[entity.id] = SessionSpeedTracker(initialBytes, System.currentTimeMillis())

        val results = try {
            coroutineScope {
                ranges.map { seg ->
                    async(Dispatchers.IO) {
                        downloadSegmentWithRetry(entity.id, entity.url, seg, counter)
                    }
                }.awaitAll()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            return false
        }

        if (results.any { !it }) return false
        if (stopSignals[entity.id] != null) {
            throw CancellationException(stopSignals[entity.id]!!.name)
        }

        // Stream-merge segments sequentially to final staging file without RAM bloat
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        FileOutputStream(stagingFile, false).use { out ->
            for (seg in ranges) {
                FileInputStream(seg.file).use { input ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                    }
                }
                runCatching { seg.file.delete() }
            }
            out.flush()
        }
        return true
    }

    private suspend fun downloadSegmentWithRetry(
        downloadId: String,
        url: String,
        segment: SegmentSpec,
        counter: AtomicLong
    ): Boolean {
        val expectedLen = segment.endByte - segment.startByte + 1L
        if (segment.file.exists() && segment.file.length() >= expectedLen) {
            return true
        }

        var attempt = 0
        while (attempt <= MAX_RETRIES) {
            if (stopSignals[downloadId] != null) {
                throw CancellationException(stopSignals[downloadId]!!.name)
            }
            try {
                val existing = if (segment.file.exists()) segment.file.length() else 0L
                val rangeStart = segment.startByte + existing
                if (rangeStart > segment.endByte) return true

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Range", "bytes=$rangeStart-${segment.endByte}")
                    .build()

                val call = okHttpClient.newCall(request)
                registerCall(downloadId, call)
                try {
                    call.execute().use { response ->
                        if (response.code == 200) {
                            // Server ignored Range header; trigger clean single-stream fallback
                            return false
                        }
                        if (response.code != 206) {
                            if (isRetryableHttpCode(response.code) && attempt < MAX_RETRIES) {
                                throw RetryableHttpException("HTTP ${response.code}")
                            }
                            return false
                        }
                        val body = response.body ?: return false
                        FileOutputStream(segment.file, existing > 0L).use { fos ->
                            body.byteStream().use { input ->
                                val buffer = ByteArray(STREAM_BUFFER_BYTES)
                                while (true) {
                                    if (stopSignals[downloadId] != null) {
                                        throw CancellationException(stopSignals[downloadId]!!.name)
                                    }
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    fos.write(buffer, 0, read)
                                    counter.addAndGet(read.toLong())
                                }
                                fos.flush()
                            }
                        }
                    }
                } finally {
                    unregisterCall(downloadId, call)
                }
                return true
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                if (isInsufficientStorageError(err)) throw InsufficientStorageException(context.getString(R.string.browser_download_insufficient_storage))
                if (attempt >= MAX_RETRIES) return false
                delay(backoffDelayMs(attempt))
                attempt++
            }
        }
        return false
    }

    private suspend fun downloadSingleStreamWithRetry(
        entity: BrowserDownloadEntity,
        stagingFile: File,
        counter: AtomicLong,
        totalTracker: AtomicLong
    ): BrowserDownloadEntity {
        var current = entity
        var attempt = 0
        while (true) {
            if (stopSignals[current.id] != null) {
                throw CancellationException(stopSignals[current.id]!!.name)
            }
            try {
                val existingBytes = if (stagingFile.exists()) stagingFile.length() else 0L
                val requestBuilder = Request.Builder()
                    .url(current.url)
                    .header("User-Agent", USER_AGENT)
                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                val call = okHttpClient.newCall(requestBuilder.build())
                registerCall(current.id, call)
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful && response.code != 206) {
                            if (isRetryableHttpCode(response.code) && attempt < MAX_RETRIES) {
                                throw RetryableHttpException("HTTP ${response.code}")
                            }
                            throw IOException("HTTP ${response.code}")
                        }
                        val body = response.body ?: throw IOException("Empty response body")
                        val isPartialResume = response.code == 206 && existingBytes > 0L
                        val acceptRanges = response.header("Accept-Ranges")
                            ?.contains("bytes", ignoreCase = true) == true || isPartialResume
                        updateMetrics(current.id) { it.copy(isResumable = acceptRanges) }

                        var downloaded = if (isPartialResume) existingBytes else 0L
                        counter.set(downloaded)
                        val bodyLength = body.contentLength()
                        val totalBytes = when {
                            isPartialResume && bodyLength > 0L -> downloaded + bodyLength
                            bodyLength > 0L -> bodyLength
                            totalTracker.get() > 0L -> totalTracker.get()
                            else -> 0L
                        }
                        totalTracker.set(totalBytes)
                        current = current.copy(
                            totalBytes = totalBytes,
                            downloadedBytes = downloaded,
                            updatedAtMs = System.currentTimeMillis()
                        )
                        downloadDao.upsert(current)

                        FileOutputStream(stagingFile, isPartialResume).use { fos ->
                            body.byteStream().use { input ->
                                val buffer = ByteArray(STREAM_BUFFER_BYTES)
                                var lastDbWriteMs = 0L
                                while (true) {
                                    if (stopSignals[current.id] != null) {
                                        throw CancellationException(stopSignals[current.id]!!.name)
                                    }
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    fos.write(buffer, 0, read)
                                    downloaded += read
                                    counter.set(downloaded)
                                    val now = System.currentTimeMillis()
                                    if (now - lastDbWriteMs >= DB_UPDATE_INTERVAL_MS) {
                                        lastDbWriteMs = now
                                        current = current.copy(
                                            downloadedBytes = downloaded,
                                            totalBytes = totalBytes,
                                            updatedAtMs = now
                                        )
                                        downloadDao.upsert(current)
                                    }
                                }
                                fos.flush()
                            }
                        }
                        current = current.copy(downloadedBytes = downloaded, totalBytes = totalBytes)
                    }
                } finally {
                    unregisterCall(current.id, call)
                }
                return current
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                if (isInsufficientStorageError(err)) {
                    throw InsufficientStorageException(context.getString(R.string.browser_download_insufficient_storage))
                }
                if (attempt >= MAX_RETRIES) throw err
                delay(backoffDelayMs(attempt))
                attempt++
            }
        }
    }

    private fun probeServer(url: String): ServerProbeResult? {
        return runCatching {
            val headReq = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", USER_AGENT)
                .build()
            okHttpClient.newCall(headReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val length = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    val acceptsRanges = resp.header("Accept-Ranges")
                        ?.contains("bytes", ignoreCase = true) == true
                    if (length > 0L && acceptsRanges) {
                        return@runCatching ServerProbeResult(contentLength = length, supportsRanges = true)
                    }
                    if (length > 0L) {
                        return@runCatching ServerProbeResult(contentLength = length, supportsRanges = false)
                    }
                }
            }
            // Fallback lightweight byte 0-0 probe if HEAD is blocked or omits headers
            val rangeReq = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Range", "bytes=0-0")
                .build()
            okHttpClient.newCall(rangeReq).execute().use { resp ->
                if (resp.code == 206) {
                    val total = resp.header("Content-Range")
                        ?.substringAfter('/', "")
                        ?.trim()
                        ?.toLongOrNull() ?: -1L
                    ServerProbeResult(contentLength = total, supportsRanges = total > 0L)
                } else {
                    val len = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    ServerProbeResult(contentLength = len, supportsRanges = false)
                }
            }
        }.getOrNull()
    }

    private fun ensureTelemetryLoop() {
        if (telemetryJob?.isActive == true) return
        telemetryJob = scope.launch {
            while (true) {
                val activeIds = activeJobs.entries.filter { it.value.isActive }.map { it.key }
                if (activeIds.isEmpty()) {
                    BrowserDownloadService.stop(context)
                    break
                }

                val settings = settingsStore.settingsFlow.first()
                val now = System.currentTimeMillis()
                var primaryItem: BrowserDownloadItem? = null

                for (id in activeIds) {
                    val bytes = byteCounters[id]?.get() ?: continue
                    val total = totalByteTrackers[id]?.get() ?: 0L
                    val tracker = sessionTrackers[id] ?: continue
                    val snapshot = tracker.recordAndCompute(bytes, total, now)

                    updateMetrics(id) { prev ->
                        prev.copy(
                            currentSpeedBytesPerSec = snapshot.currentSpeedBps,
                            averageSpeedBytesPerSec = snapshot.averageSpeedBps,
                            etaSeconds = snapshot.etaSeconds,
                            elapsedDurationMs = snapshot.elapsedMs,
                            hasSpeedSample = snapshot.hasSample
                        )
                    }

                    val entity = downloadDao.getById(id)
                    if (entity != null && entity.statusName == DownloadStatus.DOWNLOADING.name) {
                        val updated = entity.copy(
                            downloadedBytes = bytes,
                            totalBytes = if (total > 0L) total else entity.totalBytes,
                            updatedAtMs = now
                        )
                        downloadDao.upsert(updated)
                        val itemModel = updated.toModel().copy(
                            currentSpeedBytesPerSec = snapshot.currentSpeedBps,
                            averageSpeedBytesPerSec = snapshot.averageSpeedBps,
                            etaSeconds = snapshot.etaSeconds,
                            hasSpeedSample = snapshot.hasSample
                        )
                        if (primaryItem == null) primaryItem = itemModel
                    }
                }

                primaryItem?.let { item ->
                    BrowserDownloadService.updateForActive(
                        context = context,
                        primaryItem = item,
                        activeCount = activeIds.size,
                        showSpeed = settings.showDownloadSpeed,
                        showEta = settings.showRemainingTime
                    )
                }

                delay(TELEMETRY_INTERVAL_MS)
            }
        }
    }

    private fun updateMetrics(id: String, transform: (DownloadLiveMetrics) -> DownloadLiveMetrics) {
        liveMetricsMap.update { current ->
            val prev = current[id] ?: DownloadLiveMetrics()
            current + (id to transform(prev))
        }
    }

    private fun clearTrackingState(id: String) {
        byteCounters.remove(id)
        totalByteTrackers.remove(id)
        sessionTrackers.remove(id)
        liveMetricsMap.update { it - id }
    }

    private fun registerCall(id: String, call: Call) {
        val list = activeCalls.getOrPut(id) { mutableListOf() }
        synchronized(list) { list.add(call) }
    }

    private fun unregisterCall(id: String, call: Call) {
        val list = activeCalls[id] ?: return
        synchronized(list) { list.remove(call) }
    }

    private fun cancelCallsFor(id: String) {
        val list = activeCalls.remove(id) ?: return
        synchronized(list) {
            list.forEach { runCatching { it.cancel() } }
            list.clear()
        }
    }

    private fun detectNetworkState(): NetworkType {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkType.UNMETERED_WIFI
        val activeNetwork = cm.activeNetwork ?: return NetworkType.NONE
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return NetworkType.NONE
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkType.UNMETERED_WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.METERED_MOBILE
            else -> if (cm.isActiveNetworkMetered) NetworkType.METERED_MOBILE else NetworkType.UNMETERED_WIFI
        }
    }

    private fun chooseSegmentCount(totalBytes: Long, network: NetworkType): Int {
        return when (network) {
            NetworkType.METERED_MOBILE -> 2
            else -> if (totalBytes >= LARGE_FILE_4_SEGMENTS_BYTES) 4 else 2
        }
    }

    private fun hasEnoughStorage(requiredBytes: Long): Boolean {
        if (requiredBytes <= 0L) return true
        return runCatching {
            val stats = StatFs(stagingDir().absolutePath)
            stats.availableBytes > requiredBytes + STORAGE_SAFETY_MARGIN_BYTES
        }.getOrDefault(true)
    }

    private fun isInsufficientStorageError(error: Throwable): Boolean {
        val msg = error.message.orEmpty()
        return msg.contains("ENOSPC", ignoreCase = true) ||
            msg.contains("No space left", ignoreCase = true)
    }

    private fun isRetryableHttpCode(code: Int): Boolean =
        code == 429 || code == 500 || code == 502 || code == 503 || code == 504

    private fun backoffDelayMs(attempt: Int): Long = 1000L shl attempt.coerceIn(0, 3)

    private fun listSegmentFiles(id: String): List<File> {
        return stagingDir().listFiles()
            ?.filter { it.name.startsWith("$id.seg") && it.name.endsWith(".part") }
            ?.sortedBy { it.name }
            .orEmpty()
    }

    private fun deleteSegmentFiles(id: String) {
        listSegmentFiles(id).forEach { runCatching { it.delete() } }
    }

    private fun cleanupTempFiles(id: String, stagingPath: String?) {
        stagingPath?.let { runCatching { File(it).delete() } }
        deleteSegmentFiles(id)
    }

    private fun measureStagedBytes(id: String, stagingPath: String?, fallback: Long): Long {
        val segs = listSegmentFiles(id)
        if (segs.isNotEmpty()) return segs.sumOf { it.length() }
        val fileLen = stagingPath?.let { File(it).takeIf(File::exists)?.length() }
        return fileLen ?: fallback
    }

    private suspend fun collectExistingDownloadNames(settings: BrowserSettings): Set<String> {
        val names = mutableSetOf<String>()
        downloadDao.getAllOnce()
            .filter { it.statusName != DownloadStatus.CANCELLED.name }
            .forEach { names += it.fileName }

        if (settings.downloadLocationMode == DownloadLocationMode.CUSTOM_FOLDER &&
            !settings.customDownloadTreeUri.isNullOrBlank()
        ) {
            runCatching {
                val tree = DocumentFile.fromTreeUri(context, Uri.parse(settings.customDownloadTreeUri))
                tree?.listFiles()?.mapNotNull { it.name }?.forEach { names += it }
            }
        } else {
            val extDir = fallbackDownloadsDir()
            extDir.listFiles()?.forEach { names += it.name }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    val projection = arrayOf(MediaStore.Downloads.DISPLAY_NAME)
                    val selection = "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
                    val args = arrayOf("%FAZA Browser%")
                    context.contentResolver.query(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        projection,
                        selection,
                        args,
                        null
                    )?.use { cursor ->
                        val col = cursor.getColumnIndex(MediaStore.Downloads.DISPLAY_NAME)
                        if (col >= 0) {
                            while (cursor.moveToNext()) {
                                cursor.getString(col)?.let { names += it }
                            }
                        }
                    }
                }
            }
        }
        return names
    }

    private fun persistCompletedFile(
        stagingFile: File,
        fileName: String,
        mimeType: String,
        settings: BrowserSettings
    ): String {
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        if (settings.downloadLocationMode == DownloadLocationMode.CUSTOM_FOLDER &&
            !settings.customDownloadTreeUri.isNullOrBlank()
        ) {
            val treeUri = Uri.parse(settings.customDownloadTreeUri)
            val treeDoc = DocumentFile.fromTreeUri(context, treeUri)
            val created = treeDoc?.createFile(mimeType, fileName)
            if (created != null) {
                context.contentResolver.openOutputStream(created.uri)?.use { out ->
                    FileInputStream(stagingFile).use { input ->
                        while (true) {
                            val r = input.read(buffer)
                            if (r == -1) break
                            out.write(buffer, 0, r)
                        }
                    }
                }
                return created.uri.toString()
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/FAZA Browser")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val insertedUri = runCatching {
                resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            }.getOrNull()
            if (insertedUri != null) {
                val writeOk = runCatching {
                    resolver.openOutputStream(insertedUri)?.use { out ->
                        FileInputStream(stagingFile).use { input ->
                            while (true) {
                                val r = input.read(buffer)
                                if (r == -1) break
                                out.write(buffer, 0, r)
                            }
                        }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(insertedUri, values, null, null)
                    true
                }.getOrDefault(false)
                if (writeOk) {
                    return insertedUri.toString()
                } else {
                    runCatching { resolver.delete(insertedUri, null, null) }
                }
            }
        }

        val targetDir = fallbackDownloadsDir().apply { mkdirs() }
        val targetFile = File(targetDir, fileName)
        FileInputStream(stagingFile).use { input ->
            FileOutputStream(targetFile).use { out ->
                while (true) {
                    val r = input.read(buffer)
                    if (r == -1) break
                    out.write(buffer, 0, r)
                }
            }
        }
        return Uri.fromFile(targetFile).toString()
    }

    private fun deletePersistedFile(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(uriString)
            when (uri.scheme) {
                "file" -> uri.path?.let { File(it).delete() }
                "content" -> {
                    val doc = DocumentFile.fromSingleUri(context, uri)
                    if (doc != null && doc.exists()) {
                        doc.delete()
                    } else {
                        context.contentResolver.delete(uri, null, null)
                    }
                }
            }
        }
    }

    private fun resolvePlayableContentUri(uriString: String): Uri? {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        if (uri.scheme == "file") {
            val file = uri.path?.let { File(it) } ?: return null
            if (!file.exists()) return null
            return runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()
        }
        return uri
    }

    private fun stagingDir(): File = File(context.filesDir, "faza_browser_tmp").apply { mkdirs() }

    private fun fallbackDownloadsDir(): File {
        val ext = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        return if (ext != null) {
            File(ext, "FAZA Browser")
        } else {
            File(context.filesDir, "faza_browser_downloads")
        }
    }

    private enum class NetworkType { UNMETERED_WIFI, METERED_MOBILE, NONE }

    private data class ServerProbeResult(
        val contentLength: Long,
        val supportsRanges: Boolean
    )

    private data class SegmentSpec(
        val index: Int,
        val startByte: Long,
        val endByte: Long,
        val file: File
    )

    private data class SpeedSnapshot(
        val currentSpeedBps: Long,
        val averageSpeedBps: Long,
        val etaSeconds: Long,
        val elapsedMs: Long,
        val hasSample: Boolean
    )

    private class SessionSpeedTracker(
        private val startBytes: Long,
        private val startTimeMs: Long
    ) {
        private val samples = ArrayDeque<Pair<Long, Long>>()

        init {
            samples.addLast(startTimeMs to startBytes)
        }

        @Synchronized
        fun recordAndCompute(currentBytes: Long, totalBytes: Long, nowMs: Long): SpeedSnapshot {
            samples.addLast(nowMs to currentBytes)
            val cutoffMs = nowMs - SPEED_WINDOW_MS
            while (samples.size > 2 && samples.first().first < cutoffMs) {
                samples.removeFirst()
            }

            val elapsedMs = (nowMs - startTimeMs).coerceAtLeast(1L)
            val sessionBytes = (currentBytes - startBytes).coerceAtLeast(0L)
            val avgSpeed = if (elapsedMs >= 250L && sessionBytes > 0L) {
                (sessionBytes * 1000L) / elapsedMs
            } else {
                0L
            }

            val first = samples.first()
            val windowElapsedMs = (nowMs - first.first).coerceAtLeast(1L)
            val windowDeltaBytes = (currentBytes - first.second).coerceAtLeast(0L)
            val hasSample = windowElapsedMs >= 250L && (windowDeltaBytes > 0L || avgSpeed > 0L)
            val recentSpeed = if (windowElapsedMs >= 250L && windowDeltaBytes > 0L) {
                (windowDeltaBytes * 1000L) / windowElapsedMs
            } else {
                avgSpeed
            }

            val eta = when {
                totalBytes <= 0L -> DownloadLiveMetrics.ETA_UNKNOWN
                !hasSample || recentSpeed <= 0L -> DownloadLiveMetrics.ETA_CALCULATING
                else -> {
                    val remaining = (totalBytes - currentBytes).coerceAtLeast(0L)
                    remaining / recentSpeed
                }
            }

            return SpeedSnapshot(
                currentSpeedBps = recentSpeed,
                averageSpeedBps = avgSpeed,
                etaSeconds = eta,
                elapsedMs = elapsedMs,
                hasSample = hasSample
            )
        }
    }

    private class RetryableHttpException(message: String) : IOException(message)
    private class InsufficientStorageException(message: String) : IOException(message)

    companion object {
        private const val USER_AGENT = "FAZABrowser/1.9 Android"
        private const val STREAM_BUFFER_BYTES = 64 * 1024
        private const val TELEMETRY_INTERVAL_MS = 700L
        private const val DB_UPDATE_INTERVAL_MS = 1000L
        private const val SPEED_WINDOW_MS = 4000L
        private const val MIN_PARALLEL_FILE_BYTES = 2L * 1024L * 1024L
        private const val LARGE_FILE_4_SEGMENTS_BYTES = 16L * 1024L * 1024L
        private const val STORAGE_SAFETY_MARGIN_BYTES = 2L * 1024L * 1024L
        private const val MAX_RETRIES = 3
    }
}
