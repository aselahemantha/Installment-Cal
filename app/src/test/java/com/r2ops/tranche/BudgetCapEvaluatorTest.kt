package com.r2ops.tranche

import com.r2ops.tranche.domain.calculator.BudgetCapEvaluator
import com.r2ops.tranche.domain.calculator.BudgetCapSeverity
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

class BudgetCapEvaluatorTest {

    private val startDate = LocalDate.of(2026, 12, 9)

    private fun card(
        id: Long = 1L,
        nickname: String = "Sapphire",
        monthlyCap: Long? = null
    ) = CreditCard(
        id = id,
        nickname = nickname,
        bank = "Chase",
        network = CardNetwork.VISA,
        last4 = "4892",
        creditLimit = 500_000L,
        currency = "USD",
        statementDay = 5,
        dueDay = 25,
        colorArgb = 0xFF182238.toInt(),
        monthlyBudgetCap = monthlyCap
    )

    private fun planDetails(
        id: Long,
        card: CreditCard,
        monthlyCents: Long,
        status: PlanStatus = PlanStatus.ACTIVE
    ) = PlanWithDetails(
        plan = InstallmentPlan(
            id = id,
            cardId = card.id,
            title = "Plan $id",
            merchant = null,
            category = null,
            principal = monthlyCents * 12,
            monthlyAmount = monthlyCents,
            tenureMonths = 12,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = startDate,
            status = status
        ),
        card = card,
        installments = listOf(
            Installment(id, id, 1, startDate, monthlyCents, InstallmentStatus.UPCOMING)
        )
    )

    @Test
    fun `evaluateCap handles null or zero cap and classifies none, approaching, and exceeded`() {
        assertNull(BudgetCapEvaluator.evaluateCap(10_000L, 5_000L, null))
        assertNull(BudgetCapEvaluator.evaluateCap(10_000L, 5_000L, 0L))

        val comfortable = BudgetCapEvaluator.evaluateCap(
            currentCents = 50_000L,
            additionalCents = 20_000L,
            capCents = 100_000L,
            label = "Overall"
        )!!
        assertEquals(BudgetCapSeverity.NONE, comfortable.severity)
        assertEquals(70, comfortable.utilizationPercent)
        assertEquals(30_000L, comfortable.remainingCents)
        assertEquals(0L, comfortable.overByCents)

        val approaching = BudgetCapEvaluator.evaluateCap(
            currentCents = 65_000L,
            additionalCents = 25_000L,
            capCents = 100_000L
        )!!
        assertEquals(BudgetCapSeverity.APPROACHING, approaching.severity)
        assertEquals(90, approaching.utilizationPercent)
        assertEquals(10_000L, approaching.remainingCents)

        val exceeded = BudgetCapEvaluator.evaluateCap(
            currentCents = 80_000L,
            additionalCents = 35_000L,
            capCents = 100_000L
        )!!
        assertEquals(BudgetCapSeverity.EXCEEDED, exceeded.severity)
        assertEquals(115, exceeded.utilizationPercent)
        assertEquals(15_000L, exceeded.overByCents)
        assertEquals(0L, exceeded.remainingCents)
    }

    @Test
    fun `evaluatePlanImpact excludes completed or foreclosed plans and prevents double counting edited plan`() {
        val primaryCard = card(id = 1L, nickname = "Sapphire", monthlyCap = 40_000L)
        val otherCard = card(id = 2L, nickname = "Coral", monthlyCap = 50_000L)

        val activePrimary = planDetails(id = 10L, card = primaryCard, monthlyCents = 25_000L, status = PlanStatus.ACTIVE)
        val completedPrimary = planDetails(id = 11L, card = primaryCard, monthlyCents = 60_000L, status = PlanStatus.COMPLETED)
        val foreclosedOther = planDetails(id = 12L, card = otherCard, monthlyCents = 90_000L, status = PlanStatus.FORECLOSED)
        val activeOther = planDetails(id = 13L, card = otherCard, monthlyCents = 30_000L, status = PlanStatus.ACTIVE)

        val existingPlans = listOf(activePrimary, completedPrimary, foreclosedOther, activeOther)

        // New plan adding 20,000 -> overall active becomes 25k + 30k + 20k = 75k (cap 70k -> EXCEEDED);
        // card 1 becomes 25k + 20k = 45k (cap 40k -> EXCEEDED)
        val newPlanResult = BudgetCapEvaluator.evaluatePlanImpact(
            existingPlans = existingPlans,
            editingPlanId = null,
            targetCard = primaryCard,
            newMonthlyCents = 20_000L,
            overallCapCents = 70_000L
        )
        assertTrue(newPlanResult.hasWarning)
        assertTrue(newPlanResult.isExceeded)
        assertNotNull(newPlanResult.overallStatus)
        assertEquals(75_000L, newPlanResult.overallStatus!!.projectedCents)
        assertEquals(5_000L, newPlanResult.overallStatus!!.overByCents)
        assertNotNull(newPlanResult.cardStatus)
        assertEquals(45_000L, newPlanResult.cardStatus!!.projectedCents)
        assertEquals(5_000L, newPlanResult.cardStatus!!.overByCents)

        // Editing plan 10 from 25k -> 20k excludes plan 10's old 25k:
        // overall = 30k + 20k = 50k (<85% of 70k -> NONE); card 1 = 0 + 20k = 20k (50% -> NONE)
        val editPlanResult = BudgetCapEvaluator.evaluatePlanImpact(
            existingPlans = existingPlans,
            editingPlanId = 10L,
            targetCard = primaryCard,
            newMonthlyCents = 20_000L,
            overallCapCents = 70_000L
        )
        assertFalse(editPlanResult.hasWarning)
        assertFalse(editPlanResult.isExceeded)
        assertEquals(BudgetCapSeverity.NONE, editPlanResult.overallStatus?.severity)
        assertEquals(BudgetCapSeverity.NONE, editPlanResult.cardStatus?.severity)
    }
}
