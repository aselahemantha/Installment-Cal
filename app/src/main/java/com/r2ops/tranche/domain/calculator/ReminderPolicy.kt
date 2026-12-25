package com.r2ops.tranche.domain.calculator

import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class PlanReminderDecision(
    val planId: Long,
    val installmentId: Long,
    val daysUntil: Int,
    val isFinalInstallment: Boolean
)

data class OverduePlanAlertDecision(
    val planId: Long,
    val installmentId: Long,
    val overdueCount: Int,
    val overdueTotalCents: Long,
    val daysOverdue: Int,
    val oldestDueDate: LocalDate
)

data class CardDueReminderDecision(
    val cardId: Long,
    val dueDate: LocalDate,
    val daysUntilDue: Int,
    val unpaidCount: Int,
    val unpaidTotalCents: Long
)

object ReminderPolicy {

    fun evaluatePlanReminder(
        planWithDetails: PlanWithDetails,
        reminderDaysBefore: Int,
        today: LocalDate
    ): PlanReminderDecision? {
        if (planWithDetails.plan.status != PlanStatus.ACTIVE) return null
        val next = planWithDetails.nextUpcomingInstallment ?: return null
        val windowDays = reminderDaysBefore.coerceAtLeast(0)
        val daysUntil = ChronoUnit.DAYS.between(today, next.dueDate).toInt()
        if (daysUntil !in 0..windowDays) return null

        val isFinal = planWithDetails.remainingCount == 1 && next.status == InstallmentStatus.UPCOMING
        return PlanReminderDecision(
            planId = planWithDetails.plan.id,
            installmentId = next.id,
            daysUntil = daysUntil,
            isFinalInstallment = isFinal
        )
    }

    fun evaluateOverduePlanAlert(
        planWithDetails: PlanWithDetails,
        today: LocalDate
    ): OverduePlanAlertDecision? {
        if (planWithDetails.plan.status != PlanStatus.ACTIVE) return null
        val overdue = planWithDetails.installments
            .filter { inst ->
                inst.status == InstallmentStatus.MISSED ||
                    (inst.status == InstallmentStatus.UPCOMING && inst.dueDate.isBefore(today))
            }
            .sortedBy { it.dueDate }
        val oldest = overdue.firstOrNull() ?: return null
        val daysOverdue = ChronoUnit.DAYS.between(oldest.dueDate, today).toInt().coerceAtLeast(1)
        return OverduePlanAlertDecision(
            planId = planWithDetails.plan.id,
            installmentId = oldest.id,
            overdueCount = overdue.size,
            overdueTotalCents = overdue.sumOf { it.amount },
            daysOverdue = daysOverdue,
            oldestDueDate = oldest.dueDate
        )
    }

    fun evaluateCardDueReminder(
        card: CreditCard,
        plansForCard: List<PlanWithDetails>,
        reminderDaysBefore: Int,
        today: LocalDate
    ): CardDueReminderDecision? {
        if (card.archived) return null
        val currentMonthDue = runCatching {
            today.withDayOfMonth(card.dueDay.coerceAtMost(today.lengthOfMonth()))
        }.getOrNull() ?: return null
        val targetDate = if (currentMonthDue.isBefore(today)) {
            val nextMonth = today.plusMonths(1)
            nextMonth.withDayOfMonth(card.dueDay.coerceAtMost(nextMonth.lengthOfMonth()))
        } else {
            currentMonthDue
        }

        val windowDays = reminderDaysBefore.coerceAtLeast(0)
        val daysUntilDue = ChronoUnit.DAYS.between(today, targetDate).toInt()
        if (daysUntilDue !in 0..windowDays) return null

        val matchingCycle = listOf(-1, 0, 1)
            .map { offset ->
                StatementCycleCalculator.buildChecklist(
                    card = card,
                    plans = plansForCard,
                    today = today,
                    cycleOffset = offset
                )
            }
            .firstOrNull { it.cycle.paymentDueDate == targetDate }

        if (matchingCycle != null) {
            if (matchingCycle.unpaidCount == 0) return null
            return CardDueReminderDecision(
                cardId = card.id,
                dueDate = targetDate,
                daysUntilDue = daysUntilDue,
                unpaidCount = matchingCycle.unpaidCount,
                unpaidTotalCents = matchingCycle.unpaidCents
            )
        }

        val fallbackUnpaid = plansForCard
            .filter { it.plan.status == PlanStatus.ACTIVE }
            .flatMap { it.installments }
            .filter { it.status != InstallmentStatus.PAID && !it.dueDate.isAfter(targetDate) }

        if (fallbackUnpaid.isEmpty()) return null
        return CardDueReminderDecision(
            cardId = card.id,
            dueDate = targetDate,
            daysUntilDue = daysUntilDue,
            unpaidCount = fallbackUnpaid.size,
            unpaidTotalCents = fallbackUnpaid.sumOf { it.amount }
        )
    }

    fun isCardUpcomingStatementSettled(
        card: CreditCard,
        plansForCard: List<PlanWithDetails>,
        today: LocalDate
    ): Boolean = evaluateCardDueReminder(
        card = card,
        plansForCard = plansForCard,
        reminderDaysBefore = 31,
        today = today
    ) == null
}
