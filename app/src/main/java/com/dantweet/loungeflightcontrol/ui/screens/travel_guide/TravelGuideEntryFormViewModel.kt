package com.dantweet.loungeflightcontrol.ui.screens.travel_guide

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideEntryEntity
import com.dantweet.loungeflightcontrol.data.local.entity.travelGuideCityKey
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.CityRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelGuideRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.domain.util.defaultDialCodeForLanguage
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.domain.util.normalizePhoneForStorage
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** AJUSTE (visualização/edição): um registro já existente abre em modo somente
 *  leitura — só entra em edição ao tocar "Editar". Um registro novo (sem
 *  entryId) começa direto em [EDIT], como já era antes deste ajuste. */
enum class TravelGuideEntryFormMode { VIEW, EDIT }

/** AJUSTE (Guia contextual à viagem): uma cidade cadastrada na viagem, opção
 *  selecionável ao adicionar um registro sem uma cidade já fixada. */
// AJUSTE (padronização "Cidade, Estado, País"): [country] continua sendo o
// countryCode de 2 letras (usado por cityKey/persistência) — [countryName] é
// o nome completo resolvido só para exibição (ver CityRepository.getCountryName).
data class TravelGuideCityCandidate(val city: String, val state: String?, val country: String?, val countryName: String? = null) {
    val cityKey: String get() = travelGuideCityKey(city, state, country)
    val display: String get() = formatCityStateCountry(city, state, countryName)
}

data class TravelGuideEntryFormUiState(
    val isEditing: Boolean = false,
    val mode: TravelGuideEntryFormMode = TravelGuideEntryFormMode.EDIT,
    val cityName: String = "",
    val cityState: String? = null,
    val cityCountryCode: String? = null,
    // AJUSTE (padronização "Cidade, Estado, País"): nome completo do país
    // resolvido a partir de cityCountryCode, só para exibição — nunca
    // persistido (o campo salvo em TravelGuideEntryEntity continua sendo o
    // countryCode, ver save()).
    val cityCountryName: String? = null,
    // AJUSTE (Guia contextual à viagem): só não-vazio quando o registro foi
    // aberto a partir de uma viagem sem uma cidade já fixada (novo registro
    // via TripGuide) — apresenta as cidades cadastradas naquela viagem para
    // escolha, mesmo padrão visual/comportamental de Categoria (chips).
    val cityCandidates: List<TravelGuideCityCandidate> = emptyList(),
    val name: String = "",
    /** [com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideCategory] name, or null (nenhuma selecionada). */
    val category: String? = null,
    val address: String = "",
    val contact: String = "",
    val phone: String = "",
    val notes: String = "",
    val loaded: Boolean = false,
    val saveAttempted: Boolean = false
) {
    // Nome é sempre obrigatório; quando há candidatos de cidade (registro novo
    // sem cidade fixada), uma cidade também precisa estar escolhida (cityName
    // some do estado até a seleção acontecer).
    val canSave: Boolean get() = name.isNotBlank() && cityName.isNotBlank()
}

/**
 * AJUSTE (Guia de Viagem por cidade): a cidade de um registro já existente (ou
 * de um registro novo aberto a partir do Guia global de uma cidade) é fixa —
 * herdada dos argumentos de navegação, somente leitura aqui.
 * AJUSTE (Guia contextual à viagem): um registro novo aberto a partir da tela
 * contextual de uma viagem (sem cidade fixada, só `travelId`) precisa que o
 * usuário escolha antes entre as cidades cadastradas naquela viagem —
 * mesma fonte (destino principal + destinos extras) já usada antes de o Guia
 * virar compartilhado por cidade.
 */
