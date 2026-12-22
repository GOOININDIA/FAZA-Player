package com.example.editz.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.editz.model.AppliedFilter
import com.example.editz.model.CropAspectRatio
import com.example.editz.model.CropTransformState
import com.example.editz.model.EditzAdjustments
import com.example.editz.model.EditzFilterType
import com.example.editz.model.EditzFontFamily
import com.example.editz.model.EditzLayer
import com.example.editz.model.EditzTextAlign
import com.example.editz.model.LayerBlendMode
import com.example.editz.model.ShapeKind
import com.example.editz.model.StickerAsset
import com.example.ui.components.FazaSlider
import kotlin.math.roundToInt

private val PRESET_COLOR_PALETTE = listOf(
    0xFFFFFFFFL,
    0xFF000000L,
    0xFFB31242L,
    0xFFFFB1C3L,
    0xFF4254D0L,
    0xFF128252L,
    0xFFC97308L,
    0xFF0A6C8BL,
    0xFFFACC15L,
    0xFFEC4899L,
    0x00000000L // Transparent (for shape fill/stroke)
)

@Composable
fun AdjustmentsToolPanel(
    adjustments: EditzAdjustments,
    onUpdateAdjustments: (EditzAdjustments, commit: Boolean) -> Unit,
    onReset: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Color & Light Adjustments",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            TextButton(
                onClick = onReset,
                enabled = !adjustments.isDefault,
                modifier = Modifier.testTag("editz_adjust_reset")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset")
            }
        }

        AdjustmentSliderRow(
            label = "Brightness",
            value = adjustments.brightness,
            range = -1f..1f,
            displayValue = "${(adjustments.brightness * 100).roundToInt()}",
            tag = "editz_slider_brightness",
            onValueChange = { onUpdateAdjustments(adjustments.copy(brightness = it), false) },
            onFinished = { onUpdateAdjustments(adjustments, true) }
        )
        AdjustmentSliderRow(
            label = "Contrast",
            value = adjustments.contrast,
            range = -1f..1f,
            displayValue = "${(adjustments.contrast * 100).roundToInt()}",
            tag = "editz_slider_contrast",
            onValueChange = { onUpdateAdjustments(adjustments.copy(contrast = it), false) },
            onFinished = { onUpdateAdjustments(adjustments, true) }
        )
        AdjustmentSliderRow(
            label = "Saturation",
            value = adjustments.saturation,
            range = 0f..2f,
            displayValue = "${(adjustments.saturation * 100).roundToInt()}%",
            tag = "editz_slider_saturation",
            onValueChange = { onUpdateAdjustments(adjustments.copy(saturation = it), false) },
            onFinished = { onUpdateAdjustments(adjustments, true) }
        )
        AdjustmentSliderRow(
            label = "Warmth",
            value = adjustments.warmth,
            range = -1f..1f,
            displayValue = "${(adjustments.warmth * 100).roundToInt()}",
            tag = "editz_slider_warmth",
            onValueChange = { onUpdateAdjustments(adjustments.copy(warmth = it), false) },
            onFinished = { onUpdateAdjustments(adjustments, true) }
        )
        AdjustmentSliderRow(
            label = "Sharpness",
            value = adjustments.sharpness,
            range = 0f..1f,
            displayValue = "${(adjustments.sharpness * 100).roundToInt()}%",
            tag = "editz_slider_sharpness",
            onValueChange = { onUpdateAdjustments(adjustments.copy(sharpness = it), false) },
            onFinished = { onUpdateAdjustments(adjustments, true) }
        )
        AdjustmentSliderRow(
            label = "Vignette",
            value = adjustments.vignette,
            range = 0f..1f,
            displayValue = "${(adjustments.vignette * 100).roundToInt()}%",
            tag = "editz_slider_vignette",
            onValueChange = { onUpdateAdjustments(adjustments.copy(vignette = it), false) },
            onFinished = { onUpdateAdjustments(adjustments, true) }
        )
    }
}

@Composable
private fun AdjustmentSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    displayValue: String,
    tag: String,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
            Text(
                displayValue,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = cs.primary
            )
        }
        FazaSlider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onFinished,
            valueRange = range,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag)
        )
    }
}

