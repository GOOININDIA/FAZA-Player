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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.emi.engine.EmiMathEngine
import com.example.emi.model.FlatReducingInputs
import com.example.emi.model.FlatReducingMode
import com.example.emi.model.FlatReducingResult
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
internal fun FlatReducingEmiScreen(
    inputs: FlatReducingInputs,
    result: FlatReducingResult?,
    error: String?,
    isExportingPdf: Boolean,
    onSelectMode: (FlatReducingMode) -> Unit,
    onUpdateInputs: ((FlatReducingInputs) -> FlatReducingInputs) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onClearAll: () -> Unit,
    onCopy: (FlatReducingResult) -> Unit,
    onShare: (FlatReducingResult) -> Unit,
    onDownloadPdf: (FlatReducingResult) -> Unit,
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
                title = stringResource(R.string.emi_mod_flat_reducing_title),
                subtitle = stringResource(R.string.emi_mod_flat_reducing_desc),
                onBack = onBack,
                backTestTag = "emi_fr_back_button",
                badgeText = if (inputs.mode == FlatReducingMode.FLAT) "FLAT" else "RED"
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mode Toggle Tabs (Flat Rate vs Reducing Balance)
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emi_fr_mode_toggle")
                ) {
                    FlatReducingMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = inputs.mode == mode,
                            onClick = { onSelectMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = FlatReducingMode.entries.size
                            ),
                            modifier = Modifier.testTag(
                                if (mode == FlatReducingMode.FLAT) "emi_fr_tab_flat" else "emi_fr_tab_reducing"
                            )
                        ) {
                            Text(
                                text = mode.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        FlatReducingInputsPane(
                            inputs = inputs,
                            error = error,
                            palette = palette,
                            onUpdateInputs = onUpdateInputs,
                            onCalculate = onCalculate,
                            onReset = onReset,
                            onClearAll = onClearAll,
                            modifier = Modifier.weight(1f)
                        )
                        FlatReducingResultsPane(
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
                    FlatReducingResultsPane(
                        result = result,
                        palette = palette,
                        isExportingPdf = isExportingPdf,
                        onCopy = onCopy,
                        onShare = onShare,
                        onDownloadPdf = onDownloadPdf
                    )
                    FlatReducingInputsPane(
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
                        title = "${result.mode.label} Monthly Schedule",
                        schedule = result.schedule
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun FlatReducingInputsPane(
    inputs: FlatReducingInputs,
    error: String?,
    palette: EmiPalette,
    onUpdateInputs: ((FlatReducingInputs) -> FlatReducingInputs) -> Unit,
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
            FreshSectionLabel(title = "${inputs.mode.label} Inputs")

            EmiStyledInputField(
                label = "Loan Amount (₹)",
                value = inputs.loanAmount,
                onValueChange = { raw ->
                    onUpdateInputs { it.copy(loanAmount = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)) }
                },
                palette = palette,
                leadingPrefix = "₹",
                keyboardType = KeyboardType.Decimal,
                testTag = "emi_fr_loan_amount"
            )

            EmiStyledInputField(
                label = if (inputs.mode == FlatReducingMode.FLAT) {
                    "Flat Interest Rate (%)"
                } else {
                    "Annual Interest Rate (%)"
                },
                value = inputs.rate,
                onValueChange = { raw ->
                    onUpdateInputs { it.copy(rate = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 3, maxLength = 7)) }
                },
                palette = palette,
                trailingSuffixBadge = "%",
                keyboardType = KeyboardType.Decimal,
                testTag = "emi_fr_rate"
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
                    testTag = "emi_fr_tenure",
                    modifier = Modifier.weight(1f)
                )
                EmiSegmentedUnitToggle(
                    firstLabel = "Mo",
                    secondLabel = "Yr",
                    isFirstSelected = inputs.tenureUnit == TenureUnit.MONTHS,
                    palette = palette,
                    onSelectFirst = { onUpdateInputs { it.copy(tenureUnit = TenureUnit.MONTHS) } },
                    onSelectSecond = { onUpdateInputs { it.copy(tenureUnit = TenureUnit.YEARS) } },
                    firstTestTag = "emi_fr_unit_months",
                    secondTestTag = "emi_fr_unit_years"
                )
            }

            EmiErrorBanner(message = error)

            EmiPrimaryActionsBar(
                palette = palette,
                onCalculate = onCalculate,
                onReset = onReset,
                onClearAll = onClearAll,
                calculateTag = "emi_fr_calculate_button",
                resetTag = "emi_fr_reset_button",
                clearTag = "emi_fr_clear_button"
            )
        }
    }
}

@Composable
private fun FlatReducingResultsPane(
    result: FlatReducingResult?,
    palette: EmiPalette,
    isExportingPdf: Boolean,
    onCopy: (FlatReducingResult) -> Unit,
    onShare: (FlatReducingResult) -> Unit,
    onDownloadPdf: (FlatReducingResult) -> Unit,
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
            val principalShare = if (result != null && result.totalRepayment > 0.0) {
                (result.principal / result.totalRepayment).toFloat().coerceIn(0f, 1f)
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
                    captionBottom = result?.mode?.label ?: "Select mode",
                    irrActiveBadgeText = result?.equivalentOtherRatePct?.let {
                        if (result.mode == FlatReducingMode.FLAT) "≈ ${EmiMathEngine.formatPercent(it)} red."
                        else "≈ ${EmiMathEngine.formatPercent(it)} flat"
                    },
                    valueTestTag = "emi_fr_monthly_value"
                )
            }

            if (result != null) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    EmiSummaryLegendRow(
                        dotColor = palette.primaryBlue,
                        label = "Principal Loan Amount",
                        value = EmiMathEngine.formatInr(result.principal, showPaise = true),
                        emphasized = false,
                        palette = palette
                    )
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                    EmiSummaryLegendRow(
                        dotColor = palette.interestLavender,
                        label = "Total Interest",
                        value = EmiMathEngine.formatInr(result.totalInterest, showPaise = true),
                        emphasized = false,
                        palette = palette,
                        valueTestTag = "emi_fr_interest_value"
                    )
                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                    EmiSummaryLegendRow(
                        dotColor = null,
                        label = "Total Repayment",
                        value = EmiMathEngine.formatInr(result.totalRepayment, showPaise = true),
                        emphasized = true,
                        palette = palette,
                        valueTestTag = "emi_fr_total_value"
                    )
                }

                if (result.equivalentOtherRatePct != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = result.equivalentOtherRateLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = EmiMathEngine.formatPercent(result.equivalentOtherRatePct),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                EmiExportActionsRow(
                    isExportingPdf = isExportingPdf,
                    onCopy = { onCopy(result) },
                    onShare = { onShare(result) },
                    onDownloadPdf = { onDownloadPdf(result) }
                )
            } else {
                Text(
                    text = "Switch between Flat Rate and Reducing Balance above and enter loan details to compare.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
