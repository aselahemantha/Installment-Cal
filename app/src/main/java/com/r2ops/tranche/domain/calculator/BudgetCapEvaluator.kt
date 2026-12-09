package com.r2ops.tranche.domain.calculator

import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import kotlin.math.roundToInt

enum class BudgetCapSeverity {
    NONE,
    APPROACHING,
    EXCEEDED
}

data class BudgetCapStatus(
    val label: String,
    val currentCents: Long,
    val projectedCents: Long,
    val capCents: Long,
    val utilizationFraction: Float,
    val utilizationPercent: Int,
    val overByCents: Long,
    val remainingCents: Long,
    val severity: BudgetCapSeverity
)

data class PlanBudgetCheckResult(
    val overallStatus: BudgetCapStatus?,
    val cardStatus: BudgetCapStatus?
) {
    val hasWarning: Boolean
        get() = (overallStatus != null && overallStatus.severity != BudgetCapSeverity.NONE) ||
            (cardStatus != null && cardStatus.severity != BudgetCapSeverity.NONE)

    val isExceeded: Boolean
        get() = overallStatus?.severity == BudgetCapSeverity.EXCEEDED ||
            cardStatus?.severity == BudgetCapSeverity.EXCEEDED
}

object BudgetCapEvaluator {

    private const val APPROACHING_THRESHOLD_PERCENT = 85

    fun evaluateCap(
        currentCents: Long,
        additionalCents: Long = 0L,
        capCents: Long?,
        label: String = ""
    ): BudgetCapStatus? {
        if (capCents == null || capCents <= 0L) return null
        val safeCurrent = currentCents.coerceAtLeast(0L)
        val projected = (safeCurrent + additionalCents).coerceAtLeast(0L)
        val fraction = (projected.toFloat() / capCents.toFloat()).coerceIn(0f, 1f)
        val percent = ((projected.toDouble() / capCents.toDouble()) * 100.0)
            .roundToInt()
            .coerceAtLeast(0)
        val overBy = (projected - capCents).coerceAtLeast(0L)
        val remaining = (capCents - projected).coerceAtLeast(0L)
        val severity = when {
            projected > capCents -> BudgetCapSeverity.EXCEEDED
            percent >= APPROACHING_THRESHOLD_PERCENT -> BudgetCapSeverity.APPROACHING
            else -> BudgetCapSeverity.NONE
        }

        return BudgetCapStatus(
            label = label,
            currentCents = safeCurrent,
            projectedCents = projected,
            capCents = capCents,
            utilizationFraction = fraction,
            utilizationPercent = percent,
            overByCents = overBy,
            remainingCents = remaining,
            severity = severity
        )
    }

    fun evaluatePlanImpact(
        existingPlans: List<PlanWithDetails>,
        editingPlanId: Long?,
        targetCard: CreditCard?,
        newMonthlyCents: Long,
        overallCapCents: Long?
    ): PlanBudgetCheckResult {
        val activeOtherPlans = existingPlans.filter {
            it.plan.status == PlanStatus.ACTIVE && it.plan.id != editingPlanId
        }
        val existingOverall = activeOtherPlans.sumOf { it.plan.monthlyAmount }
        val existingCard = targetCard?.let { card ->
            activeOtherPlans.filter { it.plan.cardId == card.id }.sumOf { it.plan.monthlyAmount }
        } ?: 0L
        val safeAdditional = newMonthlyCents.coerceAtLeast(0L)

        val overallStatus = evaluateCap(
            currentCents = existingOverall,
            additionalCents = safeAdditional,
            capCents = overallCapCents
        )
        val cardStatus = targetCard?.let { card ->
            evaluateCap(
                currentCents = existingCard,
                additionalCents = safeAdditional,
                capCents = card.monthlyBudgetCap,
                label = card.nickname
            )
        }

        return PlanBudgetCheckResult(
            overallStatus = overallStatus,
            cardStatus = cardStatus
        )
    }
}
