package com.r2ops.tranche.ui.screens.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.r2ops.tranche.data.preferences.UserPreferencesRepository
import com.r2ops.tranche.data.repository.InstallmentRepository
import com.r2ops.tranche.domain.calculator.AmortizationCalculator
import com.r2ops.tranche.domain.calculator.MultiCurrencyAggregator
import com.r2ops.tranche.domain.calculator.PayoffOptimizationComparison
import com.r2ops.tranche.domain.calculator.PayoffOptimizer
import com.r2ops.tranche.domain.calculator.PayoffStrategy
import com.r2ops.tranche.domain.model.CardBreakdownItem
import com.r2ops.tranche.domain.model.CategorySpending
import com.r2ops.tranche.domain.model.EarlySettlementPlanOption
import com.r2ops.tranche.domain.model.MonthlyProjectionPoint
import com.r2ops.tranche.domain.model.PlanCategory
import com.r2ops.tranche.domain.model.PlanStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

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
    val currencyCode: String = "USD",
    val availableCurrencies: List<String> = emptyList(),
    val extraCashText: String = "",
    val foreclosureFeePctText: String = "0",
    val selectedPayoffStrategy: PayoffStrategy = PayoffStrategy.SNOWBALL_CASHFLOW,
    val payoffOptimization: PayoffOptimizationComparison? = null,
    val isLoading: Boolean = true
)

private data class PayoffInputState(
    val extraCashText: String = "",
    val foreclosureFeePctText: String = "0",
    val selectedStrategy: PayoffStrategy = PayoffStrategy.SNOWBALL_CASHFLOW
)

class InsightsViewModel(
    private val repository: InstallmentRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val categoryRangeFlow = MutableStateFlow(CategoryRangeMode.YTD)
    private val selectedCurrencyFlow = MutableStateFlow<String?>(null)
    private val payoffInputFlow = MutableStateFlow(PayoffInputState())

    val uiState: StateFlow<InsightsUiState> = combine(
        repository.cardsFlow,
        repository.plansWithDetailsFlow,
        categoryRangeFlow,
        preferencesRepository.preferencesFlow,
        combine(selectedCurrencyFlow, payoffInputFlow) { currency, payoff -> currency to payoff }
    ) { cards, plansWithDetails, rangeMode, prefs, (selectedCurrencyRaw, payoffInput) ->
        val allActiveCards = cards.filter { !it.archived }
        val defaultCurrency = MultiCurrencyAggregator.normalizeCurrency(prefs.defaultCurrency, "USD")
        val availableCurrencies = MultiCurrencyAggregator.distinctCurrencies(allActiveCards, defaultCurrency)
        val activeCurrency = selectedCurrencyRaw?.takeIf { it in availableCurrencies }
            ?: defaultCurrency.takeIf { it in availableCurrencies }
            ?: availableCurrencies.firstOrNull()
            ?: defaultCurrency

        // Scope strictly to activeCurrency so all totals, charts, and optimizer numbers are exact
        val activeCards = allActiveCards.filter {
            MultiCurrencyAggregator.normalizeCurrency(it.currency, defaultCurrency) == activeCurrency
        }
        val activeCardIds = activeCards.map { it.id }.toSet()
        val scopedPlansWithDetails = plansWithDetails.filter { pwd ->
            val cardCurrency = pwd.card?.currency
            if (cardCurrency != null) {
                MultiCurrencyAggregator.normalizeCurrency(cardCurrency, defaultCurrency) == activeCurrency
            } else {
                pwd.plan.cardId in activeCardIds || availableCurrencies.size <= 1
            }
        }
        val activePlans = scopedPlansWithDetails.filter { it.plan.status == PlanStatus.ACTIVE }
        val rawPlans = scopedPlansWithDetails.map { it.plan }
        val allInstallments = scopedPlansWithDetails.flatMap { it.installments }

        val nowMonth = YearMonth.now()
        val projection = AmortizationCalculator.buildMonthlyProjection(
            plans = rawPlans,
            installments = allInstallments,
            cards = activeCards,
            startMonth = nowMonth,
            months = 12
        )

        val currentMonthly = activePlans.sumOf { it.plan.monthlyEquivalentCents }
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

        val extraCashCents = ((payoffInput.extraCashText.toDoubleOrNull() ?: 0.0) * 100.0)
            .roundToLong()
            .coerceAtLeast(0L)
        val foreclosureFeePct = (payoffInput.foreclosureFeePctText.toDoubleOrNull() ?: 0.0)
            .coerceIn(0.0, 25.0)
        val payoffOptimization = if (extraCashCents > 0L && activePlans.isNotEmpty()) {
            PayoffOptimizer.optimize(
                activePlans = activePlans,
                extraCashCents = extraCashCents,
                foreclosureFeePct = foreclosureFeePct
            )
        } else {
            null
        }

        val plansByCard = activePlans.groupBy { it.plan.cardId }
        val breakdowns = activeCards.map { card ->
            val cardPlans = plansByCard[card.id].orEmpty()
            val cardMonthly = cardPlans.sumOf { it.plan.monthlyEquivalentCents }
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
            CategoryRangeMode.YTD -> scopedPlansWithDetails.filter {
                it.plan.startDate.year == currentYear || it.plan.status == PlanStatus.ACTIVE
            }
            CategoryRangeMode.ALL_TIME -> scopedPlansWithDetails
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
            currencyCode = activeCurrency,
            availableCurrencies = availableCurrencies,
            extraCashText = payoffInput.extraCashText,
            foreclosureFeePctText = payoffInput.foreclosureFeePctText,
            selectedPayoffStrategy = payoffInput.selectedStrategy,
            payoffOptimization = payoffOptimization,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = InsightsUiState()
    )

    fun setCategoryRangeMode(mode: CategoryRangeMode) {
        categoryRangeFlow.value = mode
    }

    fun selectCurrency(currency: String) {
        selectedCurrencyFlow.value = currency
    }

    fun updateExtraCash(text: String) {
        payoffInputFlow.value = payoffInputFlow.value.copy(extraCashText = text)
    }

    fun updateForeclosureFeePct(text: String) {
        payoffInputFlow.value = payoffInputFlow.value.copy(foreclosureFeePctText = text)
    }

    fun selectPayoffStrategy(strategy: PayoffStrategy) {
        payoffInputFlow.value = payoffInputFlow.value.copy(selectedStrategy = strategy)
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