@HiltViewModel
class TravelGuideEntryFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val travelGuideRepository: TravelGuideRepository,
    private val travelRepository: TravelRepository,
    private val travelDestinationRepository: TravelDestinationRepository,
    private val userPreferences: UserPreferences,
    private val cityRepository: CityRepository
) : ViewModel() {

    private val fixedCity: String? = savedStateHandle.get<String>(Screen.TravelGuideEntryForm.ARG_CITY)?.takeIf { it.isNotBlank() }
    private val fixedState: String? = savedStateHandle.get<String>(Screen.TravelGuideEntryForm.ARG_STATE)
    private val fixedCountry: String? = savedStateHandle.get<String>(Screen.TravelGuideEntryForm.ARG_COUNTRY)
    private val travelId: String? = savedStateHandle.get<String>(Screen.TravelGuideEntryForm.ARG_TRAVEL_ID)?.takeIf { it.isNotBlank() }
    private val entryId: String? = savedStateHandle.get<String>(Screen.TravelGuideEntryForm.ARG_ENTRY_ID)

    private val _uiState = MutableStateFlow(
        TravelGuideEntryFormUiState(
            isEditing = entryId != null,
            mode = if (entryId != null) TravelGuideEntryFormMode.VIEW else TravelGuideEntryFormMode.EDIT,
            cityName = fixedCity.orEmpty(),
            cityState = fixedState,
            cityCountryCode = fixedCountry
        )
    )
    val uiState: StateFlow<TravelGuideEntryFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // AJUSTE (padronização "Cidade, Estado, País"): resolve o nome completo
            // do país da cidade fixa (quando o registro já chega com cidade
            // definida via nav args) — sem isso a tela abriria sem país até o
            // usuário trocar de cidade.
            if (fixedCity != null) {
                val countryName = cityRepository.getCountryName(fixedCountry)
                _uiState.update { it.copy(cityCountryName = countryName) }
            }
            if (fixedCity == null && travelId != null) {
                val travel = travelRepository.getById(travelId)
                val extraDestinations = travelDestinationRepository.getByTravel(travelId).first()
                val candidates = buildList {
                    travel?.destinationCity?.let {
                        add(TravelGuideCityCandidate(it, travel.destinationState, travel.destinationCountryCode, cityRepository.getCountryName(travel.destinationCountryCode)))
                    }
                    extraDestinations.forEach {
                        add(TravelGuideCityCandidate(it.city, it.state, it.countryCode, cityRepository.getCountryName(it.countryCode)))
                    }
                }.distinctBy { it.cityKey }
                _uiState.update { it.copy(cityCandidates = candidates) }
                // AJUSTE 7: pre-select the trip's main destination (always first in
                // `candidates` — added before the extra destinations above) so the
                // city picker doesn't start empty; the user can still tap another
                // chip to override it, exactly like selectCity() already allows.
                candidates.firstOrNull()?.let { selectCity(it) }
            }

            val existing = entryId?.let { travelGuideRepository.getById(it) }
            if (existing != null) {
                _uiState.update {
                    it.copy(
                        name = existing.name,
                        category = existing.category,
                        address = existing.address.orEmpty(),
                        contact = existing.contact.orEmpty(),
                        phone = existing.phone.orEmpty(),
                        notes = existing.notes.orEmpty(),
                        loaded = true
                    )
                }
            } else {
                // AJUSTE (DDI só ao focar o campo Telefone): o campo começa vazio —
                // o DDI só é preenchido quando o usuário efetivamente tocar/entrar
                // no campo (ver onPhoneFieldFocused()), nunca automaticamente aqui.
                _uiState.update { it.copy(loaded = true) }
            }
        }
    }

    fun setName(value: String) = _uiState.update { it.copy(name = value) }

    fun setCategory(value: String?) = _uiState.update { it.copy(category = value) }

    fun setAddress(value: String) = _uiState.update { it.copy(address = value) }

    /** AJUSTE (Guia contextual à viagem): só chamado quando [TravelGuideEntryFormUiState.cityCandidates]
     *  não está vazio — escolhe a cidade do novo registro entre as cadastradas na viagem. */
    fun selectCity(candidate: TravelGuideCityCandidate) = _uiState.update {
        it.copy(cityName = candidate.city, cityState = candidate.state, cityCountryCode = candidate.country, cityCountryName = candidate.countryName)
    }

    fun setContact(value: String) = _uiState.update { it.copy(contact = value) }

    fun setPhone(value: String) = _uiState.update { it.copy(phone = value) }

    /**
     * AJUSTE (DDI só ao focar o campo Telefone): chamado quando o campo
     * Telefone ganha foco pela primeira vez. Só preenche o DDI se o campo
     * ainda estiver vazio — um telefone já digitado ou já carregado de um
     * registro existente nunca é sobrescrito.
     */
    fun onPhoneFieldFocused() {
        if (_uiState.value.phone.isNotBlank()) return
        viewModelScope.launch {
            val defaultDdi = defaultDialCodeForLanguage(userPreferences.appLanguage.first())
            _uiState.update { if (it.phone.isBlank()) it.copy(phone = defaultDdi) else it }
        }
    }

    fun setNotes(value: String) = _uiState.update { it.copy(notes = value) }

    fun markSaveAttempted() = _uiState.update { it.copy(saveAttempted = true) }

    /** AJUSTE (visualização/edição): só chamado pelo botão "Editar" da tela de
     *  visualização — nunca acontece sozinho ao abrir um registro existente. */
    fun enterEditMode() = _uiState.update { it.copy(mode = TravelGuideEntryFormMode.EDIT) }

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        if (!state.canSave) {
            markSaveAttempted()
            return
        }
        viewModelScope.launch {
            val id = entryId ?: UUID.randomUUID().toString()
            travelGuideRepository.save(
                TravelGuideEntryEntity(
                    id = id,
                    cityKey = travelGuideCityKey(state.cityName, state.cityState, state.cityCountryCode),
                    cityName = state.cityName,
                    cityState = state.cityState,
                    cityCountryCode = state.cityCountryCode,
                    name = state.name.trim(),
                    category = state.category,
                    address = state.address.trim().ifBlank { null },
                    contact = state.contact.trim().ifBlank { null },
                    // AJUSTE (Telefone): persistido sempre sem máscara (E.164 quando
                    // reconhecível) — a formatação de leitura acontece só na apresentação.
                    // AJUSTE (DDI isolado não é telefone): normalizePhoneForStorage
                    // devolve "" quando só o DDI foi preenchido (sem nenhum número
                    // depois) — o ifBlank final colapsa esse "" para null, mesma
                    // convenção de "não informado" já usada nos demais campos aqui.
                    phone = state.phone.trim().ifBlank { null }?.let { normalizePhoneForStorage(it) }?.ifBlank { null },
                    notes = state.notes.trim().ifBlank { null }
                )
            )
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val id = entryId ?: return
        viewModelScope.launch {
            travelGuideRepository.delete(id)
            onDeleted()
        }
    }
}
