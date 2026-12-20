package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
 *   loanAmount = assetPrice - marginMoney
 *   r_monthly  = (IRR_annual / 100) / 12
 *   EMI        = loanAmount * r_monthly * (1 + r_monthly)^n / ((1 + r_monthly)^n - 1)
 *   Interest   = EMI * n - loanAmount
 *   DownPayment = marginMoney + processingFee
 *   LTV (%)    = (loanAmount / assetPrice) * 100
 * When an optional upfront processing fee is entered, effective IRR is solved against
 * `netDisbursed = loanAmount - processingFee`.
 */
private fun calculateEmiFromIrr(
    assetPrice: Double,
    marginMoneyAmount: Double,
    annualIrrPercent: Double,
    processingFeeAmount: Double,
    tenureValue: Int,
    isTenureYears: Boolean
): EmiCalculationResult {
    val safeAsset = assetPrice.coerceAtLeast(0.0)
    val safeMargin = marginMoneyAmount.coerceIn(0.0, safeAsset)
    val loanAmount = (safeAsset - safeMargin).coerceAtLeast(0.0)
    val safeFee = processingFeeAmount.coerceIn(0.0, loanAmount)
    val totalDownPayment = safeMargin + safeFee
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
            downPayment = totalDownPayment,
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
        downPayment = totalDownPayment,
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
    val currencySymbols = remember { listOf("₹", "৳", "$", "€") }
    var currency by remember { mutableStateOf("₹") }

    var principalText by remember { mutableStateOf("500000") }
    var interestText by remember { mutableStateOf("9.5") }
    var tenureText by remember { mutableStateOf("5") }
    var isTenureYears by remember { mutableStateOf(true) }

    // Optional Internal Rate of Return (IRR) toggle:
    // When ON, automatically turns off & replaces "Annual Interest Rate (% p.a.)"
    var irrEnabled by remember { mutableStateOf(false) }
    var irrRateText by remember { mutableStateOf("21.28") }
    var marginMoneyText by remember { mutableStateOf("0") }
    var processingFeeText by remember { mutableStateOf("0") }
    var isFeePercent by remember { mutableStateOf(true) }

    val principalValue = principalText.toDoubleOrNull()?.coerceIn(0.0, 100_000_000.0) ?: 0.0
    val interestValue = interestText.toDoubleOrNull()?.coerceIn(0.0, 60.0) ?: 0.0
    val irrRateValue = irrRateText.toDoubleOrNull()?.coerceIn(0.0, 60.0) ?: 0.0
    val tenureValue = tenureText.toIntOrNull()?.coerceIn(0, if (isTenureYears) 30 else 360) ?: 0

    val marginMoneyValue = marginMoneyText.toDoubleOrNull()?.coerceIn(0.0, principalValue) ?: 0.0
    val financedLoanForFee = (principalValue - marginMoneyValue).coerceAtLeast(0.0)

    val processingFeeRaw = processingFeeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val processingFeeAmount = if (isFeePercent) {
        (financedLoanForFee * processingFeeRaw.coerceIn(0.0, 50.0)) / 100.0
    } else {
        processingFeeRaw.coerceAtMost(financedLoanForFee)
    }

    val emiResult = remember(
        irrEnabled,
        principalValue,
        marginMoneyValue,
        interestValue,
        irrRateValue,
        processingFeeAmount,
        tenureValue,
        isTenureYears
    ) {
        if (irrEnabled) {
            calculateEmiFromIrr(
                assetPrice = principalValue,
                marginMoneyAmount = marginMoneyValue,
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

    val primaryColor = MaterialTheme.colorScheme.primary
    val interestColor = MaterialTheme.colorScheme.tertiary
    val emptyTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val shouldStackMetrics = metrics.isNarrowPhone || metrics.isLargeFont

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live EMI Summary Hero Card with Donut Breakdown
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("emi_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val donutVisual: @Composable () -> Unit = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(96.dp)
                        ) {
                            Canvas(modifier = Modifier.size(92.dp)) {
                                val strokeWidth = 11.dp.toPx()
                                if (emiResult.totalPayable <= 0.0) {
                                    drawArc(
                                        color = emptyTrackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                    )
                                } else {
                                    val principalSweep = 360f * emiResult.principalShare
                                    drawArc(
                                        color = interestColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                    )
                                    drawArc(
                                        color = primaryColor,
                                        startAngle = -90f,
                                        sweepAngle = principalSweep,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(emiResult.principalShare * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Principal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val emiHeadline: @Composable (Modifier) -> Unit = { headlineMod ->
                        Column(modifier = headlineMod) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Monthly EMI",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                if (irrEnabled) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = primaryColor.copy(alpha = 0.16f),
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.emi_irr_mode_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                                .testTag("emi_irr_active_badge")
                                        )
                                    }
                                }
                            }
                            Text(
                                text = formatCurrencyAmount(currency, emiResult.monthlyEmi),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("emi_monthly_value")
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "for ${emiResult.totalMonths} monthly installments",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (shouldStackMetrics) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            donutVisual()
                            emiHeadline(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            donutVisual()
                            emiHeadline(Modifier.weight(1f))
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    if (shouldStackMetrics) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            maxItemsInEachRow = 2
                        ) {
                            EmiMetricTile(
                                dotColor = primaryColor,
                                label = stringResource(R.string.emi_irr_net_disbursed),
                                value = formatCurrencyAmount(currency, emiResult.loanAmount),
                                modifier = Modifier.weight(1f)
                            )
                            EmiMetricTile(
                                dotColor = interestColor,
                                label = stringResource(R.string.emi_irr_credit_cost),
                                value = formatCurrencyAmount(currency, emiResult.totalInterest),
                                modifier = Modifier.weight(1f)
                            )
                            EmiMetricTile(
                                dotColor = MaterialTheme.colorScheme.secondary,
                                label = "Total Payable",
                                value = formatCurrencyAmount(currency, emiResult.totalPayable),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EmiMetricTile(
                                dotColor = primaryColor,
                                label = stringResource(R.string.emi_irr_net_disbursed),
                                value = formatCurrencyAmount(currency, emiResult.loanAmount),
                                modifier = Modifier.weight(1f)
                            )
                            EmiMetricTile(
                                dotColor = interestColor,
                                label = stringResource(R.string.emi_irr_credit_cost),
                                value = formatCurrencyAmount(currency, emiResult.totalInterest),
                                modifier = Modifier.weight(1f)
                            )
                            EmiMetricTile(
                                dotColor = MaterialTheme.colorScheme.secondary,
                                label = "Total Payable",
                                value = formatCurrencyAmount(currency, emiResult.totalPayable),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                // Detailed IRR Finance Breakdown Table (EMI, Down Payment, Interest, Margin Money, IRR, Loan to Value)
                AnimatedVisibility(
                    visible = irrEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("emi_irr_result_panel")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            EmiBreakdownRow(
                                label = "EMI",
                                value = formatCurrencyAmount(currency, emiResult.monthlyEmi),
                                emphasized = true,
                                testTag = "emi_irr_row_emi"
                            )
                            EmiBreakdownRow(
                                label = stringResource(R.string.emi_down_payment_title),
                                value = formatCurrencyAmount(currency, emiResult.downPayment),
                                emphasized = true,
                                testTag = "emi_irr_row_down_payment"
                            )
                            EmiBreakdownRow(
                                label = stringResource(R.string.emi_irr_credit_cost),
                                value = formatCurrencyAmount(currency, emiResult.totalInterest),
                                emphasized = true,
                                testTag = "emi_irr_row_interest"
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                            EmiBreakdownRow(
                                label = stringResource(R.string.emi_margin_money_title),
                                value = formatCurrencyAmount(currency, emiResult.marginMoney),
                                emphasized = false,
                                testTag = "emi_irr_row_margin_money"
                            )
                            EmiBreakdownRow(
                                label = stringResource(R.string.emi_irr_effective_short),
                                value = formatPercent(emiResult.annualIrrPercent),
                                emphasized = false,
                                valueColor = primaryColor,
                                testTag = "emi_irr_effective_value"
                            )
                            EmiBreakdownRow(
                                label = stringResource(R.string.emi_ltv_title),
                                value = formatLtvPercent(emiResult.loanToValuePercent),
                                emphasized = false,
                                testTag = "emi_irr_row_ltv"
                            )
                            EmiBreakdownRow(
                                label = stringResource(R.string.emi_irr_nominal_annual),
                                value = formatPercent(emiResult.flatAnnualRatePercent),
                                emphasized = false,
                                testTag = "emi_irr_nominal_value"
                            )
                        }
                    }
                }
            }
        }

        // 2. Inputs & Sliders Card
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                                .testTag("emi_currency_$sym")
                        )
                    }
                }

                // Asset / Loan Amount
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() }.take(9)
                        principalText = filtered
                    },
                    label = {
                        Text(
                            text = if (irrEnabled) {
                                stringResource(R.string.emi_asset_price_label, currency)
                            } else {
                                "Loan Amount ($currency)"
                            }
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emi_principal_input")
                )
                FazaSlider(
                    value = principalValue.toFloat().coerceIn(0f, 5_000_000f),
                    onValueChange = { raw ->
                        val snapped = ((raw / 10_000f).roundToInt() * 10_000).coerceAtLeast(0)
                        principalText = snapped.toString()
                    },
                    valueRange = 0f..5_000_000f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emi_principal_slider")
                )

                // Optional IRR Toggle — automatically turns OFF & replaces Annual Interest Rate
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (irrEnabled) {
                        primaryColor.copy(alpha = 0.10f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        1.dp,
                        if (irrEnabled) primaryColor.copy(alpha = 0.40f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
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
                            tint = if (irrEnabled) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.emi_irr_title),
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
                                        text = stringResource(R.string.emi_irr_optional_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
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
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = interestText,
                                onValueChange = { raw ->
                                    val cleaned = raw.filter { it.isDigit() || it == '.' }
                                    if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 6) {
                                        interestText = cleaned
                                    }
                                },
                                label = {
                                    Text(text = "Annual Interest Rate (% p.a.)")
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("emi_interest_input")
                            )
                            FazaSlider(
                                value = interestValue.toFloat().coerceIn(0f, 40f),
                                onValueChange = { raw ->
                                    val snapped = (raw * 10f).roundToInt() / 10f
                                    interestText = snapped.toString()
                                },
                                valueRange = 0f..40f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("emi_interest_slider")
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = irrRateText,
                                onValueChange = { raw ->
                                    val cleaned = raw.filter { it.isDigit() || it == '.' }
                                    if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 6) {
                                        irrRateText = cleaned
                                    }
                                },
                                label = {
                                    Text(text = stringResource(R.string.emi_irr_rate_label))
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("emi_irr_rate_input")
                            )
                            FazaSlider(
                                value = irrRateValue.toFloat().coerceIn(0f, 50f),
                                onValueChange = { raw ->
                                    val snapped = (raw * 10f).roundToInt() / 10f
                                    irrRateText = snapped.toString()
                                },
                                valueRange = 0f..50f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("emi_irr_rate_slider")
                            )

                            // Optional Down Payment / Margin Money in IRR Mode (computes Loan Amount & LTV)
                            OutlinedTextField(
                                value = marginMoneyText,
                                onValueChange = { raw ->
                                    marginMoneyText = raw.filter { it.isDigit() }.take(9)
                                },
                                label = {
                                    Text(text = stringResource(R.string.emi_down_payment_label, currency))
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("emi_irr_margin_input")
                            )

                            // Optional Processing Fee (% or Fixed Amount) in IRR Mode
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = processingFeeText,
                                    onValueChange = { raw ->
                                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 9) {
                                            processingFeeText = cleaned
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = if (isFeePercent) {
                                                stringResource(R.string.emi_irr_processing_fee_pct)
                                            } else {
                                                stringResource(R.string.emi_irr_processing_fee_amt, currency)
                                            }
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .widthIn(min = 160.dp)
                                        .testTag("emi_irr_fee_input")
                                )
                                FilterChip(
                                    selected = isFeePercent,
                                    onClick = {
                                        if (!isFeePercent) {
                                            isFeePercent = true
                                            processingFeeText = "0"
                                        }
                                    },
                                    label = { Text("%", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .testTag("emi_irr_fee_pct_chip")
                                )
                                FilterChip(
                                    selected = !isFeePercent,
                                    onClick = {
                                        if (isFeePercent) {
                                            isFeePercent = false
                                            processingFeeText = processingFeeAmount.roundToInt().toString()
                                        }
                                    },
                                    label = { Text(currency, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .testTag("emi_irr_fee_fixed_chip")
                                )
                            }
                        }
                    }
                }

                // Tenure + Years/Months Toggle
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = tenureText,
                        onValueChange = { raw ->
                            tenureText = raw.filter { it.isDigit() }.take(3)
                        },
                        label = {
                            Text(text = if (isTenureYears) "Tenure (Years)" else "Tenure (Months)")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 160.dp)
                            .testTag("emi_tenure_input")
                    )
                    FilterChip(
                        selected = isTenureYears,
                        onClick = {
                            if (!isTenureYears) {
                                isTenureYears = true
                                val yrs = if (tenureValue == 0) 0 else (tenureValue / 12).coerceIn(1, 30)
                                tenureText = yrs.toString()
                            }
                        },
                        label = { Text("Yr", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .testTag("emi_tenure_years_chip")
                    )
                    FilterChip(
                        selected = !isTenureYears,
                        onClick = {
                            if (isTenureYears) {
                                isTenureYears = false
                                val mos = if (tenureValue == 0) 0 else (tenureValue * 12).coerceIn(1, 360)
                                tenureText = mos.toString()
                            }
                        },
                        label = { Text("Mo", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .testTag("emi_tenure_months_chip")
                    )
                }

                val maxTenure = if (isTenureYears) 30f else 360f
                FazaSlider(
                    value = tenureValue.toFloat().coerceIn(0f, maxTenure),
                    onValueChange = { raw ->
                        tenureText = raw.roundToInt().coerceAtLeast(0).toString()
                    },
                    valueRange = 0f..maxTenure,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emi_tenure_slider")
                )

                OutlinedButton(
                    onClick = {
                        principalText = "0"
                        interestText = "0"
                        irrRateText = "0"
                        marginMoneyText = "0"
                        tenureText = "0"
                        processingFeeText = "0"
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("emi_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Defaults")
                }
            }
        }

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
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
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
            color = if (emphasized) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
            color = valueColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmiMetricTile(
    dotColor: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
