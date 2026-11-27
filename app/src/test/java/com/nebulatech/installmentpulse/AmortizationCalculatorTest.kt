package com.nebulatech.installmentpulse

import com.nebulatech.installmentpulse.domain.calculator.AmortizationCalculator
import com.nebulatech.installmentpulse.domain.model.CardNetwork
import com.nebulatech.installmentpulse.domain.model.CreditCard
import com.nebulatech.installmentpulse.domain.model.InstallmentPlan
import com.nebulatech.installmentpulse.domain.model.InstallmentStatus
import com.nebulatech.installmentpulse.domain.model.PlanStatus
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
}
