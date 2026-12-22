package com.example.music.playback

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

object FazaMusicActionBus {
    var listener: ((String) -> Unit)? = null
}

class FazaMusicActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        FazaMusicActionBus.listener?.invoke(action)
    }
}
