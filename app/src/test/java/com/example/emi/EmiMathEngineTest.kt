package com.example.emi

import com.example.emi.engine.CalcOutcome
import com.example.emi.engine.EmiMathEngine
import com.example.emi.model.FlatReducingMode
import com.example.emi.model.IrrLoanCategory
import com.example.emi.model.IrrSolveMode
import com.example.emi.model.TenureUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmiMathEngineTest {

    @Test
    fun standardEmi_knownHomeLoan_matchesExactFormula() {
        // ₹10,00,000 @ 8.5% p.a. for 20 years (240 months) => EMI = ₹8,678.23
        val outcome = EmiMathEngine.calculateStandardEmi(
            loanAmountText = "1000000",
            annualRateText = "8.5",
            tenureText = "20",
            tenureUnit = TenureUnit.YEARS,
            processingFeeText = "10000"
        )
        assertTrue(outcome is CalcOutcome.Success)
        val r = (outcome as CalcOutcome.Success).value
        assertEquals(240, r.tenureMonths)
        assertEquals(8678.23, r.monthlyEmi, 0.05)
        assertEquals(1082775.76, r.totalInterest, 1.0)
        assertEquals(r.principal + r.totalInterest, r.totalPayment, 0.01)
        assertEquals(r.totalPayment + 10000.0, r.totalOutflowWithFee, 0.01)
        assertEquals(240, r.schedule.size)
        assertEquals(0.0, r.schedule.last().closingBalance, 0.001)
        assertEquals(r.principal, r.schedule.sumOf { it.principalPaid }, 0.01)
    }

    @Test
    fun standardEmi_zeroInterest_dividesEvenly() {
        val outcome = EmiMathEngine.calculateStandardEmi(
            loanAmountText = "120000",
            annualRateText = "0",
            tenureText = "12",
            tenureUnit = TenureUnit.MONTHS,
            processingFeeText = "0"
        )
        assertTrue(outcome is CalcOutcome.Success)
        val r = (outcome as CalcOutcome.Success).value
        assertEquals(10000.0, r.monthlyEmi, 0.001)
        assertEquals(0.0, r.totalInterest, 0.001)
        assertEquals(120000.0, r.totalPayment, 0.001)
        assertEquals(0.0, r.schedule.last().closingBalance, 0.001)
    }

    @Test
    fun standardEmi_fractionalYearsAndDecimals() {
        val outcome = EmiMathEngine.calculateStandardEmi(
            loanAmountText = "250000.50",
            annualRateText = "11.25",
            tenureText = "1.5",
            tenureUnit = TenureUnit.YEARS,
            processingFeeText = "1500.25"
        )
        assertTrue(outcome is CalcOutcome.Success)
        val r = (outcome as CalcOutcome.Success).value
        assertEquals(18, r.tenureMonths)
        assertEquals(0.0, r.schedule.last().closingBalance, 0.001)
        assertEquals(r.principal, r.schedule.sumOf { it.principalPaid }, 0.01)
    }

    @Test
    fun standardEmi_validationErrors() {
        assertTrue(
            EmiMathEngine.calculateStandardEmi("0", "10", "12", TenureUnit.MONTHS, "0") is CalcOutcome.Error
        )
        assertTrue(
            EmiMathEngine.calculateStandardEmi("100000", "150", "12", TenureUnit.MONTHS, "0") is CalcOutcome.Error
        )
        assertTrue(
            EmiMathEngine.calculateStandardEmi("100000", "10", "0", TenureUnit.YEARS, "0") is CalcOutcome.Error
        )
        assertTrue(
            EmiMathEngine.calculateStandardEmi("100000", "10", "700", TenureUnit.MONTHS, "0") is CalcOutcome.Error
        )
    }

    @Test
    fun irrSolver_roundTripWithoutFees_recoversExactNominalRate() {
        val std = (EmiMathEngine.calculateStandardEmi(
            loanAmountText = "500000",
            annualRateText = "12",
            tenureText = "36",
            tenureUnit = TenureUnit.MONTHS,
            processingFeeText = "0"
        ) as CalcOutcome.Success).value

        val irrOutcome = EmiMathEngine.calculateIrrEmi(
            loanAmountText = "500000",
            monthlyEmiText = String.format(java.util.Locale.US, "%.4f", std.monthlyEmi),
            tenureText = "36",
            tenureUnit = TenureUnit.MONTHS,
            processingFeeText = "0",
            advanceEmiText = "0",
            otherChargesText = "0"
        )
        assertTrue(irrOutcome is CalcOutcome.Success)
        val irr = (irrOutcome as CalcOutcome.Success).value
        assertEquals(1.0, irr.monthlyIrrPct, 0.005)
        assertEquals(12.0, irr.annualizedIrrPct, 0.05)
        assertEquals(12.68, irr.effectiveAnnualAprPct, 0.05)
        assertEquals(0.0, irr.schedule.last().closingBalance, 0.01)
    }

    @Test
    fun irrSolver_withProcessingFeeAdvanceEmiAndCharges_increasesEffectiveRate() {
        val base = (EmiMathEngine.calculateIrrEmi(
            loanAmountText = "500000",
            monthlyEmiText = "10850",
            tenureText = "60",
            tenureUnit = TenureUnit.MONTHS,
            processingFeeText = "0",
            advanceEmiText = "0",
            otherChargesText = "0"
        ) as CalcOutcome.Success).value

        val withFees = (EmiMathEngine.calculateIrrEmi(
            loanAmountText = "500000",
            monthlyEmiText = "10850",
            tenureText = "60",
            tenureUnit = TenureUnit.MONTHS,
            processingFeeText = "7500",
            advanceEmiText = "10850",
            otherChargesText = "2500"
        ) as CalcOutcome.Success).value

        assertEquals(500000.0 - 7500.0 - 10850.0 - 2500.0, withFees.netDisbursed, 0.001)
        assertTrue(withFees.annualizedIrrPct > base.annualizedIrrPct)
        assertTrue(withFees.effectiveAnnualAprPct > withFees.annualizedIrrPct)
        assertEquals(0.0, withFees.schedule.last().closingBalance, 0.01)
    }

    @Test
    fun irrSolver_zeroAndNegativeRateCases() {
        val zero = (EmiMathEngine.calculateIrrEmi(
            loanAmountText = "120000",
            monthlyEmiText = "10000",
            tenureText = "12",
            tenureUnit = TenureUnit.MONTHS,
            processingFeeText = "0",
            advanceEmiText = "0",
            otherChargesText = "0"
        ) as CalcOutcome.Success).value
        assertEquals(0.0, zero.monthlyIrrPct, 0.001)
        assertEquals(0.0, zero.annualizedIrrPct, 0.001)

        val negative = (EmiMathEngine.calculateIrrEmi(
            loanAmountText = "120000",
            monthlyEmiText = "9000",
            tenureText = "12",
            tenureUnit = TenureUnit.MONTHS,
            processingFeeText = "0",
            advanceEmiText = "0",
            otherChargesText = "0"
        ) as CalcOutcome.Success).value
        assertTrue(negative.annualizedIrrPct < 0.0)
    }

    @Test
    fun irrSolver_upfrontDeductionsEqualOrExceedLoan_returnsError() {
        val outcome = EmiMathEngine.calculateIrrEmi(
            loanAmountText = "100000",
            monthlyEmiText = "5000",
            tenureText = "24",
            tenureUnit = TenureUnit.MONTHS,
            processingFeeText = "60000",
            advanceEmiText = "40000",
            otherChargesText = "0"
        )
        assertTrue(outcome is CalcOutcome.Error)
    }

    @Test
    fun flatVsReducing_sameNominalRate_flatChargesSignificantlyMore() {
        val flat = (EmiMathEngine.calculateFlatReducingEmi(
            loanAmountText = "300000",
            rateText = "10",
            tenureText = "3",
            tenureUnit = TenureUnit.YEARS,
            mode = FlatReducingMode.FLAT
        ) as CalcOutcome.Success).value

        val reducing = (EmiMathEngine.calculateFlatReducingEmi(
            loanAmountText = "300000",
            rateText = "10",
            tenureText = "3",
            tenureUnit = TenureUnit.YEARS,
            mode = FlatReducingMode.REDUCING
        ) as CalcOutcome.Success).value

        // Flat: 300000 * 10% * 3 = 90000 interest; total = 390000; EMI = 10833.33
        assertEquals(90000.0, flat.totalInterest, 0.01)
        assertEquals(390000.0, flat.totalRepayment, 0.01)
        assertEquals(10833.33, flat.monthlyEmi, 0.01)
        val equivReducing = flat.equivalentOtherRatePct
        assertNotNull(equivReducing)
        // 10% flat for 3 years is roughly ~17.92% reducing balance
        assertTrue(equivReducing!! > 17.5 && equivReducing < 18.5)

        // Reducing: EMI ≈ 9680.16, interest ≈ 48485.62
        assertEquals(9680.16, reducing.monthlyEmi, 0.05)
        assertTrue(flat.totalInterest > reducing.totalInterest)
        assertEquals(0.0, flat.schedule.last().closingBalance, 0.001)
        assertEquals(0.0, reducing.schedule.last().closingBalance, 0.001)
        assertEquals(300000.0, flat.schedule.sumOf { it.principalPaid }, 0.01)
        assertEquals(300000.0, reducing.schedule.sumOf { it.principalPaid }, 0.01)
    }

    @Test
    fun flatVsReducing_zeroInterest_bothMatchIdentically() {
        val flat = (EmiMathEngine.calculateFlatReducingEmi(
            loanAmountText = "100000",
            rateText = "0",
            tenureText = "10",
            tenureUnit = TenureUnit.MONTHS,
            mode = FlatReducingMode.FLAT
        ) as CalcOutcome.Success).value
        val reducing = (EmiMathEngine.calculateFlatReducingEmi(
            loanAmountText = "100000",
            rateText = "0",
            tenureText = "10",
            tenureUnit = TenureUnit.MONTHS,
            mode = FlatReducingMode.REDUCING
        ) as CalcOutcome.Success).value

        assertEquals(10000.0, flat.monthlyEmi, 0.001)
        assertEquals(10000.0, reducing.monthlyEmi, 0.001)
        assertEquals(0.0, flat.totalInterest, 0.001)
        assertEquals(0.0, reducing.totalInterest, 0.001)
    }

    @Test
    fun formatInr_usesIndianGrouping() {
        assertEquals("₹0", EmiMathEngine.formatInr(0.0))
        assertEquals("₹999", EmiMathEngine.formatInr(999.0))
        assertEquals("₹12,345", EmiMathEngine.formatInr(12345.0))
        assertEquals("₹1,00,000", EmiMathEngine.formatInr(100000.0))
        assertEquals("₹12,34,567.50", EmiMathEngine.formatInr(1234567.5, showPaise = true))
        assertEquals("-₹1,25,000", EmiMathEngine.formatInr(-125000.0))
    }

    @Test
    fun sanitizeDecimalInput_stripsInvalidCharsAndExtraDots() {
        assertEquals("1234.56", EmiMathEngine.sanitizeDecimalInput("₹1,2a34.5.678", maxDecimals = 2))
        assertEquals("0.5", EmiMathEngine.sanitizeDecimalInput(".5", maxDecimals = 2))
        assertEquals("24", EmiMathEngine.sanitizeDecimalInput("24.8", maxDecimals = 0))
    }

    @Test
    fun categoryIrr_twoWheeler_matchesReferenceStructureAndMath() {
        // Price ₹1,02,543, Loan ₹80,000, Tenure 24 mo, EMI ₹4,000, Fees ₹1,500 + ₹900 = ₹2,400
        val outcome = EmiMathEngine.calculateCategoryIrrEmi(
            category = IrrLoanCategory.TWO_WHEELER,
            customLoanName = "",
            itemDetail = "Activa 6G",
            productPriceText = "102543",
            loanAmountText = "80000",
            tenureText = "24",
            tenureUnit = TenureUnit.MONTHS,
            monthlyEmiText = "4000",
            interestRateText = "",
            solveMode = IrrSolveMode.FROM_EMI,
            processingFeeText = "1500",
            advanceEmiText = "0",
            otherChargesText = "900"
        )
        assertTrue(outcome is CalcOutcome.Success)
        val r = (outcome as CalcOutcome.Success).value
        assertEquals("Two Wheeler Loan", r.categoryDisplayName)
        assertEquals(4000.0, r.monthlyEmi, 0.01)
        assertEquals(22543.0, r.marginMoney, 0.01)
        assertEquals(24943.0, r.downPayment, 0.01)
        assertEquals(16000.0, r.totalInterest, 0.01)
        assertEquals(78.0, r.ltvPct, 0.1)
        assertEquals(77600.0, r.netDisbursed, 0.01)
        // With ₹2,400 upfront deductions, effective IRR must exceed nominal rate (~18.16%)
        assertTrue(r.nominalRatePct!! in 18.0..18.3)
        assertTrue(r.annualizedIrrPct > r.nominalRatePct!!)
        assertEquals(0.0, r.schedule.last().closingBalance, 0.01)
    }

    @Test
    fun categoryIrr_allCategoriesAndFromRateMode_succeed() {
        val other = EmiMathEngine.calculateCategoryIrrEmi(
            category = IrrLoanCategory.OTHER,
            customLoanName = "Solar Rooftop Loan",
            itemDetail = "",
            productPriceText = "200000",
            loanAmountText = "150000",
            tenureText = "36",
            tenureUnit = TenureUnit.MONTHS,
            monthlyEmiText = "",
            interestRateText = "12",
            solveMode = IrrSolveMode.FROM_RATE,
            processingFeeText = "2000",
            advanceEmiText = "0",
            otherChargesText = "1000"
        )
        assertTrue(other is CalcOutcome.Success)
        val r = (other as CalcOutcome.Success).value
        assertEquals("Solar Rooftop Loan", r.categoryDisplayName)
        assertEquals(75.0, r.ltvPct, 0.01)
        assertEquals(50000.0, r.marginMoney, 0.01)
        assertEquals(53000.0, r.downPayment, 0.01)
        assertTrue(r.monthlyEmi > 4900.0 && r.monthlyEmi < 5050.0)
        assertTrue(r.annualizedIrrPct > 12.0)

        // Loan exceeding product price must fail validation
        val invalid = EmiMathEngine.calculateCategoryIrrEmi(
            category = IrrLoanCategory.ELECTRONIC,
            customLoanName = "",
            itemDetail = "TV",
            productPriceText = "50000",
            loanAmountText = "60000",
            tenureText = "12",
            tenureUnit = TenureUnit.MONTHS,
            monthlyEmiText = "5500",
            interestRateText = "",
            solveMode = IrrSolveMode.FROM_EMI,
            processingFeeText = "0",
            advanceEmiText = "0",
            otherChargesText = "0"
        )
        assertTrue(invalid is CalcOutcome.Error)
    }
}
