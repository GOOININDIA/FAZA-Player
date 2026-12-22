package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FazaDatabase
import com.example.data.local.PlaybackHistoryEntity
import com.example.data.local.startOfLocalDayMillis
import java.util.Calendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProfileDailyResetTest {

    private lateinit var context: Context
    private lateinit var db: FazaDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, FazaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun startOfLocalDayMillis_isExactLocalMidnight() {
        val midnightMs = startOfLocalDayMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = midnightMs }
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertEquals(0, cal.get(Calendar.SECOND))
        assertEquals(0, cal.get(Calendar.MILLISECOND))
        assertTrue(midnightMs <= System.currentTimeMillis())
    }

    @Test
    fun observeWatchedCountSince_resetsToZeroAfterMidnightWhileKeepingHistory() = runBlocking {
        val historyDao = db.playbackHistoryDao()
        val todayMidnightMs = startOfLocalDayMillis()
        val yesterdayNightMs = todayMidnightMs - 60_000L // 11:59 PM yesterday

        historyDao.upsert(
            PlaybackHistoryEntity(
                uriString = "content://media/external/video/media/1",
                title = "Yesterday Clip",
                displayName = "yesterday.mp4",
                folderName = "Movies",
                durationMs = 120_000L,
                lastPositionMs = 45_000L,
                lastPlayedAtMs = yesterdayNightMs,
                playCount = 1,
                sizeBytes = 1024L
            )
        )

        // All-time playback history still keeps the entry for resume,
        // while today's "Videos watched" count resets to 0 after 12:00 AM.
        assertEquals(1, historyDao.observeWatchedCount().first())
        assertEquals(0, historyDao.observeWatchedCountSince(todayMidnightMs).first())

        // Watching a video after 12:00 AM today increments today's count to 1.
        historyDao.upsert(
            PlaybackHistoryEntity(
                uriString = "content://media/external/video/media/2",
                title = "Today Clip",
                displayName = "today.mp4",
                folderName = "Movies",
                durationMs = 90_000L,
                lastPositionMs = 10_000L,
                lastPlayedAtMs = todayMidnightMs + 5_000L,
                playCount = 1,
                sizeBytes = 2048L
            )
        )

        assertEquals(2, historyDao.observeWatchedCount().first())
        assertEquals(1, historyDao.observeWatchedCountSince(todayMidnightMs).first())
    }
}
