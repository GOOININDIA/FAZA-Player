package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class GstCalculationMode {
    EXCLUSIVE,
    INCLUSIVE
}

private data class GstCalculationResult(
    val baseAmount: Double,
    val gstAmount: Double,
    val totalAmount: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val ratePercent: Double,
    val baseShare: Float
)

private fun calculateGst(
    inputAmount: Double,
    gstRatePercent: Double,
    mode: GstCalculationMode
): GstCalculationResult {
    val safeAmount = inputAmount.coerceAtLeast(0.0)
    val safeRate = gstRatePercent.coerceIn(0.0, 100.0)

    if (safeAmount <= 0.0) {
        return GstCalculationResult(
            baseAmount = 0.0,
            gstAmount = 0.0,
            totalAmount = 0.0,
            cgstAmount = 0.0,
            sgstAmount = 0.0,
            igstAmount = 0.0,
            ratePercent = safeRate,
            baseShare = 1f
        )
    }

    val baseAmount: Double
    val gstAmount: Double
    val totalAmount: Double

    when (mode) {
        GstCalculationMode.EXCLUSIVE -> {
            baseAmount = safeAmount
            gstAmount = safeAmount * (safeRate / 100.0)
            totalAmount = baseAmount + gstAmount
        }

        GstCalculationMode.INCLUSIVE -> {
            totalAmount = safeAmount
            baseAmount = safeAmount * 100.0 / (100.0 + safeRate)
            gstAmount = (totalAmount - baseAmount).coerceAtLeast(0.0)
        }
    }

    val halfGst = gstAmount / 2.0
    val baseShare = if (totalAmount > 0.0) {
        (baseAmount / totalAmount).toFloat().coerceIn(0f, 1f)
    } else {
        1f
    }

    return GstCalculationResult(
        baseAmount = baseAmount,
        gstAmount = gstAmount,
        totalAmount = totalAmount,
        cgstAmount = halfGst,
        sgstAmount = halfGst,
        igstAmount = gstAmount,
        ratePercent = safeRate,
        baseShare = baseShare
    )
}

private fun formatGstCurrency(symbol: String, amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 2
    }
    return "$symbol${formatter.format(amount)}"
}

