package com.example.util

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import com.example.data.repository.UpdateRepository

sealed class ApkDownloadState {
    data object Idle : ApkDownloadState()

    data class Downloading(
        val downloadId: Long,
        val fileName: String,
        val versionName: String,
        val downloadedBytes: Long = 0L,
        val totalBytes: Long = 0L,
        val progressFraction: Float? = null
    ) : ApkDownloadState()

    data class Completed(
        val downloadId: Long,
        val fileName: String,
        val versionName: String,
        val localUriString: String?,
        val savedLocationLabel: String
    ) : ApkDownloadState()

    data class Failed(
        val fileName: String,
        val versionName: String,
        val errorMessage: String
    ) : ApkDownloadState()
}

class AppUpdateDownloader(private val context: Context) {

    private val downloadManager: DownloadManager?
        get() = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager

    fun startApkDownload(
        downloadUrl: String,
        fileName: String?,
        versionName: String
    ): Result<Pair<Long, String>> {
        val trimmedUrl = downloadUrl.trim()
        if (!UpdateRepository.isTrustedGitHubAssetUrl(trimmedUrl)) {
            return Result.failure(IllegalArgumentException("Untrusted download URL"))
        }

        val dm = downloadManager
            ?: return Result.failure(IllegalStateException("Download service unavailable"))

        val safeFileName = sanitizeApkFileName(fileName, versionName)
        val formattedVersion = UpdateRepository.formatVersionLabel(versionName)

        return runCatching {
            val request = DownloadManager.Request(Uri.parse(trimmedUrl))
                .setTitle("FAZA Player $formattedVersion")
                .setDescription("Downloading official GitHub release")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                .setAllowedNetworkTypes(
                    DownloadManager.Request.NETWORK_WIFI or DownloadManager.Request.NETWORK_MOBILE
                )
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    safeFileName
                )
            } else {
                request.setDestinationInExternalFilesDir(
                    context,
                    Environment.DIRECTORY_DOWNLOADS,
                    safeFileName
                )
            }

            val id = dm.enqueue(request)
            id to safeFileName
        }
    }

    fun queryDownloadState(
        downloadId: Long,
        fileName: String,
        versionName: String
    ): ApkDownloadState {
        val dm = downloadManager ?: return ApkDownloadState.Failed(
            fileName = fileName,
            versionName = versionName,
            errorMessage = "Download service unavailable."
        )

        val query = DownloadManager.Query().setFilterById(downloadId)
        dm.query(query)?.use { cursor ->
            if (!cursor.moveToFirst()) {
                return ApkDownloadState.Idle
            }

            val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val downloadedIndex = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val totalIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val localUriIndex = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
            val reasonIndex = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)

            val status = if (statusIndex >= 0) cursor.getInt(statusIndex) else DownloadManager.STATUS_FAILED
            val downloadedBytes = if (downloadedIndex >= 0) cursor.getLong(downloadedIndex).coerceAtLeast(0L) else 0L
            val totalBytes = if (totalIndex >= 0) cursor.getLong(totalIndex) else -1L
            val progressFraction = if (totalBytes > 0L) {
                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }

            return when (status) {
                DownloadManager.STATUS_PENDING,
                DownloadManager.STATUS_RUNNING,
                DownloadManager.STATUS_PAUSED -> ApkDownloadState.Downloading(
                    downloadId = downloadId,
                    fileName = fileName,
                    versionName = versionName,
                    downloadedBytes = downloadedBytes,
                    totalBytes = totalBytes.coerceAtLeast(0L),
                    progressFraction = progressFraction
                )

                DownloadManager.STATUS_SUCCESSFUL -> {
                    val localUri = if (localUriIndex >= 0) cursor.getString(localUriIndex) else null
                    val locationLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        "Downloads/$fileName"
                    } else {
                        fileName
                    }
                    ApkDownloadState.Completed(
                        downloadId = downloadId,
                        fileName = fileName,
                        versionName = versionName,
                        localUriString = localUri,
                        savedLocationLabel = locationLabel
                    )
                }

                else -> {
                    val reason = if (reasonIndex >= 0) cursor.getInt(reasonIndex) else -1
                    ApkDownloadState.Failed(
                        fileName = fileName,
                        versionName = versionName,
                        errorMessage = mapFailureReason(reason)
                    )
                }
            }
        }

        return ApkDownloadState.Idle
    }

    fun cancelDownload(downloadId: Long) {
        runCatching { downloadManager?.remove(downloadId) }
    }

    private fun sanitizeApkFileName(rawName: String?, versionName: String): String {
        val candidate = rawName
            ?.trim()
            ?.substringAfterLast('/')
            ?.replace(Regex("""[^A-Za-z0-9._-]"""), "-")
            ?.takeIf { it.isNotBlank() }
            ?: "FAZA-Player-${versionName.replace(Regex("""[^A-Za-z0-9._-]"""), "-")}.apk"
        return if (candidate.endsWith(".apk", ignoreCase = true)) candidate else "$candidate.apk"
    }

    private fun mapFailureReason(reason: Int): String {
        return when (reason) {
            DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Not enough storage space to download the update."
            DownloadManager.ERROR_HTTP_DATA_ERROR,
            DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Network interrupted while downloading from GitHub."
            DownloadManager.ERROR_CANNOT_RESUME -> "Download interrupted and could not resume. Please retry."
            DownloadManager.ERROR_DEVICE_NOT_FOUND -> "Download storage is unavailable right now."
            DownloadManager.ERROR_FILE_ERROR -> "Could not save the downloaded APK file."
            DownloadManager.ERROR_FILE_ALREADY_EXISTS -> "APK already exists in Downloads."
            403, 429 -> "GitHub temporarily limited this download (HTTP $reason). Try again shortly."
            404 -> "Update file was not found on GitHub (HTTP 404)."
            in 400..599 -> "Server error while downloading update (HTTP $reason)."
            else -> "Download could not be completed. Check your internet connection and try again."
        }
    }

    companion object {
        fun openDownloadsFolder(context: Context): Boolean {
            return runCatching {
                val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
    }
}
