package com.dantweet.loungeflightcontrol.ui.screens.sala_edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class SalaEditUiState(
    val isEditing: Boolean = false,
    val nome: String = "",
    val codigoIATA: String = "",
    val cidade: String = "",
    // AJUSTE 3: estado is additive alongside cidade/pais — all 3 are only ever
    // set together, from a single CitySelector selection (see setCitySelection).
    val estado: String = "",
    val pais: String = "",
    val terminal: String = "",
    val horarios: String = "",
    val localizacaoFisica: String = "",
    val localizacao: String = "",
    val regrasAcesso: String = "",
    val avaliacao: Int = 0,
    val isFavorita: Boolean = false,
    val programas: List<ProgramEntity> = emptyList(),
    val selectedProgramas: Set<String> = emptySet(),
    val selectedAmenities: Set<String> = emptySet(),
    val amenityCatalog: List<String> = AMENITY_CATALOG,
    // Nome, IATA, cidade, país, terminal, horários, localização física,
    // programas de acesso e amenidades são todos dados estruturais da base
    // padrão — só editáveis quando a sala é criada pelo próprio usuário
    // (isCustom). true por padrão: uma sala nova (ainda sem `existing`) é
    // sempre custom.
    val structuralDataEditable: Boolean = true,
    val loaded: Boolean = false,
    val dirty: Boolean = false,
    // AJUSTE 2.2: true when opened from LoungeDetailScreen's "Anotações do
    // Usuário" card — the screen requests focus on regrasAcesso once, then
    // this stays true for the rest of the screen's lifetime (LaunchedEffect
    // on the screen side keys off `loaded`, not this flag, so it only fires once).
    val focusRules: Boolean = false,
    // AJUSTE 2 (Como Chegar): same one-shot signal as [focusRules], for when the
    // screen is opened from LoungeDetailScreen's "Como Chegar" card instead.
    val focusLocalizacao: Boolean = false
) {
    val canSave: Boolean
        get() = nome.isNotBlank() && codigoIATA.length >= 3 && cidade.isNotBlank()
    val hasUnsavedChanges: Boolean
        get() = loaded && dirty

    companion object {
        val AMENITY_CATALOG = listOf("wifi", "food", "bar", "shower", "quiet", "coffee", "business", "kids")
    }
}

