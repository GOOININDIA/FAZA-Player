package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.music.MusicPlaybackService

internal data class MusicWidgetSnapshot(
    val title: String,
    val artist: String,
    val artworkUri: String?,
    val isPlaying: Boolean,
    val hasActiveTrack: Boolean
)

internal object MusicWidgetStateStore {
    private const val PREFS_NAME = "faza_music_widget_state"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_ARTWORK_URI = "artwork_uri"
    private const val KEY_IS_PLAYING = "is_playing"
    private const val KEY_HAS_ACTIVE = "has_active"

    fun save(context: Context, snapshot: MusicWidgetSnapshot) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TITLE, snapshot.title)
            .putString(KEY_ARTIST, snapshot.artist)
            .putString(KEY_ARTWORK_URI, snapshot.artworkUri)
            .putBoolean(KEY_IS_PLAYING, snapshot.isPlaying)
            .putBoolean(KEY_HAS_ACTIVE, snapshot.hasActiveTrack)
            .apply()
    }

    fun load(context: Context): MusicWidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasActive = prefs.getBoolean(KEY_HAS_ACTIVE, false)
        val title = prefs.getString(KEY_TITLE, null)
            ?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.widget_music_default_title)
        val artist = prefs.getString(KEY_ARTIST, null)
            ?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.widget_music_default_subtitle)
        val artworkUri = prefs.getString(KEY_ARTWORK_URI, null)?.takeIf { it.isNotBlank() }
        val isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false)
        return MusicWidgetSnapshot(
            title = title,
            artist = artist,
            artworkUri = artworkUri,
            isPlaying = isPlaying,
            hasActiveTrack = hasActive
        )
    }
}

class LocalMusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == ACTION_WIDGET_PLAY_PAUSE ||
            action == ACTION_WIDGET_NEXT ||
            action == ACTION_WIDGET_PREVIOUS
        ) {
            val handled = MusicPlaybackService.handleWidgetAction(context, action)
            if (!handled) {
                // No active music session running — open Local Music library cleanly
                val openIntent = Intent(context, MainActivity::class.java).apply {
                    this.action = MusicPlaybackService.ACTION_OPEN_LOCAL_MUSIC
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                runCatching { context.startActivity(openIntent) }
            }
            updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.example.widget.ACTION_MUSIC_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.example.widget.ACTION_MUSIC_NEXT"
        const val ACTION_WIDGET_PREVIOUS = "com.example.widget.ACTION_MUSIC_PREVIOUS"

        private const val REQ_OPEN_LIBRARY = 5200
        private const val REQ_PREV = 5201
        private const val REQ_PLAY_PAUSE = 5202
        private const val REQ_NEXT = 5203

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, LocalMusicWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, LocalMusicWidgetProvider::class.java)
            return runCatching {
                manager.requestPinAppWidget(provider, null, null)
            }.getOrDefault(false)
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val snapshot = MusicWidgetStateStore.load(context)
            val views = RemoteViews(context.packageName, R.layout.widget_local_music)

            views.setTextViewText(R.id.widget_music_title, snapshot.title)
            views.setTextViewText(R.id.widget_music_artist, snapshot.artist)
            views.setTextViewText(
                R.id.widget_music_status,
                when {
                    snapshot.isPlaying -> context.getString(R.string.widget_music_status_playing)
                    snapshot.hasActiveTrack -> context.getString(R.string.widget_music_status_paused)
                    else -> context.getString(R.string.widget_music_status_ready)
                }
            )
            views.setImageViewResource(
                R.id.widget_music_play_pause,
                if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            val artworkBitmap = snapshot.artworkUri?.let { loadRoundedArtworkBitmap(context, it) }
            if (artworkBitmap != null) {
                views.setViewPadding(R.id.widget_music_artwork, 0, 0, 0, 0)
                views.setImageViewBitmap(R.id.widget_music_artwork, artworkBitmap)
            } else {
                val padPx = (14 * context.resources.displayMetrics.density).toInt()
                views.setViewPadding(R.id.widget_music_artwork, padPx, padPx, padPx, padPx)
                views.setImageViewResource(R.id.widget_music_artwork, R.drawable.ic_widget_music_note)
            }

            val openLibraryPendingIntent = createOpenLibraryIntent(context)
            views.setOnClickPendingIntent(R.id.widget_music_artwork_container, openLibraryPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_music_info_area, openLibraryPendingIntent)

            views.setOnClickPendingIntent(
                R.id.widget_music_prev,
                createBroadcastActionIntent(context, ACTION_WIDGET_PREVIOUS, REQ_PREV)
            )
            views.setOnClickPendingIntent(
                R.id.widget_music_play_pause,
                createBroadcastActionIntent(context, ACTION_WIDGET_PLAY_PAUSE, REQ_PLAY_PAUSE)
            )
            views.setOnClickPendingIntent(
                R.id.widget_music_next,
                createBroadcastActionIntent(context, ACTION_WIDGET_NEXT, REQ_NEXT)
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun createOpenLibraryIntent(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = MusicPlaybackService.ACTION_OPEN_LOCAL_MUSIC
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                REQ_OPEN_LIBRARY,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        private fun createBroadcastActionIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, LocalMusicWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        private fun loadRoundedArtworkBitmap(context: Context, uriString: String): Bitmap? {
            return runCatching {
                val uri = Uri.parse(uriString)
                val targetPx = 160
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

                var sampleSize = 1
                while (bounds.outWidth / (sampleSize * 2) >= targetPx &&
                    bounds.outHeight / (sampleSize * 2) >= targetPx
                ) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return null

                val square = Bitmap.createScaledBitmap(decoded, targetPx, targetPx, true)
                if (square !== decoded) decoded.recycle()

                val output = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(output)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                val rect = Rect(0, 0, targetPx, targetPx)
                val rectF = RectF(rect)
                val radius = targetPx * 0.18f
                canvas.drawRoundRect(rectF, radius, radius, paint)
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                canvas.drawBitmap(square, rect, rect, paint)
                square.recycle()
                output
            }.getOrNull()
        }
    }
}
