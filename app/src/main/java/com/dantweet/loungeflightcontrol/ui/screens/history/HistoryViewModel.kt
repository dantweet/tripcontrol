package com.dantweet.loungeflightcontrol.ui.screens.history

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.data.repository.UtilizacaoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class HistoryUiItem(
    val id: String,
    val salaVipId: String?,
    val salaNome: String,
    val iata: String,
    val dataHora: Long,
    val dataFormatada: String,
    val numeroVoo: String,
    val acompanhantes: Int,
    val consumoTotal: Int,
    val programaNome: String,
    val cardLabel: String
)

data class HistoryUiState(
    val items: List<HistoryUiItem> = emptyList(),
    val loading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val utilizacaoRepository: UtilizacaoRepository,
    private val userPreferences: UserPreferences,
    salaRepository: SalaVipRepository,
    cardRepository: CardRepository,
    programRepository: ProgramRepository
) : ViewModel() {

    private var lastDeleted: UtilizacaoEntity? = null

    val uiState: StateFlow<HistoryUiState> = userPreferences.appLanguage
        .flatMapLatest { language ->
            val locale = when (language) {
                "pt-BR" -> Locale.forLanguageTag("pt-BR")
                "en-US" -> Locale.forLanguageTag("en-US")
                "es" -> Locale.forLanguageTag("es")
                else -> Locale.getDefault()
            }
            val dateFormat = SimpleDateFormat("dd MMM yyyy", locale)
            combine(
                utilizacaoRepository.getAll(),
                salaRepository.getAllWithDetails(),
                cardRepository.getActiveCards(),
                programRepository.getAll()
            ) { utilizacoes, salas, cards, programs ->
                val salaById = salas.associateBy { it.sala.id }
                val cardById = cards.associateBy { it.id }
                val programById = programs.associateBy { it.id }

                val items = utilizacoes.map { u ->
                    val sala = salaById[u.salaVipId]
                    val card = cardById[u.cardId]
                    val program = programById[u.programaId]
                    HistoryUiItem(
                        id = u.id,
                        salaVipId = u.salaVipId,
                        salaNome = sala?.sala?.nome ?: context.getString(R.string.fallback_lounge_removed),
                        iata = sala?.sala?.codigoIATA ?: "-",
                        dataHora = u.dataHora,
                        dataFormatada = dateFormat.format(Date(u.dataHora)),
                        numeroVoo = u.numeroVoo,
                        acompanhantes = u.acompanhantes,
                        consumoTotal = u.consumoTotal,
                        // Cartão/benefício excluídos: usa a identificação histórica gravada na utilização.
                        programaNome = program?.name ?: u.programaNome ?: "-",
                        cardLabel = card?.let { "${it.name} ••${it.last4}" }
                            ?: u.cardNome?.let { nome -> "$nome ••${u.cardLast4.orEmpty()}" }
                            ?: context.getString(R.string.fallback_card_removed)
                    )
                }
                HistoryUiState(items = items, loading = false)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryUiState()
        )

    fun delete(id: String) {
        viewModelScope.launch {
            lastDeleted = utilizacaoRepository.getById(id)
            utilizacaoRepository.deleteById(id)
        }
    }

    fun undoDelete() {
        viewModelScope.launch {
            lastDeleted?.let { utilizacaoRepository.insert(it) }
            lastDeleted = null
        }
    }

    // AJUSTE 11: dataHora is now editable too — same "load current, copy with
    // the changed fields, update()" shape as before, dataHora just joins the
    // list of fields the edit dialog can change.
    fun editUtilizacao(id: String, acompanhantes: Int, numeroVoo: String, dataHora: Long) {
        viewModelScope.launch {
            val current = utilizacaoRepository.getById(id) ?: return@launch
            val updated = current.copy(
                acompanhantes = acompanhantes,
                consumoTotal = 1 + acompanhantes,
                numeroVoo = numeroVoo,
                dataHora = dataHora
            )
            utilizacaoRepository.update(updated)
        }
    }
}
