package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlaybackHistoryEntity::class,
        MusicRecentEntity::class,
        MusicPlaylistEntity::class,
        MusicPlaylistItemEntity::class,
        VideoBookmarkEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class FazaDatabase : RoomDatabase() {
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun musicLibraryDao(): MusicLibraryDao
    abstract fun videoBookmarkDao(): VideoBookmarkDao

    companion object {
        @Volatile
        private var INSTANCE: FazaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `music_recent_songs` (
                        `uriString` TEXT NOT NULL,
                        `trackId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `album` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `dateAddedSeconds` INTEGER NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `artworkUriString` TEXT,
                        `lastPlayedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`uriString`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `music_playlists` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `music_playlist_items` (
                        `playlistId` INTEGER NOT NULL,
                        `uriString` TEXT NOT NULL,
                        `trackId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `album` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `dateAddedSeconds` INTEGER NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `artworkUriString` TEXT,
                        `addedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`playlistId`, `uriString`),
                        FOREIGN KEY(`playlistId`) REFERENCES `music_playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_music_playlist_items_playlistId` ON `music_playlist_items` (`playlistId`)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `video_bookmarks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `uriString` TEXT NOT NULL,
                        `videoTitle` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `folderName` TEXT NOT NULL,
                        `positionMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_video_bookmarks_uriString` ON `video_bookmarks` (`uriString`)"
                )
            }
        }

        fun getInstance(context: Context): FazaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FazaDatabase::class.java,
                    "faza_player_db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
