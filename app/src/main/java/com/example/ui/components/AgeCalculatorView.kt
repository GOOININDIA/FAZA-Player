package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

private data class SimpleDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<SimpleDate> {
    override fun compareTo(other: SimpleDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toUtcEpochMillis(): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, month - 1, day, 0, 0, 0)
        return cal.timeInMillis
    }

    fun formatted(): String {
        val monthShort = MONTH_NAMES_SHORT.getOrElse(month - 1) { "Jan" }
        return String.format(Locale.US, "%02d %s %04d", day, monthShort, year)
    }

    fun dayOfWeekName(): String {
        val cal = GregorianCalendar(year, month - 1, day)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "Sunday"
            Calendar.MONDAY -> "Monday"
            Calendar.TUESDAY -> "Tuesday"
            Calendar.WEDNESDAY -> "Wednesday"
            Calendar.THURSDAY -> "Thursday"
            Calendar.FRIDAY -> "Friday"
            Calendar.SATURDAY -> "Saturday"
            else -> ""
        }
    }
}

private data class UpcomingBirthdayItem(
    val year: Int,
    val turningAge: Int,
    val dateLabel: String,
    val dayOfWeek: String
)

private data class AgeCalculationResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalMonths: Long,
    val totalWeeks: Long,
    val totalDays: Long,
    val totalHours: Long,
    val totalMinutes: Long,
    val totalSeconds: Long,
    val isBirthdayToday: Boolean,
    val nextBirthdayMonths: Int,
    val nextBirthdayDays: Int,
    val nextBirthdayTotalDays: Long,
    val nextBirthdayDayOfWeek: String,
    val nextBirthdayDateLabel: String,
    val birthdayYearProgress: Float,
    val bornDayOfWeek: String,
    val zodiacSign: String,
    val isLeapBirthYear: Boolean,
    val upcomingBirthdays: List<UpcomingBirthdayItem>
)

private val MONTH_NAMES_SHORT = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

private fun isLeapYear(year: Int): Boolean {
    return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
}

private fun daysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (isLeapYear(year)) 29 else 28
    else -> 31
}

private fun todaySimpleDate(): SimpleDate {
    val now = Calendar.getInstance()
    return SimpleDate(
        year = now.get(Calendar.YEAR),
        month = now.get(Calendar.MONTH) + 1,
        day = now.get(Calendar.DAY_OF_MONTH)
    )
}

private fun simpleDateFromUtcMillis(millis: Long): SimpleDate {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.timeInMillis = millis
    return SimpleDate(
        year = cal.get(Calendar.YEAR),
        month = cal.get(Calendar.MONTH) + 1,
        day = cal.get(Calendar.DAY_OF_MONTH)
    )
}

private fun daysBetween(start: SimpleDate, end: SimpleDate): Long {
    val diffMillis = end.toUtcEpochMillis() - start.toUtcEpochMillis()
    return max(0L, diffMillis / 86_400_000L)
}

private fun differenceYmd(start: SimpleDate, end: SimpleDate): Triple<Int, Int, Int> {
    if (end <= start) return Triple(0, 0, 0)
    var years = end.year - start.year
    var months = end.month - start.month
    var days = end.day - start.day

    if (days < 0) {
        months -= 1
        val prevMonth = if (end.month == 1) 12 else end.month - 1
        val prevMonthYear = if (end.month == 1) end.year - 1 else end.year
        days += daysInMonth(prevMonthYear, prevMonth)
    }
    if (months < 0) {
        years -= 1
        months += 12
    }
    return Triple(years.coerceAtLeast(0), months.coerceAtLeast(0), days.coerceAtLeast(0))
}

private fun birthdayInYear(dob: SimpleDate, year: Int): SimpleDate {
    val safeDay = dob.day.coerceAtMost(daysInMonth(year, dob.month))
    return SimpleDate(year = year, month = dob.month, day = safeDay)
}

