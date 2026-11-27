package com.nebulatech.installmentpulse

import com.nebulatech.installmentpulse.domain.model.CardNetwork
import com.nebulatech.installmentpulse.domain.model.CreditCard
import com.nebulatech.installmentpulse.domain.model.Installment
import com.nebulatech.installmentpulse.domain.model.InstallmentPlan
import com.nebulatech.installmentpulse.domain.model.InstallmentStatus
import com.nebulatech.installmentpulse.domain.model.MessageType
import com.nebulatech.installmentpulse.domain.model.PlanStatus
import com.nebulatech.installmentpulse.domain.parser.MessageParserEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
}
