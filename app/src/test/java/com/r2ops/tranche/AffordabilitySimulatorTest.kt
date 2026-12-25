package com.r2ops.tranche

import com.r2ops.tranche.domain.calculator.AffordabilitySimulationInput
import com.r2ops.tranche.domain.calculator.AffordabilitySimulator
import com.r2ops.tranche.domain.calculator.AffordabilityVerdict
import com.r2ops.tranche.domain.calculator.BudgetCapSeverity
import com.r2ops.tranche.domain.model.CardNetwork
import com.r2ops.tranche.domain.model.CardWithSummary
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class AffordabilitySimulatorTest {

    private val startDate = LocalDate.of(2026, 12, 9)

    private fun card(
        id: Long = 1L,
        limitCents: Long? = 500_000L,
        currency: String = "USD"
    ) = CreditCard(
        id = id,
        nickname = "Sapphire",
        bank = "Chase",
        network = CardNetwork.VISA,
        last4 = "4892",
        creditLimit = limitCents,
        currency = currency,
        statementDay = 15,
        dueDay = 5,
        colorArgb = 0xFF182238.toInt()
    )

    private fun activePlanWithInstallments(
        id: Long,
        card: CreditCard,
        monthlyCents: Long,
        monthsRemaining: Int
    ): PlanWithDetails {
        val plan = InstallmentPlan(
            id = id,
            cardId = card.id,
            title = "Existing Plan $id",
            merchant = null,
            category = null,
            principal = monthlyCents * monthsRemaining,
            monthlyAmount = monthlyCents,
            tenureMonths = monthsRemaining,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = startDate,
            status = PlanStatus.ACTIVE
        )
        val installments = (1..monthsRemaining).map { num ->
            Installment(
                id = id * 100 + num,
                planId = id,
                number = num,
                dueDate = startDate.plusMonths((num - 1).toLong()),
                amount = monthlyCents,
                status = InstallmentStatus.UPCOMING
            )
        }
        return PlanWithDetails(plan = plan, card = card, installments = installments)
    }

    @Test
    fun `invalid price or tenure returns null`() {
        val zeroPrice = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(purchasePriceCents = 0L, tenureMonths = 12),
            existingCards = emptyList(),
            existingPlans = emptyList(),
            defaultCurrency = "USD"
        )
        val nonPositiveTenure = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(purchasePriceCents = 10_000L, tenureMonths = 0),
            existingCards = emptyList(),
            existingPlans = emptyList(),
            defaultCurrency = "USD"
        )

        assertNull(zeroPrice)
        assertNull(nonPositiveTenure)
    }

    @Test
    fun `zero apr with separate fee vs included fee adjusts monthly EMI, total cost, and first month outflow`() {
        val c = card(limitCents = 1_000_000L)
        val summary = CardWithSummary(c, emptyList(), emptyList(), 0L, 0L)

        val separateFee = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 120_000L,
                tenureMonths = 12,
                annualInterestRatePct = 0.0,
                processingFeeCents = 6_000L,
                includeFeeInInstallments = false,
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(summary),
            existingPlans = emptyList(),
            defaultCurrency = "USD"
        )!!

        assertEquals(120_000L, separateFee.financedPrincipalCents)
        assertEquals(10_000L, separateFee.newMonthlyEmiCents)
        assertEquals(126_000L, separateFee.totalCostCents)
        assertEquals(6_000L, separateFee.totalInterestAndFeeCents)
        assertEquals(16_000L, separateFee.firstMonthOutflowCents)
        assertTrue(separateFee.effectiveAprPct > 0.0)

        val includedFee = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 120_000L,
                tenureMonths = 12,
                annualInterestRatePct = 0.0,
                processingFeeCents = 6_000L,
                includeFeeInInstallments = true,
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(summary),
            existingPlans = emptyList(),
            defaultCurrency = "USD"
        )!!

        assertEquals(126_000L, includedFee.financedPrincipalCents)
        assertEquals(10_500L, includedFee.newMonthlyEmiCents)
        assertEquals(126_000L, includedFee.totalCostCents)
        assertEquals(10_500L, includedFee.firstMonthOutflowCents)
    }

    @Test
    fun `interest bearing plan computes non-zero interest and monthly commitment jump`() {
        val c = card(limitCents = 2_000_000L, currency = "LKR")
        val existingPlan = activePlanWithInstallments(id = 1L, card = c, monthlyCents = 20_000L, monthsRemaining = 12)
        val summary = CardWithSummary(c, listOf(existingPlan), emptyList(), 20_000L, 240_000L)

        val result = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 120_000L,
                tenureMonths = 12,
                annualInterestRatePct = 12.0,
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(summary),
            existingPlans = listOf(existingPlan),
            defaultCurrency = "USD"
        )!!

        // Standard 12% p.a. 12-mo PMT on $1,200 is ~$106.62/mo -> 10_662 cents
        assertEquals(10_662L, result.newMonthlyEmiCents)
        assertTrue(result.totalInterestAndFeeCents > 0L)
        assertEquals(20_000L, result.currentMonthlyCommitmentCents)
        assertEquals(30_662L, result.projectedMonthlyCommitmentCents)
        assertEquals(53, result.monthlyJumpPercent)
        assertEquals("LKR", result.currencyCode)
        assertEquals(AffordabilityVerdict.TIGHT, result.verdict)
    }

    @Test
    fun `credit limit detection distinguishes comfortable, tight, over limit, and no limit set`() {
        val c = card(limitCents = 100_000L)
        val existing = activePlanWithInstallments(id = 1L, card = c, monthlyCents = 5_000L, monthsRemaining = 10) // 50,000 locked (50%)
        val summary = CardWithSummary(c, listOf(existing), emptyList(), 5_000L, 50_000L)

        val comfortable = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 20_000L,
                tenureMonths = 10,
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(summary),
            existingPlans = listOf(existing),
            defaultCurrency = "USD"
        )!!
        assertEquals(AffordabilityVerdict.COMFORTABLE, comfortable.verdict)
        assertFalse(comfortable.exceedsCreditLimit)
        assertEquals(70, comfortable.projectedUtilizationPercent)
        assertEquals(30_000L, comfortable.remainingHeadroomCents)

        val tight = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 35_000L,
                tenureMonths = 12, // ends 2 mo later -> <12mo shift, 85% util -> TIGHT
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(summary),
            existingPlans = listOf(existing),
            defaultCurrency = "USD"
        )!!
        assertEquals(AffordabilityVerdict.TIGHT, tight.verdict)
        assertFalse(tight.exceedsCreditLimit)
        assertEquals(85, tight.projectedUtilizationPercent)

        val overLimit = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 65_000L,
                tenureMonths = 10,
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(summary),
            existingPlans = listOf(existing),
            defaultCurrency = "USD"
        )!!
        assertEquals(AffordabilityVerdict.OVER_LIMIT, overLimit.verdict)
        assertTrue(overLimit.exceedsCreditLimit)
        assertEquals(15_000L, overLimit.overLimitByCents)
        assertEquals(0L, overLimit.remainingHeadroomCents)

        val noLimitCard = card(id = 2L, limitCents = null)
        val noLimitSummary = CardWithSummary(noLimitCard, emptyList(), emptyList(), 0L, 0L)
        val noLimitResult = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 90_000L,
                tenureMonths = 6,
                selectedCardId = noLimitCard.id,
                startDate = startDate
            ),
            existingCards = listOf(noLimitSummary),
            existingPlans = emptyList(),
            defaultCurrency = "USD"
        )!!
        assertNull(noLimitResult.cardCreditLimitCents)
        assertNull(noLimitResult.projectedUtilizationPercent)
        assertFalse(noLimitResult.exceedsCreditLimit)
        assertNull(noLimitResult.monthlyJumpPercent)
        assertEquals(AffordabilityVerdict.COMFORTABLE, noLimitResult.verdict)
    }

    @Test
    fun `freedom date shift handles shorter, longer, and debt-free scenarios`() {
        val c = card(limitCents = 2_000_000L)
        val plan = activePlanWithInstallments(id = 1L, card = c, monthlyCents = 10_000L, monthsRemaining = 10)
        val summary = CardWithSummary(c, listOf(plan), emptyList(), 10_000L, 100_000L)
        val currentFreedom = YearMonth.from(startDate.plusMonths(9))

        // Shorter 6-month plan finishes inside existing 10-month freedom horizon
        val shorter = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 12_000L,
                tenureMonths = 6,
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(summary),
            existingPlans = listOf(plan),
            defaultCurrency = "USD"
        )!!
        assertTrue(shorter.hadExistingFreedomDate)
        assertEquals(currentFreedom, shorter.currentFreedomMonth)
        assertEquals(currentFreedom, shorter.projectedFreedomMonth)
        assertEquals(0, shorter.freedomShiftMonths)

        // Longer 18-month plan extends freedom date by 8 months
        val longer = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 18_000L,
                tenureMonths = 18,
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(summary),
            existingPlans = listOf(plan),
            defaultCurrency = "USD"
        )!!
        assertEquals(currentFreedom.plusMonths(8), longer.projectedFreedomMonth)
        assertEquals(8, longer.freedomShiftMonths)

        // Starting debt-free: new horizon equals tenureMonths
        val fresh = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 60_000L,
                tenureMonths = 12,
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(CardWithSummary(c, emptyList(), emptyList(), 0L, 0L)),
            existingPlans = emptyList(),
            defaultCurrency = "USD"
        )!!
        assertFalse(fresh.hadExistingFreedomDate)
        assertNull(fresh.currentFreedomMonth)
        assertNotNull(fresh.projectedFreedomMonth)
        assertEquals(12, fresh.freedomShiftMonths)
    }

    @Test
    fun `safe-spend caps drive comfortable, tight, over budget, and credit limit keeps precedence`() {
        val c = card(limitCents = 1_000_000L)
        val existing = activePlanWithInstallments(id = 1L, card = c, monthlyCents = 30_000L, monthsRemaining = 10)
        val summary = CardWithSummary(c, listOf(existing), emptyList(), 30_000L, 300_000L)

        // Overall cap 60,000; +10,000 => 40,000 (67%) -> COMFORTABLE
        val underCap = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 100_000L,
                tenureMonths = 10,
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(summary),
            existingPlans = listOf(existing),
            defaultCurrency = "USD",
            overallMonthlyBudgetCapCents = 60_000L
        )!!
        assertEquals(AffordabilityVerdict.COMFORTABLE, underCap.verdict)
        assertEquals(BudgetCapSeverity.NONE, underCap.budgetCapCheck.overallStatus?.severity)

        // Overall cap 45,000; +10,000 => 40,000 (89%) -> TIGHT
        val nearCap = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 100_000L,
                tenureMonths = 10,
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(summary),
            existingPlans = listOf(existing),
            defaultCurrency = "USD",
            overallMonthlyBudgetCapCents = 45_000L
        )!!
        assertEquals(AffordabilityVerdict.TIGHT, nearCap.verdict)
        assertEquals(BudgetCapSeverity.APPROACHING, nearCap.budgetCapCheck.overallStatus?.severity)

        // Overall cap 35,000; +10,000 => 40,000 (114%) -> OVER_BUDGET
        val overOverallCap = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 100_000L,
                tenureMonths = 10,
                selectedCardId = c.id,
                startDate = startDate
            ),
            existingCards = listOf(summary),
            existingPlans = listOf(existing),
            defaultCurrency = "USD",
            overallMonthlyBudgetCapCents = 35_000L
        )!!
        assertEquals(AffordabilityVerdict.OVER_BUDGET, overOverallCap.verdict)
        assertEquals(BudgetCapSeverity.EXCEEDED, overOverallCap.budgetCapCheck.overallStatus?.severity)

        // Per-card cap 35,000; +10,000 => 40,000 -> OVER_BUDGET even without overall cap
        val cappedCard = c.copy(monthlyBudgetCap = 35_000L)
        val cappedSummary = CardWithSummary(cappedCard, listOf(existing), emptyList(), 30_000L, 300_000L)
        val overCardCap = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 100_000L,
                tenureMonths = 10,
                selectedCardId = cappedCard.id,
                startDate = startDate
            ),
            existingCards = listOf(cappedSummary),
            existingPlans = listOf(existing),
            defaultCurrency = "USD",
            overallMonthlyBudgetCapCents = null
        )!!
        assertEquals(AffordabilityVerdict.OVER_BUDGET, overCardCap.verdict)
        assertEquals(BudgetCapSeverity.EXCEEDED, overCardCap.budgetCapCheck.cardStatus?.severity)

        // Exceeding BOTH credit limit and budget cap returns OVER_LIMIT
        val lowLimitCard = c.copy(creditLimit = 350_000L, monthlyBudgetCap = 35_000L)
        val lowLimitSummary = CardWithSummary(lowLimitCard, listOf(existing), emptyList(), 30_000L, 300_000L)
        val overBoth = AffordabilitySimulator.simulate(
            input = AffordabilitySimulationInput(
                purchasePriceCents = 100_000L,
                tenureMonths = 10,
                selectedCardId = lowLimitCard.id,
                startDate = startDate
            ),
            existingCards = listOf(lowLimitSummary),
            existingPlans = listOf(existing),
            defaultCurrency = "USD",
            overallMonthlyBudgetCapCents = 35_000L
        )!!
        assertEquals(AffordabilityVerdict.OVER_LIMIT, overBoth.verdict)
        assertTrue(overBoth.exceedsCreditLimit)
        assertTrue(overBoth.budgetCapCheck.isExceeded)
    }
}
