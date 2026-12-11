package com.example.calendar

import android.icu.util.IslamicCalendar
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

enum class CalendarFilterType(
    val label: String,
    val shortLabel: String,
    val nativeLabel: String
) {
    ALL("All Calendars", "All", "Multi"),
    ENGLISH("English Calendar", "English", "Gregorian"),
    BANGLA("Bangla Calendar", "Bangla", "বাংলা"),
    HINDI_SAKA("Hindi (Saka)", "Hindi", "शक संवत्"),
    ISLAMIC_HIJRI("Hijri Calendar", "Hijri", "هجري"),
    NEPALI_BS("Nepali (BS)", "Nepali", "वि.सं.")
}

data class SimpleGregorianDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) {
    val isoKey: String
        get() = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
}

data class BanglaDate(
    val day: Int,
    val monthIndex: Int, // 0..11
    val year: Int,
    val monthBangla: String,
    val monthEnglish: String,
    val seasonBangla: String
) {
    val dayBanglaDigits: String get() = MultiCalendarEngine.toBanglaDigits(day)
    val yearBanglaDigits: String get() = MultiCalendarEngine.toBanglaDigits(year)
    val formattedBangla: String get() = "$dayBanglaDigits $monthBangla $yearBanglaDigits বঙ্গাব্দ"
    val formattedEnglish: String get() = "$day $monthEnglish $year BS"
}

data class SakaDate(
    val day: Int,
    val monthIndex: Int, // 0..11
    val year: Int,
    val monthHindi: String,
    val monthEnglish: String
) {
    val formattedHindi: String get() = "${MultiCalendarEngine.toDevanagariDigits(day)} $monthHindi ${MultiCalendarEngine.toDevanagariDigits(year)} शक"
    val formattedEnglish: String get() = "$day $monthEnglish $year Saka"
}

data class HijriDate(
    val day: Int,
    val monthIndex: Int, // 0..11
    val year: Int,
    val monthEnglish: String,
    val monthArabic: String,
    val isOnlineVerified: Boolean = false
) {
    val formattedEnglish: String get() = "$day $monthEnglish $year AH"
    val formattedArabic: String get() = "$day $monthArabic $year هـ"
}

data class NepaliBsDate(
    val day: Int,
    val monthIndex: Int, // 0..11
    val year: Int,
    val monthNepali: String,
    val monthEnglish: String
) {
    val formattedNepali: String get() = "${MultiCalendarEngine.toDevanagariDigits(day)} $monthNepali ${MultiCalendarEngine.toDevanagariDigits(year)} वि.सं."
    val formattedEnglish: String get() = "$day $monthEnglish $year BS"
}

data class OnlineCalendarEvent(
    val dateIso: String,
    val title: String,
    val calendarType: CalendarFilterType,
    val category: String
)

data class OnlineCalendarSyncSnapshot(
    val year: Int,
    val month: Int,
    val lastSyncedEpochMs: Long,
    val eventsByDate: Map<String, List<OnlineCalendarEvent>>,
    val hijriByDate: Map<String, HijriDate>,
    val syncedSources: List<String>
)

data class ResolvedDayBundle(
    val gregorian: SimpleGregorianDate,
    val dayOfWeekIndex: Int, // 0 = Sun .. 6 = Sat
    val bangla: BanglaDate,
    val saka: SakaDate,
    val hijri: HijriDate,
    val nepali: NepaliBsDate
)

object MultiCalendarEngine {

    val englishMonths = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    val englishShortWeekdays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val banglaShortWeekdays = listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")
    val hindiShortWeekdays = listOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि")

