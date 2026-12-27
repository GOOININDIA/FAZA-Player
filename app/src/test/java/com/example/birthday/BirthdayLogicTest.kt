package com.example.birthday

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BirthdayLogicTest {

    private val today = LocalDob(year = 2026, month = 12, day = 27)

    @Test
    fun firstEntry_doesNotCountAsModification() {
        val result = BirthdayLogic.evaluateDobChange(
            currentDobIso = null,
            currentChangesUsed = 0,
            newDobIso = "1998-05-14",
            today = today
        )
        assertTrue(result is DobSaveResult.Saved)
        val saved = result as DobSaveResult.Saved
        assertTrue(saved.isFirstEntry)
        assertEquals(0, saved.changesUsed)
        assertEquals("1998-05-14", saved.dobIso)
        assertEquals(5, BirthdayLogic.remainingChanges(saved.changesUsed))
    }

    @Test
    fun fiveUpdatesAllowed_sixthUpdateBlocked() {
        var currentDob: String? = "1998-01-01"
        var changesUsed = 0
        val updates = listOf(
            "1998-02-01",
            "1998-03-01",
            "1998-04-01",
            "1998-05-01",
            "1998-06-01"
        )
        updates.forEachIndexed { idx, nextDob ->
            val result = BirthdayLogic.evaluateDobChange(currentDob, changesUsed, nextDob, today)
            assertTrue("Expected update ${idx + 1} to succeed", result is DobSaveResult.Saved)
            val saved = result as DobSaveResult.Saved
            assertFalse(saved.isFirstEntry)
            assertEquals(idx + 1, saved.changesUsed)
            currentDob = saved.dobIso
            changesUsed = saved.changesUsed
        }

        assertEquals(5, changesUsed)
        assertEquals(0, BirthdayLogic.remainingChanges(changesUsed))

        val sixth = BirthdayLogic.evaluateDobChange(currentDob, changesUsed, "1998-07-01", today)
        assertTrue(sixth is DobSaveResult.LimitReached)
    }

    @Test
    fun unchangedDate_returnsUnchangedAndDoesNotConsumeLimit() {
        val result = BirthdayLogic.evaluateDobChange(
            currentDobIso = "1999-12-27",
            currentChangesUsed = 2,
            newDobIso = "1999-12-27",
            today = today
        )
        assertTrue(result is DobSaveResult.Unchanged)
    }

    @Test
    fun invalidOrFutureDates_areRejected() {
        val future = BirthdayLogic.evaluateDobChange(null, 0, "2026-12-28", today)
        assertTrue(future is DobSaveResult.InvalidDate)

        val tooOld = BirthdayLogic.evaluateDobChange(null, 0, "1899-12-31", today)
        assertTrue(tooOld is DobSaveResult.InvalidDate)

        val impossible = BirthdayLogic.evaluateDobChange(null, 0, "2023-02-29", today)
        assertTrue(impossible is DobSaveResult.InvalidDate)

        assertNotNull(BirthdayLogic.validateDob(LocalDob(2027, 1, 1), today))
        assertNull(BirthdayLogic.validateDob(LocalDob(2026, 12, 27), today))
    }

    @Test
    fun shouldAutoShowBirthday_showsOncePerYearAndResetsNextYear() {
        val dob = "1995-12-27"
        assertTrue(BirthdayLogic.isBirthdayToday(dob, today))
        assertTrue(BirthdayLogic.shouldAutoShowBirthday(dob, lastCelebratedYear = 0, today = today))
        assertTrue(BirthdayLogic.shouldAutoShowBirthday(dob, lastCelebratedYear = 2025, today = today))
        assertFalse(BirthdayLogic.shouldAutoShowBirthday(dob, lastCelebratedYear = 2026, today = today))
        // Next year resets automatically
        val nextYearBirthday = LocalDob(2027, 12, 27)
        assertTrue(BirthdayLogic.shouldAutoShowBirthday(dob, lastCelebratedYear = 2026, today = nextYearBirthday))
    }

    @Test
    fun leapYearBirthday_celebratesOnFeb28InNonLeapYear() {
        val leapDob = "2000-02-29"
        assertTrue(BirthdayLogic.isBirthdayToday(leapDob, LocalDob(2026, 2, 28)))
        assertFalse(BirthdayLogic.isBirthdayToday(leapDob, LocalDob(2026, 2, 27)))
        assertTrue(BirthdayLogic.isBirthdayToday(leapDob, LocalDob(2028, 2, 29)))
        assertFalse(BirthdayLogic.isBirthdayToday(leapDob, LocalDob(2028, 2, 28)))
    }

    @Test
    fun daysUntilNextBirthday_andAgeCalculation() {
        assertEquals(0, BirthdayLogic.daysUntilNextBirthday("1996-12-27", today))
        assertEquals(1, BirthdayLogic.daysUntilNextBirthday("1996-12-28", today))
        assertEquals(30, BirthdayLogic.ageOnDate("1996-12-27", today))
        assertEquals(29, BirthdayLogic.ageOnDate("1996-12-28", today))
        assertEquals("15 August 1998", BirthdayLogic.formatDisplayDate("1998-08-15"))
    }
}
