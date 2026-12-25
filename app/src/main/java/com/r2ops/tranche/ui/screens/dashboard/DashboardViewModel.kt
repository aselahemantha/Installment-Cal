package com.r2ops.tranche.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.r2ops.tranche.data.preferences.UserPreferencesRepository
import com.r2ops.tranche.data.repository.InstallmentRepository
import com.r2ops.tranche.domain.calculator.BudgetCapEvaluator
import com.r2ops.tranche.domain.calculator.BudgetCapSeverity
import com.r2ops.tranche.domain.calculator.BudgetCapStatus
import com.r2ops.tranche.domain.calculator.MultiCurrencyAggregator
import com.r2ops.tranche.domain.model.CardBreakdownItem
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.CurrencyAmount
import com.r2ops.tranche.domain.model.DetectedMessage
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.model.ReviewStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

data class UpcomingDeductionItem(
    val planWithDetails: PlanWithDetails,
    val installment: Installment,
    val daysUntilDue: Long,
    val isEndingSoon: Boolean
)

data class DashboardUiState(
    val greetingLabel: String = "Good morning",
    val userName: String = "",
    val currencyCode: String = "USD",
    val availableCurrencies: List<String> = emptyList(),
    val selectedCurrency: String? = null,
    val hasMultipleCurrencies: Boolean = false,
    val monthlyTotalsByCurrency: List<CurrencyAmount> = emptyList(),
    val next7DaysTotalsByCurrency: List<CurrencyAmount> = emptyList(),
    val monthlySecondarySummary: String? = null,
    val next7DaysSecondarySummary: String? = null,
    val pendingMessages: List<DetectedMessage> = emptyList(),
    val heroPlan: PlanWithDetails? = null,
    val heroNextInstallment: Installment? = null,
    val heroDaysUntilDue: Long = 0L,
    val monthlyCommitmentCents: Long = 0L,
    val next7DaysCents: Long = 0L,
    val endingSoonPlanCount: Int = 0,
    val activeCardCount: Int = 0,
    val cardBreakdowns: List<CardBreakdownItem> = emptyList(),
    val upcomingDeductions: List<UpcomingDeductionItem> = emptyList(),
    val overallBudgetStatus: BudgetCapStatus? = null,
    val cardBudgetStatuses: Map<Long, BudgetCapStatus> = emptyMap(),
    val overCapCards: List<Pair<CreditCard, BudgetCapStatus>> = emptyList(),
    val isLoading: Boolean = true
)

