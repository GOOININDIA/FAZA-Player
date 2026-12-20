package com.example.ui.train

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.train.DataSourceTrust
import com.example.train.LiveTrainTracking
import com.example.train.StationStopState
import com.example.train.TrainStationStop
import com.example.ui.components.AutoFitText
import com.example.ui.theme.LiveStatusGreen
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Interactive zoomable & pannable railway route map plotting actual Indian Railways
 * station coordinates, completed/upcoming track segments, and live/cached train position.
 */
@Composable
fun FazaTrainRouteMap(
    stops: List<TrainStationStop>,
    tracking: LiveTrainTracking?,
    modifier: Modifier = Modifier
) {
    val validStops = remember(stops) {
        stops.filter { it.lat != 0.0 && it.lng != 0.0 }
    }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var inspectedStop by remember(stops, tracking) {
        mutableStateOf(
            validStops.firstOrNull { it.stopState == StationStopState.CURRENT }
                ?: validStops.firstOrNull()
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "train_map_pulse")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 10f,
        targetValue = 26f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_radius"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    val textMeasurer = rememberTextMeasurer()

    val trustLabel = when (tracking?.trustLevel) {
        DataSourceTrust.CONFIRMED_LIVE -> "LIVE GPS / NTES"
        DataSourceTrust.ESTIMATED -> "ESTIMATED POS"
        DataSourceTrust.CACHED_OFFLINE -> "CACHED POS"
        DataSourceTrust.SCHEDULED, null -> "SCHEDULED ROUTE"
    }
    val trustColor = when (tracking?.trustLevel) {
        DataSourceTrust.CONFIRMED_LIVE -> LiveStatusGreen
        DataSourceTrust.ESTIMATED -> Color(0xFFF59E0B)
        DataSourceTrust.CACHED_OFFLINE -> Color(0xFF94A3B8)
        DataSourceTrust.SCHEDULED, null -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0A1220),
        border = BorderStroke(1.dp, Color(0xFF1F304D)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("faza_train_route_map")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(Color(0xFF09111E))
                    .pointerInput(validStops) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                            zoom = nextZoom
                            val maxPan = (nextZoom - 1f) * 320f
                            panOffset = Offset(
                                (panOffset.x + pan.x).coerceIn(-maxPan, maxPan),
                                (panOffset.y + pan.y).coerceIn(-maxPan, maxPan)
                            )
                        }
                    }
                    .pointerInput(validStops, zoom, panOffset) {
                        detectTapGestures { tap ->
                            if (validStops.isEmpty()) return@detectTapGestures
                            val proj = projectRoutePoints(
                                stops = validStops,
                                tracking = tracking,
                                width = size.width.toFloat(),
                                height = size.height.toFloat(),
                                zoom = zoom,
                                pan = panOffset
                            )
                            var nearest: TrainStationStop? = null
                            var minDist = 64f
                            proj.stopPoints.forEachIndexed { idx, pt ->
                                val d = hypot(pt.x - tap.x, pt.y - tap.y)
                                if (d < minDist) {
                                    minDist = d
                                    nearest = validStops[idx]
                                }
                            }
                            if (nearest != null) {
                                inspectedStop = nearest
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle railway radar grid
                    val gridStep = 36.dp.toPx()
                    val gridColor = Color(0xFF172742)
                    var gx = 0f
                    while (gx <= size.width) {
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                        gx += gridStep
                    }
                    var gy = 0f
                    while (gy <= size.height) {
                        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                        gy += gridStep
                    }

                    if (validStops.isNotEmpty()) {
                        val proj = projectRoutePoints(
                            stops = validStops,
                            tracking = tracking,
                            width = size.width,
                            height = size.height,
                            zoom = zoom,
                            pan = panOffset
                        )

                        val currentIndex = validStops.indexOfFirst { it.stopState == StationStopState.CURRENT }

                        // Upcoming dashed route line
                        if (proj.stopPoints.size >= 2) {
                            val fullPath = Path().apply {
                                moveTo(proj.stopPoints.first().x, proj.stopPoints.first().y)
                                for (i in 1 until proj.stopPoints.size) {
                                    lineTo(proj.stopPoints[i].x, proj.stopPoints[i].y)
                                }
                            }
                            drawPath(
                                path = fullPath,
                                color = Color(0xFF334B73),
                                style = Stroke(
                                    width = 3.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                )
                            )

                            // Completed solid glowing segment
                            if (currentIndex > 0) {
                                val donePath = Path().apply {
                                    moveTo(proj.stopPoints.first().x, proj.stopPoints.first().y)
                                    for (i in 1..min(currentIndex, proj.stopPoints.lastIndex)) {
                                        lineTo(proj.stopPoints[i].x, proj.stopPoints[i].y)
                                    }
                                    proj.trainPoint?.let { tp ->
                                        lineTo(tp.x, tp.y)
                                    }
                                }
                                drawPath(
                                    path = donePath,
                                    color = Color(0xFF3B82F6),
                                    style = Stroke(
                                        width = 4.5.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        // Station nodes + codes
                        proj.stopPoints.forEachIndexed { idx, pt ->
                            val stop = validStops[idx]
                            val isSelected = inspectedStop?.stationCode == stop.stationCode
                            val nodeColor = when (stop.stopState) {
                                StationStopState.COMPLETED -> Color(0xFF38BDF8)
                                StationStopState.CURRENT -> LiveStatusGreen
                                StationStopState.UPCOMING -> Color(0xFF64748B)
                            }
                            if (isSelected) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.28f),
                                    radius = 12.dp.toPx(),
                                    center = pt
                                )
                            }
                            drawCircle(
                                color = Color(0xFF09111E),
                                radius = if (isSelected) 7.5.dp.toPx() else 5.5.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = nodeColor,
                                radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                                center = pt
                            )

                            val shouldLabel = idx == 0 ||
                                idx == validStops.lastIndex ||
                                stop.stopState == StationStopState.CURRENT ||
                                isSelected ||
                                zoom > 1.35f ||
                                validStops.size <= 7
                            if (shouldLabel) {
                                drawStationBadge(
                                    measurer = textMeasurer,
                                    code = stop.stationCode,
                                    anchor = pt,
                                    isCurrent = stop.stopState == StationStopState.CURRENT,
                                    canvasWidth = size.width,
                                    canvasHeight = size.height
                                )
                            }
                        }

                        // Animated Train Marker
                        proj.trainPoint?.let { tp ->
                            drawCircle(
                                color = trustColor.copy(alpha = pulseAlpha),
                                radius = pulseRadius.dp.toPx() * 0.65f,
                                center = tp
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 10.dp.toPx(),
                                center = tp
                            )
                            drawCircle(
                                color = trustColor,
                                radius = 7.5.dp.toPx(),
                                center = tp
                            )
                        }
                    }
                }

                // Top-left Map Trust Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC0D1729),
                    border = BorderStroke(1.dp, trustColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(trustColor)
                        )
                        Text(
                            text = trustLabel,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = OutfitFontFamily
                        )
                    }
                }

                // Top-right Zoom & Reset Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MapControlButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Zoom in map",
                        onClick = { zoom = (zoom * 1.35f).coerceIn(1f, 4f) }
                    )
                    MapControlButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = "Zoom out map",
                        onClick = {
                            zoom = (zoom / 1.35f).coerceIn(1f, 4f)
                            if (zoom <= 1.05f) panOffset = Offset.Zero
                        }
                    )
                    MapControlButton(
                        icon = Icons.Rounded.MyLocation,
                        contentDescription = "Reset map view",
                        onClick = {
                            zoom = 1f
                            panOffset = Offset.Zero
                        }
                    )
                }
            }

            // Selected station inspector bar
            inspectedStop?.let { stop ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF101B2E))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Train,
                        contentDescription = null,
                        tint = trustColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        AutoFitText(
                            text = "${stop.stationName} (${stop.stationCode})",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            minVisualSizeDp = 8.5.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val arr = if (tracking != null) stop.expectedArrival else stop.scheduledArrival
                        val dep = if (tracking != null) stop.expectedDeparture else stop.scheduledDeparture
                        AutoFitText(
                            text = "Km ${stop.distanceKm.toInt()} • Arr $arr • Dep $dep" +
                                if (stop.platform.isNotBlank()) " • PF ${stop.platform}" else "",
                            color = Color(0xFF94A3B8),
                            style = MaterialTheme.typography.labelSmall,
                            minVisualSizeDp = 7.5.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text(
                        text = "${zoom.let { "%.1fx".format(it) }}",
                        color = Color(0xFF60A5FA),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color(0xCC0F192B),
        border = BorderStroke(1.dp, Color(0xFF283D61)),
        modifier = Modifier.size(48.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private data class RouteProjection(
    val stopPoints: List<Offset>,
    val trainPoint: Offset?
)

private fun projectRoutePoints(
    stops: List<TrainStationStop>,
    tracking: LiveTrainTracking?,
    width: Float,
    height: Float,
    zoom: Float,
    pan: Offset
): RouteProjection {
    val allLats = stops.map { it.lat } + listOfNotNull(tracking?.currentLat)
    val allLngs = stops.map { it.lng } + listOfNotNull(tracking?.currentLng)
    val minLat = allLats.minOrNull() ?: 8.0
    val maxLat = allLats.maxOrNull() ?: 33.0
    val minLng = allLngs.minOrNull() ?: 68.0
    val maxLng = allLngs.maxOrNull() ?: 96.0

    val spanLat = max(0.6, maxLat - minLat)
    val spanLng = max(0.6, maxLng - minLng)
    val padX = width * 0.14f
    val padY = height * 0.18f
    val usableW = (width - padX * 2f).coerceAtLeast(1f)
    val usableH = (height - padY * 2f).coerceAtLeast(1f)
    val centerX = width / 2f
    val centerY = height / 2f

    fun mapCoord(lat: Double, lng: Double): Offset {
        val nx = ((lng - minLng) / spanLng).toFloat()
        val ny = (1.0 - (lat - minLat) / spanLat).toFloat()
        val baseX = padX + nx * usableW
        val baseY = padY + ny * usableH
        return Offset(
            x = centerX + (baseX - centerX) * zoom + pan.x,
            y = centerY + (baseY - centerY) * zoom + pan.y
        )
    }

    val stopPts = stops.map { mapCoord(it.lat, it.lng) }
    val trainPt = when {
        tracking?.currentLat != null && tracking.currentLng != null ->
            mapCoord(tracking.currentLat, tracking.currentLng)
        else -> {
            val currentIdx = stops.indexOfFirst { it.stopState == StationStopState.CURRENT }
            if (currentIdx >= 0) stopPts[currentIdx] else null
        }
    }
    return RouteProjection(stopPts, trainPt)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStationBadge(
    measurer: TextMeasurer,
    code: String,
    anchor: Offset,
    isCurrent: Boolean,
    canvasWidth: Float,
    canvasHeight: Float
) {
    val result = measurer.measure(
        text = code,
        style = TextStyle(
            color = if (isCurrent) LiveStatusGreen else Color(0xFFE2E8F0),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    )
    val textX = (anchor.x - result.size.width / 2f).coerceIn(6f, canvasWidth - result.size.width - 6f)
    val textY = (anchor.y - result.size.height - 8.dp.toPx()).coerceIn(6f, canvasHeight - result.size.height - 6f)
    drawText(
        textLayoutResult = result,
        topLeft = Offset(textX, textY)
    )
}
