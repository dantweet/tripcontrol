package com.dantweet.loungeflightcontrol.ui.screens.lounge_detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.data.repository.UtilizacaoRepository
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.relation.SalaComProgramas
import com.dantweet.loungeflightcontrol.domain.model.CardSaldo
import com.dantweet.loungeflightcontrol.domain.usecase.AccessChecker
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccessOptionUi(
    val cardName: String,
    val cardLast4: String,
    val program: ProgramEntity,
    val saldo: CardSaldo
)

data class LoungeDetailUiState(
    val sala: SalaComProgramas? = null,
    val accessOptions: List<AccessOptionUi> = emptyList(),
    val loading: Boolean = true
) {
    val hasAccess: Boolean get() = accessOptions.isNotEmpty()
}

@HiltViewModel
class LoungeDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val salaRepository: SalaVipRepository,
    cardRepository: CardRepository,
    programRepository: ProgramRepository,
    beneficioRepository: BeneficioRepository,
    private val utilizacaoRepository: UtilizacaoRepository
) : ViewModel() {

    private val loungeId: String = savedStateHandle.get<String>(Screen.LoungeDetail.ARG).orEmpty()

    val uiState: StateFlow<LoungeDetailUiState> = combine(
        salaRepository.getByIdWithDetails(loungeId),
        cardRepository.getActiveCards(),
        programRepository.getAll(),
        beneficioRepository.getAll(),
        utilizacaoRepository.getAll()
    ) { sala, cards, programs, beneficios, utilizacoes ->
        if (sala == null) {
            LoungeDetailUiState(sala = null, loading = false)
        } else {
            val options = AccessChecker.getAccessOptions(sala, cards, programs, beneficios, utilizacoes)
                .map { option ->
                    val remaining = option.remaining
                    val total = option.beneficio.quantidadeAcessos
                    val saldo = if (remaining == null || total == null) {
                        CardSaldo.Unlimited
                    } else {
                        CardSaldo.Finite(total = total, used = (total - remaining).coerceAtLeast(0))
                    }
                    AccessOptionUi(
                        cardName = "${option.card.name} ${option.card.bank}",
                        cardLast4 = option.card.last4,
                        program = option.program,
                        saldo = saldo
                    )
                }
            LoungeDetailUiState(
                sala = sala,
                accessOptions = options,
                loading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LoungeDetailUiState()
    )

    fun toggleFavorite() {
        val sala = uiState.value.sala ?: return
        viewModelScope.launch {
            salaRepository.setFavorita(sala.sala.id, !sala.sala.isFavorita)
        }
    }

    /** AJUSTE 2: direct star tap in the footer — persists immediately, no edit
     *  screen, no Save button. Works for both standard and custom lounges. */
    fun setAvaliacao(stars: Int) {
        val sala = uiState.value.sala ?: return
        viewModelScope.launch {
            salaRepository.setAvaliacao(sala.sala.id, stars.coerceIn(0, 5).toFloat())
        }
    }

    fun deleteSala(onDone: () -> Unit) {
        val sala = uiState.value.sala ?: return
        // Standard (isCustom = false) lounges belong to the base padrão and can
        // never be deleted — real barrier, not just a hidden button.
        if (!sala.sala.isCustom) return
        viewModelScope.launch {
            // Visit history is preserved: FK salaVipId is ON DELETE SET_NULL (v13),
            // orphaned entries render as "Sala removida" in HistoryScreen.
            salaRepository.deleteCrossRefsBySala(sala.sala.id)
            salaRepository.deleteSala(sala.sala)
            onDone()
        }
    }
}
