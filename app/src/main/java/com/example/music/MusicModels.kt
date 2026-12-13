package com.example.music

import androidx.compose.runtime.Immutable

enum class MusicSortOption(val label: String) {
    NAME("Name (A–Z)"),
    ARTIST("Artist"),
    DATE("Date Added")
}

enum class MusicRepeatMode(val label: String) {
    OFF("Repeat Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

enum class MusicLibraryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    FOLDER("Folder"),
    RECENT("Recent"),
    PLAYLISTS("Playlists"),
    SETTINGS("Settings")
}

@Immutable
data class MusicTrack(
    val id: String,
    val uriString: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val dateAddedSeconds: Long,
    val sizeBytes: Long,
    val mimeType: String = "audio/*",
    val artworkUriString: String? = null,
    val folderName: String = "Device Storage",
    val folderPath: String = "Device Storage"
)

@Immutable
data class MusicAlbumGroup(
    val id: String,
    val name: String,
    val artist: String,
    val artworkUriString: String?,
    val tracks: List<MusicTrack>
)

@Immutable
data class MusicFolderGroup(
    val id: String,
    val name: String,
    val path: String,
    val tracks: List<MusicTrack>
)

@Immutable
data class MusicPlaylistWithTracks(
    val id: Long,
    val name: String,
    val createdAtMs: Long,
    val tracks: List<MusicTrack>
)

@Immutable
data class MusicPlaybackState(
    val currentTrack: MusicTrack? = null,
    val queue: List<MusicTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: MusicRepeatMode = MusicRepeatMode.OFF
) {
    val hasActiveTrack: Boolean
        get() = currentTrack != null
}

enum class MusicEqPreset(
    val label: String,
    val bandGainsDb: List<Float>
) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("Bass Boost", listOf(6f, 4f, 0f, 1f, 2f)),
    VOCAL_BOOST("Vocal", listOf(-2f, 1f, 4f, 3f, 0f)),
    POP("Pop", listOf(-1f, 2f, 4f, 2f, -1f)),
    ROCK("Rock", listOf(4f, 2f, -1f, 3f, 4f)),
    JAZZ("Jazz", listOf(3f, 1f, -1f, 2f, 3f)),
    CLASSICAL("Classical", listOf(4f, 2f, 0f, 2f, 4f)),
    CINEMA("Cinema", listOf(5f, 3f, 0f, 2f, 4f)),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f))
}

@Immutable
data class MusicEqBandSpec(
    val index: Int,
    val freqLabel: String,
    val roleLabel: String
)

val DEFAULT_MUSIC_EQ_BANDS: List<MusicEqBandSpec> = listOf(
    MusicEqBandSpec(0, "60Hz", "Sub Bass"),
    MusicEqBandSpec(1, "230Hz", "Bass"),
    MusicEqBandSpec(2, "910Hz", "Mid"),
    MusicEqBandSpec(3, "3.6kHz", "Presence"),
    MusicEqBandSpec(4, "14kHz", "Treble")
)

@Immutable
data class MusicPlayerSettings(
    val crossfadeSeconds: Int = 0,
    val fadeOnPausePlay: Boolean = true,
    val skipSilenceEnabled: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val equalizerEnabled: Boolean = false,
    val equalizerPreset: MusicEqPreset = MusicEqPreset.FLAT,
    val customEqBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoostPercent: Int = 0,
    val pauseOnHeadsetDisconnect: Boolean = true,
    val minTrackDurationSeconds: Int = 0,
    val defaultSortOption: MusicSortOption = MusicSortOption.NAME,
    val continueAudioPlaying: Boolean = true,
    val continueAudioDuringCall: Boolean = false
) {
    val activeEqBandsDb: List<Float>
        get() {
            val raw = if (equalizerPreset == MusicEqPreset.CUSTOM) {
                customEqBandsDb
            } else {
                equalizerPreset.bandGainsDb
            }
            return List(5) { idx -> raw.getOrElse(idx) { 0f }.coerceIn(-12f, 12f) }
        }
}

