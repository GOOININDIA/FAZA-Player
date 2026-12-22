package com.example.browser.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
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
import com.example.browser.model.DownloadLocationMode
import com.example.browser.model.DownloadStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val stopSignals = ConcurrentHashMap<String, DownloadStatus>()

    val downloadsFlow: Flow<List<BrowserDownloadItem>> =
        downloadDao.observeAll().map { entities -> entities.map { it.toModel() } }

    suspend fun enqueueDownload(
        url: String,
        suggestedFileName: String,
        mimeType: String,
        expectedTotalBytes: Long = -1L
    ): Result<BrowserDownloadItem> {
        if (!BrowserUrlHelper.isSafeWebViewUrl(url)) {
            return Result.failure(IllegalArgumentException(context.getString(R.string.browser_download_unsupported_url)))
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
            url = url,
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
        launchDownloadJob(entity, settings)
        return Result.success(entity.toModel())
    }

    fun pauseDownload(id: String) {
        stopSignals[id] = DownloadStatus.PAUSED
        activeCalls.remove(id)?.cancel()
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            if (current.statusName == DownloadStatus.DOWNLOADING.name ||
                current.statusName == DownloadStatus.QUEUED.name
            ) {
                val stagedBytes = current.stagingPath?.let { File(it).takeIf(File::exists)?.length() }
                    ?: current.downloadedBytes
                downloadDao.upsert(
                    current.copy(
                        downloadedBytes = stagedBytes,
                        statusName = DownloadStatus.PAUSED.name,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun resumeDownload(id: String) {
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            if (current.statusName == DownloadStatus.COMPLETED.name) return@launch
            stopSignals.remove(id)
            val settings = settingsStore.settingsFlow.first()
            launchDownloadJob(current, settings)
        }
    }

    fun retryDownload(id: String) {
        resumeDownload(id)
    }

    fun cancelDownload(id: String) {
        stopSignals[id] = DownloadStatus.CANCELLED
        activeCalls.remove(id)?.cancel()
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val current = downloadDao.getById(id) ?: return@launch
            current.stagingPath?.let { runCatching { File(it).delete() } }
            downloadDao.upsert(
                current.copy(
                    statusName = DownloadStatus.CANCELLED.name,
                    errorMessage = null,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteDownload(id: String) {
        stopSignals[id] = DownloadStatus.CANCELLED
        activeCalls.remove(id)?.cancel()
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val current = downloadDao.getById(id)
            if (current != null) {
                current.stagingPath?.let { runCatching { File(it).delete() } }
                deletePersistedFile(current.localUriString)
            }
            downloadDao.deleteById(id)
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

    private fun launchDownloadJob(initialEntity: BrowserDownloadEntity, settings: BrowserSettings) {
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

            try {
                val existingBytes = if (stagingFile.exists()) stagingFile.length() else 0L
                val requestBuilder = Request.Builder()
                    .url(current.url)
                    .header("User-Agent", "FAZABrowser/1.0 Android")
                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                val call = okHttpClient.newCall(requestBuilder.build())
                activeCalls[current.id] = call

                call.execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty response body")
                    val isPartialResume = response.code == 206 && existingBytes > 0L
                    var downloaded = if (isPartialResume) existingBytes else 0L
                    val bodyLength = body.contentLength()
                    val totalBytes = when {
                        isPartialResume && bodyLength > 0L -> downloaded + bodyLength
                        bodyLength > 0L -> bodyLength
                        current.totalBytes > 0L -> current.totalBytes
                        else -> 0L
                    }

                    current = current.copy(
                        totalBytes = totalBytes,
                        downloadedBytes = downloaded,
                        updatedAtMs = System.currentTimeMillis()
                    )
                    downloadDao.upsert(current)

                    FileOutputStream(stagingFile, isPartialResume).use { fos ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(16 * 1024)
                            var lastNotifyMs = 0L
                            while (true) {
                                val signal = stopSignals[current.id]
                                if (signal != null) {
                                    throw CancellationException(signal.name)
                                }
                                val read = input.read(buffer)
                                if (read == -1) break
                                fos.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastNotifyMs >= 200L) {
                                    lastNotifyMs = now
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
                }

                if (stopSignals[current.id] != null) {
                    throw CancellationException(stopSignals[current.id]!!.name)
                }

                val savedUri = persistCompletedFile(
                    stagingFile = stagingFile,
                    fileName = current.fileName,
                    mimeType = current.mimeType,
                    settings = settings
                )
                val finalSize = stagingFile.length().takeIf { it > 0L } ?: current.downloadedBytes
                runCatching { stagingFile.delete() }

                current = current.copy(
                    statusName = DownloadStatus.COMPLETED.name,
                    downloadedBytes = finalSize,
                    totalBytes = if (current.totalBytes > 0L) current.totalBytes else finalSize,
                    localUriString = savedUri,
                    stagingPath = null,
                    errorMessage = null,
                    updatedAtMs = System.currentTimeMillis()
                )
                downloadDao.upsert(current)
                BrowserNotificationHelper.showDownloadCompleted(
                    context = context,
                    downloadId = current.id,
                    fileName = current.fileName,
                    folderLabel = current.displayFolder
                )
            } catch (ce: CancellationException) {
                val signal = stopSignals.remove(current.id)
                when (signal) {
                    DownloadStatus.PAUSED -> {
                        val bytes = if (stagingFile.exists()) stagingFile.length() else current.downloadedBytes
                        downloadDao.upsert(
                            current.copy(
                                downloadedBytes = bytes,
                                statusName = DownloadStatus.PAUSED.name,
                                updatedAtMs = System.currentTimeMillis()
                            )
                        )
                    }
                    DownloadStatus.CANCELLED -> {
                        runCatching { stagingFile.delete() }
                        downloadDao.upsert(
                            current.copy(
                                statusName = DownloadStatus.CANCELLED.name,
                                stagingPath = null,
                                updatedAtMs = System.currentTimeMillis()
                            )
                        )
                    }
                    else -> Unit
                }
            } catch (error: Throwable) {
                val bytes = if (stagingFile.exists()) stagingFile.length() else current.downloadedBytes
                downloadDao.upsert(
                    current.copy(
                        downloadedBytes = bytes,
                        statusName = DownloadStatus.FAILED.name,
                        errorMessage = error.localizedMessage ?: context.getString(R.string.browser_download_failed_generic),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
                BrowserNotificationHelper.showDownloadFailed(
                    context = context,
                    downloadId = current.id,
                    fileName = current.fileName
                )
            } finally {
                activeCalls.remove(current.id)
                activeJobs.remove(current.id)
            }
        }

        activeJobs[initialEntity.id] = job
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
        if (settings.downloadLocationMode == DownloadLocationMode.CUSTOM_FOLDER &&
            !settings.customDownloadTreeUri.isNullOrBlank()
        ) {
            val treeUri = Uri.parse(settings.customDownloadTreeUri)
            val treeDoc = DocumentFile.fromTreeUri(context, treeUri)
            val created = treeDoc?.createFile(mimeType, fileName)
            if (created != null) {
                context.contentResolver.openOutputStream(created.uri)?.use { out ->
                    FileInputStream(stagingFile).use { input -> input.copyTo(out) }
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
                        FileInputStream(stagingFile).use { input -> input.copyTo(out) }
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
            FileOutputStream(targetFile).use { out -> input.copyTo(out) }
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
}
