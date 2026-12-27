package com.example.browser.engine

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.browser.model.BrowserDownloadItem

/**
 * Foreground service keeping FAZA Browser downloads alive when the app is minimized.
 * Uses foregroundServiceType="dataSync" and exits immediately when no active downloads remain.
 */
class BrowserDownloadService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_OR_UPDATE, null -> {
                val title = intent?.getStringExtra(EXTRA_TITLE) ?: "Downloading files..."
                val body = intent?.getStringExtra(EXTRA_BODY) ?: "Active in background"
                val progress = intent?.getIntExtra(EXTRA_PROGRESS, -1) ?: -1
                val downloadId = intent?.getStringExtra(EXTRA_PRIMARY_ID)
                val isPaused = intent?.getBooleanExtra(EXTRA_IS_PAUSED, false) ?: false
                val notification = BrowserNotificationHelper.buildActiveNotification(
                    context = this,
                    downloadId = downloadId,
                    title = title,
                    body = body,
                    progressPercent = progress,
                    isPaused = isPaused
                )
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        startForeground(
                            BrowserNotificationHelper.FOREGROUND_NOTIFICATION_ID,
                            notification,
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                        )
                    } else {
                        startForeground(
                            BrowserNotificationHelper.FOREGROUND_NOTIFICATION_ID,
                            notification
                        )
                    }
                }.onFailure {
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_OR_UPDATE = "com.example.browser.DOWNLOAD_SVC_UPDATE"
        const val ACTION_STOP = "com.example.browser.DOWNLOAD_SVC_STOP"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_PROGRESS = "extra_progress"
        const val EXTRA_PRIMARY_ID = "extra_primary_id"
        const val EXTRA_IS_PAUSED = "extra_is_paused"

        fun updateForActive(
            context: Context,
            primaryItem: BrowserDownloadItem,
            activeCount: Int,
            showSpeed: Boolean,
            showEta: Boolean
        ) {
            if (!BrowserNotificationHelper.hasNotificationPermission(context)) return
            val title = if (activeCount > 1) {
                "${primaryItem.fileName} (+${activeCount - 1} more)"
            } else {
                primaryItem.fileName
            }
            val pct = if (primaryItem.totalBytes > 0L) "${primaryItem.progressPercent}%" else "Downloading"
            val parts = mutableListOf(pct)
            if (showSpeed && primaryItem.hasSpeedSample && primaryItem.currentSpeedBytesPerSec > 0L) {
                parts += BrowserUrlHelper.formatSpeed(primaryItem.currentSpeedBytesPerSec)
            }
            if (showEta && primaryItem.totalBytes > 0L) {
                val eta = BrowserUrlHelper.formatEta(
                    primaryItem.etaSeconds,
                    primaryItem.totalBytes,
                    primaryItem.hasSpeedSample
                )
                parts += "ETA $eta"
            }
            val body = parts.joinToString(" • ")

            val intent = Intent(context, BrowserDownloadService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_PROGRESS, if (primaryItem.totalBytes > 0L) primaryItem.progressPercent else -1)
                putExtra(EXTRA_PRIMARY_ID, primaryItem.id)
                putExtra(EXTRA_IS_PAUSED, false)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, BrowserDownloadService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.stopService(intent) }
        }
    }
}
