package com.example.emi.engine

import com.example.emi.model.AmortizationRow
import com.example.emi.model.FlatReducingMode
import com.example.emi.model.FlatReducingResult
import com.example.emi.model.IrrEmiResult
import com.example.emi.model.IrrLoanCategory
import com.example.emi.model.IrrSolveMode
import com.example.emi.model.StandardEmiResult
import com.example.emi.model.TenureUnit
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

sealed class CalcOutcome<out T> {
    data class Success<T>(val value: T) : CalcOutcome<T>()
    data class Error(val message: String) : CalcOutcome<Nothing>()
}

object EmiMathEngine {

    const val MAX_TENURE_MONTHS = 600
    const val MAX_RATE_PERCENT = 100.0
    const val MAX_LOAN_AMOUNT = 1_000_000_000_000.0

    fun sanitizeDecimalInput(
        raw: String,
        maxDecimals: Int = 2,
        maxLength: Int = 14
    ): String {
        val builder = StringBuilder()
        var hasDot = false
        var decimals = 0
        for (ch in raw) {
            if (ch.isDigit()) {
                if (hasDot && decimals >= maxDecimals) continue
                builder.append(ch)
                if (hasDot) decimals++
            } else if (ch == '.' && !hasDot) {
                if (maxDecimals == 0) break
                if (builder.isEmpty()) builder.append('0')
                builder.append('.')
                hasDot = true
            }
            if (builder.length >= maxLength) break
        }
        return builder.toString()
    }

