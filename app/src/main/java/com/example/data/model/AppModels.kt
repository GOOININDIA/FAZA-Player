package com.example.data.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.calendar.CalendarFilterType
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentAmberLight
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCoralLight
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentCyanLight
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldLight
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentIndigoContainerDark
import com.example.ui.theme.AccentIndigoContainerLight
import com.example.ui.theme.AccentIndigoLight
import com.example.ui.theme.FazaCrimson
import com.example.ui.theme.FazaCrimsonContainerDark
import com.example.ui.theme.FazaCrimsonContainerLight
import com.example.ui.theme.FazaCrimsonLight

enum class MainTab(val label: String, @StringRes val labelRes: Int) {
    HOME("Home", R.string.nav_home),
    WORK("Work", R.string.nav_work),
    ME("Profile", R.string.nav_me),
    SETTING("Setting", R.string.nav_setting)
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Theme"),
    DARK("Dark Theme")
}

enum class AccentPreset(
    val displayName: String,
    val seedColor: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val lightContainer: Color
) {
    FAZA_CRIMSON(
        "FAZA Crimson",
        FazaCrimson,
        FazaCrimsonLight,
        FazaCrimsonContainerDark,
        FazaCrimsonContainerLight
    ),
    ELECTRIC_INDIGO(
        "Electric Indigo",
        AccentIndigo,
        AccentIndigoLight,
        AccentIndigoContainerDark,
        AccentIndigoContainerLight
    ),
    EMERALD_PULSE(
        "Emerald Pulse",
        AccentEmerald,
        AccentEmeraldLight,
        Color(0xFF064E3B),
        Color(0xFFD1FAE5)
    ),
    AMBER_GOLD(
        "Amber Gold",
        AccentAmber,
        AccentAmberLight,
        Color(0xFF5C3402),
        Color(0xFFFEF3C7)
    ),
    OCEAN_CYAN(
        "Ocean Cyan",
        AccentCyan,
        AccentCyanLight,
        Color(0xFF083D5E),
        Color(0xFFE0F2FE)
    ),
    SUNSET_CORAL(
        "Sunset Coral",
        AccentCoral,
        AccentCoralLight,
        Color(0xFF6B0B24),
        Color(0xFFFFE4E6)
    ),
    ROYAL_VIOLET(
        "Royal Violet",
        Color(0xFF6D28D9),
        Color(0xFFC4B5FD),
        Color(0xFF3B1D7A),
        Color(0xFFEDE9FE)
    ),
    NEON_MAGENTA(
        "Neon Magenta",
        Color(0xFFA21CAF),
        Color(0xFFF0ABFC),
        Color(0xFF581069),
        Color(0xFFFAE8FF)
    )
}

enum class AccentColorSource(val label: String) {
    PRESET("Preset"),
    DYNAMIC_WALLPAPER("Material You"),
    CUSTOM("Custom")
}

enum class DecoderMode(val label: String, val subtitle: String) {
    AUTO("Automatic", "Best decoder chosen per codec with fallback"),
    HARDWARE("Hardware Decoding", "Uses device GPU/MediaCodec hardware pipelines"),
    SOFTWARE("Software Decoding", "CPU decoding for maximum format compatibility")
}

enum class ResizeModeOption(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom")
}

enum class RunningTimeTheme(val label: String, val example: String) {
    ELAPSED_TOTAL("Elapsed / Total", "10:00 / 30:00"),
    ELAPSED_ONLY("Single Time", "30:00"),
    REMAINING_ONLY("Countdown", "-20:00"),
    REMAINING_TOTAL("Remaining / Total", "-20:00/30:00"),
    ELAPSED_REMAINING("Elapsed / Remaining", "-10:00/-20:00")
}

enum class SubtitleStylePreset(val label: String) {
    TRANSPARENT("Transparent"),
    DROP_SHADOW("Shadow"),
    YELLOW_CINEMA("Cinema Yellow"),
    TRANSLUCENT_BOX("Frosted Box"),
    CLASSIC_BLACK("Classic Box"),
    HIGH_CONTRAST("High Contrast")
}

