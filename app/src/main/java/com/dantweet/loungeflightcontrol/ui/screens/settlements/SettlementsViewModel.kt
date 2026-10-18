package com.dantweet.loungeflightcontrol.ui.screens.settlements

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.usecase.ParticipantSummary
import com.dantweet.loungeflightcontrol.domain.usecase.buildParticipantSummaries
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * AJUSTE (substituição de "Acertos" por "Resumo"): esta tela deixou de ser
 * sobre pendências/quem-deve-a-quem — agora responde "quanto de cada despesa
 * da viagem compete a cada participante" (ver [ParticipantSummary]), um card
 * por participante, ignorando `isPaid` por completo. Não há mais "marcar como
 * pago" nem qualquer cálculo líquido aqui.
 */
data class SettlementsUiState(
    val participants: List<ParticipantSummary> = emptyList(),
    val loaded: Boolean = false
)

@HiltViewModel
class SettlementsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository,
    private val tripParticipantRepository: TripParticipantRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    val travelId: String = requireNotNull(savedStateHandle.get<String>(Screen.Settlements.ARG))

    val uiState: StateFlow<SettlementsUiState> = combine(
        expenseRepository.getByTrip(travelId),
        expenseRepository.getSharesByTrip(travelId),
        tripParticipantRepository.getByTrip(travelId)
    ) { expenses, shares, participants ->
        val defaultCurrencyCode = ExpenseCurrency.defaultForAppLanguage(userPreferences.appLanguage.first()).code
        SettlementsUiState(
            participants = buildParticipantSummaries(participants, expenses, shares, defaultCurrencyCode),
            loaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettlementsUiState()
    )
}
