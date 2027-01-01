package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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
    val palette = rememberEmiPalette()
    val currencyOptions = remember {
        listOf(
            "₹" to R.string.emi_currency_inr,
            "৳" to R.string.emi_currency_bdt,
            "$" to R.string.emi_currency_usd,
            "€" to R.string.emi_currency_eur
        )
    }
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

    val sliderTrackInactive = if (palette.isDark) {
        palette.divider
    } else {
        palette.interestLavender.copy(alpha = 0.55f)
    }

    val modeLabel = if (mode == GstCalculationMode.EXCLUSIVE) {
        stringResource(R.string.gst_mode_exclusive)
    } else {
        stringResource(R.string.gst_mode_inclusive)
    }
    val heroCaptionTop = if (mode == GstCalculationMode.EXCLUSIVE) {
        stringResource(R.string.gst_total_payable)
    } else {
        stringResource(R.string.gst_net_base_price)
    }
    val heroAmount = if (mode == GstCalculationMode.EXCLUSIVE) result.totalAmount else result.baseAmount

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val shouldStack = metrics.isNarrowPhone || metrics.isLargeFont

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Overlapping Glowing Circular Donut Hero + Breakdown Card (Matched to EMI Calculator)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gst_summary_card")
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.card,
                    border = if (palette.isDark) {
                        BorderStroke(1.dp, palette.divider)
                    } else {
                        BorderStroke(1.dp, palette.divider.copy(alpha = 0.5f))
                    },
                    shadowElevation = if (palette.isDark) 0.dp else 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 82.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = 112.dp,
                                start = 20.dp,
                                end = 20.dp,
                                bottom = 18.dp
                            )
                    ) {
                        EmiSummaryLegendRow(
                            dotColor = palette.primaryBlue,
                            label = stringResource(R.string.gst_base_amount),
                            value = formatGstCurrency(currency, result.baseAmount),
                            emphasized = false,
                            palette = palette,
                            valueTestTag = "gst_base_amount_text"
                        )
                        HorizontalDivider(color = palette.divider)
                        EmiSummaryLegendRow(
                            dotColor = palette.interestLavender,
                            label = "${stringResource(R.string.gst_tax_amount)} (${formatGstRate(result.ratePercent)})",
                            value = formatGstCurrency(currency, result.gstAmount),
                            emphasized = false,
                            palette = palette,
                            valueTestTag = "gst_tax_amount_text"
                        )
                        HorizontalDivider(color = palette.divider)
                        EmiSummaryLegendRow(
                            dotColor = palette.inkPrimary,
                            label = stringResource(R.string.gst_gross_total),
                            value = formatGstCurrency(currency, result.totalAmount),
                            emphasized = true,
                            palette = palette,
                            valueTestTag = "gst_gross_total_text"
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // CGST/SGST vs IGST Tax Split Panel
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = if (palette.isDark) palette.inputBg else palette.canvas,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GstSplitTabChip(
                                    label = stringResource(R.string.gst_intra_state),
                                    selected = isIntraState,
                                    palette = palette,
                                    onClick = { isIntraState = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("gst_split_intra")
                                )
                                GstSplitTabChip(
                                    label = stringResource(R.string.gst_inter_state),
                                    selected = !isIntraState,
                                    palette = palette,
                                    onClick = { isIntraState = false },
                                    modifier = Modifier
                                        .weight(1f)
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
                                            palette = palette,
                                            modifier = pillMod.testTag("gst_cgst_value")
                                        )
                                    },
                                    second = { pillMod ->
                                        GstSplitMetricPill(
                                            label = "SGST ($halfRate)",
                                            value = formatGstCurrency(currency, result.sgstAmount),
                                            palette = palette,
                                            modifier = pillMod.testTag("gst_sgst_value")
                                        )
                                    }
                                )
                            } else {
                                GstSplitMetricPill(
                                    label = "IGST (${formatGstRate(result.ratePercent)})",
                                    value = formatGstCurrency(currency, result.igstAmount),
                                    palette = palette,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("gst_igst_value")
                                )
                            }
                        }
                    }
                }

                // Floating Donut Chart Overlapping Top Edge of Card
                EmiHeroDonut(
                    palette = palette,
                    principalShare = result.baseShare,
                    hasPayable = result.totalAmount > 0.0,
                    emiDisplay = formatGstCurrency(currency, heroAmount),
                    captionTop = heroCaptionTop,
                    captionBottom = "${formatGstRate(result.ratePercent)} GST",
                    irrActiveBadgeText = modeLabel,
                    valueTestTag = "gst_hero_amount_text",
                    badgeTestTag = "gst_mode_active_badge",
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(1f)
                )
            }

            // 2. Mode & Inputs Card (Matched to EMI Calculator)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.card,
                border = if (palette.isDark) {
                    BorderStroke(1.dp, palette.divider)
                } else {
                    BorderStroke(1.dp, palette.divider.copy(alpha = 0.5f))
                },
                shadowElevation = if (palette.isDark) 0.dp else 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Optional GST Exclusive / GST Inclusive Mode Selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.gst_mode_title),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp
                                ),
                                color = palette.inkPrimary,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.suffixBg.copy(alpha = if (palette.isDark) 0.9f else 0.65f),
                                modifier = Modifier.align(Alignment.CenterVertically)
                            ) {
                                Text(
                                    text = stringResource(R.string.gst_mode_optional_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
                                    palette = palette,
                                    onClick = { mode = GstCalculationMode.EXCLUSIVE },
                                    modifier = cardMod.testTag("gst_mode_exclusive_button")
                                )
                            },
                            second = { cardMod ->
                                GstModeOptionCard(
                                    title = stringResource(R.string.gst_mode_inclusive),
                                    subtitle = "Extract GST",
                                    selected = mode == GstCalculationMode.INCLUSIVE,
                                    palette = palette,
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
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = palette.inkSecondary
                        )
                    }

                    // Currency Selector Cards (exact same tile component as EMI Calculator)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.emi_currency_label),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp
                            ),
                            color = palette.inkPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            currencyOptions.forEach { (sym, labelRes) ->
                                EmiCurrencyCard(
                                    symbol = sym,
                                    label = stringResource(labelRes),
                                    selected = currency == sym,
                                    palette = palette,
                                    onClick = { currency = sym },
                                    testTag = "gst_currency_$sym",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Amount Input with left currency prefix (matched to EMI Loan Amount field)
                    EmiStyledInputField(
                        label = if (mode == GstCalculationMode.EXCLUSIVE) {
                            "Base Amount ($currency)"
                        } else {
                            "Total Amount incl. GST ($currency)"
                        },
                        value = amountText,
                        onValueChange = { raw ->
                            val cleaned = raw.filter { it.isDigit() || it == '.' }
                            if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 12) {
                                amountText = cleaned
                            }
                        },
                        palette = palette,
                        leadingPrefix = currency,
                        keyboardType = KeyboardType.Decimal,
                        testTag = "gst_amount_input"
                    )

                    // GST Slab Preset Tiles
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.gst_slab_title),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp
                            ),
                            color = palette.inkPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presetSlabs.forEach { slab ->
                                val isSelected = abs(rateValue - slab) < 0.01
                                GstSlabCard(
                                    label = "${slab.roundToInt()}%",
                                    selected = isSelected,
                                    palette = palette,
                                    onClick = { gstRateText = slab.roundToInt().toString() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("gst_slab_${slab.roundToInt()}")
                                )
                            }
                        }
                    }

                    // Custom GST Rate Input with % suffix badge + slider (matched to EMI Interest Rate field)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EmiStyledInputField(
                            label = stringResource(R.string.gst_custom_rate_label),
                            value = gstRateText,
                            onValueChange = { raw ->
                                val cleaned = raw.filter { it.isDigit() || it == '.' }
                                if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 5) {
                                    gstRateText = cleaned
                                }
                            },
                            palette = palette,
                            trailingSuffixBadge = "%",
                            keyboardType = KeyboardType.Decimal,
                            testTag = "gst_rate_input"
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
                            activeTrackColor = palette.primaryBlue,
                            inactiveTrackColor = sliderTrackInactive,
                            thumbInnerColor = palette.card,
                            thumbRingColor = palette.primaryBlue,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gst_rate_slider")
                        )
                    }
                }
            }

            // 3. Signature Dark-Navy-to-Royal-Blue Gradient Primary CTA (Copy Summary) + Clean Reset
            EmiGradientActionButton(
                text = if (copiedRecently) {
                    stringResource(R.string.gst_copied)
                } else {
                    stringResource(R.string.gst_copy_summary)
                },
                icon = if (copiedRecently) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                palette = palette,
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
                testTag = "gst_copy_button"
            )

            OutlinedButton(
                onClick = {
                    mode = GstCalculationMode.EXCLUSIVE
                    amountText = "1000"
                    gstRateText = "18"
                    isIntraState = true
                    copiedRecently = false
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.inputBorder),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("gst_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.gst_reset_defaults),
                    color = palette.inkPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(16.dp)
            )
        }
    }
}

