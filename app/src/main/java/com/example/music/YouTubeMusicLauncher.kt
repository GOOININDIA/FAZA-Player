package com.example.music

import android.content.Context
import android.content.Intent
import android.net.Uri

private const val YOUTUBE_MUSIC_PACKAGE = "com.google.android.apps.youtube.music"
private const val YOUTUBE_MUSIC_WEB_URL = "https://music.youtube.com"
private const val YOUTUBE_MUSIC_PLAY_MARKET = "market://details?id=$YOUTUBE_MUSIC_PACKAGE"
private const val YOUTUBE_MUSIC_PLAY_WEB = "https://play.google.com/store/apps/details?id=$YOUTUBE_MUSIC_PACKAGE"

/**
 * Opens the official YouTube Music app via Android Intent/Deep Link.
 * Falls back cleanly to the official YouTube Music web URL or Play Store listing
 * if the YouTube Music app is not installed.
 */
object YouTubeMusicLauncher {

    fun isYouTubeMusicInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(YOUTUBE_MUSIC_PACKAGE) != null
        }.getOrDefault(false)
    }

    fun openYouTubeMusic(context: Context) {
        // 1. Official YouTube Music app launch intent
        val appLaunchIntent = runCatching {
            context.packageManager.getLaunchIntentForPackage(YOUTUBE_MUSIC_PACKAGE)
        }.getOrNull()

        if (appLaunchIntent != null) {
            appLaunchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(appLaunchIntent) }.isSuccess) return
        }

        // 2. Official YouTube Music deep link targeted at official package
        val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse(YOUTUBE_MUSIC_WEB_URL)).apply {
            setPackage(YOUTUBE_MUSIC_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(deepLinkIntent) }.isSuccess) return

        // 3. Official YouTube Music website in browser
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(YOUTUBE_MUSIC_WEB_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(webIntent) }.isSuccess) return

        // 4. Official Google Play Store listing fallback
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse(YOUTUBE_MUSIC_PLAY_MARKET)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(marketIntent) }.isSuccess) return

        val playWebIntent = Intent(Intent.ACTION_VIEW, Uri.parse(YOUTUBE_MUSIC_PLAY_WEB)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(playWebIntent) }
    }
}
