package com.example.music.model

import androidx.compose.runtime.Immutable

enum class MusicMode(val storageKey: String) {
    ONLINE("online"),
    OFFLINE("offline");

    companion object {
        fun fromKey(key: String?): MusicMode =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: ONLINE
    }
}

enum class OfflineMusicTab {
    HOME,
    ALBUM,
    ARTIST,
    FOLDER
}

enum class OnlineMusicTab {
    HOME,
    ALBUM,
    ARTIST,
    SEARCH,
    LIBRARY
}

enum class AudioQualityOption(val storageKey: String, val label: String, val description: String) {
    AUTO("auto", "Auto", "Adapts to your network & device"),
    STANDARD("standard", "Standard", "Balanced playback & data usage"),
    HIGH("high", "High", "Best available audio clarity")
}

val EQ_BAND_FREQUENCIES_HZ = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
val EQ_BAND_LABELS = listOf("31 Hz", "62 Hz", "125 Hz", "250 Hz", "500 Hz", "1 kHz", "2 kHz", "4 kHz", "8 kHz", "16 kHz")
const val EQ_MIN_DB = -12
const val EQ_MAX_DB = 12

enum class MusicEqPreset(
    val storageKey: String,
    val label: String,
    val dbValues: List<Int>
) {
    NORMAL("normal", "Normal", listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)),
    BASS_BOOST("bass_boost", "Bass Boost", listOf(8, 7, 5, 3, 1, 0, 0, 0, 1, 1)),
    TREBLE_BOOST("treble_boost", "Treble Boost", listOf(0, 0, 0, 0, 1, 2, 4, 6, 8, 9)),
    VOCAL("vocal", "Vocal", listOf(-2, -2, -1, 1, 4, 6, 5, 2, 0, -1)),
    ROCK("rock", "Rock", listOf(6, 5, 3, 0, -2, -1, 2, 4, 6, 7)),
    POP("pop", "Pop", listOf(-1, 1, 3, 4, 3, 1, 0, 1, 3, 4)),
    JAZZ("jazz", "Jazz", listOf(4, 3, 1, 2, -1, -1, 0, 2, 4, 5)),
    CLASSICAL("classical", "Classical", listOf(5, 4, 2, 0, -1, -1, 0, 2, 4, 6)),
    DANCE("dance", "Dance", listOf(7, 6, 4, 1, 0, 1, 3, 5, 6, 5)),
    HIP_HOP("hip_hop", "Hip-Hop", listOf(8, 7, 5, 2, -1, -1, 1, 2, 4, 5)),
    ACOUSTIC("acoustic", "Acoustic", listOf(3, 3, 2, 0, 2, 2, 3, 4, 3, 2)),
    CUSTOM("custom", "Custom", listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0));

    companion object {
        fun fromKey(key: String?): MusicEqPreset {
            if (key.equals("flat", ignoreCase = true)) return NORMAL
            return entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: NORMAL
        }
    }
}

@Immutable
data class AudioEffectsSupport(
    val equalizerSupported: Boolean = false,
    val bassBoostSupported: Boolean = false,
    val virtualizerSupported: Boolean = false,
    val loudnessSupported: Boolean = false,
    val hardwareBandCount: Int = 0,
    val balanceSupported: Boolean = true
)

@Immutable
data class MusicCountry(
    val code: String,
    val name: String,
    val flag: String
)

@Immutable
data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val uriString: String,
    val durationMs: Long,
    val artworkUri: String? = null,
    val isOnline: Boolean = false,
    val isFavorite: Boolean = false,
    val dateAddedSec: Long = 0L,
    val folderPath: String = "",
    val folderName: String = "",
    val albumId: String = "",
    val artistId: String = "",
    val isPreview: Boolean = false,
    val releaseDate: String? = null,
    val genre: String? = null,
    val trackNumber: Int = 0,
    val playCount: Int = 0,
    val lastPlayedAtMs: Long = 0L,
    val audioQualityLabel: String? = null,
    val sourceProviderId: String = "",
    val isDownloadable: Boolean = false
)

@Immutable
data class MusicAlbum(
    val id: String,
    val title: String,
    val artist: String,
    val artworkUri: String? = null,
    val trackCount: Int = 0,
    val isOnline: Boolean = false,
    val tracks: List<MusicTrack> = emptyList(),
    val releaseDate: String? = null,
    val genre: String? = null
)

@Immutable
data class MusicArtist(
    val id: String,
    val name: String,
    val artworkUri: String? = null,
    val trackCount: Int = 0,
    val albumCount: Int = 0,
    val genre: String? = null,
    val isOnline: Boolean = false,
    val tracks: List<MusicTrack> = emptyList(),
    val albums: List<MusicAlbum> = emptyList()
)

@Immutable
data class MusicFolder(
    val path: String,
    val name: String,
    val artworkUri: String? = null,
    val trackCount: Int = 0,
    val isSafFolder: Boolean = false,
    val safTreeUri: String? = null,
    val tracks: List<MusicTrack> = emptyList()
)

@Immutable
data class MusicPlaylist(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val coverEmoji: String = "♪",
    val artworkUri: String? = null,
    val tracks: List<MusicTrack> = emptyList()
)

@Immutable
data class MusicSettings(
    val defaultMode: MusicMode = MusicMode.ONLINE,
    val countryCode: String = "IN",
    val audioQuality: AudioQualityOption = AudioQualityOption.AUTO,
    val backgroundPlaybackEnabled: Boolean = true,
    val eqEnabled: Boolean = false,
    val eqPreset: MusicEqPreset = MusicEqPreset.NORMAL,
    val eqBandLevels: List<Int> = List(10) { 0 },
    val eqBassBoostStrength: Int = 0,     // 0..1000
    val eqVirtualizerStrength: Int = 0,   // 0..1000
    val eqBalance: Float = 0f,            // -1f (Left) .. 0f (Center) .. +1f (Right)
    val eqPreampDb: Float = 0f            // -12f .. +12f dB
)

@Immutable
data class OnlineHomeContent(
    val countryCode: String = "IN",
    val trendingSongs: List<MusicTrack> = emptyList(),
    val popularAlbums: List<MusicAlbum> = emptyList(),
    val recommendedArtists: List<MusicArtist> = emptyList(),
    val fetchedAtMs: Long = 0L,
    val isFromCache: Boolean = false
)

sealed interface OnlineLoadState {
    data object Idle : OnlineLoadState
    data object Loading : OnlineLoadState
    data class Success(val isFromCache: Boolean = false) : OnlineLoadState
    data class Error(val message: String, val isOffline: Boolean = false) : OnlineLoadState
}

enum class MusicRepeatMode {
    OFF,
    ALL,
    ONE
}

@Immutable
data class MusicSearchResults(
    val query: String = "",
    val songs: List<MusicTrack> = emptyList(),
    val albums: List<MusicAlbum> = emptyList(),
    val artists: List<MusicArtist> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@Immutable
data class MusicEqualizerBandInfo(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int,
    val minLevelMb: Int,
    val maxLevelMb: Int
)

enum class MusicTrackDownloadStatus {
    DOWNLOADING,
    COMPLETED,
    FAILED
}

@Immutable
data class MusicDownloadProgress(
    val trackId: String,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val speedBytesPerSec: Long = 0L,
    val status: MusicTrackDownloadStatus = MusicTrackDownloadStatus.DOWNLOADING,
    val errorMessage: String? = null
) {
    val fraction: Float?
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
}