enum class ChannelColorMode(val label: String) {
    SOLID("Custom Colour"),
    GRADIENT("Gradient Colour")
}

enum class ChannelGradientDirection(val label: String) {
    HORIZONTAL("Horizontal"),
    DIAGONAL("Diagonal"),
    VERTICAL("Vertical")
}

enum class ChannelGradientPreset(
    val label: String,
    val startArgb: Long,
    val endArgb: Long
) {
    FAZA_NEON("FAZA Neon", 0xFFFF1E56L, 0xFFFF9A44L),
    SUNSET_FIRE("Sunset", 0xFFFF512FL, 0xFFFFD200L),
    CYBER_CYAN("Cyber Cyan", 0xFF00F5FFL, 0xFF6366F1L),
    ROYAL_GOLD("Royal Gold", 0xFFFFF3B0L, 0xFFD97706L),
    EMERALD_MINT("Emerald", 0xFF34D399L, 0xFF06B6D4L),
    AURORA_PURPLE("Aurora", 0xFFEC4899L, 0xFF6366F1L),
    SILVER_CHROME("Chrome", 0xFFFFFFFFL, 0xFF94A3B8L),
    CUSTOM("Custom", 0xFFFF1E56L, 0xFF38BDF8L)
}

enum class ChannelFontStyle(val label: String) {
    SYSTEM_DEFAULT("Default"),
    MODERN_BOLD("Modern"),
    BROADCAST("Broadcast"),
    CINEMA_SERIF("Cinema"),
    TECH_MONO("Tech Mono"),
    SIGNATURE("Script"),
    ELEGANT_ITALIC("Italic"),
    CLEAN_LIGHT("Minimal")
}

enum class ChannelIconPosition(val label: String) {
    LEFT("Left"),
    RIGHT("Right"),
    TOP("Top"),
    BOTTOM("Bottom")
}

enum class ChannelLogoStyle(val label: String) {
    DEFAULT_LOGO("FAZA Logo"),
    IRIDESCENT_CLOUD("Cloud Emblem"),
    CUSTOM_PNG("Custom PNG")
}

enum class OverlayAnchor(val label: String, val xPercent: Float, val yPercent: Float) {
    TOP_LEFT("Top Left", 0.0f, 0.0f),
    TOP_CENTER("Top Center", 0.50f, 0.0f),
    TOP_RIGHT("Top Right", 1.0f, 0.0f),
    CENTER_LEFT("Middle Left", 0.0f, 0.50f),
    CENTER_RIGHT("Middle Right", 1.0f, 0.50f),
    BOTTOM_LEFT("Bottom Left", 0.0f, 1.0f),
    BOTTOM_CENTER("Bottom Center", 0.50f, 1.0f),
    BOTTOM_RIGHT("Bottom Right", 1.0f, 1.0f),
    CUSTOM("Custom Position", 0.50f, 0.20f)
}

@Immutable
data class OverlayElementConfig(
    val enabled: Boolean = true,
    val anchor: OverlayAnchor = OverlayAnchor.TOP_LEFT,
    val customXPercent: Float = 0.05f,
    val customYPercent: Float = 0.08f,
    val rotationDegrees: Float = 0f,
    val fontSizeSp: Float = 13f,
    val opacity: Float = 0.92f
) {
    val resolvedX: Float
        get() = if (anchor == OverlayAnchor.CUSTOM) customXPercent.coerceIn(0f, 1f) else anchor.xPercent

    val resolvedY: Float
        get() = if (anchor == OverlayAnchor.CUSTOM) customYPercent.coerceIn(0f, 1f) else anchor.yPercent
}

