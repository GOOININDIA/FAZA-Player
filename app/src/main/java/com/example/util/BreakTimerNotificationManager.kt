package com.example.util

import android.Manifest
import android.annotation.SuppressLint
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
import com.example.data.model.BreakSettings
import com.example.data.model.BreakTriggerMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class BreakTimerSource {
    VIDEO,
    MUSIC
}

enum class BreakTimerCommandType {
    RESUME_NOW,
    SNOOZE_5_MIN
}

data class BreakTimerCommand(
    val source: BreakTimerSource,
    val type: BreakTimerCommandType,
    val timestampMs: Long = System.currentTimeMillis()
)

object BreakTimerCommandBus {
    private val _commands = MutableSharedFlow<BreakTimerCommand>(extraBufferCapacity = 8)
    val commands: SharedFlow<BreakTimerCommand> = _commands.asSharedFlow()

    fun emit(command: BreakTimerCommand) {
        _commands.tryEmit(command)
    }
}

object BreakTimerNotificationManager {

    const val CHANNEL_ID = "faza_auto_break_timer_channel"
    const val NOTIFICATION_ID = 7401

    const val ACTION_RESUME_PLAYBACK = "com.example.break_timer.ACTION_RESUME_PLAYBACK"
    const val ACTION_SNOOZE_BREAK = "com.example.break_timer.ACTION_SNOOZE_BREAK"
    const val EXTRA_SOURCE = "extra_break_source"

    private const val REQUEST_CODE_OPEN_APP = 7410
    private const val REQUEST_CODE_RESUME = 7411
    private const val REQUEST_CODE_SNOOZE = 7412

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
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing != null) return

            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.break_notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.break_notif_channel_desc)
                enableVibration(true)
                setShowBadge(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    @SuppressLint("MissingPermission")
    fun showBreakPausedNotification(
        context: Context,
        mediaTitle: String,
        source: BreakTimerSource,
        breakSettings: BreakSettings,
        breakCycleCount: Int
    ): Boolean {
        if (!breakSettings.notificationsEnabled) return false
        if (!hasNotificationPermission(context)) return false

        ensureChannel(context)

        val safeTitle = mediaTitle.trim().ifEmpty { context.getString(R.string.app_name) }
        val isRecurring = breakSettings.triggerMode == BreakTriggerMode.RECURRING_INTERVAL
        val notifTitle = if (isRecurring) {
            context.getString(R.string.break_notif_title_recurring, breakCycleCount.coerceAtLeast(1))
        } else {
            context.getString(R.string.break_notif_title_single)
        }
        val notifBody = when {
            isRecurring && breakSettings.autoResumeAfterBreak -> context.getString(
                R.string.break_notif_body_auto_resume,
                safeTitle,
                breakSettings.durationSeconds,
                breakSettings.recurringIntervalMinutes
            )
            isRecurring -> context.getString(
                R.string.break_notif_body_manual,
                safeTitle,
                breakSettings.recurringIntervalMinutes
            )
            else -> context.getString(
                R.string.break_notif_body_single,
                safeTitle,
                breakSettings.durationSeconds
            )
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val resumeIntent = Intent(context, BreakTimerActionReceiver::class.java).apply {
            action = ACTION_RESUME_PLAYBACK
            putExtra(EXTRA_SOURCE, source.name)
        }
        val resumePendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_RESUME,
            resumeIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val snoozeIntent = Intent(context, BreakTimerActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_BREAK
            putExtra(EXTRA_SOURCE, source.name)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_SNOOZE,
            snoozeIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_break_timer_notif)
            .setContentTitle(notifTitle)
            .setContentText(notifBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notifBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.drawable.ic_widget_play,
                context.getString(R.string.break_notif_action_resume),
                resumePendingIntent
            )

        if (isRecurring) {
            builder.addAction(
                R.drawable.ic_break_timer_notif,
                context.getString(R.string.break_notif_action_snooze),
                snoozePendingIntent
            )
        }

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
            true
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun showTestBreakNotification(
        context: Context,
        breakSettings: BreakSettings
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val body = context.getString(
            R.string.break_notif_test_body,
            breakSettings.recurringIntervalMinutes,
            breakSettings.durationSeconds
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_break_timer_notif)
            .setContentTitle(context.getString(R.string.break_notif_test_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun cancelBreakNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}