    val englishFullWeekdays = listOf(
        "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    )

    private val banglaMonthsBn = listOf(
        "বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন",
        "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র"
    )
    private val banglaMonthsEn = listOf(
        "Boishakh", "Joishtho", "Asharh", "Srabon", "Bhadro", "Ashwin",
        "Kartik", "Agrahayan", "Poush", "Magh", "Falgun", "Choitro"
    )
    private val banglaSeasonsBn = listOf(
        "গ্রীষ্ম", "গ্রীষ্ম", "বর্ষা", "বর্ষা", "শরৎ", "শরৎ",
        "হেমন্ত", "হেমন্ত", "শীত", "শীত", "বসন্ত", "বসন্ত"
    )

    private val sakaMonthsEn = listOf(
        "Chaitra", "Vaisakha", "Jyaishtha", "Ashadha", "Shravana", "Bhadra",
        "Ashwin", "Kartika", "Agrahayana", "Pausha", "Magha", "Phalguna"
    )
    private val sakaMonthsHi = listOf(
        "चैत्र", "वैशाख", "ज्येष्ठ", "आषाढ़", "श्रावण", "भाद्रपद",
        "आश्विन", "कार्तिक", "अग्रहायण", "पौष", "माघ", "फाल्गुन"
    )

    private val hijriMonthsEn = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Thani", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )
    private val hijriMonthsAr = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الثاني",
        "جمادى الأولى", "جمادى الثانية", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val nepaliMonthsEn = listOf(
        "Baisakh", "Jestha", "Ashadh", "Shrawan", "Bhadra", "Ashwin",
        "Kartik", "Mangsir", "Poush", "Magh", "Falgun", "Chaitra"
    )
    private val nepaliMonthsNe = listOf(
        "वैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
        "कात्तिक", "मंसिर", "पुस", "माघ", "फागुन", "चैत"
    )

    private val banglaDigitChars = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    private val devanagariDigitChars = charArrayOf('०', '१', '२', '३', '४', '५', '६', '७', '८', '९')

    fun todayGregorian(): SimpleGregorianDate {
        val cal = Calendar.getInstance()
        return SimpleGregorianDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }

    fun daysInGregorianMonth(year: Int, month: Int): Int {
        return when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }
    }

    /** Returns 0 for Sunday .. 6 for Saturday */
    fun dayOfWeekIndex(date: SimpleGregorianDate): Int {
        val cal = GregorianCalendar(date.year, date.month - 1, date.day)
        return (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
    }

    fun toBanglaDigits(number: Int): String {
        return number.toString().map { ch ->
            if (ch in '0'..'9') banglaDigitChars[ch - '0'] else ch
        }.joinToString("")
    }

    fun toDevanagariDigits(number: Int): String {
        return number.toString().map { ch ->
            if (ch in '0'..'9') devanagariDigitChars[ch - '0'] else ch
        }.joinToString("")
    }

    private fun dayOfYear(year: Int, month: Int, day: Int): Int {
        var total = 0
        for (m in 1 until month) {
            total += daysInGregorianMonth(year, m)
        }
        return total + day
    }

    /**
     * Converts Gregorian date to Revised Bengali Calendar (Bangabda - Bangla Academy 2019 standard).
     * Pohela Boishakh = April 14. First 6 months = 31 days; Kartik..Magh = 30 days;
     * Falgun = 29 days (30 in Gregorian leap year); Choitro = 30 days.
     */
    fun toBanglaDate(date: SimpleGregorianDate): BanglaDate {
        val doy = dayOfYear(date.year, date.month, date.day)
        val april14Doy = dayOfYear(date.year, 4, 14)

        val banglaYear: Int
        val offsetDays: Int
        val falgunGregorianYear: Int

        if (doy >= april14Doy) {
            banglaYear = date.year - 593
            offsetDays = doy - april14Doy
            falgunGregorianYear = date.year + 1
        } else {
            banglaYear = date.year - 594
            val prevYearDays = if (isLeapYear(date.year - 1)) 366 else 365
            val prevApril14Doy = dayOfYear(date.year - 1, 4, 14)
            offsetDays = (prevYearDays - prevApril14Doy) + doy
            falgunGregorianYear = date.year
        }

        val falgunDays = if (isLeapYear(falgunGregorianYear)) 30 else 29
        val monthLengths = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, falgunDays, 30)

        var rem = offsetDays
        var mIdx = 0
        while (mIdx < 11 && rem >= monthLengths[mIdx]) {
            rem -= monthLengths[mIdx]
            mIdx++
        }
        val bDay = (rem + 1).coerceIn(1, monthLengths[mIdx])

        return BanglaDate(
            day = bDay,
            monthIndex = mIdx,
            year = banglaYear,
            monthBangla = banglaMonthsBn[mIdx],
            monthEnglish = banglaMonthsEn[mIdx],
            seasonBangla = banglaSeasonsBn[mIdx]
        )
    }

