package com.r2ops.tranche

import androidx.compose.ui.graphics.Color
import com.r2ops.tranche.data.repository.BackupCard
import com.r2ops.tranche.data.repository.BackupInstallment
import com.r2ops.tranche.data.repository.BackupPlan
import com.r2ops.tranche.data.repository.BackupSnapshot
import com.r2ops.tranche.data.repository.BackupTemplate
import com.r2ops.tranche.data.security.KeystorePassphraseProvider
import com.r2ops.tranche.domain.model.CardNetwork
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.InterestType
import com.r2ops.tranche.domain.model.MessageType
import com.r2ops.tranche.domain.model.PaymentFrequency
import com.r2ops.tranche.domain.model.PlanCategory
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.system.DeductionReminderWorker
import com.r2ops.tranche.ui.theme.CardColorPresets
import com.r2ops.tranche.ui.theme.DarkPulseColors
import com.r2ops.tranche.ui.theme.LightPulseColors
import com.r2ops.tranche.ui.theme.withAppAccent
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreUtilitiesAndBackupSnapshotTest {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    @Test
    fun backupSnapshotSerializesEncryptsDecryptsAndDeserializesWithFullIntegrity() {
        val original = BackupSnapshot(
            version = 1,
            exportedAtEpochMs = 1_796_140_000_000L,
            cards = listOf(
                BackupCard(
                    id = 1L,
                    nickname = "Sapphire Preferred",
                    bank = "Chase",
                    network = CardNetwork.VISA.name,
                    last4 = "4092",
                    creditLimit = 1_500_000L,
                    currency = "USD",
                    statementDay = 5,
                    dueDay = 12,
                    colorArgb = 0xFF182238.toInt(),
                    archived = false
                )
            ),
            plans = listOf(
                BackupPlan(
                    id = 10L,
                    cardId = 1L,
                    title = "MacBook Pro M3",
                    merchant = "Apple Store",
                    category = "Electronics",
                    principal = 240_000L,
                    monthlyAmount = 20_000L,
                    tenureMonths = 12,
                    interestRate = 0.0,
                    processingFee = 500L,
                    includeFeeInInstallments = true,
                    startDateEpochDay = 20_750L,
                    status = PlanStatus.ACTIVE.name,
                    notes = "0% promo split"
                )
            ),
            installments = listOf(
                BackupInstallment(
                    id = 100L,
                    planId = 10L,
                    number = 1,
                    dueDateEpochDay = 20_750L,
                    amount = 20_000L,
                    status = InstallmentStatus.PAID.name,
                    paidDateEpochDay = 20_750L
                ),
                BackupInstallment(
                    id = 101L,
                    planId = 10L,
                    number = 2,
                    dueDateEpochDay = 20_780L,
                    amount = 20_000L,
                    status = InstallmentStatus.UPCOMING.name,
                    paidDateEpochDay = null
                )
            ),
            customTemplates = listOf(
                BackupTemplate(
                    bank = "Nations Trust",
                    senderPattern = "(?i)ntb",
                    type = MessageType.DEDUCTION.name,
                    regex = "(?i)LKR\\s?([0-9,]+)"
                )
            )
        )

        val encodedJson = json.encodeToString(original)
        val encryptedBytes = KeystorePassphraseProvider.encryptBackupPayload(encodedJson, "RestorePass!2026")
        val decryptedJson = KeystorePassphraseProvider.decryptBackupPayload(encryptedBytes, "RestorePass!2026")
        val decoded = json.decodeFromString<BackupSnapshot>(decryptedJson)

        assertEquals(original, decoded)
        assertTrue(decoded.plans.first().includeFeeInInstallments)

        val legacyJsonWithoutFlag = encodedJson.replace(""",\s*"includeFeeInInstallments":\s*true""".toRegex(), "")
        val legacyDecoded = json.decodeFromString<BackupSnapshot>(legacyJsonWithoutFlag)
        assertFalse(legacyDecoded.plans.first().includeFeeInInstallments)
    }

    @Test
    fun formattersHandleCurrenciesCompactOrdinalsAndLast4Sanitization() {
        assertEquals("$1,250.50", Formatters.formatMoney(125_050L, "USD", showCents = true))
        assertEquals("-$20.00", Formatters.formatMoney(-2_000L, "USD", showCents = true))
        assertEquals("LKR24,500", Formatters.formatMoney(2_450_000L, "LKR", showCents = false))
        assertEquals("$1.5k", Formatters.formatCompactMoney(150_000L, "USD"))
        assertEquals("$2k", Formatters.formatCompactMoney(200_000L, "USD"))

        assertEquals("1st", Formatters.formatOrdinal(1))
        assertEquals("2nd", Formatters.formatOrdinal(2))
        assertEquals("3rd", Formatters.formatOrdinal(3))
        assertEquals("4th", Formatters.formatOrdinal(4))
        assertEquals("11th", Formatters.formatOrdinal(11))
        assertEquals("12th", Formatters.formatOrdinal(12))
        assertEquals("13th", Formatters.formatOrdinal(13))
        assertEquals("21st", Formatters.formatOrdinal(21))
        assertEquals("22nd", Formatters.formatOrdinal(22))
        assertEquals("23rd", Formatters.formatOrdinal(23))

        // Privacy enforcement: full PANs / extra characters are stripped to first 4 digits
        assertEquals("4532", Formatters.sanitizeLast4Input("4532-1234-5678-9012"))
        assertEquals("4092", Formatters.sanitizeLast4Input("abc4092xyz"))
    }

    @Test
    fun reminderWorkerQuietHoursHandlesOvernightAndDaytimeWindows() {
        // Overnight 22:00 -> 07:00
        assertTrue(DeductionReminderWorker.isInQuietHours(22, 22, 7))
        assertTrue(DeductionReminderWorker.isInQuietHours(23, 22, 7))
        assertTrue(DeductionReminderWorker.isInQuietHours(0, 22, 7))
        assertTrue(DeductionReminderWorker.isInQuietHours(6, 22, 7))
        assertFalse(DeductionReminderWorker.isInQuietHours(7, 22, 7))
        assertFalse(DeductionReminderWorker.isInQuietHours(15, 22, 7))
        assertFalse(DeductionReminderWorker.isInQuietHours(21, 22, 7))

        // Daytime 13:00 -> 15:00
        assertTrue(DeductionReminderWorker.isInQuietHours(13, 13, 15))
        assertTrue(DeductionReminderWorker.isInQuietHours(14, 13, 15))
        assertFalse(DeductionReminderWorker.isInQuietHours(15, 13, 15))
        assertFalse(DeductionReminderWorker.isInQuietHours(12, 13, 15))
    }

    @Test
    fun planCategoryFromStringSupportsExpandedCategoriesCaseInsensitively() {
        assertEquals(PlanCategory.INSURANCE, PlanCategory.fromString("Insurance"))
        assertEquals(PlanCategory.INSURANCE, PlanCategory.fromString("insurance"))
        assertEquals(PlanCategory.AUTOMOTIVE, PlanCategory.fromString("AUTOMOTIVE"))
        assertEquals(PlanCategory.FURNITURE, PlanCategory.fromString("Furniture"))
        assertEquals(PlanCategory.UTILITIES, PlanCategory.fromString("Utilities & Bills"))
        assertEquals(PlanCategory.JEWELRY, PlanCategory.fromString("jewelry & watches"))
        assertEquals(PlanCategory.FITNESS, PlanCategory.fromString("Fitness"))
        assertEquals(PlanCategory.DINING, PlanCategory.fromString("Dining & Events"))
        assertEquals(PlanCategory.SUBSCRIPTIONS, PlanCategory.fromString("Subscriptions"))
        assertEquals(PlanCategory.OTHER, PlanCategory.fromString("unknown category"))
    }

    @Test
    fun cardColorPresetsBuildsThreeStopGradientForCustomColor() {
        val customArgb = 0xFF123456.toInt()
        val preset = CardColorPresets.fromArgb(customArgb)

        assertEquals(customArgb, preset.argb)
        assertEquals(3, preset.gradientColors.size)
        assertEquals(Color(customArgb), preset.gradientColors[1])
    }

    @Test
    fun withAppAccentPreservesNullAndComputesContrastSafeForegrounds() {
        assertEquals(LightPulseColors, LightPulseColors.withAppAccent(null, darkTheme = false))
        assertEquals(DarkPulseColors, DarkPulseColors.withAppAccent(null, darkTheme = true))

        val brightYellow = 0xFFF2C84B.toInt()
        val lightWithYellow = LightPulseColors.withAppAccent(brightYellow, darkTheme = false)
        assertEquals(Color(brightYellow), lightWithYellow.yellow)
        assertEquals(Color(0xFF1A1614), lightWithYellow.onFabContainer)

        val deepNavy = 0xFF1E293B.toInt()
        val darkWithNavy = DarkPulseColors.withAppAccent(deepNavy, darkTheme = true)
        assertEquals(Color(deepNavy), darkWithNavy.yellow)
        assertEquals(Color(0xFFFFFEFA), darkWithNavy.onFabContainer)
    }

    @Test
    fun legacyBackupCardJsonWithoutMonthlyCapDeserializesCleanly() {
        val legacyJson = """
            {
              "id": 1,
              "nickname": "Classic",
              "bank": "Chase",
              "network": "VISA",
              "last4": "4092",
              "creditLimit": 1500000,
              "currency": "USD",
              "statementDay": 5,
              "dueDay": 12,
              "colorArgb": -15195592,
              "archived": false
            }
        """.trimIndent()
        val parsed = json.decodeFromString<BackupCard>(legacyJson)
        assertNull(parsed.monthlyBudgetCap)
    }

    @Test
    fun formatHourOfDayFormatsAndClampsBounds() {
        assertEquals("12 AM", Formatters.formatHourOfDay(0))
        assertEquals("7 AM", Formatters.formatHourOfDay(7))
        assertEquals("12 PM", Formatters.formatHourOfDay(12))
        assertEquals("10 PM", Formatters.formatHourOfDay(22))
        assertEquals("12 AM", Formatters.formatHourOfDay(-1))
        assertEquals("11 PM", Formatters.formatHourOfDay(25))
    }

    @Test
    fun legacyBackupPlanJsonWithoutInterestTypeOrFrequencyDeserializesCleanly() {
        val legacyPlanJson = """
            {
              "id": 10,
              "cardId": 1,
              "title": "Laptop",
              "merchant": "Apple",
              "category": "Electronics",
              "principal": 120000,
              "monthlyAmount": 10000,
              "tenureMonths": 12,
              "interestRate": 0.0,
              "processingFee": 0,
              "includeFeeInInstallments": false,
              "startDateEpochDay": 20750,
              "status": "ACTIVE",
              "notes": null
            }
        """.trimIndent()
        val parsed = json.decodeFromString<BackupPlan>(legacyPlanJson)
        assertEquals(InterestType.REDUCING_BALANCE.name, parsed.interestType)
        assertEquals(PaymentFrequency.MONTHLY.name, parsed.frequency)
    }
}
