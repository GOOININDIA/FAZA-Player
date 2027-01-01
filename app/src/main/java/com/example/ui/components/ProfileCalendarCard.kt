package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calendar.CalendarFilterType
import com.example.calendar.MultiCalendarEngine
import com.example.calendar.OnlineCalendarEvent
import com.example.calendar.OnlineCalendarRepository
import com.example.calendar.OnlineCalendarSyncSnapshot
import com.example.calendar.SimpleGregorianDate
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileCalendarCard(
    selectedFilter: CalendarFilterType,
    isOnline: Boolean,
    onSelectFilter: (CalendarFilterType) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember(context) { OnlineCalendarRepository(context.applicationContext) }
    val coroutineScope = rememberCoroutineScope()

    val today = remember { MultiCalendarEngine.todayGregorian() }
    var displayYear by remember { mutableIntStateOf(today.year) }
    var displayMonth by remember { mutableIntStateOf(today.month) }
    var selectedDate by remember { mutableStateOf(today) }

    var syncSnapshot by remember { mutableStateOf<OnlineCalendarSyncSnapshot?>(null) }
    var isSyncing by remember { mutableStateOf(false) }
    var syncError by remember { mutableStateOf<String?>(null) }

    fun triggerOnlineSync(year: Int, month: Int) {
        if (isSyncing) return
        if (!isOnline) {
            syncError = "Offline — connect to the internet to update calendar online."
            return
        }
        isSyncing = true
        syncError = null
        coroutineScope.launch {
            try {
                val result = repository.syncMonthOnline(year, month)
                result.onSuccess { snapshot ->
                    syncSnapshot = snapshot
                    syncError = null
                }.onFailure { err ->
                    syncError = err.message ?: "Unable to reach online calendar service."
                }
            } finally {
                isSyncing = false
            }
        }
    }

    // Load cached online data whenever viewed month changes; auto-sync when online & uncached
    LaunchedEffect(displayYear, displayMonth, isOnline) {
        val cached = if (syncSnapshot?.year == displayYear && syncSnapshot?.month == displayMonth) {
            syncSnapshot
        } else {
            syncError = null
            repository.loadCachedSnapshot(displayYear, displayMonth).also {
                syncSnapshot = it
            }
        }
        if (cached == null && isOnline && !isSyncing) {
            isSyncing = true
            syncError = null
            try {
                val result = repository.syncMonthOnline(displayYear, displayMonth)
                result.onSuccess { snapshot ->
                    syncSnapshot = snapshot
                    syncError = null
                }.onFailure { err ->
                    syncError = err.message ?: "Unable to reach online calendar service."
                }
            } finally {
                isSyncing = false
            }
        }
    }

    val hijriOverrides = syncSnapshot?.hijriByDate.orEmpty()
    val allEventsByDate = syncSnapshot?.eventsByDate.orEmpty()

    val filteredEventsByDate = remember(allEventsByDate, selectedFilter) {
        if (selectedFilter == CalendarFilterType.ALL) {
            allEventsByDate
        } else {
            allEventsByDate.mapValues { (_, list) ->
                list.filter { it.calendarType == selectedFilter }
            }.filterValues { it.isNotEmpty() }
        }
    }

    val (monthHeading, monthSubheading) = remember(displayYear, displayMonth, selectedFilter, hijriOverrides) {
        MultiCalendarEngine.buildMonthHeaderPair(displayYear, displayMonth, selectedFilter, hijriOverrides)
    }

    val selectedBundle = remember(selectedDate, hijriOverrides) {
        MultiCalendarEngine.resolveDay(selectedDate, hijriOverrides)
    }

    val selectedDayEvents = filteredEventsByDate[selectedDate.isoKey].orEmpty()
    val monthEvents = remember(filteredEventsByDate) {
        filteredEventsByDate.values.flatten().sortedBy { it.dateIso }
    }

    val weekdayLabels = remember(selectedFilter) {
        when (selectedFilter) {
            CalendarFilterType.BANGLA -> MultiCalendarEngine.banglaShortWeekdays
            CalendarFilterType.HINDI_SAKA, CalendarFilterType.NEPALI_BS -> MultiCalendarEngine.hindiShortWeekdays
            else -> MultiCalendarEngine.englishShortWeekdays
        }
    }

    val daysInMonth = MultiCalendarEngine.daysInGregorianMonth(displayYear, displayMonth)
    val firstWeekdayOffset = MultiCalendarEngine.dayOfWeekIndex(SimpleGregorianDate(displayYear, displayMonth, 1))
    val totalCells = ((firstWeekdayOffset + daysInMonth + 6) / 7) * 7
    val rowCount = totalCells / 7

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_calendar_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // 1. Header Row with Online Update Action
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .widthIn(min = 180.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.profile_calendar_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.profile_calendar_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Update Online Button
                Surface(
                    onClick = { triggerOnlineSync(displayYear, displayMonth) },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .align(Alignment.CenterVertically)
                        .testTag("profile_calendar_online_update_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = stringResource(R.string.profile_calendar_update_online),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (isSyncing) {
                                stringResource(R.string.profile_calendar_updating)
                            } else {
                                stringResource(R.string.profile_calendar_update_online)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Online Sync Status Strip
            val currentSyncError = syncError
            val currentSyncSnapshot = syncSnapshot
            val syncStatusText = when {
                isSyncing -> "Syncing live dates & holidays online…"
                currentSyncError != null -> currentSyncError
                currentSyncSnapshot != null -> {
                    val fmt = remember { SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()) }
                    val timeStr = fmt.format(Date(currentSyncSnapshot.lastSyncedEpochMs))
                    val srcSummary = currentSyncSnapshot.syncedSources.joinToString(" • ").ifEmpty { "Online" }
                    "Updated online ($timeStr) • $srcSummary"
                }
                !isOnline -> "Offline — showing calculated multi-calendar dates"
                else -> "Tap Update to sync live Hijri dates & holidays online"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            syncError != null -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            syncSnapshot != null -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = when {
                        syncSnapshot != null && syncError == null -> Icons.Rounded.CloudDone
                        !isOnline || syncError != null -> Icons.Rounded.CloudOff
                        else -> Icons.Rounded.CloudSync
                    },
                    contentDescription = null,
                    tint = when {
                        syncError != null -> MaterialTheme.colorScheme.error
                        syncSnapshot != null -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = syncStatusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (syncError != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Optional Calendar Filter Row (English, Bangla, Hindi Saka, Hijri, Nepali BS)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(CalendarFilterType.entries, key = { it.name }) { filter ->
                    val isSelected = selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectFilter(filter) },
                        label = {
                            Text(
                                text = if (filter == CalendarFilterType.ALL || filter == CalendarFilterType.ENGLISH) {
                                    filter.shortLabel
                                } else {
                                    "${filter.shortLabel} (${filter.nativeLabel})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .tabPopScale(selected = isSelected)
                            .testTag("profile_calendar_filter_${filter.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Month Navigation Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (displayMonth == 1) {
                            displayMonth = 12
                            displayYear -= 1
                        } else {
                            displayMonth -= 1
                        }
                    },
                    modifier = Modifier.testTag("profile_calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous Month"
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = monthHeading,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = monthSubheading,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                IconButton(
                    onClick = {
                        if (displayMonth == 12) {
                            displayMonth = 1
                            displayYear += 1
                        } else {
                            displayMonth += 1
                        }
                    },
                    modifier = Modifier.testTag("profile_calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Next Month"
                    )
                }
            }

            // Jump to Today helper chip when browsing another month/date
            AnimatedVisibility(
                visible = displayYear != today.year || displayMonth != today.month || selectedDate != today
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = {
                            displayYear = today.year
                            displayMonth = today.month
                            selectedDate = today
                        },
                        modifier = Modifier.testTag("profile_calendar_today_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.profile_calendar_jump_today))
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 5. Weekday Header Row
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayLabels.forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (idx == 0) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 6. 7-Column Interactive Calendar Grid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (row in 0 until rowCount) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - firstWeekdayOffset + 1
                            if (dayNum in 1..daysInMonth) {
                                val cellDate = SimpleGregorianDate(displayYear, displayMonth, dayNum)
                                val isToday = cellDate == today
                                val isSelected = cellDate == selectedDate
                                val hasEvent = filteredEventsByDate.containsKey(cellDate.isoKey)

                                val (primaryDayLabel, secondaryDayLabel) = remember(
                                    cellDate,
                                    selectedFilter,
                                    hijriOverrides
                                ) {
                                    when (selectedFilter) {
                                        CalendarFilterType.ENGLISH -> dayNum.toString() to null
                                        CalendarFilterType.ALL -> {
                                            val b = MultiCalendarEngine.toBanglaDate(cellDate)
                                            dayNum.toString() to b.dayBanglaDigits
                                        }
                                        CalendarFilterType.BANGLA -> {
                                            val b = MultiCalendarEngine.toBanglaDate(cellDate)
                                            b.dayBanglaDigits to dayNum.toString()
                                        }
                                        CalendarFilterType.HINDI_SAKA -> {
                                            val s = MultiCalendarEngine.toSakaDate(cellDate)
                                            MultiCalendarEngine.toDevanagariDigits(s.day) to dayNum.toString()
                                        }
                                        CalendarFilterType.ISLAMIC_HIJRI -> {
                                            val h = MultiCalendarEngine.toHijriDate(cellDate, hijriOverrides)
                                            h.day.toString() to dayNum.toString()
                                        }
                                        CalendarFilterType.NEPALI_BS -> {
                                            val n = MultiCalendarEngine.toNepaliBsDate(cellDate)
                                            MultiCalendarEngine.toDevanagariDigits(n.day) to dayNum.toString()
                                        }
                                    }
                                }

                                val cellBg = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                    else -> Color.Transparent
                                }
                                val primaryTextColor = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    col == 0 -> MaterialTheme.colorScheme.error
                                    isToday -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                val secondaryTextColor = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(cellBg)
                                        .then(
                                            if (isToday && !isSelected) {
                                                Modifier.border(
                                                    1.2.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    RoundedCornerShape(12.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { selectedDate = cellDate }
                                        .padding(vertical = 4.dp)
                                        .testTag("profile_calendar_day_${cellDate.isoKey}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = primaryDayLabel,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = primaryTextColor,
                                            maxLines = 1
                                        )
                                        if (secondaryDayLabel != null) {
                                            Text(
                                                text = secondaryDayLabel,
                                                fontSize = 9.5.sp,
                                                color = secondaryTextColor,
                                                maxLines = 1
                                            )
                                        }
                                        if (hasEvent) {
                                            Spacer(modifier = Modifier.height(1.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(4.5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.tertiary
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 7. Selected Date Multi-Calendar Breakdown Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_calendar_selected_detail")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = MultiCalendarEngine.formatGregorianFull(selectedBundle.gregorian),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (selectedFilter == CalendarFilterType.ALL || selectedFilter == CalendarFilterType.BANGLA) {
                        CalendarConversionRow(
                            badge = "বাংলা",
                            primaryText = selectedBundle.bangla.formattedBangla,
                            secondaryText = "${selectedBundle.bangla.formattedEnglish} • ঋতু: ${selectedBundle.bangla.seasonBangla}"
                        )
                    }
                    if (selectedFilter == CalendarFilterType.ALL || selectedFilter == CalendarFilterType.HINDI_SAKA) {
                        CalendarConversionRow(
                            badge = "Saka",
                            primaryText = selectedBundle.saka.formattedHindi,
                            secondaryText = selectedBundle.saka.formattedEnglish
                        )
                    }
                    if (selectedFilter == CalendarFilterType.ALL || selectedFilter == CalendarFilterType.ISLAMIC_HIJRI) {
                        CalendarConversionRow(
                            badge = if (selectedBundle.hijri.isOnlineVerified) "Hijri • Live" else "Hijri",
                            primaryText = selectedBundle.hijri.formattedEnglish,
                            secondaryText = selectedBundle.hijri.formattedArabic
                        )
                    }
                    if (selectedFilter == CalendarFilterType.ALL || selectedFilter == CalendarFilterType.NEPALI_BS) {
                        CalendarConversionRow(
                            badge = "BS",
                            primaryText = selectedBundle.nepali.formattedNepali,
                            secondaryText = selectedBundle.nepali.formattedEnglish
                        )
                    }

                    if (selectedDayEvents.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        selectedDayEvents.forEach { ev ->
                            CalendarEventRow(event = ev, onClick = null)
                        }
                    }
                }
            }

            // 8. Online Synced Holidays / Events This Month
            if (monthEvents.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.profile_calendar_month_events),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    monthEvents.take(6).forEach { ev ->
                        val parsedDay = ev.dateIso.substringAfterLast('-').toIntOrNull()
                        CalendarEventRow(
                            event = ev,
                            onClick = if (parsedDay != null) {
                                {
                                    selectedDate = SimpleGregorianDate(displayYear, displayMonth, parsedDay)
                                }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarConversionRow(
    badge: String,
    primaryText: String,
    secondaryText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 108.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = primaryText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = secondaryText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CalendarEventRow(
    event: OnlineCalendarEvent,
    onClick: (() -> Unit)?
) {
    val dayNumber = event.dateIso.substringAfterLast('-').toIntOrNull()
    val monthNumber = event.dateIso.split('-').getOrNull(1)?.toIntOrNull()
    val shortDate = if (dayNumber != null && monthNumber != null && monthNumber in 1..12) {
        "$dayNumber ${MultiCalendarEngine.englishMonths[monthNumber - 1].take(3)}"
    } else {
        event.dateIso
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Event,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = shortDate,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = event.title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = event.calendarType.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}
