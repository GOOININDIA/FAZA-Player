package com.example.ui.train

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.train.DataSourceTrust
import com.example.train.LiveTrainTracking
import com.example.train.StationStopState
import com.example.train.TrainSchedule
import com.example.train.TrainStationStop
import com.example.train.TrainTrackingUiState
import com.example.ui.components.AutoFitText
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.LiveStatusGreen
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FazaTrainDashboard(
    state: TrainTrackingUiState.Ready,
    isOnline: Boolean,
    isRefreshing: Boolean,
    selectedStartDayOffset: Int,
    autoRefreshEnabled: Boolean,
    liveAlertsEnabled: Boolean,
    onSelectStartDayOffset: (Int) -> Unit,
    onRefresh: () -> Unit,
    onToggleFavourite: () -> Unit,
    onToggleDownloadOffline: () -> Unit,
    onToggleAutoRefresh: () -> Unit,
    onToggleLiveAlerts: (Boolean) -> Unit,
    onShareText: () -> String?,
    onBackToSearch: () -> Unit
) {
    val context = LocalContext.current
    val schedule = state.schedule
    val tracking = state.tracking
    val displayStops = tracking?.stops?.takeIf { it.isNotEmpty() } ?: schedule.stops

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleLiveAlerts(granted)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val isTwoPane = metrics.isTabletOrFoldable && maxWidth >= 700.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Dashboard Bar
            DashboardTopBar(
                schedule = schedule,
                isOnline = isOnline,
                isRefreshing = isRefreshing,
                liveAlertsEnabled = liveAlertsEnabled,
                onBack = onBackToSearch,
                onRefresh = onRefresh,
                onToggleFavourite = onToggleFavourite,
                onToggleDownloadOffline = onToggleDownloadOffline,
                onToggleAlerts = {
                    if (liveAlertsEnabled) {
                        onToggleLiveAlerts(false)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onToggleLiveAlerts(true)
                    }
                },
                onShare = {
                    val shareBody = onShareText() ?: return@DashboardTopBar
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "${schedule.trainNumber} ${schedule.trainName}")
                        putExtra(Intent.EXTRA_TEXT, shareBody)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share train status"))
                }
            )

            if (isTwoPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = metrics.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            DashboardOverviewBlock(
                                schedule = schedule,
                                tracking = tracking,
                                noticeMessage = state.noticeMessage,
                                isOnline = isOnline,
                                selectedStartDayOffset = selectedStartDayOffset,
                                autoRefreshEnabled = autoRefreshEnabled,
                                onSelectStartDayOffset = onSelectStartDayOffset,
                                onToggleAutoRefresh = onToggleAutoRefresh,
                                displayStops = displayStops
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        item {
                            RouteTimelineHeader(
                                stopCount = displayStops.size,
                                trustLevel = tracking?.trustLevel ?: DataSourceTrust.SCHEDULED
                            )
                        }
                        itemsIndexed(
                            items = displayStops,
                            key = { idx, stop -> "${stop.stationCode}_$idx" }
                        ) { idx, stop ->
                            TrainRouteTimelineRow(
                                stop = stop,
                                isFirst = idx == 0,
                                isLast = idx == displayStops.lastIndex,
                                showLiveColumns = tracking != null
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = metrics.horizontalPadding,
                        end = metrics.horizontalPadding,
                        top = 10.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "overview") {
                        DashboardOverviewBlock(
                            schedule = schedule,
                            tracking = tracking,
                            noticeMessage = state.noticeMessage,
                            isOnline = isOnline,
                            selectedStartDayOffset = selectedStartDayOffset,
                            autoRefreshEnabled = autoRefreshEnabled,
                            onSelectStartDayOffset = onSelectStartDayOffset,
                            onToggleAutoRefresh = onToggleAutoRefresh,
                            displayStops = displayStops
                        )
                    }

                    item(key = "timeline_header") {
                        RouteTimelineHeader(
                            stopCount = displayStops.size,
                            trustLevel = tracking?.trustLevel ?: DataSourceTrust.SCHEDULED
                        )
                    }

                    itemsIndexed(
                        items = displayStops,
                        key = { idx, stop -> "${stop.stationCode}_$idx" }
                    ) { idx, stop ->
                        TrainRouteTimelineRow(
                            stop = stop,
                            isFirst = idx == 0,
                            isLast = idx == displayStops.lastIndex,
                            showLiveColumns = tracking != null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTopBar(
    schedule: TrainSchedule,
    isOnline: Boolean,
    isRefreshing: Boolean,
    liveAlertsEnabled: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleFavourite: () -> Unit,
    onToggleDownloadOffline: () -> Unit,
    onToggleAlerts: () -> Unit,
    onShare: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("faza_train_dashboard_back")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to search")
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = schedule.trainNumber,
                                fontFamily = SplineSansMonoFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = schedule.trainType,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        ConnectivityStatusPill(isOnline = isOnline)
                    }
                    AutoFitText(
                        text = schedule.trainName,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium,
                        minVisualSizeDp = 9.5.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier.testTag("faza_train_refresh_btn")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh live status")
                    }
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("faza_train_share_btn")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share train status")
                }
            }

            // Secondary Action Strip: Favourite, Save Offline, Live Alerts, Running Days
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionToggleChip(
                    icon = if (schedule.isFavourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = if (schedule.isFavourite) "Favourited" else "Favourite",
                    active = schedule.isFavourite,
                    activeColor = Color(0xFFEF4444),
                    onClick = onToggleFavourite,
                    testTag = "faza_train_fav_toggle"
                )
                ActionToggleChip(
                    icon = if (schedule.isDownloadedOffline) Icons.Rounded.Bookmark else Icons.Rounded.DownloadForOffline,
                    label = if (schedule.isDownloadedOffline) "Saved Offline" else "Download Offline",
                    active = schedule.isDownloadedOffline,
                    activeColor = LiveStatusGreen,
                    onClick = onToggleDownloadOffline,
                    testTag = "faza_train_offline_toggle"
                )
                ActionToggleChip(
                    icon = if (liveAlertsEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                    label = if (liveAlertsEnabled) "Alerts On" else "Alerts",
                    active = liveAlertsEnabled,
                    activeColor = MaterialTheme.colorScheme.primary,
                    onClick = onToggleAlerts,
                    testTag = "faza_train_alerts_toggle"
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = "Runs: ${schedule.runsOnText()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardOverviewBlock(
    schedule: TrainSchedule,
    tracking: LiveTrainTracking?,
    noticeMessage: String?,
    isOnline: Boolean,
    selectedStartDayOffset: Int,
    autoRefreshEnabled: Boolean,
    onSelectStartDayOffset: (Int) -> Unit,
    onToggleAutoRefresh: () -> Unit,
    displayStops: List<TrainStationStop>
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Start-Day Selector (Today / Yesterday / 2 Days Ago)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(0 to "Started Today", -1 to "Yesterday", -2 to "2 Days Ago").forEach { (offset, label) ->
                val selected = selectedStartDayOffset == offset
                Surface(
                    onClick = { onSelectStartDayOffset(offset) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 40.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = !noticeMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (!isOnline || tracking?.trustLevel == DataSourceTrust.CACHED_OFFLINE) {
                    Color(0xFF2B2111)
                } else {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                },
                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = noticeMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Live / Cached / Scheduled Status Hero Card
        LiveStatusSummaryCard(
            schedule = schedule,
            tracking = tracking,
            autoRefreshEnabled = autoRefreshEnabled,
            isOnline = isOnline,
            onToggleAutoRefresh = onToggleAutoRefresh
        )

        // Interactive Route Map
        FazaTrainRouteMap(
            stops = displayStops,
            tracking = tracking
        )
    }
}

@Composable
private fun LiveStatusSummaryCard(
    schedule: TrainSchedule,
    tracking: LiveTrainTracking?,
    autoRefreshEnabled: Boolean,
    isOnline: Boolean,
    onToggleAutoRefresh: () -> Unit
) {
    val trust = tracking?.trustLevel ?: DataSourceTrust.SCHEDULED
    val badgeText = when (trust) {
        DataSourceTrust.CONFIRMED_LIVE -> "CONFIRMED LIVE"
        DataSourceTrust.ESTIMATED -> "ESTIMATED LIVE"
        DataSourceTrust.CACHED_OFFLINE -> "CACHED (OFFLINE)"
        DataSourceTrust.SCHEDULED -> "SCHEDULED TIMETABLE"
    }
    val badgeColor = when (trust) {
        DataSourceTrust.CONFIRMED_LIVE -> LiveStatusGreen
        DataSourceTrust.ESTIMATED -> Color(0xFFF59E0B)
        DataSourceTrust.CACHED_OFFLINE -> Color(0xFF94A3B8)
        DataSourceTrust.SCHEDULED -> MaterialTheme.colorScheme.primary
    }
    val formattedUpdated = remember(tracking?.lastUpdatedMillis) {
        val ts = tracking?.lastUpdatedMillis ?: 0L
        if (ts > 0L) SimpleDateFormat("dd MMM, hh:mm:ss a", Locale.getDefault()).format(Date(ts)) else "Static Timetable"
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("faza_train_status_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = badgeText,
                        color = badgeColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (tracking != null) {
                    val delayText = if (tracking.delayMinutes > 0) {
                        "Delayed ${tracking.delayMinutes}m"
                    } else {
                        "On Time"
                    }
                    val delayColor = if (tracking.delayMinutes > 0) Color(0xFFEF4444) else LiveStatusGreen
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = delayColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = delayText,
                            color = delayColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = tracking?.statusSummary
                    ?: "${schedule.sourceName} (${schedule.sourceCode}) → ${schedule.destinationName} (${schedule.destinationCode})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                fontFamily = OutfitFontFamily
            )

            // Previous -> Current -> Next Station Strip
            if (tracking != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StationTripletPill(
                        label = "Previous",
                        code = tracking.previousStationCode ?: "--",
                        name = tracking.previousStationName ?: "Origin",
                        highlight = false,
                        modifier = Modifier.weight(1f)
                    )
                    StationTripletPill(
                        label = "Current",
                        code = tracking.currentStationCode.ifBlank { "--" },
                        name = tracking.currentStationName.ifBlank { "En route" },
                        highlight = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    StationTripletPill(
                        label = "Next",
                        code = tracking.nextStationCode ?: "--",
                        name = tracking.nextStationName ?: "Destination",
                        highlight = false,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Speed + Platform + Distance Progress
                val totalKm = tracking.totalDistanceKm.takeIf { it > 0.0 } ?: schedule.totalDistanceKm
                val coveredKm = tracking.coveredDistanceKm
                val remainKm = (totalKm - coveredKm).coerceAtLeast(0.0)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { tracking.routeProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = badgeColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Covered: ${coveredKm.toInt()} km",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Left: ${remainKm.toInt()} km / ${totalKm.toInt()} km",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (tracking.speedKmh != null) {
                        MetricBadge(
                            icon = Icons.Rounded.Speed,
                            text = "${tracking.speedKmh} km/h"
                        )
                    }
                    if (!tracking.platformNumber.isNullOrBlank()) {
                        MetricBadge(
                            icon = Icons.Rounded.Train,
                            text = "PF ${tracking.platformNumber}"
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Updated: $formattedUpdated",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Static scheduled summary metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricBadge(
                        icon = Icons.Rounded.Train,
                        text = "${schedule.stops.size} stops • ${schedule.totalDistanceKm.toInt()} km"
                    )
                    if (schedule.durationText.isNotBlank()) {
                        MetricBadge(
                            icon = Icons.Rounded.Schedule,
                            text = schedule.durationText
                        )
                    }
                }
            }

            if (isOnline) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Auto-refresh live status (every 45s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = autoRefreshEnabled,
                        onCheckedChange = { onToggleAutoRefresh() }
                    )
                }
            }
        }
    }
}

@Composable
private fun StationTripletPill(
    label: String,
    code: String,
    name: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = if (highlight) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )
            Text(
                text = code,
                fontFamily = SplineSansMonoFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            AutoFitText(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minVisualSizeDp = 7.5.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MetricBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun RouteTimelineHeader(
    stopCount: Int,
    trustLevel: DataSourceTrust
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Route Timeline ($stopCount stations)",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = when (trustLevel) {
                DataSourceTrust.CONFIRMED_LIVE, DataSourceTrust.ESTIMATED -> "Scheduled / Expected"
                DataSourceTrust.CACHED_OFFLINE -> "Cached Times"
                DataSourceTrust.SCHEDULED -> "Official Schedule"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TrainRouteTimelineRow(
    stop: TrainStationStop,
    isFirst: Boolean,
    isLast: Boolean,
    showLiveColumns: Boolean
) {
    val isCurrent = stop.stopState == StationStopState.CURRENT
    val isCompleted = stop.stopState == StationStopState.COMPLETED
    val railColor = when (stop.stopState) {
        StationStopState.COMPLETED -> MaterialTheme.colorScheme.primary
        StationStopState.CURRENT -> LiveStatusGreen
        StationStopState.UPCOMING -> MaterialTheme.colorScheme.outlineVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isCurrent) LiveStatusGreen.copy(alpha = 0.08f) else Color.Transparent,
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Distance + Day column
        Column(
            modifier = Modifier.width(56.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "${stop.distanceKm.toInt()} km",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Day ${stop.day}",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }

        // Center Track Node
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(68.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!isFirst) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .width(3.dp)
                        .height(34.dp)
                        .background(railColor)
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .width(3.dp)
                        .height(34.dp)
                        .background(if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                )
            }

            if (isCurrent) {
                Surface(
                    shape = CircleShape,
                    color = LiveStatusGreen,
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Train,
                            contentDescription = "Current station",
                            tint = Color.Black,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            } else if (isCompleted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Completed station",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(16.dp)
                        .background(MaterialTheme.colorScheme.background, CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline)
                )
            }
        }

        // Station Details + Scheduled / Expected Times
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AutoFitText(
                    text = stop.stationName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    minVisualSizeDp = 8.5.dp,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = stop.stationCode,
                    fontFamily = SplineSansMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (stop.haltMinutes > 0) {
                    Text(
                        text = "Halt ${stop.haltMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (stop.platform.isNotBlank()) {
                    Text(
                        text = "PF ${stop.platform}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                if (showLiveColumns) {
                    val srcBadge = when (stop.arrivalSource) {
                        DataSourceTrust.CONFIRMED_LIVE -> "LIVE"
                        DataSourceTrust.ESTIMATED -> "EST"
                        DataSourceTrust.CACHED_OFFLINE -> "CACHED"
                        DataSourceTrust.SCHEDULED -> "SCHED"
                    }
                    Text(
                        text = srcBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (stop.arrivalSource) {
                            DataSourceTrust.CONFIRMED_LIVE -> LiveStatusGreen
                            DataSourceTrust.ESTIMATED -> Color(0xFFF59E0B)
                            DataSourceTrust.CACHED_OFFLINE -> Color(0xFF94A3B8)
                            DataSourceTrust.SCHEDULED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        // Right Times Column (Scheduled vs Expected)
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val arrDisplay = if (showLiveColumns) stop.expectedArrival else stop.scheduledArrival
            val depDisplay = if (showLiveColumns) stop.expectedDeparture else stop.scheduledDeparture
            Text(
                text = "$arrDisplay / $depDisplay",
                fontFamily = SplineSansMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                color = if (showLiveColumns && stop.delayMinutes > 0) Color(0xFFFBBF24) else MaterialTheme.colorScheme.onSurface
            )
            if (showLiveColumns && (stop.expectedArrival != stop.scheduledArrival || stop.delayMinutes > 0)) {
                Text(
                    text = "Sch ${stop.scheduledArrival}",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ConnectivityStatusPill(isOnline: Boolean) {
    val color = if (isOnline) LiveStatusGreen else Color(0xFFF59E0B)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.testTag("faza_train_connectivity_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = if (isOnline) "ONLINE" else "OFFLINE",
                color = color,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ActionToggleChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (active) activeColor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (active) activeColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 40.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (active) activeColor else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
