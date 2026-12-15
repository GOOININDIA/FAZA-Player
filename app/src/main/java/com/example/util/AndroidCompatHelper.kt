package com.example.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Window
import android.view.WindowManager
import androidx.core.content.ContextCompat

enum class PhotoAccessLevel {
    NONE,
    PARTIAL,
    FULL
}

/**
 * Compatibility utilities spanning Android 7.0 (API 24) through Android 17 (API 37+).
 */
object AndroidCompatHelper {

    const val SUPPORTED_ANDROID_RANGE = "Android 7.0 – 17 (API 24+)"

    /**
     * Returns the runtime storage/media permissions appropriate for the running Android version:
     * - Android 14–17+ (API 34+): READ_MEDIA_VIDEO + READ_MEDIA_VISUAL_USER_SELECTED (partial access)
     * - Android 13 (API 33): READ_MEDIA_VIDEO
     * - Android 7–12 (API 24–32): READ_EXTERNAL_STORAGE
     */
    fun requiredVideoPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
    }

    /**
     * Checks whether the app currently holds full or selected video access across API 24–37+.
     */
    fun hasVideoLibraryAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val full = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED
            val partial = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                false
            }
            full || partial
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Returns combined video + photo library permissions for first-run onboarding so
     * Android presents a single "Photos and videos" system access prompt.
     */
    fun requiredInitialMediaPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_IMAGES
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
    }

    /**
     * Returns the runtime photo library permissions appropriate for the running Android version:
     * - Android 14–17+ (API 34+): READ_MEDIA_IMAGES + READ_MEDIA_VISUAL_USER_SELECTED
     * - Android 13 (API 33): READ_MEDIA_IMAGES
     * - Android 7–12 (API 24–32): READ_EXTERNAL_STORAGE
     */
    fun requiredPhotoPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
    }

    /**
     * Returns the exact system photo access level across API 24–37+:
     * - FULL: full automatic access to all device photo folders
     * - PARTIAL: Android 14+ limited selection only (user chose "Select photos")
     * - NONE: no system photo library permission granted
     */
    fun getPhotoAccessLevel(context: Context): PhotoAccessLevel {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val full = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
            if (full) return PhotoAccessLevel.FULL

            val partial = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                false
            }
            if (partial) PhotoAccessLevel.PARTIAL else PhotoAccessLevel.NONE
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) PhotoAccessLevel.FULL else PhotoAccessLevel.NONE
        }
    }

    /**
     * Checks whether the app currently holds full or selected photo library access across API 24–37+.
     */
    fun hasPhotoLibraryAccess(context: Context): Boolean {
        return getPhotoAccessLevel(context) != PhotoAccessLevel.NONE
    }

    /**
     * Checks whether the app has full automatic access to all device photo folders.
     */
    fun hasFullPhotoLibraryAccess(context: Context): Boolean {
        return getPhotoAccessLevel(context) == PhotoAccessLevel.FULL
    }

    /**
     * Opens the Android system App Info / Permissions screen so the user can enable
     * "Photos and videos → Always allow all" directly at the OS level.
     */
    fun openAppSystemSettings(context: Context) {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    /**
     * Returns the runtime audio library permissions appropriate for the running Android version:
     * - Android 13+ (API 33+): READ_MEDIA_AUDIO (+ POST_NOTIFICATIONS for media playback controls)
     * - Android 7–12 (API 24–32): READ_EXTERNAL_STORAGE
     */
    fun requiredAudioPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
    }

    /**
     * Checks whether the app currently holds audio storage access across API 24–37+.
     */
    fun hasAudioLibraryAccess(context: Context): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Enables full-bleed display cutout rendering on Android 9 (API 28) through Android 17 (API 37+),
     * safely no-oping on Android 7.0–8.1 (API 24–27). Returns the previous cutout mode for restore.
     */
    fun applyImmersiveCutoutMode(window: Window?): Int? {
        if (window == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val attrs = window.attributes
        val previousMode = attrs.layoutInDisplayCutoutMode
        attrs.layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        window.attributes = attrs
        return previousMode
    }

    fun restoreCutoutMode(window: Window?, previousMode: Int?) {
        if (window == null || previousMode == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val attrs = window.attributes
        attrs.layoutInDisplayCutoutMode = previousMode
        window.attributes = attrs
    }

    /**
     * Safely adjusts media stream volume across Android 7–17, guarding against DND/OEM or
     * Android 17 background audio hardening SecurityExceptions.
     */
    fun setSafeMediaVolume(audioManager: AudioManager, targetVolume: Int) {
        runCatching {
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val clamped = targetVolume.coerceIn(0, maxVol)
            if (clamped != audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)) {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
            }
        }
    }
}
