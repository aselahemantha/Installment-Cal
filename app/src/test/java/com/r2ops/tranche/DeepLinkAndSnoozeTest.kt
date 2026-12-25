package com.r2ops.tranche

import com.r2ops.tranche.system.DeductionReminderWorker
import com.r2ops.tranche.ui.navigation.AppDeepLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DeepLinkAndSnoozeTest {

    @Test
    fun parseDeepLinkHandlesAllTargetsAndRejectsInvalidIds() {
        assertEquals(
            AppDeepLink.PlanDetail(42L),
            AppDeepLink.parse(AppDeepLink.TARGET_PLAN_DETAIL, 42L)
        )
        assertNull(AppDeepLink.parse(AppDeepLink.TARGET_PLAN_DETAIL, 0L))
        assertNull(AppDeepLink.parse(AppDeepLink.TARGET_PLAN_DETAIL, -1L))

        assertEquals(
            AppDeepLink.CardDetail(7L),
            AppDeepLink.parse(AppDeepLink.TARGET_CARD_DETAIL, 7L)
        )
        assertNull(AppDeepLink.parse(AppDeepLink.TARGET_CARD_DETAIL, 0L))

        assertEquals(AppDeepLink.AddPlan, AppDeepLink.parse(AppDeepLink.TARGET_ADD_PLAN))
        assertEquals(AppDeepLink.Simulator, AppDeepLink.parse(AppDeepLink.TARGET_SIMULATOR))
        assertEquals(AppDeepLink.Calendar, AppDeepLink.parse(AppDeepLink.TARGET_CALENDAR))
        assertEquals(AppDeepLink.ReviewQueue, AppDeepLink.parse(AppDeepLink.TARGET_REVIEW_QUEUE))

        assertNull(AppDeepLink.parse(null))
        assertNull(AppDeepLink.parse("unknown_route"))
    }

    @Test
    fun isSnoozedRespectsFutureTodayPastAndCorruptValues() {
        val today = LocalDate.of(2026, 12, 25)
        assertTrue(DeductionReminderWorker.isSnoozed("2026-12-26", today))
        assertTrue(DeductionReminderWorker.isSnoozed("2027-01-01", today))
        assertFalse(DeductionReminderWorker.isSnoozed("2026-12-25", today))
        assertFalse(DeductionReminderWorker.isSnoozed("2026-12-24", today))
        assertFalse(DeductionReminderWorker.isSnoozed(null, today))
        assertFalse(DeductionReminderWorker.isSnoozed("", today))
        assertFalse(DeductionReminderWorker.isSnoozed("not-a-date", today))
    }
}
