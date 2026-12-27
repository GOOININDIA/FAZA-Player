package com.example.emi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.emi.engine.EmiMathEngine
import com.example.emi.model.StandardEmiInputs
import com.example.emi.model.StandardEmiResult
import com.example.emi.model.TenureUnit
import com.example.ui.components.EmiHeroDonut
import com.example.ui.components.EmiPalette
import com.example.ui.components.EmiSegmentedUnitToggle
import com.example.ui.components.EmiStyledInputField
import com.example.ui.components.EmiSummaryLegendRow
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.FreshCardSurface
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.rememberEmiPalette

@Composable
internal fun StandardEmiScreen(
    inputs: StandardEmiInputs,
    result: StandardEmiResult?,
    error: String?,
    isExportingPdf: Boolean,
    onUpdateInputs: ((StandardEmiInputs) -> StandardEmiInputs) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onClearAll: () -> Unit,
    onCopy: (StandardEmiResult) -> Unit,
    onShare: (StandardEmiResult) -> Unit,
    onDownloadPdf: (StandardEmiResult) -> Unit,
    onBack: () -> Unit
) {
    val palette = rememberEmiPalette()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val isWide = maxWidth >= 760.dp

        ExpressiveAmbientHeaderBackdrop(modifier = Modifier.align(Alignment.TopCenter))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWide) 1120.dp else 760.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
        ) {
            FreshSubScreenHeader(
                title = stringResource(R.string.emi_mod_standard_title),
                subtitle = stringResource(R.string.emi_mod_standard_desc),
                onBack = onBack,
                backTestTag = "emi_standard_back_button",
                badgeText = "₹ INR"
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        StandardInputsPane(
                            inputs = inputs,
                            error = error,
                            palette = palette,
                            onUpdateInputs = onUpdateInputs,
                            onCalculate = onCalculate,
                            onReset = onReset,
                            onClearAll = onClearAll,
                            modifier = Modifier.weight(1f)
                        )
                        StandardResultsPane(
                            result = result,
                            palette = palette,
                            isExportingPdf = isExportingPdf,
                            onCopy = onCopy,
                            onShare = onShare,
                            onDownloadPdf = onDownloadPdf,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    StandardResultsPane(
                        result = result,
                        palette = palette,
                        isExportingPdf = isExportingPdf,
                        onCopy = onCopy,
                        onShare = onShare,
                        onDownloadPdf = onDownloadPdf
                    )
                    StandardInputsPane(
                        inputs = inputs,
                        error = error,
                        palette = palette,
                        onUpdateInputs = onUpdateInputs,
                        onCalculate = onCalculate,
                        onReset = onReset,
                        onClearAll = onClearAll
                    )
                }

                if (result != null) {
                    EmiScheduleCard(
                        title = "Monthly Repayment Schedule",
                        schedule = result.schedule
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StandardInputsPane(
    inputs: StandardEmiInputs,
    error: String?,
    palette: EmiPalette,
    onUpdateInputs: ((StandardEmiInputs) -> StandardEmiInputs) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FreshCardSurface {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FreshSectionLabel(title = "Loan Details")

                EmiStyledInputField(
                    label = "Loan Amount (₹)",
                    value = inputs.loanAmount,
                    onValueChange = { raw ->
                        onUpdateInputs { it.copy(loanAmount = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)) }
                    },
                    palette = palette,
                    leadingPrefix = "₹",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "emi_std_loan_amount"
                )

                EmiStyledInputField(
                    label = "Annual Interest Rate (%)",
                    value = inputs.annualRate,
                    onValueChange = { raw ->
                        onUpdateInputs { it.copy(annualRate = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 3, maxLength = 7)) }
                    },
                    palette = palette,
                    trailingSuffixBadge = "%",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "emi_std_interest_rate"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    EmiStyledInputField(
                        label = "Loan Tenure (${inputs.tenureUnit.label})",
                        value = inputs.tenure,
                        onValueChange = { raw ->
                            val maxDec = if (inputs.tenureUnit == TenureUnit.YEARS) 2 else 0
                            onUpdateInputs { it.copy(tenure = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = maxDec, maxLength = 6)) }
                        },
                        palette = palette,
                        keyboardType = KeyboardType.Decimal,
                        testTag = "emi_std_tenure",
                        modifier = Modifier.weight(1f)
                    )
                    EmiSegmentedUnitToggle(
                        firstLabel = "Mo",
                        secondLabel = "Yr",
                        isFirstSelected = inputs.tenureUnit == TenureUnit.MONTHS,
                        palette = palette,
                        onSelectFirst = { onUpdateInputs { it.copy(tenureUnit = TenureUnit.MONTHS) } },
                        onSelectSecond = { onUpdateInputs { it.copy(tenureUnit = TenureUnit.YEARS) } },
                        firstTestTag = "emi_std_unit_months",
                        secondTestTag = "emi_std_unit_years"
                    )
                }

                EmiStyledInputField(
                    label = "Processing Fee (₹ Optional)",
                    value = inputs.processingFee,
                    onValueChange = { raw ->
                        onUpdateInputs { it.copy(processingFee = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)) }
                    },
                    palette = palette,
                    leadingPrefix = "₹",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "emi_std_processing_fee"
                )

                EmiErrorBanner(message = error)

                EmiPrimaryActionsBar(
                    palette = palette,
                    onCalculate = onCalculate,
                    onReset = onReset,
                    onClearAll = onClearAll,
                    calculateTag = "emi_std_calculate_button",
                    resetTag = "emi_std_reset_button",
                    clearTag = "emi_std_clear_button"
                )
            }
        }
    }
}

