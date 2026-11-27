package com.nebulatech.installmentpulse.ui.screens.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nebulatech.installmentpulse.data.preferences.UserPreferencesRepository
import com.nebulatech.installmentpulse.data.repository.InstallmentRepository
import com.nebulatech.installmentpulse.domain.calculator.AmortizationCalculator
import com.nebulatech.installmentpulse.domain.model.CardBreakdownItem
import com.nebulatech.installmentpulse.domain.model.CategorySpending
import com.nebulatech.installmentpulse.domain.model.EarlySettlementPlanOption
import com.nebulatech.installmentpulse.domain.model.MonthlyProjectionPoint
import com.nebulatech.installmentpulse.domain.model.PlanCategory
import com.nebulatech.installmentpulse.domain.model.PlanStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class CategoryRangeMode { YTD, ALL_TIME }

data class InsightsUiState(
    val monthlyDueCents: Long = 0L,
    val nextMonthDeltaCents: Long = 0L,
    val totalInterestAndFeesCents: Long = 0L,
    val activeCardCount: Int = 0,
    val activePlanCount: Int = 0,
    val freedomMonth: YearMonth? = null,
    val monthsUntilFreedom: Int = 0,
    val projectionPoints: List<MonthlyProjectionPoint> = emptyList(),
    val cardBreakdowns: List<CardBreakdownItem> = emptyList(),
    val categoryRangeMode: CategoryRangeMode = CategoryRangeMode.YTD,
    val categorySpending: List<CategorySpending> = emptyList(),
    val settlementOptions: List<EarlySettlementPlanOption> = emptyList(),
    val estimatedWaiverPotentialCents: Long = 0L,
    val currencyCode: String = "USD"
)

class InsightsViewModel(
    private val repository: InstallmentRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val categoryRangeFlow = MutableStateFlow(CategoryRangeMode.YTD)

    val uiState: StateFlow<InsightsUiState> = combine(
        repository.cardsFlow,
        repository.plansWithDetailsFlow,
        categoryRangeFlow,
        preferencesRepository.preferencesFlow
    ) { cards, plansWithDetails, rangeMode, prefs ->
        val activeCards = cards.filter { !it.archived }
        val activePlans = plansWithDetails.filter { it.plan.status == PlanStatus.ACTIVE }
        val rawPlans = plansWithDetails.map { it.plan }
        val allInstallments = plansWithDetails.flatMap { it.installments }

        val nowMonth = YearMonth.now()
        val projection = AmortizationCalculator.buildMonthlyProjection(
            plans = rawPlans,
            installments = allInstallments,
            cards = activeCards,
            startMonth = nowMonth,
            months = 12
        )

        val currentMonthly = activePlans.sumOf { it.plan.monthlyAmount }
        val nextMonthTotal = projection.getOrNull(1)?.totalCents ?: currentMonthly
        val delta = nextMonthTotal - currentMonthly

        val freedomMonth = AmortizationCalculator.computeFreedomDate(rawPlans, allInstallments)
        val monthsLeft = if (freedomMonth != null) {
            ChronoUnit.MONTHS.between(nowMonth, freedomMonth).toInt().coerceAtLeast(1)
        } else 0

        val settlementOptions = activePlans.map { pwd ->
            AmortizationCalculator.calculateEarlySettlement(pwd.plan, pwd.installments)
                .copy(planWithDetails = pwd)
        }
        val totalInterestAndFees = activePlans.sumOf {
            (it.totalCostCents - it.plan.principal).coerceAtLeast(0L)
        }
        val waiverPotential = settlementOptions.sumOf { it.estimatedSavingsCents }
            .takeIf { it > 0L } ?: totalInterestAndFees

        val plansByCard = activePlans.groupBy { it.plan.cardId }
        val breakdowns = activeCards.map { card ->
            val cardPlans = plansByCard[card.id].orEmpty()
            val cardMonthly = cardPlans.sumOf { it.plan.monthlyAmount }
            val share = if (currentMonthly > 0L) {
                ((cardMonthly.toDouble() / currentMonthly.toDouble()) * 100.0).toInt()
            } else 0
            CardBreakdownItem(
                card = card,
                monthlyAmountCents = cardMonthly,
                sharePercent = share,
                activePlanCount = cardPlans.size
            )
        }.sortedByDescending { it.monthlyAmountCents }

        // Category Breakdown
        val currentYear = LocalDate.now().year
        val scopedPlans = when (rangeMode) {
            CategoryRangeMode.YTD -> plansWithDetails.filter {
                it.plan.startDate.year == currentYear || it.plan.status == PlanStatus.ACTIVE
            }
            CategoryRangeMode.ALL_TIME -> plansWithDetails
        }
        val totalScopedPrincipal = scopedPlans.sumOf { it.plan.principal }.coerceAtLeast(1L)
        val categories = scopedPlans
            .groupBy { PlanCategory.fromString(it.plan.category) }
            .map { (cat, list) ->
                val sum = list.sumOf { it.plan.principal }
                val pct = ((sum.toDouble() / totalScopedPrincipal.toDouble()) * 100.0).toInt()
                val itemsText = list.take(3).joinToString(", ") { it.plan.title.substringBefore(" ") }
                CategorySpending(
                    category = cat,
                    totalCents = sum,
                    sharePercent = pct,
                    sampleItems = itemsText
                )
            }
            .sortedByDescending { it.totalCents }

        InsightsUiState(
            monthlyDueCents = currentMonthly,
            nextMonthDeltaCents = delta,
            totalInterestAndFeesCents = totalInterestAndFees,
            activeCardCount = activeCards.size,
            activePlanCount = activePlans.size,
            freedomMonth = freedomMonth,
            monthsUntilFreedom = monthsLeft,
            projectionPoints = projection,
            cardBreakdowns = breakdowns,
            categoryRangeMode = rangeMode,
            categorySpending = categories,
            settlementOptions = settlementOptions,
            estimatedWaiverPotentialCents = waiverPotential,
            currencyCode = prefs.defaultCurrency
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = InsightsUiState()
    )

    fun setCategoryRangeMode(mode: CategoryRangeMode) {
        categoryRangeFlow.value = mode
    }

    fun executeForeclosure(selectedOptions: List<EarlySettlementPlanOption>, onDone: () -> Unit) {
        viewModelScope.launch {
            selectedOptions.forEach { opt ->
                repository.foreclosePlan(
                    planId = opt.planWithDetails.plan.id,
                    settlementAmountCents = opt.netSettlementCents
                )
            }
            onDone()
        }
    }

    companion object {
        fun factory(
            repository: InstallmentRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                InsightsViewModel(repository, preferencesRepository)
            }
        }
    }
}
