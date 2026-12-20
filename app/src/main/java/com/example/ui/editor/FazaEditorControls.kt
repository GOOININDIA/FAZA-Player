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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.editor.ColorWheelsState
import com.example.editor.CurveNodes
import com.example.editor.HslBandAdjustment
import com.example.editor.HslColorBand
import com.example.editor.ToneCurveChannel
import com.example.editor.ToneCurvesState
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun StudioSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    defaultValue: Float = 0f,
    formatValue: (Float) -> String = { v ->
        val r = v.roundToInt()
        when {
            r > 0 -> "+$r"
            else -> "$r"
        }
    },
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {},
    onReset: () -> Unit = {
        onValueChange(defaultValue)
        onValueChangeFinished()
    }
) {
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    val latestOnReset by rememberUpdatedState(onReset)

    val clampedProp = value.coerceIn(valueRange.start, valueRange.endInclusive)
    var isDragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(clampedProp) }
    var showNumericDialog by remember { mutableStateOf(false) }

    LaunchedEffect(clampedProp, isDragging) {
        if (!isDragging) {
            dragValue = clampedProp
        }
    }

    val displayValue = (if (isDragging) dragValue else clampedProp)
        .coerceIn(valueRange.start, valueRange.endInclusive)
    val isModified = abs(displayValue - defaultValue) > 0.01f
    val span = abs(valueRange.endInclusive - valueRange.start)
    val isFractional = span <= 10f

    if (showNumericDialog) {
        val initialText = remember(showNumericDialog) {
            if (isFractional) {
                val clean = if (abs(displayValue) < 0.005f) 0f else displayValue
                String.format(Locale.US, "%.2f", clean)
            } else {
                displayValue.roundToInt().toString()
            }
        }
        var inputText by remember(showNumericDialog) { mutableStateOf(initialText) }
        val step = if (isFractional) 0.1f else 1f

        fun commitNumericText(raw: String) {
            val parsed = raw.trim().replace(',', '.').toFloatOrNull()
            if (parsed != null && parsed.isFinite()) {
                val coerced = parsed.coerceIn(valueRange.start, valueRange.endInclusive)
                isDragging = false
                dragValue = coerced
                latestOnValueChange(coerced)
                latestOnValueChangeFinished()
            }
            showNumericDialog = false
        }

        AlertDialog(
            onDismissRequest = { showNumericDialog = false },
            title = { Text(label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val minStr = if (isFractional) String.format(Locale.US, "%.2f", valueRange.start) else valueRange.start.roundToInt().toString()
                    val maxStr = if (isFractional) String.format(Locale.US, "%.2f", valueRange.endInclusive) else valueRange.endInclusive.roundToInt().toString()
                    Text(
                        text = "Enter value ($minStr to $maxStr)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cur = inputText.trim().replace(',', '.').toFloatOrNull() ?: displayValue
                                val next = (cur - step).coerceIn(valueRange.start, valueRange.endInclusive)
                                inputText = if (isFractional) String.format(Locale.US, "%.2f", next) else next.roundToInt().toString()
                                dragValue = next
                                latestOnValueChange(next)
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("-") }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { raw ->
                                val filtered = buildString {
                                    raw.forEachIndexed { idx, ch ->
                                        when {
                                            ch.isDigit() -> append(ch)
                                            ch == '-' && idx == 0 && valueRange.start < 0f -> append(ch)
                                            (ch == '.' || ch == ',') && isFractional && !contains('.') -> append('.')
                                        }
                                    }
                                }
                                inputText = filtered
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (isFractional) KeyboardType.Decimal else KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { commitNumericText(inputText) }
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedButton(
                            onClick = {
                                val cur = inputText.trim().replace(',', '.').toFloatOrNull() ?: displayValue
                                val next = (cur + step).coerceIn(valueRange.start, valueRange.endInclusive)
                                inputText = if (isFractional) String.format(Locale.US, "%.2f", next) else next.roundToInt().toString()
                                dragValue = next
                                latestOnValueChange(next)
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("+") }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { commitNumericText(inputText) }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            isDragging = false
                            dragValue = defaultValue
                            latestOnReset()
                            showNumericDialog = false
                        }
                    ) { Text("Reset") }
                    TextButton(onClick = { showNumericDialog = false }) { Text("Cancel") }
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (isModified) Color.White else Color(0xFFB4B7C5),
                fontWeight = if (isModified) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { showNumericDialog = true },
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isModified) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                        } else {
                            Color(0xFF1F222C)
                        }
                    ) {
                        Text(
                            text = formatValue(displayValue),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            color = if (isModified) MaterialTheme.colorScheme.primary else Color(0xFF9EA3B5),
                            modifier = Modifier
                                .widthIn(min = 50.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (isModified) {
                    IconButton(
                        onClick = {
                            isDragging = false
                            dragValue = defaultValue
                            latestOnReset()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset $label",
                            tint = Color(0xFFB4B7C5),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        FazaSlider(
            value = displayValue,
            onValueChange = { next ->
                val coerced = next.coerceIn(valueRange.start, valueRange.endInclusive)
                isDragging = true
                dragValue = coerced
                latestOnValueChange(coerced)
            },
            onValueChangeFinished = {
                isDragging = false
                latestOnValueChangeFinished()
            },
            valueRange = valueRange,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = Color(0xFF2D313F),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun InteractiveToneCurveCard(
    curves: ToneCurvesState,
    onCurvesChange: (ToneCurvesState) -> Unit,
    onInteractionFinished: () -> Unit = {}
) {
    var activeChannel by remember { mutableStateOf(ToneCurveChannel.MASTER) }
    val latestCurves by rememberUpdatedState(curves)
    val latestChannel by rememberUpdatedState(activeChannel)
    val latestOnCurvesChange by rememberUpdatedState(onCurvesChange)
    val latestOnInteractionFinished by rememberUpdatedState(onInteractionFinished)

    val activeNodes = curves.forChannel(activeChannel)
    val curveColor = when (activeChannel) {
        ToneCurveChannel.MASTER -> Color.White
        ToneCurveChannel.RED -> Color(0xFFEF4444)
        ToneCurveChannel.GREEN -> Color(0xFF22C55E)
        ToneCurveChannel.BLUE -> Color(0xFF3B82F6)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                ToneCurveChannel.entries.forEach { ch ->
                    FilterChip(
                        selected = activeChannel == ch,
                        onClick = { activeChannel = ch },
                        label = { Text(ch.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            labelColor = Color(0xFFB4B7C5)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            IconButton(
                onClick = {
                    latestOnCurvesChange(latestCurves.updateChannel(latestChannel, CurveNodes()))
                    latestOnInteractionFinished()
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Reset ${activeChannel.label} curve",
                    tint = Color(0xFFB4B7C5)
                )
            }
        }

        // Interactive 5-node curve canvas (uses pointerInput(Unit) + rememberUpdatedState so drags never cancel)
        var draggingNodeIdx by remember { mutableIntStateOf(-1) }
        val nodeYs = activeNodes.asList()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1016))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            latestOnCurvesChange(latestCurves.updateChannel(latestChannel, CurveNodes()))
                            latestOnInteractionFinished()
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val xs = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
                            val targetX = (offset.x / w).coerceIn(0f, 1f)
                            draggingNodeIdx = xs.indices.minByOrNull { abs(xs[it] - targetX) } ?: 2
                        },
                        onDragEnd = {
                            draggingNodeIdx = -1
                            latestOnInteractionFinished()
                        },
                        onDragCancel = {
                            draggingNodeIdx = -1
                            latestOnInteractionFinished()
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val idx = draggingNodeIdx
                            if (idx in 0..4) {
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val yVal = ((1f - (change.position.y / h)) * 255f).coerceIn(0f, 255f)
                                val curCurves = latestCurves
                                val ch = latestChannel
                                val updatedNodes = curCurves.forChannel(ch).withNode(idx, yVal)
                                latestOnCurvesChange(curCurves.updateChannel(ch, updatedNodes))
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.matchParentSize().padding(14.dp)) {
                val w = size.width
                val h = size.height
                val gridPaintColor = Color.White.copy(alpha = 0.12f)
                for (step in 1..3) {
                    val x = w * (step / 4f)
                    val y = h * (step / 4f)
                    drawLine(gridPaintColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                    drawLine(gridPaintColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(0f, h),
                    end = Offset(w, 0f),
                    strokeWidth = 1.2.dp.toPx()
                )

                val xs = listOf(0f, 0.25f * w, 0.5f * w, 0.75f * w, w)
                val ys = nodeYs.map { h - (it / 255f) * h }

                val path = Path().apply {
                    moveTo(xs[0], ys[0])
                    for (i in 0 until 4) {
                        val midX = (xs[i] + xs[i + 1]) * 0.5f
                        cubicTo(midX, ys[i], midX, ys[i + 1], xs[i + 1], ys[i + 1])
                    }
                }
                drawPath(
                    path = path,
                    color = curveColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                for (i in 0..4) {
                    val pt = Offset(xs[i], ys[i])
                    drawCircle(color = Color(0xFF0E1016), radius = 7.dp.toPx(), center = pt)
                    drawCircle(color = curveColor, radius = 5.dp.toPx(), center = pt)
                }
            }
        }

        val labels = listOf("Blacks", "Shadows", "Midtones", "Lights", "Whites")
        labels.forEachIndexed { idx, label ->
            StudioSliderRow(
                label = label,
                value = nodeYs[idx],
                valueRange = 0f..255f,
                defaultValue = idx * 64f - (if (idx == 4) 1f else 0f),
                formatValue = { "${it.roundToInt()}" },
                onValueChange = { v ->
                    val curCurves = latestCurves
                    val ch = latestChannel
                    latestOnCurvesChange(curCurves.updateChannel(ch, curCurves.forChannel(ch).withNode(idx, v)))
                },
                onValueChangeFinished = latestOnInteractionFinished
            )
        }
    }
}

@Composable
fun HslColorMixerPanel(
    hslBands: Map<HslColorBand, HslBandAdjustment>,
    selectedBand: HslColorBand = HslColorBand.RED,
    onSelectBand: (HslColorBand) -> Unit = {},
    isTargetedPickerActive: Boolean = false,
    onToggleTargetedPicker: () -> Unit = {},
    onUpdateBand: (HslColorBand, HslBandAdjustment) -> Unit,
    onInteractionFinished: () -> Unit = {}
) {
    val latestBands by rememberUpdatedState(hslBands)
    val latestSelectedBand by rememberUpdatedState(selectedBand)
    val latestOnUpdateBand by rememberUpdatedState(onUpdateBand)
    val latestOnInteractionFinished by rememberUpdatedState(onInteractionFinished)

    val adj = hslBands[selectedBand] ?: HslBandAdjustment()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onToggleTargetedPicker,
                shape = RoundedCornerShape(999.dp),
                color = if (isTargetedPickerActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f) else Color(0xFF1C1F2B),
                border = BorderStroke(
                    1.dp,
                    if (isTargetedPickerActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f)
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isTargetedPickerActive) "Tap Photo" else "Pick",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HslColorBand.entries.forEach { band ->
                    val active = selectedBand == band
                    val hasEdit = !(hslBands[band]?.isZero() ?: true)
                    Surface(
                        onClick = { onSelectBand(band) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) Color(0xFF282C3A) else Color(0xFF171922),
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) Color(band.previewColorArgb) else Color.White.copy(alpha = 0.1f)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(band.previewColorArgb))
                            )
                            Text(
                                text = if (hasEdit) "${band.label} •" else band.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        StudioSliderRow(
            label = "${selectedBand.label} Hue",
            value = adj.hue,
            valueRange = -100f..100f,
            onValueChange = { v ->
                val b = latestSelectedBand
                val cur = latestBands[b] ?: HslBandAdjustment()
                latestOnUpdateBand(b, cur.copy(hue = v))
            },
            onValueChangeFinished = latestOnInteractionFinished
        )
        StudioSliderRow(
            label = "${selectedBand.label} Saturation",
            value = adj.saturation,
            valueRange = -100f..100f,
            onValueChange = { v ->
                val b = latestSelectedBand
                val cur = latestBands[b] ?: HslBandAdjustment()
                latestOnUpdateBand(b, cur.copy(saturation = v))
            },
            onValueChangeFinished = latestOnInteractionFinished
        )
        StudioSliderRow(
            label = "${selectedBand.label} Luminance",
            value = adj.luminance,
            valueRange = -100f..100f,
            onValueChange = { v ->
                val b = latestSelectedBand
                val cur = latestBands[b] ?: HslBandAdjustment()
                latestOnUpdateBand(b, cur.copy(luminance = v))
            },
            onValueChangeFinished = latestOnInteractionFinished
        )
    }
}

@Composable
fun ColorWheelsPanel(
    wheels: ColorWheelsState,
    onUpdateWheels: (ColorWheelsState) -> Unit,
    onInteractionFinished: () -> Unit = {}
) {
    var activeZone by remember { mutableIntStateOf(0) } // 0=Shadows, 1=Midtones, 2=Highlights
    val latestWheels by rememberUpdatedState(wheels)
    val latestZone by rememberUpdatedState(activeZone)
    val latestOnUpdateWheels by rememberUpdatedState(onUpdateWheels)
    val latestOnInteractionFinished by rememberUpdatedState(onInteractionFinished)

    val zoneTitle = when (activeZone) {
        0 -> "Shadows Wheel"
        1 -> "Midtones Wheel"
        else -> "Highlights Wheel"
    }
    val curHue = when (activeZone) {
        0 -> wheels.shadowsHue
        1 -> wheels.midtonesHue
        else -> wheels.highlightsHue
    }
    val curSat = when (activeZone) {
        0 -> wheels.shadowsSat
        1 -> wheels.midtonesSat
        else -> wheels.highlightsSat
    }
    val curLum = when (activeZone) {
        0 -> wheels.shadowsLum
        1 -> wheels.midtonesLum
        else -> wheels.highlightsLum
    }

    fun updateZone(hue: Float? = null, sat: Float? = null, lum: Float? = null) {
        val w = latestWheels
        val z = latestZone
        val next = when (z) {
            0 -> w.copy(
                shadowsHue = hue ?: w.shadowsHue,
                shadowsSat = sat ?: w.shadowsSat,
                shadowsLum = lum ?: w.shadowsLum
            )
            1 -> w.copy(
                midtonesHue = hue ?: w.midtonesHue,
                midtonesSat = sat ?: w.midtonesSat,
                midtonesLum = lum ?: w.midtonesLum
            )
            else -> w.copy(
                highlightsHue = hue ?: w.highlightsHue,
                highlightsSat = sat ?: w.highlightsSat,
                highlightsLum = lum ?: w.highlightsLum
            )
        }
        latestOnUpdateWheels(next)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf("Shadows", "Midtones", "Highlights").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeZone == idx,
                        onClick = { activeZone = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White,
                            labelColor = Color(0xFFB4B7C5)
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            IconButton(
                onClick = {
                    latestOnUpdateWheels(ColorWheelsState())
                    latestOnInteractionFinished()
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Reset Color Wheels",
                    tint = Color(0xFFB4B7C5)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Interactive circular hue + saturation color wheel (pointerInput(Unit) prevents drag abort)
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .clip(CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { pos ->
                                val r = size.width * 0.5f
                                val dx = pos.x - r
                                val dy = pos.y - r
                                val angle = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 360f) % 360f)
                                val distNorm = (hypot(dx, dy) / r.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                updateZone(hue = angle, sat = distNorm * 100f)
                            },
                            onDragEnd = { latestOnInteractionFinished() },
                            onDragCancel = { latestOnInteractionFinished() },
                            onDrag = { change, _ ->
                                change.consume()
                                val r = size.width * 0.5f
                                val dx = change.position.x - r
                                val dy = change.position.y - r
                                val angle = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 360f) % 360f)
                                val distNorm = (hypot(dx, dy) / r.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                updateZone(hue = angle, sat = distNorm * 100f)
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                updateZone(sat = 0f, lum = 0f)
                                latestOnInteractionFinished()
                            },
                            onTap = { pos ->
                                val r = size.width * 0.5f
                                val dx = pos.x - r
                                val dy = pos.y - r
                                val angle = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 360f) % 360f)
                                val distNorm = (hypot(dx, dy) / r.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                updateZone(hue = angle, sat = distNorm * 100f)
                                latestOnInteractionFinished()
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val sweepColors = listOf(
                        Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                    )
                    drawCircle(brush = Brush.sweepGradient(sweepColors))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF1A1C24), Color.Transparent)
                        )
                    )
                    val radius = size.minDimension * 0.5f
                    val angleRad = curHue * (PI / 180.0)
                    val dist = (curSat / 100f) * (radius - 8.dp.toPx())
                    val cx = center.x + (cos(angleRad) * dist).toFloat()
                    val cy = center.y + (sin(angleRad) * dist).toFloat()
                    drawCircle(Color.White, radius = 7.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(Color.Black, radius = 4.dp.toPx(), center = Offset(cx, cy))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = zoneTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                StudioSliderRow(
                    label = "Tint Intensity",
                    value = curSat,
                    valueRange = 0f..100f,
                    onValueChange = { updateZone(sat = it) },
                    onValueChangeFinished = latestOnInteractionFinished
                )
                StudioSliderRow(
                    label = "Luminance",
                    value = curLum,
                    valueRange = -100f..100f,
                    onValueChange = { updateZone(lum = it) },
                    onValueChangeFinished = latestOnInteractionFinished
                )
            }
        }

        StudioSliderRow(
            label = "Split Toning Balance",
            value = wheels.splitBalance,
            valueRange = -100f..100f,
            onValueChange = { latestOnUpdateWheels(latestWheels.copy(splitBalance = it)) },
            onValueChangeFinished = latestOnInteractionFinished
        )
    }
}
