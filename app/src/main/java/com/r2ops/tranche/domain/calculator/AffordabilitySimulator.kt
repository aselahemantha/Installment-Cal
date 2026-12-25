package com.r2ops.tranche.domain.calculator

import com.r2ops.tranche.domain.model.CardWithSummary
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

enum class AffordabilityVerdict {
    COMFORTABLE,
    TIGHT,
    OVER_BUDGET,
    OVER_LIMIT
}

data class AffordabilitySimulationInput(
    val purchasePriceCents: Long,
    val tenureMonths: Int,
    val annualInterestRatePct: Double = 0.0,
    val processingFeeCents: Long = 0L,
    val includeFeeInInstallments: Boolean = false,
    val selectedCardId: Long? = null,
    val startDate: LocalDate = LocalDate.now()
)

data class AffordabilitySimulationResult(
    // Economics
    val financedPrincipalCents: Long,
    val newMonthlyEmiCents: Long,
    val totalScheduledInstallmentsCents: Long,
    val totalCostCents: Long,
    val totalInterestAndFeeCents: Long,
    val firstMonthOutflowCents: Long,
    val effectiveAprPct: Double,
    // Monthly Commitment Jump
    val currentMonthlyCommitmentCents: Long,
    val projectedMonthlyCommitmentCents: Long,
    val monthlyJumpCents: Long,
    val monthlyJumpPercent: Int?,
    // Credit Limit Impact
    val selectedCard: CreditCard?,
    val cardCreditLimitCents: Long?,
    val currentCardLockedCents: Long,
    val additionalLockedCents: Long,
    val projectedCardLockedCents: Long,
    val currentUtilizationFraction: Float,
    val projectedUtilizationFraction: Float,
    val currentUtilizationPercent: Int?,
    val projectedUtilizationPercent: Int?,
    val exceedsCreditLimit: Boolean,
    val overLimitByCents: Long,
    val remainingHeadroomCents: Long?,
    // Freedom Date Shift
    val currentFreedomMonth: YearMonth?,
    val simulatedPlanEndMonth: YearMonth,
    val projectedFreedomMonth: YearMonth,
    val freedomShiftMonths: Int,
    val hadExistingFreedomDate: Boolean,
    // Safe-Spend Cap Impact
    val budgetCapCheck: PlanBudgetCheckResult = PlanBudgetCheckResult(null, null),
    // Summary Verdict
    val verdict: AffordabilityVerdict,
    val currencyCode: String
)

object AffordabilitySimulator {