@Composable
private fun GstModeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    palette: EmiPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primaryBlue else palette.inputBorder,
        animationSpec = tween(180),
        label = "gst_mode_border"
    )
    val cardBg by animateColorAsState(
        targetValue = when {
            selected && palette.isDark -> palette.primaryBlue.copy(alpha = 0.16f)
            selected -> palette.card
            else -> palette.inputBg
        },
        animationSpec = tween(180),
        label = "gst_mode_bg"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardBg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (selected && !palette.isDark) 3.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .semantics { this.selected = selected }
            .clickable(
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.primaryBlue),
                onClick = onClick
            )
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
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) palette.inkPrimary else palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = if (selected) palette.primaryBlue else palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.primaryBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun GstSlabCard(
    label: String,
    selected: Boolean,
    palette: EmiPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primaryBlue else palette.inputBorder,
        animationSpec = tween(160),
        label = "gst_slab_border"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            selected && palette.isDark -> palette.primaryBlue.copy(alpha = 0.16f)
            selected -> palette.card
            else -> palette.inputBg
        },
        animationSpec = tween(160),
        label = "gst_slab_bg"
    )

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (selected && !palette.isDark) 2.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .semantics { this.selected = selected }
            .clickable(
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.primaryBlue),
                onClick = onClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = if (selected) palette.primaryBlue else palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GstSplitTabChip(
    label: String,
    selected: Boolean,
    palette: EmiPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.card else palette.suffixBg.copy(alpha = if (palette.isDark) 0.5f else 0.65f),
        animationSpec = tween(160),
        label = "gst_split_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primaryBlue else palette.inputBorder,
        animationSpec = tween(160),
        label = "gst_split_border"
    )

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .semantics { this.selected = selected }
            .clickable(
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.primaryBlue),
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.5.sp
                ),
                color = if (selected) palette.inkPrimary else palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GstSplitMetricPill(
    label: String,
    value: String,
    palette: EmiPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.divider),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

