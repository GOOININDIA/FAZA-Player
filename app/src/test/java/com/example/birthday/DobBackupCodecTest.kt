package com.example.birthday

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DobBackupCodecTest {

    private val today = LocalDob(year = 2026, month = 12, day = 27)

    @Test
    fun encodeAndDecode_roundTripsProfileNameAndDob() {
        val original = DobBackupPayload(
            displayName = "Rajbir Singh",
            dobIso = "1997-08-15",
            changesUsed = 2,
            lastBirthdayCelebratedYear = 2026,
            exportedAtMs = 1_766_850_000_000L
        )
        val encoded = DobBackupCodec.encode(original)
        val decoded = DobBackupCodec.decode(encoded, today)

        assertTrue(decoded is DobRestoreResult.Valid)
        val payload = (decoded as DobRestoreResult.Valid).payload
        assertEquals("Rajbir Singh", payload.displayName)
        assertEquals(original.dobIso, payload.dobIso)
        assertEquals(original.changesUsed, payload.changesUsed)
        assertEquals(original.lastBirthdayCelebratedYear, payload.lastBirthdayCelebratedYear)
        assertEquals(original.exportedAtMs, payload.exportedAtMs)
    }

    @Test
    fun encodeAndDecode_allowsNameOnlyWithoutDob() {
        val original = DobBackupPayload(
            displayName = "FAZA Listener",
            dobIso = null,
            changesUsed = 0,
            lastBirthdayCelebratedYear = 0,
            exportedAtMs = 1_766_850_000_000L
        )
        val encoded = DobBackupCodec.encode(original)
        val decoded = DobBackupCodec.decode(encoded, today)

        assertTrue(decoded is DobRestoreResult.Valid)
        val payload = (decoded as DobRestoreResult.Valid).payload
        assertEquals("FAZA Listener", payload.displayName)
        assertNull(payload.dobIso)
    }

    @Test
    fun decode_rejectsTamperedNameOrChangeCounter() {
        val original = DobBackupPayload(
            displayName = "Rajbir",
            dobIso = "1997-08-15",
            changesUsed = 4,
            lastBirthdayCelebratedYear = 2025,
            exportedAtMs = 1_766_850_000_000L
        )
        val encoded = DobBackupCodec.encode(original)
        assertTrue(
            DobBackupCodec.decode(
                encoded.replace("\"changesUsed\": 4", "\"changesUsed\": 0"),
                today
            ) is DobRestoreResult.Error
        )
        assertTrue(
            DobBackupCodec.decode(
                encoded.replace("\"displayName\": \"Rajbir\"", "\"displayName\": \"Hacker\""),
                today
            ) is DobRestoreResult.Error
        )
    }

    @Test
    fun decode_supportsLegacyV1DobBackup() {
        val exportedAt = 1_766_850_000_000L
        val checksum = DobBackupCodec.computeLegacyDobChecksum(
            version = 1,
            dobIso = "1998-03-10",
            changesUsed = 3,
            lastCelebratedYear = 2026,
            exportedAtMs = exportedAt
        )
        val legacyJson = JSONObject().apply {
            put("app", "FAZA")
            put("type", "dob_device_backup")
            put("version", 1)
            put("dobIso", "1998-03-10")
            put("changesUsed", 3)
            put("lastBirthdayCelebratedYear", 2026)
            put("exportedAtMs", exportedAt)
            put("checksum", checksum)
        }.toString()

        val decoded = DobBackupCodec.decode(legacyJson, today)
        assertTrue(decoded is DobRestoreResult.Valid)
        val payload = (decoded as DobRestoreResult.Valid).payload
        assertNull(payload.displayName)
        assertEquals("1998-03-10", payload.dobIso)
        assertEquals(3, payload.changesUsed)
    }

    @Test
    fun decode_rejectsMalformedOrFutureDob() {
        assertTrue(DobBackupCodec.decode("", today) is DobRestoreResult.Error)
        assertTrue(DobBackupCodec.decode("not json", today) is DobRestoreResult.Error)
        assertTrue(DobBackupCodec.decode("""{"type":"other"}""", today) is DobRestoreResult.Error)

        val futurePayload = DobBackupPayload(
            displayName = "Test",
            dobIso = "2027-01-01",
            changesUsed = 0,
            lastBirthdayCelebratedYear = 0,
            exportedAtMs = 1_766_850_000_000L
        )
        assertTrue(DobBackupCodec.decode(DobBackupCodec.encode(futurePayload), today) is DobRestoreResult.Error)
    }

    @Test
    fun mergeChangesUsed_neverLowersExistingCount() {
        assertEquals(4, DobBackupCodec.mergeChangesUsed(currentChangesUsed = 4, backupChangesUsed = 1))
        assertEquals(5, DobBackupCodec.mergeChangesUsed(currentChangesUsed = 2, backupChangesUsed = 5))
        assertEquals(5, DobBackupCodec.mergeChangesUsed(currentChangesUsed = 5, backupChangesUsed = 0))
    }
}
