package com.example.birthday

import java.util.Calendar
import java.util.Locale

data class LocalDob(
    val year: Int,
    val month: Int,
    val day: Int
)

sealed interface DobSaveResult {
    data class Saved(
        val dobIso: String,
        val changesUsed: Int,
        val isFirstEntry: Boolean
    ) : DobSaveResult

    data object Unchanged : DobSaveResult
    data object LimitReached : DobSaveResult
    data class InvalidDate(val message: String) : DobSaveResult
}

object BirthdayLogic {
    const val MAX_DOB_CHANGES = 5
    const val MIN_BIRTH_YEAR = 1900

    private val MONTH_NAMES = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun currentToday(): LocalDob {
        val cal = Calendar.getInstance()
        return LocalDob(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatIsoDate(year: Int, month: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun parseIsoDate(iso: String?): LocalDob? {
        if (iso.isNullOrBlank()) return null
        val parts = iso.trim().split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..daysInMonth(year, month)) return null
        return LocalDob(year = year, month = month, day = day)
    }

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 0
    }

    fun validateDob(dob: LocalDob, today: LocalDob = currentToday()): String? {
        if (dob.year < MIN_BIRTH_YEAR) {
            return "Please choose a year from $MIN_BIRTH_YEAR or later."
        }
        if (dob.month !in 1..12) {
            return "Please select a valid month."
        }
        val maxDay = daysInMonth(dob.year, dob.month)
        if (dob.day !in 1..maxDay) {
            return "Please select a valid day for the chosen month."
        }
        if (compareDates(dob, today) > 0) {
            return "Date of Birth cannot be in the future."
        }
        return null
    }

    fun evaluateDobChange(
        currentDobIso: String?,
        currentChangesUsed: Int,
        newDobIso: String,
        today: LocalDob = currentToday()
    ): DobSaveResult {
        val parsedNew = parseIsoDate(newDobIso)
            ?: return DobSaveResult.InvalidDate("Please select a valid date.")
        validateDob(parsedNew, today)?.let { error ->
            return DobSaveResult.InvalidDate(error)
        }
        val normalizedNew = formatIsoDate(parsedNew.year, parsedNew.month, parsedNew.day)
        val parsedExisting = parseIsoDate(currentDobIso)

        if (parsedExisting != null) {
            val normalizedExisting = formatIsoDate(
                parsedExisting.year,
                parsedExisting.month,
                parsedExisting.day
            )
            if (normalizedExisting == normalizedNew) {
                return DobSaveResult.Unchanged
            }
            val safeChanges = currentChangesUsed.coerceAtLeast(0)
            if (safeChanges >= MAX_DOB_CHANGES) {
                return DobSaveResult.LimitReached
            }
            return DobSaveResult.Saved(
                dobIso = normalizedNew,
                changesUsed = safeChanges + 1,
                isFirstEntry = false
            )
        }

        // First DOB entry does not count as a modification
        return DobSaveResult.Saved(
            dobIso = normalizedNew,
            changesUsed = 0,
            isFirstEntry = true
        )
    }

    fun remainingChanges(changesUsed: Int): Int =
        (MAX_DOB_CHANGES - changesUsed.coerceAtLeast(0)).coerceIn(0, MAX_DOB_CHANGES)

    fun isBirthdayToday(
        dobIso: String?,
        today: LocalDob = currentToday()
    ): Boolean {
        val dob = parseIsoDate(dobIso) ?: return false
        if (compareDates(dob, today) > 0) return false
        return if (dob.month == 2 && dob.day == 29 && !isLeapYear(today.year)) {
            today.month == 2 && today.day == 28
        } else {
            today.month == dob.month && today.day == dob.day
        }
    }

    fun shouldAutoShowBirthday(
        dobIso: String?,
        lastCelebratedYear: Int,
        today: LocalDob = currentToday()
    ): Boolean = isBirthdayToday(dobIso, today) && lastCelebratedYear != today.year

    fun formatDisplayDate(dobIso: String?): String {
        val dob = parseIsoDate(dobIso) ?: return "Not set"
        val monthName = MONTH_NAMES.getOrNull(dob.month - 1) ?: return dobIso.orEmpty()
        return "${dob.day} $monthName ${dob.year}"
    }

    fun ageOnDate(dobIso: String?, today: LocalDob = currentToday()): Int? {
        val dob = parseIsoDate(dobIso) ?: return null
        if (compareDates(dob, today) > 0) return null
        var years = today.year - dob.year
        val birthdayPassedOrToday = today.month > dob.month ||
            (today.month == dob.month && today.day >= birthdayDayForYear(dob, today.year))
        if (!birthdayPassedOrToday) {
            years -= 1
        }
        return years.coerceAtLeast(0)
    }

    fun daysUntilNextBirthday(dobIso: String?, today: LocalDob = currentToday()): Int? {
        val dob = parseIsoDate(dobIso) ?: return null
        if (isBirthdayToday(dobIso, today)) return 0

        val targetDayThisYear = birthdayDayForYear(dob, today.year)
        val thisYearCal = Calendar.getInstance().apply {
            clear()
            set(today.year, dob.month - 1, targetDayThisYear)
        }
        val todayCal = Calendar.getInstance().apply {
            clear()
            set(today.year, today.month - 1, today.day)
        }

        val targetCal = if (thisYearCal.timeInMillis > todayCal.timeInMillis) {
            thisYearCal
        } else {
            Calendar.getInstance().apply {
                clear()
                set(today.year + 1, dob.month - 1, birthdayDayForYear(dob, today.year + 1))
            }
        }
        val diffMs = targetCal.timeInMillis - todayCal.timeInMillis
        return (diffMs / 86_400_000L).toInt().coerceAtLeast(0)
    }

    fun dobToUtcMillis(dob: LocalDob): Long = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(dob.year, dob.month - 1, dob.day, 0, 0, 0)
    }.timeInMillis

    fun utcMillisToDob(utcMillis: Long): LocalDob {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return LocalDob(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun birthdayDayForYear(dob: LocalDob, year: Int): Int =
        if (dob.month == 2 && dob.day == 29 && !isLeapYear(year)) 28 else dob.day

    private fun compareDates(a: LocalDob, b: LocalDob): Int = when {
        a.year != b.year -> a.year.compareTo(b.year)
        a.month != b.month -> a.month.compareTo(b.month)
        else -> a.day.compareTo(b.day)
    }
}
