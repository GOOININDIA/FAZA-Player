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
        TrainScheduleEntity::class,
        TrainLiveCacheEntity::class,
        TrainSearchHistoryEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class FazaDatabase : RoomDatabase() {
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun musicLibraryDao(): MusicLibraryDao
    abstract fun fazaTrainDao(): FazaTrainDao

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

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `train_saved_schedules` (
                        `trainNumber` TEXT NOT NULL,
                        `trainName` TEXT NOT NULL,
                        `trainType` TEXT NOT NULL,
                        `sourceCode` TEXT NOT NULL,
                        `sourceName` TEXT NOT NULL,
                        `destinationCode` TEXT NOT NULL,
                        `destinationName` TEXT NOT NULL,
                        `routeStationTokens` TEXT NOT NULL,
                        `scheduleJson` TEXT NOT NULL,
                        `isFavourite` INTEGER NOT NULL,
                        `isDownloaded` INTEGER NOT NULL,
                        `downloadedAtMillis` INTEGER NOT NULL,
                        `lastViewedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`trainNumber`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `train_live_cache` (
                        `trainNumber` TEXT NOT NULL,
                        `trainName` TEXT NOT NULL,
                        `trackingJson` TEXT NOT NULL,
                        `trustLevel` TEXT NOT NULL,
                        `lastUpdatedMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`trainNumber`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `train_search_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `query` TEXT NOT NULL,
                        `trainNumber` TEXT NOT NULL,
                        `trainName` TEXT NOT NULL,
                        `trainType` TEXT NOT NULL,
                        `sourceCode` TEXT NOT NULL,
                        `destinationCode` TEXT NOT NULL,
                        `searchedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `video_bookmarks`")
            }
        }

        fun getInstance(context: Context): FazaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FazaDatabase::class.java,
                    "faza_player_db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
