package com.r2ops.tranche

import com.r2ops.tranche.domain.model.CardNetwork
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.MessageType
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.parser.MessageParserEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MessageParserEngineTest {

    @Test
    fun parsesChaseDeductionSmsAccurately() {
        val parsed = MessageParserEngine.parseMessage(
            sender = "CHASE",
            body = "CHASE Alert: Installment deduction of \$220.00 scheduled for Apple Store on card ending in 4892."
        )

        assertEquals(MessageType.DEDUCTION, parsed.type)
        assertEquals(22_000L, parsed.amountCents)
        assertEquals("4892", parsed.last4)
        assertTrue(parsed.confidence >= 0.85f)
    }

    @Test
    fun parsesCitiConversionSms() {
        val parsed = MessageParserEngine.parseMessage(
            sender = "CitiAlerts",
            body = "Your purchase at B&H Photo has been converted to a new installment plan of \$210.00 on card 1042."
        )

        assertEquals(MessageType.CONVERSION, parsed.type)
        assertEquals(21_000L, parsed.amountCents)
        assertEquals("1042", parsed.last4)
    }

    @Test
    fun teachModeCreatesWorkingCustomTemplate() {
        val sample = "NATIONS BANK: EPP debit USD 145.50 on card 7781 at Abans Colombo."
        val template = MessageParserEngine.createCustomTemplate(
            bank = "Nations Bank",
            senderPattern = "NATIONS BANK",
            type = MessageType.DEDUCTION,
            sampleText = sample,
            amountToken = "145.50",
            last4Token = "7781",
            merchantToken = "Abans"
        )

        val parsed = MessageParserEngine.parseMessage(
            sender = "NATIONS BANK",
            body = sample,
            templates = listOf(template)
        )

        assertEquals(MessageType.DEDUCTION, parsed.type)
        assertEquals(14_550L, parsed.amountCents)
        assertEquals("7781", parsed.last4)
    }

    @Test
    fun autoMatcherDetectsExactMatchAndAmountMismatch() {
        val card = CreditCard(
            id = 1L,
            nickname = "Chase",
            bank = "Chase",
            network = CardNetwork.MASTERCARD,
            last4 = "4892",
            creditLimit = 1_500_000L,
            statementDay = 5,
            dueDay = 12,
            colorArgb = 0xFF1A237E.toInt()
        )
        val plan = InstallmentPlan(
            id = 5L,
            cardId = 1L,
            title = "MacBook Pro",
            merchant = "Apple Store",
            category = "Electronics",
            principal = 528_000L,
            monthlyAmount = 22_000L,
            tenureMonths = 24,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = LocalDate.of(2026, 11, 28),
            status = PlanStatus.ACTIVE
        )
        val inst = Installment(
            id = 99L,
            planId = 5L,
            number = 1,
            dueDate = LocalDate.of(2026, 11, 28),
            amount = 22_000L,
            status = InstallmentStatus.UPCOMING
        )

        val exactParsed = MessageParserEngine.parseMessage(
            sender = "CHASE",
            body = "Installment deduction of \$220.00 on card 4892 for Apple Store"
        )
        val exactMatch = MessageParserEngine.findBestMatch(
            parsed = exactParsed,
            receivedDate = LocalDate.of(2026, 11, 26),
            cards = listOf(card),
            plans = listOf(plan),
            installments = listOf(inst)
        )
        assertNotNull(exactMatch)
        assertFalse(exactMatch!!.isAmountMismatch)
        assertTrue(exactMatch.confidence >= 0.85f)

        val mismatchParsed = MessageParserEngine.parseMessage(
            sender = "CHASE",
            body = "Installment deduction of \$250.00 on card 4892 for Apple Store"
        )
        val mismatch = MessageParserEngine.findBestMatch(
            parsed = mismatchParsed,
            receivedDate = LocalDate.of(2026, 11, 26),
            cards = listOf(card),
            plans = listOf(plan),
            installments = listOf(inst)
        )
        assertNotNull(mismatch)
        assertTrue(mismatch!!.isAmountMismatch)
    }

    @Test
    fun genericBankDoesNotConfuseInstallmentCounterWithCurrencyAmount() {
        val parsed = MessageParserEngine.parseMessage(
            sender = "SAMPATH",
            body = "Installment 1 of 12 deducted LKR 24,500.00 on card ending 4892 at Singer."
        )

        assertEquals(MessageType.DEDUCTION, parsed.type)
        assertEquals(2_450_000L, parsed.amountCents)
        assertEquals("4892", parsed.last4)
    }

    @Test
    fun parsesRupeeAndEuroFallbackAmountsCleanly() {
        val rsParsed = MessageParserEngine.parseMessage(
            sender = "HNB",
            body = "EPP charge Rs. 12,750.50 on card 9012"
        )
        assertEquals(MessageType.DEDUCTION, rsParsed.type)
        assertEquals(1_275_050L, rsParsed.amountCents)
        assertEquals("9012", rsParsed.last4)

        val eurParsed = MessageParserEngine.parseMessage(
            sender = "EuroBank",
            body = "Your split into 6 payments of €85.25 on card 3344 is confirmed."
        )
        assertEquals(MessageType.CONVERSION, eurParsed.type)
        assertEquals(8_525L, eurParsed.amountCents)
        assertEquals("3344", eurParsed.last4)
    }

    @Test
    fun archivedCardsOutOfWindowAndNonDeductionsDoNotMatch() {
        val archivedCard = CreditCard(
            id = 1L,
            nickname = "Old Card",
            bank = "Chase",
            network = CardNetwork.VISA,
            last4 = "4892",
            creditLimit = 500_000L,
            statementDay = 5,
            dueDay = 12,
            colorArgb = 0xFF000000.toInt(),
            archived = true
        )
        val activeCard = archivedCard.copy(id = 2L, archived = false)
        val planOnArchived = InstallmentPlan(
            id = 5L,
            cardId = 1L,
            title = "Archived Plan",
            merchant = "Apple",
            category = "Electronics",
            principal = 60_000L,
            monthlyAmount = 20_000L,
            tenureMonths = 3,
            interestRate = 0.0,
            processingFee = 0L,
            startDate = LocalDate.of(2026, 11, 20),
            status = PlanStatus.ACTIVE
        )
        val planOnActive = planOnArchived.copy(id = 6L, cardId = 2L)
        val instArchived = Installment(
            id = 10L,
            planId = 5L,
            number = 1,
            dueDate = LocalDate.of(2026, 11, 20),
            amount = 20_000L,
            status = InstallmentStatus.UPCOMING
        )
        val instActive = instArchived.copy(id = 11L, planId = 6L)

        val deduction = MessageParserEngine.parseMessage(
            sender = "CHASE",
            body = "Installment deduction of \$200.00 on card 4892"
        )
        // Archived card must never match
        assertNull(
            MessageParserEngine.findBestMatch(
                parsed = deduction,
                receivedDate = LocalDate.of(2026, 11, 20),
                cards = listOf(archivedCard),
                plans = listOf(planOnArchived),
                installments = listOf(instArchived)
            )
        )
        // Out of 18-day tolerance window must not match
        assertNull(
            MessageParserEngine.findBestMatch(
                parsed = deduction,
                receivedDate = LocalDate.of(2026, 12, 15),
                cards = listOf(activeCard),
                plans = listOf(planOnActive),
                installments = listOf(instActive)
            )
        )
        // Conversion alerts must not auto-match installments
        val conversion = MessageParserEngine.parseMessage(
            sender = "Citi",
            body = "Your purchase has been converted to a new installment plan of \$200.00 on card 4892."
        )
        assertNull(
            MessageParserEngine.findBestMatch(
                parsed = conversion,
                receivedDate = LocalDate.of(2026, 11, 20),
                cards = listOf(activeCard),
                plans = listOf(planOnActive),
                installments = listOf(instActive)
            )
        )
    }
}
