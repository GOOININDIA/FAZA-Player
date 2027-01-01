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

enum class IrrLoanCategory(
    val label: String,
    val shortLabel: String,
    val priceLabel: String,
    val detailLabel: String,
    val detailPlaceholder: String,
    val chargesHint: String
) {
    TWO_WHEELER(
        label = "Two Wheeler Loan",
        shortLabel = "2-Wheeler",
        priceLabel = "Vehicle Price (On-Road ₹)",
        detailLabel = "Bike / Scooter Model (Optional)",
        detailPlaceholder = "e.g. Honda Activa, Royal Enfield",
        chargesHint = "RTO / Insurance / Hypothecation"
    ),
    FOUR_WHEELER(
        label = "Four Wheeler Loan",
        shortLabel = "4-Wheeler",
        priceLabel = "Vehicle Price (On-Road ₹)",
        detailLabel = "Car Model / Variant (Optional)",
        detailPlaceholder = "e.g. Swift, Nexon, Creta",
        chargesHint = "File / Stamp / Accessories"
    ),
    ELECTRONIC(
        label = "Electronic Loan",
        shortLabel = "Electronic",
        priceLabel = "Product Price (₹)",
        detailLabel = "Product / Brand (Optional)",
        detailPlaceholder = "e.g. Smartphone, TV, Laptop, AC",
        chargesHint = "Warranty / Delivery / File Fee"
    ),
    OTHER(
        label = "Other Loan",
        shortLabel = "Other",
        priceLabel = "Product / Asset Price (₹)",
        detailLabel = "Custom Loan Name",
        detailPlaceholder = "e.g. Solar System, Furniture, Tools",
        chargesHint = "Documentation / Legal / Misc."
    )
}

enum class IrrSolveMode(val label: String) {
    FROM_EMI("From EMI"),
    FROM_RATE("From Rate")
}

enum class IrrPriceAnchor {
    LOAN_AMOUNT,
    DOWN_PAYMENT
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
    val cashFlowSummary: String,
    val category: IrrLoanCategory = IrrLoanCategory.TWO_WHEELER,
    val categoryDisplayName: String = category.label,
    val itemDetail: String = "",
    val productPrice: Double = loanAmount,
    val downPayment: Double = processingFee + advanceEmi + otherCharges,
    val marginMoney: Double = 0.0,
    val ltvPct: Double = 100.0,
    val nominalRatePct: Double? = null,
    val totalFinanceCost: Double = totalInterest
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
    val category: IrrLoanCategory = IrrLoanCategory.TWO_WHEELER,
    val customLoanName: String = "",
    val itemDetail: String = "",
    val productPrice: String = "102543",
    val downPayment: String = "24943",
    val loanAmount: String = "80000",
    val tenure: String = "24",
    val tenureUnit: TenureUnit = TenureUnit.MONTHS,
    val monthlyEmi: String = "4000",
    val interestRate: String = "18.17",
    val processingFee: String = "1500",
    val advanceEmi: String = "0",
    val otherCharges: String = "900",
    val solveMode: IrrSolveMode = IrrSolveMode.FROM_EMI,
    val priceAnchor: IrrPriceAnchor = IrrPriceAnchor.LOAN_AMOUNT
) {
    companion object {
        fun defaultsFor(category: IrrLoanCategory): IrrEmiInputs = when (category) {
            IrrLoanCategory.TWO_WHEELER -> IrrEmiInputs(
                category = IrrLoanCategory.TWO_WHEELER,
                productPrice = "102543",
                downPayment = "24943",
                loanAmount = "80000",
                tenure = "24",
                tenureUnit = TenureUnit.MONTHS,
                monthlyEmi = "4000",
                interestRate = "18.17",
                processingFee = "1500",
                advanceEmi = "0",
                otherCharges = "900",
                solveMode = IrrSolveMode.FROM_EMI,
                priceAnchor = IrrPriceAnchor.LOAN_AMOUNT
            )
            IrrLoanCategory.FOUR_WHEELER -> IrrEmiInputs(
                category = IrrLoanCategory.FOUR_WHEELER,
                productPrice = "850000",
                downPayment = "180000",
                loanAmount = "680000",
                tenure = "60",
                tenureUnit = TenureUnit.MONTHS,
                monthlyEmi = "14400",
                interestRate = "9.85",
                processingFee = "6000",
                advanceEmi = "0",
                otherCharges = "4000",
                solveMode = IrrSolveMode.FROM_EMI,
                priceAnchor = IrrPriceAnchor.LOAN_AMOUNT
            )
            IrrLoanCategory.ELECTRONIC -> IrrEmiInputs(
                category = IrrLoanCategory.ELECTRONIC,
                productPrice = "60000",
                downPayment = "15000",
                loanAmount = "46500",
                tenure = "12",
                tenureUnit = TenureUnit.MONTHS,
                monthlyEmi = "4250",
                interestRate = "17.46",
                processingFee = "999",
                advanceEmi = "0",
                otherCharges = "501",
                solveMode = IrrSolveMode.FROM_EMI,
                priceAnchor = IrrPriceAnchor.LOAN_AMOUNT
            )
            IrrLoanCategory.OTHER -> IrrEmiInputs(
                category = IrrLoanCategory.OTHER,
                customLoanName = "",
                productPrice = "150000",
                downPayment = "32500",
                loanAmount = "120000",
                tenure = "36",
                tenureUnit = TenureUnit.MONTHS,
                monthlyEmi = "4200",
                interestRate = "15.65",
                processingFee = "1500",
                advanceEmi = "0",
                otherCharges = "1000",
                solveMode = IrrSolveMode.FROM_EMI,
                priceAnchor = IrrPriceAnchor.LOAN_AMOUNT
            )
        }
    }
}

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
