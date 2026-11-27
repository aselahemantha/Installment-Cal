package com.nebulatech.installmentpulse.domain.calculator

import com.nebulatech.installmentpulse.domain.model.CreditCard
import com.nebulatech.installmentpulse.domain.model.EarlySettlementPlanOption
import com.nebulatech.installmentpulse.domain.model.Installment
import com.nebulatech.installmentpulse.domain.model.InstallmentPlan
import com.nebulatech.installmentpulse.domain.model.InstallmentStatus
import com.nebulatech.installmentpulse.domain.model.MonthlyProjectionPoint
import com.nebulatech.installmentpulse.domain.model.PlanStatus
import com.nebulatech.installmentpulse.domain.model.PlanWithDetails
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

object AmortizationCalculator {

    /**
     * Computes monthly installment amount in minor units (cents).
     * Uses standard reducing-balance PMT formula when [annualInterestRatePct] > 0,
     * and exact integer division when 0%.
     */
    fun calculateMonthlyAmount(
        principalCents: Long,
        tenureMonths: Int,
        annualInterestRatePct: Double
    ): Long {
        if (principalCents <= 0L || tenureMonths <= 0) return 0L
        if (annualInterestRatePct <= 0.0) {
            return (principalCents.toDouble() / tenureMonths.toDouble()).roundToLong()
        }
        val monthlyRate = (annualInterestRatePct / 100.0) / 12.0
        val factor = (1.0 + monthlyRate).pow(tenureMonths)
        val pmt = principalCents.toDouble() * (monthlyRate * factor) / (factor - 1.0)
        return pmt.roundToLong()
    }

    /**
     * Generates the full installment schedule (1..tenureMonths) for [plan].
     * For 0% APR plans where principal isn't evenly divisible, adjusts the final installment
     * by the small remainder if [plan.monthlyAmount] matches the rounded division.
     */
    fun generateSchedule(plan: InstallmentPlan): List<Installment> {
        if (plan.tenureMonths <= 0) return emptyList()
        val expectedZeroAprMonthly = (plan.principal.toDouble() / plan.tenureMonths).roundToLong()
        val adjustLastForRounding = plan.interestRate == 0.0 &&
            abs(plan.monthlyAmount - expectedZeroAprMonthly) <= 1L &&
            plan.principal > 0L

        val baseSum = plan.monthlyAmount * (plan.tenureMonths - 1)
        val finalAmount = if (adjustLastForRounding) {
            (plan.principal - baseSum).coerceAtLeast(1L)
        } else {
            plan.monthlyAmount
        }

        return (1..plan.tenureMonths).map { number ->
            val dueDate = plan.startDate.plusMonths((number - 1).toLong())
            Installment(
                planId = plan.id,
                number = number,
                dueDate = dueDate,
                amount = if (number == plan.tenureMonths) finalAmount else plan.monthlyAmount,
                status = InstallmentStatus.UPCOMING
            )
        }
    }

    /**
     * Estimates effective annual percentage rate (APR) including processing fees
     * via binary search on internal rate of return (IRR) of monthly cashflows.
     */
    fun calculateEffectiveAnnualRate(
        principalCents: Long,
        monthlyAmountCents: Long,
        tenureMonths: Int,
        processingFeeCents: Long
    ): Double {
        val netDisbursed = (principalCents - processingFeeCents).coerceAtLeast(1L)
        if (tenureMonths <= 0 || monthlyAmountCents <= 0L) return 0.0
        val totalPaid = monthlyAmountCents * tenureMonths
        if (totalPaid <= netDisbursed) return 0.0

        var low = 0.0
        var high = 1.0 // 100% monthly rate upper bound
        repeat(40) {
            val mid = (low + high) / 2.0
            val pv = if (mid < 1e-9) {
                totalPaid.toDouble()
            } else {
                monthlyAmountCents.toDouble() * (1.0 - (1.0 + mid).pow(-tenureMonths)) / mid
            }
            if (pv > netDisbursed.toDouble()) {
                low = mid
            } else {
                high = mid
            }
        }
        val monthlyIrr = (low + high) / 2.0
        return ((monthlyIrr * 12.0) * 100.0 * 10.0).roundToLong() / 10.0
    }

