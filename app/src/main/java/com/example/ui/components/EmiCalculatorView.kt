package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

private data class EmiCalculationResult(
    val monthlyEmi: Double,
    val totalInterest: Double,
    val totalPayable: Double,
    val totalMonths: Int,
    val principalShare: Float,
    val assetPrice: Double,
    val loanAmount: Double,
    val marginMoney: Double,
    val downPayment: Double,
    val processingFeeAmount: Double,
    val loanToValuePercent: Double,
    val monthlyRatePercent: Double,
    val flatAnnualRatePercent: Double,
    val annualIrrPercent: Double
)

/**
 * Solves nominal annualized IRR (`RATE(n, -emi, netCashflow) * 12 * 100`) using bisection
 * to match standard Indian NBFC / banking / Excel IRR loan calculators.
 */
private fun solveAnnualNominalIrrPercent(
    netFinanced: Double,
    emi: Double,
    months: Int
): Double {
    if (netFinanced <= 0.0 || emi <= 0.0 || months <= 0) return 0.0
    if (emi * months <= netFinanced) return 0.0

    fun presentValue(monthlyRate: Double): Double {
        if (monthlyRate <= 1e-12) return emi * months
        val factor = (1.0 + monthlyRate).pow(months.toDouble())
        return emi * (factor - 1.0) / (monthlyRate * factor)
    }

    var low = 0.0
    var high = 1.0 // up to 1200% p.a.
    repeat(70) {
        val mid = (low + high) * 0.5
        if (presentValue(mid) > netFinanced) {
            low = mid
        } else {
            high = mid
        }
    }
    return ((low + high) * 0.5) * 12.0 * 100.0
}

private fun calculateStandardEmi(
    principal: Double,
    annualRatePercent: Double,
    tenureValue: Int,
    isTenureYears: Boolean
): EmiCalculationResult {
    val safePrincipal = principal.coerceAtLeast(0.0)
    val months = (if (isTenureYears) tenureValue * 12 else tenureValue).coerceAtLeast(0)
    val safeAnnual = annualRatePercent.coerceAtLeast(0.0)
    if (safePrincipal <= 0.0 || months <= 0) {
        return EmiCalculationResult(
            monthlyEmi = 0.0,
            totalInterest = 0.0,
            totalPayable = 0.0,
            totalMonths = months,
            principalShare = 0f,
            assetPrice = safePrincipal,
            loanAmount = safePrincipal,
            marginMoney = 0.0,
            downPayment = 0.0,
            processingFeeAmount = 0.0,
            loanToValuePercent = if (safePrincipal > 0.0) 100.0 else 0.0,
            monthlyRatePercent = safeAnnual / 12.0,
            flatAnnualRatePercent = 0.0,
            annualIrrPercent = safeAnnual
        )
    }

    val monthlyRate = safeAnnual / 12.0 / 100.0
    val emi = if (monthlyRate <= 0.0) {
        safePrincipal / months.toDouble()
    } else {
        val factor = (1.0 + monthlyRate).pow(months.toDouble())
        (safePrincipal * monthlyRate * factor) / (factor - 1.0)
    }
    val totalPayable = emi * months.toDouble()
    val totalInterest = (totalPayable - safePrincipal).coerceAtLeast(0.0)
    val principalShare = if (totalPayable > 0.0) {
        (safePrincipal / totalPayable).toFloat().coerceIn(0f, 1f)
    } else {
        1f
    }
    val years = months / 12.0
    val flatRate = if (safePrincipal > 0.0 && years > 0.0) {
        (totalInterest / safePrincipal) / years * 100.0
    } else {
        0.0
    }

    return EmiCalculationResult(
        monthlyEmi = emi,
        totalInterest = totalInterest,
        totalPayable = totalPayable,
        totalMonths = months,
        principalShare = principalShare,
        assetPrice = safePrincipal,
        loanAmount = safePrincipal,
        marginMoney = 0.0,
        downPayment = 0.0,
        processingFeeAmount = 0.0,
        loanToValuePercent = 100.0,
        monthlyRatePercent = monthlyRate * 100.0,
        flatAnnualRatePercent = flatRate,
        annualIrrPercent = safeAnnual
    )
}

