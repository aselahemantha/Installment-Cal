package com.r2ops.tranche

import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.ui.screens.plans.computeScheduleScrollTargetIndex
import com.r2ops.tranche.ui.screens.plans.findCurrentInstallmentIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PlanDetailScrollTargetTest {

    private val baseDate = LocalDate.of(2026, 1, 10)

    private fun inst(
        number: Int,
        status: InstallmentStatus,
        dueDate: LocalDate = baseDate.plusMonths((number - 1).toLong())
    ) = Installment(
        id = number.toLong(),
        planId = 1L,
        number = number,
        dueDate = dueDate,
        amount = 10_000L,
        status = status
    )

    @Test
    fun `findCurrentInstallmentIndex handles empty, all paid, first unpaid, and mid-schedule unpaid`() {
        assertEquals(-1, findCurrentInstallmentIndex(emptyList()))

        val allPaid = listOf(
            inst(1, InstallmentStatus.PAID),
            inst(2, InstallmentStatus.PAID)
        )
        assertEquals(-1, findCurrentInstallmentIndex(allPaid))

        val firstUnpaid = listOf(
            inst(1, InstallmentStatus.UPCOMING),
            inst(2, InstallmentStatus.UPCOMING)
        )
        assertEquals(0, findCurrentInstallmentIndex(firstUnpaid))

        val midSchedule = listOf(
            inst(1, InstallmentStatus.PAID),
            inst(2, InstallmentStatus.PAID),
            inst(3, InstallmentStatus.PAID),
            inst(4, InstallmentStatus.MISSED),
            inst(5, InstallmentStatus.UPCOMING)
        )
        assertEquals(3, findCurrentInstallmentIndex(midSchedule))
    }

    @Test
    fun `findCurrentInstallmentIndex selects earliest unpaid dueDate regardless of status`() {
        val mixed = listOf(
            inst(1, InstallmentStatus.PAID),
            inst(2, InstallmentStatus.UPCOMING, dueDate = baseDate.plusMonths(3)),
            inst(3, InstallmentStatus.MISMATCH, dueDate = baseDate.plusMonths(1))
        )
        assertEquals(2, findCurrentInstallmentIndex(mixed))
    }

    @Test
    fun `computeScheduleScrollTargetIndex returns null unless past first installment`() {
        assertNull(computeScheduleScrollTargetIndex(headerItemCount = 3, currentInstallmentIndex = -1))
        assertNull(computeScheduleScrollTargetIndex(headerItemCount = 3, currentInstallmentIndex = 0))
        // Scrolls to preceding item (index 3 + 5 - 1 = 7) so completed context row sits right above current #6
        assertEquals(7, computeScheduleScrollTargetIndex(headerItemCount = 3, currentInstallmentIndex = 5))
    }
}