@Composable
private fun StandardResultsPane(
    result: StandardEmiResult?,
    palette: EmiPalette,
    isExportingPdf: Boolean,
    onCopy: (StandardEmiResult) -> Unit,
    onShare: (StandardEmiResult) -> Unit,
    onDownloadPdf: (StandardEmiResult) -> Unit,
    modifier: Modifier = Modifier
) {
    FreshCardSurface(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val principalShare = if (result != null && result.totalPayment > 0.0) {
                (result.principal / result.totalPayment).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }

            Box(contentAlignment = Alignment.Center) {
                EmiHeroDonut(
                    palette = palette,
                    principalShare = principalShare,
                    hasPayable = result != null,
                    emiDisplay = result?.let { EmiMathEngine.formatInr(it.monthlyEmi) } ?: "₹0",
                    captionTop = "Monthly EMI",
                    captionBottom = result?.let { "${it.tenureMonths} installments" } ?: "Enter loan details",
                    irrActiveBadgeText = if (result != null && result.annualRatePct == 0.0) "0% Interest" else null,
                    valueTestTag = "emi_std_monthly_value"
                )
            }

            if (result != null) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    EmiSummaryLegendRow(
                        dotColor = palette.primaryBlue,
                        label = "Principal Loan Amount",
                        value = EmiMathEngine.formatInr(result.principal, showPaise = true),
                        emphasized = false,
                        palette = palette,
                        valueTestTag = "emi_std_principal_value"
                    )
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                    EmiSummaryLegendRow(
                        dotColor = palette.interestLavender,
                        label = "Total Interest Payable",
                        value = EmiMathEngine.formatInr(result.totalInterest, showPaise = true),
                        emphasized = false,
                        palette = palette,
                        valueTestTag = "emi_std_interest_value"
                    )
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                    EmiSummaryLegendRow(
                        dotColor = null,
                        label = "Total Payment Amount",
                        value = EmiMathEngine.formatInr(result.totalPayment, showPaise = true),
                        emphasized = true,
                        palette = palette,
                        valueTestTag = "emi_std_total_value"
                    )
                    if (result.processingFee > 0.0) {
                        HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                        EmiSummaryLegendRow(
                            dotColor = null,
                            label = "Processing Fee",
                            value = EmiMathEngine.formatInr(result.processingFee, showPaise = true),
                            emphasized = false,
                            palette = palette
                        )
                        HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                        EmiSummaryLegendRow(
                            dotColor = null,
                            label = "Total Outflow incl. Fee",
                            value = EmiMathEngine.formatInr(result.totalOutflowWithFee, showPaise = true),
                            emphasized = true,
                            palette = palette
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Loan Repayment Summary",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "You will pay ${EmiMathEngine.formatInr(result.monthlyEmi, showPaise = true)} per month for ${EmiMathEngine.formatTenureHuman(result.tenureMonths)} at ${EmiMathEngine.formatPercent(result.annualRatePct)} p.a.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                EmiExportActionsRow(
                    isExportingPdf = isExportingPdf,
                    onCopy = { onCopy(result) },
                    onShare = { onShare(result) },
                    onDownloadPdf = { onDownloadPdf(result) }
                )
            } else {
                Text(
                    text = "Enter loan amount, interest rate, and tenure to see live EMI and repayment breakdown.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
