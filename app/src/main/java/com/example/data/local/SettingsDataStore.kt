package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.calendar.CalendarFilterType
import com.example.data.model.AccentColorSource
import com.example.data.model.AccentPreset
import com.example.data.model.AppSettings
import com.example.data.model.BreakSettings
import com.example.data.model.BreakTriggerMode
import com.example.data.model.ChannelColorMode
import com.example.data.model.ChannelFontStyle
import com.example.data.model.ChannelGradientDirection
import com.example.data.model.ChannelGradientPreset
import com.example.data.model.ChannelIconPosition
import com.example.data.model.CustomAudioCodecProfile
import com.example.data.model.CustomVideoCodecProfile
import com.example.data.model.DecoderMode
import com.example.data.model.HwSettings
import com.example.data.model.MainTab
import com.example.data.model.OverlayAnchor
import com.example.data.model.OverlayElementConfig
import com.example.data.model.PhotosSettings
import com.example.data.model.PhotosSortOption
import com.example.data.model.PlayerUiSettings
import com.example.data.model.ResizeModeOption
import com.example.data.model.RunningTimeTheme
import com.example.data.model.SubtitleStylePreset
import com.example.data.model.ThemeMode
import com.example.data.model.MaterialYouEmojiTone
import com.example.data.model.UserProfile
import com.example.data.model.VideoEqPreset
import com.example.data.model.VideoEqualizerSettings
import com.example.music.MusicEqPreset
import com.example.music.MusicPlayerSettings
import com.example.music.MusicSortOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.Locale

data class LastMusicPlayback(
    val uriString: String,
    val positionMs: Long
)

data class DailyPlayTime(
    val dateKey: String = currentLocalDateKey(),
    val durationMs: Long = 0L
)

fun currentLocalDateKey(): String {
    val cal = Calendar.getInstance()
    return String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
}

fun millisUntilNextMidnight(): Long {
    val now = Calendar.getInstance()
    val nextMidnight = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return (nextMidnight.timeInMillis - now.timeInMillis).coerceAtLeast(1_000L)
}

