package com.example.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.editor.BackgroundRemovalMode
import com.example.editor.BuiltInEditorPresets
import com.example.editor.EditorEditState
import com.example.editor.EditorPreset
import com.example.editor.EditorToolCategory
import com.example.editor.FrameBorderStyle
import com.example.editor.HslColorBand
import com.example.editor.MaskType
import com.example.editor.PresetCategory
import com.example.editor.SelectiveMask
import com.example.editor.SpotToolMode
import com.example.editor.StickerOverlayItem
import com.example.editor.TextOverlayItem
import com.example.editor.WhiteBalancePreset
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private fun formatEv(v: Float): String {
    val clean = if (abs(v) < 0.005f) 0f else v
    return if (clean > 0f) {
        String.format(Locale.US, "+%.2f", clean)
    } else {
        String.format(Locale.US, "%.2f", clean)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FazaEditorToolPanelContent(
    category: EditorToolCategory,
    editState: EditorEditState,
    customPresets: List<EditorPreset>,
    activeMaskId: String?,
    activeSpotTool: SpotToolMode,
    spotRadius: Float,
    cloneSourceSet: Boolean,
    brushEraseMode: Boolean,
    maskBrushRadius: Float,
    selectedOverlayId: String?,
    sourceAspectRatio: Float,
    selectedHslBand: HslColorBand = HslColorBand.RED,
    isWbPickerActive: Boolean = false,
    isHslPickerActive: Boolean = false,
    isBlurFocusPickerActive: Boolean = false,
    isColorRangePickerActive: Boolean = false,
    showMaskOverlay: Boolean = false,
    onSelectCategory: (EditorToolCategory) -> Unit = {},
    onSelectHslBand: (HslColorBand) -> Unit = {},
    onToggleWbPicker: () -> Unit = {},
    onToggleHslPicker: () -> Unit = {},
    onToggleBlurFocusPicker: () -> Unit = {},
    onToggleColorRangePicker: () -> Unit = {},
    onToggleMaskOverlay: () -> Unit = {},
    onApplyWbPreset: (WhiteBalancePreset) -> Unit = {},
    onApplyGeometryPreset: (String) -> Unit = {},
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit = {},
    onAutoAdjust: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onSelectMask: (String?) -> Unit,
    onSelectSpotTool: (SpotToolMode) -> Unit,
    onSpotRadiusChange: (Float) -> Unit,
    onToggleBrushErase: (Boolean) -> Unit,
    onMaskBrushRadiusChange: (Float) -> Unit,
    onSelectOverlay: (String?) -> Unit
) {
    val latestEditState by rememberUpdatedState(editState)
    val latestOnUpdateState by rememberUpdatedState(onUpdateState)
    val latestOnSliderDragFinished by rememberUpdatedState(onSliderDragFinished)

    when (category) {
        EditorToolCategory.PRESETS -> PresetsToolPanel(
            editState = editState,
            customPresets = customPresets,
            onUpdateState = onUpdateState,
            onSliderDragFinished = onSliderDragFinished,
            onSaveCustomPreset = onSaveCustomPreset,
            onDeleteCustomPreset = onDeleteCustomPreset
        )

        EditorToolCategory.CROP -> CropAndExpandProPanel(
            editState = editState,
            sourceAspectRatio = sourceAspectRatio,
            onUpdateState = onUpdateState,
            onSliderDragFinished = onSliderDragFinished,
            onApplyGeometryPreset = onApplyGeometryPreset
        )

        EditorToolCategory.LIGHT -> LightProPanel(
            editState = editState,
            onUpdateState = onUpdateState,
            onSliderDragFinished = onSliderDragFinished,
            onAutoAdjust = onAutoAdjust,
            onSelectCategory = onSelectCategory
        )

        EditorToolCategory.COLOR -> ColorProPanel(
            editState = editState,
            isWbPickerActive = isWbPickerActive,
            onToggleWbPicker = onToggleWbPicker,
            onApplyWbPreset = onApplyWbPreset,
            onSelectCategory = onSelectCategory,
            onUpdateState = onUpdateState,
            onSliderDragFinished = onSliderDragFinished
        )

        EditorToolCategory.CURVES -> InteractiveToneCurveCard(
            curves = editState.toneCurves,
            onCurvesChange = { latestOnUpdateState(latestEditState.copy(toneCurves = it), false) },
            onInteractionFinished = latestOnSliderDragFinished
        )

        EditorToolCategory.HSL -> HslColorMixerPanel(
            hslBands = editState.hslBands,
            selectedBand = selectedHslBand,
            onSelectBand = onSelectHslBand,
            isTargetedPickerActive = isHslPickerActive,
            onToggleTargetedPicker = onToggleHslPicker,
            onUpdateBand = { band, adj ->
                val cur = latestEditState
                val updated = cur.hslBands.toMutableMap().apply { put(band, adj) }
                latestOnUpdateState(cur.copy(hslBands = updated), false)
            },
            onInteractionFinished = latestOnSliderDragFinished
        )

        EditorToolCategory.WHEELS -> ColorWheelsPanel(
            wheels = editState.colorWheels,
            onUpdateWheels = { latestOnUpdateState(latestEditState.copy(colorWheels = it), false) },
            onInteractionFinished = latestOnSliderDragFinished
        )

        EditorToolCategory.BLUR -> BlurProPanel(
            editState = editState,
            isFocusPickerActive = isBlurFocusPickerActive,
            onToggleFocusPicker = onToggleBlurFocusPicker,
            onUpdateState = onUpdateState,
            onSliderDragFinished = onSliderDragFinished
        )

        EditorToolCategory.EFFECTS -> EffectsProPanel(
            editState = editState,
            onUpdateState = onUpdateState,
            onSliderDragFinished = onSliderDragFinished
        )

        EditorToolCategory.DETAIL -> DetailProPanel(
            editState = editState,
            onUpdateState = onUpdateState,
            onSliderDragFinished = onSliderDragFinished
        )

        EditorToolCategory.OPTICS -> OpticsProPanel(
            editState = editState,
            onUpdateState = onUpdateState,
            onSliderDragFinished = onSliderDragFinished
        )

        EditorToolCategory.PROFILES -> ProfilesProPanel(
            editState = editState,
            onUpdateState = onUpdateState,
            onSliderDragFinished = onSliderDragFinished
        )

        EditorToolCategory.PORTRAIT -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StudioSliderRow("Smooth Skin", editState.smoothSkin, 0f..100f, onValueChange = { latestOnUpdateState(latestEditState.copy(smoothSkin = it), false) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Face Enhance", editState.faceEnhancement, 0f..100f, onValueChange = { latestOnUpdateState(latestEditState.copy(faceEnhancement = it), false) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Eye Enhance", editState.eyeEnhancement, 0f..100f, onValueChange = { latestOnUpdateState(latestEditState.copy(eyeEnhancement = it), false) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Teeth Whitening", editState.teethWhitening, 0f..100f, onValueChange = { latestOnUpdateState(latestEditState.copy(teethWhitening = it), false) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Portrait Lighting", editState.portraitLighting, 0f..100f, onValueChange = { latestOnUpdateState(latestEditState.copy(portraitLighting = it), false) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Detail Enhance", editState.detailEnhancement, 0f..100f, onValueChange = { latestOnUpdateState(latestEditState.copy(detailEnhancement = it), false) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Natural Beauty", editState.naturalBeauty, 0f..100f, onValueChange = { latestOnUpdateState(latestEditState.copy(naturalBeauty = it), false) }, onValueChangeFinished = latestOnSliderDragFinished)
        }

        EditorToolCategory.RETOUCH -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpotToolMode.entries.forEach { mode ->
                    FilterChip(
                        selected = activeSpotTool == mode,
                        onClick = { onSelectSpotTool(mode) },
                        label = { Text(mode.label) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Healing, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            labelColor = Color(0xFFB4B7C5)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Text(
                text = when (activeSpotTool) {
                    SpotToolMode.CONTENT_REMOVE -> "Tap or brush over unwanted objects or distractions to seamlessly fill from surroundings."
                    SpotToolMode.BLEMISH_HEAL -> "Tap directly on any blemish or spot on the photo to heal seamlessly."
                    SpotToolMode.CLONE_STAMP -> if (cloneSourceSet) "Source set! Tap or drag to clone pixels. Long-press to move source." else "Long-press photo to set Clone source anchor, then tap to clone."
                    SpotToolMode.RED_EYE -> "Tap directly over red pupils to naturally neutralize red-eye."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB4B7C5)
            )
            StudioSliderRow(
                label = "Tool Size",
                value = spotRadius * 1000f,
                valueRange = 15f..120f,
                defaultValue = 40f,
                formatValue = { "${it.roundToInt()}px" },
                onValueChange = { onSpotRadiusChange(it / 1000f) }
            )
            if (editState.spotEdits.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onUpdateState(editState.copy(spotEdits = editState.spotEdits.dropLast(1)), true)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Undo Spot (${editState.spotEdits.size})")
                    }
                    TextButton(
                        onClick = { onUpdateState(editState.copy(spotEdits = emptyList()), true) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Clear All")
                    }
                }
            }
        }

        EditorToolCategory.MASKS -> MasksAndCutoutPanel(
            editState = editState,
            activeMaskId = activeMaskId,
            brushEraseMode = brushEraseMode,
            maskBrushRadius = maskBrushRadius,
            isColorRangePickerActive = isColorRangePickerActive,
            showMaskOverlay = showMaskOverlay,
            onToggleColorRangePicker = onToggleColorRangePicker,
            onToggleMaskOverlay = onToggleMaskOverlay,
            onSelectMask = onSelectMask,
            onToggleBrushErase = onToggleBrushErase,
            onMaskBrushRadiusChange = onMaskBrushRadiusChange,
            onUpdateState = onUpdateState,
            onSliderDragFinished = onSliderDragFinished
        )

        EditorToolCategory.OVERLAYS -> OverlaysAndFramesPanel(
            editState = editState,
            selectedOverlayId = selectedOverlayId,
            onSelectOverlay = onSelectOverlay,
            onUpdateState = onUpdateState,
            onSliderDragFinished = onSliderDragFinished
        )
    }
}

@Composable
private fun PresetsToolPanel(
    editState: EditorEditState,
    customPresets: List<EditorPreset>,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit
) {
    val latestEditState by rememberUpdatedState(editState)
    val latestOnUpdateState by rememberUpdatedState(onUpdateState)
    val latestOnSliderDragFinished by rememberUpdatedState(onSliderDragFinished)
    var selectedCat by remember { mutableStateOf(PresetCategory.ALL) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    val allPresets = remember(customPresets) { BuiltInEditorPresets.all + customPresets }
    val filtered = remember(selectedCat, allPresets) {
        if (selectedCat == PresetCategory.ALL) allPresets
        else allPresets.filter { it.category == selectedCat }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Preset") },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    placeholder = { Text("My Moody Look") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomPreset(presetNameInput)
                        presetNameInput = ""
                        showSaveDialog = false
                    }
                ) { Text("Save Preset") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { showSaveDialog = true },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Save Look")
            }
            PresetCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCat == cat,
                    onClick = { selectedCat = cat },
                    label = { Text(cat.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        selectedLabelColor = Color.White,
                        labelColor = Color(0xFFB4B7C5)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = editState.activePresetId == null,
                onClick = { onUpdateState(editState.copy(activePresetId = null), true) },
                label = { Text("None") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                    selectedLabelColor = Color.White,
                    labelColor = Color(0xFFB4B7C5)
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            )
            filtered.forEach { preset ->
                val isSelected = editState.activePresetId == preset.id
                Surface(
                    onClick = { onUpdateState(editState.copy(activePresetId = preset.id), true) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) Color(0xFF282C3C) else Color(0xFF171A23),
                    border = BorderStroke(
                        width = if (isSelected) 1.6.dp else 1.dp,
                        color = if (isSelected) Color(preset.previewColorArgb) else Color.White.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(preset.previewColorArgb))
                        )
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                        if (preset.isCustom) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onDeleteCustomPreset(preset.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete preset",
                                    tint = Color(0xFFB4B7C5),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (editState.activePresetId != null) {
            StudioSliderRow(
                label = "Filter Intensity",
                value = editState.presetIntensity,
                valueRange = 0f..100f,
                defaultValue = 100f,
                formatValue = { "${it.roundToInt()}%" },
                onValueChange = { latestOnUpdateState(latestEditState.copy(presetIntensity = it), false) },
                onValueChangeFinished = latestOnSliderDragFinished
            )
        }
    }
}

@Composable
private fun MasksAndCutoutPanel(
    editState: EditorEditState,
    activeMaskId: String?,
    brushEraseMode: Boolean,
    maskBrushRadius: Float,
    isColorRangePickerActive: Boolean,
    showMaskOverlay: Boolean,
    onToggleColorRangePicker: () -> Unit,
    onToggleMaskOverlay: () -> Unit,
    onSelectMask: (String?) -> Unit,
    onToggleBrushErase: (Boolean) -> Unit,
    onMaskBrushRadiusChange: (Float) -> Unit,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit
) {
    val latestEditState by rememberUpdatedState(editState)
    val latestOnUpdateState by rememberUpdatedState(onUpdateState)
    val latestOnSliderDragFinished by rememberUpdatedState(onSliderDragFinished)
    val activeMask = editState.masks.firstOrNull { it.id == activeMaskId } ?: editState.masks.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Background Removal & Subject Cutout",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFB4B7C5)
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BackgroundRemovalMode.entries.forEach { mode ->
                FilterChip(
                    selected = editState.bgRemovalMode == mode,
                    onClick = { onUpdateState(editState.copy(bgRemovalMode = mode), true) },
                    label = { Text(mode.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        selectedLabelColor = Color.White,
                        labelColor = Color(0xFFB4B7C5)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Create new Mask",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFB4B7C5)
            )
            if (activeMask != null) {
                FilterChip(
                    selected = showMaskOverlay,
                    onClick = onToggleMaskOverlay,
                    label = { Text(if (showMaskOverlay) "Overlay On" else "Overlay") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFFE11D48).copy(alpha = 0.35f),
                        selectedLabelColor = Color.White,
                        labelColor = Color(0xFFB4B7C5)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MaskType.entries.forEach { type ->
                OutlinedButton(
                    onClick = {
                        val created = SelectiveMask(
                            type = type,
                            name = "${type.label} ${editState.masks.size + 1}"
                        )
                        onUpdateState(editState.copy(masks = editState.masks + created), true)
                        onSelectMask(created.id)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    val icon = when (type) {
                        MaskType.SUBJECT, MaskType.BACKGROUND -> Icons.Rounded.Person
                        MaskType.SKY -> Icons.Rounded.WbCloudy
                        MaskType.COLOR_RANGE -> Icons.Rounded.Colorize
                        MaskType.LUMINANCE_RANGE -> Icons.Rounded.AutoFixHigh
                        else -> Icons.Rounded.Brush
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(type.label)
                }
            }
        }

        if (editState.masks.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                editState.masks.forEach { mask ->
                    FilterChip(
                        selected = activeMask?.id == mask.id,
                        onClick = { onSelectMask(mask.id) },
                        label = { Text(mask.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            labelColor = Color(0xFFB4B7C5)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (activeMask != null) {
            fun patchMask(transform: (SelectiveMask) -> SelectiveMask, recordUndo: Boolean = false) {
                val cur = latestEditState
                val list = cur.masks.map { if (it.id == activeMask.id) transform(it) else it }
                latestOnUpdateState(cur.copy(masks = list), recordUndo)
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeMask.type == MaskType.BRUSH) {
                    FilterChip(
                        selected = !brushEraseMode,
                        onClick = { onToggleBrushErase(false) },
                        label = { Text("Paint Brush") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = brushEraseMode,
                        onClick = { onToggleBrushErase(true) },
                        label = { Text("Erase Brush") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                if (activeMask.type == MaskType.COLOR_RANGE) {
                    FilterChip(
                        selected = isColorRangePickerActive,
                        onClick = onToggleColorRangePicker,
                        label = { Text(if (isColorRangePickerActive) "Tap Photo Color" else "Pick Color") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Colorize, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            labelColor = Color(0xFFB4B7C5)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                FilterChip(
                    selected = activeMask.inverted,
                    onClick = { patchMask({ it.copy(inverted = !it.inverted) }, recordUndo = true) },
                    label = { Text("Invert") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                IconButton(
                    onClick = { patchMask({ it.copy(enabled = !it.enabled) }, recordUndo = true) }
                ) {
                    Icon(
                        imageVector = if (activeMask.enabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = "Toggle mask visibility",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = {
                        val remaining = latestEditState.masks.filterNot { it.id == activeMask.id }
                        latestOnUpdateState(latestEditState.copy(masks = remaining), true)
                        onSelectMask(remaining.firstOrNull()?.id)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete mask",
                        tint = Color(0xFFFF8A8A)
                    )
                }
            }

            Text(
                text = when (activeMask.type) {
                    MaskType.BRUSH -> "Drag directly on the photo above to paint local adjustments."
                    MaskType.LINEAR_GRADIENT -> "Drag on the photo to move the linear gradient."
                    MaskType.RADIAL_GRADIENT -> "Drag on the photo to position the radial gradient."
                    MaskType.SUBJECT -> "Subject detected automatically — adjust local sliders below."
                    MaskType.SKY -> "Sky detected automatically — adjust local sliders below."
                    MaskType.BACKGROUND -> "Background isolated automatically — adjust local sliders below."
                    MaskType.COLOR_RANGE -> "Tap Pick Color then tap a hue on the photo, and refine tolerance below."
                    MaskType.LUMINANCE_RANGE -> "Target specific shadow, midtone, or highlight brightness ranges below."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB4B7C5)
            )

            if (activeMask.type == MaskType.COLOR_RANGE) {
                StudioSliderRow(
                    label = "Color Refine",
                    value = activeMask.rangeRefine,
                    valueRange = 5f..100f,
                    defaultValue = 38f,
                    formatValue = { "${it.roundToInt()}%" },
                    onValueChange = { v -> patchMask({ it.copy(rangeRefine = v) }) },
                    onValueChangeFinished = latestOnSliderDragFinished
                )
            }
            if (activeMask.type == MaskType.LUMINANCE_RANGE) {
                StudioSliderRow(
                    label = "Luminance Min",
                    value = activeMask.lumMin * 100f,
                    valueRange = 0f..100f,
                    defaultValue = 35f,
                    formatValue = { "${it.roundToInt()}%" },
                    onValueChange = { v -> patchMask({ it.copy(lumMin = (v / 100f).coerceIn(0f, 1f)) }) },
                    onValueChangeFinished = latestOnSliderDragFinished
                )
                StudioSliderRow(
                    label = "Luminance Max",
                    value = activeMask.lumMax * 100f,
                    valueRange = 0f..100f,
                    defaultValue = 88f,
                    formatValue = { "${it.roundToInt()}%" },
                    onValueChange = { v -> patchMask({ it.copy(lumMax = (v / 100f).coerceIn(0f, 1f)) }) },
                    onValueChangeFinished = latestOnSliderDragFinished
                )
            }
            if (activeMask.type == MaskType.BRUSH) {
                StudioSliderRow(
                    label = "Brush Size",
                    value = maskBrushRadius * 1000f,
                    valueRange = 20f..160f,
                    defaultValue = 60f,
                    formatValue = { "${it.roundToInt()}px" },
                    onValueChange = { onMaskBrushRadiusChange(it / 1000f) }
                )
            }
            StudioSliderRow("Mask Exposure", activeMask.exposure, -2f..2f, formatValue = ::formatEv, onValueChange = { v -> patchMask({ it.copy(exposure = v) }) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Mask Contrast", activeMask.contrast, -100f..100f, onValueChange = { v -> patchMask({ it.copy(contrast = v) }) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Mask Highlights", activeMask.highlights, -100f..100f, onValueChange = { v -> patchMask({ it.copy(highlights = v) }) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Mask Shadows", activeMask.shadows, -100f..100f, onValueChange = { v -> patchMask({ it.copy(shadows = v) }) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Mask Saturation", activeMask.saturation, -100f..100f, onValueChange = { v -> patchMask({ it.copy(saturation = v) }) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Mask Temperature", activeMask.temperature, -100f..100f, onValueChange = { v -> patchMask({ it.copy(temperature = v) }) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Mask Clarity", activeMask.clarity, -100f..100f, onValueChange = { v -> patchMask({ it.copy(clarity = v) }) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Mask Sharpness", activeMask.sharpness, 0f..100f, onValueChange = { v -> patchMask({ it.copy(sharpness = v) }) }, onValueChangeFinished = latestOnSliderDragFinished)
            StudioSliderRow("Mask Blur", activeMask.blur, 0f..100f, onValueChange = { v -> patchMask({ it.copy(blur = v) }) }, onValueChangeFinished = latestOnSliderDragFinished)
            if (activeMask.type == MaskType.RADIAL_GRADIENT || activeMask.type == MaskType.LINEAR_GRADIENT) {
                StudioSliderRow("Mask Feather", activeMask.feather * 100f, 5f..100f, defaultValue = 45f, onValueChange = { v -> patchMask({ it.copy(feather = v / 100f) }) }, onValueChangeFinished = latestOnSliderDragFinished)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverlaysAndFramesPanel(
    editState: EditorEditState,
    selectedOverlayId: String?,
    onSelectOverlay: (String?) -> Unit,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit
) {
    val latestEditState by rememberUpdatedState(editState)
    val latestOnUpdateState by rememberUpdatedState(onUpdateState)
    val latestOnSliderDragFinished by rememberUpdatedState(onSliderDragFinished)
    var showAddTextDialog by remember { mutableStateOf(false) }
    var newTextValue by remember { mutableStateOf("") }
    var selectedTextColor by remember { mutableStateOf(0xFFFFFFFFL) }

    val stickerChoices = remember {
        listOf("✨", "📸", "🔥", "❤️", "🌟", "🎬", "🌿", "⚡", "👑", "📍")
    }

    if (showAddTextDialog) {
        AlertDialog(
            onDismissRequest = { showAddTextDialog = false },
            title = { Text("Add Text Overlay") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTextValue,
                        onValueChange = { newTextValue = it },
                        label = { Text("Caption or Watermark") },
                        placeholder = { Text("Shot on FAZA Studio") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0xFFFFFFFFL, 0xFF111318L, 0xFFF59E0BL, 0xFFEF4444L, 0xFF38BDF8L).forEach { col ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { selectedTextColor = col },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(col),
                                    border = BorderStroke(
                                        width = if (selectedTextColor == col) 2.5.dp else 1.dp,
                                        color = if (selectedTextColor == col) MaterialTheme.colorScheme.primary else Color.Gray
                                    ),
                                    modifier = Modifier.size(34.dp)
                                ) {}
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTextValue.isNotBlank()) {
                            val item = TextOverlayItem(
                                text = newTextValue.trim(),
                                colorArgb = selectedTextColor
                            )
                            onUpdateState(editState.copy(textOverlays = editState.textOverlays + item), true)
                            onSelectOverlay(item.id)
                        }
                        newTextValue = ""
                        showAddTextDialog = false
                    }
                ) { Text("Add Text") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTextDialog = false }) { Text("Cancel") }
            }
        )
    }

    val activeTextOverlay = editState.textOverlays.firstOrNull { it.id == selectedOverlayId }
        ?: if (editState.stickerOverlays.none { it.id == selectedOverlayId }) editState.textOverlays.lastOrNull() else null
    val activeStickerOverlay = editState.stickerOverlays.firstOrNull { it.id == selectedOverlayId }
        ?: if (activeTextOverlay == null) editState.stickerOverlays.lastOrNull() else null

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showAddTextDialog = true },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Text")
            }
            stickerChoices.forEach { glyph ->
                Surface(
                    onClick = {
                        val st = StickerOverlayItem(glyph = glyph)
                        onUpdateState(editState.copy(stickerOverlays = editState.stickerOverlays + st), true)
                        onSelectOverlay(st.id)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1D202A),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = glyph, fontSize = 20.sp)
                    }
                }
            }
        }

        if (editState.textOverlays.isNotEmpty() || editState.stickerOverlays.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                editState.textOverlays.forEach { txt ->
                    FilterChip(
                        selected = activeTextOverlay?.id == txt.id,
                        onClick = { onSelectOverlay(txt.id) },
                        label = { Text("T: ${txt.text.take(14)}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            labelColor = Color(0xFFB4B7C5)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                editState.stickerOverlays.forEach { st ->
                    FilterChip(
                        selected = activeStickerOverlay?.id == st.id,
                        onClick = { onSelectOverlay(st.id) },
                        label = { Text(st.glyph, fontSize = 16.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            labelColor = Color(0xFFB4B7C5)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (activeTextOverlay != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Text: \"${activeTextOverlay.text}\" (drag photo to move)",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val remaining = editState.textOverlays.filterNot { it.id == activeTextOverlay.id }
                        onUpdateState(editState.copy(textOverlays = remaining), true)
                        onSelectOverlay(remaining.lastOrNull()?.id ?: editState.stickerOverlays.lastOrNull()?.id)
                    }
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove text", tint = Color(0xFFFF8A8A))
                }
            }
            StudioSliderRow(
                label = "Text Size",
                value = activeTextOverlay.scale * 100f,
                valueRange = 40f..280f,
                defaultValue = 100f,
                formatValue = { "${it.roundToInt()}%" },
                onValueChange = { pct ->
                    val cur = latestEditState
                    val updated = cur.textOverlays.map {
                        if (it.id == activeTextOverlay.id) it.copy(scale = pct / 100f) else it
                    }
                    latestOnUpdateState(cur.copy(textOverlays = updated), false)
                },
                onValueChangeFinished = latestOnSliderDragFinished
            )
            StudioSliderRow(
                label = "Text Rotation",
                value = activeTextOverlay.rotationDeg,
                valueRange = -180f..180f,
                formatValue = { "${it.roundToInt()}°" },
                onValueChange = { deg ->
                    val cur = latestEditState
                    val updated = cur.textOverlays.map {
                        if (it.id == activeTextOverlay.id) it.copy(rotationDeg = deg) else it
                    }
                    latestOnUpdateState(cur.copy(textOverlays = updated), false)
                },
                onValueChangeFinished = latestOnSliderDragFinished
            )
        }

        if (activeStickerOverlay != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Sticker ${activeStickerOverlay.glyph} (drag photo to place)",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                IconButton(
                    onClick = {
                        val remaining = latestEditState.stickerOverlays.filterNot { it.id == activeStickerOverlay.id }
                        latestOnUpdateState(latestEditState.copy(stickerOverlays = remaining), true)
                        onSelectOverlay(remaining.lastOrNull()?.id ?: latestEditState.textOverlays.lastOrNull()?.id)
                    }
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove sticker", tint = Color(0xFFFF8A8A))
                }
            }
            StudioSliderRow(
                label = "Sticker Size",
                value = activeStickerOverlay.scale * 100f,
                valueRange = 40f..280f,
                defaultValue = 100f,
                formatValue = { "${it.roundToInt()}%" },
                onValueChange = { pct ->
                    val cur = latestEditState
                    val updated = cur.stickerOverlays.map {
                        if (it.id == activeStickerOverlay.id) it.copy(scale = pct / 100f) else it
                    }
                    latestOnUpdateState(cur.copy(stickerOverlays = updated), false)
                },
                onValueChangeFinished = latestOnSliderDragFinished
            )
            StudioSliderRow(
                label = "Sticker Rotation",
                value = activeStickerOverlay.rotationDeg,
                valueRange = -180f..180f,
                formatValue = { "${it.roundToInt()}°" },
                onValueChange = { deg ->
                    val cur = latestEditState
                    val updated = cur.stickerOverlays.map {
                        if (it.id == activeStickerOverlay.id) it.copy(rotationDeg = deg) else it
                    }
                    latestOnUpdateState(cur.copy(stickerOverlays = updated), false)
                },
                onValueChangeFinished = latestOnSliderDragFinished
            )
        }

        Text(
            text = "Frames & Borders",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFB4B7C5)
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FrameBorderStyle.entries.forEach { style ->
                FilterChip(
                    selected = editState.frameStyle == style,
                    onClick = { latestOnUpdateState(latestEditState.copy(frameStyle = style), true) },
                    label = { Text(style.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        selectedLabelColor = Color.White,
                        labelColor = Color(0xFFB4B7C5)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        if (editState.frameStyle != FrameBorderStyle.NONE) {
            StudioSliderRow(
                label = "Frame Thickness",
                value = editState.frameThickness,
                valueRange = 8f..80f,
                defaultValue = 24f,
                onValueChange = { latestOnUpdateState(latestEditState.copy(frameThickness = it), false) },
                onValueChangeFinished = latestOnSliderDragFinished
            )
            StudioSliderRow(
                label = "Corner Radius",
                value = editState.frameCornerRadius,
                valueRange = 0f..60f,
                onValueChange = { latestOnUpdateState(latestEditState.copy(frameCornerRadius = it), false) },
                onValueChangeFinished = latestOnSliderDragFinished
            )
        }
    }
}
