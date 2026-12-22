package com.example.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.music.model.AudioEffectsSupport
import com.example.music.model.EQ_BAND_LABELS
import com.example.music.model.EQ_MAX_DB
import com.example.music.model.EQ_MIN_DB
import com.example.music.model.MusicEqPreset
import com.example.music.model.MusicEqualizerBandInfo
import com.example.music.model.MusicSettings
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun FazaMusicEqualizerScreen(
    settings: MusicSettings,
    bands: List<MusicEqualizerBandInfo>,
    support: AudioEffectsSupport,
    onBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (MusicEqPreset) -> Unit,
    onChangeBand: (index: Int, levelMb: Int) -> Unit,
    onChangeBassBoost: (strength: Int) -> Unit,
    onChangeVirtualizer: (strength: Int) -> Unit,
    onChangeBalance: (balance: Float) -> Unit,
    onChangePreamp: (db: Float) -> Unit,
    onReset: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Equalizer?") },
            text = { Text("Restores all 10 frequency bands, preset, Bass Boost, Virtualizer, Preamp, and Balance to default values.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onReset()
                    }
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    val minDb = EQ_MIN_DB.toFloat()
    val maxDb = EQ_MAX_DB.toFloat()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("music_equalizer_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar with Back, Title, Reset, and ON/OFF Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("eq_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Equalizer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (settings.eqEnabled) {
                            "Active • ${settings.eqPreset.label}"
                        } else {
                            "Disabled • Tap switch to enable"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (settings.eqEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.testTag("eq_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset Equalizer",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Switch(
                    checked = settings.eqEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("eq_enable_switch")
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Presets Card (12 selectable presets)
                EqCard(
                    title = "Presets",
                    trailing = settings.eqPreset.label,
                    icon = Icons.Rounded.Tune
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MusicEqPreset.entries.forEach { preset ->
                            val selected = settings.eqPreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPreset(preset) },
                                label = {
                                    Text(
                                        text = preset.label,
                                        maxLines = 1,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("eq_preset_${preset.storageKey}")
                            )
                        }
                    }
                }

                // 10-Band Vertical Sliders Card
                EqCard(
                    title = "10-Band Equalizer",
                    trailing = "-12 dB to +12 dB",
                    icon = Icons.Rounded.Equalizer
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left dB reference scale
                        Column(
                            modifier = Modifier
                                .height(228.dp)
                                .padding(top = 24.dp, bottom = 26.dp, end = 4.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                "+12",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "0",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "-12",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Horizontally scrollable 10 vertical sliders
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val displayBands = if (bands.size == 10) bands else {
                                List(10) { idx ->
                                    val db = if (settings.eqPreset == MusicEqPreset.CUSTOM) {
                                        settings.eqBandLevels.getOrElse(idx) { 0 } / 100
                                    } else {
                                        settings.eqPreset.dbValues.getOrElse(idx) { 0 }
                                    }
                                    MusicEqualizerBandInfo(idx, 0, db * 100, -1200, 1200)
                                }
                            }
                            displayBands.forEachIndexed { idx, band ->
                                val dbFloat = (band.levelMb / 100f).coerceIn(minDb, maxDb)
                                val dbInt = dbFloat.roundToInt()
                                val dbLabel = when {
                                    dbInt > 0 -> "+$dbInt"
                                    else -> "$dbInt"
                                }
                                val freqLabel = EQ_BAND_LABELS.getOrElse(idx) { "${band.centerFreqHz} Hz" }

                                VerticalEqBandColumn(
                                    freqLabel = freqLabel,
                                    dbLabel = "${dbLabel} dB",
                                    valueDb = dbFloat,
                                    minDb = minDb,
                                    maxDb = maxDb,
                                    enabled = settings.eqEnabled,
                                    testTag = "eq_band_slider_$idx",
                                    onValueChange = { newDb ->
                                        onChangeBand(idx, (newDb.roundToInt() * 100).coerceIn(-1200, 1200))
                                    }
                                )
                            }
                        }
                    }
                }

                // Audio Effects Card (Bass Boost, Virtualizer, Preamp, Balance)
                EqCard(
                    title = "Audio Effects",
                    trailing = if (settings.eqEnabled) "Live" else "Paused",
                    icon = Icons.Rounded.SurroundSound
                ) {
                    // Bass Boost
                    EffectSliderRow(
                        label = "Bass Boost",
                        valueText = "${(settings.eqBassBoostStrength / 10)}%",
                        value = settings.eqBassBoostStrength.toFloat(),
                        valueRange = 0f..1000f,
                        enabled = settings.eqEnabled && (support.bassBoostSupported || support.hardwareBandCount == 0),
                        badge = if (!support.bassBoostSupported && support.hardwareBandCount > 0) "Not supported" else null,
                        testTag = "eq_bass_boost_slider",
                        onValueChange = { onChangeBassBoost(it.roundToInt()) }
                    )

                    // Virtualizer / 3D Surround
                    EffectSliderRow(
                        label = "Virtualizer / 3D Surround",
                        valueText = "${(settings.eqVirtualizerStrength / 10)}%",
                        value = settings.eqVirtualizerStrength.toFloat(),
                        valueRange = 0f..1000f,
                        enabled = settings.eqEnabled && (support.virtualizerSupported || support.hardwareBandCount == 0),
                        badge = if (!support.virtualizerSupported && support.hardwareBandCount > 0) "Not supported" else null,
                        testTag = "eq_virtualizer_slider",
                        onValueChange = { onChangeVirtualizer(it.roundToInt()) }
                    )

                    // Preamp (-12 dB to +12 dB)
                    val preampInt = settings.eqPreampDb.roundToInt()
                    EffectSliderRow(
                        label = "Preamp",
                        valueText = if (preampInt > 0) "+${preampInt} dB" else "${preampInt} dB",
                        value = settings.eqPreampDb,
                        valueRange = -12f..12f,
                        enabled = settings.eqEnabled,
                        badge = null,
                        testTag = "eq_preamp_slider",
                        onValueChange = { onChangePreamp(it.roundToInt().toFloat()) }
                    )

                    // Balance (Left / Right)
                    val balancePct = (abs(settings.eqBalance) * 100f).roundToInt()
                    val balanceLabel = when {
                        settings.eqBalance < -0.02f -> "L $balancePct%"
                        settings.eqBalance > 0.02f -> "R $balancePct%"
                        else -> "Center"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Balance (Left / Right)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                onClick = { if (settings.eqEnabled) onChangeBalance(0f) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = balanceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (abs(settings.eqBalance) > 0.02f && settings.eqEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "L",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = settings.eqBalance,
                                onValueChange = { raw ->
                                    // Snap gently to center for easy exact centering
                                    val snapped = if (abs(raw) < 0.05f) 0f else raw
                                    onChangeBalance(snapped)
                                },
                                valueRange = -1f..1f,
                                enabled = settings.eqEnabled,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("eq_balance_slider")
                            )
                            Text(
                                "R",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Engine / Compatibility Info Footer
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (support.equalizerSupported) Icons.Rounded.GraphicEq else Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Text(
                            text = if (support.equalizerSupported) {
                                "Native Android Equalizer attached (${support.hardwareBandCount} hardware bands mapped from 10-band curve). Effects apply live to both Offline local files and Online Open Stream playback."
                            } else {
                                "Start playing any Offline or Online Open Stream song to attach the native audio engine. Stereo Balance and Preamp run directly inside ExoPlayer; hardware effects depend on device support."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun VerticalEqBandColumn(
    freqLabel: String,
    dbLabel: String,
    valueDb: Float,
    minDb: Float,
    maxDb: Float,
    enabled: Boolean,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryMuted = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
    val trackBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val tickColor = MaterialTheme.colorScheme.outlineVariant
    val thumbColor = if (enabled) primary else MaterialTheme.colorScheme.outline

    Column(
        modifier = Modifier
            .width(48.dp)
            .height(228.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = dbLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (valueDb.roundToInt() != 0 && enabled) FontWeight.Bold else FontWeight.Normal,
            color = if (valueDb.roundToInt() != 0 && enabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            textAlign = TextAlign.Center
        )

        Box(
            modifier = Modifier
                .width(48.dp)
                .weight(1f)
                .padding(vertical = 6.dp)
                .semantics {
                    contentDescription = "$freqLabel equalizer band"
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = valueDb,
                        range = minDb..maxDb
                    )
                }
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    fun updateFromY(y: Float) {
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val pad = 12.dp.toPx()
                        val usable = (h - pad * 2f).coerceAtLeast(1f)
                        val fraction = 1f - ((y - pad) / usable).coerceIn(0f, 1f)
                        onValueChange(minDb + fraction * (maxDb - minDb))
                    }
                    detectTapGestures { offset -> updateFromY(offset.y) }
                }
                .pointerInput(enabled, minDb, maxDb) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val pad = 12.dp.toPx()
                        val usable = (h - pad * 2f).coerceAtLeast(1f)
                        val fraction = 1f - ((change.position.y - pad) / usable).coerceIn(0f, 1f)
                        onValueChange(minDb + fraction * (maxDb - minDb))
                    }
                }
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 12.dp.toPx()
                val usableHeight = (size.height - pad * 2f).coerceAtLeast(1f)
                val centerX = size.width / 2f
                val zeroY = pad + usableHeight * 0.5f
                val trackWidth = 6.dp.toPx()

                val fraction = ((valueDb - minDb) / (maxDb - minDb)).coerceIn(0f, 1f)
                val thumbY = pad + (1f - fraction) * usableHeight

                // Subtle center 0 dB tick mark
                drawLine(
                    color = tickColor,
                    start = Offset(centerX - 11.dp.toPx(), zeroY),
                    end = Offset(centerX + 11.dp.toPx(), zeroY),
                    strokeWidth = 1.5.dp.toPx()
                )

                // Background rail
                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(centerX - trackWidth / 2f, pad),
                    size = Size(trackWidth, usableHeight),
                    cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
                )

                // Active bipolar fill from 0 dB to current thumb position
                val fillTop = minOf(zeroY, thumbY)
                val fillHeight = abs(thumbY - zeroY)
                if (fillHeight > 1f) {
                    drawRoundRect(
                        color = if (enabled) primary else primaryMuted,
                        topLeft = Offset(centerX - trackWidth / 2f, fillTop),
                        size = Size(trackWidth, fillHeight),
                        cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
                    )
                }

                // Thumb halo & knob
                drawCircle(
                    color = (if (enabled) primary else tickColor).copy(alpha = 0.18f),
                    radius = 12.dp.toPx(),
                    center = Offset(centerX, thumbY)
                )
                drawCircle(
                    color = thumbColor,
                    radius = 7.dp.toPx(),
                    center = Offset(centerX, thumbY)
                )
            }
        }

        Text(
            text = freqLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EffectSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    badge: String?,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (badge != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun EqCard(
    title: String,
    trailing: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}
