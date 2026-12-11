package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.music.MusicPlaybackService

/**
 * Handles Resume Now and Snooze +5m actions tapped directly from the Automatic Break Timer notification.
 */
class BreakTimerActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val sourceName = intent.getStringExtra(BreakTimerNotificationManager.EXTRA_SOURCE)
        val source = sourceName?.let { runCatching { BreakTimerSource.valueOf(it) }.getOrNull() }
            ?: BreakTimerSource.VIDEO

        val commandType = when (action) {
            BreakTimerNotificationManager.ACTION_RESUME_PLAYBACK -> BreakTimerCommandType.RESUME_NOW
            BreakTimerNotificationManager.ACTION_SNOOZE_BREAK -> BreakTimerCommandType.SNOOZE_5_MIN
            else -> return
        }

        BreakTimerNotificationManager.cancelBreakNotification(context)

        if (source == BreakTimerSource.MUSIC) {
            MusicPlaybackService.handleBreakCommand(commandType)
        }
        BreakTimerCommandBus.emit(BreakTimerCommand(source = source, type = commandType))
    }
}
