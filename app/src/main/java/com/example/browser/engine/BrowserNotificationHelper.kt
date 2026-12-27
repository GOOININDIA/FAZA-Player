package com.example.browser.engine

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object BrowserNotificationHelper {

    const val CHANNEL_ID = "faza_browser_downloads_channel"
    const val PROGRESS_CHANNEL_ID = "faza_browser_download_progress_channel"
    const val FOREGROUND_NOTIFICATION_ID = 8599
    private const val NOTIFICATION_BASE_ID = 8600

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.browser_notif_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.browser_notif_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(PROGRESS_CHANNEL_ID) == null) {
                val progressChannel = NotificationChannel(
                    PROGRESS_CHANNEL_ID,
                    context.getString(R.string.browser_notif_progress_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.browser_notif_progress_channel_desc)
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                manager.createNotificationChannel(progressChannel)
            }
        }
    }

    fun buildActiveNotification(
        context: Context,
        downloadId: String?,
        title: String,
        body: String,
        progressPercent: Int,
        isPaused: Boolean
    ): Notification {
        ensureChannel(context)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            8590,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, PROGRESS_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(body)
            .setOnlyAlertOnce(true)
            .setOngoing(!isPaused)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentIntent)

        if (progressPercent in 0..100) {
            builder.setProgress(100, progressPercent, false)
        } else {
            builder.setProgress(0, 0, true)
        }

        if (!downloadId.isNullOrBlank()) {
            val reqBase = (downloadId.hashCode() and 0x3FFF) + 400
            if (isPaused) {
                val resumeIntent = Intent(context, BrowserDownloadActionReceiver::class.java).apply {
                    action = BrowserDownloadActionReceiver.ACTION_RESUME
                    putExtra(BrowserDownloadActionReceiver.EXTRA_DOWNLOAD_ID, downloadId)
                }
                val resumePending = PendingIntent.getBroadcast(
                    context,
                    reqBase + 1,
                    resumeIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                builder.addAction(
                    android.R.drawable.ic_media_play,
                    context.getString(R.string.browser_action_resume),
                    resumePending
                )
            } else {
                val pauseIntent = Intent(context, BrowserDownloadActionReceiver::class.java).apply {
                    action = BrowserDownloadActionReceiver.ACTION_PAUSE
                    putExtra(BrowserDownloadActionReceiver.EXTRA_DOWNLOAD_ID, downloadId)
                }
                val pausePending = PendingIntent.getBroadcast(
                    context,
                    reqBase + 2,
                    pauseIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                builder.addAction(
                    android.R.drawable.ic_media_pause,
                    context.getString(R.string.browser_action_pause),
                    pausePending
                )
            }

            val cancelIntent = Intent(context, BrowserDownloadActionReceiver::class.java).apply {
                action = BrowserDownloadActionReceiver.ACTION_CANCEL
                putExtra(BrowserDownloadActionReceiver.EXTRA_DOWNLOAD_ID, downloadId)
            }
            val cancelPending = PendingIntent.getBroadcast(
                context,
                reqBase + 3,
                cancelIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                context.getString(R.string.browser_action_cancel),
                cancelPending
            )
        }

        return builder.build()
    }

    @SuppressLint("MissingPermission")
    fun showDownloadProgress(
        context: Context,
        downloadId: String,
        fileName: String,
        body: String,
        progressPercent: Int,
        isPaused: Boolean
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val notification = buildActiveNotification(
            context = context,
            downloadId = downloadId,
            title = fileName,
            body = body,
            progressPercent = progressPercent,
            isPaused = isPaused
        )
        return runCatching {
            val id = NOTIFICATION_BASE_ID + (downloadId.hashCode() and 0x3FF)
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        }.getOrDefault(false)
    }

    fun cancelDownloadNotification(context: Context, downloadId: String) {
        val id = NOTIFICATION_BASE_ID + (downloadId.hashCode() and 0x3FF)
        runCatching { NotificationManagerCompat.from(context).cancel(id) }
    }

    @SuppressLint("MissingPermission")
    fun showDownloadCompleted(
        context: Context,
        downloadId: String,
        fileName: String,
        folderLabel: String,
        durationLabel: String? = null
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (downloadId.hashCode() and 0x7FFF) + 200,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val baseBody = context.getString(R.string.browser_notif_download_complete_body, fileName, folderLabel)
        val body = if (!durationLabel.isNullOrBlank()) "$baseBody • Completed in $durationLabel" else baseBody
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(context.getString(R.string.browser_notif_download_complete_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            val id = NOTIFICATION_BASE_ID + (downloadId.hashCode() and 0x3FF)
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun showDownloadFailed(
        context: Context,
        downloadId: String,
        fileName: String,
        reason: String? = null
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val body = if (!reason.isNullOrBlank()) {
            "$fileName — $reason"
        } else {
            context.getString(R.string.browser_notif_download_failed_body, fileName)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(context.getString(R.string.browser_notif_download_failed_title))
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        return runCatching {
            val id = NOTIFICATION_BASE_ID + (downloadId.hashCode() and 0x3FF)
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        }.getOrDefault(false)
    }
}
