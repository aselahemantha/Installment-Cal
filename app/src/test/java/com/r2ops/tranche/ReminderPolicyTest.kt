package com.r2ops.tranche

import com.r2ops.tranche.domain.calculator.ReminderPolicy
import com.r2ops.tranche.domain.model.CardNetwork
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

class ReminderPolicyTest {

    private val today = LocalDate.of(2026, 12, 23)

    private fun card(
        id: Long = 1L,
        statementDay: Int = 5,
        dueDay: Int = 25,
        archived: Boolean = false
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
        colorArgb = 0xFF182238.toInt(),
        archived = archived
    )

    private fun planWithDetails(
        id: Long,
        card: CreditCard,
        status: PlanStatus = PlanStatus.ACTIVE,
        installments: List<Installment>
    ) = PlanWithDetails(
        plan = InstallmentPlan(
            id = id,
            cardId = card.id,
            title = "Plan $id",
            merchant = null,
            category = null,
            principal = installments.sumOf { it.amount },
            monthlyAmount = installments.firstOrNull()?.amount ?: 10_000L,
            tenureMonths = installments.size.coerceAtLeast(1),
            interestRate = 0.0,
            processingFee = 0L,
            startDate = installments.firstOrNull()?.dueDate ?: today,
            status = status
        ),
        card = card,
        installments = installments
    )

    @Test
    fun `paid current installment suppresses plan deduction reminder`() {
        val c = card()
        val pwd = planWithDetails(
            id = 1L,
            card = c,
            installments = listOf(
                Installment(10L, 1L, 1, today.plusDays(1), 10_000L, InstallmentStatus.PAID, paidDate = today),
                Installment(11L, 1L, 2, today.plusMonths(1), 10_000L, InstallmentStatus.UPCOMING)
            )
        )

        assertNull(ReminderPolicy.evaluatePlanReminder(pwd, reminderDaysBefore = 2, today = today))
    }

    @Test
    fun `unpaid plan reminder respects reminderDaysBefore window and final installment flag`() {
        val c = card()
        val threeDaysOut = planWithDetails(
            id = 1L,
            card = c,
            installments = listOf(
                Installment(10L, 1L, 1, today.plusDays(3), 10_000L, InstallmentStatus.UPCOMING)
            )
        )
        assertNull(ReminderPolicy.evaluatePlanReminder(threeDaysOut, reminderDaysBefore = 2, today = today))

        val twoDaysOutFinal = planWithDetails(
            id = 2L,
            card = c,
            installments = listOf(
                Installment(20L, 2L, 1, today.minusMonths(1), 10_000L, InstallmentStatus.PAID),
                Installment(21L, 2L, 2, today.plusDays(2), 10_000L, InstallmentStatus.UPCOMING)
            )
        )
        val decision = ReminderPolicy.evaluatePlanReminder(twoDaysOutFinal, reminderDaysBefore = 2, today = today)
        assertNotNull(decision)
        assertEquals(2, decision!!.daysUntil)
        assertTrue(decision.isFinalInstallment)
    }

    @Test
    fun `card due reminder skips when matching cycle is fully paid or empty`() {
        // today = 2026-12-23; statementDay = 5, dueDay = 25 -> matching cycle for Dec 25 due is Nov 6 .. Dec 5
        val c = card(statementDay = 5, dueDay = 25)
        val allPaidCycle = planWithDetails(
            id = 1L,
            card = c,
            installments = listOf(
                Installment(10L, 1L, 1, LocalDate.of(2026, 11, 20), 15_000L, InstallmentStatus.PAID, paidDate = today)
            )
        )

        assertNull(ReminderPolicy.evaluateCardDueReminder(c, listOf(allPaidCycle), reminderDaysBefore = 2, today = today))
        assertTrue(ReminderPolicy.isCardUpcomingStatementSettled(c, listOf(allPaidCycle), today = today))
        assertNull(ReminderPolicy.evaluateCardDueReminder(c, emptyList(), reminderDaysBefore = 2, today = today))
    }

    @Test
    fun `card due reminder fires within 2 days when matching cycle has unpaid EMIs`() {
        val c = card(statementDay = 5, dueDay = 25)
        val unpaidCycle = planWithDetails(
            id = 1L,
            card = c,
            installments = listOf(
                Installment(10L, 1L, 1, LocalDate.of(2026, 11, 15), 12_000L, InstallmentStatus.UPCOMING),
                Installment(11L, 1L, 2, LocalDate.of(2026, 12, 1), 8_000L, InstallmentStatus.PAID)
            )
        )

        assertFalse(ReminderPolicy.isCardUpcomingStatementSettled(c, listOf(unpaidCycle), today = today))
        val decision = ReminderPolicy.evaluateCardDueReminder(c, listOf(unpaidCycle), reminderDaysBefore = 2, today = today)
        assertNotNull(decision)
        assertEquals(2, decision!!.daysUntilDue)
        assertEquals(1, decision.unpaidCount)
        assertEquals(12_000L, decision.unpaidTotalCents)
    }
}