/**
 * Calculates Monthly EMI, Interest, Down Payment, Margin Money, IRR, and Loan to Value (LTV)
 * using the standard annualized reducing-balance IRR convention (`RATE(n, -EMI, Loan) * 12`):
 *   marginMoney = max(0, downPayment - processingFee)
 *   loanAmount  = assetPrice - marginMoney
 *   r_monthly   = (IRR_annual / 100) / 12
 *   EMI         = loanAmount * r_monthly * (1 + r_monthly)^n / ((1 + r_monthly)^n - 1)
 *   Interest    = EMI * n - loanAmount
 *   LTV (%)     = (loanAmount / assetPrice) * 100
 * When an optional upfront processing fee is entered, effective IRR is solved against
 * `netDisbursed = loanAmount - processingFee`.
 */
private fun calculateEmiFromIrr(
    assetPrice: Double,
    downPaymentAmount: Double,
    annualIrrPercent: Double,
    processingFeeAmount: Double,
    tenureValue: Int,
    isTenureYears: Boolean
): EmiCalculationResult {
    val safeAsset = assetPrice.coerceAtLeast(0.0)
    val safeDownPayment = downPaymentAmount.coerceIn(0.0, safeAsset)
    val safeFeeInput = processingFeeAmount.coerceIn(0.0, safeAsset)
    val safeMargin = (safeDownPayment - safeFeeInput).coerceIn(0.0, safeAsset)
    val loanAmount = (safeAsset - safeMargin).coerceAtLeast(0.0)
    val safeFee = safeFeeInput.coerceIn(0.0, loanAmount)
    val months = (if (isTenureYears) tenureValue * 12 else tenureValue).coerceAtLeast(0)
    val safeIrr = annualIrrPercent.coerceAtLeast(0.0)
    val monthlyRate = safeIrr / 12.0 / 100.0
    val ltvPercent = if (safeAsset > 0.0) {
        (loanAmount / safeAsset) * 100.0
    } else {
        0.0
    }

    if (loanAmount <= 0.0 || months <= 0) {
        return EmiCalculationResult(
            monthlyEmi = 0.0,
            totalInterest = 0.0,
            totalPayable = 0.0,
            totalMonths = months,
            principalShare = 0f,
            assetPrice = safeAsset,
            loanAmount = loanAmount,
            marginMoney = safeMargin,
            downPayment = safeDownPayment,
            processingFeeAmount = safeFee,
            loanToValuePercent = ltvPercent,
            monthlyRatePercent = monthlyRate * 100.0,
            flatAnnualRatePercent = 0.0,
            annualIrrPercent = safeIrr
        )
    }

    val emi = if (monthlyRate <= 0.0) {
        loanAmount / months.toDouble()
    } else {
        val factor = (1.0 + monthlyRate).pow(months.toDouble())
        (loanAmount * monthlyRate * factor) / (factor - 1.0)
    }
    val totalPayable = emi * months.toDouble()
    val totalInterest = (totalPayable - loanAmount).coerceAtLeast(0.0)
    val principalShare = if (totalPayable > 0.0) {
        (loanAmount / totalPayable).toFloat().coerceIn(0f, 1f)
    } else {
        1f
    }
    val years = months / 12.0
    val flatRate = if (loanAmount > 0.0 && years > 0.0) {
        (totalInterest / loanAmount) / years * 100.0
    } else {
        0.0
    }
    val reportedIrr = if (safeFee > 0.0 && loanAmount > safeFee) {
        solveAnnualNominalIrrPercent(
            netFinanced = loanAmount - safeFee,
            emi = emi,
            months = months
        )
    } else {
        safeIrr
    }

    return EmiCalculationResult(
        monthlyEmi = emi,
        totalInterest = totalInterest,
        totalPayable = totalPayable,
        totalMonths = months,
        principalShare = principalShare,
        assetPrice = safeAsset,
        loanAmount = loanAmount,
        marginMoney = safeMargin,
        downPayment = safeDownPayment,
        processingFeeAmount = safeFee,
        loanToValuePercent = ltvPercent,
        monthlyRatePercent = (reportedIrr / 12.0),
        flatAnnualRatePercent = flatRate,
        annualIrrPercent = reportedIrr
    )
}

