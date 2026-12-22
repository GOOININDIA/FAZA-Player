package com.example.music.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.music.model.MusicAlbum
import com.example.music.model.MusicArtist
import com.example.music.model.MusicFolder
import com.example.music.model.MusicPlaylist
import com.example.music.model.MusicTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class OfflineLibrarySnapshot(
    val tracks: List<MusicTrack> = emptyList(),
    val recentlyAdded: List<MusicTrack> = emptyList(),
    val albums: List<MusicAlbum> = emptyList(),
    val artists: List<MusicArtist> = emptyList(),
    val folders: List<MusicFolder> = emptyList(),
    val hasMediaPermission: Boolean = false
)

class OfflineMusicRepository(private val context: Context) {

    fun hasAudioPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun requiredAudioPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    suspend fun scanOfflineLibrary(safFolderUris: Set<String>): OfflineLibrarySnapshot =
        withContext(Dispatchers.IO) {
            val hasPerm = hasAudioPermission()
            val mediaTracks = if (hasPerm) scanMediaStoreTracks() else emptyList()
            val safResult = scanSafFolders(safFolderUris)

            // Deduplicate by normalized title+artist+duration or URI
            val seenKeys = mutableSetOf<String>()
            val combinedTracks = mutableListOf<MusicTrack>()
            (mediaTracks + safResult.tracks).forEach { track ->
                val dedupKey = if (track.durationMs > 0L) {
                    "${track.title.lowercase()}|${track.artist.lowercase()}|${track.durationMs / 1000L}"
                } else {
                    track.uriString
                }
                if (seenKeys.add(dedupKey)) {
                    combinedTracks.add(track)
                }
            }

            val recentlyAdded = combinedTracks.sortedByDescending { it.dateAddedSec }.take(30)
            val albums = groupAlbums(combinedTracks)
            val artists = groupArtists(combinedTracks, albums)
            val folders = buildFolders(combinedTracks, safResult.folders)

            OfflineLibrarySnapshot(
                tracks = combinedTracks.sortedBy { it.title.lowercase() },
                recentlyAdded = recentlyAdded,
                albums = albums,
                artists = artists,
                folders = folders,
                hasMediaPermission = hasPerm
            )
        }

    private fun scanMediaStoreTracks(): List<MusicTrack> {
        val list = mutableListOf<MusicTrack>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATA
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 10000"

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val displayCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val addedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val rawTitle = if (titleCol >= 0) cursor.getString(titleCol) else null
                    val rawDisplay = if (displayCol >= 0) cursor.getString(displayCol) else null
                    val title = rawTitle?.trim()?.takeIf { it.isNotBlank() }
                        ?: rawDisplay?.substringBeforeLast('.')?.trim()
                        ?: "Unknown Track"
                    val rawArtist = if (artistCol >= 0) cursor.getString(artistCol) else null
                    val artist = rawArtist?.trim()?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Unknown Artist"
                    val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol) else null
                    val album = rawAlbum?.trim()?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Unknown Album"
                    val duration = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else -1L
                    val dateAdded = if (addedCol >= 0) cursor.getLong(addedCol).coerceAtLeast(0L) else 0L
                    val dataPath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""

