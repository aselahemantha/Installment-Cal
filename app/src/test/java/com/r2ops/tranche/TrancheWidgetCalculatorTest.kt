package com.r2ops.tranche

import com.r2ops.tranche.domain.model.AppThemeMode
import com.r2ops.tranche.domain.model.CardNetwork
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.widget.TrancheWidgetCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class TrancheWidgetCalculatorTest {

    private val today = LocalDate.of(2026, 12, 8)

    private fun sampleCard(
        id: Long = 1L,
        nickname: String = "Sapphire",
        last4: String = "4892",
        currency: String = "USD"
    ) = CreditCard(
        id = id,
        nickname = nickname,
        bank = "Chase",
        network = CardNetwork.VISA,
        last4 = last4,
        creditLimit = 500_000L,
        currency = currency,
        statementDay = 15,
        dueDay = 5,
        colorArgb = 0xFF336699.toInt()
    )

    private fun samplePlan(
        id: Long,
        cardId: Long = 1L,
        title: String,
        tenureMonths: Int = 6,
        status: PlanStatus = PlanStatus.ACTIVE
    ) = InstallmentPlan(
        id = id,
        cardId = cardId,
        title = title,
        merchant = null,
        category = null,
        principal = 60_000L,
        monthlyAmount = 10_000L,
        tenureMonths = tenureMonths,
        interestRate = 0.0,
        processingFee = 0L,
        includeFeeInInstallments = false,
        startDate = today.minusMonths(1),
        status = status
    )

    @Test
    fun `empty plans produces empty widget snapshot with preferences preserved`() {
        val accent = 0xFF4F86C6.toInt()
        val data = TrancheWidgetCalculator.compute(
            plans = emptyList(),
            defaultCurrency = "LKR",
            appAccentArgb = accent,
            today = today
        )

        assertNull(data.nextDeduction)
        assertEquals(0L, data.thisMonthTotalCents)
        assertEquals(0L, data.thisMonthRemainingCents)
        assertEquals(0, data.thisMonthPlanCount)
        assertEquals(0, data.activePlanCount)
        assertEquals("LKR", data.currencyCode)
        assertEquals(accent, data.appAccentArgb)
    }

    @Test
    fun `selects overdue active deduction ahead of future deductions and ignores completed or foreclosed plans`() {
        val card = sampleCard(currency = "LKR")
        val completedEarlierPlan = PlanWithDetails(
            plan = samplePlan(id = 1L, title = "Old Phone", status = PlanStatus.COMPLETED),
            card = card,
            installments = listOf(
                Installment(1L, 1L, 1, today.minusDays(5), 5_000L, InstallmentStatus.UPCOMING)
            )
        )
        val foreclosedPlan = PlanWithDetails(
            plan = samplePlan(id = 2L, title = "Laptop", status = PlanStatus.FORECLOSED),
            card = card,
            installments = listOf(
                Installment(2L, 2L, 1, today.minusDays(3), 8_000L, InstallmentStatus.UPCOMING)
            )
        )
        val futureActivePlan = PlanWithDetails(
            plan = samplePlan(id = 3L, title = "TV", tenureMonths = 12, status = PlanStatus.ACTIVE),
            card = card,
            installments = listOf(
                Installment(3L, 3L, 2, today.plusDays(6), 12_000L, InstallmentStatus.UPCOMING)
            )
        )
        val overdueActivePlan = PlanWithDetails(
            plan = samplePlan(id = 4L, title = "Insurance", tenureMonths = 12, status = PlanStatus.ACTIVE),
            card = card,
            installments = listOf(
                Installment(4L, 4L, 3, today.minusDays(2), 9_000L, InstallmentStatus.MISSED),
                Installment(5L, 4L, 4, today.plusMonths(1), 9_000L, InstallmentStatus.UPCOMING)
            )
        )

        val data = TrancheWidgetCalculator.compute(
            plans = listOf(completedEarlierPlan, foreclosedPlan, futureActivePlan, overdueActivePlan),
            defaultCurrency = "USD",
            appAccentArgb = null,
            today = today
        )

        val next = data.nextDeduction
        assertNotNull(next)
        assertEquals(4L, next!!.planId)
        assertEquals("Insurance", next.planTitle)
        assertEquals("Sapphire", next.cardNickname)
        assertEquals("4892", next.cardLast4)
        assertEquals(9_000L, next.amountCents)
        assertEquals("LKR", next.currencyCode)
        assertEquals(-2L, next.daysUntilDue)
        assertEquals(3, next.installmentNumber)
        assertEquals(12, next.totalInstallments)
        assertEquals(2, data.activePlanCount)
    }

    @Test
    fun `computes due today and future daysUntilDue accurately`() {
        val card = sampleCard()
        val dueTodayPlan = PlanWithDetails(
            plan = samplePlan(id = 10L, title = "Gym", status = PlanStatus.ACTIVE),
            card = card,
            installments = listOf(
                Installment(10L, 10L, 1, today, 4_500L, InstallmentStatus.UPCOMING)
            )
        )

        val dueTodayData = TrancheWidgetCalculator.compute(
            plans = listOf(dueTodayPlan),
            defaultCurrency = "USD",
            appAccentArgb = null,
            today = today
        )
        assertEquals(0L, dueTodayData.nextDeduction?.daysUntilDue)

        val futurePlan = PlanWithDetails(
            plan = samplePlan(id = 11L, title = "Flights", status = PlanStatus.ACTIVE),
            card = card,
            installments = listOf(
                Installment(11L, 11L, 1, today.plusDays(4), 25_000L, InstallmentStatus.UPCOMING)
            )
        )

        val futureData = TrancheWidgetCalculator.compute(
            plans = listOf(futurePlan),
            defaultCurrency = "USD",
            appAccentArgb = null,
            today = today
        )
        assertEquals(4L, futureData.nextDeduction?.daysUntilDue)
    }

    @Test
    fun `aggregates current month total vs unpaid remaining and distinct plans due`() {
        val card = sampleCard(currency = "USD")
        val planOne = PlanWithDetails(
            plan = samplePlan(id = 1L, title = "Plan One", status = PlanStatus.ACTIVE),
            card = card,
            installments = listOf(
                // Paid earlier this month -> counts in total, excluded from remaining & plans due
                Installment(1L, 1L, 1, today.withDayOfMonth(2), 10_000L, InstallmentStatus.PAID, paidDate = today.withDayOfMonth(2)),
                // Unpaid later this month -> counts in total, remaining, and plans due (once)
                Installment(2L, 1L, 2, today.withDayOfMonth(20), 10_000L, InstallmentStatus.UPCOMING),
                // Next month -> excluded from this month
                Installment(3L, 1L, 3, today.plusMonths(1), 10_000L, InstallmentStatus.UPCOMING)
            )
        )
        val planTwo = PlanWithDetails(
            plan = samplePlan(id = 2L, title = "Plan Two", status = PlanStatus.ACTIVE),
            card = card,
            installments = listOf(
                // Two unpaid entries in the same month on one plan -> counts once in distinct thisMonthPlanCount
                Installment(4L, 2L, 1, today.withDayOfMonth(10), 5_000L, InstallmentStatus.UPCOMING),
                Installment(5L, 2L, 2, today.withDayOfMonth(25), 5_000L, InstallmentStatus.MISMATCH),
                // Prior month -> excluded
                Installment(6L, 2L, 3, today.minusMonths(1), 5_000L, InstallmentStatus.PAID)
            )
        )
        val completedPlanSameMonth = PlanWithDetails(
            plan = samplePlan(id = 3L, title = "Finished", status = PlanStatus.COMPLETED),
            card = card,
            installments = listOf(
                Installment(7L, 3L, 6, today.withDayOfMonth(3), 50_000L, InstallmentStatus.PAID)
            )
        )

        val data = TrancheWidgetCalculator.compute(
            plans = listOf(planOne, planTwo, completedPlanSameMonth),
            defaultCurrency = "USD",
            appAccentArgb = null,
            today = today
        )

        assertEquals(30_000L, data.thisMonthTotalCents)
        assertEquals(10_000L, data.thisMonthPaidCents)
        assertEquals(20_000L, data.thisMonthRemainingCents)
        assertEquals(1f / 3f, data.thisMonthPaidFraction, 0.001f)
        assertEquals(2, data.thisMonthPlanCount)
        assertEquals(2, data.activePlanCount)
    }

    @Test
    fun `caps upcoming deductions at three sorted items and propagates themeMode, cardColorArgb, and month labels`() {
        val colorOne = 0xFF182238.toInt()
        val colorTwo = 0xFF134252.toInt()
        val cardOne = sampleCard(id = 1L, nickname = "Blue", last4 = "1111").copy(colorArgb = colorOne)
        val cardTwo = sampleCard(id = 2L, nickname = "Teal", last4 = "2222").copy(colorArgb = colorTwo)

        val p4 = PlanWithDetails(
            plan = samplePlan(id = 40L, cardId = 2L, title = "Fourth"),
            card = cardTwo,
            installments = listOf(Installment(40L, 40L, 1, today.plusDays(10), 4_000L, InstallmentStatus.UPCOMING))
        )
        val p2 = PlanWithDetails(
            plan = samplePlan(id = 20L, cardId = 2L, title = "Second"),
            card = cardTwo,
            installments = listOf(Installment(20L, 20L, 1, today.plusDays(2), 2_000L, InstallmentStatus.UPCOMING))
        )
        val p1 = PlanWithDetails(
            plan = samplePlan(id = 10L, cardId = 1L, title = "First"),
            card = cardOne,
            installments = listOf(Installment(10L, 10L, 1, today.plusDays(1), 1_000L, InstallmentStatus.UPCOMING))
        )
        val p3 = PlanWithDetails(
            plan = samplePlan(id = 30L, cardId = 1L, title = "Third"),
            card = cardOne,
            installments = listOf(Installment(30L, 30L, 1, today.plusDays(5), 3_000L, InstallmentStatus.UPCOMING))
        )

        val data = TrancheWidgetCalculator.compute(
            plans = listOf(p4, p2, p1, p3),
            defaultCurrency = "USD",
            appAccentArgb = 0xFF5C93DC.toInt(),
            themeMode = AppThemeMode.DARK,
            today = today
        )

        assertEquals(AppThemeMode.DARK, data.themeMode)
        assertEquals(3, data.upcomingDeductions.size)
        assertEquals(listOf("First", "Second", "Third"), data.upcomingDeductions.map { it.planTitle })
        assertEquals(colorOne, data.nextDeduction?.cardColorArgb)
        assertEquals(colorTwo, data.upcomingDeductions[1].cardColorArgb)
        assertEquals(true, data.monthShortLabel.isNotBlank())
        assertEquals(true, data.monthFullLabel.contains("2026"))
    }
}
