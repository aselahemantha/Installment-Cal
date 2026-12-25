package com.r2ops.tranche.ui.screens.simulator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.r2ops.tranche.data.preferences.UserPreferencesRepository
import com.r2ops.tranche.data.repository.InstallmentRepository
import com.r2ops.tranche.domain.calculator.AffordabilitySimulationInput
import com.r2ops.tranche.domain.calculator.AffordabilitySimulationResult
import com.r2ops.tranche.domain.calculator.AffordabilitySimulator
import com.r2ops.tranche.domain.calculator.CardRecommendation
import com.r2ops.tranche.domain.calculator.TenureComparisonOption
import com.r2ops.tranche.domain.model.CardWithSummary
import com.r2ops.tranche.domain.model.InterestType
import com.r2ops.tranche.domain.model.PaymentFrequency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlin.math.roundToLong

private data class SimulatorInputState(
    val priceText: String = "",
    val tenureMonths: Int = 12,
    val aprText: String = "0.0",
    val feeText: String = "0.00",
    val includeFeeInInstallments: Boolean = false,
    val interestType: InterestType = InterestType.REDUCING_BALANCE,
    val frequency: PaymentFrequency = PaymentFrequency.MONTHLY,
    val selectedCardId: Long? = null
)

data class AffordabilitySimulatorUiState(
    val activeCards: List<CardWithSummary> = emptyList(),
    val selectedCardId: Long? = null,
    val priceText: String = "",
    val tenureMonths: Int = 12,
    val aprText: String = "0.0",
    val feeText: String = "0.00",
    val includeFeeInInstallments: Boolean = false,
    val interestType: InterestType = InterestType.REDUCING_BALANCE,
    val frequency: PaymentFrequency = PaymentFrequency.MONTHLY,
    val purchasePriceCents: Long = 0L,
    val processingFeeCents: Long = 0L,
    val defaultCurrency: String = "USD",
    val result: AffordabilitySimulationResult? = null,
    val tenureComparisons: List<TenureComparisonOption> = emptyList(),
    val cardRecommendations: List<CardRecommendation> = emptyList(),
    val hasModifiedInputs: Boolean = false,
    val isLoading: Boolean = true
)

class AffordabilitySimulatorViewModel(
    repository: InstallmentRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val inputFlow = MutableStateFlow(SimulatorInputState())

    val uiState: StateFlow<AffordabilitySimulatorUiState> = combine(
        repository.cardsWithSummaryFlow,
        repository.plansWithDetailsFlow,
        preferencesRepository.preferencesFlow,
        inputFlow
    ) { cardSummaries, plansWithDetails, prefs, input ->
        val activeCards = cardSummaries.filter { !it.card.archived }
        val resolvedCardId = input.selectedCardId
            ?.takeIf { id -> activeCards.any { it.card.id == id } }
            ?: activeCards.firstOrNull()?.card?.id

        val priceCents = ((input.priceText.toDoubleOrNull() ?: 0.0) * 100.0)
            .roundToLong()
            .coerceAtLeast(0L)
        val aprPct = input.aprText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val feeCents = ((input.feeText.toDoubleOrNull() ?: 0.0) * 100.0)
            .roundToLong()
            .coerceAtLeast(0L)

        val simulationInput = AffordabilitySimulationInput(
            purchasePriceCents = priceCents,
            tenureMonths = input.tenureMonths,
            annualInterestRatePct = aprPct,
            processingFeeCents = feeCents,
            includeFeeInInstallments = input.includeFeeInInstallments,
            interestType = input.interestType,
            frequency = input.frequency,
            selectedCardId = resolvedCardId
        )

        val simulationResult = AffordabilitySimulator.simulate(
            input = simulationInput,
            existingCards = activeCards,
            existingPlans = plansWithDetails,
            defaultCurrency = prefs.defaultCurrency,
            overallMonthlyBudgetCapCents = prefs.monthlyBudgetCapCents
        )

        val tenureComparisons = if (simulationResult != null) {
            AffordabilitySimulator.compareTenures(
                input = simulationInput,
                existingCards = activeCards,
                existingPlans = plansWithDetails,
                defaultCurrency = prefs.defaultCurrency,
                overallMonthlyBudgetCapCents = prefs.monthlyBudgetCapCents
            )
        } else {
            emptyList()
        }

        val cardRecommendations = if (simulationResult != null && activeCards.size >= 2) {
            AffordabilitySimulator.rankCards(
                input = simulationInput,
                existingCards = activeCards,
                existingPlans = plansWithDetails,
                defaultCurrency = prefs.defaultCurrency,
                overallMonthlyBudgetCapCents = prefs.monthlyBudgetCapCents
            )
        } else {
            emptyList()
        }

        val displayCurrency = activeCards.firstOrNull { it.card.id == resolvedCardId }
            ?.card?.currency?.ifBlank { null }
            ?: prefs.defaultCurrency

        val hasModified = input.priceText.isNotBlank() ||
            input.aprText != "0.0" ||
            input.feeText != "0.00" ||
            input.includeFeeInInstallments ||
            input.interestType != InterestType.REDUCING_BALANCE ||
            input.frequency != PaymentFrequency.MONTHLY ||
            input.tenureMonths != 12

        AffordabilitySimulatorUiState(
            activeCards = activeCards,
            selectedCardId = resolvedCardId,
            priceText = input.priceText,
            tenureMonths = input.tenureMonths,
            aprText = input.aprText,
            feeText = input.feeText,
            includeFeeInInstallments = input.includeFeeInInstallments,
            interestType = input.interestType,
            frequency = input.frequency,
            purchasePriceCents = priceCents,
            processingFeeCents = feeCents,
            defaultCurrency = displayCurrency,
            result = simulationResult,
            tenureComparisons = tenureComparisons,
            cardRecommendations = cardRecommendations,
            hasModifiedInputs = hasModified,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AffordabilitySimulatorUiState()
    )

    fun updatePrice(value: String) {
        inputFlow.update { it.copy(priceText = value) }
    }

    fun selectTenure(months: Int) {
        inputFlow.update { it.copy(tenureMonths = months.coerceAtLeast(1)) }
    }

    fun updateApr(value: String) {
        inputFlow.update { it.copy(aprText = value) }
    }

    fun updateFee(value: String) {
        inputFlow.update { it.copy(feeText = value) }
    }

    fun setIncludeFeeInInstallments(include: Boolean) {
        inputFlow.update { it.copy(includeFeeInInstallments = include) }
    }

    fun selectInterestType(type: InterestType) {
        inputFlow.update { it.copy(interestType = type) }
    }

    fun selectFrequency(frequency: PaymentFrequency) {
        inputFlow.update { current ->
            val adjustedTenure = when {
                frequency != PaymentFrequency.MONTHLY && current.tenureMonths == 12 -> 4
                frequency == PaymentFrequency.MONTHLY && current.tenureMonths == 4 -> 12
                else -> current.tenureMonths
            }
            current.copy(frequency = frequency, tenureMonths = adjustedTenure)
        }
    }

    fun selectCard(cardId: Long) {
        inputFlow.update { it.copy(selectedCardId = cardId) }
    }

    fun reset() {
        inputFlow.update { current ->
            SimulatorInputState(selectedCardId = current.selectedCardId)
        }
    }

    companion object {
        fun factory(
            repository: InstallmentRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AffordabilitySimulatorViewModel(repository, preferencesRepository)
            }
        }
    }
}
