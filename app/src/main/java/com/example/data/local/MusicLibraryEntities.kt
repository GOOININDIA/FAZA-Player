package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "music_recent_songs")
data class MusicRecentEntity(
    @PrimaryKey val uriString: String,
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val dateAddedSeconds: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val artworkUriString: String?,
    val lastPlayedAtMs: Long
)

@Entity(tableName = "music_playlists")
data class MusicPlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAtMs: Long
)

@Entity(
    tableName = "music_playlist_items",
    primaryKeys = ["playlistId", "uriString"],
    foreignKeys = [
        ForeignKey(
            entity = MusicPlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["playlistId"])]
)
data class MusicPlaylistItemEntity(
    val playlistId: Long,
    val uriString: String,
    val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val dateAddedSeconds: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val artworkUriString: String?,
    val addedAtMs: Long
)

@Dao
interface MusicLibraryDao {

    @Query("SELECT * FROM music_recent_songs ORDER BY lastPlayedAtMs DESC LIMIT 50")
    fun observeRecentSongs(): Flow<List<MusicRecentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentSong(entity: MusicRecentEntity)

    @Query("DELETE FROM music_recent_songs")
    suspend fun clearRecentSongs()

    @Query("SELECT * FROM music_playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<MusicPlaylistEntity>>

    @Query("SELECT * FROM music_playlist_items ORDER BY addedAtMs ASC")
    fun observeAllPlaylistItems(): Flow<List<MusicPlaylistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: MusicPlaylistEntity): Long

    @Query("DELETE FROM music_playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addSongToPlaylist(item: MusicPlaylistItemEntity)

    @Query("DELETE FROM music_playlist_items WHERE playlistId = :playlistId AND uriString = :uriString")
    suspend fun removeSongFromPlaylist(playlistId: Long, uriString: String)
}
