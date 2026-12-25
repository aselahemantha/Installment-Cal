package com.r2ops.tranche

import com.r2ops.tranche.domain.calculator.ProtectionAlertKind
import com.r2ops.tranche.domain.calculator.ReminderPolicy
import com.r2ops.tranche.domain.export.IcsCalendarExporter
import com.r2ops.tranche.domain.model.CardNetwork
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.parser.AutoMatchOutcome
import com.r2ops.tranche.domain.parser.MessageParserEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class PowerUserFeaturesTest {

    private val today = LocalDate.of(2026, 12, 25)

    private fun sampleCard(id: Long = 1L, last4: String = "4892") = CreditCard(
        id = id,
        nickname = "Sapphire",
        bank = "Chase",
        network = CardNetwork.VISA,
        last4 = last4,
        creditLimit = 500_000L,
        currency = "USD",
        statementDay = 5,
        dueDay = 25,
        colorArgb = 0xFF182238.toInt()
    )

    private fun samplePlanWithDetails(
        id: Long = 10L,
        card: CreditCard = sampleCard(),
        status: PlanStatus = PlanStatus.ACTIVE,
        title: String = "Laptop, Pro; M4",
        installments: List<Installment> = listOf(
            Installment(1L, id, 1, today.minusMonths(1), 10_000L, InstallmentStatus.PAID, paidDate = today.minusMonths(1)),
            Installment(2L, id, 2, today.plusDays(2), 10_000L, InstallmentStatus.UPCOMING)
        ),
        returnWindowDate: LocalDate? = today.plusDays(5),
        warrantyExpiryDate: LocalDate? = today.plusDays(12)
    ) = PlanWithDetails(
        plan = InstallmentPlan(
            id = id,
            cardId = card.id,
            title = title,
            merchant = "Apple, Inc.",
            category = "Electronics",
            principal = 20_000L,
            monthlyAmount = 10_000L,
            tenureMonths = 2,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = today.minusMonths(1),
            status = status,
            warrantyExpiryDate = warrantyExpiryDate,
            returnWindowDate = returnWindowDate
        ),
        card = card,
        installments = installments
    )

    @Test
    fun validateRegexAcceptsValidAndRejectsInvalidPatterns() {
        assertNull(MessageParserEngine.validateRegex("(?i)chase.*(\\d{4})"))
        assertNotNull(MessageParserEngine.validateRegex("[unclosed("))
        assertNotNull(MessageParserEngine.validateRegex("   "))
    }

    @Test
    fun diagnoseMessageExplainsAutoMatchUnknownCardMismatchAndNonDeduction() {
        val card = sampleCard()
        val pwd = samplePlanWithDetails(card = card)
        val plans = listOf(pwd.plan)
        val insts = pwd.installments

        val autoOk = MessageParserEngine.diagnoseMessage(
            sender = "Chase",
            body = "Installment deduction \$100.00 on card ending in 4892 for Apple",
            receivedDate = today,
            templates = MessageParserEngine.builtInTemplates(),
            cards = listOf(card),
            plans = plans,
            installments = insts
        )
        assertEquals(AutoMatchOutcome.WOULD_AUTO_MATCH, autoOk.outcome)

        val unknownCard = MessageParserEngine.diagnoseMessage(
            sender = "Chase",
            body = "Installment deduction \$100.00 on card ending in 9999 for Apple",
            receivedDate = today,
            templates = MessageParserEngine.builtInTemplates(),
            cards = listOf(card),
            plans = plans,
            installments = insts
        )
        assertEquals(AutoMatchOutcome.PENDING_REVIEW, unknownCard.outcome)
        assertTrue(unknownCard.reasons.any { it.contains("9999") })

        val mismatch = MessageParserEngine.diagnoseMessage(
            sender = "Chase",
            body = "Installment deduction \$125.00 on card ending in 4892 for Apple",
            receivedDate = today,
            templates = MessageParserEngine.builtInTemplates(),
            cards = listOf(card),
            plans = plans,
            installments = insts
        )
        assertEquals(AutoMatchOutcome.PENDING_REVIEW, mismatch.outcome)
        assertTrue(mismatch.reasons.any { it.contains("mismatch", ignoreCase = true) })

        val statementMsg = MessageParserEngine.diagnoseMessage(
            sender = "Chase",
            body = "Your statement balance is ready for \$450.00 on card ending in 4892",
            receivedDate = today,
            templates = MessageParserEngine.builtInTemplates(),
            cards = listOf(card),
            plans = plans,
            installments = insts
        )
        assertEquals(AutoMatchOutcome.PENDING_REVIEW, statementMsg.outcome)
        assertTrue(statementMsg.reasons.any { it.contains("Statement", ignoreCase = true) })
    }

    @Test
    fun icsExporterEmitsValidCrlfCalendarSkippingPaidInstallmentsAndIncludingProtectionEvents() {
        val active = samplePlanWithDetails()
        val foreclosed = samplePlanWithDetails(
            id = 20L,
            status = PlanStatus.FORECLOSED,
            title = "Old Phone",
            returnWindowDate = today.plusDays(3),
            warrantyExpiryDate = today.plusDays(10)
        )

        val ics = IcsCalendarExporter.generateIcs(
            plansWithDetails = listOf(active, foreclosed),
            defaultCurrency = "USD",
            generatedAt = Instant.parse("2026-12-25T10:00:00Z")
        )

        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
        assertTrue(ics.contains("BEGIN:VALARM\r\n"))
        // Only unpaid installment (id=2) appears; paid installment (id=1) is excluded
        assertTrue(ics.contains("tranche-inst-10-2@r2ops.tranche"))
        assertFalse(ics.contains("tranche-inst-10-1@r2ops.tranche"))
        // Escaped comma and semicolon
        assertTrue(ics.contains("Laptop\\, Pro\\; M4"))
        // Return window & warranty events present for active, excluded for foreclosed
        assertTrue(ics.contains("tranche-return-10@r2ops.tranche"))
        assertTrue(ics.contains("tranche-warranty-10@r2ops.tranche"))
        assertFalse(ics.contains("tranche-return-20@r2ops.tranche"))
        assertFalse(ics.contains("tranche-warranty-20@r2ops.tranche"))
    }

    @Test
    fun protectionAlertsRespectWindowBoundsAndWorkOnCompletedPlans() {
        val completed = samplePlanWithDetails(
            status = PlanStatus.COMPLETED,
            returnWindowDate = today.plusDays(7),
            warrantyExpiryDate = today.plusDays(14)
        )
        val alerts = ReminderPolicy.evaluateProtectionAlerts(completed, today)
        assertEquals(2, alerts.size)
        assertTrue(alerts.any { it.kind == ProtectionAlertKind.RETURN_WINDOW && it.daysRemaining == 7 })
        assertTrue(alerts.any { it.kind == ProtectionAlertKind.WARRANTY && it.daysRemaining == 14 })

        val outOfWindow = samplePlanWithDetails(
            returnWindowDate = today.plusDays(8),
            warrantyExpiryDate = today.plusDays(15)
        )
        assertTrue(ReminderPolicy.evaluateProtectionAlerts(outOfWindow, today).isEmpty())

        val expired = samplePlanWithDetails(
            returnWindowDate = today.minusDays(1),
            warrantyExpiryDate = today.minusDays(1)
        )
        assertTrue(ReminderPolicy.evaluateProtectionAlerts(expired, today).isEmpty())
    }
}
