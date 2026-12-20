package com.example.train

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FazaDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FazaTrainTest {

    private lateinit var db: FazaDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, FazaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `missing api key returns MissingApiKey cleanly without crashing`() = runBlocking {
        val client = FazaTrainApiClient(apiKeyProvider = { "FAZA_TRAIN_API_KEY_DEFAULT_VALUE" })
        assertFalse(client.isApiKeyConfigured())
        val result = client.fetchLiveTrainStatus("12301")
        assertTrue(result is TrainApiResult.MissingApiKey)
    }

    @Test
    fun `online live tracking parses status distances and caches offline safely`() = runBlocking {
        val sampleLiveJson = """
            {
              "status": true,
              "message": "Success",
              "data": {
                "train_number": "12301",
                "train_name": "Howrah - New Delhi Rajdhani Express",
                "current_station_code": "DDU",
                "current_station_name": "Pt. DD Upadhyaya Jn",
                "status_as_of": "Departed Pt. DD Upadhyaya Jn",
                "delay": 14,
                "speed": 118,
                "platform_number": "4",
                "distance_from_source": 661,
                "total_distance": 1447,
                "lat": 25.28,
                "lng": 83.1187,
                "previous_stations": [
                  { "station_code": "HWH", "station_name": "Howrah Jn" },
                  { "station_code": "GAYA", "station_name": "Gaya Jn" }
                ],
                "upcoming_stations": [
                  { "station_code": "PRYJ", "station_name": "Prayagraj Jn", "eta": "02:57", "etd": "02:59", "delay": 14, "platform_number": "1" },
                  { "station_code": "CNB", "station_name": "Kanpur Central", "eta": "05:04", "etd": "05:09", "delay": 14 },
                  { "station_code": "NDLS", "station_name": "New Delhi", "eta": "10:19", "delay": 14 }
                ]
              }
            }
        """.trimIndent()

        var httpCode = 200
        val fakeOkHttp = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(httpCode)
                    .message(if (httpCode == 200) "OK" else "Error")
                    .body(if (httpCode == 200) sampleLiveJson.toResponseBody() else "{}".toResponseBody())
                    .build()
            }
            .build()

        val client = FazaTrainApiClient(
            client = fakeOkHttp,
            apiKeyProvider = { "test-valid-key" }
        )
        val repo = FazaTrainRepository(db.fazaTrainDao(), client)

        // 1. Online load succeeds with CONFIRMED_LIVE
        val onlineState = repo.loadTrainDashboard(
            trainNumber = "12301",
            isOnline = true,
            recordSearchQuery = "12301"
        ) as TrainTrackingUiState.Ready
        val live = onlineState.tracking
        assertNotNull(live)
        assertEquals(DataSourceTrust.CONFIRMED_LIVE, live!!.trustLevel)
        assertEquals("DDU", live.currentStationCode)
        assertEquals("GAYA", live.previousStationCode)
        assertEquals("PRYJ", live.nextStationCode)
        assertEquals(14, live.delayMinutes)
        assertEquals(118, live.speedKmh)
        assertEquals("4", live.platformNumber)
        assertEquals(661.0, live.coveredDistanceKm, 0.1)
        assertEquals(786.0, live.remainingDistanceKm, 0.1)

        // 2. Network switches to OFFLINE -> returns CACHED_OFFLINE (never CONFIRMED_LIVE)
        val offlineState = repo.loadTrainDashboard(
            trainNumber = "12301",
            isOnline = false
        ) as TrainTrackingUiState.Ready
        val cached = offlineState.tracking
        assertNotNull(cached)
        assertEquals(DataSourceTrust.CACHED_OFFLINE, cached!!.trustLevel)
        assertTrue(cached.lastUpdatedMillis > 0L)
        assertNotNull(offlineState.noticeMessage)

        // 3. Network restores + API hits 429 rate limit -> gracefully falls back to cache with notice
        httpCode = 429
        val rateLimitedState = repo.loadTrainDashboard(
            trainNumber = "12301",
            isOnline = true
        ) as TrainTrackingUiState.Ready
        assertEquals(DataSourceTrust.CACHED_OFFLINE, rateLimitedState.tracking?.trustLevel)
        assertTrue(rateLimitedState.noticeMessage?.contains("rate limit", ignoreCase = true) == true)
    }

    @Test
    fun `offline favourites downloaded schedules and between-stations search work without network`() = runBlocking {
        val repo = FazaTrainRepository(
            dao = db.fazaTrainDao(),
            apiClient = FazaTrainApiClient(apiKeyProvider = { "" })
        )

        val ready = repo.loadTrainDashboard("12951", isOnline = false, recordSearchQuery = "12951") as TrainTrackingUiState.Ready
        val favUpdated = repo.toggleFavourite(ready.schedule)
        val dlUpdated = repo.toggleDownloadedOffline(favUpdated)
        assertTrue(dlUpdated.isFavourite)
        assertTrue(dlUpdated.isDownloadedOffline)

        val favs = repo.observeFavouriteTrains().first()
        val downloaded = repo.observeDownloadedTrains().first()
        val recents = repo.observeRecentSearches().first()
        assertEquals(1, favs.size)
        assertEquals("12951", favs.first().trainNumber)
        assertEquals(1, downloaded.size)
        assertEquals(1, recents.size)

        val offlineByNum = repo.searchTrains("12951", isOnline = false)
        assertTrue(offlineByNum.results.any { it.trainNumber == "12951" })

        val between = repo.searchTrainsBetweenStations("HWH", "NDLS", isOnline = false)
        assertTrue(between.results.any { it.trainNumber == "12301" })
    }
}