private fun zodiacForDate(month: Int, day: Int): String = when (month) {
    1 -> if (day <= 19) "Capricorn" else "Aquarius"
    2 -> if (day <= 18) "Aquarius" else "Pisces"
    3 -> if (day <= 20) "Pisces" else "Aries"
    4 -> if (day <= 19) "Aries" else "Taurus"
    5 -> if (day <= 20) "Taurus" else "Gemini"
    6 -> if (day <= 20) "Gemini" else "Cancer"
    7 -> if (day <= 22) "Cancer" else "Leo"
    8 -> if (day <= 22) "Leo" else "Virgo"
    9 -> if (day <= 22) "Virgo" else "Libra"
    10 -> if (day <= 22) "Libra" else "Scorpio"
    11 -> if (day <= 21) "Scorpio" else "Sagittarius"
    12 -> if (day <= 21) "Sagittarius" else "Capricorn"
    else -> "—"
}

private fun calculateAge(dob: SimpleDate, asOf: SimpleDate): AgeCalculationResult {
    val (years, months, days) = differenceYmd(dob, asOf)
    val totalDays = daysBetween(dob, asOf)
    val totalMonths = years.toLong() * 12L + months.toLong()
    val totalWeeks = totalDays / 7L
    val totalHours = totalDays * 24L
    val totalMinutes = totalHours * 60L
    val totalSeconds = totalMinutes * 60L

    val birthdayThisYear = birthdayInYear(dob, asOf.year)
    val isBirthdayToday = asOf.month == birthdayThisYear.month && asOf.day == birthdayThisYear.day && asOf >= dob

    val nextBirthday = when {
        birthdayThisYear > asOf -> birthdayThisYear
        else -> birthdayInYear(dob, asOf.year + 1)
    }
    val prevBirthday = when {
        birthdayThisYear <= asOf -> birthdayThisYear
        else -> birthdayInYear(dob, asOf.year - 1)
    }

    val (_, nbMonths, nbDays) = if (isBirthdayToday) {
        Triple(0, 0, 0)
    } else {
        differenceYmd(asOf, nextBirthday)
    }
    val nextBirthdayTotalDays = if (isBirthdayToday) 0L else daysBetween(asOf, nextBirthday)

    val cycleLengthDays = max(1L, daysBetween(prevBirthday, nextBirthday))
    val elapsedDays = daysBetween(prevBirthday, asOf)
    val birthdayProgress = if (isBirthdayToday) {
        1f
    } else {
        (elapsedDays.toFloat() / cycleLengthDays.toFloat()).coerceIn(0.03f, 0.99f)
    }

    val firstUpcomingYear = if (birthdayThisYear >= asOf) asOf.year else asOf.year + 1
    val upcoming = (0 until 5).map { offset ->
        val targetYear = firstUpcomingYear + offset
        val bday = birthdayInYear(dob, targetYear)
        UpcomingBirthdayItem(
            year = targetYear,
            turningAge = (targetYear - dob.year).coerceAtLeast(0),
            dateLabel = bday.formatted(),
            dayOfWeek = bday.dayOfWeekName()
        )
    }

    return AgeCalculationResult(
        years = years,
        months = months,
        days = days,
        totalMonths = totalMonths,
        totalWeeks = totalWeeks,
        totalDays = totalDays,
        totalHours = totalHours,
        totalMinutes = totalMinutes,
        totalSeconds = totalSeconds,
        isBirthdayToday = isBirthdayToday,
        nextBirthdayMonths = nbMonths,
        nextBirthdayDays = nbDays,
        nextBirthdayTotalDays = nextBirthdayTotalDays,
        nextBirthdayDayOfWeek = nextBirthday.dayOfWeekName(),
        nextBirthdayDateLabel = nextBirthday.formatted(),
        birthdayYearProgress = birthdayProgress,
        bornDayOfWeek = dob.dayOfWeekName(),
        zodiacSign = zodiacForDate(dob.month, dob.day),
        isLeapBirthYear = isLeapYear(dob.year),
        upcomingBirthdays = upcoming
    )
}

private fun formatWholeNumber(value: Long): String {
    return NumberFormat.getNumberInstance(Locale.US).format(value)
}

