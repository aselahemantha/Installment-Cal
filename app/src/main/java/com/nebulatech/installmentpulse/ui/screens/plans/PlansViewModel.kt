package com.nebulatech.installmentpulse.ui.screens.plans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nebulatech.installmentpulse.data.preferences.UserPreferencesRepository
import com.nebulatech.installmentpulse.data.repository.InstallmentRepository
import com.nebulatech.installmentpulse.domain.model.CreditCard
import com.nebulatech.installmentpulse.domain.model.PlanCategory
import com.nebulatech.installmentpulse.domain.model.PlanStatus
import com.nebulatech.installmentpulse.domain.model.PlanWithDetails
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate

enum class PlansPrimaryFilter { ACTIVE, COMPLETED, BY_CARD, FORECLOSED }
enum class PlansSortMode(val label: String) {
    DUE_DATE("Due Date"),
    AMOUNT("Monthly"),
    REMAINING("Remaining")
}

data class PlansFilterState(
    val searchQuery: String = "",
    val primaryFilter: PlansPrimaryFilter = PlansPrimaryFilter.ACTIVE,
    val selectedCardId: Long? = null,
    val selectedCategory: PlanCategory? = null,
    val zeroAprOnly: Boolean = false,
    val sortMode: PlansSortMode = PlansSortMode.DUE_DATE
)

data class PlansUiState(
    val filter: PlansFilterState = PlansFilterState(),
    val cards: List<CreditCard> = emptyList(),
    val plans: List<PlanWithDetails> = emptyList(),
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val foreclosedCount: Int = 0,
    val currencyCode: String = "USD"
)

class PlansViewModel(
    private val repository: InstallmentRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val filterFlow = MutableStateFlow(PlansFilterState())

    val uiState: StateFlow<PlansUiState> = combine(
        repository.cardsFlow,
        repository.plansWithDetailsFlow,
        filterFlow,
        preferencesRepository.preferencesFlow
    ) { cards, allPlans, filter, prefs ->
        val activeCount = allPlans.count { it.plan.status == PlanStatus.ACTIVE }
        val completedCount = allPlans.count { it.plan.status == PlanStatus.COMPLETED }
        val foreclosedCount = allPlans.count { it.plan.status == PlanStatus.FORECLOSED }

        val query = filter.searchQuery.trim().lowercase()
        val filtered = allPlans.filter { pwd ->
            val matchesPrimary = when (filter.primaryFilter) {
                PlansPrimaryFilter.ACTIVE -> pwd.plan.status == PlanStatus.ACTIVE
                PlansPrimaryFilter.COMPLETED -> pwd.plan.status == PlanStatus.COMPLETED
                PlansPrimaryFilter.FORECLOSED -> pwd.plan.status == PlanStatus.FORECLOSED
                PlansPrimaryFilter.BY_CARD -> {
                    filter.selectedCardId == null || pwd.plan.cardId == filter.selectedCardId
                }
            }
            val matchesSearch = query.isEmpty() ||
                pwd.plan.title.lowercase().contains(query) ||
                (pwd.plan.merchant?.lowercase()?.contains(query) == true) ||
                (pwd.card?.nickname?.lowercase()?.contains(query) == true) ||
                (pwd.card?.last4?.contains(query) == true)
            val matchesCategory = filter.selectedCategory == null ||
                PlanCategory.fromString(pwd.plan.category) == filter.selectedCategory
            val matchesZeroApr = !filter.zeroAprOnly || pwd.plan.interestRate == 0.0

            matchesPrimary && matchesSearch && matchesCategory && matchesZeroApr
        }

        val sorted = when (filter.sortMode) {
            PlansSortMode.DUE_DATE -> filtered.sortedBy {
                it.nextUpcomingInstallment?.dueDate ?: LocalDate.MAX
            }
            PlansSortMode.AMOUNT -> filtered.sortedByDescending { it.plan.monthlyAmount }
            PlansSortMode.REMAINING -> filtered.sortedByDescending { it.remainingAmountCents }
        }

        PlansUiState(
            filter = filter,
            cards = cards.filter { !it.archived },
            plans = sorted,
            activeCount = activeCount,
            completedCount = completedCount,
            foreclosedCount = foreclosedCount,
            currencyCode = prefs.defaultCurrency
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlansUiState()
    )

    fun updateSearch(query: String) {
        filterFlow.update { it.copy(searchQuery = query) }
    }

    fun selectPrimaryFilter(filter: PlansPrimaryFilter) {
        filterFlow.update { current ->
            val cardId = if (filter == PlansPrimaryFilter.BY_CARD && current.selectedCardId == null) {
                uiState.value.cards.firstOrNull()?.id
            } else if (filter != PlansPrimaryFilter.BY_CARD) {
                null
            } else {
                current.selectedCardId
            }
            current.copy(primaryFilter = filter, selectedCardId = cardId)
        }
    }

    fun selectCard(cardId: Long) {
        filterFlow.update { it.copy(primaryFilter = PlansPrimaryFilter.BY_CARD, selectedCardId = cardId) }
    }

    fun selectCategory(category: PlanCategory?) {
        filterFlow.update { it.copy(selectedCategory = category) }
    }

    fun toggleZeroAprOnly() {
        filterFlow.update { it.copy(zeroAprOnly = !it.zeroAprOnly) }
    }

    fun cycleSortMode() {
        filterFlow.update {
            val entries = PlansSortMode.entries
            val next = entries[(entries.indexOf(it.sortMode) + 1) % entries.size]
            it.copy(sortMode = next)
        }
    }

    fun clearAllFilters() {
        filterFlow.value = PlansFilterState()
    }

    suspend fun generateCsvExport(): String = repository.exportPlansCsv()

    companion object {
        fun factory(
            repository: InstallmentRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PlansViewModel(repository, preferencesRepository)
            }
        }
    }
}
