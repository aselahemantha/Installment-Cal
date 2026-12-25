package com.r2ops.tranche.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.r2ops.tranche.data.preferences.UserPreferencesRepository
import com.r2ops.tranche.data.repository.InstallmentRepository
import com.r2ops.tranche.domain.calculator.MultiCurrencyAggregator
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.CurrencyAmount
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

data class ScheduledDeductionItem(
    val planWithDetails: PlanWithDetails,
    val installment: Installment
)

data class CalendarWeekDay(
    val date: LocalDate,
    val hasDeduction: Boolean,
    val totalCents: Long,
    val isSelected: Boolean
)

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedCardId: Long? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val cards: List<CreditCard> = emptyList(),
    val monthlyCommitmentCents: Long = 0L,
    val activePlanCountInMonth: Int = 0,
    val settledInMonthCents: Long = 0L,
    val remainingInMonthCents: Long = 0L,
    val weekDays: List<CalendarWeekDay> = emptyList(),
    val selectedDayDeductions: List<ScheduledDeductionItem> = emptyList(),
    val immediateHighlights: List<ScheduledDeductionItem> = emptyList(),
    val monthDeductions: List<ScheduledDeductionItem> = emptyList(),
    val optimizationTip: String? = null,
    val currencyCode: String = "USD",
    val monthlyTotalsByCurrency: List<CurrencyAmount> = emptyList(),
    val monthlySecondarySummary: String? = null,
    val isLoading: Boolean = true
)

class CalendarViewModel(
    private val repository: InstallmentRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow(YearMonth.now())
    private val selectedCardIdFlow = MutableStateFlow<Long?>(null)
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<CalendarUiState> = combine(
        repository.cardsFlow,
        repository.plansWithDetailsFlow,
        selectedMonthFlow,
        selectedCardIdFlow,
        selectedDateFlow,
        preferencesRepository.preferencesFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val cards = values[0] as List<CreditCard>
        @Suppress("UNCHECKED_CAST")
        val allPlans = values[1] as List<PlanWithDetails>
        val month = values[2] as YearMonth
        val selectedCardId = values[3] as Long?
        val selectedDate = values[4] as LocalDate
        val prefs = values[5] as com.r2ops.tranche.domain.model.UserPreferences

        val activeCards = cards.filter { !it.archived }
        val filteredPlans = allPlans.filter { pwd ->
            selectedCardId == null || pwd.plan.cardId == selectedCardId
        }

        val allScheduled = filteredPlans.flatMap { pwd ->
            pwd.installments.map { inst -> ScheduledDeductionItem(pwd, inst) }
        }

        val monthItems = allScheduled
            .filter { YearMonth.from(it.installment.dueDate) == month }
            .sortedBy { it.installment.dueDate }

        val selectedCard = activeCards.firstOrNull { it.id == selectedCardId }
        val defaultCurrency = MultiCurrencyAggregator.normalizeCurrency(prefs.defaultCurrency, "USD")

        val monthlyTotalsByCurrency = MultiCurrencyAggregator.groupByCurrency(
            entries = monthItems.map { it.planWithDetails.card?.currency to it.installment.amount },
            defaultCurrency = selectedCard?.currency ?: defaultCurrency
        )
        val displayCurrency = selectedCard?.currency?.let {
            MultiCurrencyAggregator.normalizeCurrency(it, defaultCurrency)
        } ?: MultiCurrencyAggregator.primaryAmount(monthlyTotalsByCurrency, defaultCurrency).currencyCode

        val settledTotalsByCurrency = MultiCurrencyAggregator.groupByCurrency(
            entries = monthItems
                .filter { it.installment.status == InstallmentStatus.PAID }
                .map { it.planWithDetails.card?.currency to it.installment.amount },
            defaultCurrency = displayCurrency
        )

        val monthlyTotal = monthlyTotalsByCurrency
            .firstOrNull { it.currencyCode == displayCurrency }?.amountCents ?: 0L
        val settledTotal = settledTotalsByCurrency
            .firstOrNull { it.currencyCode == displayCurrency }?.amountCents ?: 0L
        val remainingTotal = (monthlyTotal - settledTotal).coerceAtLeast(0L)
        val monthlySecondary = MultiCurrencyAggregator.formatSecondarySummary(
            MultiCurrencyAggregator.secondaryAmounts(monthlyTotalsByCurrency, displayCurrency)
        )
        val activePlanCount = monthItems.map { it.planWithDetails.plan.id }.distinct().size

        // Weekly window anchored around selectedDate (Monday..Sunday)
        val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekDays = (0L..6L).map { offset ->
            val d = weekStart.plusDays(offset)
            val dayItems = allScheduled.filter { it.installment.dueDate == d }
            CalendarWeekDay(
                date = d,
                hasDeduction = dayItems.isNotEmpty(),
                totalCents = dayItems.sumOf { it.installment.amount },
                isSelected = d == selectedDate
            )
        }

        val selectedDayItems = allScheduled.filter { it.installment.dueDate == selectedDate }
        val today = LocalDate.now()
        val highlights = allScheduled
            .filter {
                it.installment.status != InstallmentStatus.PAID &&
                    !it.installment.dueDate.isBefore(today) &&
                    !it.installment.dueDate.isAfter(today.plusDays(7))
            }
            .sortedBy { it.installment.dueDate }
            .take(3)

        val heaviest = monthItems
            .filter { it.installment.status != InstallmentStatus.PAID }
            .maxByOrNull { it.installment.amount }
        val tip = heaviest?.let {
            val amountStr = com.r2ops.tranche.domain.util.Formatters.formatMoney(
                it.installment.amount,
                it.planWithDetails.card?.currency ?: prefs.defaultCurrency,
                showCents = false
            )
            "Your largest upcoming charge this cycle is ${it.planWithDetails.plan.title} ($amountStr on ${com.r2ops.tranche.domain.util.Formatters.formatShortDate(it.installment.dueDate)})."
        }

        CalendarUiState(
            currentMonth = month,
            selectedCardId = selectedCardId,
            selectedDate = selectedDate,
            cards = activeCards,
            monthlyCommitmentCents = monthlyTotal,
            activePlanCountInMonth = activePlanCount,
            settledInMonthCents = settledTotal,
            remainingInMonthCents = remainingTotal,
            weekDays = weekDays,
            selectedDayDeductions = selectedDayItems,
            immediateHighlights = highlights,
            monthDeductions = monthItems,
            optimizationTip = tip,
            currencyCode = displayCurrency,
            monthlyTotalsByCurrency = monthlyTotalsByCurrency,
            monthlySecondarySummary = monthlySecondary,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalendarUiState()
    )

    fun previousMonth() {
        selectedMonthFlow.update {
            val prev = it.minusMonths(1)
            selectedDateFlow.value = prev.atDay(1)
            prev
        }
    }

    fun nextMonth() {
        selectedMonthFlow.update {
            val next = it.plusMonths(1)
            selectedDateFlow.value = next.atDay(1)
            next
        }
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        selectedDateFlow.value = today
        selectedMonthFlow.value = YearMonth.from(today)
    }

    fun selectCard(cardId: Long?) {
        selectedCardIdFlow.value = cardId
    }

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
        selectedMonthFlow.value = YearMonth.from(date)
    }

    suspend fun generateCsvExport(): String = repository.exportPlansCsv()

    companion object {
        fun factory(
            repository: InstallmentRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CalendarViewModel(repository, preferencesRepository)
            }
        }
    }
}
