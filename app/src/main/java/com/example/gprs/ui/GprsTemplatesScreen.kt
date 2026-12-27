package com.example.gprs.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gprs.model.GprsMapPosition
import com.example.gprs.model.GprsMapSize
import com.example.gprs.model.GprsMapType
import com.example.gprs.model.GprsOverlayPosition
import com.example.gprs.model.GprsSettings
import com.example.gprs.model.GprsTemplate
import com.example.gprs.model.GprsTemplateLayout
import com.example.gprs.model.GprsUiState
import java.util.UUID

private enum class TemplateFilter(val label: String) {
    ALL("All"),
    FAVOURITES("Favourites"),
    CUSTOM("Custom")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GprsTemplatesScreen(
    state: GprsUiState,
    miniMapBitmap: Bitmap?,
    onBack: () -> Unit,
    onSelectTemplate: (String) -> Unit,
    onToggleFavourite: (String) -> Unit,
    onSaveCustomTemplate: (GprsTemplate) -> Unit,
    onDeleteCustomTemplate: (String) -> Unit,
    onUpdateSettings: ((GprsSettings) -> GprsSettings) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var filter by remember { mutableStateOf(TemplateFilter.ALL) }
    var editingTemplate by remember { mutableStateOf<GprsTemplate?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(state.allTemplates, state.settings.favouriteTemplateIds, filter) {
        when (filter) {
            TemplateFilter.ALL -> state.allTemplates
            TemplateFilter.FAVOURITES -> state.allTemplates.filter { it.id in state.settings.favouriteTemplateIds }
            TemplateFilter.CUSTOM -> state.customTemplates
        }
    }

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
                modifier = Modifier.testTag("gprs_templates_back")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Choose Template",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = "${state.allTemplates.size} templates • Follows app theme",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            Button(
                onClick = {
                    editingTemplate = state.activeTemplate.copy(
                        id = UUID.randomUUID().toString(),
                        name = "${state.activeTemplate.name} Copy",
                        isBuiltIn = false,
                        badgeText = "CUSTOM"
                    )
                    showCreateDialog = true
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .padding(end = 4.dp)
                    .testTag("gprs_create_template_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New")
            }
        }

        // Live preview header card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerHighest,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Live Preview • ${state.activeTemplate.name}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.primary
                )
                GprsLiveOverlayCard(
                    location = state.location,
                    compassDegrees = state.compassDegrees.takeIf { state.hasCompassSensor },
                    template = state.effectiveTemplate,
                    settings = state.settings,
                    miniMapBitmap = miniMapBitmap,
                    compactPreview = true
                )
            }
        }

        // Filter row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TemplateFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) },
                    modifier = Modifier.testTag("gprs_tpl_filter_${f.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Quick global customization card
            item(key = "quick_customize") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Quick Customize",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Text Size", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            Text("${(state.settings.textScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                        }
                        Slider(
                            value = state.settings.textScale,
                            onValueChange = { v -> onUpdateSettings { it.copy(textScale = v) } },
                            valueRange = 0.8f..1.3f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Overlay Opacity", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            Text("${(state.settings.overlayAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                        }
                        Slider(
                            value = state.settings.overlayAlpha,
                            onValueChange = { v -> onUpdateSettings { it.copy(overlayAlpha = v) } },
                            valueRange = 0.45f..1.0f
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty_templates") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (filter == TemplateFilter.CUSTOM) {
                                "No custom templates yet. Tap \"New\" to create your own."
                            } else {
                                "No favourite templates yet. Tap the heart icon on any template."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { tpl ->
                val isSelected = tpl.id == state.activeTemplateId
                val isFav = tpl.id in state.settings.favouriteTemplateIds
                Surface(
                    onClick = { onSelectTemplate(tpl.id) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainerLow,
                    border = BorderStroke(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gprs_tpl_card_${tpl.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = tpl.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = cs.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = tpl.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onToggleFavourite(tpl.id) }) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Toggle favourite",
                                    tint = if (isFav) cs.primary else cs.onSurfaceVariant
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TemplateTag(tpl.badgeText)
                            TemplateTag(tpl.overlayPosition.label)
                            if (tpl.showMap) TemplateTag("Map ${tpl.mapPosition.label} • ${tpl.mapSize.label}")
                            if (tpl.showWeather) TemplateTag("Weather")
                            if (tpl.showCompass) TemplateTag("Compass")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    editingTemplate = if (tpl.isBuiltIn) {
                                        tpl.copy(
                                            id = UUID.randomUUID().toString(),
                                            name = "${tpl.name} Custom",
                                            isBuiltIn = false
                                        )
                                    } else tpl
                                    showCreateDialog = true
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (tpl.isBuiltIn) "Customize Copy" else "Edit")
                            }
                            if (!tpl.isBuiltIn) {
                                IconButton(onClick = { onDeleteCustomTemplate(tpl.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete custom template",
                                        tint = cs.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog && editingTemplate != null) {
        GprsCustomTemplateDialog(
            initial = editingTemplate!!,
            onDismiss = { showCreateDialog = false },
            onSave = { tpl ->
                onSaveCustomTemplate(tpl)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun TemplateTag(label: String) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = cs.surfaceContainerHighest
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GprsCustomTemplateDialog(
    initial: GprsTemplate,
    onDismiss: () -> Unit,
    onSave: (GprsTemplate) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial.name) }
    var header by remember(initial) { mutableStateOf(initial.customHeader) }
    var layout by remember(initial) { mutableStateOf(initial.layout) }
    var mapPos by remember(initial) { mutableStateOf(initial.mapPosition) }
    var mapSize by remember(initial) { mutableStateOf(initial.mapSize) }
    var overlayPos by remember(initial) { mutableStateOf(initial.overlayPosition) }
    var mapTypeOverride by remember(initial) { mutableStateOf(initial.mapTypeOverride) }
    var textScale by remember(initial) { mutableFloatStateOf(initial.textScale) }
    var alpha by remember(initial) { mutableFloatStateOf(initial.overlayAlpha) }
    var showMap by remember(initial) { mutableStateOf(initial.showMap) }
    var showAddress by remember(initial) { mutableStateOf(initial.showAddress) }
    var showCoords by remember(initial) { mutableStateOf(initial.showCoords) }
    var showDateTime by remember(initial) { mutableStateOf(initial.showDateTime) }
    var showAltitude by remember(initial) { mutableStateOf(initial.showAltitude) }
    var showCompass by remember(initial) { mutableStateOf(initial.showCompass) }
    var showWeather by remember(initial) { mutableStateOf(initial.showWeather) }
    var showWatermark by remember(initial) { mutableStateOf(initial.showWatermark) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Template") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(36) },
                    label = { Text("Template Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = header,
                    onValueChange = { header = it.take(24) },
                    label = { Text("Badge Header (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Overlay Position", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GprsOverlayPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = overlayPos == pos,
                            onClick = { overlayPos = pos },
                            label = { Text(pos.label) }
                        )
                    }
                }
                Text("Map Position", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GprsMapPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = mapPos == pos,
                            onClick = { mapPos = pos },
                            label = { Text(pos.label) }
                        )
                    }
                }
                Text("Map Size", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GprsMapSize.entries.forEach { sz ->
                        FilterChip(
                            selected = mapSize == sz,
                            onClick = { mapSize = sz },
                            label = { Text(sz.label) }
                        )
                    }
                }
                Text("Map Style Override", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = mapTypeOverride == null,
                        onClick = { mapTypeOverride = null },
                        label = { Text("Default") }
                    )
                    GprsMapType.entries.forEach { mt ->
                        FilterChip(
                            selected = mapTypeOverride == mt,
                            onClick = { mapTypeOverride = mt },
                            label = { Text(mt.shortLabel) }
                        )
                    }
                }
                Text("Layout Style", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        GprsTemplateLayout.CLASSIC_CARD,
                        GprsTemplateLayout.MODERN_GLASS,
                        GprsTemplateLayout.FIELD_REPORT,
                        GprsTemplateLayout.MINIMAL_BAR,
                        GprsTemplateLayout.COORDS_FOCUS,
                        GprsTemplateLayout.TRAVEL_STAMP
                    ).forEach { l ->
                        FilterChip(
                            selected = layout == l,
                            onClick = { layout = l },
                            label = { Text(l.label) }
                        )
                    }
                }
                DialogSwitchRow("Mini-map", showMap) { showMap = it }
                DialogSwitchRow("Address", showAddress) { showAddress = it }
                DialogSwitchRow("Coordinates", showCoords) { showCoords = it }
                DialogSwitchRow("Date & Time", showDateTime) { showDateTime = it }
                DialogSwitchRow("Altitude", showAltitude) { showAltitude = it }
                DialogSwitchRow("Compass Direction", showCompass) { showCompass = it }
                DialogSwitchRow("Weather", showWeather) { showWeather = it }
                DialogSwitchRow("Watermark", showWatermark) { showWatermark = it }
                Text("Text Size: ${(textScale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = textScale, onValueChange = { textScale = it }, valueRange = 0.8f..1.3f)
                Text("Opacity: ${(alpha * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(value = alpha, onValueChange = { alpha = it }, valueRange = 0.45f..1.0f)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim().ifBlank { "Custom Template" }
                    onSave(
                        initial.copy(
                            name = cleanName,
                            customHeader = header.trim(),
                            layout = layout,
                            mapPosition = mapPos,
                            mapSize = mapSize,
                            overlayPosition = overlayPos,
                            mapTypeOverride = mapTypeOverride,
                            textScale = textScale,
                            overlayAlpha = alpha,
                            showMap = showMap,
                            showAddress = showAddress,
                            showCoords = showCoords,
                            showDateTime = showDateTime,
                            showAltitude = showAltitude,
                            showCompass = showCompass,
                            showWeather = showWeather,
                            showWatermark = showWatermark,
                            isBuiltIn = false,
                            badgeText = header.trim().ifBlank { "CUSTOM" }.uppercase()
                        )
                    )
                }
            ) {
                Text("Save Template")
            }
        }
    )
}

@Composable
private fun DialogSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