private val Context.fazaDataStore by preferencesDataStore(name = "faza_player_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val ACCENT_COLOR_SOURCE = stringPreferencesKey("accent_color_source")
        val CUSTOM_ACCENT_ARGB = longPreferencesKey("custom_accent_argb")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_AVATAR_PATH = stringPreferencesKey("profile_avatar_path")
        val PROFILE_AVATAR_EMOJI = stringPreferencesKey("profile_avatar_emoji")
        val PROFILE_AVATAR_EMOJI_TONE = stringPreferencesKey("profile_avatar_emoji_tone")
        val SAVED_FOLDER_URIS = stringSetPreferencesKey("saved_folder_uris")
        val SAVED_PHOTO_FOLDER_URIS = stringSetPreferencesKey("saved_photo_folder_uris")
        val SAVED_PICKED_PHOTO_URIS = stringSetPreferencesKey("saved_picked_photo_uris")
        val LAST_SEEN_WHATS_NEW = intPreferencesKey("last_seen_whats_new_version_code")
        val PROFILE_CALENDAR_FILTER = stringPreferencesKey("profile_calendar_filter")
        val GESTURE_TUTORIAL_COMPLETED = booleanPreferencesKey("gesture_tutorial_completed")
        val NEW_TAG_PERIOD_DAYS = intPreferencesKey("folder_new_tag_period_days")
        val SEEN_NEW_VIDEO_KEYS = stringSetPreferencesKey("seen_new_video_keys")
        val SEEN_NEW_FOLDER_KEYS = stringSetPreferencesKey("seen_new_folder_keys")
        val CONTINUE_VIDEO_PLAYING = booleanPreferencesKey("continue_video_playing")
        val CONTINUE_AUDIO_PLAYING = booleanPreferencesKey("continue_audio_playing")
        val CONTINUE_VIDEO_DURING_CALL = booleanPreferencesKey("continue_video_during_call")
        val CONTINUE_AUDIO_DURING_CALL = booleanPreferencesKey("continue_audio_during_call")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("app_auto_check_updates")
        val DEFAULT_START_TAB = stringPreferencesKey("app_default_start_tab")
        val MUSIC_LAST_TRACK_URI = stringPreferencesKey("music_last_track_uri")
        val MUSIC_LAST_POSITION_MS = longPreferencesKey("music_last_position_ms")

        // Player UI general
        val SHOW_CONTROLS = booleanPreferencesKey("ui_show_controls")
        val TAP_TO_HIDE_PLAYING_UI = booleanPreferencesKey("ui_tap_to_hide_playing_ui")
        val TAP_TO_HIDE_LANDSCAPE_OVERLAYS = booleanPreferencesKey("ui_tap_to_hide_landscape_overlays")
        val AUTO_HIDE_SEC = intPreferencesKey("ui_auto_hide_sec")
        val GESTURES_ENABLED = booleanPreferencesKey("ui_gestures_enabled")
        val DOUBLE_TAP_SEEK = booleanPreferencesKey("ui_double_tap_seek")
        val SPEED_SWIPE_GESTURE = booleanPreferencesKey("ui_speed_swipe_gesture")
        val AUTO_ROTATE_ENABLED = booleanPreferencesKey("ui_auto_rotate_enabled")
        val EXTRA_VOLUME_ENABLED = booleanPreferencesKey("ui_extra_volume_enabled")
        val EXTRA_VOLUME_PERCENT = intPreferencesKey("ui_extra_volume_percent")
        val RESIZE_MODE = stringPreferencesKey("ui_resize_mode")

        // Now Playing Overlay
        val NP_ENABLED = booleanPreferencesKey("np_enabled")
        val NP_ANCHOR = stringPreferencesKey("np_anchor")
        val NP_X = floatPreferencesKey("np_x")
        val NP_Y = floatPreferencesKey("np_y")
        val NP_ROT = floatPreferencesKey("np_rot")
        val NP_SIZE = floatPreferencesKey("np_size")
        val NP_OPACITY = floatPreferencesKey("np_opacity")

        // Channel Overlay (Icon + Optional Name)
        val ICON_ENABLED = booleanPreferencesKey("icon_enabled")
        val ICON_ANCHOR = stringPreferencesKey("icon_anchor")
        val ICON_X = floatPreferencesKey("icon_x")
        val ICON_Y = floatPreferencesKey("icon_y")
        val ICON_ROT = floatPreferencesKey("icon_rot")
        val ICON_SIZE = floatPreferencesKey("icon_size")
        val ICON_OPACITY = floatPreferencesKey("icon_opacity")
        val CHANNEL_SHOW_NAME = booleanPreferencesKey("channel_show_name")
        val CHANNEL_CUSTOM_NAME = stringPreferencesKey("channel_custom_name")
        val CHANNEL_CUSTOM_ICON_PATH = stringPreferencesKey("channel_custom_icon_path")
        val CHANNEL_ICON_POSITION = stringPreferencesKey("channel_icon_position")
        val CHANNEL_ICON_SIZE_DP = floatPreferencesKey("channel_icon_size_dp")
        val CHANNEL_COLOR_MODE = stringPreferencesKey("channel_color_mode")
        val CHANNEL_SOLID_COLOR = longPreferencesKey("channel_solid_color")
        val CHANNEL_GRADIENT_PRESET = stringPreferencesKey("channel_gradient_preset")
        val CHANNEL_GRADIENT_START = longPreferencesKey("channel_gradient_start")
        val CHANNEL_GRADIENT_END = longPreferencesKey("channel_gradient_end")
        val CHANNEL_GRADIENT_DIR = stringPreferencesKey("channel_gradient_dir")
        val CHANNEL_FONT_STYLE = stringPreferencesKey("channel_font_style")

        // Running Time Overlay
        val TIME_ENABLED = booleanPreferencesKey("time_enabled")
        val TIME_ANCHOR = stringPreferencesKey("time_anchor")
        val TIME_X = floatPreferencesKey("time_x")
        val TIME_Y = floatPreferencesKey("time_y")
        val TIME_ROT = floatPreferencesKey("time_rot")
        val TIME_SIZE = floatPreferencesKey("time_size")
        val TIME_OPACITY = floatPreferencesKey("time_opacity")
        val TIME_THEME = stringPreferencesKey("time_theme")
        val SUBTITLE_STYLE = stringPreferencesKey("subtitle_style")

        // Next Video Overlay
        val NEXT_ENABLED = booleanPreferencesKey("next_enabled")
        val NEXT_ANCHOR = stringPreferencesKey("next_anchor")
        val NEXT_X = floatPreferencesKey("next_x")
        val NEXT_Y = floatPreferencesKey("next_y")
        val NEXT_ROT = floatPreferencesKey("next_rot")
        val NEXT_SIZE = floatPreferencesKey("next_size")
        val NEXT_OPACITY = floatPreferencesKey("next_opacity")

        // Break Settings
        val BREAK_ENABLED = booleanPreferencesKey("break_enabled")
        val BREAK_DURATION_SEC = intPreferencesKey("break_duration_sec")
        val BREAK_TRIGGER_MODE = stringPreferencesKey("break_trigger_mode")
        val BREAK_RECURRING_INTERVAL_MIN = intPreferencesKey("break_recurring_interval_min")
        val BREAK_NOTIFICATIONS_ENABLED = booleanPreferencesKey("break_notifications_enabled")
        val BREAK_AUTO_RESUME = booleanPreferencesKey("break_auto_resume")
        val BREAK_APPLY_TO_MUSIC = booleanPreferencesKey("break_apply_to_music")
        val BREAK_USE_CUSTOM_TS = booleanPreferencesKey("break_use_custom_ts")
        val BREAK_POS_PERCENT = intPreferencesKey("break_pos_percent")
        val BREAK_CUSTOM_TS_SEC = intPreferencesKey("break_custom_ts_sec")

        // HW Settings
        val DECODER_MODE = stringPreferencesKey("hw_decoder_mode")
        val HW_ACCEL = booleanPreferencesKey("hw_accel")
        val DECODER_FALLBACK = booleanPreferencesKey("hw_decoder_fallback")
        val TUNNELED_PLAYBACK = booleanPreferencesKey("hw_tunneled")
        val MATCH_FRAME_RATE = booleanPreferencesKey("hw_match_fps")
        val CUSTOM_CODEC_ENABLED = booleanPreferencesKey("hw_custom_codec_enabled")
        val CUSTOM_VIDEO_CODEC_PROFILE = stringPreferencesKey("hw_custom_video_codec_profile")
        val CUSTOM_AUDIO_CODEC_PROFILE = stringPreferencesKey("hw_custom_audio_codec_profile")
        val CUSTOM_VIDEO_DECODER_NAME = stringPreferencesKey("hw_custom_video_decoder_name")
        val CUSTOM_AUDIO_DECODER_NAME = stringPreferencesKey("hw_custom_audio_decoder_name")

        // Photos Settings
        val PHOTOS_DEFAULT_ALL_TAB = booleanPreferencesKey("photos_default_all_tab")
        val PHOTOS_GRID_COLUMNS = intPreferencesKey("photos_grid_columns")
        val PHOTOS_SORT_OPTION = stringPreferencesKey("photos_sort_option")
        val PHOTOS_SHOW_FORMAT_BADGES = booleanPreferencesKey("photos_show_format_badges")
        val PHOTOS_SHOW_FOLDER_COUNT = booleanPreferencesKey("photos_show_folder_count")
        val PHOTOS_AUTO_SHOW_VIEWER_INFO = booleanPreferencesKey("photos_auto_show_viewer_info")

        // Video Player Audio Equalizer Settings
        val VIDEO_EQ_ENABLED = booleanPreferencesKey("video_eq_enabled")
        val VIDEO_EQ_PRESET = stringPreferencesKey("video_eq_preset")
        val VIDEO_EQ_BANDS_DB = stringPreferencesKey("video_eq_bands_db")
        val VIDEO_EQ_BASS_BOOST = intPreferencesKey("video_eq_bass_boost")

        // Local Music Player Settings
        val MUSIC_CROSSFADE_SEC = intPreferencesKey("music_crossfade_sec")
        val MUSIC_FADE_PAUSE_PLAY = booleanPreferencesKey("music_fade_pause_play")
        val MUSIC_SKIP_SILENCE = booleanPreferencesKey("music_skip_silence")
        val MUSIC_PLAYBACK_SPEED = floatPreferencesKey("music_playback_speed")
        val MUSIC_EQ_ENABLED = booleanPreferencesKey("music_eq_enabled")
        val MUSIC_EQ_PRESET = stringPreferencesKey("music_eq_preset")
        val MUSIC_EQ_BANDS_DB = stringPreferencesKey("music_eq_bands_db")
        val MUSIC_BASS_BOOST = intPreferencesKey("music_bass_boost")
        val MUSIC_PAUSE_ON_NOISY = booleanPreferencesKey("music_pause_on_noisy")
        val MUSIC_MIN_DURATION_SEC = intPreferencesKey("music_min_duration_sec")
        val MUSIC_DEFAULT_SORT = stringPreferencesKey("music_default_sort")

        // App UI Sound Effects Settings
        val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        val SOUND_EFFECTS_MUTE_SILENT_DND = booleanPreferencesKey("sound_effects_mute_silent_dnd")
        val SOUND_EFFECTS_VOLUME = floatPreferencesKey("sound_effects_volume")

        // Daily Play Time Tracking (resets automatically at 12:00 AM local time)
        val DAILY_PLAY_TIME_DATE = stringPreferencesKey("daily_play_time_date")
        val DAILY_PLAY_TIME_MS = longPreferencesKey("daily_play_time_ms")
    }

    val dailyPlayTimeFlow: Flow<DailyPlayTime> = context.fazaDataStore.data.map { prefs ->
        val today = currentLocalDateKey()
        val storedDate = prefs[Keys.DAILY_PLAY_TIME_DATE] ?: today
        val storedMs = (prefs[Keys.DAILY_PLAY_TIME_MS] ?: 0L).coerceAtLeast(0L)
        DailyPlayTime(
            dateKey = storedDate,
            durationMs = if (storedDate == today) storedMs else 0L
        )
    }

    val musicCrossfadeSecondsFlow: Flow<Int> = context.fazaDataStore.data.map { prefs ->
        (prefs[Keys.MUSIC_CROSSFADE_SEC] ?: 0).coerceIn(0, 12)
    }

    val musicSettingsFlow: Flow<MusicPlayerSettings> = context.fazaDataStore.data.map { prefs ->
        val preset = prefs[Keys.MUSIC_EQ_PRESET]
            ?.let { runCatching { MusicEqPreset.valueOf(it) }.getOrNull() }
            ?: MusicEqPreset.FLAT
        val parsedBands = prefs[Keys.MUSIC_EQ_BANDS_DB]
            ?.split(",")
            ?.mapNotNull { it.trim().toFloatOrNull()?.coerceIn(-12f, 12f) }
            ?.takeIf { it.size == 5 }
            ?: preset.bandGainsDb
        val eqEnabled = prefs[Keys.MUSIC_EQ_ENABLED] ?: (preset != MusicEqPreset.FLAT)

        MusicPlayerSettings(
            crossfadeSeconds = (prefs[Keys.MUSIC_CROSSFADE_SEC] ?: 0).coerceIn(0, 12),
            fadeOnPausePlay = prefs[Keys.MUSIC_FADE_PAUSE_PLAY] ?: true,
            skipSilenceEnabled = prefs[Keys.MUSIC_SKIP_SILENCE] ?: false,
            playbackSpeed = (prefs[Keys.MUSIC_PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 5.0f),
            equalizerEnabled = eqEnabled,
            equalizerPreset = preset,
            customEqBandsDb = parsedBands,
            bassBoostPercent = (prefs[Keys.MUSIC_BASS_BOOST] ?: 0).coerceIn(0, 100),
            pauseOnHeadsetDisconnect = prefs[Keys.MUSIC_PAUSE_ON_NOISY] ?: true,
            minTrackDurationSeconds = (prefs[Keys.MUSIC_MIN_DURATION_SEC] ?: 0).coerceIn(0, 120),
            defaultSortOption = prefs[Keys.MUSIC_DEFAULT_SORT]
                ?.let { runCatching { MusicSortOption.valueOf(it) }.getOrNull() }
                ?: MusicSortOption.NAME,
            continueAudioPlaying = prefs[Keys.CONTINUE_AUDIO_PLAYING] ?: true,
            continueAudioDuringCall = prefs[Keys.CONTINUE_AUDIO_DURING_CALL] ?: false
        )
    }

    val settingsFlow: Flow<AppSettings> = context.fazaDataStore.data.map { prefs ->
        val defaultUi = PlayerUiSettings()
        AppSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
                ?: AccentPreset.FAZA_CRIMSON,
            accentColorSource = prefs[Keys.ACCENT_COLOR_SOURCE]
                ?.let { runCatching { AccentColorSource.valueOf(it) }.getOrNull() }
                ?: AccentColorSource.PRESET,
            customAccentArgb = prefs[Keys.CUSTOM_ACCENT_ARGB] ?: 0xFFE11D48L,
            profile = UserProfile(
                displayName = prefs[Keys.PROFILE_NAME] ?: "FAZA User",
                avatarPath = prefs[Keys.PROFILE_AVATAR_PATH],
                avatarEmoji = prefs[Keys.PROFILE_AVATAR_EMOJI]?.takeIf { it.isNotBlank() } ?: "🤪",
                avatarEmojiTone = prefs[Keys.PROFILE_AVATAR_EMOJI_TONE]
                    ?.let { runCatching { MaterialYouEmojiTone.valueOf(it) }.getOrNull() }
                    ?: MaterialYouEmojiTone.DYNAMIC
            ),
            playerUi = PlayerUiSettings(
                showOnScreenControls = prefs[Keys.SHOW_CONTROLS] ?: defaultUi.showOnScreenControls,
                tapToHidePlayingUi = prefs[Keys.TAP_TO_HIDE_PLAYING_UI] ?: defaultUi.tapToHidePlayingUi,
                tapToHideLandscapeOverlays = prefs[Keys.TAP_TO_HIDE_LANDSCAPE_OVERLAYS]
                    ?: defaultUi.tapToHideLandscapeOverlays,
                autoHideControlsSeconds = prefs[Keys.AUTO_HIDE_SEC] ?: defaultUi.autoHideControlsSeconds,
                gestureControlsEnabled = prefs[Keys.GESTURES_ENABLED] ?: defaultUi.gestureControlsEnabled,
                doubleTapSeekEnabled = prefs[Keys.DOUBLE_TAP_SEEK] ?: defaultUi.doubleTapSeekEnabled,
                speedSwipeGestureEnabled = prefs[Keys.SPEED_SWIPE_GESTURE] ?: defaultUi.speedSwipeGestureEnabled,
                autoRotateEnabled = prefs[Keys.AUTO_ROTATE_ENABLED] ?: defaultUi.autoRotateEnabled,
                extraVolumeEnabled = prefs[Keys.EXTRA_VOLUME_ENABLED] ?: defaultUi.extraVolumeEnabled,
                extraVolumePercent = (prefs[Keys.EXTRA_VOLUME_PERCENT] ?: defaultUi.extraVolumePercent).coerceIn(100, 200),
                resizeMode = prefs[Keys.RESIZE_MODE]?.let { runCatching { ResizeModeOption.valueOf(it) }.getOrNull() }
                    ?: defaultUi.resizeMode,
                nowPlaying = readOverlay(
                    prefs, Keys.NP_ENABLED, Keys.NP_ANCHOR, Keys.NP_X, Keys.NP_Y,
                    Keys.NP_ROT, Keys.NP_SIZE, Keys.NP_OPACITY, defaultUi.nowPlaying
                ),
                appIcon = readOverlay(
                    prefs, Keys.ICON_ENABLED, Keys.ICON_ANCHOR, Keys.ICON_X, Keys.ICON_Y,
                    Keys.ICON_ROT, Keys.ICON_SIZE, Keys.ICON_OPACITY, defaultUi.appIcon
                ),
                channelShowName = prefs[Keys.CHANNEL_SHOW_NAME] ?: defaultUi.channelShowName,
                channelCustomName = prefs[Keys.CHANNEL_CUSTOM_NAME] ?: defaultUi.channelCustomName,
                channelCustomIconPath = prefs[Keys.CHANNEL_CUSTOM_ICON_PATH],
                channelIconPosition = prefs[Keys.CHANNEL_ICON_POSITION]
                    ?.let { runCatching { ChannelIconPosition.valueOf(it) }.getOrNull() }
                    ?: defaultUi.channelIconPosition,
                channelIconSizeDp = (prefs[Keys.CHANNEL_ICON_SIZE_DP]
                    ?: prefs[Keys.ICON_SIZE]
                    ?: defaultUi.channelIconSizeDp).coerceIn(16f, 72f),
                channelColorMode = prefs[Keys.CHANNEL_COLOR_MODE]
                    ?.let { runCatching { ChannelColorMode.valueOf(it) }.getOrNull() }
                    ?: defaultUi.channelColorMode,
                channelSolidColorArgb = prefs[Keys.CHANNEL_SOLID_COLOR] ?: defaultUi.channelSolidColorArgb,
                channelGradientPreset = prefs[Keys.CHANNEL_GRADIENT_PRESET]
                    ?.let { runCatching { ChannelGradientPreset.valueOf(it) }.getOrNull() }
                    ?: defaultUi.channelGradientPreset,
                channelGradientStartArgb = prefs[Keys.CHANNEL_GRADIENT_START] ?: defaultUi.channelGradientStartArgb,
                channelGradientEndArgb = prefs[Keys.CHANNEL_GRADIENT_END] ?: defaultUi.channelGradientEndArgb,
                channelGradientDirection = prefs[Keys.CHANNEL_GRADIENT_DIR]
                    ?.let { runCatching { ChannelGradientDirection.valueOf(it) }.getOrNull() }
                    ?: defaultUi.channelGradientDirection,
                channelFontStyle = prefs[Keys.CHANNEL_FONT_STYLE]
                    ?.let { runCatching { ChannelFontStyle.valueOf(it) }.getOrNull() }
                    ?: defaultUi.channelFontStyle,
                runningTime = readOverlay(
                    prefs, Keys.TIME_ENABLED, Keys.TIME_ANCHOR, Keys.TIME_X, Keys.TIME_Y,
                    Keys.TIME_ROT, Keys.TIME_SIZE, Keys.TIME_OPACITY, defaultUi.runningTime
                ),
                runningTimeTheme = prefs[Keys.TIME_THEME]
                    ?.let { runCatching { RunningTimeTheme.valueOf(it) }.getOrNull() }
                    ?: defaultUi.runningTimeTheme,
                subtitleStyle = prefs[Keys.SUBTITLE_STYLE]
                    ?.let { runCatching { SubtitleStylePreset.valueOf(it) }.getOrNull() }
                    ?: defaultUi.subtitleStyle,
                nextVideo = readOverlay(
                    prefs, Keys.NEXT_ENABLED, Keys.NEXT_ANCHOR, Keys.NEXT_X, Keys.NEXT_Y,
                    Keys.NEXT_ROT, Keys.NEXT_SIZE, Keys.NEXT_OPACITY, defaultUi.nextVideo
                )
            ),
            breakSettings = run {
                val legacyCustomTs = prefs[Keys.BREAK_USE_CUSTOM_TS] ?: false
                val parsedMode = prefs[Keys.BREAK_TRIGGER_MODE]
                    ?.let { runCatching { BreakTriggerMode.valueOf(it) }.getOrNull() }
                    ?: if (legacyCustomTs) BreakTriggerMode.CUSTOM_TIMESTAMP else BreakTriggerMode.RECURRING_INTERVAL
                BreakSettings(
                    enabled = prefs[Keys.BREAK_ENABLED] ?: true,
                    durationSeconds = (prefs[Keys.BREAK_DURATION_SEC] ?: 10).coerceIn(3, 120),
                    triggerMode = parsedMode,
                    recurringIntervalMinutes = (prefs[Keys.BREAK_RECURRING_INTERVAL_MIN] ?: 20).coerceIn(1, 180),
                    notificationsEnabled = prefs[Keys.BREAK_NOTIFICATIONS_ENABLED] ?: true,
                    autoResumeAfterBreak = prefs[Keys.BREAK_AUTO_RESUME] ?: true,
                    applyToMusicPlayback = prefs[Keys.BREAK_APPLY_TO_MUSIC] ?: true,
                    useCustomTimestamp = parsedMode == BreakTriggerMode.CUSTOM_TIMESTAMP,
                    positionPercent = (prefs[Keys.BREAK_POS_PERCENT] ?: 50).coerceIn(5, 95),
                    customTimestampSeconds = (prefs[Keys.BREAK_CUSTOM_TS_SEC] ?: 1800).coerceAtLeast(5)
                )
            },
            hwSettings = HwSettings(
                decoderMode = prefs[Keys.DECODER_MODE]?.let { runCatching { DecoderMode.valueOf(it) }.getOrNull() }
                    ?: DecoderMode.AUTO,
                hardwareAcceleration = prefs[Keys.HW_ACCEL] ?: true,
                enableDecoderFallback = prefs[Keys.DECODER_FALLBACK] ?: true,
                tunneledPlayback = prefs[Keys.TUNNELED_PLAYBACK] ?: false,
                matchFrameRate = prefs[Keys.MATCH_FRAME_RATE] ?: true,
                customCodecEnabled = prefs[Keys.CUSTOM_CODEC_ENABLED] ?: false,
                customVideoCodecProfile = prefs[Keys.CUSTOM_VIDEO_CODEC_PROFILE]
                    ?.let { runCatching { CustomVideoCodecProfile.valueOf(it) }.getOrNull() }
                    ?: CustomVideoCodecProfile.DEFAULT,
                customAudioCodecProfile = prefs[Keys.CUSTOM_AUDIO_CODEC_PROFILE]
                    ?.let { runCatching { CustomAudioCodecProfile.valueOf(it) }.getOrNull() }
                    ?: CustomAudioCodecProfile.DEFAULT,
                customVideoDecoderName = prefs[Keys.CUSTOM_VIDEO_DECODER_NAME] ?: "",
                customAudioDecoderName = prefs[Keys.CUSTOM_AUDIO_DECODER_NAME] ?: ""
            ),
            photosSettings = PhotosSettings(
                defaultAllPhotosTab = prefs[Keys.PHOTOS_DEFAULT_ALL_TAB] ?: false,
                gridColumns = (prefs[Keys.PHOTOS_GRID_COLUMNS] ?: 3).coerceIn(2, 4),
                sortOption = prefs[Keys.PHOTOS_SORT_OPTION]
                    ?.let { runCatching { PhotosSortOption.valueOf(it) }.getOrNull() }
                    ?: PhotosSortOption.NEWEST,
                showFormatBadges = prefs[Keys.PHOTOS_SHOW_FORMAT_BADGES] ?: true,
                showFolderPhotoCount = prefs[Keys.PHOTOS_SHOW_FOLDER_COUNT] ?: true,
                autoShowViewerInfo = prefs[Keys.PHOTOS_AUTO_SHOW_VIEWER_INFO] ?: false
            ),
            videoEqualizer = run {
                val preset = prefs[Keys.VIDEO_EQ_PRESET]
                    ?.let { runCatching { VideoEqPreset.valueOf(it) }.getOrNull() }
                    ?: VideoEqPreset.FLAT
                val parsedBands = prefs[Keys.VIDEO_EQ_BANDS_DB]
                    ?.split(",")
                    ?.mapNotNull { it.trim().toFloatOrNull()?.coerceIn(-12f, 12f) }
                    ?.takeIf { it.size == 5 }
                    ?: preset.bandGainsDb
                val enabled = prefs[Keys.VIDEO_EQ_ENABLED] ?: false
                VideoEqualizerSettings(
                    enabled = enabled,
                    preset = preset,
                    customBandsDb = parsedBands,
                    bassBoostPercent = (prefs[Keys.VIDEO_EQ_BASS_BOOST] ?: 0).coerceIn(0, 100)
                )
            },
            savedFolderUris = prefs[Keys.SAVED_FOLDER_URIS] ?: emptySet(),
            savedPhotoFolderUris = prefs[Keys.SAVED_PHOTO_FOLDER_URIS] ?: emptySet(),
            savedPickedPhotoUris = prefs[Keys.SAVED_PICKED_PHOTO_URIS] ?: emptySet(),
            lastSeenWhatsNewVersionCode = prefs[Keys.LAST_SEEN_WHATS_NEW] ?: 0,
            profileCalendarFilter = prefs[Keys.PROFILE_CALENDAR_FILTER]
                ?.let { runCatching { CalendarFilterType.valueOf(it) }.getOrNull() }
                ?: CalendarFilterType.ALL,
            gestureTutorialCompleted = prefs[Keys.GESTURE_TUTORIAL_COMPLETED] ?: false,
            newTagPeriodDays = (prefs[Keys.NEW_TAG_PERIOD_DAYS] ?: 7).coerceIn(0, 365),
            seenNewVideoKeys = prefs[Keys.SEEN_NEW_VIDEO_KEYS] ?: emptySet(),
            seenNewFolderKeys = prefs[Keys.SEEN_NEW_FOLDER_KEYS] ?: emptySet(),
            continueVideoPlaying = prefs[Keys.CONTINUE_VIDEO_PLAYING] ?: true,
            continueAudioPlaying = prefs[Keys.CONTINUE_AUDIO_PLAYING] ?: true,
            continueVideoDuringCall = prefs[Keys.CONTINUE_VIDEO_DURING_CALL] ?: false,
            continueAudioDuringCall = prefs[Keys.CONTINUE_AUDIO_DURING_CALL] ?: false,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            defaultStartTab = prefs[Keys.DEFAULT_START_TAB]
                ?.let { runCatching { MainTab.valueOf(it) }.getOrNull() }
                ?: MainTab.HOME,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS_ENABLED] ?: true,
            muteSoundEffectsInSilentOrDnd = prefs[Keys.SOUND_EFFECTS_MUTE_SILENT_DND] ?: true,
            soundEffectsVolume = (prefs[Keys.SOUND_EFFECTS_VOLUME] ?: 1.0f).coerceIn(0f, 1f)
        )
    }

    private fun readOverlay(
        prefs: Preferences,
        enabledKey: Preferences.Key<Boolean>,
        anchorKey: Preferences.Key<String>,
        xKey: Preferences.Key<Float>,
        yKey: Preferences.Key<Float>,
        rotKey: Preferences.Key<Float>,
        sizeKey: Preferences.Key<Float>,
        opacityKey: Preferences.Key<Float>,
        fallback: OverlayElementConfig
    ): OverlayElementConfig {
        return OverlayElementConfig(
            enabled = prefs[enabledKey] ?: fallback.enabled,
            anchor = prefs[anchorKey]?.let { runCatching { OverlayAnchor.valueOf(it) }.getOrNull() }
                ?: fallback.anchor,
            customXPercent = prefs[xKey] ?: fallback.customXPercent,
            customYPercent = prefs[yKey] ?: fallback.customYPercent,
            rotationDegrees = prefs[rotKey] ?: fallback.rotationDegrees,
            fontSizeSp = prefs[sizeKey] ?: fallback.fontSizeSp,
            opacity = prefs[opacityKey] ?: fallback.opacity
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.fazaDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.fazaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.fazaDataStore.edit {
            it[Keys.ACCENT_PRESET] = preset.name
            it[Keys.ACCENT_COLOR_SOURCE] = AccentColorSource.PRESET.name
        }
    }

    suspend fun setDynamicWallpaperAccent(enabled: Boolean) {
        context.fazaDataStore.edit {
            it[Keys.ACCENT_COLOR_SOURCE] = if (enabled) {
                AccentColorSource.DYNAMIC_WALLPAPER.name
            } else {
                AccentColorSource.PRESET.name
            }
        }
    }

    suspend fun setCustomAccentColor(argb: Long) {
        context.fazaDataStore.edit {
            it[Keys.CUSTOM_ACCENT_ARGB] = argb
            it[Keys.ACCENT_COLOR_SOURCE] = AccentColorSource.CUSTOM.name
        }
    }

    suspend fun setProfileName(name: String) {
        context.fazaDataStore.edit { it[Keys.PROFILE_NAME] = name.trim().ifEmpty { "FAZA User" } }
    }

    suspend fun setProfileAvatarPath(path: String?) {
        context.fazaDataStore.edit {
            if (path == null) it.remove(Keys.PROFILE_AVATAR_PATH) else it[Keys.PROFILE_AVATAR_PATH] = path
        }
    }

    suspend fun setProfileAvatarEmoji(emoji: String) {
        context.fazaDataStore.edit {
            it[Keys.PROFILE_AVATAR_EMOJI] = emoji.ifBlank { "🤪" }
        }
    }

    suspend fun setProfileAvatarEmojiTone(tone: MaterialYouEmojiTone) {
        context.fazaDataStore.edit {
            it[Keys.PROFILE_AVATAR_EMOJI_TONE] = tone.name
        }
    }

    suspend fun addSavedFolderUri(uriString: String) {
        context.fazaDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_FOLDER_URIS] ?: emptySet()
            prefs[Keys.SAVED_FOLDER_URIS] = current + uriString
        }
    }

    suspend fun removeSavedFolderUri(uriString: String) {
        context.fazaDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_FOLDER_URIS] ?: emptySet()
            prefs[Keys.SAVED_FOLDER_URIS] = current - uriString
        }
    }

    suspend fun addSavedPhotoFolderUri(uriString: String) {
        context.fazaDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_PHOTO_FOLDER_URIS] ?: emptySet()
            prefs[Keys.SAVED_PHOTO_FOLDER_URIS] = current + uriString
        }
    }

    suspend fun removeSavedPhotoFolderUri(uriString: String) {
        context.fazaDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_PHOTO_FOLDER_URIS] ?: emptySet()
            prefs[Keys.SAVED_PHOTO_FOLDER_URIS] = current - uriString
        }
    }

    suspend fun addSavedPickedPhotoUris(uriStrings: Collection<String>) {
        if (uriStrings.isEmpty()) return
        context.fazaDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_PICKED_PHOTO_URIS] ?: emptySet()
            prefs[Keys.SAVED_PICKED_PHOTO_URIS] = current + uriStrings
        }
    }

    suspend fun removeSavedPickedPhotoUri(uriString: String) {
        context.fazaDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_PICKED_PHOTO_URIS] ?: emptySet()
            prefs[Keys.SAVED_PICKED_PHOTO_URIS] = current - uriString
        }
    }

    suspend fun setLastSeenWhatsNewVersionCode(versionCode: Int) {
        context.fazaDataStore.edit { it[Keys.LAST_SEEN_WHATS_NEW] = versionCode }
    }

    suspend fun setProfileCalendarFilter(filter: CalendarFilterType) {
        context.fazaDataStore.edit { it[Keys.PROFILE_CALENDAR_FILTER] = filter.name }
    }

    suspend fun setGestureTutorialCompleted(completed: Boolean) {
        context.fazaDataStore.edit { it[Keys.GESTURE_TUTORIAL_COMPLETED] = completed }
    }

    suspend fun setNewTagPeriodDays(days: Int) {
        context.fazaDataStore.edit { it[Keys.NEW_TAG_PERIOD_DAYS] = days.coerceIn(0, 365) }
    }

    suspend fun markNewVideoSeen(uriString: String, seenKey: String) {
        if (uriString.isBlank() || seenKey.isBlank()) return
        context.fazaDataStore.edit { prefs ->
            val current = prefs[Keys.SEEN_NEW_VIDEO_KEYS] ?: emptySet()
            if (seenKey in current) return@edit
            val prefix = "$uriString@"
            val updated = current.filterNotTo(LinkedHashSet()) { it.startsWith(prefix) }
            updated.add(seenKey)
            prefs[Keys.SEEN_NEW_VIDEO_KEYS] = trimSeenKeys(updated, maxSize = 1500)
        }
    }

    suspend fun markNewFolderSeen(folderId: String, seenKey: String) {
        if (folderId.isBlank() || seenKey.isBlank()) return
        context.fazaDataStore.edit { prefs ->
            val current = prefs[Keys.SEEN_NEW_FOLDER_KEYS] ?: emptySet()
            if (seenKey in current) return@edit
            val prefix = "$folderId@"
            val updated = current.filterNotTo(LinkedHashSet()) { it.startsWith(prefix) }
            updated.add(seenKey)
            prefs[Keys.SEEN_NEW_FOLDER_KEYS] = trimSeenKeys(updated, maxSize = 500)
        }
    }

    private fun trimSeenKeys(keys: Set<String>, maxSize: Int): Set<String> {
        if (keys.size <= maxSize) return keys
        return keys.sortedByDescending { entry ->
            entry.substringAfterLast('@', "0").toLongOrNull() ?: 0L
        }.take(maxSize).toSet()
    }

    suspend fun setContinueVideoPlaying(enabled: Boolean) {
        context.fazaDataStore.edit { it[Keys.CONTINUE_VIDEO_PLAYING] = enabled }
    }

    suspend fun setContinueAudioPlaying(enabled: Boolean) {
        context.fazaDataStore.edit { it[Keys.CONTINUE_AUDIO_PLAYING] = enabled }
    }

    suspend fun setContinueVideoDuringCall(enabled: Boolean) {
        context.fazaDataStore.edit { it[Keys.CONTINUE_VIDEO_DURING_CALL] = enabled }
    }

    suspend fun setContinueAudioDuringCall(enabled: Boolean) {
        context.fazaDataStore.edit { it[Keys.CONTINUE_AUDIO_DURING_CALL] = enabled }
    }

    suspend fun saveLastMusicPlayback(uriString: String, positionMs: Long) {
        if (uriString.isBlank()) return
        context.fazaDataStore.edit { prefs ->
            prefs[Keys.MUSIC_LAST_TRACK_URI] = uriString
            prefs[Keys.MUSIC_LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
        }
    }

    suspend fun clearLastMusicPlayback() {
        context.fazaDataStore.edit { prefs ->
            prefs.remove(Keys.MUSIC_LAST_TRACK_URI)
            prefs.remove(Keys.MUSIC_LAST_POSITION_MS)
        }
    }

    suspend fun getLastMusicPlayback(): LastMusicPlayback? {
        val prefs = context.fazaDataStore.data.first()
        val uri = prefs[Keys.MUSIC_LAST_TRACK_URI]?.takeIf { it.isNotBlank() } ?: return null
        val pos = (prefs[Keys.MUSIC_LAST_POSITION_MS] ?: 0L).coerceAtLeast(0L)
        return LastMusicPlayback(uriString = uri, positionMs = pos)
    }

    suspend fun updatePlayerUi(ui: PlayerUiSettings) {
        context.fazaDataStore.edit { prefs ->
            prefs[Keys.SHOW_CONTROLS] = ui.showOnScreenControls
            prefs[Keys.TAP_TO_HIDE_PLAYING_UI] = ui.tapToHidePlayingUi
            prefs[Keys.TAP_TO_HIDE_LANDSCAPE_OVERLAYS] = ui.tapToHideLandscapeOverlays
            prefs[Keys.AUTO_HIDE_SEC] = ui.autoHideControlsSeconds
            prefs[Keys.GESTURES_ENABLED] = ui.gestureControlsEnabled
            prefs[Keys.DOUBLE_TAP_SEEK] = ui.doubleTapSeekEnabled
            prefs[Keys.SPEED_SWIPE_GESTURE] = ui.speedSwipeGestureEnabled
            prefs[Keys.AUTO_ROTATE_ENABLED] = ui.autoRotateEnabled
            prefs[Keys.EXTRA_VOLUME_ENABLED] = ui.extraVolumeEnabled
            prefs[Keys.EXTRA_VOLUME_PERCENT] = ui.extraVolumePercent.coerceIn(100, 200)
            prefs[Keys.RESIZE_MODE] = ui.resizeMode.name

            prefs[Keys.NP_ENABLED] = ui.nowPlaying.enabled
            prefs[Keys.NP_ANCHOR] = ui.nowPlaying.anchor.name
            prefs[Keys.NP_X] = ui.nowPlaying.customXPercent
            prefs[Keys.NP_Y] = ui.nowPlaying.customYPercent
            prefs[Keys.NP_ROT] = ui.nowPlaying.rotationDegrees
            prefs[Keys.NP_SIZE] = ui.nowPlaying.fontSizeSp
            prefs[Keys.NP_OPACITY] = ui.nowPlaying.opacity

            prefs[Keys.ICON_ENABLED] = ui.appIcon.enabled
            prefs[Keys.ICON_ANCHOR] = ui.appIcon.anchor.name
            prefs[Keys.ICON_X] = ui.appIcon.customXPercent
            prefs[Keys.ICON_Y] = ui.appIcon.customYPercent
            prefs[Keys.ICON_ROT] = ui.appIcon.rotationDegrees
            prefs[Keys.ICON_SIZE] = ui.appIcon.fontSizeSp
            prefs[Keys.ICON_OPACITY] = ui.appIcon.opacity
            prefs[Keys.CHANNEL_SHOW_NAME] = ui.channelShowName
            prefs[Keys.CHANNEL_CUSTOM_NAME] = ui.channelCustomName
            if (ui.channelCustomIconPath.isNullOrBlank()) {
                prefs.remove(Keys.CHANNEL_CUSTOM_ICON_PATH)
            } else {
                prefs[Keys.CHANNEL_CUSTOM_ICON_PATH] = ui.channelCustomIconPath
            }
            prefs[Keys.CHANNEL_ICON_POSITION] = ui.channelIconPosition.name
            prefs[Keys.CHANNEL_ICON_SIZE_DP] = ui.channelIconSizeDp.coerceIn(16f, 72f)
            prefs[Keys.CHANNEL_COLOR_MODE] = ui.channelColorMode.name
            prefs[Keys.CHANNEL_SOLID_COLOR] = ui.channelSolidColorArgb
            prefs[Keys.CHANNEL_GRADIENT_PRESET] = ui.channelGradientPreset.name
            prefs[Keys.CHANNEL_GRADIENT_START] = ui.channelGradientStartArgb
            prefs[Keys.CHANNEL_GRADIENT_END] = ui.channelGradientEndArgb
            prefs[Keys.CHANNEL_GRADIENT_DIR] = ui.channelGradientDirection.name
            prefs[Keys.CHANNEL_FONT_STYLE] = ui.channelFontStyle.name

            prefs[Keys.TIME_ENABLED] = ui.runningTime.enabled
            prefs[Keys.TIME_ANCHOR] = ui.runningTime.anchor.name
            prefs[Keys.TIME_X] = ui.runningTime.customXPercent
            prefs[Keys.TIME_Y] = ui.runningTime.customYPercent
            prefs[Keys.TIME_ROT] = ui.runningTime.rotationDegrees
            prefs[Keys.TIME_SIZE] = ui.runningTime.fontSizeSp
            prefs[Keys.TIME_OPACITY] = ui.runningTime.opacity
            prefs[Keys.TIME_THEME] = ui.runningTimeTheme.name
            prefs[Keys.SUBTITLE_STYLE] = ui.subtitleStyle.name

            prefs[Keys.NEXT_ENABLED] = ui.nextVideo.enabled
            prefs[Keys.NEXT_ANCHOR] = ui.nextVideo.anchor.name
            prefs[Keys.NEXT_X] = ui.nextVideo.customXPercent
            prefs[Keys.NEXT_Y] = ui.nextVideo.customYPercent
            prefs[Keys.NEXT_ROT] = ui.nextVideo.rotationDegrees
            prefs[Keys.NEXT_SIZE] = ui.nextVideo.fontSizeSp
            prefs[Keys.NEXT_OPACITY] = ui.nextVideo.opacity
        }
    }

    suspend fun setSubtitleStyle(style: SubtitleStylePreset) {
        context.fazaDataStore.edit { prefs ->
            prefs[Keys.SUBTITLE_STYLE] = style.name
        }
    }

    suspend fun setChannelCustomIconPath(path: String?) {
        context.fazaDataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(Keys.CHANNEL_CUSTOM_ICON_PATH)
            } else {
                prefs[Keys.CHANNEL_CUSTOM_ICON_PATH] = path
            }
        }
    }

    suspend fun updateBreakSettings(settings: BreakSettings) {
        context.fazaDataStore.edit { prefs ->
            prefs[Keys.BREAK_ENABLED] = settings.enabled
            prefs[Keys.BREAK_DURATION_SEC] = settings.durationSeconds.coerceIn(3, 120)
            prefs[Keys.BREAK_TRIGGER_MODE] = settings.triggerMode.name
            prefs[Keys.BREAK_RECURRING_INTERVAL_MIN] = settings.recurringIntervalMinutes.coerceIn(1, 180)
            prefs[Keys.BREAK_NOTIFICATIONS_ENABLED] = settings.notificationsEnabled
            prefs[Keys.BREAK_AUTO_RESUME] = settings.autoResumeAfterBreak
            prefs[Keys.BREAK_APPLY_TO_MUSIC] = settings.applyToMusicPlayback
            prefs[Keys.BREAK_USE_CUSTOM_TS] = settings.triggerMode == BreakTriggerMode.CUSTOM_TIMESTAMP
            prefs[Keys.BREAK_POS_PERCENT] = settings.positionPercent.coerceIn(5, 95)
            prefs[Keys.BREAK_CUSTOM_TS_SEC] = settings.customTimestampSeconds.coerceAtLeast(5)
        }
    }

    suspend fun updateHwSettings(hw: HwSettings) {
        context.fazaDataStore.edit { prefs ->
            prefs[Keys.DECODER_MODE] = hw.decoderMode.name
            prefs[Keys.HW_ACCEL] = hw.hardwareAcceleration
            prefs[Keys.DECODER_FALLBACK] = hw.enableDecoderFallback
            prefs[Keys.TUNNELED_PLAYBACK] = hw.tunneledPlayback
            prefs[Keys.MATCH_FRAME_RATE] = hw.matchFrameRate
            prefs[Keys.CUSTOM_CODEC_ENABLED] = hw.customCodecEnabled
            prefs[Keys.CUSTOM_VIDEO_CODEC_PROFILE] = hw.customVideoCodecProfile.name
            prefs[Keys.CUSTOM_AUDIO_CODEC_PROFILE] = hw.customAudioCodecProfile.name
            prefs[Keys.CUSTOM_VIDEO_DECODER_NAME] = hw.customVideoDecoderName.trim()
            prefs[Keys.CUSTOM_AUDIO_DECODER_NAME] = hw.customAudioDecoderName.trim()
        }
    }

    suspend fun updatePhotosSettings(photos: PhotosSettings) {
        context.fazaDataStore.edit { prefs ->
            prefs[Keys.PHOTOS_DEFAULT_ALL_TAB] = photos.defaultAllPhotosTab
            prefs[Keys.PHOTOS_GRID_COLUMNS] = photos.gridColumns.coerceIn(2, 4)
            prefs[Keys.PHOTOS_SORT_OPTION] = photos.sortOption.name
            prefs[Keys.PHOTOS_SHOW_FORMAT_BADGES] = photos.showFormatBadges
            prefs[Keys.PHOTOS_SHOW_FOLDER_COUNT] = photos.showFolderPhotoCount
            prefs[Keys.PHOTOS_AUTO_SHOW_VIEWER_INFO] = photos.autoShowViewerInfo
        }
    }

    suspend fun updateVideoEqualizer(eq: VideoEqualizerSettings) {
        context.fazaDataStore.edit { prefs ->
            prefs[Keys.VIDEO_EQ_ENABLED] = eq.enabled
            prefs[Keys.VIDEO_EQ_PRESET] = eq.preset.name
            val serializedBands = List(5) { idx ->
                eq.customBandsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)
            }.joinToString(",")
            prefs[Keys.VIDEO_EQ_BANDS_DB] = serializedBands
            prefs[Keys.VIDEO_EQ_BASS_BOOST] = eq.bassBoostPercent.coerceIn(0, 100)
        }
    }

    suspend fun setMusicCrossfadeSeconds(seconds: Int) {
        context.fazaDataStore.edit { prefs ->
            prefs[Keys.MUSIC_CROSSFADE_SEC] = seconds.coerceIn(0, 12)
        }
    }

    suspend fun updateMusicSettings(music: MusicPlayerSettings) {
        context.fazaDataStore.edit { prefs ->
            prefs[Keys.MUSIC_CROSSFADE_SEC] = music.crossfadeSeconds.coerceIn(0, 12)
            prefs[Keys.MUSIC_FADE_PAUSE_PLAY] = music.fadeOnPausePlay
            prefs[Keys.MUSIC_SKIP_SILENCE] = music.skipSilenceEnabled
            prefs[Keys.MUSIC_PLAYBACK_SPEED] = music.playbackSpeed.coerceIn(0.5f, 5.0f)
            prefs[Keys.MUSIC_EQ_ENABLED] = music.equalizerEnabled
            prefs[Keys.MUSIC_EQ_PRESET] = music.equalizerPreset.name
            val serializedBands = List(5) { idx ->
                music.customEqBandsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)
            }.joinToString(",")
            prefs[Keys.MUSIC_EQ_BANDS_DB] = serializedBands
            prefs[Keys.MUSIC_BASS_BOOST] = music.bassBoostPercent.coerceIn(0, 100)
            prefs[Keys.MUSIC_PAUSE_ON_NOISY] = music.pauseOnHeadsetDisconnect
            prefs[Keys.MUSIC_MIN_DURATION_SEC] = music.minTrackDurationSeconds.coerceIn(0, 120)
            prefs[Keys.MUSIC_DEFAULT_SORT] = music.defaultSortOption.name
            prefs[Keys.CONTINUE_AUDIO_PLAYING] = music.continueAudioPlaying
            prefs[Keys.CONTINUE_AUDIO_DURING_CALL] = music.continueAudioDuringCall
        }
    }

    suspend fun resetMusicSettings() {
        updateMusicSettings(MusicPlayerSettings())
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.fazaDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setDefaultStartTab(tab: MainTab) {
        context.fazaDataStore.edit { it[Keys.DEFAULT_START_TAB] = tab.name }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.fazaDataStore.edit { it[Keys.SOUND_EFFECTS_ENABLED] = enabled }
    }

    suspend fun setMuteSoundEffectsInSilentOrDnd(enabled: Boolean) {
        context.fazaDataStore.edit { it[Keys.SOUND_EFFECTS_MUTE_SILENT_DND] = enabled }
    }

    suspend fun setSoundEffectsVolume(volume: Float) {
        context.fazaDataStore.edit { it[Keys.SOUND_EFFECTS_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun resetGeneralAppSettings() {
        context.fazaDataStore.edit { prefs ->
            prefs[Keys.AUTO_CHECK_UPDATES] = true
            prefs[Keys.DEFAULT_START_TAB] = MainTab.HOME.name
            prefs[Keys.NEW_TAG_PERIOD_DAYS] = 7
            prefs[Keys.CONTINUE_VIDEO_PLAYING] = true
            prefs[Keys.CONTINUE_AUDIO_PLAYING] = true
            prefs[Keys.CONTINUE_VIDEO_DURING_CALL] = false
            prefs[Keys.CONTINUE_AUDIO_DURING_CALL] = false
            prefs[Keys.SOUND_EFFECTS_ENABLED] = true
            prefs[Keys.SOUND_EFFECTS_MUTE_SILENT_DND] = true
            prefs[Keys.SOUND_EFFECTS_VOLUME] = 1.0f
        }
    }

    suspend fun addDailyPlayTime(deltaMs: Long) {
        if (deltaMs <= 0L) return
        val today = currentLocalDateKey()
        context.fazaDataStore.edit { prefs ->
            val storedDate = prefs[Keys.DAILY_PLAY_TIME_DATE]
            val baseMs = if (storedDate == today) {
                (prefs[Keys.DAILY_PLAY_TIME_MS] ?: 0L).coerceAtLeast(0L)
            } else {
                0L
            }
            prefs[Keys.DAILY_PLAY_TIME_DATE] = today
            prefs[Keys.DAILY_PLAY_TIME_MS] = baseMs + deltaMs
        }
    }

    suspend fun resetDailyPlayTimeIfNewDay() {
        val today = currentLocalDateKey()
        context.fazaDataStore.edit { prefs ->
            val storedDate = prefs[Keys.DAILY_PLAY_TIME_DATE]
            if (storedDate != today) {
                prefs[Keys.DAILY_PLAY_TIME_DATE] = today
                prefs[Keys.DAILY_PLAY_TIME_MS] = 0L
            }
        }
    }
}
