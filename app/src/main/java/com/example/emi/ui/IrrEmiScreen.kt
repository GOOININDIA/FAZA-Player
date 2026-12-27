package com.example.emi.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.emi.model.IrrEmiInputs
import com.example.emi.model.IrrEmiResult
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
internal fun IrrEmiScreen(
    inputs: IrrEmiInputs,
    result: IrrEmiResult?,
    error: String?,
    isExportingPdf: Boolean,
    onUpdateInputs: ((IrrEmiInputs) -> IrrEmiInputs) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onClearAll: () -> Unit,
    onCopy: (IrrEmiResult) -> Unit,
    onShare: (IrrEmiResult) -> Unit,
    onDownloadPdf: (IrrEmiResult) -> Unit,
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
                title = stringResource(R.string.emi_mod_irr_title),
                subtitle = stringResource(R.string.emi_mod_irr_desc),
                onBack = onBack,
                backTestTag = "emi_irr_back_button",
                badgeText = "IRR"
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
                        IrrInputsPane(
                            inputs = inputs,
                            error = error,
                            palette = palette,
                            onUpdateInputs = onUpdateInputs,
                            onCalculate = onCalculate,
                            onReset = onReset,
                            onClearAll = onClearAll,
                            modifier = Modifier.weight(1f)
                        )
                        IrrResultsPane(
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
                    IrrResultsPane(
                        result = result,
                        palette = palette,
                        isExportingPdf = isExportingPdf,
                        onCopy = onCopy,
                        onShare = onShare,
                        onDownloadPdf = onDownloadPdf
                    )
                    IrrInputsPane(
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
                        title = "Cash-Flow Amortization (at Actual IRR)",
                        schedule = result.schedule
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun IrrInputsPane(
    inputs: IrrEmiInputs,
    error: String?,
    palette: EmiPalette,
    onUpdateInputs: ((IrrEmiInputs) -> IrrEmiInputs) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    FreshCardSurface(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FreshSectionLabel(title = "Cash-Flow Inputs")

            EmiStyledInputField(
                label = "Loan Amount (₹)",
                value = inputs.loanAmount,
                onValueChange = { raw ->
                    onUpdateInputs { it.copy(loanAmount = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)) }
                },
                palette = palette,
                leadingPrefix = "₹",
                keyboardType = KeyboardType.Decimal,
                testTag = "emi_irr_loan_amount"
            )

            EmiStyledInputField(
                label = "Monthly EMI (₹)",
                value = inputs.monthlyEmi,
                onValueChange = { raw ->
                    onUpdateInputs { it.copy(monthlyEmi = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)) }
                },
                palette = palette,
                leadingPrefix = "₹",
                keyboardType = KeyboardType.Decimal,
                testTag = "emi_irr_monthly_emi"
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
                    testTag = "emi_irr_tenure",
                    modifier = Modifier.weight(1f)
                )
                EmiSegmentedUnitToggle(
                    firstLabel = "Mo",
                    secondLabel = "Yr",
                    isFirstSelected = inputs.tenureUnit == TenureUnit.MONTHS,
                    palette = palette,
                    onSelectFirst = { onUpdateInputs { it.copy(tenureUnit = TenureUnit.MONTHS) } },
                    onSelectSecond = { onUpdateInputs { it.copy(tenureUnit = TenureUnit.YEARS) } },
                    firstTestTag = "emi_irr_unit_months",
                    secondTestTag = "emi_irr_unit_years"
                )
            }

            EmiStyledInputField(
                label = "Processing Fee (₹)",
                value = inputs.processingFee,
                onValueChange = { raw ->
                    onUpdateInputs { it.copy(processingFee = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)) }
                },
                palette = palette,
                leadingPrefix = "₹",
                keyboardType = KeyboardType.Decimal,
                testTag = "emi_irr_processing_fee"
            )

            EmiStyledInputField(
                label = "Advance EMI (₹ Optional)",
                value = inputs.advanceEmi,
                onValueChange = { raw ->
                    onUpdateInputs { it.copy(advanceEmi = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)) }
                },
                palette = palette,
                leadingPrefix = "₹",
                keyboardType = KeyboardType.Decimal,
                testTag = "emi_irr_advance_emi"
            )

            EmiStyledInputField(
                label = "Other Charges (₹ Optional)",
                value = inputs.otherCharges,
                onValueChange = { raw ->
                    onUpdateInputs { it.copy(otherCharges = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)) }
                },
                palette = palette,
                leadingPrefix = "₹",
                keyboardType = KeyboardType.Decimal,
                testTag = "emi_irr_other_charges"
            )

            EmiErrorBanner(message = error)

            EmiPrimaryActionsBar(
                palette = palette,
                onCalculate = onCalculate,
                onReset = onReset,
                onClearAll = onClearAll,
                calculateTag = "emi_irr_calculate_button",
                resetTag = "emi_irr_reset_button",
                clearTag = "emi_irr_clear_button"
            )
        }
    }
}

@Composable
private fun IrrResultsPane(
    result: IrrEmiResult?,
    palette: EmiPalette,
    isExportingPdf: Boolean,
    onCopy: (IrrEmiResult) -> Unit,
    onShare: (IrrEmiResult) -> Unit,
    onDownloadPdf: (IrrEmiResult) -> Unit,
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
            val principalShare = if (result != null && (result.netDisbursed + result.totalInterest.coerceAtLeast(0.0)) > 0.0) {
                (result.netDisbursed / (result.netDisbursed + result.totalInterest.coerceAtLeast(0.0))).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }

            Box(contentAlignment = Alignment.Center) {
                EmiHeroDonut(
                    palette = palette,
                    principalShare = principalShare,
                    hasPayable = result != null,
                    emiDisplay = result?.let { EmiMathEngine.formatPercent(it.annualizedIrrPct) } ?: "0.00%",
                    captionTop = "Annualized IRR",
                    captionBottom = result?.let { "Monthly ${EmiMathEngine.formatPercent(it.monthlyIrrPct, 3)}" } ?: "Enter cash flows",
                    irrActiveBadgeText = "Effective p.a.",
                    valueTestTag = "emi_irr_annual_value"
                )
            }

            if (result != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EmiMetricTile(
                        label = "Monthly IRR",
                        value = EmiMathEngine.formatPercent(result.monthlyIrrPct, decimals = 3),
                        accented = true,
                        modifier = Modifier.weight(1f)
                    )
                    EmiMetricTile(
                        label = "Effective APY",
                        value = EmiMathEngine.formatPercent(result.effectiveAnnualAprPct),
                        accented = false,
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    EmiSummaryLegendRow(
                        dotColor = palette.primaryBlue,
                        label = "Net Disbursed (Month 0)",
                        value = EmiMathEngine.formatInr(result.netDisbursed, showPaise = true),
                        emphasized = false,
                        palette = palette,
                        valueTestTag = "emi_irr_net_disbursed_value"
                    )
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                    EmiSummaryLegendRow(
                        dotColor = palette.interestLavender,
                        label = "Total Interest / Cost",
                        value = EmiMathEngine.formatInr(result.totalInterest, showPaise = true),
                        emphasized = false,
                        palette = palette,
                        valueTestTag = "emi_irr_interest_value"
                    )
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                    EmiSummaryLegendRow(
                        dotColor = null,
                        label = "Total Repayment Amount",
                        value = EmiMathEngine.formatInr(result.totalRepayment, showPaise = true),
                        emphasized = true,
                        palette = palette,
                        valueTestTag = "emi_irr_total_value"
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = result.cashFlowSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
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
                    text = "Enter loan amount, monthly EMI, tenure, and upfront charges to compute exact cash-flow IRR.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