private enum class ActiveDateDialog {
    NONE,
    DOB,
    TARGET
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AgeCalculatorView(
    modifier: Modifier = Modifier
) {
    val today = remember { todaySimpleDate() }
    val defaultDob = remember(today) {
        val defaultYear = (today.year - 25).coerceAtLeast(1900)
        SimpleDate(defaultYear, 1, 1)
    }

    var dobDate by remember { mutableStateOf(defaultDob) }
    var targetDate by remember { mutableStateOf(today) }

    var dobDayText by remember { mutableStateOf(String.format(Locale.US, "%02d", defaultDob.day)) }
    var dobMonthText by remember { mutableStateOf(String.format(Locale.US, "%02d", defaultDob.month)) }
    var dobYearText by remember { mutableStateOf(defaultDob.year.toString()) }

    var activeDialog by remember { mutableStateOf(ActiveDateDialog.NONE) }
    var copiedRecently by remember { mutableStateOf(false) }

    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(copiedRecently) {
        if (copiedRecently) {
            delay(1800)
            copiedRecently = false
        }
    }

    fun syncDobInputs(date: SimpleDate) {
        dobDate = date
        dobDayText = String.format(Locale.US, "%02d", date.day)
        dobMonthText = String.format(Locale.US, "%02d", date.month)
        dobYearText = date.year.toString()
    }

    fun tryUpdateDobFromFields(dayStr: String, monthStr: String, yearStr: String) {
        val y = yearStr.toIntOrNull()
        val m = monthStr.toIntOrNull()
        val d = dayStr.toIntOrNull()
        if (y != null && y in 1900..2100 && m != null && m in 1..12 && d != null) {
            val maxD = daysInMonth(y, m)
            if (d in 1..maxD) {
                dobDate = SimpleDate(y, m, d)
            }
        }
    }

    val isInvalidRange = dobDate > targetDate
    val result = remember(dobDate, targetDate, isInvalidRange) {
        if (isInvalidRange) null else calculateAge(dobDate, targetDate)
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    // Material 3 DatePickerDialog for DOB or Target ("Age As Of") Date
    if (activeDialog != ActiveDateDialog.NONE) {
        val initialDate = if (activeDialog == ActiveDateDialog.DOB) dobDate else targetDate
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate.toUtcEpochMillis()
        )
        DatePickerDialog(
            onDismissRequest = { activeDialog = ActiveDateDialog.NONE },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = simpleDateFromUtcMillis(millis)
                            if (activeDialog == ActiveDateDialog.DOB) {
                                syncDobInputs(picked)
                            } else {
                                targetDate = picked
                            }
                        }
                        activeDialog = ActiveDateDialog.NONE
                    },
                    modifier = Modifier.testTag("age_datepicker_confirm")
                ) {
                    Text(stringResource(R.string.age_picker_ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { activeDialog = ActiveDateDialog.NONE },
                    modifier = Modifier.testTag("age_datepicker_cancel")
                ) {
                    Text(stringResource(R.string.age_picker_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val shouldStack = metrics.isNarrowPhone || metrics.isLargeFont

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        // 1. Hero Exact Age & Next Birthday Ring Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("age_summary_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.14f),
                                MaterialTheme.colorScheme.surfaceContainer
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                if (isInvalidRange || result == null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.age_invalid_range_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = stringResource(R.string.age_invalid_range_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = {
                                val oldDob = dobDate
                                syncDobInputs(targetDate)
                                targetDate = oldDob
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("age_swap_dates_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = stringResource(R.string.age_swap_dates),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.age_swap_dates))
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.age_exact_age_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .padding(end = 8.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (result.isBirthdayToday) {
                                    tertiaryColor.copy(alpha = 0.22f)
                                } else {
                                    primaryColor.copy(alpha = 0.15f)
                                },
                                modifier = Modifier.align(Alignment.CenterVertically)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (result.isBirthdayToday) {
                                            Icons.Rounded.AutoAwesome
                                        } else {
                                            Icons.Rounded.Cake
                                        },
                                        contentDescription = null,
                                        tint = if (result.isBirthdayToday) tertiaryColor else primaryColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (result.isBirthdayToday) {
                                            stringResource(R.string.age_happy_birthday_badge)
                                        } else {
                                            result.zodiacSign
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (result.isBirthdayToday) tertiaryColor else primaryColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        val ageHeadlineBlock: @Composable (Modifier) -> Unit = { blockMod ->
                            Column(
                                modifier = blockMod,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AnimatedContent(
                                    targetState = "${result.years}",
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "age_years_anim"
                                ) { yearsStr ->
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = yearsStr,
                                            style = MaterialTheme.typography.displayMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.age_unit_years),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryColor,
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        )
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AgeMetricPill(
                                        value = result.months.toString(),
                                        label = stringResource(R.string.age_unit_months)
                                    )
                                    AgeMetricPill(
                                        value = result.days.toString(),
                                        label = stringResource(R.string.age_unit_days)
                                    )
                                }
                            }
                        }

                        val birthdayRingBlock: @Composable () -> Unit = {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(92.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 9.dp.toPx()
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = primaryColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * result.birthdayYearProgress,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (result.isBirthdayToday) "0" else "${result.nextBirthdayTotalDays}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.age_days_to_bday),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        if (shouldStack) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ageHeadlineBlock(Modifier.fillMaxWidth())
                                birthdayRingBlock()
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ageHeadlineBlock(Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(12.dp))
                                birthdayRingBlock()
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Next Birthday & Born Day Strip
                        AdaptiveSplitOrStack(
                            shouldStack = shouldStack,
                            spacing = 10.dp,
                            first = { cardMod ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    modifier = cardMod
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.age_next_birthday),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (result.isBirthdayToday) {
                                                stringResource(R.string.age_today_label)
                                            } else {
                                                "${result.nextBirthdayMonths}m ${result.nextBirthdayDays}d"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryColor
                                        )
                                        Text(
                                            text = "${result.nextBirthdayDayOfWeek} • ${result.nextBirthdayDateLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            second = { cardMod ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    modifier = cardMod
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.age_born_on_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = result.bornDayOfWeek,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (result.isLeapBirthYear) {
                                                "${dobDate.formatted()} • Leap Year"
                                            } else {
                                                dobDate.formatted()
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        // 2. Date Selection Card (Date of Birth + Age As Of)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.age_dob_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .padding(end = 8.dp)
                    )
                    Surface(
                        onClick = { activeDialog = ActiveDateDialog.DOB },
                        shape = RoundedCornerShape(999.dp),
                        color = primaryColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .align(Alignment.CenterVertically)
                            .testTag("age_pick_dob_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = stringResource(R.string.age_pick_date),
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = dobDate.formatted(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Quick Direct Type DD / MM / YYYY inputs for instant birth date entry
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = if (metrics.isNarrowPhone && metrics.isLargeFont) 2 else 3
                ) {
                    OutlinedTextField(
                        value = dobDayText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }.take(2)
                            dobDayText = filtered
                            tryUpdateDobFromFields(filtered, dobMonthText, dobYearText)
                        },
                        label = { Text(stringResource(R.string.age_field_day)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 78.dp)
                            .testTag("age_dob_day_input")
                    )
                    OutlinedTextField(
                        value = dobMonthText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }.take(2)
                            dobMonthText = filtered
                            tryUpdateDobFromFields(dobDayText, filtered, dobYearText)
                        },
                        label = { Text(stringResource(R.string.age_field_month)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 78.dp)
                            .testTag("age_dob_month_input")
                    )
                    OutlinedTextField(
                        value = dobYearText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }.take(4)
                            dobYearText = filtered
                            tryUpdateDobFromFields(dobDayText, dobMonthText, filtered)
                        },
                        label = { Text(stringResource(R.string.age_field_year)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .widthIn(min = 104.dp)
                            .testTag("age_dob_year_input")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Target Date ("Age As Of") Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                        .clickable { activeDialog = ActiveDateDialog.TARGET }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("age_pick_target_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(primaryColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Event,
                            contentDescription = stringResource(R.string.age_as_of_label),
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.age_as_of_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${targetDate.formatted()} (${targetDate.dayOfWeekName()})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (targetDate != today) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            onClick = { targetDate = today },
                            shape = RoundedCornerShape(999.dp),
                            color = primaryColor.copy(alpha = 0.16f),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("age_set_today_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Today,
                                    contentDescription = stringResource(R.string.age_today_label),
                                    tint = primaryColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.age_today_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Detailed Life Breakdown Grid
        if (result != null) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("age_summary_breakdown_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.age_life_summary_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AgeStatTile(
                            label = stringResource(R.string.age_total_months),
                            value = formatWholeNumber(result.totalMonths),
                            modifier = Modifier.weight(1f)
                        )
                        AgeStatTile(
                            label = stringResource(R.string.age_total_weeks),
                            value = formatWholeNumber(result.totalWeeks),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AgeStatTile(
                            label = stringResource(R.string.age_total_days),
                            value = formatWholeNumber(result.totalDays),
                            modifier = Modifier.weight(1f)
                        )
                        AgeStatTile(
                            label = stringResource(R.string.age_total_hours),
                            value = formatWholeNumber(result.totalHours),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AgeStatTile(
                            label = stringResource(R.string.age_total_minutes),
                            value = formatWholeNumber(result.totalMinutes),
                            modifier = Modifier.weight(1f)
                        )
                        AgeStatTile(
                            label = stringResource(R.string.age_total_seconds),
                            value = formatWholeNumber(result.totalSeconds),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 4. Upcoming Birthdays Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("age_upcoming_birthdays_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.age_upcoming_birthdays_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    result.upcomingBirthdays.forEachIndexed { idx, item ->
                        if (idx > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = primaryColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${item.year}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = item.dateLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.dayOfWeek,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.age_turning_format, item.turningAge),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 5. Copy Summary & Reset Actions
            AdaptiveSplitOrStack(
                shouldStack = shouldStack,
                spacing = 10.dp,
                first = { btnMod ->
                    FilledTonalButton(
                        onClick = {
                            val summaryText = buildString {
                                appendLine("FAZA Player — Age Calculator Summary")
                                appendLine("Date of Birth: ${dobDate.formatted()} (${result.bornDayOfWeek})")
                                appendLine("As of Date: ${targetDate.formatted()}")
                                appendLine("Exact Age: ${result.years} Years, ${result.months} Months, ${result.days} Days")
                                appendLine("Zodiac Sign: ${result.zodiacSign}")
                                appendLine(
                                    if (result.isBirthdayToday) {
                                        "Next Birthday: Today! Happy Birthday!"
                                    } else {
                                        "Next Birthday: ${result.nextBirthdayMonths}m ${result.nextBirthdayDays}d (${result.nextBirthdayDayOfWeek}, ${result.nextBirthdayDateLabel})"
                                    }
                                )
                                appendLine("Total Months: ${formatWholeNumber(result.totalMonths)}")
                                appendLine("Total Weeks: ${formatWholeNumber(result.totalWeeks)}")
                                appendLine("Total Days: ${formatWholeNumber(result.totalDays)}")
                                append("Total Hours: ${formatWholeNumber(result.totalHours)}")
                            }
                            clipboardManager.setText(AnnotatedString(summaryText))
                            copiedRecently = true
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = btnMod
                            .heightIn(min = 48.dp)
                            .testTag("age_copy_summary_button")
                    ) {
                        Icon(
                            imageVector = if (copiedRecently) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.age_copy_summary),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (copiedRecently) {
                                stringResource(R.string.gst_copied)
                            } else {
                                stringResource(R.string.age_copy_summary)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                second = { btnMod ->
                    OutlinedButton(
                        onClick = {
                            syncDobInputs(defaultDob)
                            targetDate = today
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = btnMod
                            .heightIn(min = 48.dp)
                            .testTag("age_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.gst_reset_defaults),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.gst_reset_defaults),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AgeMetricPill(
    value: String,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AgeStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