    /**
     * Computes early settlement / foreclosure figures for an active plan.
     */
    fun calculateEarlySettlement(
        plan: InstallmentPlan,
        installments: List<Installment>,
        foreclosureFeePct: Double = 0.0
    ): EarlySettlementPlanOption {
        val unpaid = installments.filter { it.status != InstallmentStatus.PAID }
        val remainingInstallments = unpaid.size
        val remainingScheduledCents = unpaid.sumOf { it.amount }
        val totalScheduledCents = installments.sumOf { it.amount }.coerceAtLeast(1L)

        // Pro-rata principal remaining + estimated interest component that can be waived
        val ratioRemaining = if (plan.tenureMonths > 0) {
            remainingInstallments.toDouble() / plan.tenureMonths.toDouble()
        } else {
            0.0
        }
        val totalInterestScheduled = (totalScheduledCents - plan.principal).coerceAtLeast(0L)
        val estimatedRemainingInterest = if (plan.interestRate > 0.0) {
            (totalInterestScheduled * ratioRemaining).roundToLong()
        } else {
            // Even on 0% plans, some cards charge monthly admin/conversion fees included in schedule
            0L
        }
        val estimatedPrincipalRemaining = (remainingScheduledCents - estimatedRemainingInterest)
            .coerceAtLeast(0L)
        val foreclosureFeeCents = (estimatedPrincipalRemaining * (foreclosureFeePct / 100.0)).roundToLong()
        val netSettlementCents = (estimatedPrincipalRemaining + foreclosureFeeCents).coerceAtLeast(0L)
        val estimatedSavingsCents = (remainingScheduledCents - netSettlementCents).coerceAtLeast(0L)

        return EarlySettlementPlanOption(
            planWithDetails = PlanWithDetails(plan, null, installments),
            remainingInstallments = remainingInstallments,
            remainingScheduledCents = remainingScheduledCents,
            estimatedPrincipalRemainingCents = estimatedPrincipalRemaining,
            estimatedSavingsCents = estimatedSavingsCents,
            foreclosureFeeCents = foreclosureFeeCents,
            netSettlementCents = netSettlementCents
        )
    }

    /**
     * Builds a 12-month projection of scheduled unpaid commitments grouped by card.
     */
    fun buildMonthlyProjection(
        plans: List<InstallmentPlan>,
        installments: List<Installment>,
        cards: List<CreditCard>,
        startMonth: YearMonth = YearMonth.now(),
        months: Int = 12
    ): List<MonthlyProjectionPoint> {
        val activePlanById = plans.filter { it.status == PlanStatus.ACTIVE }.associateBy { it.id }
        val cardIds = cards.map { it.id }.toSet()

        return (0 until months).map { offset ->
            val ym = startMonth.plusMonths(offset.toLong())
            val byCard = mutableMapOf<Long, Long>()
            installments.forEach { inst ->
                val plan = activePlanById[inst.planId] ?: return@forEach
                if (inst.status == InstallmentStatus.PAID) return@forEach
                if (YearMonth.from(inst.dueDate) == ym && plan.cardId in cardIds) {
                    byCard[plan.cardId] = (byCard[plan.cardId] ?: 0L) + inst.amount
                }
            }
            MonthlyProjectionPoint(
                month = ym,
                totalCents = byCard.values.sum(),
                byCardCents = byCard
            )
        }
    }

    /**
     * Returns the latest scheduled month across all unpaid installments on active plans.
     */
    fun computeFreedomDate(
        plans: List<InstallmentPlan>,
        installments: List<Installment>
    ): YearMonth? {
        val activeIds = plans.filter { it.status == PlanStatus.ACTIVE }.map { it.id }.toSet()
        val maxDate = installments
            .filter { it.planId in activeIds && it.status != InstallmentStatus.PAID }
            .maxOfOrNull { it.dueDate }
        return maxDate?.let { YearMonth.from(it) }
    }
}