    fun simulate(
        input: AffordabilitySimulationInput,
        existingCards: List<CardWithSummary>,
        existingPlans: List<PlanWithDetails>,
        defaultCurrency: String,
        overallMonthlyBudgetCapCents: Long? = null
    ): AffordabilitySimulationResult? {
        if (input.purchasePriceCents <= 0L || input.tenureMonths <= 0) return null

        val safeFeeCents = input.processingFeeCents.coerceAtLeast(0L)
        val safeApr = input.annualInterestRatePct.coerceAtLeast(0.0)
        val financedPrincipalCents = if (input.includeFeeInInstallments) {
            input.purchasePriceCents + safeFeeCents
        } else {
            input.purchasePriceCents
        }

        val monthlyEmiCents = AmortizationCalculator.calculateMonthlyAmount(
            principalCents = financedPrincipalCents,
            tenureMonths = input.tenureMonths,
            annualInterestRatePct = safeApr
        )

        val simulatedPlan = InstallmentPlan(
            cardId = input.selectedCardId ?: 0L,
            title = "Simulated Purchase",
            merchant = null,
            category = null,
            principal = input.purchasePriceCents,
            monthlyAmount = monthlyEmiCents,
            tenureMonths = input.tenureMonths,
            interestRate = safeApr,
            processingFee = safeFeeCents,
            includeFeeInInstallments = input.includeFeeInInstallments,
            startDate = input.startDate,
            status = PlanStatus.ACTIVE
        )
        val schedule = AmortizationCalculator.generateSchedule(simulatedPlan)
        val totalScheduledInstallmentsCents = schedule.sumOf { it.amount }
        val totalCostCents = if (input.includeFeeInInstallments) {
            totalScheduledInstallmentsCents
        } else {
            totalScheduledInstallmentsCents + safeFeeCents
        }
        val totalInterestAndFeeCents = (totalCostCents - input.purchasePriceCents).coerceAtLeast(0L)
        val firstMonthOutflowCents = if (input.includeFeeInInstallments) {
            monthlyEmiCents
        } else {
            monthlyEmiCents + safeFeeCents
        }
        val effectiveAprPct = AmortizationCalculator.calculateEffectiveAnnualRate(
            principalCents = input.purchasePriceCents,
            monthlyAmountCents = monthlyEmiCents,
            tenureMonths = input.tenureMonths,
            processingFeeCents = safeFeeCents,
            includeFeeInInstallments = input.includeFeeInInstallments
        )

        val activePlans = existingPlans.filter { it.plan.status == PlanStatus.ACTIVE }
        val currentMonthlyCommitmentCents = activePlans.sumOf { it.plan.monthlyAmount }
        val projectedMonthlyCommitmentCents = currentMonthlyCommitmentCents + monthlyEmiCents
        val monthlyJumpPercent = if (currentMonthlyCommitmentCents > 0L) {
            ((monthlyEmiCents.toDouble() / currentMonthlyCommitmentCents.toDouble()) * 100.0).roundToInt()
        } else {
            null
        }

        val selectedCardSummary = existingCards.firstOrNull { it.card.id == input.selectedCardId }
        val selectedCard = selectedCardSummary?.card
        val cardCreditLimitCents = selectedCard?.creditLimit?.takeIf { it > 0L }
        val currentCardLockedCents = selectedCardSummary?.lockedAmountCents ?: 0L
        val additionalLockedCents = totalScheduledInstallmentsCents
        val projectedCardLockedCents = currentCardLockedCents + additionalLockedCents

        val currentUtilizationFraction: Float
        val projectedUtilizationFraction: Float
        val currentUtilizationPercent: Int?
        val projectedUtilizationPercent: Int?
        val exceedsCreditLimit: Boolean
        val overLimitByCents: Long
        val remainingHeadroomCents: Long?

        if (cardCreditLimitCents != null) {
            currentUtilizationFraction =
                (currentCardLockedCents.toFloat() / cardCreditLimitCents.toFloat()).coerceIn(0f, 1f)
            projectedUtilizationFraction =
                (projectedCardLockedCents.toFloat() / cardCreditLimitCents.toFloat()).coerceIn(0f, 1f)
            currentUtilizationPercent =
                ((currentCardLockedCents.toDouble() / cardCreditLimitCents.toDouble()) * 100.0)
                    .roundToInt()
                    .coerceAtLeast(0)
            projectedUtilizationPercent =
                ((projectedCardLockedCents.toDouble() / cardCreditLimitCents.toDouble()) * 100.0)
                    .roundToInt()
                    .coerceAtLeast(0)
            exceedsCreditLimit = projectedCardLockedCents > cardCreditLimitCents
            overLimitByCents = (projectedCardLockedCents - cardCreditLimitCents).coerceAtLeast(0L)
            remainingHeadroomCents = (cardCreditLimitCents - projectedCardLockedCents).coerceAtLeast(0L)
        } else {
            currentUtilizationFraction = 0f
            projectedUtilizationFraction = 0f
            currentUtilizationPercent = null
            projectedUtilizationPercent = null
            exceedsCreditLimit = false
            overLimitByCents = 0L
            remainingHeadroomCents = null
        }

        val currentFreedomMonth = AmortizationCalculator.computeFreedomDate(
            plans = existingPlans.map { it.plan },
            installments = existingPlans.flatMap { it.installments }
        )
        val simulatedPlanEndMonth = YearMonth.from(
            schedule.lastOrNull()?.dueDate ?: input.startDate.plusMonths((input.tenureMonths - 1).toLong())
        )
        val projectedFreedomMonth = if (currentFreedomMonth != null && currentFreedomMonth.isAfter(simulatedPlanEndMonth)) {
            currentFreedomMonth
        } else {
            simulatedPlanEndMonth
        }
        val freedomShiftMonths = if (currentFreedomMonth != null) {
            ChronoUnit.MONTHS.between(currentFreedomMonth, projectedFreedomMonth).toInt().coerceAtLeast(0)
        } else {
            input.tenureMonths
        }

        val budgetCapCheck = BudgetCapEvaluator.evaluatePlanImpact(
            existingPlans = existingPlans,
            editingPlanId = null,
            targetCard = selectedCard,
            newMonthlyCents = monthlyEmiCents,
            overallCapCents = overallMonthlyBudgetCapCents
        )

        val verdict = when {
            exceedsCreditLimit -> AffordabilityVerdict.OVER_LIMIT
            budgetCapCheck.isExceeded -> AffordabilityVerdict.OVER_BUDGET
            budgetCapCheck.hasWarning ||
                (projectedUtilizationPercent != null && projectedUtilizationPercent >= 80) ||
                (monthlyJumpPercent != null && monthlyJumpPercent >= 50) ||
                (currentFreedomMonth != null && freedomShiftMonths >= 12) -> AffordabilityVerdict.TIGHT
            else -> AffordabilityVerdict.COMFORTABLE
        }

        val currencyCode = selectedCard?.currency?.ifBlank { null } ?: defaultCurrency

        return AffordabilitySimulationResult(
            financedPrincipalCents = financedPrincipalCents,
            newMonthlyEmiCents = monthlyEmiCents,
            totalScheduledInstallmentsCents = totalScheduledInstallmentsCents,
            totalCostCents = totalCostCents,
            totalInterestAndFeeCents = totalInterestAndFeeCents,
            firstMonthOutflowCents = firstMonthOutflowCents,
            effectiveAprPct = effectiveAprPct,
            currentMonthlyCommitmentCents = currentMonthlyCommitmentCents,
            projectedMonthlyCommitmentCents = projectedMonthlyCommitmentCents,
            monthlyJumpCents = monthlyEmiCents,
            monthlyJumpPercent = monthlyJumpPercent,
            selectedCard = selectedCard,
            cardCreditLimitCents = cardCreditLimitCents,
            currentCardLockedCents = currentCardLockedCents,
            additionalLockedCents = additionalLockedCents,
            projectedCardLockedCents = projectedCardLockedCents,
            currentUtilizationFraction = currentUtilizationFraction,
            projectedUtilizationFraction = projectedUtilizationFraction,
            currentUtilizationPercent = currentUtilizationPercent,
            projectedUtilizationPercent = projectedUtilizationPercent,
            exceedsCreditLimit = exceedsCreditLimit,
            overLimitByCents = overLimitByCents,
            remainingHeadroomCents = remainingHeadroomCents,
            currentFreedomMonth = currentFreedomMonth,
            simulatedPlanEndMonth = simulatedPlanEndMonth,
            projectedFreedomMonth = projectedFreedomMonth,
            freedomShiftMonths = freedomShiftMonths,
            hadExistingFreedomDate = currentFreedomMonth != null,
            budgetCapCheck = budgetCapCheck,
            verdict = verdict,
            currencyCode = currencyCode
        )
    }
}