@Immutable
data class PlayerUiSettings(
    val showOnScreenControls: Boolean = true,
    val tapToHidePlayingUi: Boolean = true,
    val tapToHideLandscapeOverlays: Boolean = false,
    val autoHideControlsSeconds: Int = 4,
    val gestureControlsEnabled: Boolean = true,
    val doubleTapSeekEnabled: Boolean = true,
    val speedSwipeGestureEnabled: Boolean = true,
    val autoRotateEnabled: Boolean = false,
    val extraVolumeEnabled: Boolean = false,
    val extraVolumePercent: Int = 125,
    val resizeMode: ResizeModeOption = ResizeModeOption.FIT,
    val nowPlaying: OverlayElementConfig = OverlayElementConfig(
        enabled = true,
        anchor = OverlayAnchor.TOP_LEFT,
        customXPercent = 0.0f,
        customYPercent = 0.0f,
        rotationDegrees = 0f,
        fontSizeSp = 13f,
        opacity = 0.92f
    ),
    val appIcon: OverlayElementConfig = OverlayElementConfig(
        enabled = true,
        anchor = OverlayAnchor.TOP_RIGHT,
        customXPercent = 1.0f,
        customYPercent = 0.0f,
        rotationDegrees = 0f,
        fontSizeSp = 30f,
        opacity = 0.90f
    ),
    val channelShowName: Boolean = true,
    val channelCustomName: String = "",
    val channelCustomIconPath: String? = null,
    val channelLogoStyle: ChannelLogoStyle = ChannelLogoStyle.DEFAULT_LOGO,
    val channelIconPosition: ChannelIconPosition = ChannelIconPosition.LEFT,
    val channelIconSizeDp: Float = 30f,
    val channelColorMode: ChannelColorMode = ChannelColorMode.SOLID,
    val channelSolidColorArgb: Long = 0xFFFFFFFFL,
    val channelGradientPreset: ChannelGradientPreset = ChannelGradientPreset.FAZA_NEON,
    val channelGradientStartArgb: Long = 0xFFFF1E56L,
    val channelGradientEndArgb: Long = 0xFFFF9A44L,
    val channelGradientDirection: ChannelGradientDirection = ChannelGradientDirection.HORIZONTAL,
    val channelFontStyle: ChannelFontStyle = ChannelFontStyle.SYSTEM_DEFAULT,
    val runningTime: OverlayElementConfig = OverlayElementConfig(
        enabled = true,
        anchor = OverlayAnchor.BOTTOM_RIGHT,
        customXPercent = 1.0f,
        customYPercent = 1.0f,
        rotationDegrees = 0f,
        fontSizeSp = 13f,
        opacity = 0.92f
    ),
    val runningTimeTheme: RunningTimeTheme = RunningTimeTheme.ELAPSED_TOTAL,
    val subtitleStyle: SubtitleStylePreset = SubtitleStylePreset.TRANSPARENT,
    val nextVideo: OverlayElementConfig = OverlayElementConfig(
        enabled = true,
        anchor = OverlayAnchor.BOTTOM_LEFT,
        customXPercent = 0.0f,
        customYPercent = 1.0f,
        rotationDegrees = 0f,
        fontSizeSp = 12f,
        opacity = 0.85f
    )
) {
    val resolvedChannelName: String
        get() = channelCustomName.trim().ifEmpty { "FAZA Player" }
}

enum class BreakTriggerMode(val label: String) {
    RECURRING_INTERVAL("Recurring Timer"),
    VIDEO_PERCENTAGE("Video % (Once)"),
    CUSTOM_TIMESTAMP("Custom Time (Once)")
}

@Immutable
data class BreakSettings(
    val enabled: Boolean = true,
    val durationSeconds: Int = 10,
    val triggerMode: BreakTriggerMode = BreakTriggerMode.RECURRING_INTERVAL,
    val recurringIntervalMinutes: Int = 20,
    val notificationsEnabled: Boolean = true,
    val autoResumeAfterBreak: Boolean = true,
    val useCustomTimestamp: Boolean = false,
    val positionPercent: Int = 50,
    val customTimestampSeconds: Int = 1800
) {
    val recurringIntervalMs: Long
        get() = recurringIntervalMinutes.coerceIn(1, 180) * 60_000L

    fun summaryLabel(): String {
        if (!enabled) return "Break off"
        return when (triggerMode) {
            BreakTriggerMode.RECURRING_INTERVAL -> "Every ${recurringIntervalMinutes}m • ${durationSeconds}s break"
            BreakTriggerMode.VIDEO_PERCENTAGE -> "${positionPercent}% • ${durationSeconds}s break"
            BreakTriggerMode.CUSTOM_TIMESTAMP -> "${durationSeconds}s break"
        }
    }

    /**
     * Calculates the break trigger position in milliseconds for a video of [videoDurationMs]
     * when using single-shot percentage or custom timestamp mode.
     * For a 01:00:00 (3,600,000 ms) video with default 50%, returns 00:30:00 (1,800,000 ms).
     */
    fun computeBreakTriggerMs(videoDurationMs: Long): Long? {
        if (!enabled || videoDurationMs <= 15_000L) return null
        if (triggerMode == BreakTriggerMode.RECURRING_INTERVAL) return null
        val useCustom = triggerMode == BreakTriggerMode.CUSTOM_TIMESTAMP || useCustomTimestamp
        val rawMs = if (useCustom) {
            customTimestampSeconds.coerceAtLeast(5) * 1000L
        } else {
            val pct = positionPercent.coerceIn(5, 95)
            (videoDurationMs * pct) / 100L
        }
        return rawMs.coerceIn(5_000L, videoDurationMs - 5_000L)
    }
}

