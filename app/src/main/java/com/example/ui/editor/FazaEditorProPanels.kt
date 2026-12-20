package com.example.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurCircular
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Tonality
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.editor.BokehStyle
import com.example.editor.CropAspectPreset
import com.example.editor.CropPresetGroup
import com.example.editor.EditorColorProfile
import com.example.editor.EditorEditState
import com.example.editor.EditorToolCategory
import com.example.editor.GlowStyle
import com.example.editor.WhiteBalancePreset
import com.example.ui.theme.JetBrainsMonoFamily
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

private fun formatDeg(v: Float): String {
    val clean = if (abs(v) < 0.05f) 0f else v
    return if (clean > 0f) {
        String.format(Locale.US, "+%.2f°", clean)
    } else {
        String.format(Locale.US, "%.2f°", clean)
    }
}

@Composable
internal fun ProSubTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Column(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else Color(0xFF9EA3B5)
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(if (selected) 36.dp else 0.dp)
                        .height(2.5.dp)
                        .background(
                            color = if (selected) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(999.dp)
                        )
                )
            }
        }
    }
}

@Composable
internal fun ProSwitchRow(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF171A23),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9EA3B5),
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
internal fun LightProPanel(
    editState: EditorEditState,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit,
    onAutoAdjust: () -> Unit,
    onSelectCategory: (EditorToolCategory) -> Unit
) {
    val latestState by rememberUpdatedState(editState)
    val latestUpdate by rememberUpdatedState(onUpdateState)
    val latestFinish by rememberUpdatedState(onSliderDragFinished)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onSelectCategory(EditorToolCategory.CURVES) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ShowChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Curve")
                }
                OutlinedButton(
                    onClick = onAutoAdjust,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Auto")
                }
            }
            TextButton(
                onClick = {
                    latestUpdate(
                        latestState.copy(
                            exposure = 0f, brightness = 0f, contrast = 0f,
                            highlights = 0f, shadows = 0f, whites = 0f, blacks = 0f, hdrMode = false
                        ),
                        true
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Reset Light") }
        }

        StudioSliderRow("Exposure (EV)", editState.exposure, -2f..2f, formatValue = ::formatEv, onValueChange = { latestUpdate(latestState.copy(exposure = it), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Brightness", editState.brightness, -100f..100f, onValueChange = { latestUpdate(latestState.copy(brightness = it), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Contrast", editState.contrast, -100f..100f, onValueChange = { latestUpdate(latestState.copy(contrast = it), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Highlights", editState.highlights, -100f..100f, onValueChange = { latestUpdate(latestState.copy(highlights = it), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Shadows", editState.shadows, -100f..100f, onValueChange = { latestUpdate(latestState.copy(shadows = it), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Whites", editState.whites, -100f..100f, onValueChange = { latestUpdate(latestState.copy(whites = it), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Blacks", editState.blacks, -100f..100f, onValueChange = { latestUpdate(latestState.copy(blacks = it), false) }, onValueChangeFinished = latestFinish)

        Spacer(Modifier.height(2.dp))
        ProSwitchRow(
            label = "Edit in HDR Mode",
            subtitle = "Extended highlight recovery & shadow depth",
            checked = editState.hdrMode,
            onCheckedChange = { latestUpdate(latestState.copy(hdrMode = it), true) }
        )
    }
}

@Composable
internal fun ColorProPanel(
    editState: EditorEditState,
    isWbPickerActive: Boolean,
    onToggleWbPicker: () -> Unit,
    onApplyWbPreset: (WhiteBalancePreset) -> Unit,
    onSelectCategory: (EditorToolCategory) -> Unit,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit
) {
    val latestState by rememberUpdatedState(editState)
    val latestUpdate by rememberUpdatedState(onUpdateState)
    val latestFinish by rememberUpdatedState(onSliderDragFinished)
    var showWbMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Quick action chips: B & W, Grading, Mix
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = editState.bwEnabled,
                onClick = { latestUpdate(latestState.copy(bwEnabled = !latestState.bwEnabled), true) },
                label = { Text("B & W") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                    selectedLabelColor = Color.White,
                    labelColor = Color(0xFFB4B7C5)
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            )
            OutlinedButton(
                onClick = { onSelectCategory(EditorToolCategory.WHEELS) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Tonality, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Grading")
            }
            OutlinedButton(
                onClick = { onSelectCategory(EditorToolCategory.HSL) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Mix")
            }
        }

        // White Balance dropdown + Eyedropper button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "White balance",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFB4B7C5)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box {
                    Surface(
                        onClick = { showWbMenu = true },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF1A1D27),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = editState.wbPreset.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Select white balance preset",
                                tint = Color(0xFFB4B7C5),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showWbMenu,
                        onDismissRequest = { showWbMenu = false }
                    ) {
                        WhiteBalancePreset.entries.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = preset.label,
                                        fontWeight = if (editState.wbPreset == preset) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    showWbMenu = false
                                    onApplyWbPreset(preset)
                                }
                            )
                        }
                    }
                }

                Surface(
                    onClick = onToggleWbPicker,
                    shape = CircleShape,
                    color = if (isWbPickerActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else Color(0xFF1A1D27),
                    border = BorderStroke(
                        1.dp,
                        if (isWbPickerActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Colorize,
                            contentDescription = "Pick neutral white balance from photo",
                            tint = if (isWbPickerActive) MaterialTheme.colorScheme.primary else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (isWbPickerActive) {
            Text(
                text = "Tap any neutral gray or white area on the photo to balance color temperature.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        StudioSliderRow("Temp", editState.temperature, -100f..100f, onValueChange = { latestUpdate(latestState.copy(temperature = it, wbPreset = WhiteBalancePreset.CUSTOM), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Tint", editState.tint, -100f..100f, onValueChange = { latestUpdate(latestState.copy(tint = it, wbPreset = WhiteBalancePreset.CUSTOM), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Vibrance", editState.vibrance, -100f..100f, onValueChange = { latestUpdate(latestState.copy(vibrance = it), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Saturation", editState.saturation, -100f..100f, onValueChange = { latestUpdate(latestState.copy(saturation = it), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Hue Shift", editState.hueShift, -180f..180f, onValueChange = { latestUpdate(latestState.copy(hueShift = it), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Red Balance", editState.colorBalanceR, -100f..100f, onValueChange = { latestUpdate(latestState.copy(colorBalanceR = it), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Green Balance", editState.colorBalanceG, -100f..100f, onValueChange = { latestUpdate(latestState.copy(colorBalanceG = it), false) }, onValueChangeFinished = latestFinish)
        StudioSliderRow("Blue Balance", editState.colorBalanceB, -100f..100f, onValueChange = { latestUpdate(latestState.copy(colorBalanceB = it), false) }, onValueChangeFinished = latestFinish)
    }
}

@Composable
internal fun BlurProPanel(
    editState: EditorEditState,
    isFocusPickerActive: Boolean,
    onToggleFocusPicker: () -> Unit,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit
) {
    val latestState by rememberUpdatedState(editState)
    val latestUpdate by rememberUpdatedState(onUpdateState)
    val latestFinish by rememberUpdatedState(onSliderDragFinished)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioSliderRow(
            label = "Blur amount",
            value = editState.backgroundBlur,
            valueRange = 0f..100f,
            onValueChange = { latestUpdate(latestState.copy(backgroundBlur = it), false) },
            onValueChangeFinished = latestFinish
        )

        Text(
            text = "Bokeh",
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFFB4B7C5)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BokehStyle.entries.forEach { style ->
                val selected = editState.bokehStyle == style
                FilterChip(
                    selected = selected,
                    onClick = { latestUpdate(latestState.copy(bokehStyle = style), true) },
                    label = { Text(style.label) },
                    leadingIcon = {
                        Icon(Icons.Rounded.BlurCircular, contentDescription = null, modifier = Modifier.size(16.dp))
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
            text = "Focus",
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFFB4B7C5)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = editState.blurFocusSubject,
                onClick = {
                    if (isFocusPickerActive) onToggleFocusPicker()
                    latestUpdate(latestState.copy(blurFocusSubject = true), true)
                },
                label = { Text("Subject") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                    selectedLabelColor = Color.White,
                    labelColor = Color(0xFFB4B7C5)
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            )
            FilterChip(
                selected = !editState.blurFocusSubject || isFocusPickerActive,
                onClick = {
                    latestUpdate(latestState.copy(blurFocusSubject = false), true)
                    onToggleFocusPicker()
                },
                label = { Text(if (isFocusPickerActive) "Tap Photo Focus" else "Point Focus") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                    selectedLabelColor = Color.White,
                    labelColor = Color(0xFFB4B7C5)
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }

        if (!editState.blurFocusSubject) {
            StudioSliderRow(
                label = "Focal range",
                value = editState.blurFocusRange * 100f,
                valueRange = 10f..90f,
                defaultValue = 35f,
                formatValue = { "${it.roundToInt()}%" },
                onValueChange = { latestUpdate(latestState.copy(blurFocusRange = it / 100f), false) },
                onValueChangeFinished = latestFinish
            )
        }

        StudioSliderRow(
            label = "Uniform Blur",
            value = editState.blur,
            valueRange = 0f..100f,
            onValueChange = { latestUpdate(latestState.copy(blur = it), false) },
            onValueChangeFinished = latestFinish
        )
    }
}

@Composable
internal fun EffectsProPanel(
    editState: EditorEditState,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Effects, 1=Vignette, 2=Grain, 3=Glow
    var showGlowMenu by remember { mutableStateOf(false) }
    val latestState by rememberUpdatedState(editState)
    val latestUpdate by rememberUpdatedState(onUpdateState)
    val latestFinish by rememberUpdatedState(onSliderDragFinished)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ProSubTabRow(
            tabs = listOf("Effects", "Vignette", "Grain", "Glow"),
            selectedIndex = subTab,
            onSelect = { subTab = it }
        )

        when (subTab) {
            0 -> {
                StudioSliderRow("Texture", editState.texture, -100f..100f, onValueChange = { latestUpdate(latestState.copy(texture = it), false) }, onValueChangeFinished = latestFinish)
                StudioSliderRow("Clarity", editState.clarity, -100f..100f, onValueChange = { latestUpdate(latestState.copy(clarity = it), false) }, onValueChangeFinished = latestFinish)
                StudioSliderRow("Dehaze", editState.dehaze, -100f..100f, onValueChange = { latestUpdate(latestState.copy(dehaze = it), false) }, onValueChangeFinished = latestFinish)
            }
            1 -> {
                StudioSliderRow("Vignette Amount", editState.vignette, -100f..100f, onValueChange = { latestUpdate(latestState.copy(vignette = it), false) }, onValueChangeFinished = latestFinish)
            }
            2 -> {
                StudioSliderRow("Grain Amount", editState.grain, 0f..100f, onValueChange = { latestUpdate(latestState.copy(grain = it), false) }, onValueChangeFinished = latestFinish)
            }
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Style",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFB4B7C5)
                    )
                    Box {
                        Surface(
                            onClick = { showGlowMenu = true },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1A1D27),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = editState.glowStyle.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Select glow style",
                                    tint = Color(0xFFB4B7C5),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showGlowMenu,
                            onDismissRequest = { showGlowMenu = false }
                        ) {
                            GlowStyle.entries.forEach { style ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = style.label,
                                            fontWeight = if (editState.glowStyle == style) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        showGlowMenu = false
                                        latestUpdate(latestState.copy(glowStyle = style), true)
                                    }
                                )
                            }
                        }
                    }
                }
                StudioSliderRow(
                    label = "Amount",
                    value = editState.glowAmount,
                    valueRange = 0f..100f,
                    onValueChange = { latestUpdate(latestState.copy(glowAmount = it), false) },
                    onValueChangeFinished = latestFinish
                )
            }
        }
    }
}

@Composable
internal fun DetailProPanel(
    editState: EditorEditState,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Sharpening, 1=Noise, 2=Color noise
    val latestState by rememberUpdatedState(editState)
    val latestUpdate by rememberUpdatedState(onUpdateState)
    val latestFinish by rememberUpdatedState(onSliderDragFinished)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ProSubTabRow(
            tabs = listOf("Sharpening", "Noise", "Color noise"),
            selectedIndex = subTab,
            onSelect = { subTab = it }
        )

        when (subTab) {
            0 -> {
                StudioSliderRow("Sharpening", editState.sharpening, 0f..150f, onValueChange = { latestUpdate(latestState.copy(sharpening = it), false) }, onValueChangeFinished = latestFinish)
                StudioSliderRow(
                    label = "Radius",
                    value = editState.sharpeningRadius,
                    valueRange = 0.5f..3.0f,
                    defaultValue = 1.0f,
                    formatValue = { String.format(Locale.US, "%.1f", it) },
                    onValueChange = { latestUpdate(latestState.copy(sharpeningRadius = it), false) },
                    onValueChangeFinished = latestFinish
                )
                StudioSliderRow("Detail", editState.sharpeningDetail, 0f..100f, defaultValue = 25f, onValueChange = { latestUpdate(latestState.copy(sharpeningDetail = it), false) }, onValueChangeFinished = latestFinish)
                StudioSliderRow("Masking", editState.sharpeningMasking, 0f..100f, defaultValue = 0f, onValueChange = { latestUpdate(latestState.copy(sharpeningMasking = it), false) }, onValueChangeFinished = latestFinish)
            }
            1 -> {
                StudioSliderRow("Noise Reduction", editState.noiseReduction, 0f..100f, onValueChange = { latestUpdate(latestState.copy(noiseReduction = it), false) }, onValueChangeFinished = latestFinish)
                StudioSliderRow("Detail", editState.noiseDetail, 0f..100f, defaultValue = 50f, onValueChange = { latestUpdate(latestState.copy(noiseDetail = it), false) }, onValueChangeFinished = latestFinish)
                StudioSliderRow("Contrast", editState.noiseContrast, 0f..100f, defaultValue = 0f, onValueChange = { latestUpdate(latestState.copy(noiseContrast = it), false) }, onValueChangeFinished = latestFinish)
            }
            else -> {
                StudioSliderRow("Color Noise Reduction", editState.colorNoiseReduction, 0f..100f, onValueChange = { latestUpdate(latestState.copy(colorNoiseReduction = it), false) }, onValueChangeFinished = latestFinish)
                StudioSliderRow("Detail", editState.colorNoiseDetail, 0f..100f, defaultValue = 50f, onValueChange = { latestUpdate(latestState.copy(colorNoiseDetail = it), false) }, onValueChangeFinished = latestFinish)
                StudioSliderRow("Smoothness", editState.colorNoiseSmoothness, 0f..100f, defaultValue = 50f, onValueChange = { latestUpdate(latestState.copy(colorNoiseSmoothness = it), false) }, onValueChangeFinished = latestFinish)
            }
        }
    }
}

@Composable
internal fun OpticsProPanel(
    editState: EditorEditState,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit
) {
    val latestState by rememberUpdatedState(editState)
    val latestUpdate by rememberUpdatedState(onUpdateState)
    val latestFinish by rememberUpdatedState(onSliderDragFinished)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ProSwitchRow(
            label = "Remove Chromatic Aberration",
            subtitle = "Reduces color fringing on high-contrast edges",
            checked = editState.removeChromaticAberration,
            onCheckedChange = { latestUpdate(latestState.copy(removeChromaticAberration = it), true) }
        )
        ProSwitchRow(
            label = "Enable Lens Corrections",
            subtitle = "Balances barrel curvature and corner falloff",
            checked = editState.enableLensCorrections,
            onCheckedChange = { latestUpdate(latestState.copy(enableLensCorrections = it), true) }
        )
        StudioSliderRow(
            label = "Manual Distortion",
            value = editState.lensCorrection,
            valueRange = -50f..50f,
            onValueChange = { latestUpdate(latestState.copy(lensCorrection = it), false) },
            onValueChangeFinished = latestFinish
        )
        StudioSliderRow(
            label = "Chromatic Defringe",
            value = editState.chromaticAberration,
            valueRange = 0f..100f,
            onValueChange = { latestUpdate(latestState.copy(chromaticAberration = it), false) },
            onValueChangeFinished = latestFinish
        )
    }
}

@Composable
internal fun ProfilesProPanel(
    editState: EditorEditState,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit
) {
    val latestState by rememberUpdatedState(editState)
    val latestUpdate by rememberUpdatedState(onUpdateState)
    val latestFinish by rememberUpdatedState(onSliderDragFinished)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EditorColorProfile.entries.forEach { profile ->
                val selected = editState.activeProfileId == profile.id
                Surface(
                    onClick = { latestUpdate(latestState.copy(activeProfileId = profile.id), true) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) Color(0xFF282C3C) else Color(0xFF171A23),
                    border = BorderStroke(
                        width = if (selected) 1.6.dp else 1.dp,
                        color = if (selected) Color(profile.badgeArgb) else Color.White.copy(alpha = 0.12f)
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
                                .background(Color(profile.badgeArgb))
                        )
                        Text(
                            text = profile.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        StudioSliderRow(
            label = "Amount",
            value = editState.profileAmount,
            valueRange = 0f..200f,
            defaultValue = 100f,
            formatValue = { "${it.roundToInt()}" },
            onValueChange = { latestUpdate(latestState.copy(profileAmount = it), false) },
            onValueChangeFinished = latestFinish
        )
    }
}

@Composable
internal fun CropAndExpandProPanel(
    editState: EditorEditState,
    sourceAspectRatio: Float,
    onUpdateState: (EditorEditState, Boolean) -> Unit,
    onSliderDragFinished: () -> Unit,
    onApplyGeometryPreset: (String) -> Unit
) {
    val latestState by rememberUpdatedState(editState)
    val latestUpdate by rememberUpdatedState(onUpdateState)
    val latestFinish by rememberUpdatedState(onSliderDragFinished)

    var subTab by remember { mutableIntStateOf(0) } // 0=Aspect, 1=Geometry
    var showRatiosMenu by remember { mutableStateOf(false) }
    var showIgMenu by remember { mutableStateOf(false) }

    var widthText by remember(editState.resizeWidth) {
        mutableStateOf(if (editState.resizeWidth > 0) editState.resizeWidth.toString() else "")
    }
    var heightText by remember(editState.resizeHeight) {
        mutableStateOf(if (editState.resizeHeight > 0) editState.resizeHeight.toString() else "")
    }

    fun selectCropPreset(preset: CropAspectPreset) {
        val nextBounds = computeBoundsForPreset(preset, sourceAspectRatio)
        latestUpdate(
            latestState.copy(
                aspectPreset = preset,
                lockAspectRatio = preset != CropAspectPreset.FREE,
                cropLeft = nextBounds[0],
                cropTop = nextBounds[1],
                cropRight = nextBounds[2],
                cropBottom = nextBounds[3]
            ),
            true
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ProSubTabRow(
            tabs = listOf("Aspect", "Geometry"),
            selectedIndex = subTab,
            onSelect = { subTab = it }
        )

        if (subTab == 0) {
            // Top Rotate / Flip / Lock / Reset actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val nextRot = (latestState.rotationSteps90 + 1) % 4
                        val nextAspect = 1f / sourceAspectRatio.coerceIn(0.2f, 5f)
                        val nextBounds = if (latestState.aspectPreset != CropAspectPreset.FREE &&
                            latestState.aspectPreset != CropAspectPreset.ORIGINAL
                        ) {
                            computeBoundsForPreset(latestState.aspectPreset, nextAspect)
                        } else {
                            floatArrayOf(latestState.cropLeft, latestState.cropTop, latestState.cropRight, latestState.cropBottom)
                        }
                        latestUpdate(
                            latestState.copy(
                                rotationSteps90 = nextRot,
                                cropLeft = nextBounds[0],
                                cropTop = nextBounds[1],
                                cropRight = nextBounds[2],
                                cropBottom = nextBounds[3]
                            ),
                            true
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Rotate90DegreesCw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("90°")
                }
                OutlinedButton(
                    onClick = { latestUpdate(latestState.copy(flipHorizontal = !latestState.flipHorizontal), true) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Flip H")
                }
                OutlinedButton(
                    onClick = { latestUpdate(latestState.copy(flipVertical = !latestState.flipVertical), true) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Flip V")
                }
                IconButton(
                    onClick = {
                        val nextLock = !latestState.lockAspectRatio
                        latestUpdate(
                            latestState.copy(
                                lockAspectRatio = nextLock,
                                aspectPreset = if (!nextLock) CropAspectPreset.FREE else latestState.aspectPreset
                            ),
                            true
                        )
                    }
                ) {
                    Icon(
                        imageVector = if (editState.lockAspectRatio) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = if (editState.lockAspectRatio) "Unlock aspect ratio" else "Lock aspect ratio",
                        tint = if (editState.lockAspectRatio) MaterialTheme.colorScheme.primary else Color(0xFFB4B7C5)
                    )
                }
                TextButton(
                    onClick = {
                        latestUpdate(
                            latestState.copy(
                                aspectPreset = CropAspectPreset.ORIGINAL,
                                cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f,
                                rotationSteps90 = 0, flipHorizontal = false, flipVertical = false,
                                straightenDeg = 0f, perspectiveX = 0f, perspectiveY = 0f,
                                expandCropEnabled = false, lockAspectRatio = true, constrainCrop = true,
                                geometryDistortion = 0f, geometryAspect = 0f, geometryScale = 100f,
                                geometryOffsetX = 0f, geometryOffsetY = 0f,
                                resizeWidth = 0, resizeHeight = 0
                            ),
                            true
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Reset") }
            }

            // Curved/Tick Angle Dial (-45..+45)
            StraightenProtractorDial(
                angleDeg = editState.straightenDeg,
                onAngleChange = { deg -> latestUpdate(latestState.copy(straightenDeg = deg), false) },
                onInteractionFinished = latestFinish
            )

            // Expand switch + Original / Ratios dropdown / Instagram dropdown / TikTok / Free
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { latestUpdate(latestState.copy(expandCropEnabled = !latestState.expandCropEnabled), true) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (editState.expandCropEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else Color(0xFF171A23),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Switch(
                            checked = editState.expandCropEnabled,
                            onCheckedChange = { latestUpdate(latestState.copy(expandCropEnabled = it), true) }
                        )
                        Text("Expand", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }

                FilterChip(
                    selected = editState.aspectPreset == CropAspectPreset.ORIGINAL,
                    onClick = { selectCropPreset(CropAspectPreset.ORIGINAL) },
                    label = { Text("Original") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        selectedLabelColor = Color.White,
                        labelColor = Color(0xFFB4B7C5)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )

                Box {
                    val isRatiosGroup = editState.aspectPreset.group == CropPresetGroup.RATIOS
                    FilterChip(
                        selected = isRatiosGroup,
                        onClick = { showRatiosMenu = true },
                        label = { Text(if (isRatiosGroup) editState.aspectPreset.label else "Ratios") },
                        trailingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            labelColor = Color(0xFFB4B7C5)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    DropdownMenu(
                        expanded = showRatiosMenu,
                        onDismissRequest = { showRatiosMenu = false }
                    ) {
                        CropAspectPreset.entries.filter { it.group == CropPresetGroup.RATIOS }.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = preset.label,
                                        fontWeight = if (editState.aspectPreset == preset) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                onClick = {
                                    showRatiosMenu = false
                                    selectCropPreset(preset)
                                }
                            )
                        }
                    }
                }

                Box {
                    val isIgGroup = editState.aspectPreset.group == CropPresetGroup.INSTAGRAM
                    FilterChip(
                        selected = isIgGroup,
                        onClick = { showIgMenu = true },
                        label = { Text(if (isIgGroup) "IG ${editState.aspectPreset.label}" else "Instagram") },
                        trailingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            labelColor = Color(0xFFB4B7C5)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    DropdownMenu(
                        expanded = showIgMenu,
                        onDismissRequest = { showIgMenu = false }
                    ) {
                        CropAspectPreset.entries.filter { it.group == CropPresetGroup.INSTAGRAM }.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = preset.label,
                                        fontWeight = if (editState.aspectPreset == preset) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    showIgMenu = false
                                    selectCropPreset(preset)
                                }
                            )
                        }
                    }
                }

                FilterChip(
                    selected = editState.aspectPreset == CropAspectPreset.TIKTOK,
                    onClick = { selectCropPreset(CropAspectPreset.TIKTOK) },
                    label = { Text("TikTok") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        selectedLabelColor = Color.White,
                        labelColor = Color(0xFFB4B7C5)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )

                FilterChip(
                    selected = editState.aspectPreset == CropAspectPreset.FREE,
                    onClick = { selectCropPreset(CropAspectPreset.FREE) },
                    label = { Text("Free") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        selectedLabelColor = Color.White,
                        labelColor = Color(0xFFB4B7C5)
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        } else {
            // Geometry sub-tab: Auto / Level / Vertical / Full / Guided + Constrain Crop + Manual Transforms
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Auto", "Level", "Vertical", "Full", "Guided").forEach { mode ->
                    OutlinedButton(
                        onClick = { onApplyGeometryPreset(mode) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(mode)
                    }
                }
            }

            ProSwitchRow(
                label = "Constrain Crop",
                checked = editState.constrainCrop,
                onCheckedChange = { latestUpdate(latestState.copy(constrainCrop = it), true) }
            )

            Text(
                text = "Manual Transforms",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            StudioSliderRow("Distortion", editState.geometryDistortion, -100f..100f, onValueChange = { latestUpdate(latestState.copy(geometryDistortion = it), false) }, onValueChangeFinished = latestFinish)
            StudioSliderRow("Vertical", editState.perspectiveY, -45f..45f, formatValue = { "${it.roundToInt()}" }, onValueChange = { latestUpdate(latestState.copy(perspectiveY = it), false) }, onValueChangeFinished = latestFinish)
            StudioSliderRow("Horizontal", editState.perspectiveX, -45f..45f, formatValue = { "${it.roundToInt()}" }, onValueChange = { latestUpdate(latestState.copy(perspectiveX = it), false) }, onValueChangeFinished = latestFinish)
            StudioSliderRow("Rotate", editState.straightenDeg, -45f..45f, formatValue = ::formatDeg, onValueChange = { latestUpdate(latestState.copy(straightenDeg = it), false) }, onValueChangeFinished = latestFinish)
            StudioSliderRow("Aspect", editState.geometryAspect, -100f..100f, onValueChange = { latestUpdate(latestState.copy(geometryAspect = it), false) }, onValueChangeFinished = latestFinish)
            StudioSliderRow("Scale", editState.geometryScale, 50f..200f, defaultValue = 100f, formatValue = { "${it.roundToInt()}" }, onValueChange = { latestUpdate(latestState.copy(geometryScale = it), false) }, onValueChangeFinished = latestFinish)
            StudioSliderRow("X Offset", editState.geometryOffsetX, -100f..100f, onValueChange = { latestUpdate(latestState.copy(geometryOffsetX = it), false) }, onValueChangeFinished = latestFinish)
            StudioSliderRow("Y Offset", editState.geometryOffsetY, -100f..100f, onValueChange = { latestUpdate(latestState.copy(geometryOffsetY = it), false) }, onValueChangeFinished = latestFinish)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = widthText,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() }.take(4)
                        widthText = clean
                        latestUpdate(latestState.copy(resizeWidth = clean.toIntOrNull() ?: 0), false)
                    },
                    label = { Text("Width px") },
                    placeholder = { Text("Auto") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() }.take(4)
                        heightText = clean
                        latestUpdate(latestState.copy(resizeHeight = clean.toIntOrNull() ?: 0), false)
                    },
                    label = { Text("Height px") },
                    placeholder = { Text("Auto") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StraightenProtractorDial(
    angleDeg: Float,
    onAngleChange: (Float) -> Unit,
    onInteractionFinished: () -> Unit
) {
    val latestAngle by rememberUpdatedState(angleDeg)
    val latestOnChange by rememberUpdatedState(onAngleChange)
    val latestOnFinish by rememberUpdatedState(onInteractionFinished)
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF171A23))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = formatDeg(angleDeg),
            fontFamily = JetBrainsMonoFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (abs(angleDeg) > 0.05f) primaryColor else Color.White
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            latestOnChange(0f)
                            latestOnFinish()
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { latestOnFinish() },
                        onDragCancel = { latestOnFinish() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val deltaDeg = -(dragAmount.x / size.width.toFloat().coerceAtLeast(1f)) * 45f
                            val next = (latestAngle + deltaDeg).coerceIn(-45f, 45f)
                            latestOnChange(next)
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cx = size.width * 0.5f
                val stepPx = size.width / 32f
                val offsetPx = -(angleDeg / 2f) * stepPx
                for (i in -22..22) {
                    val x = cx + i * stepPx + offsetPx
                    if (x < 4f || x > size.width - 4f) continue
                    val distCenter = abs(x - cx) / (size.width * 0.5f)
                    val alpha = (1f - distCenter * 0.78f).coerceIn(0.15f, 1f)
                    val isMajor = i % 5 == 0
                    val tickH = if (isMajor) 18.dp.toPx() else 10.dp.toPx()
                    val yMid = size.height * 0.55f
                    drawLine(
                        color = (if (i == 0) primaryColor else Color.White).copy(alpha = alpha),
                        start = Offset(x, yMid - tickH * 0.5f),
                        end = Offset(x, yMid + tickH * 0.5f),
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                // Center fixed pointer
                drawLine(
                    color = primaryColor,
                    start = Offset(cx, 2.dp.toPx()),
                    end = Offset(cx, size.height - 2.dp.toPx()),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun computeBoundsForPreset(preset: CropAspectPreset, sourceAspect: Float): FloatArray {
    val targetRatio = when (preset) {
        CropAspectPreset.FREE, CropAspectPreset.ORIGINAL -> return floatArrayOf(0f, 0f, 1f, 1f)
        else -> preset.ratio ?: return floatArrayOf(0f, 0f, 1f, 1f)
    }
    val src = sourceAspect.coerceIn(0.2f, 5f)
    return if (targetRatio > src) {
        val hNorm = (src / targetRatio).coerceIn(0.15f, 1f)
        val top = (1f - hNorm) * 0.5f
        floatArrayOf(0f, top, 1f, top + hNorm)
    } else {
        val wNorm = (targetRatio / src).coerceIn(0.15f, 1f)
        val left = (1f - wNorm) * 0.5f
        floatArrayOf(left, 0f, left + wNorm, 1f)
    }
}
