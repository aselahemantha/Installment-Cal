package com.r2ops.tranche.domain.calculator

import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import java.time.LocalDate
import java.time.YearMonth

data class StatementCycleWindow(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val paymentDueDate: LocalDate
)

data class StatementChecklistItem(
    val planId: Long,
    val planTitle: String,
    val installmentId: Long,
    val installmentNumber: Int,
    val totalInstallments: Int,
    val dueDate: LocalDate,
    val amountCents: Long,
    val isPaid: Boolean,
    val status: InstallmentStatus
)

data class StatementReconciliationSummary(
    val cycle: StatementCycleWindow,
    val items: List<StatementChecklistItem>,
    val totalStatementCents: Long,
    val paidCents: Long,
    val unpaidCents: Long,
    val paidCount: Int,
    val unpaidCount: Int
) {
    val isFullyReconciled: Boolean
        get() = items.isNotEmpty() && unpaidCount == 0

    val progressFraction: Float
        get() = if (items.isNotEmpty()) paidCount.toFloat() / items.size.toFloat() else 0f
}

object StatementCycleCalculator {

    private fun clampDay(ym: YearMonth, day: Int): LocalDate =
        ym.atDay(day.coerceIn(1, ym.lengthOfMonth()))

    fun computeCycleWindow(
        statementDay: Int,
        dueDay: Int,
        today: LocalDate = LocalDate.now(),
        cycleOffset: Int = 0
    ): StatementCycleWindow {
        val safeStatementDay = statementDay.coerceIn(1, 31)
        val safeDueDay = dueDay.coerceIn(1, 31)

        val currentYm = YearMonth.from(today)
        val thisMonthClose = clampDay(currentYm, safeStatementDay)
        val baseCloseYm = if (!today.isAfter(thisMonthClose)) {
            currentYm
        } else {
            currentYm.plusMonths(1)
        }

        val targetCloseYm = baseCloseYm.plusMonths(cycleOffset.toLong())
        val endDate = clampDay(targetCloseYm, safeStatementDay)
        val prevCloseDate = clampDay(targetCloseYm.minusMonths(1), safeStatementDay)
        val startDate = prevCloseDate.plusDays(1)

        val sameMonthDue = clampDay(targetCloseYm, safeDueDay)
        val paymentDueDate = if (!sameMonthDue.isBefore(endDate)) {
            sameMonthDue
        } else {
            clampDay(targetCloseYm.plusMonths(1), safeDueDay)
        }

        return StatementCycleWindow(
            startDate = startDate,
            endDate = endDate,
            paymentDueDate = paymentDueDate
        )
    }

    fun buildChecklist(
        card: CreditCard,
        plans: List<PlanWithDetails>,
        today: LocalDate = LocalDate.now(),
        cycleOffset: Int = 0
    ): StatementReconciliationSummary {
        val cycle = computeCycleWindow(
            statementDay = card.statementDay,
            dueDay = card.dueDay,
            today = today,
            cycleOffset = cycleOffset
        )

        val items = plans
            .filter { it.plan.cardId == card.id && it.plan.status != PlanStatus.FORECLOSED }
            .flatMap { pwd ->
                pwd.installments
                    .filter { inst ->
                        !inst.dueDate.isBefore(cycle.startDate) && !inst.dueDate.isAfter(cycle.endDate)
                    }
                    .map { inst ->
                        StatementChecklistItem(
                            planId = pwd.plan.id,
                            planTitle = pwd.plan.title,
                            installmentId = inst.id,
                            installmentNumber = inst.number,
                            totalInstallments = pwd.totalCount,
                            dueDate = inst.dueDate,
                            amountCents = inst.amount,
                            isPaid = inst.status == InstallmentStatus.PAID,
                            status = inst.status
                        )
                    }
            }
            .sortedWith(
                compareBy<StatementChecklistItem>(
                    { it.dueDate },
                    { it.planTitle },
                    { it.installmentNumber }
                )
            )

        val totalStatementCents = items.sumOf { it.amountCents }
        val paidItems = items.filter { it.isPaid }
        val paidCents = paidItems.sumOf { it.amountCents }
        val unpaidCents = (totalStatementCents - paidCents).coerceAtLeast(0L)
        val paidCount = paidItems.size
        val unpaidCount = items.size - paidCount

        return StatementReconciliationSummary(
            cycle = cycle,
            items = items,
            totalStatementCents = totalStatementCents,
            paidCents = paidCents,
            unpaidCents = unpaidCents,
            paidCount = paidCount,
            unpaidCount = unpaidCount
        )
    }
}