enum class CustomVideoCodecProfile(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    DEFAULT(
        label = "Auto (System)",
        shortLabel = "Auto",
        description = "Standard Android MediaCodec video decoder priority"
    ),
    HARDWARE_FIRST(
        label = "Hardware (HW+)",
        shortLabel = "HW+",
        description = "Prioritize GPU hardware codecs (H.264, HEVC, VP9, AV1)"
    ),
    SOFTWARE_COMPAT(
        label = "Software (SW)",
        shortLabel = "SW",
        description = "Prioritize software video codecs for 10-bit & legacy files"
    ),
    CUSTOM_CODEC_NAME(
        label = "Specific Codec",
        shortLabel = "Custom",
        description = "Choose a specific installed device video decoder"
    )
}

enum class CustomAudioCodecProfile(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    DEFAULT(
        label = "Auto + FFmpeg",
        shortLabel = "Auto",
        description = "System audio codecs with automatic FFmpeg fallback"
    ),
    FFMPEG_PREFER(
        label = "FFmpeg Audio",
        shortLabel = "FFmpeg",
        description = "Prioritize built-in FFmpeg decoder (AC3, E-AC3, DTS, TrueHD, FLAC)"
    ),
    SYSTEM_MEDIACODEC(
        label = "System Only",
        shortLabel = "System",
        description = "Use native Android MediaCodec audio decoders only"
    ),
    CUSTOM_CODEC_NAME(
        label = "Specific Codec",
        shortLabel = "Custom",
        description = "Choose a specific installed device audio decoder"
    )
}

@Immutable
data class HwSettings(
    val decoderMode: DecoderMode = DecoderMode.AUTO,
    val hardwareAcceleration: Boolean = true,
    val enableDecoderFallback: Boolean = true,
    val tunneledPlayback: Boolean = false,
    val matchFrameRate: Boolean = true,
    val customCodecEnabled: Boolean = false,
    val customVideoCodecProfile: CustomVideoCodecProfile = CustomVideoCodecProfile.DEFAULT,
    val customAudioCodecProfile: CustomAudioCodecProfile = CustomAudioCodecProfile.DEFAULT,
    val customVideoDecoderName: String = "",
    val customAudioDecoderName: String = ""
)

enum class VideoEqPreset(
    val label: String,
    val shortLabel: String,
    val bandGainsDb: List<Float>,
    val defaultBassBoostPercent: Int = 0
) {
    FLAT("Flat", "Flat", listOf(0f, 0f, 0f, 0f, 0f), 0),
    BASS_BOOST("Bass Boost", "Bass", listOf(7f, 5f, 0f, 1f, 2f), 55),
    VOCAL("Vocal", "Vocal", listOf(-2f, 1f, 5f, 4f, 1f), 0),
    CINEMA("Cinema", "Cinema", listOf(5f, 3f, 1f, 3f, 4f), 35),
    NIGHT("Night Mode", "Night", listOf(-3f, 1f, 4f, 2f, -2f), 0),
    TREBLE_BOOST("Crisp Treble", "Treble", listOf(-1f, 0f, 1f, 4f, 6f), 0),
    CUSTOM("Custom", "Custom", listOf(0f, 0f, 0f, 0f, 0f), 0)
}