private fun formatCurrencyAmount(symbol: String, amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    return "$symbol${formatter.format(amount.roundToInt())}"
}

private fun formatPercent(value: Double): String {
    return String.format(Locale.US, "%.2f%%", value)
}

private fun formatLtvPercent(value: Double): String {
    val rounded = value.roundToInt().toDouble()
    return if (abs(value - rounded) < 0.05) {
        "${value.roundToInt()}%"
    } else {
        String.format(Locale.US, "%.1f%%", value)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmiCalculatorView(
    modifier: Modifier = Modifier,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 96.dp)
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
    var currency by remember { mutableStateOf("₹") }

    var principalText by remember { mutableStateOf("500000") }
    var interestText by remember { mutableStateOf("9.5") }
    var tenureText by remember { mutableStateOf("5") }
    var isTenureYears by remember { mutableStateOf(true) }

    // Optional Internal Rate of Return (IRR) toggle:
    // When ON, automatically turns off & replaces "Annual Interest Rate (% p.a.)"
    var irrEnabled by remember { mutableStateOf(false) }
    var irrRateText by remember { mutableStateOf("21.28") }
    var downPaymentText by remember { mutableStateOf("0") }
    var processingFeeText by remember { mutableStateOf("0") }
    var isFeePercent by remember { mutableStateOf(true) }

    val principalValue = principalText.toDoubleOrNull()?.coerceIn(0.0, 100_000_000.0) ?: 0.0
    val interestValue = interestText.toDoubleOrNull()?.coerceIn(0.0, 60.0) ?: 0.0
    val irrRateValue = irrRateText.toDoubleOrNull()?.coerceIn(0.0, 60.0) ?: 0.0
    val tenureValue = tenureText.toIntOrNull()?.coerceIn(0, if (isTenureYears) 30 else 360) ?: 0

    val downPaymentValue = downPaymentText.toDoubleOrNull()?.coerceIn(0.0, principalValue) ?: 0.0
    val processingFeeRaw = processingFeeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    // When Processing Fee is a % of the financed loan (L = A - M) and M = DP - PF:
    //   L = (A - DP) / (1 - feeRate)  (when DP > 0), satisfying M + PF = DP and L + M = A simultaneously.
    val processingFeeAmount = if (isFeePercent) {
        val feeRate = processingFeeRaw.coerceIn(0.0, 50.0) / 100.0
        when {
            feeRate <= 0.0 || principalValue <= 0.0 -> 0.0
            downPaymentValue <= 0.0 -> principalValue * feeRate
            else -> ((principalValue - downPaymentValue) / (1.0 - feeRate))
                .coerceIn(0.0, principalValue) * feeRate
        }
    } else {
        processingFeeRaw.coerceAtMost(principalValue)
    }
    val feeExceedsDownPayment = downPaymentValue > 0.0 && processingFeeAmount > downPaymentValue

    val emiResult = remember(
        irrEnabled,
        principalValue,
        downPaymentValue,
        interestValue,
        irrRateValue,
        processingFeeAmount,
        tenureValue,
        isTenureYears
    ) {
        if (irrEnabled) {
            calculateEmiFromIrr(
                assetPrice = principalValue,
                downPaymentAmount = downPaymentValue,
                annualIrrPercent = irrRateValue,
                processingFeeAmount = processingFeeAmount,
                tenureValue = tenureValue,
                isTenureYears = isTenureYears
            )
        } else {
            calculateStandardEmi(
                principal = principalValue,
                annualRatePercent = interestValue,
                tenureValue = tenureValue,
                isTenureYears = isTenureYears
            )
        }
    }

    val sliderTrackInactive = if (palette.isDark) {
        palette.divider
    } else {
        palette.interestLavender.copy(alpha = 0.55f)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Overlapping Glowing Circular Donut Hero + Breakdown Card (Reference Screen 2)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("emi_summary_card")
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
                                bottom = 14.dp
                            )
                    ) {
                        Text(
                            text = stringResource(R.string.emi_installments_subtitle, emiResult.totalMonths),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        )

                        EmiSummaryLegendRow(
                            dotColor = palette.primaryBlue,
                            label = stringResource(R.string.emi_irr_net_disbursed),
                            value = formatCurrencyAmount(currency, emiResult.loanAmount),
                            emphasized = false,
                            palette = palette
                        )
                        HorizontalDivider(color = palette.divider)
                        EmiSummaryLegendRow(
                            dotColor = palette.interestLavender,
                            label = stringResource(R.string.emi_irr_credit_cost),
                            value = formatCurrencyAmount(currency, emiResult.totalInterest),
                            emphasized = false,
                            palette = palette
                        )
                        HorizontalDivider(color = palette.divider)
                        EmiSummaryLegendRow(
                            dotColor = palette.inkPrimary,
                            label = stringResource(R.string.emi_total_payable),
                            value = formatCurrencyAmount(currency, emiResult.totalPayable),
                            emphasized = true,
                            palette = palette
                        )

                        // Detailed IRR Finance Breakdown Table (shown only when IRR toggle is ON)
                        AnimatedVisibility(
                            visible = irrEnabled,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                                    .background(
                                        color = if (palette.isDark) palette.inputBg else palette.canvas,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("emi_irr_result_panel"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EmiBreakdownRow(
                                    label = "EMI",
                                    value = formatCurrencyAmount(currency, emiResult.monthlyEmi),
                                    emphasized = true,
                                    palette = palette,
                                    testTag = "emi_irr_row_emi"
                                )
                                EmiBreakdownRow(
                                    label = stringResource(R.string.emi_down_payment_title),
                                    value = formatCurrencyAmount(currency, emiResult.downPayment),
                                    emphasized = true,
                                    palette = palette,
                                    testTag = "emi_irr_row_down_payment"
                                )
                                EmiBreakdownRow(
                                    label = stringResource(R.string.emi_irr_credit_cost),
                                    value = formatCurrencyAmount(currency, emiResult.totalInterest),
                                    emphasized = true,
                                    palette = palette,
                                    testTag = "emi_irr_row_interest"
                                )
                                HorizontalDivider(
                                    color = palette.divider,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                                EmiBreakdownRow(
                                    label = stringResource(R.string.emi_margin_money_title),
                                    value = formatCurrencyAmount(currency, emiResult.marginMoney),
                                    emphasized = false,
                                    palette = palette,
                                    testTag = "emi_irr_row_margin_money"
                                )
                                EmiBreakdownRow(
                                    label = stringResource(R.string.emi_irr_effective_short),
                                    value = formatPercent(emiResult.annualIrrPercent),
                                    emphasized = false,
                                    valueColor = palette.primaryBlue,
                                    palette = palette,
                                    testTag = "emi_irr_effective_value"
                                )
                                EmiBreakdownRow(
                                    label = stringResource(R.string.emi_ltv_title),
                                    value = formatLtvPercent(emiResult.loanToValuePercent),
                                    emphasized = false,
                                    palette = palette,
                                    testTag = "emi_irr_row_ltv"
                                )
                                EmiBreakdownRow(
                                    label = stringResource(R.string.emi_irr_nominal_annual),
                                    value = formatPercent(emiResult.flatAnnualRatePercent),
                                    emphasized = false,
                                    palette = palette,
                                    testTag = "emi_irr_nominal_value"
                                )
                            }
                        }
                    }
                }

                // Floating Donut Chart Overlapping Top Edge of Card
                EmiHeroDonut(
                    palette = palette,
                    principalShare = emiResult.principalShare,
                    hasPayable = emiResult.totalPayable > 0.0,
                    emiDisplay = formatCurrencyAmount(currency, emiResult.monthlyEmi),
                    captionTop = stringResource(R.string.emi_your_emi_is),
                    captionBottom = stringResource(R.string.emi_per_month),
                    irrActiveBadgeText = if (irrEnabled) stringResource(R.string.emi_irr_mode_badge) else null,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(1f)
                )
            }

            // 2. Inputs & Sliders Card (Reference Screen 1 Visual Language)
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
                    // Currency Selector Cards (styled after reference Loan Type cards)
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
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Asset / Loan Amount with left currency prefix + slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EmiStyledInputField(
                            label = if (irrEnabled) {
                                stringResource(R.string.emi_asset_price_label, currency)
                            } else {
                                stringResource(R.string.emi_loan_amount_label)
                            },
                            value = principalText,
                            onValueChange = { raw ->
                                principalText = raw.filter { it.isDigit() }.take(9)
                            },
                            palette = palette,
                            leadingPrefix = currency,
                            keyboardType = KeyboardType.Number,
                            testTag = "emi_principal_input"
                        )
                        FazaSlider(
                            value = principalValue.toFloat().coerceIn(0f, 5_000_000f),
                            onValueChange = { raw ->
                                val snapped = ((raw / 10_000f).roundToInt() * 10_000).coerceAtLeast(0)
                                principalText = snapped.toString()
                            },
                            valueRange = 0f..5_000_000f,
                            activeTrackColor = palette.primaryBlue,
                            inactiveTrackColor = sliderTrackInactive,
                            thumbInnerColor = palette.card,
                            thumbRingColor = palette.primaryBlue,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emi_principal_slider")
                        )
                    }

                    // Optional IRR Toggle — automatically turns OFF & replaces Annual Interest Rate
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (irrEnabled) {
                            palette.primaryBlue.copy(alpha = if (palette.isDark) 0.14f else 0.06f)
                        } else {
                            if (palette.isDark) palette.inputBg else palette.canvas
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (irrEnabled) {
                                palette.primaryBlue.copy(alpha = 0.45f)
                            } else {
                                palette.inputBorder
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("emi_irr_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = if (irrEnabled) palette.primaryBlue else palette.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.emi_irr_title),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp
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
                                            text = stringResource(R.string.emi_irr_optional_badge),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = palette.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (irrEnabled) {
                                        stringResource(R.string.emi_irr_active_subtitle)
                                    } else {
                                        stringResource(R.string.emi_irr_inactive_subtitle)
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                    color = palette.inkSecondary
                                )
                            }
                            Switch(
                                checked = irrEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && irrRateText.isBlank()) {
                                        irrRateText = interestText.ifBlank { "21.28" }
                                    } else if (!enabled && interestText.isBlank()) {
                                        interestText = irrRateText.ifBlank { "9.5" }
                                    }
                                    irrEnabled = enabled
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onPrimary,
                                    checkedTrackColor = palette.primaryBlue,
                                    uncheckedThumbColor = palette.card,
                                    uncheckedTrackColor = palette.suffixBg,
                                    uncheckedBorderColor = palette.inputBorder
                                ),
                                modifier = Modifier.testTag("emi_irr_toggle")
                            )
                        }
                    }

                    // Rate Input Slot:
                    // - IRR OFF -> Annual Interest Rate (% p.a.)
                    // - IRR ON  -> Internal Rate of Return (% p.a.) + optional Down Payment/Margin Money & Processing Fee
                    AnimatedContent(
                        targetState = irrEnabled,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "emi_rate_mode_swap"
                    ) { useIrr ->
                        if (!useIrr) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                EmiStyledInputField(
                                    label = stringResource(R.string.emi_interest_rate_label),
                                    value = interestText,
                                    onValueChange = { raw ->
                                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 6) {
                                            interestText = cleaned
                                        }
                                    },
                                    palette = palette,
                                    trailingSuffixBadge = "%",
                                    keyboardType = KeyboardType.Decimal,
                                    testTag = "emi_interest_input"
                                )
                                FazaSlider(
                                    value = interestValue.toFloat().coerceIn(0f, 40f),
                                    onValueChange = { raw ->
                                        val snapped = (raw * 10f).roundToInt() / 10f
                                        interestText = snapped.toString()
                                    },
                                    valueRange = 0f..40f,
                                    activeTrackColor = palette.primaryBlue,
                                    inactiveTrackColor = sliderTrackInactive,
                                    thumbInnerColor = palette.card,
                                    thumbRingColor = palette.primaryBlue,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("emi_interest_slider")
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    EmiStyledInputField(
                                        label = stringResource(R.string.emi_irr_rate_label),
                                        value = irrRateText,
                                        onValueChange = { raw ->
                                            val cleaned = raw.filter { it.isDigit() || it == '.' }
                                            if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 6) {
                                                irrRateText = cleaned
                                            }
                                        },
                                        palette = palette,
                                        trailingSuffixBadge = "%",
                                        keyboardType = KeyboardType.Decimal,
                                        testTag = "emi_irr_rate_input"
                                    )
                                    FazaSlider(
                                        value = irrRateValue.toFloat().coerceIn(0f, 50f),
                                        onValueChange = { raw ->
                                            val snapped = (raw * 10f).roundToInt() / 10f
                                            irrRateText = snapped.toString()
                                        },
                                        valueRange = 0f..50f,
                                        activeTrackColor = palette.primaryBlue,
                                        inactiveTrackColor = sliderTrackInactive,
                                        thumbInnerColor = palette.card,
                                        thumbRingColor = palette.primaryBlue,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("emi_irr_rate_slider")
                                    )
                                }

                                // Optional Down Payment in IRR Mode (Margin Money auto-calculated from DP - PF)
                                EmiStyledInputField(
                                    label = stringResource(R.string.emi_down_payment_label, currency),
                                    value = downPaymentText,
                                    onValueChange = { raw ->
                                        downPaymentText = raw.filter { it.isDigit() }.take(9)
                                    },
                                    palette = palette,
                                    leadingPrefix = currency,
                                    keyboardType = KeyboardType.Number,
                                    testTag = "emi_irr_margin_input"
                                )

                                // Optional Processing Fee (% or Fixed Amount) in IRR Mode
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    EmiStyledInputField(
                                        label = if (isFeePercent) {
                                            stringResource(R.string.emi_irr_processing_fee_pct)
                                        } else {
                                            stringResource(R.string.emi_irr_processing_fee_amt, currency)
                                        },
                                        value = processingFeeText,
                                        onValueChange = { raw ->
                                            val cleaned = raw.filter { it.isDigit() || it == '.' }
                                            if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 9) {
                                                processingFeeText = cleaned
                                            }
                                        },
                                        palette = palette,
                                        leadingPrefix = if (isFeePercent) null else currency,
                                        keyboardType = KeyboardType.Decimal,
                                        testTag = "emi_irr_fee_input",
                                        modifier = Modifier.weight(1f)
                                    )
                                    EmiSegmentedUnitToggle(
                                        firstLabel = "%",
                                        secondLabel = currency,
                                        isFirstSelected = isFeePercent,
                                        palette = palette,
                                        onSelectFirst = {
                                            if (!isFeePercent) {
                                                isFeePercent = true
                                                processingFeeText = "0"
                                            }
                                        },
                                        onSelectSecond = {
                                            if (isFeePercent) {
                                                isFeePercent = false
                                                processingFeeText = processingFeeAmount.roundToInt().toString()
                                            }
                                        },
                                        firstTestTag = "emi_irr_fee_pct_chip",
                                        secondTestTag = "emi_irr_fee_fixed_chip"
                                    )
                                }

                                // Auto-calculated Margin Money readout (Down Payment - Processing Fee)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (feeExceedsDownPayment) {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = if (palette.isDark) 0.45f else 0.7f)
                                    } else {
                                        palette.primaryBlue.copy(alpha = if (palette.isDark) 0.14f else 0.06f)
                                    },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (feeExceedsDownPayment) {
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                                        } else {
                                            palette.primaryBlue.copy(alpha = 0.30f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("emi_irr_margin_calculated")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.emi_margin_money_title),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.5.sp
                                                ),
                                                color = palette.inkPrimary
                                            )
                                            Text(
                                                text = if (feeExceedsDownPayment) {
                                                    stringResource(R.string.emi_margin_money_fee_exceeds)
                                                } else {
                                                    stringResource(R.string.emi_margin_money_auto_formula)
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = if (feeExceedsDownPayment) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    palette.inkSecondary
                                                }
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = formatCurrencyAmount(currency, emiResult.marginMoney),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (feeExceedsDownPayment) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                palette.primaryBlue
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tenure + Connected Yr / Mo Segmented Toggle (Reference Screen 1 style)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            EmiStyledInputField(
                                label = if (isTenureYears) {
                                    stringResource(R.string.emi_tenure_years_label)
                                } else {
                                    stringResource(R.string.emi_tenure_months_label)
                                },
                                value = tenureText,
                                onValueChange = { raw ->
                                    tenureText = raw.filter { it.isDigit() }.take(3)
                                },
                                palette = palette,
                                keyboardType = KeyboardType.Number,
                                testTag = "emi_tenure_input",
                                modifier = Modifier.weight(1f)
                            )
                            EmiSegmentedUnitToggle(
                                firstLabel = stringResource(R.string.emi_unit_yr),
                                secondLabel = stringResource(R.string.emi_unit_mo),
                                isFirstSelected = isTenureYears,
                                palette = palette,
                                onSelectFirst = {
                                    if (!isTenureYears) {
                                        isTenureYears = true
                                        val yrs = if (tenureValue == 0) 0 else (tenureValue / 12).coerceIn(1, 30)
                                        tenureText = yrs.toString()
                                    }
                                },
                                onSelectSecond = {
                                    if (isTenureYears) {
                                        isTenureYears = false
                                        val mos = if (tenureValue == 0) 0 else (tenureValue * 12).coerceIn(1, 360)
                                        tenureText = mos.toString()
                                    }
                                },
                                firstTestTag = "emi_tenure_years_chip",
                                secondTestTag = "emi_tenure_months_chip"
                            )
                        }

                        val maxTenure = if (isTenureYears) 30f else 360f
                        FazaSlider(
                            value = tenureValue.toFloat().coerceIn(0f, maxTenure),
                            onValueChange = { raw ->
                                tenureText = raw.roundToInt().coerceAtLeast(0).toString()
                            },
                            valueRange = 0f..maxTenure,
                            activeTrackColor = palette.primaryBlue,
                            inactiveTrackColor = sliderTrackInactive,
                            thumbInnerColor = palette.card,
                            thumbRingColor = palette.primaryBlue,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("emi_tenure_slider")
                        )
                    }
                }
            }

            // 3. Signature Dark-Navy-to-Royal-Blue Gradient Action Button (Reset Defaults)
            EmiGradientActionButton(
                text = stringResource(R.string.emi_reset_defaults),
                icon = Icons.Rounded.Refresh,
                palette = palette,
                onClick = {
                    principalText = "0"
                    interestText = "0"
                    irrRateText = "0"
                    downPaymentText = "0"
                    tenureText = "0"
                    processingFeeText = "0"
                },
                testTag = "emi_reset_button"
            )

            Spacer(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(bottomContentPadding.calculateBottomPadding())
            )
        }
    }
}

@Composable
private fun EmiBreakdownRow(
    label: String,
    value: String,
    emphasized: Boolean,
    palette: EmiPalette,
    valueColor: Color = palette.inkPrimary,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (emphasized) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Normal,
            color = if (emphasized) palette.inkPrimary else palette.inkSecondary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = (if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium).copy(
                fontFeatureSettings = "tnum"
            ),
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
            color = valueColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