    fun parseDoubleOrNull(text: String): Double? {
        val cleaned = text.trim().replace(",", "")
        if (cleaned.isEmpty() || cleaned == ".") return null
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    fun parseTenureMonths(value: Double, unit: TenureUnit): Int {
        val months = when (unit) {
            TenureUnit.MONTHS -> value
            TenureUnit.YEARS -> value * 12.0
        }
        return months.roundToInt()
    }

    /**
     * Standard reducing-balance EMI calculation with optional processing fee
     * and full monthly amortization schedule.
     */
    fun calculateStandardEmi(
        loanAmountText: String,
        annualRateText: String,
        tenureText: String,
        tenureUnit: TenureUnit,
        processingFeeText: String
    ): CalcOutcome<StandardEmiResult> {
        val principal = parseDoubleOrNull(loanAmountText)
            ?: return CalcOutcome.Error("Enter a valid loan amount.")
        if (principal <= 0.0 || principal > MAX_LOAN_AMOUNT) {
            return CalcOutcome.Error("Loan amount must be greater than ₹0.")
        }

        val annualRatePct = if (annualRateText.isBlank()) 0.0 else {
            parseDoubleOrNull(annualRateText)
                ?: return CalcOutcome.Error("Enter a valid annual interest rate.")
        }
        if (annualRatePct < 0.0 || annualRatePct > MAX_RATE_PERCENT) {
            return CalcOutcome.Error("Interest rate must be between 0% and 100%.")
        }

        val tenureRaw = parseDoubleOrNull(tenureText)
            ?: return CalcOutcome.Error("Enter a valid loan tenure.")
        if (tenureRaw <= 0.0) {
            return CalcOutcome.Error("Loan tenure must be greater than 0.")
        }
        val months = parseTenureMonths(tenureRaw, tenureUnit)
        if (months < 1 || months > MAX_TENURE_MONTHS) {
            return CalcOutcome.Error("Tenure must be between 1 and $MAX_TENURE_MONTHS months.")
        }

        val processingFee = if (processingFeeText.isBlank()) 0.0 else {
            parseDoubleOrNull(processingFeeText)
                ?: return CalcOutcome.Error("Enter a valid processing fee.")
        }
        if (processingFee < 0.0) {
            return CalcOutcome.Error("Processing fee cannot be negative.")
        }

        val monthlyRate = annualRatePct / 1200.0
        val emi = computeReducingEmi(principal, monthlyRate, months)
        val schedule = buildReducingSchedule(principal, monthlyRate, emi, months)
        val totalPayment = schedule.sumOf { it.emi }
        val totalInterest = (totalPayment - principal).coerceAtLeast(0.0)

        return CalcOutcome.Success(
            StandardEmiResult(
                principal = principal,
                annualRatePct = annualRatePct,
                tenureMonths = months,
                monthlyEmi = emi,
                totalInterest = totalInterest,
                totalPayment = totalPayment,
                processingFee = processingFee,
                totalOutflowWithFee = totalPayment + processingFee,
                schedule = schedule
            )
        )
    }

    /**
     * Cash-flow based Internal Rate of Return (IRR) EMI calculator.
     *
     * Borrower cash flows:
     *   CF[0] = loanAmount - processingFee - advanceEmi - otherCharges (net disbursed received)
     *   CF[1..n] = -monthlyEmi (regular monthly installments)
     *
     * Solves NPV(r) = CF[0] - sum_{t=1}^{n} monthlyEmi / (1 + r)^t = 0
     * using safeguarded Newton-Raphson + bisection.
     */
    fun calculateIrrEmi(
        loanAmountText: String,
        monthlyEmiText: String,
        tenureText: String,
        tenureUnit: TenureUnit,
        processingFeeText: String,
        advanceEmiText: String,
        otherChargesText: String
    ): CalcOutcome<IrrEmiResult> {
        val loanAmount = parseDoubleOrNull(loanAmountText)
            ?: return CalcOutcome.Error("Enter a valid loan amount.")
        if (loanAmount <= 0.0 || loanAmount > MAX_LOAN_AMOUNT) {
            return CalcOutcome.Error("Loan amount must be greater than ₹0.")
        }

        val monthlyEmi = parseDoubleOrNull(monthlyEmiText)
            ?: return CalcOutcome.Error("Enter a valid monthly EMI amount.")
        if (monthlyEmi <= 0.0 || monthlyEmi > MAX_LOAN_AMOUNT) {
            return CalcOutcome.Error("Monthly EMI must be greater than ₹0.")
        }

        val tenureRaw = parseDoubleOrNull(tenureText)
            ?: return CalcOutcome.Error("Enter a valid loan tenure.")
        if (tenureRaw <= 0.0) {
            return CalcOutcome.Error("Loan tenure must be greater than 0.")
        }
        val months = parseTenureMonths(tenureRaw, tenureUnit)
        if (months < 1 || months > MAX_TENURE_MONTHS) {
            return CalcOutcome.Error("Tenure must be between 1 and $MAX_TENURE_MONTHS months.")
        }

        val processingFee = parseOptionalNonNegative(processingFeeText, "Processing fee")
            ?: return CalcOutcome.Error("Enter a valid non-negative processing fee.")
        val advanceEmi = parseOptionalNonNegative(advanceEmiText, "Advance EMI")
            ?: return CalcOutcome.Error("Enter a valid non-negative advance EMI.")
        val otherCharges = parseOptionalNonNegative(otherChargesText, "Other charges")
            ?: return CalcOutcome.Error("Enter a valid non-negative other charges value.")

        val totalUpfrontDeductions = processingFee + advanceEmi + otherCharges
        val netDisbursed = loanAmount - totalUpfrontDeductions
        if (netDisbursed <= 0.0) {
            return CalcOutcome.Error(
                "Upfront deductions (Processing Fee + Advance EMI + Other Charges) must be less than Loan Amount."
            )
        }

        val monthlyIrr = solveMonthlyIrr(
            netDisbursed = netDisbursed,
            monthlyEmi = monthlyEmi,
            months = months
        ) ?: return CalcOutcome.Error(
            "Unable to compute IRR for these cash flows. Please check EMI and loan tenure."
        )

        val monthlyIrrPct = monthlyIrr * 100.0
        val annualizedIrrPct = monthlyIrr * 12.0 * 100.0
        val effectiveAnnualAprPct = if (monthlyIrr > -0.99) {
            ((1.0 + monthlyIrr).pow(12) - 1.0) * 100.0
        } else {
            annualizedIrrPct
        }

        val totalInstallments = monthlyEmi * months
        val totalRepayment = totalInstallments + totalUpfrontDeductions
        val totalInterest = totalInstallments - netDisbursed

        val schedule = buildReducingSchedule(
            principal = netDisbursed,
            monthlyRate = monthlyIrr,
            emi = monthlyEmi,
            months = months
        )

        val cashFlowSummary = buildString {
            append("Net received at Month 0: ${formatInr(netDisbursed, showPaise = true)}")
            append(" (Loan ${formatInr(loanAmount)}")
            if (processingFee > 0.0) append(" − Fee ${formatInr(processingFee)}")
            if (advanceEmi > 0.0) append(" − Adv. EMI ${formatInr(advanceEmi)}")
            if (otherCharges > 0.0) append(" − Charges ${formatInr(otherCharges)}")
            append("). Followed by $months monthly payments of ${formatInr(monthlyEmi, showPaise = true)}.")
        }

        return CalcOutcome.Success(
            IrrEmiResult(
                loanAmount = loanAmount,
                monthlyEmi = monthlyEmi,
                tenureMonths = months,
                processingFee = processingFee,
                advanceEmi = advanceEmi,
                otherCharges = otherCharges,
                netDisbursed = netDisbursed,
                monthlyIrrPct = monthlyIrrPct,
                annualizedIrrPct = annualizedIrrPct,
                effectiveAnnualAprPct = effectiveAnnualAprPct,
                totalInterest = totalInterest,
                totalRepayment = totalRepayment,
                schedule = schedule,
                cashFlowSummary = cashFlowSummary
            )
        )
    }

    /**
     * Multi-category cash-flow IRR EMI calculator supporting:
     * - Two Wheeler, Four Wheeler, Electronic, and Other (custom named) loans
     * - Product/Vehicle Price, Down Payment, Margin Money, and Loan-to-Value (LTV %)
     * - Bidirectional solving: either from Monthly EMI or from annual Interest Rate (%)
     * - Actual borrower cash-flow IRR including Processing Fee, Advance EMI & Additional Charges
     *
     * Key accounting relationships:
     * - Margin Money = Product/Vehicle Price - Loan Amount
     * - Total Down Payment = Margin Money + Processing Fee + Advance EMI + Additional Charges
     * - LTV (%) = (Loan Amount / Product/Vehicle Price) * 100
     * - Month 0 Net Disbursed Cash Flow = Loan Amount - (Processing Fee + Advance EMI + Additional Charges)
     * - Interest (loan interest) = (Monthly EMI * Months) - Loan Amount
     * - Total Finance Cost (incl. upfront fees) = (Monthly EMI * Months) - Net Disbursed
     */
    fun calculateCategoryIrrEmi(
        category: IrrLoanCategory,
        customLoanName: String,
        itemDetail: String,
        productPriceText: String,
        loanAmountText: String,
        tenureText: String,
        tenureUnit: TenureUnit,
        monthlyEmiText: String,
        interestRateText: String,
        solveMode: IrrSolveMode,
        processingFeeText: String,
        advanceEmiText: String,
        otherChargesText: String
    ): CalcOutcome<IrrEmiResult> {
        val loanAmount = parseDoubleOrNull(loanAmountText)
            ?: return CalcOutcome.Error("Enter a valid loan amount.")
        if (loanAmount <= 0.0 || loanAmount > MAX_LOAN_AMOUNT) {
            return CalcOutcome.Error("Loan amount must be greater than ₹0.")
        }

        val productPrice = if (productPriceText.isBlank()) {
            loanAmount
        } else {
            parseDoubleOrNull(productPriceText)
                ?: return CalcOutcome.Error("Enter a valid product / vehicle price.")
        }
        if (productPrice <= 0.0 || productPrice > MAX_LOAN_AMOUNT) {
            return CalcOutcome.Error("Product / vehicle price must be greater than ₹0.")
        }
        if (loanAmount > productPrice + 0.01) {
            return CalcOutcome.Error("Loan amount cannot exceed product / vehicle price.")
        }

        val tenureRaw = parseDoubleOrNull(tenureText)
            ?: return CalcOutcome.Error("Enter a valid loan tenure.")
        if (tenureRaw <= 0.0) {
            return CalcOutcome.Error("Loan tenure must be greater than 0.")
        }
        val months = parseTenureMonths(tenureRaw, tenureUnit)
        if (months < 1 || months > MAX_TENURE_MONTHS) {
            return CalcOutcome.Error("Tenure must be between 1 and $MAX_TENURE_MONTHS months.")
        }

        val processingFee = parseOptionalNonNegative(processingFeeText, "Processing fee")
            ?: return CalcOutcome.Error("Enter a valid non-negative processing fee.")
        val advanceEmi = parseOptionalNonNegative(advanceEmiText, "Advance EMI")
            ?: return CalcOutcome.Error("Enter a valid non-negative advance EMI.")
        val otherCharges = parseOptionalNonNegative(otherChargesText, "Additional charges")
            ?: return CalcOutcome.Error("Enter a valid non-negative additional charges value.")

        val totalUpfrontDeductions = processingFee + advanceEmi + otherCharges
        val netDisbursed = loanAmount - totalUpfrontDeductions
        if (netDisbursed <= 0.0) {
            return CalcOutcome.Error(
                "Upfront charges (Processing Fee + Advance EMI + Additional Charges) must be less than Loan Amount."
            )
        }

        val monthlyEmi: Double
        val nominalRatePct: Double?
        when (solveMode) {
            IrrSolveMode.FROM_EMI -> {
                monthlyEmi = parseDoubleOrNull(monthlyEmiText)
                    ?: return CalcOutcome.Error("Enter a valid monthly EMI amount.")
                if (monthlyEmi <= 0.0 || monthlyEmi > MAX_LOAN_AMOUNT) {
                    return CalcOutcome.Error("Monthly EMI must be greater than ₹0.")
                }
                nominalRatePct = solveMonthlyIrr(loanAmount, monthlyEmi, months)?.let { it * 12.0 * 100.0 }
            }
            IrrSolveMode.FROM_RATE -> {
                val ratePct = if (interestRateText.isBlank()) 0.0 else {
                    parseDoubleOrNull(interestRateText)
                        ?: return CalcOutcome.Error("Enter a valid annual interest rate.")
                }
                if (ratePct < 0.0 || ratePct > MAX_RATE_PERCENT) {
                    return CalcOutcome.Error("Interest rate must be between 0% and 100%.")
                }
                monthlyEmi = computeReducingEmi(loanAmount, ratePct / 1200.0, months)
                nominalRatePct = ratePct
            }
        }

        val monthlyIrr = solveMonthlyIrr(
            netDisbursed = netDisbursed,
            monthlyEmi = monthlyEmi,
            months = months
        ) ?: return CalcOutcome.Error(
            "Unable to compute IRR for these cash flows. Please check EMI, charges, and tenure."
        )

        val monthlyIrrPct = monthlyIrr * 100.0
        val annualizedIrrPct = monthlyIrr * 12.0 * 100.0
        val effectiveAnnualAprPct = if (monthlyIrr > -0.99) {
            ((1.0 + monthlyIrr).pow(12) - 1.0) * 100.0
        } else {
            annualizedIrrPct
        }

        val marginMoney = (productPrice - loanAmount).coerceAtLeast(0.0)
        val downPayment = marginMoney + totalUpfrontDeductions
        val ltvPct = (loanAmount / productPrice) * 100.0

        val totalInstallments = monthlyEmi * months
        val totalInterest = (totalInstallments - loanAmount).coerceAtLeast(0.0)
        val totalFinanceCost = totalInstallments - netDisbursed
        val totalRepayment = totalInstallments + totalUpfrontDeductions

        val schedule = buildReducingSchedule(
            principal = netDisbursed,
            monthlyRate = monthlyIrr,
            emi = monthlyEmi,
            months = months
        )

        val categoryDisplayName = if (category == IrrLoanCategory.OTHER && customLoanName.isNotBlank()) {
            customLoanName.trim()
        } else {
            category.label
        }

        val cashFlowSummary = buildString {
            append("$categoryDisplayName: ")
            append("Price ${formatInr(productPrice)}, LTV ${formatPercent(ltvPct, decimals = 0)}, ")
            append("Margin ${formatInr(marginMoney)}, Down Payment ${formatInr(downPayment)}. ")
            append("Month 0 net received: ${formatInr(netDisbursed, showPaise = true)}")
            if (totalUpfrontDeductions > 0.0) {
                append(" (Loan ${formatInr(loanAmount)} − Upfront ${formatInr(totalUpfrontDeductions)})")
            }
            append(", then $months EMIs of ${formatInr(monthlyEmi, showPaise = true)}.")
        }

        return CalcOutcome.Success(
            IrrEmiResult(
                loanAmount = loanAmount,
                monthlyEmi = monthlyEmi,
                tenureMonths = months,
                processingFee = processingFee,
                advanceEmi = advanceEmi,
                otherCharges = otherCharges,
                netDisbursed = netDisbursed,
                monthlyIrrPct = monthlyIrrPct,
                annualizedIrrPct = annualizedIrrPct,
                effectiveAnnualAprPct = effectiveAnnualAprPct,
                totalInterest = totalInterest,
                totalRepayment = totalRepayment,
                schedule = schedule,
                cashFlowSummary = cashFlowSummary,
                category = category,
                categoryDisplayName = categoryDisplayName,
                itemDetail = itemDetail.trim(),
                productPrice = productPrice,
                downPayment = downPayment,
                marginMoney = marginMoney,
                ltvPct = ltvPct,
                nominalRatePct = nominalRatePct,
                totalFinanceCost = totalFinanceCost
            )
        )
    }

    /**
     * Flat Rate vs Reducing Balance EMI calculator.
     */
    fun calculateFlatReducingEmi(
        loanAmountText: String,
        rateText: String,
        tenureText: String,
        tenureUnit: TenureUnit,
        mode: FlatReducingMode
    ): CalcOutcome<FlatReducingResult> {
        val principal = parseDoubleOrNull(loanAmountText)
            ?: return CalcOutcome.Error("Enter a valid loan amount.")
        if (principal <= 0.0 || principal > MAX_LOAN_AMOUNT) {
            return CalcOutcome.Error("Loan amount must be greater than ₹0.")
        }

        val ratePct = if (rateText.isBlank()) 0.0 else {
            parseDoubleOrNull(rateText)
                ?: return CalcOutcome.Error("Enter a valid interest rate.")
        }
        if (ratePct < 0.0 || ratePct > MAX_RATE_PERCENT) {
            return CalcOutcome.Error("Interest rate must be between 0% and 100%.")
        }

        val tenureRaw = parseDoubleOrNull(tenureText)
            ?: return CalcOutcome.Error("Enter a valid loan tenure.")
        if (tenureRaw <= 0.0) {
            return CalcOutcome.Error("Loan tenure must be greater than 0.")
        }
        val months = parseTenureMonths(tenureRaw, tenureUnit)
        if (months < 1 || months > MAX_TENURE_MONTHS) {
            return CalcOutcome.Error("Tenure must be between 1 and $MAX_TENURE_MONTHS months.")
        }

        return when (mode) {
            FlatReducingMode.FLAT -> {
                val tenureYears = months / 12.0
                val totalInterest = principal * (ratePct / 100.0) * tenureYears
                val totalRepayment = principal + totalInterest
                val monthlyEmi = totalRepayment / months
                val schedule = buildFlatSchedule(principal, totalInterest, monthlyEmi, months)
                val equivReducingMonthly = solveMonthlyIrr(principal, monthlyEmi, months)
                val equivReducingAnnual = equivReducingMonthly?.let { it * 12.0 * 100.0 }

                CalcOutcome.Success(
                    FlatReducingResult(
                        mode = FlatReducingMode.FLAT,
                        principal = principal,
                        ratePct = ratePct,
                        tenureMonths = months,
                        monthlyEmi = monthlyEmi,
                        totalInterest = totalInterest,
                        totalRepayment = totalRepayment,
                        equivalentOtherRatePct = equivReducingAnnual,
                        equivalentOtherRateLabel = "Equivalent Reducing Rate (p.a.)",
                        schedule = schedule
                    )
                )
            }

            FlatReducingMode.REDUCING -> {
                val monthlyRate = ratePct / 1200.0
                val monthlyEmi = computeReducingEmi(principal, monthlyRate, months)
                val schedule = buildReducingSchedule(principal, monthlyRate, monthlyEmi, months)
                val totalRepayment = schedule.sumOf { it.emi }
                val totalInterest = (totalRepayment - principal).coerceAtLeast(0.0)
                val tenureYears = months / 12.0
                val equivFlatRate = if (tenureYears > 0.0) {
                    (totalInterest / principal) / tenureYears * 100.0
                } else {
                    0.0
                }

                CalcOutcome.Success(
                    FlatReducingResult(
                        mode = FlatReducingMode.REDUCING,
                        principal = principal,
                        ratePct = ratePct,
                        tenureMonths = months,
                        monthlyEmi = monthlyEmi,
                        totalInterest = totalInterest,
                        totalRepayment = totalRepayment,
                        equivalentOtherRatePct = equivFlatRate,
                        equivalentOtherRateLabel = "Equivalent Flat Rate (p.a.)",
                        schedule = schedule
                    )
                )
            }
        }
    }

    /**
     * Exact reducing balance monthly installment formula. Handles 0% cleanly.
     */
    internal fun computeReducingEmi(principal: Double, monthlyRate: Double, months: Int): Double {
        if (months <= 0) return 0.0
        if (abs(monthlyRate) < 1e-12) return principal / months
        val factor = (1.0 + monthlyRate).pow(months)
        if (!factor.isFinite() || abs(factor - 1.0) < 1e-15) return principal / months
        return principal * monthlyRate * factor / (factor - 1.0)
    }

    /**
     * Builds a month-by-month reducing balance schedule whose final balance settles to 0.00.
     */
    internal fun buildReducingSchedule(
        principal: Double,
        monthlyRate: Double,
        emi: Double,
        months: Int
    ): List<AmortizationRow> {
        val rows = ArrayList<AmortizationRow>(months)
        var balance = principal
        for (month in 1..months) {
            val opening = balance
            val interest = opening * monthlyRate
            val isLast = month == months
            val principalPaid = if (isLast) {
                opening
            } else {
                emi - interest
            }
            val rowEmi = if (isLast) principalPaid + interest else emi
            val closing = if (isLast) 0.0 else (opening - principalPaid)
            rows.add(
                AmortizationRow(
                    month = month,
                    openingBalance = opening,
                    emi = rowEmi,
                    principalPaid = principalPaid,
                    interestPaid = interest,
                    closingBalance = closing
                )
            )
            balance = closing
        }
        return rows
    }

    /**
     * Builds a month-by-month flat-rate repayment schedule where principal and interest
     * are split evenly across all installments.
     */
    internal fun buildFlatSchedule(
        principal: Double,
        totalInterest: Double,
        monthlyEmi: Double,
        months: Int
    ): List<AmortizationRow> {
        val rows = ArrayList<AmortizationRow>(months)
        val regularPrincipal = principal / months
        val regularInterest = totalInterest / months
        var balance = principal
        var interestRemaining = totalInterest
        for (month in 1..months) {
            val isLast = month == months
            val opening = balance
            val principalPaid = if (isLast) opening else regularPrincipal
            val interestPaid = if (isLast) interestRemaining else regularInterest
            val rowEmi = if (isLast) principalPaid + interestPaid else monthlyEmi
            val closing = if (isLast) 0.0 else (opening - principalPaid).coerceAtLeast(0.0)
            rows.add(
                AmortizationRow(
                    month = month,
                    openingBalance = opening,
                    emi = rowEmi,
                    principalPaid = principalPaid,
                    interestPaid = interestPaid,
                    closingBalance = closing
                )
            )
            balance = closing
            interestRemaining -= interestPaid
        }
        return rows
    }

    /**
     * Solves monthly rate `r > -0.99` such that:
     *   f(r) = netDisbursed - sum_{t=1}^{n} monthlyEmi / (1 + r)^t = 0
     *
     * Since f'(r) > 0 strictly for all r > -1 when netDisbursed > 0 and monthlyEmi > 0,
     * the real root is guaranteed unique. Safeguarded Newton-Raphson with bisection
     * fallback ensures fast quadratic convergence and rock-solid stability.
     */
    internal fun solveMonthlyIrr(
        netDisbursed: Double,
        monthlyEmi: Double,
        months: Int
    ): Double? {
        if (netDisbursed <= 0.0 || monthlyEmi <= 0.0 || months <= 0) return null

        val zeroRateNpv = npv(netDisbursed, monthlyEmi, months, 0.0)
        if (abs(zeroRateNpv) < 1e-9) return 0.0

        var low: Double
        var high: Double

        if (zeroRateNpv < 0.0) {
            // Total repaid > netDisbursed => positive IRR
            low = 0.0
            high = 0.05
            var guard = 0
            while (npv(netDisbursed, monthlyEmi, months, high) < 0.0 && guard < 40) {
                low = high
                high = (high * 2.0).coerceAtMost(50.0)
                if (high >= 50.0 && npv(netDisbursed, monthlyEmi, months, high) < 0.0) {
                    return null
                }
                guard++
            }
        } else {
            // Total repaid < netDisbursed => negative IRR
            high = 0.0
            low = -0.05
            var guard = 0
            while (npv(netDisbursed, monthlyEmi, months, low) > 0.0 && guard < 40) {
                high = low
                low = (low * 2.0).coerceAtLeast(-0.95)
                if (low <= -0.95 && npv(netDisbursed, monthlyEmi, months, low) > 0.0) {
                    return null
                }
                guard++
            }
        }

        var guess = (low + high) * 0.5
        for (i in 0 until 120) {
            val f = npv(netDisbursed, monthlyEmi, months, guess)
            if (abs(f) < 1e-10 || abs(high - low) < 1e-12) {
                return guess
            }
            if (f < 0.0) {
                low = guess
            } else {
                high = guess
            }
            val df = npvDerivative(monthlyEmi, months, guess)
            val newtonCandidate = if (df.isFinite() && abs(df) > 1e-15) {
                guess - f / df
            } else {
                Double.NaN
            }
            guess = if (newtonCandidate.isFinite() && newtonCandidate > low && newtonCandidate < high) {
                newtonCandidate
            } else {
                (low + high) * 0.5
            }
        }
        return guess.takeIf { it.isFinite() }
    }

    private fun npv(netDisbursed: Double, monthlyEmi: Double, months: Int, r: Double): Double {
        if (abs(r) < 1e-9) {
            return netDisbursed - monthlyEmi * months
        }
        val base = 1.0 + r
        if (base <= 0.0) return Double.NEGATIVE_INFINITY
        val discount = base.pow(-months.toDouble())
        val pv = monthlyEmi * (1.0 - discount) / r
        return netDisbursed - pv
    }

    private fun npvDerivative(monthlyEmi: Double, months: Int, r: Double): Double {
        val base = 1.0 + r
        if (base <= 0.0) return Double.NaN
        var sum = 0.0
        var invPow = 1.0 / base // (1+r)^-1
        invPow /= base // (1+r)^-2
        for (t in 1..months) {
            sum += t * invPow
            invPow /= base
        }
        return monthlyEmi * sum
    }

    private fun parseOptionalNonNegative(text: String, @Suppress("UNUSED_PARAMETER") label: String): Double? {
        if (text.isBlank()) return 0.0
        val value = parseDoubleOrNull(text) ?: return null
        return value.takeIf { it >= 0.0 && it <= MAX_LOAN_AMOUNT }
    }

    /**
     * Pure Kotlin Indian Rupee formatter (e.g. ₹1,23,456 or ₹1,23,456.78).
     * Locale-independent so tests and all devices produce identical output.
     */
    fun formatInr(amount: Double, showPaise: Boolean = false): String {
        if (!amount.isFinite()) return "₹0"
        val isNegative = amount < -0.004
        val absVal = abs(amount)

        val whole: Long
        val paise: Int
        if (showPaise) {
            val totalPaise = (absVal * 100.0).roundToLong()
            whole = totalPaise / 100L
            paise = (totalPaise % 100L).toInt()
        } else {
            whole = absVal.roundToLong()
            paise = 0
        }

        val wholeStr = formatIndianGrouping(whole)
        val sign = if (isNegative) "-" else ""
        return if (showPaise) {
            "$sign₹$wholeStr.${paise.toString().padStart(2, '0')}"
        } else {
            "$sign₹$wholeStr"
        }
    }

    private fun formatIndianGrouping(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val lastThree = s.substring(s.length - 3)
        val rest = s.substring(0, s.length - 3)
        val grouped = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            if (count == 2) {
                grouped.append(',')
                count = 0
            }
            grouped.append(rest[i])
            count++
        }
        return "${grouped.reverse()},$lastThree"
    }

    fun formatPercent(value: Double, decimals: Int = 2): String {
        if (!value.isFinite()) return "0%"
        val scale = 10.0.pow(decimals)
        val rounded = (value * scale).roundToLong() / scale
        val isNeg = rounded < 0.0
        val absVal = abs(rounded)
        val intPart = floor(absVal).toLong()
        val fracPart = ((absVal - intPart) * scale).roundToLong().toString().padStart(decimals, '0')
        val sign = if (isNeg) "-" else ""
        return if (decimals > 0) "$sign$intPart.$fracPart%" else "$sign$intPart%"
    }

    fun formatTenureHuman(months: Int): String {
        val years = months / 12
        val remMonths = months % 12
        return when {
            years > 0 && remMonths > 0 -> "$years Yr $remMonths Mo ($months months)"
            years > 0 -> "$years Yr ($months months)"
            else -> "$months months"
        }
    }
}