                    val parentFile = if (dataPath.isNotBlank()) File(dataPath).parentFile else null
                    val folderPath = parentFile?.absolutePath ?: "/Music"
                    val folderName = parentFile?.name?.takeIf { it.isNotBlank() } ?: "Music"

                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val artworkUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId
                        ).toString()
                    } else null

                    list.add(
                        MusicTrack(
                            id = "local_$id",
                            title = title,
                            artist = artist,
                            album = album,
                            uriString = uri.toString(),
                            durationMs = duration,
                            artworkUri = artworkUri,
                            isOnline = false,
                            dateAddedSec = dateAdded,
                            folderPath = folderPath,
                            folderName = folderName,
                            albumId = if (albumId > 0L) "local_album_$albumId" else "local_album_${album.lowercase()}",
                            artistId = "local_artist_${artist.lowercase()}"
                        )
                    )
                }
            }
        }
        return list
    }

    private data class SafScanResult(
        val tracks: List<MusicTrack>,
        val folders: List<MusicFolder>
    )

    private fun scanSafFolders(safFolderUris: Set<String>): SafScanResult {
        if (safFolderUris.isEmpty()) return SafScanResult(emptyList(), emptyList())
        val tracks = mutableListOf<MusicTrack>()
        val folders = mutableListOf<MusicFolder>()

        safFolderUris.forEach { uriStr ->
            val treeUri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return@forEach
            val docTree = runCatching { DocumentFile.fromTreeUri(context, treeUri) }.getOrNull() ?: return@forEach
            if (!docTree.exists() || !docTree.canRead()) return@forEach

            val folderName = docTree.name?.takeIf { it.isNotBlank() } ?: "Music Folder"
            val folderTracks = mutableListOf<MusicTrack>()
            collectAudioDocuments(docTree, folderName, uriStr, folderTracks, depth = 0)
            tracks.addAll(folderTracks)
            folders.add(
                MusicFolder(
                    path = uriStr,
                    name = folderName,
                    artworkUri = folderTracks.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                    trackCount = folderTracks.size,
                    isSafFolder = true,
                    safTreeUri = uriStr,
                    tracks = folderTracks
                )
            )
        }
        return SafScanResult(tracks, folders)
    }

    private fun collectAudioDocuments(
        dir: DocumentFile,
        folderName: String,
        treeUriStr: String,
        out: MutableList<MusicTrack>,
        depth: Int
    ) {
        if (depth > 3) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (doc in children) {
            if (doc.isDirectory) {
                collectAudioDocuments(doc, doc.name ?: folderName, treeUriStr, out, depth + 1)
            } else if (doc.isFile && isAudioDocument(doc)) {
                val displayName = doc.name?.substringBeforeLast('.')?.trim().orEmpty().ifBlank { "Audio Track" }
                val docUri = doc.uri.toString()
                out.add(
                    MusicTrack(
                        id = "saf_${docUri.hashCode()}",
                        title = displayName,
                        artist = folderName,
                        album = folderName,
                        uriString = docUri,
                        durationMs = 0L,
                        artworkUri = null,
                        isOnline = false,
                        dateAddedSec = doc.lastModified() / 1000L,
                        folderPath = treeUriStr,
                        folderName = folderName,
                        albumId = "local_album_${folderName.lowercase()}",
                        artistId = "local_artist_${folderName.lowercase()}"
                    )
                )
            }
        }
    }

    private fun isAudioDocument(doc: DocumentFile): Boolean {
        val mime = doc.type?.lowercase().orEmpty()
        if (mime.startsWith("audio/")) return true
        val name = doc.name?.lowercase().orEmpty()
        return name.endsWith(".mp3") ||
            name.endsWith(".m4a") ||
            name.endsWith(".flac") ||
            name.endsWith(".wav") ||
            name.endsWith(".ogg") ||
            name.endsWith(".aac") ||
            name.endsWith(".opus") ||
            name.endsWith(".wma")
    }

    private fun groupAlbums(tracks: List<MusicTrack>): List<MusicAlbum> {
        return tracks
            .groupBy { it.albumId.ifBlank { "local_album_${it.album.lowercase()}" } }
            .map { (albumId, albumTracks) ->
                val sorted = albumTracks.sortedBy { it.title.lowercase() }
                val first = sorted.first()
                MusicAlbum(
                    id = albumId,
                    title = first.album,
                    artist = sorted.map { it.artist }.distinct().let { artists ->
                        if (artists.size == 1) artists.first() else "Various Artists"
                    },
                    artworkUri = sorted.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                    trackCount = sorted.size,
                    isOnline = false,
                    tracks = sorted
                )
            }
            .sortedBy { it.title.lowercase() }
    }

    private fun groupArtists(tracks: List<MusicTrack>, albums: List<MusicAlbum>): List<MusicArtist> {
        return tracks
            .groupBy { it.artist.lowercase() }
            .map { (_, artistTracks) ->
                val sorted = artistTracks.sortedBy { it.title.lowercase() }
                val displayName = sorted.first().artist
                val artistAlbums = albums.filter { album ->
                    album.tracks.any { it.artist.equals(displayName, ignoreCase = true) }
                }
                MusicArtist(
                    id = "local_artist_${displayName.lowercase()}",
                    name = displayName,
                    artworkUri = sorted.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                    trackCount = sorted.size,
                    albumCount = artistAlbums.size,
                    isOnline = false,
                    tracks = sorted,
                    albums = artistAlbums
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    private fun buildFolders(
        tracks: List<MusicTrack>,
        safFolders: List<MusicFolder>
    ): List<MusicFolder> {
        val safPaths = safFolders.map { it.path }.toSet()
        val mediaFolders = tracks
            .filter { it.folderPath !in safPaths }
            .groupBy { it.folderPath }
            .map { (path, folderTracks) ->
                val sorted = folderTracks.sortedBy { it.title.lowercase() }
                MusicFolder(
                    path = path,
                    name = sorted.first().folderName.ifBlank { File(path).name.ifBlank { "Music" } },
                    artworkUri = sorted.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                    trackCount = sorted.size,
                    isSafFolder = false,
                    tracks = sorted
                )
            }
        return (safFolders + mediaFolders).sortedBy { it.name.lowercase() }
    }

    fun buildRecommendedPlaylists(
        allOfflineTracks: List<MusicTrack>,
        recentlyPlayedOffline: List<MusicTrack>,
        mostPlayedOffline: List<MusicTrack>,
        favoriteIds: Set<String>
    ): List<MusicPlaylist> {
        if (allOfflineTracks.isEmpty()) return emptyList()
        val list = mutableListOf<MusicPlaylist>()

        val favorites = allOfflineTracks.filter { it.id in favoriteIds }
        if (favorites.isNotEmpty()) {
            list.add(
                MusicPlaylist(
                    id = "offline_pl_fav",
                    name = "Favourite Songs",
                    subtitle = "${favorites.size} songs you loved",
                    coverEmoji = "❤️",
                    artworkUri = favorites.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                    tracks = favorites
                )
            )
        }

        if (mostPlayedOffline.isNotEmpty()) {
            list.add(
                MusicPlaylist(
                    id = "offline_pl_heavy",
                    name = "On Repeat",
                    subtitle = "Your top local tracks",
                    coverEmoji = "🔥",
                    artworkUri = mostPlayedOffline.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                    tracks = mostPlayedOffline.take(25)
                )
            )
        }

        if (recentlyPlayedOffline.isNotEmpty()) {
            list.add(
                MusicPlaylist(
                    id = "offline_pl_recent",
                    name = "Jump Back In",
                    subtitle = "Inspired by recent listening",
                    coverEmoji = "🕒",
                    artworkUri = recentlyPlayedOffline.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                    tracks = recentlyPlayedOffline.take(20)
                )
            )
        }

        val fresh = allOfflineTracks.sortedByDescending { it.dateAddedSec }.take(25)
        if (fresh.isNotEmpty()) {
            list.add(
                MusicPlaylist(
                    id = "offline_pl_fresh",
                    name = "Fresh Additions",
                    subtitle = "Recently added to device",
                    coverEmoji = "✨",
                    artworkUri = fresh.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                    tracks = fresh
                )
            )
        }

        val topArtistGroup = allOfflineTracks
            .groupBy { it.artist }
            .entries
            .filter { it.key != "Unknown Artist" && it.value.size >= 2 }
            .maxByOrNull { it.value.size }
        if (topArtistGroup != null) {
            list.add(
                MusicPlaylist(
                    id = "offline_pl_artist_mix",
                    name = "${topArtistGroup.key} Mix",
                    subtitle = "${topArtistGroup.value.size} local tracks",
                    coverEmoji = "🎤",
                    artworkUri = topArtistGroup.value.firstOrNull { !it.artworkUri.isNullOrBlank() }?.artworkUri,
                    tracks = topArtistGroup.value
                )
            )
        }

        return list
    }
}
