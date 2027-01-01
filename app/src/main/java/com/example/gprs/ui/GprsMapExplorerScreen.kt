package com.example.gprs.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gprs.engine.GprsFormatters
import com.example.gprs.model.GprsLocationHistoryItem
import com.example.gprs.model.GprsMapType
import com.example.gprs.model.GprsSearchResult
import com.example.gprs.model.GprsUiState

private enum class MapSubTab(val label: String) {
    FAVOURITES("Favourites"),
    HISTORY("History")
}

@Composable
fun GprsMapExplorerScreen(
    state: GprsUiState,
    mapBitmap: Bitmap?,
    onBack: () -> Unit,
    onMapTypeChange: (GprsMapType) -> Unit,
    onZoomDelta: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRunSearch: () -> Unit,
    onSelectSearchResult: (GprsSearchResult) -> Unit,
    onReturnToLiveGps: () -> Unit,
    onSaveFavourite: () -> Unit,
    onRemoveFavourite: (String) -> Unit,
    onDeleteHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onSetDistanceRef: (GprsLocationHistoryItem?) -> Unit,
    onOpenInGoogleMaps: (Double, Double, String) -> Unit,
    onShareCurrentLocation: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var subTab by remember { mutableStateOf(MapSubTab.FAVOURITES) }
    var manualMapRotationDeg by remember { mutableFloatStateOf(0f) }
    var autoRotateWithCompass by remember { mutableStateOf(false) }
    val targetMapRotation = if (autoRotateWithCompass && state.hasCompassSensor) {
        -state.compassDegrees
    } else {
        manualMapRotationDeg
    }
    val animatedMapRotation by animateFloatAsState(
        targetValue = targetMapRotation,
        animationSpec = tween(durationMillis = 260),
        label = "gprs_map_rotation"
    )
    val loc = state.location

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("gprs_map_back")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Live GPS Map",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = if (loc.isManualSearch) "Pinned search location" else "Live device coordinates",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            IconButton(onClick = onShareCurrentLocation) {
                Icon(Icons.Rounded.Share, contentDescription = "Share location", tint = cs.primary)
            }
            IconButton(
                onClick = {
                    if (loc.isAvailable) {
                        onOpenInGoogleMaps(loc.latitude, loc.longitude, GprsFormatters.locationHeadline(loc))
                    }
                }
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = "Open in Google Maps", tint = cs.primary)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Address Search Bar
            item(key = "search_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search address, city, or landmark…") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.isSearchingAddress) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                IconButton(onClick = onRunSearch) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Search address")
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onRunSearch() }),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gprs_address_search_input")
                    )

                    if (state.searchResults.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
                        ) {
                            Column {
                                state.searchResults.forEach { res ->
                                    Surface(
                                        onClick = { onSelectSearchResult(res) },
                                        color = cs.surfaceContainerLow
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = res.shortName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = cs.onSurface
                                            )
                                            Text(
                                                text = res.displayName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Map Type Chips
            item(key = "map_types") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GprsMapType.entries.forEach { mt ->
                        FilterChip(
                            selected = state.activeMapType == mt,
                            onClick = { onMapTypeChange(mt) },
                            label = { Text(mt.label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("gprs_map_type_${mt.name.lowercase()}")
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Z${state.activeMapZoom}",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Map Rotation Controls Row
            item(key = "map_rotation_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !autoRotateWithCompass && manualMapRotationDeg == 0f,
                        onClick = {
                            autoRotateWithCompass = false
                            manualMapRotationDeg = 0f
                        },
                        leadingIcon = { Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("North Up") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("gprs_map_north_up_chip")
                    )
                    FilterChip(
                        selected = autoRotateWithCompass,
                        onClick = { autoRotateWithCompass = !autoRotateWithCompass },
                        leadingIcon = { Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Auto-Rotate") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("gprs_map_auto_rotate_chip")
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${(((animatedMapRotation % 360f) + 360f) % 360f).toInt()}°",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Live Map Tile Card
            item(key = "map_preview") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerHighest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        if (mapBitmap != null) {
                            val coverScale = if (animatedMapRotation % 90f == 0f) {
                                if ((animatedMapRotation.toInt() / 90) % 2 == 0) 1f else 1.48f
                            } else 1.62f
                            Image(
                                bitmap = mapBitmap.asImageBitmap(),
                                contentDescription = "Live GPS Map Preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        rotationZ = animatedMapRotation
                                        scaleX = coverScale
                                        scaleY = coverScale
                                    }
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = cs.primary)
                            }
                        }

                        // Compass / North reset badge
                        Surface(
                            onClick = {
                                autoRotateWithCompass = false
                                manualMapRotationDeg = 0f
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = cs.surfaceContainerLow.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .testTag("gprs_map_compass_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Explore,
                                    contentDescription = "Reset map to North",
                                    tint = cs.primary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .graphicsLayer { rotationZ = animatedMapRotation }
                                )
                                Text(
                                    text = if (autoRotateWithCompass) "Compass" else if (manualMapRotationDeg == 0f) "N" else "${manualMapRotationDeg.toInt()}°",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                            }
                        }

                        // Zoom + Rotate + Recenter controls
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerLow.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
                            ) {
                                IconButton(
                                    onClick = {
                                        autoRotateWithCompass = false
                                        manualMapRotationDeg = (manualMapRotationDeg + 90f) % 360f
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("gprs_map_rotate_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate map 90°", tint = cs.onSurface)
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerLow.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
                            ) {
                                IconButton(
                                    onClick = { onZoomDelta(1) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Zoom in", tint = cs.onSurface)
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerLow.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
                            ) {
                                IconButton(
                                    onClick = { onZoomDelta(-1) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", tint = cs.onSurface)
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = cs.primary
                            ) {
                                IconButton(
                                    onClick = onReturnToLiveGps,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = "Use live GPS", tint = cs.onPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // Current Location Telemetry Card
            item(key = "telemetry_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = GprsFormatters.locationHeadline(loc),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        if (loc.address.isNotBlank()) {
                            Text(
                                text = loc.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        if (loc.isAvailable) {
                            Text(
                                text = GprsFormatters.formatCoordinates(loc.latitude, loc.longitude, state.settings.coordFormat),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = cs.primary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TelemetryPill("Elevation", GprsFormatters.formatAltitude(loc.altitudeM), Modifier.weight(1f))
                            TelemetryPill("Compass", GprsFormatters.formatCompass(state.compassDegrees), Modifier.weight(1f))
                            TelemetryPill("Accuracy", GprsFormatters.formatAccuracy(loc.accuracyM), Modifier.weight(1f))
                        }

                        // Distance & Elevation Delta vs selected reference waypoint
                        val ref = state.distanceReference
                        if (ref != null && loc.isAvailable) {
                            val distM = GprsFormatters.haversineDistanceMeters(
                                loc.latitude, loc.longitude, ref.latitude, ref.longitude
                            )
                            val elevDelta = GprsFormatters.formatElevationDelta(loc.altitudeM, ref.altitudeM)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cs.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Straighten, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Distance to ${ref.customLabel.ifBlank { ref.locationName }}: ${GprsFormatters.formatDistance(distM)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onPrimaryContainer
                                        )
                                        if (elevDelta != null) {
                                            Text(
                                                text = "Elevation change: $elevDelta",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onPrimaryContainer.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onSetDistanceRef(null) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear distance pin", tint = cs.onPrimaryContainer)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSaveFavourite,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Favourite")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (loc.isAvailable) {
                                        onOpenInGoogleMaps(loc.latitude, loc.longitude, GprsFormatters.locationHeadline(loc))
                                    }
                                },
                                enabled = loc.isAvailable,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Google Maps")
                            }
                        }
                    }
                }
            }

            // Favourites / History Tabs
            item(key = "subtabs") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = subTab == MapSubTab.FAVOURITES,
                        onClick = { subTab = MapSubTab.FAVOURITES },
                        leadingIcon = { Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Favourites (${state.favouriteLocations.size})") }
                    )
                    FilterChip(
                        selected = subTab == MapSubTab.HISTORY,
                        onClick = { subTab = MapSubTab.HISTORY },
                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("History (${state.locationHistory.size})") }
                    )
                    if (subTab == MapSubTab.HISTORY && state.locationHistory.isNotEmpty()) {
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = onClearHistory) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear history", tint = cs.error)
                        }
                    }
                }
            }

            val itemsList = if (subTab == MapSubTab.FAVOURITES) state.favouriteLocations else state.locationHistory
            if (itemsList.isEmpty()) {
                item(key = "empty_list") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (subTab == MapSubTab.FAVOURITES) {
                                "No favourite locations yet. Save your current spot above."
                            } else if (!state.settings.saveLocationHistory) {
                                "Location history is paused in FAZA GPRS Settings."
                            } else {
                                "Your recent GPS checkpoints will appear here."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(itemsList, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.customLabel.ifBlank { item.locationName.ifBlank { "Saved Spot" } },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = GprsFormatters.formatCoordinates(item.latitude, item.longitude, state.settings.coordFormat),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = cs.primary
                                )
                                Text(
                                    text = GprsFormatters.formatDateTime(item.timestampMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onSetDistanceRef(item) }) {
                                Icon(Icons.Rounded.Straighten, contentDescription = "Measure distance", tint = cs.primary)
                            }
                            IconButton(
                                onClick = {
                                    onOpenInGoogleMaps(item.latitude, item.longitude, item.locationName)
                                }
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = "Open in Google Maps", tint = cs.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = {
                                    if (subTab == MapSubTab.FAVOURITES) onRemoveFavourite(item.id)
                                    else onDeleteHistoryItem(item.id)
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = cs.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(label: String, value: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerHighest,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