    /**
     * Converts Gregorian date to the Official Indian National Calendar (Saka Era).
     * Chaitra 1 = March 22 (March 21 in leap years).
     */
    fun toSakaDate(date: SimpleGregorianDate): SakaDate {
        val leap = isLeapYear(date.year)
        val chaitraStartDay = if (leap) 21 else 22
        val chaitraStartDoy = dayOfYear(date.year, 3, chaitraStartDay)
        val doy = dayOfYear(date.year, date.month, date.day)

        val sakaYear: Int
        val offsetDays: Int
        val chaitraDays: Int

        if (doy >= chaitraStartDoy) {
            sakaYear = date.year - 78
            offsetDays = doy - chaitraStartDoy
            chaitraDays = if (leap) 31 else 30
        } else {
            sakaYear = date.year - 79
            val prevLeap = isLeapYear(date.year - 1)
            val prevYearDays = if (prevLeap) 366 else 365
            val prevChaitraStart = dayOfYear(date.year - 1, 3, if (prevLeap) 21 else 22)
            offsetDays = (prevYearDays - prevChaitraStart) + doy
            chaitraDays = if (prevLeap) 31 else 30
        }

        val monthLengths = intArrayOf(chaitraDays, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 30)
        var rem = offsetDays
        var mIdx = 0
        while (mIdx < 11 && rem >= monthLengths[mIdx]) {
            rem -= monthLengths[mIdx]
            mIdx++
        }
        val sDay = (rem + 1).coerceIn(1, monthLengths[mIdx])

        return SakaDate(
            day = sDay,
            monthIndex = mIdx,
            year = sakaYear,
            monthHindi = sakaMonthsHi[mIdx],
            monthEnglish = sakaMonthsEn[mIdx]
        )
    }

    /**
     * Converts Gregorian date to Islamic Hijri calendar using Android ICU IslamicCalendar (API 24+),
     * overridden with live online AlAdhan date whenever online sync data is available.
     */
    fun toHijriDate(
        date: SimpleGregorianDate,
        onlineOverrides: Map<String, HijriDate> = emptyMap()
    ): HijriDate {
        onlineOverrides[date.isoKey]?.let { return it }
        return runCatching {
            val gCal = GregorianCalendar(date.year, date.month - 1, date.day, 12, 0, 0)
            val islamic = IslamicCalendar()
            islamic.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            islamic.timeInMillis = gCal.timeInMillis
            val hYear = islamic.get(android.icu.util.Calendar.YEAR)
            val hMonth = islamic.get(android.icu.util.Calendar.MONTH).coerceIn(0, 11)
            val hDay = islamic.get(android.icu.util.Calendar.DAY_OF_MONTH).coerceIn(1, 30)
            HijriDate(
                day = hDay,
                monthIndex = hMonth,
                year = hYear,
                monthEnglish = hijriMonthsEn[hMonth],
                monthArabic = hijriMonthsAr[hMonth],
                isOnlineVerified = false
            )
        }.getOrElse {
            HijriDate(
                day = date.day.coerceIn(1, 30),
                monthIndex = (date.month - 1).coerceIn(0, 11),
                year = date.year - 579,
                monthEnglish = hijriMonthsEn[(date.month - 1).coerceIn(0, 11)],
                monthArabic = hijriMonthsAr[(date.month - 1).coerceIn(0, 11)],
                isOnlineVerified = false
            )
        }
    }

    /**
     * Converts Gregorian date to Nepali Bikram Sambat (BS) solar calendar approximation.
     * Baisakh 1 starts April 14 (April 13 in leap years).
     */
    fun toNepaliBsDate(date: SimpleGregorianDate): NepaliBsDate {
        val doy = dayOfYear(date.year, date.month, date.day)
        val baisakhStartDay = if (isLeapYear(date.year)) 13 else 14
        val baisakhStartDoy = dayOfYear(date.year, 4, baisakhStartDay)

        val bsYear: Int
        val offsetDays: Int
        if (doy >= baisakhStartDoy) {
            bsYear = date.year + 57
            offsetDays = doy - baisakhStartDoy
        } else {
            bsYear = date.year + 56
            val prevLeap = isLeapYear(date.year - 1)
            val prevYearDays = if (prevLeap) 366 else 365
            val prevBaisakhDoy = dayOfYear(date.year - 1, 4, if (prevLeap) 13 else 14)
            offsetDays = (prevYearDays - prevBaisakhDoy) + doy
        }

        val monthLengths = intArrayOf(31, 31, 32, 31, 31, 30, 30, 29, 30, 29, 30, 30)
        var rem = offsetDays
        var mIdx = 0
        while (mIdx < 11 && rem >= monthLengths[mIdx]) {
            rem -= monthLengths[mIdx]
            mIdx++
        }
        val nDay = (rem + 1).coerceIn(1, monthLengths[mIdx])

        return NepaliBsDate(
            day = nDay,
            monthIndex = mIdx,
            year = bsYear,
            monthNepali = nepaliMonthsNe[mIdx],
            monthEnglish = nepaliMonthsEn[mIdx]
        )
    }

