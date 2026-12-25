package com.r2ops.tranche

import com.r2ops.tranche.domain.calculator.AmortizationCalculator
import com.r2ops.tranche.domain.model.CardNetwork
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.InterestType
import com.r2ops.tranche.domain.model.PaymentFrequency
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class AmortizationCalculatorTest {

    @Test
    fun zeroInterestMonthlyAndSchedulePreservePrincipal() {
        val principal = 100_000L // $1,000.00
        val tenure = 3
        val monthly = AmortizationCalculator.calculateMonthlyAmount(principal, tenure, 0.0)
        assertEquals(33_333L, monthly)

        val plan = InstallmentPlan(
            id = 1L,
            cardId = 1L,
            title = "Test Plan",
            merchant = "Store",
            category = "Electronics",
            principal = principal,
            monthlyAmount = monthly,
            tenureMonths = tenure,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = LocalDate.of(2026, 1, 15)
        )
        val schedule = AmortizationCalculator.generateSchedule(plan)
        assertEquals(3, schedule.size)
        assertEquals(principal, schedule.sumOf { it.amount })
        assertEquals(LocalDate.of(2026, 1, 15), schedule[0].dueDate)
        assertEquals(LocalDate.of(2026, 2, 15), schedule[1].dueDate)
        assertEquals(LocalDate.of(2026, 3, 15), schedule[2].dueDate)
    }

    @Test
    fun interestBearingMonthlyExceedsZeroAprMonthly() {
        val principal = 240_000L // $2,400
        val tenure = 12
        val zeroApr = AmortizationCalculator.calculateMonthlyAmount(principal, tenure, 0.0)
        val interestMonthly = AmortizationCalculator.calculateMonthlyAmount(principal, tenure, 12.0)

        assertEquals(20_000L, zeroApr)
        assertTrue("Interest-bearing PMT ($interestMonthly) should exceed $zeroApr", interestMonthly > zeroApr)
    }

    @Test
    fun earlySettlementComputesInterestSavings() {
        val plan = InstallmentPlan(
            id = 10L,
            cardId = 1L,
            title = "Camera",
            merchant = "B&H",
            category = "Electronics",
            principal = 120_000L,
            monthlyAmount = 11_000L,
            tenureMonths = 12,
            interestRate = 18.0,
            processingFee = 0L,
            startDate = LocalDate.of(2026, 1, 10)
        )
        val schedule = AmortizationCalculator.generateSchedule(plan).map {
            if (it.number <= 4) it.copy(status = InstallmentStatus.PAID) else it
        }

        val settlement = AmortizationCalculator.calculateEarlySettlement(plan, schedule)
        assertEquals(8, settlement.remainingInstallments)
        assertEquals(88_000L, settlement.remainingScheduledCents)
        assertTrue(settlement.estimatedSavingsCents > 0L)
        assertTrue(settlement.netSettlementCents < settlement.remainingScheduledCents)
    }

    @Test
    fun monthlyProjectionDecaysToZeroAfterFinalInstallment() {
        val card = CreditCard(
            id = 1L,
            nickname = "Chase",
            bank = "Chase",
            network = CardNetwork.VISA,
            last4 = "4892",
            creditLimit = 1_500_000L,
            statementDay = 5,
            dueDay = 12,
            colorArgb = 0xFF1A237E.toInt()
        )
        val start = LocalDate.of(2026, 11, 15)
        val plan = InstallmentPlan(
            id = 1L,
            cardId = 1L,
            title = "Laptop",
            merchant = "Apple",
            category = "Electronics",
            principal = 60_000L,
            monthlyAmount = 20_000L,
            tenureMonths = 3,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = start,
            status = PlanStatus.ACTIVE
        )
        val schedule = AmortizationCalculator.generateSchedule(plan)
        val projection = AmortizationCalculator.buildMonthlyProjection(
            plans = listOf(plan),
            installments = schedule,
            cards = listOf(card),
            startMonth = YearMonth.of(2026, 11),
            months = 6
        )

        assertEquals(6, projection.size)
        assertEquals(20_000L, projection[0].totalCents)
        assertEquals(20_000L, projection[1].totalCents)
        assertEquals(20_000L, projection[2].totalCents)
        assertEquals(0L, projection[3].totalCents)

        val freedom = AmortizationCalculator.computeFreedomDate(listOf(plan), schedule)
        assertNotNull(freedom)
        assertEquals(YearMonth.of(2027, 1), freedom)
    }

    @Test
    fun effectiveAprReflectsProcessingFeeOnZeroAprPlan() {
        val effectiveApr = AmortizationCalculator.calculateEffectiveAnnualRate(
            principalCents = 100_000L,
            monthlyAmountCents = 8_333L,
            tenureMonths = 12,
            processingFeeCents = 5_000L // $50 upfront fee -> $950 net disbursed
        )
        assertTrue("Effective APR ($effectiveApr) should be > 0 when processing fee is charged", effectiveApr > 0.0)
        assertTrue("Effective APR ($effectiveApr) should be reasonable (< 25%)", effectiveApr < 25.0)
    }

    @Test
    fun earlySettlementAppliesForeclosureFeeAndScheduleClampsMonthEndDates() {
        val plan = InstallmentPlan(
            id = 2L,
            cardId = 1L,
            title = "Phone",
            merchant = "Store",
            category = "Electronics",
            principal = 120_000L,
            monthlyAmount = 40_000L,
            tenureMonths = 3,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = LocalDate.of(2026, 1, 31),
            status = PlanStatus.ACTIVE
        )
        val schedule = AmortizationCalculator.generateSchedule(plan)
        assertEquals(LocalDate.of(2026, 1, 31), schedule[0].dueDate)
        assertEquals(LocalDate.of(2026, 2, 28), schedule[1].dueDate)
        assertEquals(LocalDate.of(2026, 3, 31), schedule[2].dueDate)

        val settlementWithFee = AmortizationCalculator.calculateEarlySettlement(
            plan = plan,
            installments = schedule,
            foreclosureFeePct = 2.0
        )
        assertEquals(2_400L, settlementWithFee.foreclosureFeeCents)
        assertEquals(122_400L, settlementWithFee.netSettlementCents)
    }

    @Test
    fun completedAndForeclosedPlansExcludedFromProjectionAndFreedomDate() {
        val card = CreditCard(
            id = 1L,
            nickname = "Visa",
            bank = "Bank",
            network = CardNetwork.VISA,
            last4 = "1111",
            creditLimit = 500_000L,
            statementDay = 1,
            dueDay = 15,
            colorArgb = 0xFF000000.toInt()
        )
        val completedPlan = InstallmentPlan(
            id = 1L,
            cardId = 1L,
            title = "Done",
            merchant = null,
            category = null,
            principal = 30_000L,
            monthlyAmount = 10_000L,
            tenureMonths = 3,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = LocalDate.of(2026, 11, 1),
            status = PlanStatus.COMPLETED
        )
        val schedule = AmortizationCalculator.generateSchedule(completedPlan)

        val projection = AmortizationCalculator.buildMonthlyProjection(
            plans = listOf(completedPlan),
            installments = schedule,
            cards = listOf(card),
            startMonth = YearMonth.of(2026, 11),
            months = 4
        )
        assertTrue(projection.all { it.totalCents == 0L })
        assertEquals(null, AmortizationCalculator.computeFreedomDate(listOf(completedPlan), schedule))
    }

    @Test
    fun zeroOrInvalidInputsReturnSafeZeroAndEmptySchedule() {
        assertEquals(0L, AmortizationCalculator.calculateMonthlyAmount(0L, 12, 0.0))
        assertEquals(0L, AmortizationCalculator.calculateMonthlyAmount(10_000L, 0, 12.0))

        val invalidPlan = InstallmentPlan(
            id = 9L,
            cardId = 1L,
            title = "Invalid",
            merchant = null,
            category = null,
            principal = 10_000L,
            monthlyAmount = 1_000L,
            tenureMonths = 0,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = LocalDate.of(2026, 1, 1)
        )
        assertTrue(AmortizationCalculator.generateSchedule(invalidPlan).isEmpty())
    }

    @Test
    fun monthlyProjectionTracksPerCardAmountsAndPlanCountsAcrossMonths() {
        val cardA = CreditCard(
            id = 1L,
            nickname = "Sapphire",
            bank = "Chase",
            network = CardNetwork.VISA,
            last4 = "1111",
            creditLimit = 500_000L,
            statementDay = 1,
            dueDay = 15,
            colorArgb = 0xFF1D4ED8.toInt()
        )
        val cardB = CreditCard(
            id = 2L,
            nickname = "Amex Gold",
            bank = "Amex",
            network = CardNetwork.AMEX,
            last4 = "2222",
            creditLimit = 500_000L,
            statementDay = 5,
            dueDay = 20,
            colorArgb = 0xFF0F766E.toInt()
        )

        val planA1 = InstallmentPlan(
            id = 10L,
            cardId = 1L,
            title = "Headphones",
            merchant = "Sony",
            category = "Electronics",
            principal = 20_000L,
            monthlyAmount = 10_000L,
            tenureMonths = 2,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = LocalDate.of(2026, 12, 1),
            status = PlanStatus.ACTIVE
        )
        val planA2 = InstallmentPlan(
            id = 11L,
            cardId = 1L,
            title = "Laptop",
            merchant = "Apple",
            category = "Electronics",
            principal = 100_000L,
            monthlyAmount = 25_000L,
            tenureMonths = 4,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = LocalDate.of(2026, 12, 10),
            status = PlanStatus.ACTIVE
        )
        val planB1 = InstallmentPlan(
            id = 12L,
            cardId = 2L,
            title = "Flights",
            merchant = "Airline",
            category = "Travel",
            principal = 45_000L,
            monthlyAmount = 15_000L,
            tenureMonths = 3,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = LocalDate.of(2026, 12, 15),
            status = PlanStatus.ACTIVE
        )

        val allPlans = listOf(planA1, planA2, planB1)
        val allInstallments = allPlans.flatMap { AmortizationCalculator.generateSchedule(it) }

        val projection = AmortizationCalculator.buildMonthlyProjection(
            plans = allPlans,
            installments = allInstallments,
            cards = listOf(cardA, cardB),
            startMonth = YearMonth.of(2026, 12),
            months = 5
        )

        // Month 0 (Dec 2026): Card A has 2 plans (35,000), Card B has 1 plan (15,000)
        assertEquals(50_000L, projection[0].totalCents)
        assertEquals(35_000L, projection[0].byCardCents[1L])
        assertEquals(15_000L, projection[0].byCardCents[2L])
        assertEquals(2, projection[0].byCardPlanCounts[1L])
        assertEquals(1, projection[0].byCardPlanCounts[2L])

        // Month 1 (Jan 2027): still 2 plans on Card A, 1 on Card B
        assertEquals(50_000L, projection[1].totalCents)
        assertEquals(2, projection[1].byCardPlanCounts[1L])

        // Month 2 (Feb 2027): planA1 finished -> Card A drops to 1 plan (25,000), Card B has 1 (15,000)
        assertEquals(40_000L, projection[2].totalCents)
        assertEquals(25_000L, projection[2].byCardCents[1L])
        assertEquals(15_000L, projection[2].byCardCents[2L])
        assertEquals(1, projection[2].byCardPlanCounts[1L])
        assertEquals(1, projection[2].byCardPlanCounts[2L])

        // Month 3 (Mar 2027): planB1 finished -> Card A has 1 plan (25,000), Card B has none
        assertEquals(25_000L, projection[3].totalCents)
        assertEquals(25_000L, projection[3].byCardCents[1L])
        assertEquals(null, projection[3].byCardCents[2L])
        assertEquals(1, projection[3].byCardPlanCounts[1L])
        assertEquals(null, projection[3].byCardPlanCounts[2L])

        // Month 4 (Apr 2027): all plans finished
        assertEquals(0L, projection[4].totalCents)
        assertTrue(projection[4].byCardPlanCounts.isEmpty())
    }

    @Test
    fun zeroInterestPlanWithUpfrontProcessingFeeHasZeroEarlySettlementSavings() {
        val plan = InstallmentPlan(
            id = 20L,
            cardId = 1L,
            title = "Insurance",
            merchant = "PolicyCo",
            category = "Insurance",
            principal = 120_000L,
            monthlyAmount = 10_000L,
            tenureMonths = 12,
            interestRate = 0.0,
            processingFee = 5_000L,
            startDate = LocalDate.of(2026, 12, 1),
            status = PlanStatus.ACTIVE
        )
        val schedule = AmortizationCalculator.generateSchedule(plan)
        val settlement = AmortizationCalculator.calculateEarlySettlement(plan, schedule)

        assertEquals(0L, settlement.estimatedSavingsCents)
        assertEquals(120_000L, settlement.netSettlementCents)
    }

    @Test
    fun capitalizedProcessingFeeSplitsAcrossInstallmentsWithoutDoubleCountingCostOrApr() {
        val principalCents = 100_000L
        val feeCents = 5_000L
        val monthlyCents = AmortizationCalculator.calculateMonthlyAmount(
            principalCents = principalCents + feeCents,
            tenureMonths = 12,
            annualInterestRatePct = 0.0
        )
        assertEquals(8_750L, monthlyCents)

        val plan = InstallmentPlan(
            id = 21L,
            cardId = 1L,
            title = "Vehicle Service",
            merchant = "AutoCare",
            category = "Automotive",
            principal = principalCents,
            monthlyAmount = monthlyCents,
            tenureMonths = 12,
            interestRate = 0.0,
            processingFee = feeCents,
            includeFeeInInstallments = true,
            startDate = LocalDate.of(2026, 12, 1),
            status = PlanStatus.ACTIVE
        )

        val schedule = AmortizationCalculator.generateSchedule(plan)
        assertEquals(12, schedule.size)
        assertEquals(principalCents + feeCents, schedule.sumOf { it.amount })

        val details = PlanWithDetails(plan = plan, card = null, installments = schedule)
        assertEquals(principalCents + feeCents, details.totalCostCents)

        val apr = AmortizationCalculator.calculateEffectiveAnnualRate(
            principalCents = principalCents,
            monthlyAmountCents = monthlyCents,
            tenureMonths = 12,
            processingFeeCents = feeCents,
            includeFeeInInstallments = true
        )
        assertTrue("Expected positive reasonable APR for 5% split fee, got $apr", apr in 5.0..15.0)

        val settlement = AmortizationCalculator.calculateEarlySettlement(plan, schedule)
        assertEquals(0L, settlement.estimatedSavingsCents)
    }

    @Test
    fun flatMonthlyRateComputesAddOnInterestAndHigherEffectiveApr() {
        // 1.0%/mo flat on $1,200 for 12 months => $144 total interest => $1,344 / 12 = $112.00/mo
        val flatMonthly = AmortizationCalculator.calculateMonthlyAmount(
            principalCents = 120_000L,
            tenureMonths = 12,
            annualInterestRatePct = 1.0,
            interestType = InterestType.FLAT_RATE,
            frequency = PaymentFrequency.MONTHLY
        )
        assertEquals(11_200L, flatMonthly)

        val effectiveApr = AmortizationCalculator.calculateEffectiveAnnualRate(
            principalCents = 120_000L,
            monthlyAmountCents = flatMonthly,
            tenureMonths = 12,
            processingFeeCents = 0L,
            frequency = PaymentFrequency.MONTHLY
        )
        // 1% flat monthly ≈ 21.5% effective reducing APR
        assertTrue("Expected flat 1%/mo APR near 21.5%, got $effectiveApr", effectiveApr in 20.0..23.0)
    }

    @Test
    fun biWeeklyAndWeeklyBnplSchedulesAdvanceDatesAndComputeMonthlyEquivalent() {
        val start = LocalDate.of(2026, 12, 1)
        val biWeeklyAmount = AmortizationCalculator.calculateMonthlyAmount(
            principalCents = 40_000L,
            tenureMonths = 4,
            annualInterestRatePct = 0.0,
            frequency = PaymentFrequency.BI_WEEKLY
        )
        assertEquals(10_000L, biWeeklyAmount)

        val biWeeklyPlan = InstallmentPlan(
            id = 30L,
            cardId = 1L,
            title = "Pay-in-4 Sneakers",
            merchant = "Store",
            category = "Shopping",
            principal = 40_000L,
            monthlyAmount = biWeeklyAmount,
            tenureMonths = 4,
            interestRate = 0.0,
            processingFee = 0L,
            frequency = PaymentFrequency.BI_WEEKLY,
            startDate = start
        )
        val biWeeklySchedule = AmortizationCalculator.generateSchedule(biWeeklyPlan)
        assertEquals(4, biWeeklySchedule.size)
        assertEquals(start, biWeeklySchedule[0].dueDate)
        assertEquals(start.plusDays(14), biWeeklySchedule[1].dueDate)
        assertEquals(start.plusDays(28), biWeeklySchedule[2].dueDate)
        assertEquals(start.plusDays(42), biWeeklySchedule[3].dueDate)
        assertEquals(start.plusDays(42), PaymentFrequency.BI_WEEKLY.expectedEndDate(start, 4))
        // $100 * (26 / 12) = $216.67/mo
        assertEquals(21_667L, biWeeklyPlan.monthlyEquivalentCents)

        val weeklyPlan = biWeeklyPlan.copy(
            id = 31L,
            frequency = PaymentFrequency.WEEKLY
        )
        val weeklySchedule = AmortizationCalculator.generateSchedule(weeklyPlan)
        assertEquals(start, weeklySchedule[0].dueDate)
        assertEquals(start.plusDays(7), weeklySchedule[1].dueDate)
        assertEquals(start.plusDays(14), weeklySchedule[2].dueDate)
        assertEquals(start.plusDays(21), weeklySchedule[3].dueDate)
        // $100 * (52 / 12) = $433.33/mo
        assertEquals(43_333L, weeklyPlan.monthlyEquivalentCents)
    }
}
