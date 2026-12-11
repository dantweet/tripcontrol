package com.dantweet.loungeflightcontrol.ui.screens.cards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.data.repository.UtilizacaoRepository
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.domain.usecase.SaldoCalculator
import com.dantweet.loungeflightcontrol.ui.model.CardBenefitUi
import com.dantweet.loungeflightcontrol.ui.model.CardUiItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CardsUiState(
    val cards: List<CardUiItem> = emptyList(),
    val loading: Boolean = true
)

@HiltViewModel
class CardsViewModel @Inject constructor(
    private val cardRepository: CardRepository,
    programRepository: ProgramRepository,
    beneficioRepository: BeneficioRepository,
    salaRepository: SalaVipRepository,
    utilizacaoRepository: UtilizacaoRepository
) : ViewModel() {

    val uiState: StateFlow<CardsUiState> = combine(
        cardRepository.getActiveCards(),
        programRepository.getAll(),
        beneficioRepository.getAll(),
        salaRepository.getAllWithDetails(),
        utilizacaoRepository.getAll()
    ) { cards, programs, beneficios, salas, utilizacoes ->
        val programById = programs.associateBy { it.id }
        // AJUSTE (ordenar cartões arrastando): ordem escolhida pelo usuário (sortOrder);
        // empate cai na regra anterior — mais recente primeiro, pela data ORIGINAL de
        // cadastro (createdAt nunca muda na edição). Ordenado aqui, e não no DAO, porque
        // getActiveCards() também alimenta outras telas, que seguem pela data de cadastro.
        val items = cards.sortedWith(CARDS_SCREEN_ORDER).map { card ->
            val bens = beneficios.filter { it.cardId == card.id }
            val cardProgramIds = bens.map { it.programId }.toSet()
            val cardPrograms = cardProgramIds.mapNotNull { programById[it] }
            // One saldo PER program, not one collapsed across the whole card —
            // grouping by programId (rather than assuming one benefício per
            // program) still reuses the exact same aggregate logic that used
            // to run over every benefício on the card.
            val benefits = bens.groupBy { it.programId }.mapNotNull { (programId, bensDoPrograma) ->
                val program = programById[programId] ?: return@mapNotNull null
                CardBenefitUi(program = program, saldo = SaldoCalculator.cardSaldo(bensDoPrograma, utilizacoes))
            }
            val salasAcessiveis = salas.filter { sala ->
                sala.programas.any { it.id in cardProgramIds }
            }
            val benCardIds = bens.map { it.id }.toSet()
            CardUiItem(
                card = card,
                programas = cardPrograms,
                benefits = benefits,
                salasAcessiveis = salasAcessiveis,
                benefitCount = bens.size,
                utilizacaoCount = utilizacoes.count { it.beneficioId in benCardIds }
            )
        }
        CardsUiState(cards = items, loading = false)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CardsUiState()
    )

    /** Grava a nova ordem após o arraste ([orderedIds] de cima para baixo). */
    fun reorderCards(orderedIds: List<String>) {
        viewModelScope.launch {
            cardRepository.updateOrder(orderedIds)
        }
    }

    fun deleteCard(card: CardEntity) {
        viewModelScope.launch {
            cardRepository.delete(card)
        }
    }
}

/** Ordem da tela de Cartões: posição escolhida pelo usuário; empate → mais recente primeiro. */
internal val CARDS_SCREEN_ORDER: Comparator<CardEntity> =
    compareBy<CardEntity> { it.sortOrder }.thenByDescending { it.createdAt }
