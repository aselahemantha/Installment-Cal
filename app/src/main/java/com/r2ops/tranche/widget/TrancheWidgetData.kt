package com.r2ops.tranche.widget

import com.r2ops.tranche.domain.model.AppThemeMode
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.util.Formatters
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Snapshot of an upcoming or overdue installment deduction for the home screen widget.
 */
data class NextDeductionSnapshot(
    val planId: Long,
    val planTitle: String,
    val cardNickname: String,
    val cardLast4: String,
    val cardColorArgb: Int? = null,
    val amountCents: Long,
    val currencyCode: String,
    val dueDate: LocalDate,
    val daysUntilDue: Long,
    val installmentNumber: Int,
    val totalInstallments: Int
)

/**
 * Aggregated widget state derived from active installment plans and user preferences.
 */
data class TrancheWidgetData(
    val nextDeduction: NextDeductionSnapshot?,
    val upcomingDeductions: List<NextDeductionSnapshot> = listOfNotNull(nextDeduction),
    val thisMonthTotalCents: Long,
    val thisMonthPaidCents: Long = 0L,
    val thisMonthRemainingCents: Long,
    val thisMonthPaidFraction: Float = 0f,
    val thisMonthPlanCount: Int,
    val activePlanCount: Int,
    val currencyCode: String,
    val additionalCurrencyCount: Int = 0,
    val appAccentArgb: Int?,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val monthShortLabel: String = "",
    val monthFullLabel: String = ""
)

/**
 * Pure-Kotlin computation for [TrancheWidgetData] so widget logic is deterministic and unit-testable.
 */
object TrancheWidgetCalculator {

    private const val MAX_UPCOMING_ITEMS = 3

    fun compute(
        plans: List<PlanWithDetails>,
        defaultCurrency: String,
        appAccentArgb: Int?,
        themeMode: AppThemeMode = AppThemeMode.SYSTEM,
        today: LocalDate = LocalDate.now()
    ): TrancheWidgetData {
        val activePlans = plans.filter { it.plan.status == PlanStatus.ACTIVE }
        val currentMonth = YearMonth.from(today)

        val upcomingDeductions = activePlans
            .mapNotNull { detail ->
                val nextInst = detail.nextUpcomingInstallment ?: return@mapNotNull null
                NextDeductionSnapshot(
                    planId = detail.plan.id,
                    planTitle = detail.plan.title,
                    cardNickname = detail.card?.nickname?.ifBlank { detail.card.bank }.orEmpty(),
                    cardLast4 = detail.card?.last4.orEmpty(),
                    cardColorArgb = detail.card?.colorArgb,
                    amountCents = nextInst.amount,
                    currencyCode = detail.card?.currency?.ifBlank { null } ?: defaultCurrency,
                    dueDate = nextInst.dueDate,
                    daysUntilDue = ChronoUnit.DAYS.between(today, nextInst.dueDate),
                    installmentNumber = nextInst.number,
                    totalInstallments = detail.totalCount
                )
            }
            .sortedWith(compareBy<NextDeductionSnapshot>({ it.dueDate }, { it.planId }))
            .take(MAX_UPCOMING_ITEMS)

        val nextDeduction = upcomingDeductions.firstOrNull()

        val thisMonthEntries = activePlans.flatMap { detail ->
            detail.installments
                .filter { YearMonth.from(it.dueDate) == currentMonth }
                .map { inst -> detail to inst }
        }

        val summaryCurrency = nextDeduction?.currencyCode
            ?: activePlans.firstNotNullOfOrNull { it.card?.currency?.ifBlank { null } }
            ?: defaultCurrency

        val distinctActiveCurrencies = activePlans
            .map { it.card?.currency?.trim()?.uppercase()?.ifBlank { null } ?: defaultCurrency.uppercase() }
            .distinct()
        val normalizedSummaryCurrency = summaryCurrency.trim().uppercase()
        val additionalCurrencyCount = (distinctActiveCurrencies.count { it != normalizedSummaryCurrency })

        val summaryCurrencyMonthEntries = thisMonthEntries.filter { (detail, _) ->
            val cur = detail.card?.currency?.trim()?.uppercase()?.ifBlank { null } ?: defaultCurrency.uppercase()
            cur == normalizedSummaryCurrency
        }

        val thisMonthTotalCents = summaryCurrencyMonthEntries.sumOf { (_, inst) -> inst.amount }
        val unpaidThisMonth = summaryCurrencyMonthEntries.filter { (_, inst) -> inst.status != InstallmentStatus.PAID }
        val thisMonthRemainingCents = unpaidThisMonth.sumOf { (_, inst) -> inst.amount }
        val thisMonthPaidCents = (thisMonthTotalCents - thisMonthRemainingCents).coerceAtLeast(0L)
        val thisMonthPaidFraction = if (thisMonthTotalCents > 0L) {
            (thisMonthPaidCents.toFloat() / thisMonthTotalCents.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        val thisMonthPlanCount = unpaidThisMonth
            .map { (detail, _) -> detail.plan.id }
            .distinct()
            .count()

        val locale = Locale.getDefault()
        val monthShortLabel = currentMonth.month
            .getDisplayName(TextStyle.SHORT, locale)
            .uppercase(locale)
        val monthFullLabel = Formatters.formatMonthYear(currentMonth)

        return TrancheWidgetData(
            nextDeduction = nextDeduction,
            upcomingDeductions = upcomingDeductions,
            thisMonthTotalCents = thisMonthTotalCents,
            thisMonthPaidCents = thisMonthPaidCents,
            thisMonthRemainingCents = thisMonthRemainingCents,
            thisMonthPaidFraction = thisMonthPaidFraction,
            thisMonthPlanCount = thisMonthPlanCount,
            activePlanCount = activePlans.size,
            currencyCode = summaryCurrency,
            additionalCurrencyCount = additionalCurrencyCount,
            appAccentArgb = appAccentArgb,
            themeMode = themeMode,
            monthShortLabel = monthShortLabel,
            monthFullLabel = monthFullLabel
        )
    }
}
