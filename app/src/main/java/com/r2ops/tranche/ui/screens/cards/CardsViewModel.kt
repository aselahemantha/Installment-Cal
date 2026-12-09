package com.r2ops.tranche.ui.screens.cards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.r2ops.tranche.data.preferences.UserPreferencesRepository
import com.r2ops.tranche.data.repository.InstallmentRepository
import com.r2ops.tranche.domain.model.CardWithSummary
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.DetectedMessage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CardsUiState(
    val activeCards: List<CardWithSummary> = emptyList(),
    val archivedCards: List<CardWithSummary> = emptyList(),
    val totalCreditLimitCents: Long = 0L,
    val totalLockedCents: Long = 0L,
    val totalAvailableCents: Long = 0L,
    val lockedPercent: Float = 0f,
    val recentMessagesByLast4: Map<String, List<DetectedMessage>> = emptyMap(),
    val currencyCode: String = "USD",
    val isLoading: Boolean = true
)

class CardsViewModel(
    private val repository: InstallmentRepository,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<CardsUiState> = combine(
        repository.cardsWithSummaryFlow,
        repository.detectedMessagesFlow,
        preferencesRepository.preferencesFlow
    ) { cardSummaries, messages, prefs ->
        val active = cardSummaries.filter { !it.card.archived }
        val archived = cardSummaries.filter { it.card.archived }
        val totalLimit = active.sumOf { it.card.creditLimit ?: 0L }
        val totalLocked = active.sumOf { it.lockedAmountCents }
        val available = (totalLimit - totalLocked).coerceAtLeast(0L)
        val pct = if (totalLimit > 0L) (totalLocked.toFloat() / totalLimit.toFloat()).coerceIn(0f, 1f) else 0f

        val groupedMessages = messages
            .filter { !it.extractedLast4.isNullOrBlank() }
            .groupBy { it.extractedLast4!! }

        CardsUiState(
            activeCards = active,
            archivedCards = archived,
            totalCreditLimitCents = totalLimit,
            totalLockedCents = totalLocked,
            totalAvailableCents = available,
            lockedPercent = pct,
            recentMessagesByLast4 = groupedMessages,
            currencyCode = prefs.defaultCurrency,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CardsUiState()
    )

    fun saveCard(card: CreditCard, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.upsertCard(card)
            onSaved()
        }
    }

    fun archiveCard(cardId: Long, archived: Boolean) {
        viewModelScope.launch {
            repository.setCardArchived(cardId, archived)
        }
    }

    fun deleteCard(cardId: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteCard(cardId)
            onDeleted()
        }
    }

    fun toggleInstallmentPaid(installmentId: Long, paid: Boolean) {
        viewModelScope.launch {
            repository.setInstallmentPaid(installmentId, paid)
        }
    }

    fun markStatementPaid(installmentIds: List<Long>, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val distinctIds = installmentIds.distinct()
            if (distinctIds.isNotEmpty()) {
                repository.markInstallmentsPaid(distinctIds)
                onDone(distinctIds.size)
            }
        }
    }

    companion object {
        fun factory(
            repository: InstallmentRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CardsViewModel(repository, preferencesRepository)
            }
        }
    }
}
