package com.example.emi.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.emi.engine.EmiMathEngine
import com.example.emi.model.IrrEmiInputs
import com.example.emi.model.IrrEmiResult
import com.example.emi.model.IrrLoanCategory
import com.example.emi.model.IrrSolveMode
import com.example.emi.model.TenureUnit
import com.example.ui.components.EmiPalette
import com.example.ui.components.EmiSegmentedUnitToggle
import com.example.ui.components.EmiStyledInputField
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
    onSelectCategory: (IrrLoanCategory) -> Unit,
    onSetSolveMode: (IrrSolveMode) -> Unit,
    onProductPriceChange: (String) -> Unit,
    onDownPaymentChange: (String) -> Unit,
    onLoanAmountChange: (String) -> Unit,
    onMonthlyEmiChange: (String) -> Unit,
    onInterestRateChange: (String) -> Unit,
    onChargeChange: (processingFee: String?, advanceEmi: String?, otherCharges: String?) -> Unit,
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
    var showHowToUseSheet by rememberSaveable { mutableStateOf(false) }

    if (showHowToUseSheet) {
        IrrHowToUseBottomSheet(onDismiss = { showHowToUseSheet = false })
    }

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
                subtitle = "${inputs.category.label} • Cash-Flow IRR & LTV",
                onBack = onBack,
                backTestTag = "emi_irr_back_button",
                badgeText = "IRR",
                trailingContent = {
                    IrrHowToUseHeaderButton(onClick = { showHowToUseSheet = true })
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                IrrLoanCategorySelector(
                    selectedCategory = inputs.category,
                    onSelectCategory = onSelectCategory,
                    isWideLayout = isWide
                )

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
                            onSetSolveMode = onSetSolveMode,
                            onProductPriceChange = onProductPriceChange,
                            onDownPaymentChange = onDownPaymentChange,
                            onLoanAmountChange = onLoanAmountChange,
                            onMonthlyEmiChange = onMonthlyEmiChange,
                            onInterestRateChange = onInterestRateChange,
                            onChargeChange = onChargeChange,
                            onUpdateInputs = onUpdateInputs,
                            onCalculate = onCalculate,
                            onReset = onReset,
                            onClearAll = onClearAll,
                            modifier = Modifier.weight(1f)
                        )
                        IrrResultsContainer(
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
                    IrrResultsContainer(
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
                        onSetSolveMode = onSetSolveMode,
                        onProductPriceChange = onProductPriceChange,
                        onDownPaymentChange = onDownPaymentChange,
                        onLoanAmountChange = onLoanAmountChange,
                        onMonthlyEmiChange = onMonthlyEmiChange,
                        onInterestRateChange = onInterestRateChange,
                        onChargeChange = onChargeChange,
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

                IrrHowToUseCard()

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun IrrResultsContainer(
    result: IrrEmiResult?,
    palette: EmiPalette,
    isExportingPdf: Boolean,
    onCopy: (IrrEmiResult) -> Unit,
    onShare: (IrrEmiResult) -> Unit,
    onDownloadPdf: (IrrEmiResult) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = result,
        transitionSpec = {
            (fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 16 }) togetherWith
                fadeOut(tween(150))
        },
        label = "irr_result_transition",
        modifier = modifier
    ) { activeResult ->
        if (activeResult != null) {
            IrrSummaryBreakdownCard(
                result = activeResult,
                palette = palette,
                isExportingPdf = isExportingPdf,
                onCopy = onCopy,
                onShare = onShare,
                onDownloadPdf = onDownloadPdf
            )
        } else {
            FreshCardSurface {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Ready to Calculate IRR",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Enter product / vehicle price, down payment or loan amount, tenure, and EMI or interest rate to calculate exact cash-flow IRR and LTV.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun IrrInputsPane(
    inputs: IrrEmiInputs,
    error: String?,
    palette: EmiPalette,
    onSetSolveMode: (IrrSolveMode) -> Unit,
    onProductPriceChange: (String) -> Unit,
    onDownPaymentChange: (String) -> Unit,
    onLoanAmountChange: (String) -> Unit,
    onMonthlyEmiChange: (String) -> Unit,
    onInterestRateChange: (String) -> Unit,
    onChargeChange: (processingFee: String?, advanceEmi: String?, otherCharges: String?) -> Unit,
    onUpdateInputs: ((IrrEmiInputs) -> IrrEmiInputs) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvanceEmi by rememberSaveable { mutableStateOf(false) }

    FreshCardSurface(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedContent(
                targetState = inputs.category,
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 12 }) togetherWith
                        (fadeOut(tween(130)) + slideOutVertically(tween(130)) { -it / 12 })
                },
                label = "irr_category_inputs_header"
            ) { category ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FreshSectionLabel(title = "${category.label} Details")

                    if (category == IrrLoanCategory.OTHER) {
                        IrrTextInputField(
                            label = "Custom Loan Name",
                            value = inputs.customLoanName,
                            placeholder = category.detailPlaceholder,
                            onValueChange = { text -> onUpdateInputs { it.copy(customLoanName = text.take(40)) } },
                            testTag = "emi_irr_custom_loan_name"
                        )
                    } else {
                        IrrTextInputField(
                            label = category.detailLabel,
                            value = inputs.itemDetail,
                            placeholder = category.detailPlaceholder,
                            onValueChange = { text -> onUpdateInputs { it.copy(itemDetail = text.take(40)) } },
                            testTag = "emi_irr_item_detail"
                        )
                    }
                }
            }

            EmiStyledInputField(
                label = inputs.category.priceLabel,
                value = inputs.productPrice,
                onValueChange = onProductPriceChange,
                palette = palette,
                leadingPrefix = "₹",
                keyboardType = KeyboardType.Decimal,
                testTag = "emi_irr_product_price"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmiStyledInputField(
                    label = "Down Payment (₹)",
                    value = inputs.downPayment,
                    onValueChange = onDownPaymentChange,
                    palette = palette,
                    leadingPrefix = "₹",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "emi_irr_down_payment",
                    modifier = Modifier.weight(1f)
                )
                EmiStyledInputField(
                    label = "Loan Amount (₹)",
                    value = inputs.loanAmount,
                    onValueChange = onLoanAmountChange,
                    palette = palette,
                    leadingPrefix = "₹",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "emi_irr_loan_amount",
                    modifier = Modifier.weight(1f)
                )
            }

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
                        onUpdateInputs {
                            it.copy(tenure = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = maxDec, maxLength = 6))
                        }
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Calculate Using",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IrrSolveModeToggle(
                    selectedMode = inputs.solveMode,
                    onSelectMode = onSetSolveMode
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmiStyledInputField(
                    label = "Monthly EMI (₹)",
                    value = inputs.monthlyEmi,
                    onValueChange = onMonthlyEmiChange,
                    palette = palette,
                    leadingPrefix = "₹",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "emi_irr_monthly_emi",
                    modifier = Modifier.weight(1f)
                )
                EmiStyledInputField(
                    label = "Interest Rate (%)",
                    value = inputs.interestRate,
                    onValueChange = onInterestRateChange,
                    palette = palette,
                    trailingSuffixBadge = "%",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "emi_irr_interest_rate",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmiStyledInputField(
                    label = "Processing Fee (₹)",
                    value = inputs.processingFee,
                    onValueChange = { raw -> onChargeChange(raw, null, null) },
                    palette = palette,
                    leadingPrefix = "₹",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "emi_irr_processing_fee",
                    modifier = Modifier.weight(1f)
                )
                EmiStyledInputField(
                    label = "Additional Charges",
                    value = inputs.otherCharges,
                    onValueChange = { raw -> onChargeChange(null, null, raw) },
                    palette = palette,
                    leadingPrefix = "₹",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "emi_irr_other_charges",
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Includes: ${inputs.category.chargesHint} (auto-included in Down Payment & IRR cash flows)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TextButton(
                onClick = { showAdvanceEmi = !showAdvanceEmi },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("emi_irr_toggle_advance_emi")
            ) {
                Icon(
                    imageVector = if (showAdvanceEmi) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (showAdvanceEmi) "Hide Advance EMI" else "Add Advance EMI (Optional)"
                )
            }

            AnimatedVisibility(visible = showAdvanceEmi || inputs.advanceEmi.toDoubleOrNull().let { it != null && it > 0.0 }) {
                EmiStyledInputField(
                    label = "Advance EMI (₹ Optional)",
                    value = inputs.advanceEmi,
                    onValueChange = { raw -> onChargeChange(null, raw, null) },
                    palette = palette,
                    leadingPrefix = "₹",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "emi_irr_advance_emi"
                )
            }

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
private fun IrrTextInputField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = cs.onSurfaceVariant
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant.copy(alpha = 0.65f)
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = cs.primary,
                unfocusedBorderColor = cs.outlineVariant,
                focusedContainerColor = cs.surfaceContainerLowest,
                unfocusedContainerColor = cs.surfaceContainerLowest
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}
