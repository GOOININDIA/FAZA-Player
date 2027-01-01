package com.example.gprs.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.gprs.engine.GprsFormatters
import com.example.gprs.model.GprsCropAspect
import com.example.gprs.model.GprsGalleryGrouping
import com.example.gprs.model.GprsMapType
import com.example.gprs.model.GprsPhotoRecord
import com.example.gprs.model.GprsTemplate
import com.example.gprs.model.GprsUiState
import java.io.File

@Composable
fun GprsGalleryScreen(
    state: GprsUiState,
    onBack: () -> Unit,
    onGroupingChange: (GprsGalleryGrouping) -> Unit,
    onImportPhoto: () -> Unit,
    onEditPhoto: (GprsPhotoRecord) -> Unit,
    onSharePhoto: (GprsPhotoRecord) -> Unit,
    onExportLocationJson: (GprsPhotoRecord) -> Unit,
    onExportGallery: (GprsPhotoRecord) -> Unit,
    onDeletePhoto: (GprsPhotoRecord) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val grouped = remember(state.photos, state.galleryGrouping) {
        when (state.galleryGrouping) {
            GprsGalleryGrouping.DATE -> state.photos.groupBy { GprsFormatters.formatDateOnly(it.capturedAtMs) }
            GprsGalleryGrouping.LOCATION -> state.photos.groupBy {
                it.locationName.ifBlank { if (it.hasGps) "Pinned GPS Location" else "No GPS Location" }
            }
        }
    }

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
                modifier = Modifier.testTag("gprs_gallery_back")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GPS Gallery",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = "${state.photos.size} saved • Organized by ${state.galleryGrouping.label.lowercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            Button(
                onClick = onImportPhoto,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .padding(end = 6.dp)
                    .testTag("gprs_gallery_import_button")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Import")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GprsGalleryGrouping.entries.forEach { g ->
                FilterChip(
                    selected = state.galleryGrouping == g,
                    onClick = { onGroupingChange(g) },
                    label = { Text(g.label) }
                )
            }
        }

        if (state.photos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = cs.primary, modifier = Modifier.size(40.dp))
                        Text("No GPS Photos Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Capture a live photo or import one from your gallery to stamp it with GPS coordinates and maps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Button(onClick = onBack, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Camera")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                grouped.forEach { (groupTitle, records) ->
                    item(key = "header_$groupTitle") {
                        Text(
                            text = "$groupTitle (${records.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(records, key = { it.id }) { record ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditPhoto(record) }
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AsyncImage(
                                        model = File(record.stampedPath),
                                        contentDescription = record.fileName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(82.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(cs.surfaceContainerHighest)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = record.locationName.ifBlank { record.fileName },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (record.address.isNotBlank()) {
                                            Text(
                                                text = record.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${record.templateName} • ${record.format.label} • ${GprsFormatters.formatFileSize(record.sizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = GprsFormatters.formatDateTime(record.capturedAtMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { onEditPhoto(record) }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit photo", tint = cs.onSurface)
                                    }
                                    IconButton(onClick = { onSharePhoto(record) }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share photo", tint = cs.primary)
                                    }
                                    IconButton(onClick = { onExportLocationJson(record) }) {
                                        Icon(Icons.Rounded.Code, contentDescription = "Export location JSON", tint = cs.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onExportGallery(record) }) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Export to Pictures", tint = cs.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeletePhoto(record) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete photo", tint = cs.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GprsEditorScreen(
    state: GprsUiState,
    previewBitmap: Bitmap?,
    onRetakeOrBack: () -> Unit,
    onRotateLeft: () -> Unit = {},
    onRotate90: () -> Unit,
    onRotate180: () -> Unit = {},
    onToggleFlipHorizontal: () -> Unit = {},
    onResetTransform: () -> Unit = {},
    onCropChange: (GprsCropAspect) -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onSelectTemplate: (GprsTemplate) -> Unit,
    onSelectMapType: (GprsMapType) -> Unit,
    onNoteChange: (String) -> Unit,
    onSavePhoto: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val editor = state.editorState ?: return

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
            IconButton(onClick = onRetakeOrBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (editor.isNewlyCaptured) "Preview & Edit" else "Edit GPS Photo",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = "${editor.template.name} • ${editor.cropAspect.label} • ${editor.rotationDegrees}°${if (editor.flipHorizontal) " • Flipped" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRotateLeft,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("gprs_editor_rotate_left_top")
            ) {
                Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = "Rotate left 90°", tint = cs.onBackground)
            }
            IconButton(
                onClick = onRotate90,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("gprs_editor_rotate")
            ) {
                Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate right 90°", tint = cs.onBackground)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Rendered Preview
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHighest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Edited GPS photo preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (editor.isProcessing) {
                        CircularProgressIndicator(color = cs.primary)
                    }
                }
            }

            // Rotate & Flip Controls Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rotate & Flip",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = cs.primaryContainer
                        ) {
                            Text(
                                text = "${editor.rotationDegrees}°${if (editor.flipHorizontal) " • Flip" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GprsEditorActionChip(
                            icon = Icons.AutoMirrored.Rounded.RotateLeft,
                            label = "-90°",
                            onClick = onRotateLeft,
                            testTag = "gprs_editor_rotate_left",
                            modifier = Modifier.weight(1f)
                        )
                        GprsEditorActionChip(
                            icon = Icons.AutoMirrored.Rounded.RotateRight,
                            label = "+90°",
                            onClick = onRotate90,
                            testTag = "gprs_editor_rotate_right",
                            modifier = Modifier.weight(1f)
                        )
                        GprsEditorActionChip(
                            icon = Icons.Rounded.Rotate90DegreesCw,
                            label = "180°",
                            onClick = onRotate180,
                            testTag = "gprs_editor_rotate_180",
                            modifier = Modifier.weight(1f)
                        )
                        GprsEditorActionChip(
                            icon = Icons.Rounded.Flip,
                            label = "Flip",
                            selected = editor.flipHorizontal,
                            onClick = onToggleFlipHorizontal,
                            testTag = "gprs_editor_flip_horizontal",
                            modifier = Modifier.weight(1f)
                        )
                        GprsEditorActionChip(
                            icon = Icons.Rounded.RestartAlt,
                            label = "Reset",
                            enabled = editor.rotationDegrees != 0 || editor.flipHorizontal || editor.cropAspect != GprsCropAspect.ORIGINAL,
                            onClick = onResetTransform,
                            testTag = "gprs_editor_rotate_reset",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Toggle GPS overlay
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("GPS Map Overlay", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (state.settings.saveOriginalPhoto) "Original photo is kept separately" else "Overlay is baked on save",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = editor.includeOverlay,
                        onCheckedChange = onToggleOverlay,
                        modifier = Modifier.testTag("gprs_editor_overlay_switch")
                    )
                }
            }

            // Crop Presets
            Text("Crop Ratio", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GprsCropAspect.entries) { aspect ->
                    FilterChip(
                        selected = editor.cropAspect == aspect,
                        onClick = { onCropChange(aspect) },
                        label = { Text(aspect.label) }
                    )
                }
            }

            if (editor.includeOverlay) {
                Text("Map Style", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GprsMapType.entries.forEach { mt ->
                        FilterChip(
                            selected = editor.mapType == mt,
                            onClick = { onSelectMapType(mt) },
                            label = { Text(mt.label) }
                        )
                    }
                }

                Text("Template", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.allTemplates, key = { it.id }) { tpl ->
                        FilterChip(
                            selected = editor.template.id == tpl.id,
                            onClick = { onSelectTemplate(tpl) },
                            label = { Text(tpl.name) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = editor.note,
                onValueChange = onNoteChange,
                label = { Text("Caption / Field Note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Bottom Retake / Save Bar
        Surface(
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRetakeOrBack,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(if (editor.isNewlyCaptured) "Retake" else "Cancel")
                }
                Button(
                    onClick = onSavePhoto,
                    enabled = !editor.isProcessing,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("gprs_editor_save_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Photo")
                }
            }
        }
    }
}

@Composable
private fun GprsEditorActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    val bg = when {
        !enabled -> cs.surfaceContainerHighest.copy(alpha = 0.45f)
        selected -> cs.primaryContainer
        else -> cs.surfaceContainerHighest
    }
    val fg = when {
        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.45f)
        selected -> cs.onPrimaryContainer
        else -> cs.onSurface
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
            .height(56.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = fg,
                maxLines = 1
            )
        }
    }
}

