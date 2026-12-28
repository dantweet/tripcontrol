package com.dantweet.loungeflightcontrol.ui.screens.cards

import java.util.concurrent.atomic.AtomicBoolean
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import androidx.room.withTransaction
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TIPO_ILIMITADO
import com.dantweet.loungeflightcontrol.data.local.entity.TIPO_LIMITADO
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.UtilizacaoRepository
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class GradientPreset(
    val label: String,
    val start: String,
    val end: String,
    val accent: String
)

data class BenefitDraft(
    val programId: String,
    val programName: String,
    val shortName: String,
    val enabled: Boolean = false,
    val ilimitado: Boolean = false,
    val quantidade: String = "4",
    val validade: String = ""
)

/** Shown before saving, when the user unchecked a program that still has
 *  recorded usage (AJUSTE 5.3) — its benefit and usage history would
 *  otherwise be silently deleted on save. */
data class ProgramRemovalWarning(
    val programId: String,
    val programName: String,
    val utilizacaoCount: Int
)

data class CardEditUiState(
    val isEditing: Boolean = false,
    val name: String = "",
    val bank: String = "",
    val networkOption: String = "Visa",
    val customNetwork: String = "",
    val last4: String = "",
    val observacoes: String = "",
    val gradientIndex: Int = 0,
    val benefits: List<BenefitDraft> = emptyList(),
    val gradients: List<GradientPreset> = PRESETS,
    val benefitCount: Int = 0,
    val utilizacaoCount: Int = 0,
    val loaded: Boolean = false,
    val dirty: Boolean = false
) {
    val isCustomNetwork: Boolean get() = networkOption == OUTRO
    val network: String
        get() = if (isCustomNetwork) customNetwork.trim().ifBlank { OUTRO } else networkOption
    val canSave: Boolean get() = name.isNotBlank() && bank.isNotBlank()
    val hasUnsavedChanges: Boolean get() = loaded && dirty
    val selectedGradient: GradientPreset get() = gradients.getOrElse(gradientIndex) { gradients.first() }

    companion object {
        const val OUTRO = "Outro"
        val PRESET_NETWORKS = listOf("Visa", "Mastercard", "Amex", "Elo")
        val NETWORK_OPTIONS = PRESET_NETWORKS + OUTRO

        val PRESETS = listOf(
            GradientPreset("Black", "#1B1B1D", "#3A3A3E", "#BFC4CC"),
            GradientPreset("Gold", "#8A6A14", "#D8B65A", "#FFF0C2"),
            GradientPreset("Silver", "#9AA0A8", "#D5D9DE", "#5B6473"),
            GradientPreset("Purple", "#34185A", "#6B3FA0", "#E0C9F5"),
            GradientPreset("White", "#EEF1F5", "#FFFFFF", "#3E4C66")
        )
    }
}

