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
import com.r2ops.tranche.domain.model.CardBreakdownItem
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.DetectedMessage
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.model.ReviewStatus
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

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.cardsFlow,
        repository.plansWithDetailsFlow,
        repository.detectedMessagesFlow,
        preferencesRepository.preferencesFlow
    ) { cards, plansWithDetails, messages, prefs ->
        val today = LocalDate.now()
        val activeCards = cards.filter { !it.archived }
        val activePlans = plansWithDetails.filter { it.plan.status == PlanStatus.ACTIVE }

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
        val monthlyTotal = activePlans.sumOf { it.plan.monthlyAmount }
        val next7Days = activePlans.flatMap { it.installments }
            .filter {
                it.status != InstallmentStatus.PAID &&
                    !it.dueDate.isBefore(today) &&
                    !it.dueDate.isAfter(today.plusDays(7))
            }
            .sumOf { it.amount }
        val endingSoonCount = activePlans.count { it.remainingCount in 1..2 }

        val plansByCard = activePlans.groupBy { it.plan.cardId }
        val breakdowns = activeCards.mapNotNull { card ->
            val cardPlans = plansByCard[card.id].orEmpty()
            val cardMonthly = cardPlans.sumOf { it.plan.monthlyAmount }
            if (cardMonthly <= 0L && cardPlans.isEmpty()) return@mapNotNull null
            val pct = if (monthlyTotal > 0L) {
                ((cardMonthly.toDouble() / monthlyTotal.toDouble()) * 100.0).toInt()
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

        val overallBudgetStatus = BudgetCapEvaluator.evaluateCap(
            currentCents = monthlyTotal,
            additionalCents = 0L,
            capCents = prefs.monthlyBudgetCapCents
        )
        val cardBudgetStatuses = activeCards.mapNotNull { card ->
            val cardMonthly = plansByCard[card.id].orEmpty().sumOf { it.plan.monthlyAmount }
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
            currencyCode = prefs.defaultCurrency,
            pendingMessages = pendingMsgs,
            heroPlan = heroItem?.planWithDetails,
            heroNextInstallment = heroItem?.installment,
            heroDaysUntilDue = heroItem?.daysUntilDue ?: 0L,
            monthlyCommitmentCents = monthlyTotal,
            next7DaysCents = next7Days,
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
