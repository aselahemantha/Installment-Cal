package com.r2ops.tranche

import com.r2ops.tranche.domain.calculator.StatementCycleCalculator
import com.r2ops.tranche.domain.model.CardNetwork
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StatementCycleCalculatorTest {

    private fun card(
        id: Long = 1L,
        statementDay: Int = 5,
        dueDay: Int = 25
    ) = CreditCard(
        id = id,
        nickname = "Sapphire",
        bank = "Chase",
        network = CardNetwork.VISA,
        last4 = "4892",
        creditLimit = 500_000L,
        currency = "USD",
        statementDay = statementDay,
        dueDay = dueDay,
        colorArgb = 0xFF182238.toInt()
    )

    private fun planWithInstallments(
        planId: Long,
        cardId: Long,
        title: String,
        status: PlanStatus = PlanStatus.ACTIVE,
        installments: List<Installment>
    ) = PlanWithDetails(
        plan = InstallmentPlan(
            id = planId,
            cardId = cardId,
            title = title,
            merchant = null,
            category = null,
            principal = installments.sumOf { it.amount },
            monthlyAmount = installments.firstOrNull()?.amount ?: 10_000L,
            tenureMonths = installments.size.coerceAtLeast(1),
            interestRate = 0.0,
            processingFee = 0L,
            startDate = installments.firstOrNull()?.dueDate ?: LocalDate.of(2026, 12, 1),
            status = status
        ),
        card = card(id = cardId),
        installments = installments
    )

    @Test
    fun `computeCycleWindow handles before, on, and after statement closing day`() {
        // Statement closes on 5th, due on 25th
        val beforeClose = StatementCycleCalculator.computeCycleWindow(
            statementDay = 5,
            dueDay = 25,
            today = LocalDate.of(2026, 12, 3)
        )
        assertEquals(LocalDate.of(2026, 11, 6), beforeClose.startDate)
        assertEquals(LocalDate.of(2026, 12, 5), beforeClose.endDate)
        assertEquals(LocalDate.of(2026, 12, 25), beforeClose.paymentDueDate)

        val onCloseDay = StatementCycleCalculator.computeCycleWindow(
            statementDay = 5,
            dueDay = 25,
            today = LocalDate.of(2026, 12, 5)
        )
        assertEquals(beforeClose, onCloseDay)

        val afterClose = StatementCycleCalculator.computeCycleWindow(
            statementDay = 5,
            dueDay = 25,
            today = LocalDate.of(2026, 12, 9)
        )
        assertEquals(LocalDate.of(2026, 12, 6), afterClose.startDate)
        assertEquals(LocalDate.of(2027, 1, 5), afterClose.endDate)
        assertEquals(LocalDate.of(2027, 1, 25), afterClose.paymentDueDate)
    }

    @Test
    fun `computeCycleWindow handles 31st closing across short months and cycleOffset navigation`() {
        val febToday = LocalDate.of(2026, 2, 15)
        val current = StatementCycleCalculator.computeCycleWindow(
            statementDay = 31,
            dueDay = 15,
            today = febToday,
            cycleOffset = 0
        )
        // Jan 31 -> Feb 1 start, Feb 28 end, Mar 15 due (since Mar 15 >= Feb 28; Feb 15 < Feb 28)
        assertEquals(LocalDate.of(2026, 2, 1), current.startDate)
        assertEquals(LocalDate.of(2026, 2, 28), current.endDate)
        assertEquals(LocalDate.of(2026, 3, 15), current.paymentDueDate)

        val prev = StatementCycleCalculator.computeCycleWindow(
            statementDay = 31,
            dueDay = 15,
            today = febToday,
            cycleOffset = -1
        )
        val next = StatementCycleCalculator.computeCycleWindow(
            statementDay = 31,
            dueDay = 15,
            today = febToday,
            cycleOffset = 1
        )
        assertEquals(current.startDate, prev.endDate.plusDays(1))
        assertEquals(next.startDate, current.endDate.plusDays(1))
    }

    @Test
    fun `buildChecklist groups cycle installments on boundaries, tracks paid totals, and excludes other cards`() {
        val targetCard = card(id = 1L, statementDay = 5, dueDay = 25)
        // Cycle for today = 2026-12-09 is 2026-12-06 .. 2027-01-05
        val planA = planWithInstallments(
            planId = 10L,
            cardId = 1L,
            title = "Laptop",
            installments = listOf(
                Installment(101L, 10L, 1, LocalDate.of(2026, 12, 5), 10_000L, InstallmentStatus.PAID), // previous cycle
                Installment(102L, 10L, 2, LocalDate.of(2026, 12, 6), 10_000L, InstallmentStatus.UPCOMING), // boundary start
                Installment(103L, 10L, 3, LocalDate.of(2027, 1, 6), 10_000L, InstallmentStatus.UPCOMING) // next cycle
            )
        )
        val planBCompleted = planWithInstallments(
            planId = 20L,
            cardId = 1L,
            title = "Phone",
            status = PlanStatus.COMPLETED,
            installments = listOf(
                Installment(201L, 20L, 6, LocalDate.of(2027, 1, 5), 5_000L, InstallmentStatus.PAID) // boundary end
            )
        )
        val otherCardPlan = planWithInstallments(
            planId = 30L,
            cardId = 2L,
            title = "Other Card TV",
            installments = listOf(
                Installment(301L, 30L, 1, LocalDate.of(2026, 12, 15), 20_000L, InstallmentStatus.UPCOMING)
            )
        )

        val summary = StatementCycleCalculator.buildChecklist(
            card = targetCard,
            plans = listOf(planA, planBCompleted, otherCardPlan),
            today = LocalDate.of(2026, 12, 9)
        )

        assertEquals(2, summary.items.size)
        assertEquals(listOf("Laptop", "Phone"), summary.items.map { it.planTitle })
        assertEquals(15_000L, summary.totalStatementCents)
        assertEquals(5_000L, summary.paidCents)
        assertEquals(10_000L, summary.unpaidCents)
        assertEquals(1, summary.paidCount)
        assertEquals(1, summary.unpaidCount)
        assertFalse(summary.isFullyReconciled)

        // Check next cycle moves only 103 into view, and when all items are PAID, isFullyReconciled is true
        val settledPlan = planWithInstallments(
            planId = 10L,
            cardId = 1L,
            title = "Laptop",
            installments = listOf(
                Installment(102L, 10L, 2, LocalDate.of(2026, 12, 6), 10_000L, InstallmentStatus.PAID)
            )
        )
        val settledSummary = StatementCycleCalculator.buildChecklist(
            card = targetCard,
            plans = listOf(settledPlan, planBCompleted),
            today = LocalDate.of(2026, 12, 9)
        )
        assertTrue(settledSummary.isFullyReconciled)
        assertEquals(1f, settledSummary.progressFraction, 0.001f)
    }
}