@HiltViewModel
class CardEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val cardRepository: CardRepository,
    private val beneficioRepository: BeneficioRepository,
    private val programRepository: ProgramRepository,
    private val utilizacaoRepository: UtilizacaoRepository,
    private val db: AppDatabase
) : ViewModel() {

    // AJUSTE (Rodada 12, auditoria Q01): um salvamento por vez (toque duplo não grava duas vezes).
    private val saving = AtomicBoolean(false)

    private val cardId: String? = savedStateHandle.get<String>(Screen.CardEdit.ARG)
    private var existing: CardEntity? = null
    private var existingBeneficios: List<BeneficioEntity> = emptyList()
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.Builder().setLanguage("pt").setRegion("BR").build()).apply { isLenient = false }

    private val _uiState = MutableStateFlow(CardEditUiState(isEditing = cardId != null))
    val uiState: StateFlow<CardEditUiState> = _uiState.asStateFlow()

    private val _removalWarning = MutableStateFlow<ProgramRemovalWarning?>(null)
    val removalWarning: StateFlow<ProgramRemovalWarning?> = _removalWarning.asStateFlow()

    // Programs the user already confirmed removing (with data loss) during this
    // edit session — save() skips re-warning about them on the next attempt.
    private val confirmedRemovals = mutableSetOf<String>()
    private var pendingOnDone: (() -> Unit)? = null

    val networks = CardEditUiState.NETWORK_OPTIONS

    init {
        viewModelScope.launch {
            val programs = programRepository.getAllList()
            val current = cardId?.let { cardRepository.getById(it) }
            existing = current
            existingBeneficios = cardId?.let { id -> beneficioRepository.getAllList().filter { it.cardId == id } } ?: emptyList()
            val utilizacaoCount = cardId?.let { id -> utilizacaoRepository.getAllList().count { it.cardId == id } } ?: 0

            val drafts = programs.map { program ->
                val ben = existingBeneficios.firstOrNull { it.programId == program.id }
                BenefitDraft(
                    programId = program.id,
                    programName = program.name,
                    shortName = program.shortName,
                    enabled = ben != null,
                    ilimitado = ben?.tipoBeneficio == TIPO_ILIMITADO,
                    quantidade = ben?.quantidadeAcessos?.toString() ?: "4",
                    validade = ben?.dataVencimento?.let { dateFormat.format(Date(it)) } ?: ""
                )
            }

            if (current != null) {
                val gradIndex = CardEditUiState.PRESETS.indexOfFirst {
                    it.start.equals(current.gradientStart, true) && it.end.equals(current.gradientEnd, true)
                }.takeIf { it >= 0 } ?: 0
                val isPreset = CardEditUiState.PRESET_NETWORKS.any { it.equals(current.network, true) }
                _uiState.update {
                    it.copy(
                        isEditing = true,
                        name = current.name,
                        bank = current.bank,
                        networkOption = if (isPreset) current.network else CardEditUiState.OUTRO,
                        customNetwork = if (isPreset) "" else current.network.take(10),
                        last4 = current.last4,
                        observacoes = current.observacoes,
                        gradientIndex = gradIndex,
                        benefits = drafts,
                        benefitCount = existingBeneficios.size,
                        utilizacaoCount = utilizacaoCount,
                        loaded = true
                    )
                }
            } else {
                _uiState.update { it.copy(benefits = drafts, loaded = true) }
            }
        }
    }

    fun setName(value: String) = _uiState.update { it.copy(name = value, dirty = true) }
    fun setBank(value: String) = _uiState.update { it.copy(bank = value, dirty = true) }
    fun setNetworkOption(value: String) = _uiState.update { it.copy(networkOption = value, dirty = true) }
    fun setCustomNetwork(value: String) = _uiState.update { it.copy(customNetwork = value.take(10), dirty = true) }
    fun setLast4(value: String) = _uiState.update { it.copy(last4 = value.filter { c -> c.isDigit() }.take(4), dirty = true) }
    fun setObservacoes(value: String) = _uiState.update { it.copy(observacoes = value, dirty = true) }
    fun setGradient(index: Int) = _uiState.update { it.copy(gradientIndex = index, dirty = true) }

    fun toggleBenefit(programId: String) = _uiState.update { state ->
        state.copy(benefits = state.benefits.map {
            if (it.programId == programId) it.copy(enabled = !it.enabled) else it
        }, dirty = true)
    }

    fun setBenefitIlimitado(programId: String, value: Boolean) = _uiState.update { state ->
        state.copy(benefits = state.benefits.map {
            if (it.programId == programId) it.copy(ilimitado = value) else it
        }, dirty = true)
    }

    fun setBenefitQuantidade(programId: String, value: String) = _uiState.update { state ->
        state.copy(benefits = state.benefits.map {
            if (it.programId == programId) it.copy(quantidade = value.filter { c -> c.isDigit() }.take(3)) else it
        }, dirty = true)
    }

    /** AJUSTE 1: validade is now only ever set from the shared DatePicker (millis
     *  from [androidx.compose.material3.DatePickerState.selectedDateMillis]) — no
     *  more manual text entry/mask. `millis = null` clears the (optional) field. */
    fun setBenefitValidadeMillis(programId: String, millis: Long?) = _uiState.update { state ->
        state.copy(benefits = state.benefits.map {
            if (it.programId == programId) {
                it.copy(validade = millis?.let { ms -> dateFormat.format(Date(pickerMillisToLocalMidnight(ms))) } ?: "")
            } else it
        }, dirty = true)
    }

    /**
     * AJUSTE (data de validade exibida/registrada 1 dia antes da selecionada):
     * [androidx.compose.material3.DatePickerState.selectedDateMillis] is always
     * UTC midnight of the picked calendar day, regardless of device timezone.
     * Formatting that instant directly with [dateFormat] (device default/local
     * timezone) rolls it back to the PREVIOUS local day for any timezone behind
     * UTC — e.g. Brazil (UTC-3): 31/12 00:00 UTC = 30/12 21:00 local, so the
     * user who picked 31/12 saw (and, via [parseValidade], had persisted) 30/12.
     * Re-anchoring to the SAME calendar date's local midnight before formatting
     * fixes the display at its source, without touching dataVencimento's
     * existing local-midnight storage semantics that SaldoCalculator's
     * renewal-boundary logic already relies on — [parseValidade] is unchanged.
     */
    private fun pickerMillisToLocalMidnight(pickerMillis: Long): Long {
        val pickedDate = Instant.ofEpochMilli(pickerMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return pickedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun parseValidade(text: String): Long? {
        if (text.isBlank()) return null
        return runCatching { dateFormat.parse(text)?.time }.getOrNull()
    }

    /**
     * Before persisting, checks whether any program the user just unchecked
     * still has recorded usage (AJUSTE 5.3) — if so, saving pauses and
     * [removalWarning] surfaces a confirmation instead of silently deleting
     * that history. Call [confirmProgramRemoval] / [cancelProgramRemoval] in
     * response; save() is re-entered automatically once every removal still
     * pending is either confirmed or the program is re-enabled.
     */
    fun save(onDone: () -> Unit) {
        val state = _uiState.value
        if (!state.canSave) return
        if (!saving.compareAndSet(false, true)) return
        viewModelScope.launch {
          try {
            val enabledProgramIds = state.benefits.filter { it.enabled }.map { it.programId }.toSet()
            val removedWithHistory = existingBeneficios.firstOrNull { beneficio ->
                beneficio.programId !in enabledProgramIds &&
                    beneficio.programId !in confirmedRemovals &&
                    utilizacaoRepository.getAllList().any { it.beneficioId == beneficio.id }
            }
            if (removedWithHistory != null) {
                val count = utilizacaoRepository.getAllList().count { it.beneficioId == removedWithHistory.id }
                val programName = state.benefits.firstOrNull { it.programId == removedWithHistory.programId }?.programName.orEmpty()
                _removalWarning.value = ProgramRemovalWarning(removedWithHistory.programId, programName, count)
                pendingOnDone = onDone
                return@launch
            }
            performSave(state, onDone)
          } finally {
            saving.set(false)
          }
        }
    }

    fun confirmProgramRemoval() {
        val warning = _removalWarning.value ?: return
        confirmedRemovals += warning.programId
        _removalWarning.value = null
        val onDone = pendingOnDone
        pendingOnDone = null
        if (onDone != null) save(onDone)
    }

    fun cancelProgramRemoval() {
        val warning = _removalWarning.value ?: return
        _uiState.update { state ->
            state.copy(benefits = state.benefits.map { if (it.programId == warning.programId) it.copy(enabled = true) else it })
        }
        _removalWarning.value = null
        pendingOnDone = null
    }

    private suspend fun performSave(state: CardEditUiState, onDone: () -> Unit) {
        val preset = state.selectedGradient
        val id = existing?.id ?: UUID.randomUUID().toString()
        val card = CardEntity(
            id = id,
            name = state.name.trim(),
            bank = state.bank.trim(),
            network = state.network,
            last4 = state.last4.ifBlank { "0000" }.padStart(4, '0'),
            gradientStart = preset.start,
            gradientEnd = preset.end,
            accentColor = preset.accent,
            observacoes = state.observacoes.trim(),
            isActive = true,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            // Edição mantém a posição escolhida; cartão novo entra no topo da tela de Cartões.
            sortOrder = existing?.sortOrder ?: cardRepository.nextTopSortOrder()
        )
        // AJUSTE (Rodada 12, auditoria Q01): cartão, benefícios e remoções numa única transação —
        // uma falha no meio não deixa a edição pela metade.
        db.withTransaction {
            // Card: update in place when editing. insert(REPLACE) on an existing row would
            // DELETE+INSERT under SQLite, firing FK CASCADE (card -> beneficios -> utilizacoes)
            // and silently wiping the user's visit history.
            if (existing != null) {
                cardRepository.update(card)
            } else {
                cardRepository.insert(card)
            }

            // Beneficios: diff by programId, preserving IDs of surviving benefits so that
            // utilizacoes (FK beneficioId) remain linked across edits.
            val existingByProgram = existingBeneficios.associateBy { it.programId }
            val enabledDrafts = state.benefits.filter { it.enabled }
            val enabledProgramIds = enabledDrafts.map { it.programId }.toSet()

            val toInsert = mutableListOf<BeneficioEntity>()
            enabledDrafts.forEach { draft ->
                val current = existingByProgram[draft.programId]
                val entity = BeneficioEntity(
                    id = current?.id ?: UUID.randomUUID().toString(),
                    cardId = id,
                    programId = draft.programId,
                    tipoBeneficio = if (draft.ilimitado) TIPO_ILIMITADO else TIPO_LIMITADO,
                    quantidadeAcessos = if (draft.ilimitado) null else (draft.quantidade.toIntOrNull() ?: 1),
                    dataVencimento = parseValidade(draft.validade),
                    observacoes = current?.observacoes ?: "",
                    quantidadeAcessosVisitantes = current?.quantidadeAcessosVisitantes
                )
                if (current != null) {
                    beneficioRepository.update(entity)
                } else {
                    toInsert += entity
                }
            }
            if (toInsert.isNotEmpty()) beneficioRepository.insertAll(toInsert)

            // Delete only benefits the user actually disabled in this edit
            existingBeneficios
                .filter { it.programId !in enabledProgramIds }
                .forEach {
                    // Remover um programa na edição continua apagando o histórico dele (já confirmado no
                    // aviso acima). Explícito porque a FK passou a SET_NULL — só a exclusão do cartão
                    // inteiro preserva o histórico.
                    utilizacaoRepository.deleteByBeneficio(it.id)
                    beneficioRepository.delete(it)
                }
        }

        existing = card
        existingBeneficios = beneficioRepository.getAllList().filter { it.cardId == id }
        onDone()
    }

    fun delete(onDone: () -> Unit) {
        val current = existing ?: return
        viewModelScope.launch {
            cardRepository.delete(current)
            onDone()
        }
    }
}
