package com.r2ops.tranche

import com.r2ops.tranche.domain.calculator.AmortizationCalculator
import com.r2ops.tranche.domain.calculator.MultiCurrencyAggregator
import com.r2ops.tranche.domain.calculator.PayoffOptimizer
import com.r2ops.tranche.domain.model.CardNetwork
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.widget.TrancheWidgetCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MultiCurrencyAndPayoffOptimizerTest {

    private val start = LocalDate.of(2026, 12, 1)

    private fun card(id: Long, currency: String) = CreditCard(
        id = id,
        nickname = "Card $currency",
        bank = "Bank",
        network = CardNetwork.VISA,
        last4 = "100$id",
        creditLimit = 1_000_000L,
        currency = currency,
        statementDay = 10,
        dueDay = 25,
        colorArgb = 0xFF182238.toInt()
    )

    private fun buildPlan(
        id: Long,
        card: CreditCard,
        principalCents: Long,
        tenureMonths: Int,
        interestRatePct: Double = 0.0
    ): PlanWithDetails {
        val monthly = AmortizationCalculator.calculateMonthlyAmount(principalCents, tenureMonths, interestRatePct)
        val plan = InstallmentPlan(
            id = id,
            cardId = card.id,
            title = "Plan $id",
            merchant = "Store",
            category = "Other",
            principal = principalCents,
            monthlyAmount = monthly,
            tenureMonths = tenureMonths,
            interestRate = interestRatePct,
            processingFee = 0L,
            startDate = start,
            status = PlanStatus.ACTIVE
        )
        val schedule = AmortizationCalculator.generateSchedule(plan).mapIndexed { idx, inst ->
            inst.copy(id = id * 100 + idx + 1)
        }
        return PlanWithDetails(plan = plan, card = card, installments = schedule)
    }

    @Test
    fun multiCurrencyAggregatorGroupsStrictlyAndOrdersDefaultFirst() {
        val usdCard = card(1L, "USD")
        val lkrCard = card(2L, "LKR")
        val eurCard = card(3L, "eur")

        val distinct = MultiCurrencyAggregator.distinctCurrencies(
            listOf(lkrCard, eurCard, usdCard, card(4L, "USD")),
            defaultCurrency = "USD"
        )
        assertEquals(listOf("USD", "EUR", "LKR"), distinct)

        val grouped = MultiCurrencyAggregator.groupByCurrency(
            entries = listOf("LKR" to 500_000L, "USD" to 25_000L, "usd" to 15_000L, "EUR" to 10_000L),
            defaultCurrency = "USD"
        )
        assertEquals(3, grouped.size)
        assertEquals("USD", grouped[0].currencyCode)
        assertEquals(40_000L, grouped[0].amountCents)
        assertEquals("LKR", grouped[1].currencyCode)
        assertEquals(500_000L, grouped[1].amountCents)
        assertEquals("EUR", grouped[2].currencyCode)
        assertEquals(10_000L, grouped[2].amountCents)

        val primary = MultiCurrencyAggregator.primaryAmount(grouped, "USD")
        val secondaries = MultiCurrencyAggregator.secondaryAmounts(grouped, primary.currencyCode)
        assertEquals(40_000L, primary.amountCents)
        assertEquals(2, secondaries.size)
        assertNotNull(MultiCurrencyAggregator.formatSecondarySummary(secondaries))
    }

    @Test
    fun widgetCalculatorScopesMonthTotalToSummaryCurrency() {
        val usdCard = card(1L, "USD")
        val lkrCard = card(2L, "LKR")
        val usdPlan = buildPlan(1L, usdCard, principalCents = 60_000L, tenureMonths = 6) // 10,000/mo USD
        val lkrPlan = buildPlan(2L, lkrCard, principalCents = 600_000L, tenureMonths = 6) // 100,000/mo LKR

        val data = TrancheWidgetCalculator.compute(
            plans = listOf(usdPlan, lkrPlan),
            defaultCurrency = "USD",
            appAccentArgb = null,
            today = start
        )
        assertEquals("USD", data.currencyCode)
        assertEquals(10_000L, data.thisMonthTotalCents)
        assertEquals(1, data.thisMonthPlanCount)
        assertEquals(1, data.additionalCurrencyCount)
    }

    @Test
    fun payoffOptimizerDistinguishesSnowballCashflowFromAvalancheInterestSavings() {
        val c = card(1L, "USD")
        // Plan A: 0% APR, $500 over 2 mo -> $250/mo freed, $0 interest saved, $500 to settle
        val highCashflowZeroApr = buildPlan(1L, c, principalCents = 50_000L, tenureMonths = 2, interestRatePct = 0.0)
        // Plan B: 24% APR, $500 over 24 mo -> ~$26.44/mo freed, substantial interest saved, ~$500 to settle
        val highInterestLong = buildPlan(2L, c, principalCents = 50_000L, tenureMonths = 24, interestRatePct = 24.0)

        val result = PayoffOptimizer.optimize(
            activePlans = listOf(highCashflowZeroApr, highInterestLong),
            extraCashCents = 55_000L,
            foreclosureFeePct = 0.0
        )

        assertEquals(listOf(1L), result.snowball.recommendedPlans.map { it.planWithDetails.plan.id })
        assertTrue(result.snowball.freedMonthlyCashflowCents > result.avalanche.freedMonthlyCashflowCents)

        assertEquals(listOf(2L), result.avalanche.recommendedPlans.map { it.planWithDetails.plan.id })
        assertTrue(result.avalanche.totalInterestSavedCents > result.snowball.totalInterestSavedCents)
    }

    @Test
    fun payoffOptimizerPicksOptimalBundleAndReportsFeeImpactAndShortfall() {
        val c = card(1L, "USD")
        // Two small plans ($200 each, $100/mo each = $200/mo total for $400) beat one $400 4-mo plan ($100/mo)
        val small1 = buildPlan(1L, c, principalCents = 20_000L, tenureMonths = 2)
        val small2 = buildPlan(2L, c, principalCents = 20_000L, tenureMonths = 2)
        val medium = buildPlan(3L, c, principalCents = 40_000L, tenureMonths = 4)

        val bundle = PayoffOptimizer.optimize(
            activePlans = listOf(small1, small2, medium),
            extraCashCents = 40_000L
        )
        assertEquals(setOf(1L, 2L), bundle.snowball.recommendedPlans.map { it.planWithDetails.plan.id }.toSet())
        assertEquals(20_000L, bundle.snowball.freedMonthlyCashflowCents)
        assertEquals(0L, bundle.snowball.remainingCashCents)

        // Foreclosure fee reduces savings / increases cost
        val highApr = buildPlan(4L, c, principalCents = 100_000L, tenureMonths = 12, interestRatePct = 20.0)
        val noFee = PayoffOptimizer.optimize(listOf(highApr), extraCashCents = 120_000L, foreclosureFeePct = 0.0)
        val withFee = PayoffOptimizer.optimize(listOf(highApr), extraCashCents = 120_000L, foreclosureFeePct = 3.0)
        assertTrue(withFee.avalanche.totalSettlementCostCents > noFee.avalanche.totalSettlementCostCents)
        assertTrue(withFee.avalanche.totalInterestSavedCents < noFee.avalanche.totalInterestSavedCents)

        // Insufficient cash reports closest plan and shortfall
        val short = PayoffOptimizer.optimize(listOf(small1, medium), extraCashCents = 10_000L)
        assertTrue(short.snowball.recommendedPlans.isEmpty())
        assertNotNull(short.snowball.closestUnreachablePlan)
        assertEquals(1L, short.snowball.closestUnreachablePlan!!.planWithDetails.plan.id)
        assertEquals(10_000L, short.snowball.shortfallForClosestCents)
        assertNull(bundle.snowball.closestUnreachablePlan)
    }
}