@HiltViewModel
class SalaEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val salaRepository: SalaVipRepository,
    private val programRepository: ProgramRepository
) : ViewModel() {

    private val salaId: String? = savedStateHandle.get<String>(Screen.SalaEdit.ARG)
    private var existing: SalaVipEntity? = null

    private val _uiState = MutableStateFlow(
        SalaEditUiState(
            isEditing = salaId != null,
            focusRules = savedStateHandle.get<Boolean>(Screen.SalaEdit.ARG_FOCUS_RULES) ?: false,
            focusLocalizacao = savedStateHandle.get<Boolean>(Screen.SalaEdit.ARG_FOCUS_LOCALIZACAO) ?: false
        )
    )
    val uiState: StateFlow<SalaEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val programs = programRepository.getAllList()
            val detail = salaId?.let { salaRepository.getByIdWithDetailsOnce(it) }
            existing = detail?.sala
            if (detail != null) {
                val s = detail.sala
                _uiState.update {
                    it.copy(
                        isEditing = true,
                        nome = s.nome,
                        codigoIATA = s.codigoIATA,
                        cidade = s.cidade,
                        estado = s.estado,
                        pais = s.pais,
                        terminal = s.terminal,
                        horarios = s.horarios,
                        localizacaoFisica = s.localizacaoFisica,
                        localizacao = s.localizacao,
                        regrasAcesso = s.regrasAcesso,
                        avaliacao = s.avaliacao.toInt(),
                        isFavorita = s.isFavorita,
                        programas = programs,
                        selectedProgramas = detail.programas.map { p -> p.id }.toSet(),
                        selectedAmenities = detail.amenities.map { a -> a.tipo }.toSet(),
                        structuralDataEditable = s.isCustom,
                        loaded = true
                    )
                }
            } else {
                _uiState.update { it.copy(programas = programs, loaded = true) }
            }
        }
    }

    fun setNome(value: String) = _uiState.update { it.copy(nome = value, dirty = true) }
    fun setCodigoIATA(value: String) = _uiState.update {
        it.copy(codigoIATA = value.filter { c -> c.isLetter() }.take(3).uppercase(), dirty = true)
    }
    // AJUSTE 3: cidade/estado/pais are only ever set together, from a
    // CitySelector selection against the existing cities table — never
    // free-typed/assembled manually.
    fun setCitySelection(city: CityEntity) = _uiState.update {
        it.copy(cidade = city.city, estado = city.state, pais = city.country, dirty = true)
    }
    fun clearCitySelection() = _uiState.update {
        it.copy(cidade = "", estado = "", pais = "", dirty = true)
    }
    fun setTerminal(value: String) = _uiState.update { it.copy(terminal = value, dirty = true) }
    fun setHorarios(value: String) = _uiState.update { it.copy(horarios = value, dirty = true) }
    fun setLocalizacaoFisica(value: String) = _uiState.update { it.copy(localizacaoFisica = value, dirty = true) }
    fun setLocalizacao(value: String) = _uiState.update { it.copy(localizacao = value, dirty = true) }
    fun setRegras(value: String) = _uiState.update { it.copy(regrasAcesso = value, dirty = true) }
    fun setAvaliacao(value: Int) = _uiState.update { it.copy(avaliacao = value.coerceIn(0, 5), dirty = true) }
    fun setFavorita(value: Boolean) = _uiState.update { it.copy(isFavorita = value, dirty = true) }

    fun togglePrograma(id: String) = _uiState.update { state ->
        val updated = state.selectedProgramas.toMutableSet().apply {
            if (contains(id)) remove(id) else add(id)
        }
        state.copy(selectedProgramas = updated, dirty = true)
    }

    fun toggleAmenity(tipo: String) = _uiState.update { state ->
        val updated = state.selectedAmenities.toMutableSet().apply {
            if (contains(tipo)) remove(tipo) else add(tipo)
        }
        state.copy(selectedAmenities = updated, dirty = true)
    }

    fun save(onDone: () -> Unit) {
        val state = _uiState.value
        if (!state.canSave) return
        viewModelScope.launch {
            val current = existing
            if (current != null && !current.isCustom) {
                // Standard lounge: structural persistence only ever accepts the 4
                // personalizable fields, via a raw UPDATE that has no way to read
                // or write nome/codigoIATA/cidade/terminal/amenidades/etc. —
                // regardless of what the form state holds (disabled fields
                // shouldn't have changed it, but this is the real barrier, not
                // the UI). Programas de Acesso are the one structural-looking
                // field that IS personalizable here too: replaceProgramas only
                // touches the sala_programa cross-ref table (delete+insert on
                // that table, never on the sala row itself), so it can't cascade
                // into or overwrite the sala's own base padrão definition.
                salaRepository.updatePersonalizacoes(
                    id = current.id,
                    regrasAcesso = state.regrasAcesso.trim(),
                    isFavorita = state.isFavorita,
                    localizacao = state.localizacao.trim(),
                    avaliacao = state.avaliacao.toFloat(),
                    // AJUSTE (auditoria de backup — Problema 1): sem campo editável na
                    // UI hoje — sempre repassados sem alteração, exatamente como já
                    // eram tratados no ramo de sala custom logo abaixo (current?.field).
                    observacoes = current.observacoes,
                    politicaAcompanhantes = current.politicaAcompanhantes,
                    proximoPortao = current.proximoPortao
                )
                salaRepository.replaceProgramas(current.id, state.selectedProgramas.toList())
                onDone()
                return@launch
            }

            val id = current?.id ?: UUID.randomUUID().toString()
            val sala = SalaVipEntity(
                id = id,
                nome = state.nome.trim(),
                codigoIATA = state.codigoIATA.trim().uppercase(),
                cidade = state.cidade.trim(),
                estado = state.estado.trim(),
                pais = state.pais.trim(),
                terminal = state.terminal.trim(),
                proximoPortao = current?.proximoPortao ?: "",
                horarios = state.horarios.trim(),
                localizacaoFisica = state.localizacaoFisica.trim(),
                localizacao = state.localizacao.trim(),
                politicaAcompanhantes = current?.politicaAcompanhantes ?: "",
                regrasAcesso = state.regrasAcesso.trim(),
                avaliacao = state.avaliacao.toFloat(),
                isFavorita = state.isFavorita,
                observacoes = current?.observacoes ?: "",
                // Origin is decided by the flow, never by the user: editing an
                // existing custom sala preserves isCustom = true; a brand-new
                // sala (no `current`) also becomes USER.
                isCustom = current?.isCustom ?: true
            )
            // update() for existing salas: insert(REPLACE) is DELETE+INSERT under
            // SQLite, which fires FK SET_NULL and orphans this lounge's history.
            if (current != null) {
                salaRepository.updateSala(sala)
            } else {
                salaRepository.insertSala(sala)
            }
            salaRepository.replaceProgramas(id, state.selectedProgramas.toList())
            salaRepository.replaceAmenities(id, state.selectedAmenities.toList())
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        val current = existing ?: return
        // Standard (isCustom = false) lounges belong to the base padrão and can
        // never be deleted — real barrier, not just a hidden button; the UI
        // already doesn't offer this action for a standard lounge (see
        // structuralDataEditable), this is the backstop.
        if (!current.isCustom) return
        viewModelScope.launch {
            // Visit history is preserved: FK salaVipId is ON DELETE SET_NULL (v13)
            salaRepository.deleteCrossRefsBySala(current.id)
            salaRepository.deleteSala(current)
            onDone()
        }
    }
}