    fun resolveDay(
        date: SimpleGregorianDate,
        onlineOverrides: Map<String, HijriDate> = emptyMap()
    ): ResolvedDayBundle {
        return ResolvedDayBundle(
            gregorian = date,
            dayOfWeekIndex = dayOfWeekIndex(date),
            bangla = toBanglaDate(date),
            saka = toSakaDate(date),
            hijri = toHijriDate(date, onlineOverrides),
            nepali = toNepaliBsDate(date)
        )
    }

    fun formatGregorianFull(date: SimpleGregorianDate): String {
        val dow = englishFullWeekdays[dayOfWeekIndex(date)]
        val monthName = englishMonths[(date.month - 1).coerceIn(0, 11)]
        return "$dow, ${date.day} $monthName ${date.year}"
    }

    fun buildMonthHeaderPair(
        year: Int,
        month: Int,
        filter: CalendarFilterType,
        onlineOverrides: Map<String, HijriDate>
    ): Pair<String, String> {
        val firstDay = SimpleGregorianDate(year, month, 1)
        val lastDay = SimpleGregorianDate(year, month, daysInGregorianMonth(year, month))
        val engTitle = "${englishMonths[(month - 1).coerceIn(0, 11)]} $year"

        return when (filter) {
            CalendarFilterType.ENGLISH -> engTitle to "Gregorian Calendar"
            CalendarFilterType.BANGLA -> {
                val b1 = toBanglaDate(firstDay)
                val b2 = toBanglaDate(lastDay)
                val bnHeading = if (b1.monthIndex == b2.monthIndex) {
                    "${b1.monthBangla} ${b1.yearBanglaDigits}"
                } else {
                    "${b1.monthBangla} – ${b2.monthBangla} ${b2.yearBanglaDigits}"
                }
                val enSub = if (b1.monthIndex == b2.monthIndex) {
                    "${b1.monthEnglish} ${b1.year} • $engTitle"
                } else {
                    "${b1.monthEnglish}–${b2.monthEnglish} ${b2.year} • $engTitle"
                }
                bnHeading to enSub
            }
            CalendarFilterType.HINDI_SAKA -> {
                val s1 = toSakaDate(firstDay)
                val s2 = toSakaDate(lastDay)
                val title = if (s1.monthIndex == s2.monthIndex) {
                    "${s1.monthHindi} ${toDevanagariDigits(s1.year)}"
                } else {
                    "${s1.monthHindi} – ${s2.monthHindi} ${toDevanagariDigits(s2.year)}"
                }
                val sub = "${s1.monthEnglish}–${s2.monthEnglish} ${s2.year} Saka • $engTitle"
                title to sub
            }
            CalendarFilterType.ISLAMIC_HIJRI -> {
                val h1 = toHijriDate(firstDay, onlineOverrides)
                val h2 = toHijriDate(lastDay, onlineOverrides)
                val title = if (h1.monthIndex == h2.monthIndex) {
                    "${h1.monthEnglish} ${h1.year} AH"
                } else {
                    "${h1.monthEnglish} – ${h2.monthEnglish} ${h2.year} AH"
                }
                title to engTitle
            }
            CalendarFilterType.NEPALI_BS -> {
                val n1 = toNepaliBsDate(firstDay)
                val n2 = toNepaliBsDate(lastDay)
                val title = if (n1.monthIndex == n2.monthIndex) {
                    "${n1.monthNepali} ${toDevanagariDigits(n1.year)} वि.सं."
                } else {
                    "${n1.monthNepali} – ${n2.monthNepali} ${toDevanagariDigits(n2.year)}"
                }
                val sub = "${n1.monthEnglish}–${n2.monthEnglish} ${n2.year} BS • $engTitle"
                title to sub
            }
            CalendarFilterType.ALL -> {
                val b1 = toBanglaDate(firstDay)
                val b2 = toBanglaDate(lastDay)
                val bnRange = if (b1.monthIndex == b2.monthIndex) {
                    "${b1.monthBangla} ${b1.yearBanglaDigits}"
                } else {
                    "${b1.monthBangla}–${b2.monthBangla} ${b2.yearBanglaDigits}"
                }
                engTitle to "$bnRange • Multi-Calendar"
            }
        }
    }
}
