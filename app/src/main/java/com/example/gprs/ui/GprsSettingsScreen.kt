package com.example.gprs.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.gprs.model.GprsAccuracyMode
import com.example.gprs.model.GprsCameraFacing
import com.example.gprs.model.GprsCoordFormat
import com.example.gprs.model.GprsFlashMode
import com.example.gprs.model.GprsMapPosition
import com.example.gprs.model.GprsMapSize
import com.example.gprs.model.GprsMapType
import com.example.gprs.model.GprsPhotoFormat
import com.example.gprs.model.GprsPhotoResolution
import com.example.gprs.model.GprsSettings
import com.example.gprs.model.GprsUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GprsSettingsScreen(
    state: GprsUiState,
    onBack: () -> Unit,
    onUpdateSettings: ((GprsSettings) -> GprsSettings) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onClearLocationHistory: () -> Unit,
    onClearTileCache: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val s = state.settings
    var watermarkDraft by remember(s.watermarkText) { mutableStateOf(s.watermarkText) }
    var folderDraft by remember(s.saveFolderName) { mutableStateOf(s.saveFolderName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("gprs_settings_back")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FAZA GPRS Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = "Camera, GPS, Maps, Templates, Photos & Privacy",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Camera Settings
            item(key = "camera_settings") {
                SettingsGroupCard(title = "Camera Settings", icon = Icons.Rounded.CameraAlt) {
                    SettingLabel("Default Camera")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GprsCameraFacing.entries.forEach { f ->
                            FilterChip(
                                selected = s.defaultCameraFacing == f,
                                onClick = { onUpdateSettings { it.copy(defaultCameraFacing = f) } },
                                label = { Text(f.label) }
                            )
                        }
                    }
                    SettingLabel("Photo Resolution")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GprsPhotoResolution.entries.forEach { r ->
                            FilterChip(
                                selected = s.photoResolution == r,
                                onClick = { onUpdateSettings { it.copy(photoResolution = r) } },
                                label = { Text(r.label) }
                            )
                        }
                    }
                    SettingLabel("Default Flash")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GprsFlashMode.entries.forEach { fl ->
                            FilterChip(
                                selected = s.defaultFlashMode == fl,
                                onClick = { onUpdateSettings { it.copy(defaultFlashMode = fl) } },
                                label = { Text(fl.label) }
                            )
                        }
                    }
                    SettingsToggleRow("Save Original Photo", "Keep unstamped copy separately", s.saveOriginalPhoto) {
                        onUpdateSettings { st -> st.copy(saveOriginalPhoto = it) }
                    }
                    SettingsToggleRow("Camera Shutter Sound", "Play system click when capturing", s.shutterSoundEnabled) {
                        onUpdateSettings { st -> st.copy(shutterSoundEnabled = it) }
                    }
                }
            }

            // 2. GPS Settings
            item(key = "gps_settings") {
                SettingsGroupCard(title = "GPS Settings", icon = Icons.Rounded.LocationOn) {
                    SettingsToggleRow("Enable GPS Information", "Read live coordinates and stamp photos", s.gpsEnabled) {
                        onUpdateSettings { st -> st.copy(gpsEnabled = it) }
                    }
                    SettingLabel("Location Accuracy")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GprsAccuracyMode.entries.forEach { m ->
                            FilterChip(
                                selected = s.accuracyMode == m,
                                onClick = { onUpdateSettings { it.copy(accuracyMode = m) } },
                                label = { Text(m.label) }
                            )
                        }
                    }
                    SettingsToggleRow("Automatic Location Detection", "Update coordinates while camera is open", s.autoDetectLocation) {
                        onUpdateSettings { st -> st.copy(autoDetectLocation = it) }
                    }
                    SettingLabel("Coordinate Format")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GprsCoordFormat.entries.forEach { c ->
                            FilterChip(
                                selected = s.coordFormat == c,
                                onClick = { onUpdateSettings { it.copy(coordFormat = c) } },
                                label = { Text(c.label) }
                            )
                        }
                    }
                    SettingsToggleRow("Show Address", "Reverse-geocode street & city", s.showAddress) {
                        onUpdateSettings { st -> st.copy(showAddress = it) }
                    }
                    SettingsToggleRow("Show Altitude", "Include elevation when reported", s.showAltitude) {
                        onUpdateSettings { st -> st.copy(showAltitude = it) }
                    }
                    SettingsToggleRow("Show Compass Direction", "Use device heading sensor", s.showCompass) {
                        onUpdateSettings { st -> st.copy(showCompass = it) }
                    }
                    SettingsToggleRow("Live Weather Info", "Fetch keyless weather when online", s.fetchWeatherEnabled) {
                        onUpdateSettings { st -> st.copy(fetchWeatherEnabled = it) }
                    }
                }
            }

            // 3. Map Settings
            item(key = "map_settings") {
                SettingsGroupCard(title = "Map Settings", icon = Icons.Rounded.Map) {
                    SettingLabel("Default Map Type")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GprsMapType.entries.forEach { mt ->
                            FilterChip(
                                selected = s.defaultMapType == mt,
                                onClick = { onUpdateSettings { it.copy(defaultMapType = mt) } },
                                label = { Text(mt.label) }
                            )
                        }
                    }
                    SettingLabel("Map Overlay Position")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GprsMapPosition.entries.forEach { mp ->
                            FilterChip(
                                selected = s.mapPosition == mp,
                                onClick = { onUpdateSettings { it.copy(mapPosition = mp) } },
                                label = { Text(mp.label) }
                            )
                        }
                    }
                    SettingLabel("Map Size")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GprsMapSize.entries.forEach { ms ->
                            FilterChip(
                                selected = s.mapSize == ms,
                                onClick = { onUpdateSettings { it.copy(mapSize = ms) } },
                                label = { Text(ms.label) }
                            )
                        }
                    }
                    SettingLabel("Default Zoom Level: ${s.mapZoomLevel}")
                    Slider(
                        value = s.mapZoomLevel.toFloat(),
                        onValueChange = { z -> onUpdateSettings { it.copy(mapZoomLevel = z.toInt()) } },
                        valueRange = 5f..18f,
                        steps = 12
                    )
                    SettingsToggleRow("Show Mini-Map", "Display map preview inside GPS cards", s.mapVisible) {
                        onUpdateSettings { st -> st.copy(mapVisible = it) }
                    }
                    OutlinedButton(onClick = onClearTileCache, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Clear Cached Map Tiles")
                    }
                }
            }

            // 4. Template Settings
            item(key = "template_settings") {
                SettingsGroupCard(title = "Template Settings", icon = Icons.Rounded.DashboardCustomize) {
                    Text(
                        text = "Active default: ${state.activeTemplate.name} • ${s.favouriteTemplateIds.size} favourites • ${state.customTemplates.size} custom",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    SettingLabel("Overlay Opacity: ${(s.overlayAlpha * 100).toInt()}%")
                    Slider(
                        value = s.overlayAlpha,
                        onValueChange = { v -> onUpdateSettings { it.copy(overlayAlpha = v) } },
                        valueRange = 0.45f..1.0f
                    )
                    SettingLabel("Text Scale: ${(s.textScale * 100).toInt()}%")
                    Slider(
                        value = s.textScale,
                        onValueChange = { v -> onUpdateSettings { it.copy(textScale = v) } },
                        valueRange = 0.8f..1.3f
                    )
                    SettingsToggleRow("Show Watermark", "Stamp custom brand text on photos", s.showWatermark) {
                        onUpdateSettings { st -> st.copy(showWatermark = it) }
                    }
                    OutlinedTextField(
                        value = watermarkDraft,
                        onValueChange = {
                            watermarkDraft = it.take(26)
                            onUpdateSettings { st -> st.copy(watermarkText = watermarkDraft) }
                        },
                        label = { Text("Watermark Text") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = onOpenTemplates, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Manage Templates & Favourites")
                    }
                }
            }

            // 5. Photo Settings
            item(key = "photo_settings") {
                SettingsGroupCard(title = "Photo Settings", icon = Icons.Rounded.PhotoLibrary) {
                    SettingsToggleRow("Auto-Save to Gallery", "Export stamped photo to Pictures folder", s.autoSaveToGallery) {
                        onUpdateSettings { st -> st.copy(autoSaveToGallery = it) }
                    }
                    OutlinedTextField(
                        value = folderDraft,
                        onValueChange = {
                            folderDraft = it.take(28)
                            onUpdateSettings { st -> st.copy(saveFolderName = folderDraft) }
                        },
                        label = { Text("Pictures Subfolder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SettingLabel("Export Format")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GprsPhotoFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = s.photoFormat == fmt,
                                onClick = { onUpdateSettings { it.copy(photoFormat = fmt) } },
                                label = { Text(fmt.label) }
                            )
                        }
                    }
                    SettingLabel("Image Quality: ${s.jpegQuality}%")
                    Slider(
                        value = s.jpegQuality.toFloat(),
                        onValueChange = { q -> onUpdateSettings { it.copy(jpegQuality = q.toInt()) } },
                        valueRange = 60f..100f
                    )
                    OutlinedButton(onClick = onOpenGallery, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Manage Saved GPS Gallery (${state.photos.size})")
                    }
                }
            }

            // 6. Privacy & Permissions
            item(key = "privacy_settings") {
                SettingsGroupCard(title = "Privacy & Permissions", icon = Icons.Rounded.Security) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Camera Access", style = MaterialTheme.typography.bodyMedium)
                        if (state.hasCameraPermission) {
                            Text("Granted", style = MaterialTheme.typography.labelMedium, color = cs.primary, fontWeight = FontWeight.Bold)
                        } else {
                            OutlinedButton(onClick = onRequestCameraPermission, modifier = Modifier.height(48.dp)) { Text("Grant") }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Location Access", style = MaterialTheme.typography.bodyMedium)
                        if (state.hasLocationPermission) {
                            Text("Granted", style = MaterialTheme.typography.labelMedium, color = cs.primary, fontWeight = FontWeight.Bold)
                        } else {
                            OutlinedButton(onClick = onRequestLocationPermission, modifier = Modifier.height(48.dp)) { Text("Grant") }
                        }
                    }
                    Text(
                        text = "Media Import uses Android's zero-permission Photo Picker.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    SettingsToggleRow("Save Location History", "Keep recent GPS checkpoints locally", s.saveLocationHistory) {
                        onUpdateSettings { st -> st.copy(saveLocationHistory = it) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = onClearLocationHistory, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Clear History")
                        }
                        Button(onClick = onOpenAppSettings, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("App Permissions")
                        }
                    }
                    Text(
                        text = stringResource(R.string.gprs_privacy_info),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = cs.primary)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
