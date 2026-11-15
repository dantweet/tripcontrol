package com.dantweet.loungeflightcontrol.ui.screens.registrar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import com.dantweet.loungeflightcontrol.data.local.relation.SalaComProgramas
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.data.repository.UtilizacaoRepository
import com.dantweet.loungeflightcontrol.domain.model.AccessOption
import com.dantweet.loungeflightcontrol.domain.usecase.AccessChecker
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class RegistrarUiState(
    val step: Int = 0,
    val salas: List<SalaComProgramas> = emptyList(),
    val selectedSala: SalaComProgramas? = null,
    val options: List<AccessOption> = emptyList(),
    val selectedOption: AccessOption? = null,
    val acompanhantes: Int = 0,
    val loading: Boolean = true
) {
    val consumoTotal: Int get() = 1 + acompanhantes
    val canProceed: Boolean
        get() = when (step) {
            0 -> selectedSala != null
            1 -> selectedOption != null
            2 -> true
            else -> selectedOption != null
        }
    val totalSteps: Int get() = 4
}

private data class RegistrarData(
    val salas: List<SalaComProgramas>,
    val cards: List<com.dantweet.loungeflightcontrol.data.local.entity.CardEntity>,
    val programs: List<com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity>,
    val beneficios: List<com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity>,
    val utilizacoes: List<UtilizacaoEntity>
)

private data class Selection(
    val step: Int,
    val salaId: String?,
    val beneficioId: String?,
    val acompanhantes: Int
)

@HiltViewModel
class RegistrarUtilizacaoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val salaRepository: SalaVipRepository,
    cardRepository: CardRepository,
    programRepository: ProgramRepository,
    beneficioRepository: BeneficioRepository,
    private val utilizacaoRepository: UtilizacaoRepository
) : ViewModel() {

    private val initialSalaId: String? = savedStateHandle.get<String>(Screen.Registrar.ARG)

    private val selection = MutableStateFlow(
        Selection(
            step = if (initialSalaId != null) 1 else 0,
            salaId = initialSalaId,
            beneficioId = null,
            acompanhantes = 0
        )
    )

    private val dataFlow = combine(
        salaRepository.getAllWithDetails(),
        cardRepository.getActiveCards(),
        programRepository.getAll(),
        beneficioRepository.getAll(),
        utilizacaoRepository.getAll()
    ) { salas, cards, programs, beneficios, utilizacoes ->
        RegistrarData(salas, cards, programs, beneficios, utilizacoes)
    }

    val uiState: StateFlow<RegistrarUiState> = combine(dataFlow, selection) { data, sel ->
        val sala = data.salas.firstOrNull { it.sala.id == sel.salaId }
        val options = sala?.let {
            AccessChecker.getAccessOptions(it, data.cards, data.programs, data.beneficios, data.utilizacoes)
        }.orEmpty()
        val selectedOption = options.firstOrNull { it.beneficio.id == sel.beneficioId }
        RegistrarUiState(
            step = sel.step,
            salas = data.salas,
            selectedSala = sala,
            options = options,
            selectedOption = selectedOption,
            acompanhantes = sel.acompanhantes,
            loading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RegistrarUiState()
    )

    fun selectSala(id: String) = selection.update {
        it.copy(salaId = id, beneficioId = null, step = 1)
    }

    fun selectBeneficio(beneficioId: String) = selection.update {
        it.copy(beneficioId = beneficioId, step = 2)
    }

    fun setAcompanhantes(value: Int) = selection.update { it.copy(acompanhantes = value.coerceIn(0, 10)) }

    fun next() = selection.update { it.copy(step = (it.step + 1).coerceAtMost(3)) }

    fun back() = selection.update { it.copy(step = (it.step - 1).coerceAtLeast(0)) }

    fun confirm(onDone: () -> Unit) {
        val state = uiState.value
        val sala = state.selectedSala ?: return
        val option = state.selectedOption ?: return
        viewModelScope.launch {
            utilizacaoRepository.insert(
                UtilizacaoEntity(
                    id = UUID.randomUUID().toString(),
                    salaVipId = sala.sala.id,
                    beneficioId = option.beneficio.id,
                    cardId = option.card.id,
                    programaId = option.program.id,
                    dataHora = System.currentTimeMillis(),
                    acompanhantes = state.acompanhantes,
                    consumoTotal = state.consumoTotal,
                    numeroVoo = "",
                    cardNome = option.card.name,
                    cardBanco = option.card.bank,
                    cardLast4 = option.card.last4,
                    programaNome = option.program.name
                )
            )
            onDone()
        }
    }
}
