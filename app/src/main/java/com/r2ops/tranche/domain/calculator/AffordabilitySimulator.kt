package com.r2ops.tranche.domain.calculator

import com.r2ops.tranche.domain.model.CardWithSummary
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.InterestType
import com.r2ops.tranche.domain.model.PaymentFrequency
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
    val interestType: InterestType = InterestType.REDUCING_BALANCE,
    val frequency: PaymentFrequency = PaymentFrequency.MONTHLY,
    val selectedCardId: Long? = null,
    val startDate: LocalDate = LocalDate.now()
)

data class TenureComparisonOption(
    val tenureMonths: Int,
    val installmentAmountCents: Long,
    val monthlyEquivalentCents: Long,
    val totalCostCents: Long,
    val totalInterestAndFeeCents: Long,
    val effectiveAprPct: Double,
    val projectedFreedomMonth: YearMonth,
    val verdict: AffordabilityVerdict,
    val isSelected: Boolean
)

enum class CardRankReason {
    BEST_OVERALL,
    LOWEST_UTILIZATION,
    LONGEST_FLOAT,
    NO_LIMIT_SET,
    OVER_BUDGET_CAP,
    OVER_CREDIT_LIMIT
}

data class CardRecommendation(
    val card: CreditCard,
    val verdict: AffordabilityVerdict,
    val projectedUtilizationPercent: Int?,
    val remainingHeadroomCents: Long?,
    val daysUntilStatementClose: Int,
    val nextStatementCloseDate: LocalDate,
    val isRecommended: Boolean,
    val isSelected: Boolean,
    val rankReason: CardRankReason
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
            annualInterestRatePct = safeApr,
            interestType = input.interestType,
            frequency = input.frequency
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
            interestType = input.interestType,
            frequency = input.frequency,
            startDate = input.startDate,
            status = PlanStatus.ACTIVE
        )
        val monthlyEquivalentCents = simulatedPlan.monthlyEquivalentCents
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
            includeFeeInInstallments = input.includeFeeInInstallments,
            frequency = input.frequency
        )

        val selectedCardSummary = existingCards.firstOrNull { it.card.id == input.selectedCardId }
        val selectedCard = selectedCardSummary?.card
        val currencyCode = MultiCurrencyAggregator.normalizeCurrency(selectedCard?.currency, defaultCurrency)

        val activePlans = existingPlans.filter { it.plan.status == PlanStatus.ACTIVE }
        val sameCurrencyPlans = activePlans.filter {
            MultiCurrencyAggregator.normalizeCurrency(it.card?.currency, defaultCurrency) == currencyCode
        }
        val currentMonthlyCommitmentCents = sameCurrencyPlans.sumOf { it.plan.monthlyEquivalentCents }
        val projectedMonthlyCommitmentCents = currentMonthlyCommitmentCents + monthlyEquivalentCents
        val monthlyJumpPercent = if (currentMonthlyCommitmentCents > 0L) {
            ((monthlyEquivalentCents.toDouble() / currentMonthlyCommitmentCents.toDouble()) * 100.0).roundToInt()
        } else {
            null
        }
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
            schedule.lastOrNull()?.dueDate ?: input.frequency.expectedEndDate(input.startDate, input.tenureMonths)
        )
        val projectedFreedomMonth = if (currentFreedomMonth != null && currentFreedomMonth.isAfter(simulatedPlanEndMonth)) {
            currentFreedomMonth
        } else {
            simulatedPlanEndMonth
        }
        val freedomShiftMonths = if (currentFreedomMonth != null) {
            ChronoUnit.MONTHS.between(currentFreedomMonth, projectedFreedomMonth).toInt().coerceAtLeast(0)
        } else {
            ChronoUnit.MONTHS.between(YearMonth.from(input.startDate), simulatedPlanEndMonth).toInt() + 1
        }

        val budgetCapCheck = BudgetCapEvaluator.evaluatePlanImpact(
            existingPlans = sameCurrencyPlans,
            editingPlanId = null,
            targetCard = selectedCard,
            newMonthlyCents = monthlyEquivalentCents,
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
            monthlyJumpCents = monthlyEquivalentCents,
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

    fun defaultComparisonTenures(selectedTenure: Int, frequency: PaymentFrequency): List<Int> {
        val base = when (frequency) {
            PaymentFrequency.MONTHLY -> listOf(6, 12, 24)
            PaymentFrequency.BI_WEEKLY, PaymentFrequency.WEEKLY -> listOf(4, 6, 8)
        }
        if (selectedTenure in base) return base
        val pool = when (frequency) {
            PaymentFrequency.MONTHLY -> listOf(3, 6, 12, 18, 24, 36)
            PaymentFrequency.BI_WEEKLY, PaymentFrequency.WEEKLY -> listOf(4, 6, 8, 12)
        }.filter { it != selectedTenure }
        val shorter = pool.lastOrNull { it < selectedTenure }
        val longer = pool.firstOrNull { it > selectedTenure }
        val picks = linkedSetOf(selectedTenure)
        if (shorter != null) picks.add(shorter)
        if (longer != null) picks.add(longer)
        pool.forEach { candidate ->
            if (picks.size < 3) picks.add(candidate)
        }
        return picks.sorted()
    }

    fun compareTenures(
        input: AffordabilitySimulationInput,
        candidateTenures: List<Int> = defaultComparisonTenures(input.tenureMonths, input.frequency),
        existingCards: List<CardWithSummary>,
        existingPlans: List<PlanWithDetails>,
        defaultCurrency: String,
        overallMonthlyBudgetCapCents: Long? = null
    ): List<TenureComparisonOption> {
        if (input.purchasePriceCents <= 0L) return emptyList()
        return candidateTenures.distinct().sorted().mapNotNull { tenure ->
            val sim = simulate(
                input = input.copy(tenureMonths = tenure),
                existingCards = existingCards,
                existingPlans = existingPlans,
                defaultCurrency = defaultCurrency,
                overallMonthlyBudgetCapCents = overallMonthlyBudgetCapCents
            ) ?: return@mapNotNull null
            TenureComparisonOption(
                tenureMonths = tenure,
                installmentAmountCents = sim.newMonthlyEmiCents,
                monthlyEquivalentCents = sim.monthlyJumpCents,
                totalCostCents = sim.totalCostCents,
                totalInterestAndFeeCents = sim.totalInterestAndFeeCents,
                effectiveAprPct = sim.effectiveAprPct,
                projectedFreedomMonth = sim.projectedFreedomMonth,
                verdict = sim.verdict,
                isSelected = tenure == input.tenureMonths
            )
        }
    }

    fun rankCards(
        input: AffordabilitySimulationInput,
        existingCards: List<CardWithSummary>,
        existingPlans: List<PlanWithDetails>,
        defaultCurrency: String,
        overallMonthlyBudgetCapCents: Long? = null,
        today: LocalDate = LocalDate.now()
    ): List<CardRecommendation> {
        if (input.purchasePriceCents <= 0L || input.tenureMonths <= 0) return emptyList()
        val activeCards = existingCards.filter { !it.card.archived }
        if (activeCards.isEmpty()) return emptyList()

        val ranked = activeCards.mapNotNull { summary ->
            val card = summary.card
            val sim = simulate(
                input = input.copy(selectedCardId = card.id),
                existingCards = existingCards,
                existingPlans = existingPlans,
                defaultCurrency = defaultCurrency,
                overallMonthlyBudgetCapCents = overallMonthlyBudgetCapCents
            ) ?: return@mapNotNull null
            val cycle = StatementCycleCalculator.computeCycleWindow(
                statementDay = card.statementDay,
                dueDay = card.dueDay,
                today = today
            )
            val floatDays = ChronoUnit.DAYS.between(today, cycle.endDate).toInt().coerceAtLeast(0)
            CardRecommendation(
                card = card,
                verdict = sim.verdict,
                projectedUtilizationPercent = sim.projectedUtilizationPercent,
                remainingHeadroomCents = sim.remainingHeadroomCents,
                daysUntilStatementClose = floatDays,
                nextStatementCloseDate = cycle.endDate,
                isRecommended = false,
                isSelected = card.id == input.selectedCardId,
                rankReason = CardRankReason.BEST_OVERALL
            )
        }.sortedWith(
            compareBy<CardRecommendation>(
                { verdictTier(it.verdict) },
                { it.projectedUtilizationPercent ?: 50 },
                { -(it.remainingHeadroomCents ?: 0L) },
                { -it.daysUntilStatementClose },
                { it.card.id }
            )
        )

        val lowestUtil = ranked.mapNotNull { it.projectedUtilizationPercent }.minOrNull()
        val longestFloat = ranked.maxOfOrNull { it.daysUntilStatementClose }

        return ranked.mapIndexed { idx, rec ->
            val reason = when {
                rec.verdict == AffordabilityVerdict.OVER_LIMIT -> CardRankReason.OVER_CREDIT_LIMIT
                rec.verdict == AffordabilityVerdict.OVER_BUDGET -> CardRankReason.OVER_BUDGET_CAP
                rec.projectedUtilizationPercent == null -> CardRankReason.NO_LIMIT_SET
                idx == 0 && rec.daysUntilStatementClose == longestFloat && rec.projectedUtilizationPercent == lowestUtil ->
                    CardRankReason.BEST_OVERALL
                rec.projectedUtilizationPercent == lowestUtil -> CardRankReason.LOWEST_UTILIZATION
                rec.daysUntilStatementClose == longestFloat -> CardRankReason.LONGEST_FLOAT
                else -> CardRankReason.BEST_OVERALL
            }
            rec.copy(
                isRecommended = idx == 0 && rec.verdict != AffordabilityVerdict.OVER_LIMIT,
                rankReason = reason
            )
        }
    }

    private fun verdictTier(verdict: AffordabilityVerdict): Int = when (verdict) {
        AffordabilityVerdict.COMFORTABLE -> 0
        AffordabilityVerdict.TIGHT -> 1
        AffordabilityVerdict.OVER_BUDGET -> 2
        AffordabilityVerdict.OVER_LIMIT -> 3
    }
}