@Immutable
data class VideoEqBandSpec(
    val index: Int,
    val freqLabel: String,
    val roleLabel: String
)

val DEFAULT_VIDEO_EQ_BANDS: List<VideoEqBandSpec> = listOf(
    VideoEqBandSpec(0, "60Hz", "Sub"),
    VideoEqBandSpec(1, "230Hz", "Bass"),
    VideoEqBandSpec(2, "910Hz", "Mid"),
    VideoEqBandSpec(3, "3.6kHz", "Vocal"),
    VideoEqBandSpec(4, "14kHz", "Treble")
)

@Immutable
data class VideoEqualizerSettings(
    val enabled: Boolean = false,
    val preset: VideoEqPreset = VideoEqPreset.FLAT,
    val customBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoostPercent: Int = 0
) {
    val activeBandsDb: List<Float>
        get() {
            val raw = if (preset == VideoEqPreset.CUSTOM) {
                customBandsDb
            } else {
                preset.bandGainsDb
            }
            return List(5) { idx -> raw.getOrElse(idx) { 0f }.coerceIn(-12f, 12f) }
        }
}

enum class MaterialYouEmojiTone(val label: String) {
    DYNAMIC("Dynamic"),
    BERRY("Berry"),
    LAVENDER("Lavender"),
    SKY("Sky"),
    MINT("Mint"),
    PEACH("Peach")
}

@Immutable
data class UserProfile(
    val displayName: String = "FAZA User",
    val avatarPath: String? = null,
    val avatarEmoji: String = "🤪",
    val avatarEmojiTone: MaterialYouEmojiTone = MaterialYouEmojiTone.DYNAMIC,
    val dobIso: String? = null,
    val dobChangesUsed: Int = 0,
    val lastBirthdayCelebratedYear: Int = 0
)

enum class PhotosSortOption(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    NEWEST("Newest First", "Newest", "Most recently taken or modified photos at the top"),
    OLDEST("Oldest First", "Oldest", "Chronological order from oldest to newest"),
    FOLDER("Folder (A–Z)", "Folder", "Group and sort photos alphabetically by folder name"),
    NAME_ASC("Name (A–Z)", "A–Z", "Alphabetical order by photo file name"),
    SIZE_DESC("Largest First", "Size", "Highest file size photos shown first")
}

@Immutable
data class PhotosSettings(
    val defaultAllPhotosTab: Boolean = false,
    val gridColumns: Int = 3,
    val sortOption: PhotosSortOption = PhotosSortOption.NEWEST,
    val showFormatBadges: Boolean = true,
    val showFolderPhotoCount: Boolean = true,
    val autoShowViewerInfo: Boolean = false
)

@Immutable
data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPreset: AccentPreset = AccentPreset.ELECTRIC_INDIGO,
    val accentColorSource: AccentColorSource = AccentColorSource.PRESET,
    val customAccentArgb: Long = 0xFF1460D4L,
    val profile: UserProfile = UserProfile(),
    val playerUi: PlayerUiSettings = PlayerUiSettings(),
    val breakSettings: BreakSettings = BreakSettings(),
    val hwSettings: HwSettings = HwSettings(),
    val photosSettings: PhotosSettings = PhotosSettings(),
    val videoEqualizer: VideoEqualizerSettings = VideoEqualizerSettings(),
    val savedFolderUris: Set<String> = emptySet(),
    val savedPhotoFolderUris: Set<String> = emptySet(),
    val savedPickedPhotoUris: Set<String> = emptySet(),
    val lastSeenWhatsNewVersionCode: Int = 0,
    val profileCalendarFilter: CalendarFilterType = CalendarFilterType.ALL,
    val gestureTutorialCompleted: Boolean = false,
    val newTagPeriodDays: Int = 7,
    val seenNewVideoKeys: Set<String> = emptySet(),
    val seenNewFolderKeys: Set<String> = emptySet(),
    val continueVideoPlaying: Boolean = true,
    val continueVideoDuringCall: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val defaultStartTab: MainTab = MainTab.HOME,
    val soundEffectsEnabled: Boolean = true,
    val muteSoundEffectsInSilentOrDnd: Boolean = true,
    val soundEffectsVolume: Float = 1.0f
) {
    fun activeAccentSummary(): String = when (accentColorSource) {
        AccentColorSource.DYNAMIC_WALLPAPER -> "Dynamic Wallpaper"
        AccentColorSource.CUSTOM -> "Custom (#%06X)".format(customAccentArgb and 0xFFFFFFL)
        AccentColorSource.PRESET -> accentPreset.displayName
    }
}