@Composable
fun FiltersToolPanel(
    filterStack: List<AppliedFilter>,
    thumbnails: Map<EditzFilterType, Bitmap>,
    onToggleFilter: (EditzFilterType) -> Unit,
    onSetFilterIntensity: (String, Float, Boolean) -> Unit,
    onRemoveFilter: (String) -> Unit,
    onMoveFilterUp: (String) -> Unit,
    onClearFilters: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Filters (${EditzFilterType.entries.size} Presets • Stack: ${filterStack.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            if (filterStack.isNotEmpty()) {
                TextButton(onClick = onClearFilters) {
                    Text("Clear All")
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(EditzFilterType.entries, key = { it.name }) { filterType ->
                val isApplied = filterStack.any { it.type == filterType }
                val thumb = thumbnails[filterType]
                Surface(
                    onClick = { onToggleFilter(filterType) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isApplied) cs.primaryContainer else cs.surfaceContainerHigh,
                    border = BorderStroke(
                        width = if (isApplied) 2.dp else 1.dp,
                        color = if (isApplied) cs.primary else cs.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .width(78.dp)
                        .testTag("editz_filter_${filterType.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(filterType.previewAccentArgb)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (thumb != null) {
                                val bmp = remember(thumb) { thumb.asImageBitmap() }
                                Image(
                                    bitmap = bmp,
                                    contentDescription = filterType.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                            if (isApplied) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(cs.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Applied",
                                        tint = cs.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = filterType.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isApplied) cs.onPrimaryContainer else cs.onSurface
                        )
                    }
                }
            }
        }

        if (filterStack.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Non-Destructive Active Stack",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
                filterStack.forEachIndexed { index, applied ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${index + 1}. ${applied.type.displayName} (${(applied.intensity * 100).roundToInt()}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = cs.onSurface
                                )
                                Row {
                                    if (index > 0) {
                                        IconButton(onClick = { onMoveFilterUp(applied.id) }) {
                                            Icon(
                                                Icons.Rounded.ArrowUpward,
                                                contentDescription = "Move filter up",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onRemoveFilter(applied.id) }) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove filter",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            FazaSlider(
                                value = applied.intensity,
                                onValueChange = { onSetFilterIntensity(applied.id, it, false) },
                                onValueChangeFinished = { onSetFilterIntensity(applied.id, applied.intensity, true) },
                                valueRange = 0f..1f
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CropToolPanel(
    crop: CropTransformState,
    onSelectAspectRatio: (CropAspectRatio) -> Unit,
    onRotate90: (clockwise: Boolean) -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onReset: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Crop & Transform (${crop.rotationDegrees}°)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            TextButton(onClick = onReset, modifier = Modifier.testTag("editz_crop_reset")) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CropAspectRatio.entries.forEach { ratio ->
                FilterChip(
                    selected = crop.aspectRatio == ratio,
                    onClick = { onSelectAspectRatio(ratio) },
                    label = { Text(ratio.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("editz_crop_ratio_${ratio.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { onRotate90(false) },
                modifier = Modifier.testTag("editz_rotate_left")
            ) {
                Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("-90°")
            }
            FilledTonalButton(
                onClick = { onRotate90(true) },
                modifier = Modifier.testTag("editz_rotate_right")
            ) {
                Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("+90°")
            }
            FilledTonalButton(
                onClick = onFlipH,
                modifier = Modifier.testTag("editz_flip_horizontal")
            ) {
                Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (crop.flipHorizontal) "Flip H ✓" else "Flip H")
            }
            FilledTonalButton(
                onClick = onFlipV,
                modifier = Modifier.testTag("editz_flip_vertical")
            ) {
                Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (crop.flipVertical) "Flip V ✓" else "Flip V")
            }
        }
    }
}

@Composable
fun LayersToolPanel(
    layers: List<EditzLayer>,
    selectedLayerId: String?,
    onSelectLayer: (String) -> Unit,
    onAddImageLayer: () -> Unit,
    onToggleVisible: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onDelete: (String) -> Unit,
    onSetOpacity: (String, Float, Boolean) -> Unit,
    onSetBlendMode: (String, LayerBlendMode) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val selected = layers.firstOrNull { it.id == selectedLayerId }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 270.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Layers (${layers.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            FilledTonalButton(
                onClick = onAddImageLayer,
                modifier = Modifier.testTag("editz_add_image_layer")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Image Layer")
            }
        }

        if (selected != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${selected.name} Opacity",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurface
                        )
                        Text(
                            text = "${(selected.opacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.primary
                        )
                    }
                    FazaSlider(
                        value = selected.opacity,
                        onValueChange = { if (!selected.isLocked) onSetOpacity(selected.id, it, false) },
                        onValueChangeFinished = { if (!selected.isLocked) onSetOpacity(selected.id, selected.opacity, true) },
                        valueRange = 0f..1f
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LayerBlendMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selected.blendMode == mode,
                                onClick = { if (!selected.isLocked) onSetBlendMode(selected.id, mode) },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            }
        }

        if (layers.isEmpty()) {
            Text(
                text = "No overlay layers yet. Add an Image, Text, Sticker, or Shape layer to compose.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            // Show top-most layer first in list (reversed order)
            val reversed = layers.asReversed()
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(reversed, key = { _, item -> item.id }) { revIdx, layer ->
                    val isSel = layer.id == selectedLayerId
                    Surface(
                        onClick = { onSelectLayer(layer.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) cs.primaryContainer.copy(alpha = 0.72f) else cs.surfaceContainerHigh,
                        border = if (isSel) BorderStroke(1.5.dp, cs.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editz_layer_row_${layer.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = layer.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "${layer.blendMode.label} • ${(layer.opacity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onToggleVisible(layer.id) }) {
                                Icon(
                                    imageVector = if (layer.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = "Toggle visibility",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onToggleLock(layer.id) }) {
                                Icon(
                                    imageVector = if (layer.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = "Toggle lock",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onMoveUp(layer.id) },
                                enabled = revIdx > 0
                            ) {
                                Icon(
                                    Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move layer up",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onMoveDown(layer.id) },
                                enabled = revIdx < reversed.lastIndex
                            ) {
                                Icon(
                                    Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move layer down",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onDelete(layer.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete layer",
                                    tint = cs.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TextToolPanel(
    selectedTextLayer: EditzLayer.TextLayer?,
    onAddTextLayer: () -> Unit,
    onUpdateTextLayer: (id: String, commit: Boolean, (EditzLayer.TextLayer) -> EditzLayer.TextLayer) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 270.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Text Tool",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            Button(
                onClick = onAddTextLayer,
                modifier = Modifier.testTag("editz_add_text_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Text")
            }
        }

        if (selectedTextLayer == null) {
            Text(
                text = "Tap \"Add Text\" or select an existing Text layer to edit font, size, color, stroke, shadow, and alignment.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            return
        }

        OutlinedTextField(
            value = selectedTextLayer.text,
            onValueChange = { newText ->
                onUpdateTextLayer(selectedTextLayer.id, true) { it.copy(text = newText) }
            },
            label = { Text("Text Content") },
            singleLine = false,
            maxLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editz_text_input")
        )

        // Font family selector (bundled SIL OFL Google Fonts)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EditzFontFamily.entries.forEach { font ->
                FilterChip(
                    selected = selectedTextLayer.fontFamily == font,
                    onClick = {
                        onUpdateTextLayer(selectedTextLayer.id, true) { it.copy(fontFamily = font) }
                    },
                    label = { Text(font.displayName, fontFamily = FontFamily.SansSerif, fontSize = 12.sp) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }

        // Size & Stroke sliders
        AdjustmentSliderRow(
            label = "Font Size",
            value = selectedTextLayer.textSizeSp,
            range = 14f..96f,
            displayValue = "${selectedTextLayer.textSizeSp.roundToInt()}sp",
            tag = "editz_text_size_slider",
            onValueChange = { sz ->
                onUpdateTextLayer(selectedTextLayer.id, false) { it.copy(textSizeSp = sz) }
            },
            onFinished = {
                onUpdateTextLayer(selectedTextLayer.id, true) { it }
            }
        )

        AdjustmentSliderRow(
            label = "Stroke Width",
            value = selectedTextLayer.strokeWidthDp,
            range = 0f..12f,
            displayValue = "${selectedTextLayer.strokeWidthDp.roundToInt()}dp",
            tag = "editz_text_stroke_slider",
            onValueChange = { sw ->
                onUpdateTextLayer(selectedTextLayer.id, false) { it.copy(strokeWidthDp = sw) }
            },
            onFinished = {
                onUpdateTextLayer(selectedTextLayer.id, true) { it }
            }
        )

        // Text Color Swatches
        ColorSwatchRow(
            label = "Fill Color",
            selectedArgb = selectedTextLayer.colorArgb,
            includeTransparent = false,
            onSelect = { c ->
                onUpdateTextLayer(selectedTextLayer.id, true) { it.copy(colorArgb = c) }
            }
        )

        ColorSwatchRow(
            label = "Stroke Color",
            selectedArgb = selectedTextLayer.strokeColorArgb,
            includeTransparent = false,
            onSelect = { c ->
                onUpdateTextLayer(selectedTextLayer.id, true) { it.copy(strokeColorArgb = c) }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                EditzTextAlign.entries.forEach { align ->
                    val icon = when (align) {
                        EditzTextAlign.LEFT -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                        EditzTextAlign.CENTER -> Icons.Rounded.FormatAlignCenter
                        EditzTextAlign.RIGHT -> Icons.AutoMirrored.Rounded.FormatAlignRight
                    }
                    Surface(
                        onClick = {
                            onUpdateTextLayer(selectedTextLayer.id, true) { it.copy(textAlign = align) }
                        },
                        shape = CircleShape,
                        color = if (selectedTextLayer.textAlign == align) cs.primaryContainer else cs.surfaceContainerHigh,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = align.label, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Shadow", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                Switch(
                    checked = selectedTextLayer.hasShadow,
                    onCheckedChange = { checked ->
                        onUpdateTextLayer(selectedTextLayer.id, true) { it.copy(hasShadow = checked) }
                    }
                )
            }
        }
    }
}

@Composable
fun StickersAndShapesToolPanel(
    selectedShapeLayer: EditzLayer.ShapeLayer?,
    selectedStickerLayer: EditzLayer.StickerLayer?,
    onAddSticker: (StickerAsset) -> Unit,
    onUpdateStickerTint: (String, Long?) -> Unit,
    onAddShape: (ShapeKind) -> Unit,
    onUpdateShape: (String, Boolean, (EditzLayer.ShapeLayer) -> EditzLayer.ShapeLayer) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 270.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Shapes",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShapeKind.entries.forEach { kind ->
                OutlinedButton(
                    onClick = { onAddShape(kind) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editz_add_shape_${kind.name.lowercase()}")
                ) {
                    Text(kind.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (selectedShapeLayer != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Editing ${selectedShapeLayer.name}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.primary
                    )
                    if (selectedShapeLayer.shapeKind != ShapeKind.LINE) {
                        ColorSwatchRow(
                            label = "Fill",
                            selectedArgb = selectedShapeLayer.fillColorArgb,
                            includeTransparent = true,
                            onSelect = { c ->
                                onUpdateShape(selectedShapeLayer.id, true) { it.copy(fillColorArgb = c) }
                            }
                        )
                    }
                    ColorSwatchRow(
                        label = "Stroke",
                        selectedArgb = selectedShapeLayer.strokeColorArgb,
                        includeTransparent = true,
                        onSelect = { c ->
                            onUpdateShape(selectedShapeLayer.id, true) { it.copy(strokeColorArgb = c) }
                        }
                    )
                    AdjustmentSliderRow(
                        label = "Stroke Width",
                        value = selectedShapeLayer.strokeWidthDp,
                        range = 0f..18f,
                        displayValue = "${selectedShapeLayer.strokeWidthDp.roundToInt()}dp",
                        tag = "editz_shape_stroke_slider",
                        onValueChange = { sw ->
                            onUpdateShape(selectedShapeLayer.id, false) { it.copy(strokeWidthDp = sw) }
                        },
                        onFinished = {
                            onUpdateShape(selectedShapeLayer.id, true) { it }
                        }
                    )
                }
            }
        }

        Text(
            text = "Bundled Vector Stickers",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurface
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StickerAsset.entries, key = { it.name }) { sticker ->
                Surface(
                    onClick = { onAddSticker(sticker) },
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .size(66.dp)
                        .testTag("editz_sticker_${sticker.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(sticker.drawableRes),
                            contentDescription = sticker.displayName,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = sticker.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (selectedStickerLayer != null) {
            ColorSwatchRow(
                label = "Sticker Tint (optional)",
                selectedArgb = selectedStickerLayer.tintArgb ?: 0x00000000L,
                includeTransparent = true,
                onSelect = { c ->
                    val tint = if (c == 0x00000000L) null else c
                    onUpdateStickerTint(selectedStickerLayer.id, tint)
                }
            )
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    selectedArgb: Long,
    includeTransparent: Boolean,
    onSelect: (Long) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val swatches = if (includeTransparent) PRESET_COLOR_PALETTE else PRESET_COLOR_PALETTE.dropLast(1)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            swatches.forEach { argb ->
                val isSelected = selectedArgb == argb
                val isNone = (argb ushr 24) == 0L
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isNone) cs.surfaceContainerLowest else Color(argb.toInt()))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) cs.primary else cs.outline,
                            shape = CircleShape
                        )
                        .clickable { onSelect(argb) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isNone) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "No fill",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
