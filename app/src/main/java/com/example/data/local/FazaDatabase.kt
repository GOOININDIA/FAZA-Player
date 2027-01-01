package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import com.example.ai.data.FazaAiDao
import com.example.ai.data.FazaAiMessageEntity
import com.example.ai.data.FazaAiSessionEntity
import com.example.browser.data.BrowserAdBlockRuleDao
import com.example.browser.data.BrowserAdBlockRuleEntity
import com.example.browser.data.BrowserBookmarkDao
import com.example.browser.data.BrowserBookmarkEntity
import com.example.browser.data.BrowserDownloadDao
import com.example.browser.data.BrowserDownloadEntity
import com.example.browser.data.BrowserHistoryDao
import com.example.browser.data.BrowserHistoryEntity
import com.example.editz.data.EditzProjectDao
import com.example.editz.data.EditzProjectEntity
import com.example.qr.data.QrHistoryDao
import com.example.qr.data.QrHistoryEntity

@Database(
    entities = [
        PlaybackHistoryEntity::class,
        EditzProjectEntity::class,
        QrHistoryEntity::class,
        BrowserBookmarkEntity::class,
        BrowserHistoryEntity::class,
        BrowserDownloadEntity::class,
        BrowserAdBlockRuleEntity::class,
        FazaAiSessionEntity::class,
        FazaAiMessageEntity::class
    ],
    version = 12,
    exportSchema = false
)
abstract class FazaDatabase : RoomDatabase() {
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun editzProjectDao(): EditzProjectDao
    abstract fun qrHistoryDao(): QrHistoryDao
    abstract fun browserBookmarkDao(): BrowserBookmarkDao
    abstract fun browserHistoryDao(): BrowserHistoryDao
    abstract fun browserDownloadDao(): BrowserDownloadDao
    abstract fun browserAdBlockRuleDao(): BrowserAdBlockRuleDao
    abstract fun fazaAiDao(): FazaAiDao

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

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `train_saved_schedules`")
                db.execSQL("DROP TABLE IF EXISTS `train_live_cache`")
                db.execSQL("DROP TABLE IF EXISTS `train_search_history`")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `editz_projects` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `baseImagePath` TEXT,
                        `layerCount` INTEGER NOT NULL,
                        `projectJson` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        `isLastActive` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `qr_scan_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `rawValue` TEXT NOT NULL,
                        `displayValue` TEXT NOT NULL,
                        `formatName` TEXT NOT NULL,
                        `contentTypeName` TEXT NOT NULL,
                        `sourceName` TEXT NOT NULL,
                        `scannedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `browser_bookmarks` (
                        `url` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`url`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `browser_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `url` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `visitedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `browser_downloads` (
                        `id` TEXT NOT NULL,
                        `url` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `totalBytes` INTEGER NOT NULL,
                        `downloadedBytes` INTEGER NOT NULL,
                        `statusName` TEXT NOT NULL,
                        `localUriString` TEXT,
                        `stagingPath` TEXT,
                        `displayFolder` TEXT NOT NULL,
                        `errorMessage` TEXT,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `browser_ad_block_rules` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `typeName` TEXT NOT NULL,
                        `pattern` TEXT NOT NULL,
                        `targetDomain` TEXT NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `music_playlist_items`")
                db.execSQL("DROP TABLE IF EXISTS `music_playlists`")
                db.execSQL("DROP TABLE IF EXISTS `music_recent_songs`")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `faza_ai_sessions` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `modeId` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        `previewText` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `faza_ai_messages` (
                        `id` TEXT NOT NULL,
                        `sessionId` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `isError` INTEGER NOT NULL,
                        `stoppedByUser` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`sessionId`) REFERENCES `faza_ai_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_faza_ai_messages_sessionId` ON `faza_ai_messages` (`sessionId`)"
                )
            }
        }

        fun getInstance(context: Context): FazaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FazaDatabase::class.java,
                    "faza_player_db"
                ).addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                    MIGRATION_11_12
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
