package com.r2ops.tranche.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToLong

data class CreditCard(
    val id: Long = 0,
    val nickname: String,
    val bank: String,
    val network: CardNetwork,
    val last4: String,
    val creditLimit: Long?,
    val currency: String = "USD",
    val statementDay: Int,
    val dueDay: Int,
    val colorArgb: Int,
    val archived: Boolean = false,
    val monthlyBudgetCap: Long? = null
)

data class InstallmentPlan(
    val id: Long = 0,
    val cardId: Long,
    val title: String,
    val merchant: String?,
    val category: String?,
    val principal: Long,
    val monthlyAmount: Long,
    val tenureMonths: Int,
    val interestRate: Double,
    val processingFee: Long,
    val includeFeeInInstallments: Boolean = false,
    val interestType: InterestType = InterestType.REDUCING_BALANCE,
    val frequency: PaymentFrequency = PaymentFrequency.MONTHLY,
    val startDate: LocalDate,
    val status: PlanStatus = PlanStatus.ACTIVE,
    val notes: String? = null,
    val warrantyExpiryDate: LocalDate? = null,
    val returnWindowDate: LocalDate? = null,
    val receiptFileName: String? = null,
    val receiptMimeType: String? = null,
    val receiptDisplayName: String? = null
) {
    val monthlyEquivalentCents: Long
        get() = if (frequency == PaymentFrequency.MONTHLY) {
            monthlyAmount
        } else {
            (monthlyAmount.toDouble() * (frequency.periodsPerYear / 12.0)).roundToLong()
        }
}

data class Installment(
    val id: Long = 0,
    val planId: Long,
    val number: Int,
    val dueDate: LocalDate,
    val amount: Long,
    val status: InstallmentStatus = InstallmentStatus.UPCOMING,
    val paidDate: LocalDate? = null,
    val matchedMessageId: Long? = null
)

data class DetectedMessage(
    val id: Long = 0,
    val source: MessageSource,
    val sender: String,
    val body: String,
    val receivedAt: Instant,
    val type: MessageType,
    val extractedAmount: Long?,
    val extractedLast4: String?,
    val extractedMerchant: String?,
    val confidence: Float,
    val reviewStatus: ReviewStatus
)

data class ParserTemplate(
    val id: Long = 0,
    val bank: String,
    val senderPattern: String,
    val type: MessageType,
    val regex: String,
    val isBuiltIn: Boolean = false
)

data class PlanWithDetails(
    val plan: InstallmentPlan,
    val card: CreditCard?,
    val installments: List<Installment>
) {
    val paidCount: Int
        get() = installments.count { it.status == InstallmentStatus.PAID }

    val totalCount: Int
        get() = installments.size.coerceAtLeast(plan.tenureMonths)

    val remainingCount: Int
        get() = (totalCount - paidCount).coerceAtLeast(0)

    val paidAmountCents: Long
        get() = installments.filter { it.status == InstallmentStatus.PAID }.sumOf { it.amount }

    val remainingAmountCents: Long
        get() = if (plan.status != PlanStatus.ACTIVE) {
            0L
        } else {
            installments.filter { it.status != InstallmentStatus.PAID }.sumOf { it.amount }
        }

    val totalCostCents: Long
        get() = if (plan.includeFeeInInstallments) {
            installments.sumOf { it.amount }
        } else {
            installments.sumOf { it.amount } + plan.processingFee
        }

    val progressFraction: Float
        get() = if (totalCount > 0) paidCount.toFloat() / totalCount.toFloat() else 0f

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)

    val nextUpcomingInstallment: Installment?
        get() = installments
            .filter { it.status == InstallmentStatus.UPCOMING || it.status == InstallmentStatus.MISSED || it.status == InstallmentStatus.MISMATCH }
            .minByOrNull { it.dueDate }

    val expectedEndDate: LocalDate
        get() = installments.maxOfOrNull { it.dueDate }
            ?: plan.frequency.expectedEndDate(plan.startDate, plan.tenureMonths)
}

data class CurrencyAmount(
    val currencyCode: String,
    val amountCents: Long
)

data class CardWithSummary(
    val card: CreditCard,
    val activePlans: List<PlanWithDetails>,
    val completedPlans: List<PlanWithDetails>,
    val monthlyCommitmentCents: Long,
    val lockedAmountCents: Long
) {
    val utilizationFraction: Float
        get() {
            val limit = card.creditLimit ?: return 0f
            if (limit <= 0L) return 0f
            return (lockedAmountCents.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
        }

    val utilizationPercent: Int
        get() = (utilizationFraction * 100f).toInt().coerceIn(0, 100)

    val availableLimitCents: Long
        get() = ((card.creditLimit ?: 0L) - lockedAmountCents).coerceAtLeast(0L)
}

data class CardBreakdownItem(
    val card: CreditCard,
    val monthlyAmountCents: Long,
    val sharePercent: Int,
    val activePlanCount: Int
)

data class MonthlyProjectionPoint(
    val month: YearMonth,
    val totalCents: Long,
    val byCardCents: Map<Long, Long>,
    val byCardPlanCounts: Map<Long, Int> = emptyMap()
)

data class CategorySpending(
    val category: PlanCategory,
    val totalCents: Long,
    val sharePercent: Int,
    val sampleItems: String
)

data class EarlySettlementPlanOption(
    val planWithDetails: PlanWithDetails,
    val remainingInstallments: Int,
    val remainingScheduledCents: Long,
    val estimatedPrincipalRemainingCents: Long,
    val estimatedSavingsCents: Long,
    val foreclosureFeeCents: Long,
    val netSettlementCents: Long
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val userName: String = "",
    val reminderDaysBefore: Int = 2,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val biometricLockEnabled: Boolean = false,
    val flagSecureEnabled: Boolean = false,
    val autoDetectionEnabled: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val defaultCurrency: String = "USD",
    val appAccentArgb: Int? = null,
    val monthlyBudgetCapCents: Long? = null,
    val autoBackupEnabled: Boolean = false,
    val autoBackupTreeUri: String? = null,
    val autoBackupFolderLabel: String? = null,
    val autoBackupLastRunEpochMs: Long? = null,
    val autoBackupLastStatus: String? = null
)
