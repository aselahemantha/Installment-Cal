package com.r2ops.tranche.domain.calculator

import com.r2ops.tranche.domain.model.EarlySettlementPlanOption
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails

enum class PayoffStrategy {
    SNOWBALL_CASHFLOW,
    AVALANCHE_INTEREST
}

data class PayoffStrategyResult(
    val strategy: PayoffStrategy,
    val recommendedPlans: List<EarlySettlementPlanOption>,
    val totalSettlementCostCents: Long,
    val remainingCashCents: Long,
    val freedMonthlyCashflowCents: Long,
    val totalInterestSavedCents: Long,
    val closestUnreachablePlan: EarlySettlementPlanOption?,
    val shortfallForClosestCents: Long
)

data class PayoffOptimizationComparison(
    val budgetCents: Long,
    val foreclosureFeePct: Double,
    val snowball: PayoffStrategyResult,
    val avalanche: PayoffStrategyResult
)

/**
 * Recommends which active installment plan(s) to foreclose with an extra lump sum
 * under Snowball (maximize freed monthly cash flow) vs. Avalanche (maximize interest saved).
 */
object PayoffOptimizer {

    private const val EXACT_SEARCH_LIMIT = 16

    fun optimize(
        activePlans: List<PlanWithDetails>,
        extraCashCents: Long,
        foreclosureFeePct: Double = 0.0
    ): PayoffOptimizationComparison {
        val safeBudget = extraCashCents.coerceAtLeast(0L)
        val safeFeePct = foreclosureFeePct.coerceAtLeast(0.0)
        val options = activePlans
            .filter { it.plan.status == PlanStatus.ACTIVE }
            .map { pwd ->
                AmortizationCalculator.calculateEarlySettlement(
                    plan = pwd.plan,
                    installments = pwd.installments,
                    foreclosureFeePct = safeFeePct
                ).copy(planWithDetails = pwd)
            }
            .filter { it.remainingInstallments > 0 && it.netSettlementCents > 0L }

        return PayoffOptimizationComparison(
            budgetCents = safeBudget,
            foreclosureFeePct = safeFeePct,
            snowball = solve(options, safeBudget, PayoffStrategy.SNOWBALL_CASHFLOW),
            avalanche = solve(options, safeBudget, PayoffStrategy.AVALANCHE_INTEREST)
        )
    }

    private fun solve(
        allOptions: List<EarlySettlementPlanOption>,
        budgetCents: Long,
        strategy: PayoffStrategy
    ): PayoffStrategyResult {
        val affordable = allOptions.filter { it.netSettlementCents <= budgetCents }
        if (affordable.isEmpty() || budgetCents <= 0L) {
            val closest = allOptions.minByOrNull { it.netSettlementCents }
            val shortfall = closest?.let { (it.netSettlementCents - budgetCents).coerceAtLeast(0L) } ?: 0L
            return PayoffStrategyResult(
                strategy = strategy,
                recommendedPlans = emptyList(),
                totalSettlementCostCents = 0L,
                remainingCashCents = budgetCents,
                freedMonthlyCashflowCents = 0L,
                totalInterestSavedCents = 0L,
                closestUnreachablePlan = closest,
                shortfallForClosestCents = shortfall
            )
        }

        val chosen = if (affordable.size <= EXACT_SEARCH_LIMIT) {
            solveExact(affordable, budgetCents, strategy)
        } else {
            solveGreedy(affordable, budgetCents, strategy)
        }

        val totalCost = chosen.sumOf { it.netSettlementCents }
        val freedMonthly = chosen.sumOf { it.planWithDetails.plan.monthlyEquivalentCents }
        val interestSaved = chosen.sumOf { it.estimatedSavingsCents }

        return PayoffStrategyResult(
            strategy = strategy,
            recommendedPlans = chosen.sortedByDescending {
                when (strategy) {
                    PayoffStrategy.SNOWBALL_CASHFLOW -> it.planWithDetails.plan.monthlyEquivalentCents
                    PayoffStrategy.AVALANCHE_INTEREST -> it.estimatedSavingsCents
                }
            },
            totalSettlementCostCents = totalCost,
            remainingCashCents = (budgetCents - totalCost).coerceAtLeast(0L),
            freedMonthlyCashflowCents = freedMonthly,
            totalInterestSavedCents = interestSaved,
            closestUnreachablePlan = null,
            shortfallForClosestCents = 0L
        )
    }

    private fun solveExact(
        options: List<EarlySettlementPlanOption>,
        budgetCents: Long,
        strategy: PayoffStrategy
    ): List<EarlySettlementPlanOption> {
        val n = options.size
        var bestMask = 0
        var bestFreed = -1L
        var bestSaved = -1L
        var bestCount = -1
        var bestCost = Long.MAX_VALUE

        val totalMasks = 1 shl n
        for (mask in 1 until totalMasks) {
            var cost = 0L
            var freed = 0L
            var saved = 0L
            var count = 0
            var overflow = false
            for (i in 0 until n) {
                if ((mask and (1 shl i)) != 0) {
                    val opt = options[i]
                    cost += opt.netSettlementCents
                    if (cost > budgetCents) {
                        overflow = true
                        break
                    }
                    freed += opt.planWithDetails.plan.monthlyEquivalentCents
                    saved += opt.estimatedSavingsCents
                    count++
                }
            }
            if (overflow || count == 0) continue

            val isBetter = when (strategy) {
                PayoffStrategy.SNOWBALL_CASHFLOW -> {
                    freed > bestFreed ||
                        (freed == bestFreed && saved > bestSaved) ||
                        (freed == bestFreed && saved == bestSaved && count > bestCount) ||
                        (freed == bestFreed && saved == bestSaved && count == bestCount && cost < bestCost)
                }
                PayoffStrategy.AVALANCHE_INTEREST -> {
                    saved > bestSaved ||
                        (saved == bestSaved && freed > bestFreed) ||
                        (saved == bestSaved && freed == bestFreed && cost < bestCost)
                }
            }

            if (isBetter) {
                bestMask = mask
                bestFreed = freed
                bestSaved = saved
                bestCount = count
                bestCost = cost
            }
        }

        if (bestMask == 0) return emptyList()
        return buildList {
            for (i in 0 until n) {
                if ((bestMask and (1 shl i)) != 0) add(options[i])
            }
        }
    }

    private fun solveGreedy(
        options: List<EarlySettlementPlanOption>,
        budgetCents: Long,
        strategy: PayoffStrategy
    ): List<EarlySettlementPlanOption> {
        val ranked = when (strategy) {
            PayoffStrategy.SNOWBALL_CASHFLOW -> options.sortedByDescending {
                it.planWithDetails.plan.monthlyEquivalentCents.toDouble() / it.netSettlementCents.toDouble()
            }
            PayoffStrategy.AVALANCHE_INTEREST -> options.sortedByDescending {
                it.estimatedSavingsCents.toDouble() / it.netSettlementCents.toDouble()
            }
        }
        var remaining = budgetCents
        val picked = mutableListOf<EarlySettlementPlanOption>()
        ranked.forEach { opt ->
            if (opt.netSettlementCents <= remaining) {
                picked.add(opt)
                remaining -= opt.netSettlementCents
            }
        }
        return picked
    }
}
