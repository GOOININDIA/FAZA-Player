package com.example.emi.model

import androidx.compose.runtime.Immutable

enum class EmiRoute {
    MENU,
    STANDARD,
    IRR,
    FLAT_REDUCING
}

enum class TenureUnit(val label: String, val shortLabel: String) {
    MONTHS("Months", "Mo"),
    YEARS("Years", "Yr")
}

enum class FlatReducingMode(val label: String) {
    FLAT("Flat Rate"),
    REDUCING("Reducing Balance")
}

@Immutable
data class AmortizationRow(
    val month: Int,
    val openingBalance: Double,
    val emi: Double,
    val principalPaid: Double,
    val interestPaid: Double,
    val closingBalance: Double
)

@Immutable
data class StandardEmiResult(
    val principal: Double,
    val annualRatePct: Double,
    val tenureMonths: Int,
    val monthlyEmi: Double,
    val totalInterest: Double,
    val totalPayment: Double,
    val processingFee: Double,
    val totalOutflowWithFee: Double,
    val schedule: List<AmortizationRow>
)

@Immutable
data class IrrEmiResult(
    val loanAmount: Double,
    val monthlyEmi: Double,
    val tenureMonths: Int,
    val processingFee: Double,
    val advanceEmi: Double,
    val otherCharges: Double,
    val netDisbursed: Double,
    val monthlyIrrPct: Double,
    val annualizedIrrPct: Double,
    val effectiveAnnualAprPct: Double,
    val totalInterest: Double,
    val totalRepayment: Double,
    val schedule: List<AmortizationRow>,
    val cashFlowSummary: String
)

@Immutable
data class FlatReducingResult(
    val mode: FlatReducingMode,
    val principal: Double,
    val ratePct: Double,
    val tenureMonths: Int,
    val monthlyEmi: Double,
    val totalInterest: Double,
    val totalRepayment: Double,
    val equivalentOtherRatePct: Double?,
    val equivalentOtherRateLabel: String,
    val schedule: List<AmortizationRow>
)

@Immutable
data class StandardEmiInputs(
    val loanAmount: String = "500000",
    val annualRate: String = "9.5",
    val tenure: String = "5",
    val tenureUnit: TenureUnit = TenureUnit.YEARS,
    val processingFee: String = "0"
)

@Immutable
data class IrrEmiInputs(
    val loanAmount: String = "500000",
    val monthlyEmi: String = "10850",
    val tenure: String = "60",
    val tenureUnit: TenureUnit = TenureUnit.MONTHS,
    val processingFee: String = "5000",
    val advanceEmi: String = "0",
    val otherCharges: String = "0"
)

@Immutable
data class FlatReducingInputs(
    val mode: FlatReducingMode = FlatReducingMode.FLAT,
    val loanAmount: String = "300000",
    val rate: String = "10",
    val tenure: String = "3",
    val tenureUnit: TenureUnit = TenureUnit.YEARS
)

@Immutable
data class EmiModuleUiState(
    val currentRoute: EmiRoute = EmiRoute.MENU,
    val standardInputs: StandardEmiInputs = StandardEmiInputs(),
    val standardResult: StandardEmiResult? = null,
    val standardError: String? = null,
    val irrInputs: IrrEmiInputs = IrrEmiInputs(),
    val irrResult: IrrEmiResult? = null,
    val irrError: String? = null,
    val flatReducingInputs: FlatReducingInputs = FlatReducingInputs(),
    val flatReducingResult: FlatReducingResult? = null,
    val flatReducingError: String? = null,
    val isExportingPdf: Boolean = false,
    val statusMessage: String? = null
)
