package com.example.emi.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.emi.engine.CalcOutcome
import com.example.emi.engine.EmiMathEngine
import com.example.emi.engine.EmiPdfExporter
import com.example.emi.engine.EmiPdfReport
import com.example.emi.model.EmiModuleUiState
import com.example.emi.model.EmiRoute
import com.example.emi.model.FlatReducingInputs
import com.example.emi.model.FlatReducingMode
import com.example.emi.model.FlatReducingResult
import com.example.emi.model.IrrEmiInputs
import com.example.emi.model.IrrEmiResult
import com.example.emi.model.IrrLoanCategory
import com.example.emi.model.IrrPriceAnchor
import com.example.emi.model.IrrSolveMode
import com.example.emi.model.StandardEmiInputs
import com.example.emi.model.StandardEmiResult
import com.example.emi.model.TenureUnit
import kotlin.math.abs
import kotlin.math.roundToLong
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class EmiCalculatorViewModel @Inject constructor(
    application: Application
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(EmiModuleUiState())
    val uiState: StateFlow<EmiModuleUiState> = _uiState.asStateFlow()

    init {
        recomputeStandard(_uiState.value.standardInputs)
        recomputeIrr(_uiState.value.irrInputs)
        recomputeFlatReducing(_uiState.value.flatReducingInputs)
    }

    // ---- Navigation ----

    fun openRoute(route: EmiRoute) {
        _uiState.update { it.copy(currentRoute = route) }
    }

    fun navigateBack(): Boolean {
        return if (_uiState.value.currentRoute != EmiRoute.MENU) {
            _uiState.update { it.copy(currentRoute = EmiRoute.MENU) }
            true
        } else {
            false
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    // ---- Standard EMI ----

    fun updateStandardInputs(transform: (StandardEmiInputs) -> StandardEmiInputs) {
        val next = transform(_uiState.value.standardInputs)
        recomputeStandard(next)
    }

    fun calculateStandardExplicit() {
        val outcome = evaluateStandard(_uiState.value.standardInputs)
        when (outcome) {
            is CalcOutcome.Success -> _uiState.update {
                it.copy(
                    standardResult = outcome.value,
                    standardError = null,
                    statusMessage = "EMI calculated: ${EmiMathEngine.formatInr(outcome.value.monthlyEmi, showPaise = true)}/mo"
                )
            }
            is CalcOutcome.Error -> _uiState.update {
                it.copy(standardResult = null, standardError = outcome.message, statusMessage = outcome.message)
            }
        }
    }

    fun resetStandard() {
        recomputeStandard(StandardEmiInputs())
        _uiState.update { it.copy(statusMessage = "Standard EMI reset to defaults") }
    }

    fun clearStandard() {
        val cleared = StandardEmiInputs(
            loanAmount = "",
            annualRate = "",
            tenure = "",
            tenureUnit = TenureUnit.YEARS,
            processingFee = ""
        )
        _uiState.update {
            it.copy(
                standardInputs = cleared,
                standardResult = null,
                standardError = null,
                statusMessage = "Cleared all fields"
            )
        }
    }

    private fun recomputeStandard(inputs: StandardEmiInputs) {
        val allBlank = inputs.loanAmount.isBlank() && inputs.tenure.isBlank()
        if (allBlank) {
            _uiState.update { it.copy(standardInputs = inputs, standardResult = null, standardError = null) }
            return
        }
        when (val outcome = evaluateStandard(inputs)) {
            is CalcOutcome.Success -> _uiState.update {
                it.copy(standardInputs = inputs, standardResult = outcome.value, standardError = null)
            }
            is CalcOutcome.Error -> _uiState.update {
                it.copy(standardInputs = inputs, standardResult = null, standardError = outcome.message)
            }
        }
    }

    private fun evaluateStandard(inputs: StandardEmiInputs): CalcOutcome<StandardEmiResult> =
        EmiMathEngine.calculateStandardEmi(
            loanAmountText = inputs.loanAmount,
            annualRateText = inputs.annualRate,
            tenureText = inputs.tenure,
            tenureUnit = inputs.tenureUnit,
            processingFeeText = inputs.processingFee
        )

    // ---- IRR Rate EMI (Multi-Category) ----

    fun selectIrrCategory(category: IrrLoanCategory) {
        val current = _uiState.value.irrInputs
        if (current.category == category) return
        val next = IrrEmiInputs.defaultsFor(category)
        recomputeIrr(next)
    }

    fun updateIrrInputs(transform: (IrrEmiInputs) -> IrrEmiInputs) {
        val next = transform(_uiState.value.irrInputs)
        recomputeIrr(next)
    }

    fun setIrrSolveMode(mode: IrrSolveMode) {
        val current = _uiState.value.irrInputs
        if (current.solveMode == mode) return
        val result = _uiState.value.irrResult
        val next = when (mode) {
            IrrSolveMode.FROM_EMI -> current.copy(
                solveMode = mode,
                monthlyEmi = result?.monthlyEmi?.let(::formatCompactNumber) ?: current.monthlyEmi
            )
            IrrSolveMode.FROM_RATE -> current.copy(
                solveMode = mode,
                interestRate = result?.nominalRatePct?.let { formatFixedDecimals(it, 2) } ?: current.interestRate
            )
        }
        recomputeIrr(next)
    }

    fun onIrrProductPriceChanged(raw: String) {
        val sanitized = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)
        val cur = _uiState.value.irrInputs
        val price = EmiMathEngine.parseDoubleOrNull(sanitized)
        val fees = totalUpfrontCharges(cur)
        val next = when {
            price == null || price <= 0.0 -> cur.copy(productPrice = sanitized)
            cur.priceAnchor == IrrPriceAnchor.DOWN_PAYMENT -> {
                val dp = EmiMathEngine.parseDoubleOrNull(cur.downPayment) ?: 0.0
                val margin = (dp - fees).coerceAtLeast(0.0)
                val derivedLoan = (price - margin).coerceAtLeast(0.0)
                cur.copy(
                    productPrice = sanitized,
                    loanAmount = formatCompactNumber(derivedLoan)
                )
            }
            else -> {
                val loan = EmiMathEngine.parseDoubleOrNull(cur.loanAmount) ?: 0.0
                val margin = (price - loan).coerceAtLeast(0.0)
                val derivedDp = margin + fees
                cur.copy(
                    productPrice = sanitized,
                    downPayment = formatCompactNumber(derivedDp)
                )
            }
        }
        recomputeIrr(next)
    }

    fun onIrrDownPaymentChanged(raw: String) {
        val sanitized = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)
        val cur = _uiState.value.irrInputs
        val price = EmiMathEngine.parseDoubleOrNull(cur.productPrice)
        val dp = EmiMathEngine.parseDoubleOrNull(sanitized)
        val fees = totalUpfrontCharges(cur)
        val next = if (price != null && price > 0.0 && dp != null) {
            val margin = (dp - fees).coerceAtLeast(0.0)
            val derivedLoan = (price - margin).coerceAtLeast(0.0)
            cur.copy(
                downPayment = sanitized,
                loanAmount = formatCompactNumber(derivedLoan),
                priceAnchor = IrrPriceAnchor.DOWN_PAYMENT
            )
        } else {
            cur.copy(downPayment = sanitized, priceAnchor = IrrPriceAnchor.DOWN_PAYMENT)
        }
        recomputeIrr(next)
    }

    fun onIrrLoanAmountChanged(raw: String) {
        val sanitized = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)
        val cur = _uiState.value.irrInputs
        val price = EmiMathEngine.parseDoubleOrNull(cur.productPrice)
        val loan = EmiMathEngine.parseDoubleOrNull(sanitized)
        val fees = totalUpfrontCharges(cur)
        val next = if (price != null && price > 0.0 && loan != null) {
            val margin = (price - loan).coerceAtLeast(0.0)
            cur.copy(
                loanAmount = sanitized,
                downPayment = formatCompactNumber(margin + fees),
                priceAnchor = IrrPriceAnchor.LOAN_AMOUNT
            )
        } else {
            cur.copy(loanAmount = sanitized, priceAnchor = IrrPriceAnchor.LOAN_AMOUNT)
        }
        recomputeIrr(next)
    }

    fun onIrrMonthlyEmiChanged(raw: String) {
        val sanitized = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2)
        val next = _uiState.value.irrInputs.copy(
            monthlyEmi = sanitized,
            solveMode = IrrSolveMode.FROM_EMI
        )
        recomputeIrr(next)
    }

    fun onIrrInterestRateChanged(raw: String) {
        val sanitized = EmiMathEngine.sanitizeDecimalInput(raw, maxDecimals = 2, maxLength = 6)
        val next = _uiState.value.irrInputs.copy(
            interestRate = sanitized,
            solveMode = IrrSolveMode.FROM_RATE
        )
        recomputeIrr(next)
    }

    fun onIrrChargeChanged(
        processingFee: String? = null,
        advanceEmi: String? = null,
        otherCharges: String? = null
    ) {
        val cur = _uiState.value.irrInputs
        val updated = cur.copy(
            processingFee = processingFee?.let { EmiMathEngine.sanitizeDecimalInput(it, maxDecimals = 2) } ?: cur.processingFee,
            advanceEmi = advanceEmi?.let { EmiMathEngine.sanitizeDecimalInput(it, maxDecimals = 2) } ?: cur.advanceEmi,
            otherCharges = otherCharges?.let { EmiMathEngine.sanitizeDecimalInput(it, maxDecimals = 2) } ?: cur.otherCharges
        )
        val price = EmiMathEngine.parseDoubleOrNull(updated.productPrice)
        val fees = totalUpfrontCharges(updated)
        val synced = if (price != null && price > 0.0) {
            if (updated.priceAnchor == IrrPriceAnchor.DOWN_PAYMENT) {
                val dp = EmiMathEngine.parseDoubleOrNull(updated.downPayment) ?: 0.0
                val margin = (dp - fees).coerceAtLeast(0.0)
                updated.copy(loanAmount = formatCompactNumber((price - margin).coerceAtLeast(0.0)))
            } else {
                val loan = EmiMathEngine.parseDoubleOrNull(updated.loanAmount) ?: 0.0
                val margin = (price - loan).coerceAtLeast(0.0)
                updated.copy(downPayment = formatCompactNumber(margin + fees))
            }
        } else {
            updated
        }
        recomputeIrr(synced)
    }

    fun calculateIrrExplicit() {
        val outcome = evaluateIrr(_uiState.value.irrInputs)
        when (outcome) {
            is CalcOutcome.Success -> {
                val r = outcome.value
                _uiState.update {
                    it.copy(
                        irrInputs = syncDerivedFieldsAfterSolve(it.irrInputs, r),
                        irrResult = r,
                        irrError = null,
                        statusMessage = "${r.categoryDisplayName}: IRR ${EmiMathEngine.formatPercent(r.annualizedIrrPct)} • LTV ${EmiMathEngine.formatPercent(r.ltvPct, 0)}"
                    )
                }
            }
            is CalcOutcome.Error -> _uiState.update {
                it.copy(irrResult = null, irrError = outcome.message, statusMessage = outcome.message)
            }
        }
    }

    fun resetIrr() {
        val category = _uiState.value.irrInputs.category
        recomputeIrr(IrrEmiInputs.defaultsFor(category))
        _uiState.update { it.copy(statusMessage = "${category.label} reset to defaults") }
    }

    fun clearIrr() {
        val category = _uiState.value.irrInputs.category
        val cleared = IrrEmiInputs(
            category = category,
            customLoanName = "",
            itemDetail = "",
            productPrice = "",
            downPayment = "",
            loanAmount = "",
            tenure = "",
            tenureUnit = TenureUnit.MONTHS,
            monthlyEmi = "",
            interestRate = "",
            processingFee = "",
            advanceEmi = "",
            otherCharges = "",
            solveMode = IrrSolveMode.FROM_EMI,
            priceAnchor = IrrPriceAnchor.LOAN_AMOUNT
        )
        _uiState.update {
            it.copy(
                irrInputs = cleared,
                irrResult = null,
                irrError = null,
                statusMessage = "Cleared all fields"
            )
        }
    }

    private fun recomputeIrr(inputs: IrrEmiInputs) {
        val allBlank = inputs.productPrice.isBlank() &&
            inputs.loanAmount.isBlank() &&
            inputs.monthlyEmi.isBlank() &&
            inputs.tenure.isBlank()
        if (allBlank) {
            _uiState.update { it.copy(irrInputs = inputs, irrResult = null, irrError = null) }
            return
        }
        when (val outcome = evaluateIrr(inputs)) {
            is CalcOutcome.Success -> {
                val r = outcome.value
                _uiState.update {
                    it.copy(
                        irrInputs = syncDerivedFieldsAfterSolve(inputs, r),
                        irrResult = r,
                        irrError = null
                    )
                }
            }
            is CalcOutcome.Error -> _uiState.update {
                it.copy(irrInputs = inputs, irrResult = null, irrError = outcome.message)
            }
        }
    }

    private fun syncDerivedFieldsAfterSolve(inputs: IrrEmiInputs, r: IrrEmiResult): IrrEmiInputs =
        when (inputs.solveMode) {
            IrrSolveMode.FROM_EMI -> inputs.copy(
                interestRate = formatFixedDecimals(r.nominalRatePct ?: r.annualizedIrrPct, 2)
            )
            IrrSolveMode.FROM_RATE -> inputs.copy(
                monthlyEmi = formatCompactNumber(r.monthlyEmi)
            )
        }

    private fun evaluateIrr(inputs: IrrEmiInputs): CalcOutcome<IrrEmiResult> =
        EmiMathEngine.calculateCategoryIrrEmi(
            category = inputs.category,
            customLoanName = inputs.customLoanName,
            itemDetail = inputs.itemDetail,
            productPriceText = inputs.productPrice,
            loanAmountText = inputs.loanAmount,
            tenureText = inputs.tenure,
            tenureUnit = inputs.tenureUnit,
            monthlyEmiText = inputs.monthlyEmi,
            interestRateText = inputs.interestRate,
            solveMode = inputs.solveMode,
            processingFeeText = inputs.processingFee,
            advanceEmiText = inputs.advanceEmi,
            otherChargesText = inputs.otherCharges
        )

    private fun totalUpfrontCharges(inputs: IrrEmiInputs): Double {
        val fee = EmiMathEngine.parseDoubleOrNull(inputs.processingFee) ?: 0.0
        val adv = EmiMathEngine.parseDoubleOrNull(inputs.advanceEmi) ?: 0.0
        val other = EmiMathEngine.parseDoubleOrNull(inputs.otherCharges) ?: 0.0
        return fee + adv + other
    }

    private fun formatCompactNumber(value: Double): String {
        if (!value.isFinite() || value <= 0.0) return "0"
        val rounded = value.roundToLong()
        return if (abs(value - rounded) < 0.01) {
            rounded.toString()
        } else {
            formatFixedDecimals(value, 2)
        }
    }

    private fun formatFixedDecimals(value: Double, decimals: Int): String {
        if (!value.isFinite()) return "0"
        return String.format(java.util.Locale.US, "%.${decimals}f", value)
            .trimEnd('0')
            .trimEnd('.')
            .ifBlank { "0" }
    }

    // ---- Flat / Reducing EMI ----

    fun updateFlatReducingInputs(transform: (FlatReducingInputs) -> FlatReducingInputs) {
        val next = transform(_uiState.value.flatReducingInputs)
        recomputeFlatReducing(next)
    }

    fun setFlatReducingMode(mode: FlatReducingMode) {
        updateFlatReducingInputs { it.copy(mode = mode) }
    }

    fun calculateFlatReducingExplicit() {
        val outcome = evaluateFlatReducing(_uiState.value.flatReducingInputs)
        when (outcome) {
            is CalcOutcome.Success -> _uiState.update {
                it.copy(
                    flatReducingResult = outcome.value,
                    flatReducingError = null,
                    statusMessage = "${outcome.value.mode.label} EMI: ${EmiMathEngine.formatInr(outcome.value.monthlyEmi, showPaise = true)}/mo"
                )
            }
            is CalcOutcome.Error -> _uiState.update {
                it.copy(flatReducingResult = null, flatReducingError = outcome.message, statusMessage = outcome.message)
            }
        }
    }

    fun resetFlatReducing() {
        val currentMode = _uiState.value.flatReducingInputs.mode
        recomputeFlatReducing(FlatReducingInputs(mode = currentMode))
        _uiState.update { it.copy(statusMessage = "Flat / Reducing calculator reset") }
    }

    fun clearFlatReducing() {
        val currentMode = _uiState.value.flatReducingInputs.mode
        val cleared = FlatReducingInputs(
            mode = currentMode,
            loanAmount = "",
            rate = "",
            tenure = "",
            tenureUnit = TenureUnit.YEARS
        )
        _uiState.update {
            it.copy(
                flatReducingInputs = cleared,
                flatReducingResult = null,
                flatReducingError = null,
                statusMessage = "Cleared all fields"
            )
        }
    }

    private fun recomputeFlatReducing(inputs: FlatReducingInputs) {
        val allBlank = inputs.loanAmount.isBlank() && inputs.tenure.isBlank()
        if (allBlank) {
            _uiState.update { it.copy(flatReducingInputs = inputs, flatReducingResult = null, flatReducingError = null) }
            return
        }
        when (val outcome = evaluateFlatReducing(inputs)) {
            is CalcOutcome.Success -> _uiState.update {
                it.copy(flatReducingInputs = inputs, flatReducingResult = outcome.value, flatReducingError = null)
            }
            is CalcOutcome.Error -> _uiState.update {
                it.copy(flatReducingInputs = inputs, flatReducingResult = null, flatReducingError = outcome.message)
            }
        }
    }

    private fun evaluateFlatReducing(inputs: FlatReducingInputs): CalcOutcome<FlatReducingResult> =
        EmiMathEngine.calculateFlatReducingEmi(
            loanAmountText = inputs.loanAmount,
            rateText = inputs.rate,
            tenureText = inputs.tenure,
            tenureUnit = inputs.tenureUnit,
            mode = inputs.mode
        )

    // ---- Copy, Share & PDF Export ----

    fun copySummary(context: Context, label: String, text: String) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            _uiState.update { it.copy(statusMessage = "Copied summary to clipboard") }
        }.onFailure {
            _uiState.update { it.copy(statusMessage = "Could not copy summary") }
        }
    }

    fun shareSummary(context: Context, title: String, text: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            _uiState.update { it.copy(statusMessage = "No app available to share") }
        }
    }

    fun exportPdf(context: Context, report: EmiPdfReport, saveToDownloads: Boolean = true) {
        if (_uiState.value.isExportingPdf) return
        _uiState.update { it.copy(isExportingPdf = true) }
        viewModelScope.launch {
            val outcome = runCatching {
                withContext(Dispatchers.IO) {
                    EmiPdfExporter.export(context.applicationContext, report, saveToDownloads)
                }
            }
            outcome.onSuccess { pdf ->
                _uiState.update { it.copy(isExportingPdf = false, statusMessage = pdf.userMessage) }
                if (!saveToDownloads || !pdf.savedToDownloads) {
                    runCatching {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, pdf.shareUri)
                            putExtra(Intent.EXTRA_SUBJECT, report.title)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val chooser = Intent.createChooser(intent, "Share PDF Schedule").apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(chooser)
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExportingPdf = false,
                        statusMessage = "PDF export failed: ${err.message ?: "Unknown error"}"
                    )
                }
            }
        }
    }

    // ---- Summary & Report Builders ----

    fun buildStandardSummaryText(r: StandardEmiResult): String = buildString {
        appendLine("FAZA EMI Calculator Summary")
        appendLine("---------------------------")
        appendLine("Loan Amount: ${EmiMathEngine.formatInr(r.principal, showPaise = true)}")
        appendLine("Annual Interest Rate: ${EmiMathEngine.formatPercent(r.annualRatePct)}")
        appendLine("Loan Tenure: ${EmiMathEngine.formatTenureHuman(r.tenureMonths)}")
        appendLine("Monthly EMI: ${EmiMathEngine.formatInr(r.monthlyEmi, showPaise = true)}")
        appendLine("Total Interest Payable: ${EmiMathEngine.formatInr(r.totalInterest, showPaise = true)}")
        appendLine("Total Payment (P + I): ${EmiMathEngine.formatInr(r.totalPayment, showPaise = true)}")
        if (r.processingFee > 0.0) {
            appendLine("Processing Fee: ${EmiMathEngine.formatInr(r.processingFee, showPaise = true)}")
            appendLine("Total Outflow incl. Fee: ${EmiMathEngine.formatInr(r.totalOutflowWithFee, showPaise = true)}")
        }
    }.trim()

    fun buildStandardPdfReport(r: StandardEmiResult): EmiPdfReport = EmiPdfReport(
        title = "EMI Calculator Report",
        subtitle = "Standard Reducing Balance Loan • ${EmiMathEngine.formatTenureHuman(r.tenureMonths)}",
        filePrefix = "FAZA_EMI_Standard",
        summaryPairs = buildList {
            add("Loan Amount" to EmiMathEngine.formatInr(r.principal, showPaise = true))
            add("Monthly EMI" to EmiMathEngine.formatInr(r.monthlyEmi, showPaise = true))
            add("Annual Interest Rate" to EmiMathEngine.formatPercent(r.annualRatePct))
            add("Total Interest" to EmiMathEngine.formatInr(r.totalInterest, showPaise = true))
            add("Tenure" to "${r.tenureMonths} Months")
            add("Total Payment" to EmiMathEngine.formatInr(r.totalPayment, showPaise = true))
            if (r.processingFee > 0.0) {
                add("Processing Fee" to EmiMathEngine.formatInr(r.processingFee, showPaise = true))
                add("Total incl. Fee" to EmiMathEngine.formatInr(r.totalOutflowWithFee, showPaise = true))
            }
        },
        schedule = r.schedule
    )

    fun buildIrrSummaryText(r: IrrEmiResult): String = buildString {
        appendLine("FAZA IRR Rate EMI Summary")
        appendLine("-------------------------")
        appendLine("Loan Category: ${r.categoryDisplayName}")
        if (r.itemDetail.isNotBlank()) appendLine("Model / Detail: ${r.itemDetail}")
        appendLine("Product / Vehicle Price: ${EmiMathEngine.formatInr(r.productPrice)}")
        appendLine("Loan Amount: ${EmiMathEngine.formatInr(r.loanAmount)}")
        appendLine("Tenure: ${EmiMathEngine.formatTenureHuman(r.tenureMonths)}")
        appendLine("EMI: ${EmiMathEngine.formatInr(r.monthlyEmi)}")
        appendLine("Down Payment: ${EmiMathEngine.formatInr(r.downPayment)}")
        appendLine("Interest: ${EmiMathEngine.formatInr(r.totalInterest)}")
        appendLine("Margin Money: ${EmiMathEngine.formatInr(r.marginMoney)}")
        appendLine("IRR: ${EmiMathEngine.formatPercent(r.annualizedIrrPct)}")
        appendLine("Loan to Value (LTV): ${EmiMathEngine.formatPercent(r.ltvPct, decimals = 0)}")
        if (r.processingFee > 0.0) appendLine("Processing Fee: ${EmiMathEngine.formatInr(r.processingFee)}")
        if (r.advanceEmi > 0.0) appendLine("Advance EMI: ${EmiMathEngine.formatInr(r.advanceEmi)}")
        if (r.otherCharges > 0.0) appendLine("Additional Charges: ${EmiMathEngine.formatInr(r.otherCharges)}")
        appendLine("Monthly IRR: ${EmiMathEngine.formatPercent(r.monthlyIrrPct, decimals = 3)}")
        appendLine("Effective Annual Rate (APY): ${EmiMathEngine.formatPercent(r.effectiveAnnualAprPct)}")
        appendLine("Net Disbursed (Month 0): ${EmiMathEngine.formatInr(r.netDisbursed, showPaise = true)}")
        appendLine("Total Repayment Amount: ${EmiMathEngine.formatInr(r.totalRepayment, showPaise = true)}")
    }.trim()

    fun buildIrrPdfReport(r: IrrEmiResult): EmiPdfReport = EmiPdfReport(
        title = "IRR Rate EMI Report — ${r.categoryDisplayName}",
        subtitle = buildString {
            append("Cash-Flow Effective Rate • ${r.tenureMonths} Months")
            if (r.itemDetail.isNotBlank()) append(" • ${r.itemDetail}")
        },
        filePrefix = "FAZA_EMI_IRR_${r.category.name}",
        summaryPairs = listOf(
            "Loan Category" to r.categoryDisplayName,
            "Product / Vehicle Price" to EmiMathEngine.formatInr(r.productPrice),
            "EMI" to EmiMathEngine.formatInr(r.monthlyEmi),
            "Down Payment" to EmiMathEngine.formatInr(r.downPayment),
            "Interest" to EmiMathEngine.formatInr(r.totalInterest),
            "Margin Money" to EmiMathEngine.formatInr(r.marginMoney),
            "IRR" to EmiMathEngine.formatPercent(r.annualizedIrrPct),
            "Loan to Value (LTV)" to EmiMathEngine.formatPercent(r.ltvPct, decimals = 0),
            "Loan Amount" to EmiMathEngine.formatInr(r.loanAmount),
            "Net Disbursed" to EmiMathEngine.formatInr(r.netDisbursed, showPaise = true),
            "Monthly IRR" to EmiMathEngine.formatPercent(r.monthlyIrrPct, decimals = 3),
            "Total Repayment" to EmiMathEngine.formatInr(r.totalRepayment, showPaise = true)
        ),
        note = r.cashFlowSummary,
        schedule = r.schedule
    )

    fun buildFlatReducingSummaryText(r: FlatReducingResult): String = buildString {
        appendLine("FAZA ${r.mode.label} EMI Summary")
        appendLine("--------------------------------")
        appendLine("Mode: ${r.mode.label}")
        appendLine("Loan Amount: ${EmiMathEngine.formatInr(r.principal, showPaise = true)}")
        appendLine("${if (r.mode == FlatReducingMode.FLAT) "Flat" else "Annual"} Interest Rate: ${EmiMathEngine.formatPercent(r.ratePct)}")
        appendLine("Tenure: ${EmiMathEngine.formatTenureHuman(r.tenureMonths)}")
        appendLine("Monthly EMI: ${EmiMathEngine.formatInr(r.monthlyEmi, showPaise = true)}")
        appendLine("Total Interest: ${EmiMathEngine.formatInr(r.totalInterest, showPaise = true)}")
        appendLine("Total Repayment: ${EmiMathEngine.formatInr(r.totalRepayment, showPaise = true)}")
        if (r.equivalentOtherRatePct != null) {
            appendLine("${r.equivalentOtherRateLabel}: ${EmiMathEngine.formatPercent(r.equivalentOtherRatePct)}")
        }
    }.trim()

    fun buildFlatReducingPdfReport(r: FlatReducingResult): EmiPdfReport = EmiPdfReport(
        title = "${r.mode.label} EMI Report",
        subtitle = "Comparison Schedule • ${EmiMathEngine.formatTenureHuman(r.tenureMonths)}",
        filePrefix = if (r.mode == FlatReducingMode.FLAT) "FAZA_EMI_Flat" else "FAZA_EMI_Reducing",
        summaryPairs = buildList {
            add("Calculation Mode" to r.mode.label)
            add("Loan Amount" to EmiMathEngine.formatInr(r.principal, showPaise = true))
            add("Interest Rate" to EmiMathEngine.formatPercent(r.ratePct))
            add("Monthly EMI" to EmiMathEngine.formatInr(r.monthlyEmi, showPaise = true))
            add("Total Interest" to EmiMathEngine.formatInr(r.totalInterest, showPaise = true))
            add("Total Repayment" to EmiMathEngine.formatInr(r.totalRepayment, showPaise = true))
            if (r.equivalentOtherRatePct != null) {
                add(r.equivalentOtherRateLabel to EmiMathEngine.formatPercent(r.equivalentOtherRatePct))
                add("Tenure" to "${r.tenureMonths} Months")
            }
        },
        schedule = r.schedule
    )
}