@Immutable
data class VideoItem(
    val id: String,
    val uriString: String,
    val title: String,
    val displayName: String,
    val folderId: String,
    val folderName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val dateModifiedSeconds: Long = dateAddedSeconds,
    val width: Int = 0,
    val height: Int = 0,
    val mimeType: String = "video/*",
    val isSaf: Boolean = false,
    val lastPositionMs: Long = 0L
) {
    fun effectiveModifiedSeconds(): Long =
        if (dateModifiedSeconds > 0L) dateModifiedSeconds else dateAddedSeconds

    fun newTagSeenKey(): String = "$uriString@${effectiveModifiedSeconds()}"

    fun isTaggedNew(
        periodDays: Int,
        seenVideoKeys: Set<String> = emptySet(),
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
    ): Boolean {
        if (periodDays <= 0) return false
        val modifiedSec = effectiveModifiedSeconds()
        if (modifiedSec <= 0L) return false
        val cutoffSeconds = nowEpochSeconds - (periodDays.toLong() * 86_400L)
        if (modifiedSec < cutoffSeconds) return false
        return newTagSeenKey() !in seenVideoKeys
    }
}

@Immutable
data class VideoFolder(
    val id: String,
    val name: String,
    val videos: List<VideoItem>,
    val isSafFolder: Boolean = false,
    val safTreeUri: String? = null
) {
    val videoCount: Int get() = videos.size
    val thumbnailUri: String? get() = videos.firstOrNull()?.uriString
    val totalDurationMs: Long get() = videos.sumOf { it.durationMs }

    fun latestModifiedSeconds(): Long =
        videos.maxOfOrNull { it.effectiveModifiedSeconds() } ?: 0L

    fun newTagSeenKey(): String = "$id@${latestModifiedSeconds()}"

    fun newVideoCount(
        periodDays: Int,
        seenVideoKeys: Set<String> = emptySet(),
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
    ): Int {
        if (periodDays <= 0) return 0
        return videos.count { it.isTaggedNew(periodDays, seenVideoKeys, nowEpochSeconds) }
    }

    fun shouldShowNewTag(
        periodDays: Int,
        seenFolderKeys: Set<String> = emptySet(),
        seenVideoKeys: Set<String> = emptySet(),
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
    ): Boolean {
        if (periodDays <= 0) return false
        if (newTagSeenKey() in seenFolderKeys) return false
        return newVideoCount(periodDays, seenVideoKeys, nowEpochSeconds) > 0
    }
}


@Immutable
data class GitHubReleaseEntry(
    val versionName: String,
    val title: String,
    val releaseDate: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val apkAssetName: String? = null,
    val apkDownloadUrl: String? = null,
    val apkSizeBytes: Long = 0L,
    val isPreRelease: Boolean = false
)

@Immutable
data class UpdateInfo(
    val currentVersionName: String,
    val currentVersionCode: Int,
    val latestVersionName: String,
    val releaseTitle: String = "",
    val releaseDate: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val apkAssetName: String? = null,
    val apkDownloadUrl: String? = null,
    val apkSizeBytes: Long = 0L,
    val isUpdateAvailable: Boolean,
    val isError: Boolean = false,
    val statusMessage: String,
    val repositoryName: String = "GOOININDIA/FAZA-Player",
    val lastCheckedMillis: Long = System.currentTimeMillis(),
    val recentReleases: List<GitHubReleaseEntry> = emptyList()
)

@Immutable
data class ReleaseHighlight(
    val title: String,
    val description: String,
    val category: String
)