private fun formatGstRate(rate: Double): String {
    val rounded = rate.roundToInt().toDouble()
    return if (abs(rate - rounded) < 0.005) {
        "${rate.roundToInt()}%"
    } else {
        String.format(Locale.US, "%.2f%%", rate)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GstCalculatorView(
    modifier: Modifier = Modifier
) {
    val currencySymbols = remember { listOf("₹", "৳", "$", "€") }
    val presetSlabs = remember { listOf(3.0, 5.0, 12.0, 18.0, 28.0) }

    var currency by remember { mutableStateOf("₹") }
    var mode by remember { mutableStateOf(GstCalculationMode.EXCLUSIVE) }
    var amountText by remember { mutableStateOf("1000") }
    var gstRateText by remember { mutableStateOf("18") }
    var isIntraState by remember { mutableStateOf(true) }
    var copiedRecently by remember { mutableStateOf(false) }

    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(copiedRecently) {
        if (copiedRecently) {
            delay(1800)
            copiedRecently = false
        }
    }

    val amountValue = amountText.toDoubleOrNull()?.coerceIn(0.0, 1_000_000_000.0) ?: 0.0
    val rateValue = gstRateText.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 0.0

    val result = remember(amountValue, rateValue, mode) {
        calculateGst(
            inputAmount = amountValue,
            gstRatePercent = rateValue,
            mode = mode
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val taxColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val modeLabel = if (mode == GstCalculationMode.EXCLUSIVE) {
        stringResource(R.string.gst_mode_exclusive)
    } else {
        stringResource(R.string.gst_mode_inclusive)
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val shouldStack = metrics.isNarrowPhone || metrics.isLargeFont

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hero Summary & Donut Breakdown Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gst_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (mode == GstCalculationMode.EXCLUSIVE) {
                                stringResource(R.string.gst_total_payable)
                            } else {
                                stringResource(R.string.gst_net_base_price)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .padding(end = 8.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = primaryColor.copy(alpha = 0.14f),
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = if (mode == GstCalculationMode.EXCLUSIVE) result.totalAmount else result.baseAmount,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "gst_hero_value"
                    ) { heroAmount ->
                        Text(
                            text = formatGstCurrency(currency, heroAmount),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                            modifier = Modifier.testTag("gst_hero_amount_text")
                        )
                    }

                    val gstDonutRing: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier.size(104.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 14.dp.toPx()
                                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                                val baseSweep = (result.baseShare * 360f).coerceIn(0f, 360f)
                                val gstSweep = (360f - baseSweep).coerceAtLeast(0f)
                                if (baseSweep > 0f) {
                                    drawArc(
                                        color = primaryColor,
                                        startAngle = -90f,
                                        sweepAngle = baseSweep,
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                                if (gstSweep > 0f) {
                                    drawArc(
                                        color = taxColor,
                                        startAngle = -90f + baseSweep,
                                        sweepAngle = gstSweep,
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formatGstRate(result.ratePercent),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "GST",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val gstLegendColumn: @Composable (Modifier) -> Unit = { colMod ->
                        Column(
                            modifier = colMod,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GstLegendRow(
                                dotColor = primaryColor,
                                label = stringResource(R.string.gst_base_amount),
                                value = formatGstCurrency(currency, result.baseAmount),
                                testTag = "gst_base_amount_text"
                            )
                            GstLegendRow(
                                dotColor = taxColor,
                                label = "${stringResource(R.string.gst_tax_amount)} (${formatGstRate(result.ratePercent)})",
                                value = formatGstCurrency(currency, result.gstAmount),
                                testTag = "gst_tax_amount_text"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.gst_gross_total),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formatGstCurrency(currency, result.totalAmount),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("gst_gross_total_text")
                                )
                            }
                        }
                    }

                    if (shouldStack) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            gstDonutRing()
                            gstLegendColumn(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            gstDonutRing()
                            gstLegendColumn(Modifier.weight(1f))
                        }
                    }

                    // CGST/SGST vs IGST Tax Split Strip
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = isIntraState,
                                    onClick = { isIntraState = true },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.gst_intra_state),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .testTag("gst_split_intra")
                                )
                                FilterChip(
                                    selected = !isIntraState,
                                    onClick = { isIntraState = false },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.gst_inter_state),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .testTag("gst_split_inter")
                                )
                            }

                            if (isIntraState) {
                                val halfRate = formatGstRate(result.ratePercent / 2.0)
                                AdaptiveSplitOrStack(
                                    shouldStack = shouldStack,
                                    spacing = 10.dp,
                                    first = { pillMod ->
                                        GstSplitMetricPill(
                                            label = "CGST ($halfRate)",
                                            value = formatGstCurrency(currency, result.cgstAmount),
                                            modifier = pillMod.testTag("gst_cgst_value")
                                        )
                                    },
                                    second = { pillMod ->
                                        GstSplitMetricPill(
                                            label = "SGST ($halfRate)",
                                            value = formatGstCurrency(currency, result.sgstAmount),
                                            modifier = pillMod.testTag("gst_sgst_value")
                                        )
                                    }
                                )
                            } else {
                                GstSplitMetricPill(
                                    label = "IGST (${formatGstRate(result.ratePercent)})",
                                    value = formatGstCurrency(currency, result.igstAmount),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("gst_igst_value")
                                )
                            }
                        }
                    }
                }
            }

        // 2. Mode & Inputs Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Optional GST Exclusive / GST Inclusive Mode Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.gst_mode_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Text(
                                text = stringResource(R.string.gst_mode_optional_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    AdaptiveSplitOrStack(
                        shouldStack = shouldStack,
                        spacing = 10.dp,
                        first = { cardMod ->
                            GstModeOptionCard(
                                title = stringResource(R.string.gst_mode_exclusive),
                                subtitle = "+ Add GST",
                                selected = mode == GstCalculationMode.EXCLUSIVE,
                                onClick = { mode = GstCalculationMode.EXCLUSIVE },
                                modifier = cardMod.testTag("gst_mode_exclusive_button")
                            )
                        },
                        second = { cardMod ->
                            GstModeOptionCard(
                                title = stringResource(R.string.gst_mode_inclusive),
                                subtitle = "Extract GST",
                                selected = mode == GstCalculationMode.INCLUSIVE,
                                onClick = { mode = GstCalculationMode.INCLUSIVE },
                                modifier = cardMod.testTag("gst_mode_inclusive_button")
                            )
                        }
                    )

                    Text(
                        text = if (mode == GstCalculationMode.EXCLUSIVE) {
                            stringResource(R.string.gst_mode_exclusive_hint)
                        } else {
                            stringResource(R.string.gst_mode_inclusive_hint)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Currency Selector Chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Currency",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .padding(end = 4.dp)
                    )
                    currencySymbols.forEach { sym ->
                        FilterChip(
                            selected = currency == sym,
                            onClick = { currency = sym },
                            label = {
                                Text(
                                    text = sym,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .testTag("gst_currency_$sym")
                        )
                    }
                }

                // Amount Input
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 12) {
                            amountText = cleaned
                        }
                    },
                    label = {
                        Text(
                            text = if (mode == GstCalculationMode.EXCLUSIVE) {
                                "Base Amount ($currency)"
                            } else {
                                "Total Amount incl. GST ($currency)"
                            }
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gst_amount_input")
                )

                // GST Slab Preset Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.gst_slab_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presetSlabs.forEach { slab ->
                            val isSelected = abs(rateValue - slab) < 0.01
                            FilterChip(
                                selected = isSelected,
                                onClick = { gstRateText = slab.roundToInt().toString() },
                                label = {
                                    Text(
                                        text = "${slab.roundToInt()}%",
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .testTag("gst_slab_${slab.roundToInt()}")
                            )
                        }
                    }
                }

                // Custom GST Rate Input & Slider
                OutlinedTextField(
                    value = gstRateText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 5) {
                            gstRateText = cleaned
                        }
                    },
                    label = {
                        Text(text = stringResource(R.string.gst_custom_rate_label))
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gst_rate_input")
                )
                FazaSlider(
                    value = rateValue.toFloat().coerceIn(0f, 40f),
                    onValueChange = { raw ->
                        val snapped = (raw * 2f).roundToInt() / 2f
                        gstRateText = if (snapped % 1f == 0f) {
                            snapped.roundToInt().toString()
                        } else {
                            String.format(Locale.US, "%.1f", snapped)
                        }
                    },
                    valueRange = 0f..40f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gst_rate_slider")
                )

                // Copy & Reset Actions
                AdaptiveSplitOrStack(
                    shouldStack = shouldStack,
                    spacing = 10.dp,
                    first = { btnMod ->
                        FilledTonalButton(
                            onClick = {
                                val splitLine = if (isIntraState) {
                                    val half = formatGstRate(result.ratePercent / 2.0)
                                    "CGST ($half): ${formatGstCurrency(currency, result.cgstAmount)} | SGST ($half): ${formatGstCurrency(currency, result.sgstAmount)}"
                                } else {
                                    "IGST (${formatGstRate(result.ratePercent)}): ${formatGstCurrency(currency, result.igstAmount)}"
                                }
                                val summary = buildString {
                                    appendLine("GST Calculation ($modeLabel • ${formatGstRate(result.ratePercent)})")
                                    appendLine("Base Amount: ${formatGstCurrency(currency, result.baseAmount)}")
                                    appendLine("Total GST: ${formatGstCurrency(currency, result.gstAmount)}")
                                    appendLine(splitLine)
                                    append("Gross Total: ${formatGstCurrency(currency, result.totalAmount)}")
                                }
                                clipboardManager.setText(AnnotatedString(summary))
                                copiedRecently = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = btnMod
                                .heightIn(min = 48.dp)
                                .testTag("gst_copy_button")
                        ) {
                            Icon(
                                imageVector = if (copiedRecently) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (copiedRecently) {
                                    stringResource(R.string.gst_copied)
                                } else {
                                    stringResource(R.string.gst_copy_summary)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    second = { btnMod ->
                        OutlinedButton(
                            onClick = {
                                mode = GstCalculationMode.EXCLUSIVE
                                amountText = "1000"
                                gstRateText = "18"
                                isIntraState = true
                                copiedRecently = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = btnMod
                                .heightIn(min = 48.dp)
                                .testTag("gst_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.gst_reset_defaults),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun GstModeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
    val titleColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun GstLegendRow(
    dotColor: Color,
    label: String,
    value: String,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun GstSplitMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
