package com.example.browser.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

object BrowserDownloadActionBus {
    @Volatile
    var listener: ((action: String, downloadId: String) -> Unit)? = null
}

class BrowserDownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val downloadId = intent.getStringExtra(EXTRA_DOWNLOAD_ID) ?: return
        BrowserDownloadActionBus.listener?.invoke(action, downloadId)
    }

    companion object {
        const val ACTION_PAUSE = "com.example.browser.ACTION_DOWNLOAD_PAUSE"
        const val ACTION_RESUME = "com.example.browser.ACTION_DOWNLOAD_RESUME"
        const val ACTION_CANCEL = "com.example.browser.ACTION_DOWNLOAD_CANCEL"
        const val EXTRA_DOWNLOAD_ID = "extra_download_id"
    }
}