class DashboardViewModel(
    private val repository: InstallmentRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedCurrencyFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.cardsFlow,
        repository.plansWithDetailsFlow,
        repository.detectedMessagesFlow,
        preferencesRepository.preferencesFlow,
        selectedCurrencyFlow
    ) { cards, plansWithDetails, messages, prefs, selectedCurrencyRaw ->
        val today = LocalDate.now()
        val allActiveCards = cards.filter { !it.archived }
        val defaultCurrency = MultiCurrencyAggregator.normalizeCurrency(prefs.defaultCurrency, "USD")
        val availableCurrencies = MultiCurrencyAggregator.distinctCurrencies(allActiveCards, defaultCurrency)
        val hasMultipleCurrencies = availableCurrencies.size > 1
        val selectedCurrency = selectedCurrencyRaw?.takeIf { it in availableCurrencies }

        val activeCards = if (selectedCurrency != null) {
            allActiveCards.filter {
                MultiCurrencyAggregator.normalizeCurrency(it.currency, defaultCurrency) == selectedCurrency
            }
        } else {
            allActiveCards
        }
        val activeCardIds = activeCards.map { it.id }.toSet()

        val allActivePlans = plansWithDetails.filter { it.plan.status == PlanStatus.ACTIVE }
        val activePlans = if (selectedCurrency != null) {
            allActivePlans.filter { it.plan.cardId in activeCardIds }
        } else {
            allActivePlans
        }

        val pendingMsgs = messages.filter { it.reviewStatus == ReviewStatus.PENDING }

        val upcomingList = activePlans.mapNotNull { pwd ->
            val next = pwd.nextUpcomingInstallment ?: return@mapNotNull null
            val days = ChronoUnit.DAYS.between(today, next.dueDate)
            UpcomingDeductionItem(
                planWithDetails = pwd,
                installment = next,
                daysUntilDue = days,
                isEndingSoon = pwd.remainingCount <= 2
            )
        }.sortedBy { it.installment.dueDate }

        val heroItem = upcomingList.firstOrNull()

        val monthlyTotalsByCurrency = MultiCurrencyAggregator.groupByCurrency(
            entries = activePlans.map { it.card?.currency to it.plan.monthlyEquivalentCents },
            defaultCurrency = selectedCurrency ?: defaultCurrency
        )
        val next7DaysTotalsByCurrency = MultiCurrencyAggregator.groupByCurrency(
            entries = activePlans.flatMap { pwd ->
                val cur = pwd.card?.currency
                pwd.installments
                    .filter {
                        it.status != InstallmentStatus.PAID &&
                            !it.dueDate.isBefore(today) &&
                            !it.dueDate.isAfter(today.plusDays(7))
                    }
                    .map { cur to it.amount }
            },
            defaultCurrency = selectedCurrency ?: defaultCurrency
        )

        val displayCurrency = selectedCurrency ?: MultiCurrencyAggregator.primaryAmount(
            monthlyTotalsByCurrency,
            defaultCurrency
        ).currencyCode
        val primaryMonthly = MultiCurrencyAggregator.primaryAmount(monthlyTotalsByCurrency, displayCurrency)
        val primary7Days = MultiCurrencyAggregator.primaryAmount(next7DaysTotalsByCurrency, displayCurrency)
        val monthlySecondary = MultiCurrencyAggregator.formatSecondarySummary(
            MultiCurrencyAggregator.secondaryAmounts(monthlyTotalsByCurrency, displayCurrency)
        )
        val next7DaysSecondary = MultiCurrencyAggregator.formatSecondarySummary(
            MultiCurrencyAggregator.secondaryAmounts(next7DaysTotalsByCurrency, displayCurrency)
        )

        val endingSoonCount = activePlans.count { it.remainingCount in 1..2 }

        val plansByCard = activePlans.groupBy { it.plan.cardId }
        val currencyTotalsMap = monthlyTotalsByCurrency.associate { it.currencyCode to it.amountCents }
        val breakdowns = activeCards.mapNotNull { card ->
            val cardPlans = plansByCard[card.id].orEmpty()
            val cardMonthly = cardPlans.sumOf { it.plan.monthlyEquivalentCents }
            if (cardMonthly <= 0L && cardPlans.isEmpty()) return@mapNotNull null
            val cardCurrency = MultiCurrencyAggregator.normalizeCurrency(card.currency, defaultCurrency)
            val currencyTotal = currencyTotalsMap[cardCurrency] ?: 0L
            val pct = if (currencyTotal > 0L) {
                ((cardMonthly.toDouble() / currencyTotal.toDouble()) * 100.0).toInt()
            } else 0
            CardBreakdownItem(
                card = card,
                monthlyAmountCents = cardMonthly,
                sharePercent = pct,
                activePlanCount = cardPlans.size
            )
        }.sortedByDescending { it.monthlyAmountCents }

        val hour = LocalTime.now().hour
        val greeting = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }

        // Scope overall safe-spend cap evaluation strictly to defaultCurrency plans
        val defaultCurrencyMonthlyTotal = allActivePlans
            .filter { MultiCurrencyAggregator.normalizeCurrency(it.card?.currency, defaultCurrency) == defaultCurrency }
            .sumOf { it.plan.monthlyEquivalentCents }
        val overallBudgetStatus = BudgetCapEvaluator.evaluateCap(
            currentCents = defaultCurrencyMonthlyTotal,
            additionalCents = 0L,
            capCents = prefs.monthlyBudgetCapCents
        )
        val cardBudgetStatuses = activeCards.mapNotNull { card ->
            val cardMonthly = plansByCard[card.id].orEmpty().sumOf { it.plan.monthlyEquivalentCents }
            val status = BudgetCapEvaluator.evaluateCap(
                currentCents = cardMonthly,
                additionalCents = 0L,
                capCents = card.monthlyBudgetCap,
                label = card.nickname
            ) ?: return@mapNotNull null
            card.id to status
        }.toMap()
        val overCapCards = activeCards.mapNotNull { card ->
            val status = cardBudgetStatuses[card.id] ?: return@mapNotNull null
            if (status.severity == BudgetCapSeverity.NONE) null else (card to status)
        }

        DashboardUiState(
            greetingLabel = greeting,
            userName = prefs.userName,
            currencyCode = displayCurrency,
            availableCurrencies = availableCurrencies,
            selectedCurrency = selectedCurrency,
            hasMultipleCurrencies = hasMultipleCurrencies,
            monthlyTotalsByCurrency = monthlyTotalsByCurrency,
            next7DaysTotalsByCurrency = next7DaysTotalsByCurrency,
            monthlySecondarySummary = monthlySecondary,
            next7DaysSecondarySummary = next7DaysSecondary,
            pendingMessages = pendingMsgs,
            heroPlan = heroItem?.planWithDetails,
            heroNextInstallment = heroItem?.installment,
            heroDaysUntilDue = heroItem?.daysUntilDue ?: 0L,
            monthlyCommitmentCents = primaryMonthly.amountCents,
            next7DaysCents = primary7Days.amountCents,
            endingSoonPlanCount = endingSoonCount,
            activeCardCount = activeCards.size,
            cardBreakdowns = breakdowns,
            upcomingDeductions = upcomingList,
            overallBudgetStatus = overallBudgetStatus,
            cardBudgetStatuses = cardBudgetStatuses,
            overCapCards = overCapCards,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    fun selectCurrency(currency: String?) {
        selectedCurrencyFlow.value = currency
    }

    fun dismissPendingAlerts() {
        viewModelScope.launch {
            repository.dismissAllPendingMessages()
        }
    }

    companion object {
        fun factory(
            repository: InstallmentRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DashboardViewModel(repository, preferencesRepository)
            }
        }
    }
}
