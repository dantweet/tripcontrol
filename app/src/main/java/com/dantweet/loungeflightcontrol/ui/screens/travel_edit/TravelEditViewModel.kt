package com.dantweet.loungeflightcontrol.ui.screens.travel_edit

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.domain.model.TravelCategory
import com.dantweet.loungeflightcontrol.domain.model.toTravelCategories
import com.dantweet.loungeflightcontrol.domain.model.toTravelCategoriesString
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.notifications.FlightNotificationManager
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class DestinationDraft(
    val localId: String = UUID.randomUUID().toString(),
    val city: String = "",
    val state: String? = null,
    val stateCountry: String = "",
    val countryCode: String? = null
)

/** AJUSTE (Viajantes): [isOwner] só é true para o participante-proprietário do app
 *  (nomeUsuario) — nunca removível, ver [TravelEditViewModel.removeParticipant]. */
data class ParticipantDraft(
    val localId: String = UUID.randomUUID().toString(),
    val name: String = "",
    val isOwner: Boolean = false
)

data class TravelEditUiState(
    val isEditing: Boolean = false,
    val name: String = "",
    val destinationCity: String = "",
    val destinationState: String? = null,
    val stateCountry: String = "",
    val destinationCountryCode: String? = null,
    val startDate: String = "",
    val endDate: String = "",
    val description: String = "",
    val categories: Set<TravelCategory> = emptySet(),
    val extraDestinations: List<DestinationDraft> = emptyList(),
    val participants: List<ParticipantDraft> = emptyList(),
    val newParticipantName: String = "",
    val loaded: Boolean = false,
    val dirty: Boolean = false
) {
    // AJUSTE (cidade obrigatória): ao menos uma cidade — a principal OU
    // qualquer destino adicional — precisa ter sido efetivamente selecionada
    // pelo CitySelector (onSelect), nunca texto livre.
    val hasAnyCitySelected: Boolean
        get() = destinationCity.isNotBlank() || extraDestinations.any { it.city.isNotBlank() }
    val canSave: Boolean
        get() = startDate.isNotBlank() && endDate.isNotBlank() && (endDate >= startDate) && hasAnyCitySelected
    val hasUnsavedChanges: Boolean get() = loaded && dirty
}

@HiltViewModel
class TravelEditViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val travelRepository: TravelRepository,
    private val travelDestinationRepository: TravelDestinationRepository,
    private val tripParticipantRepository: TripParticipantRepository,
    private val userPreferences: UserPreferences,
    private val notificationManager: FlightNotificationManager
) : ViewModel() {

    private val travelId: String? = savedStateHandle.get<String>(Screen.TravelEdit.ARG)
    // AJUSTE (Duplicar viagem): só é lido quando travelId é nulo — a tela nunca
    // entra em modo de edição por causa deste argumento, só pré-preenche um
    // cadastro NOVO com dados de outra viagem.
    private val duplicateFromId: String? = savedStateHandle.get<String>(Screen.TravelEdit.ARG_DUPLICATE_FROM)
    private var existing: TravelEntity? = null

    private val _uiState = MutableStateFlow(
        TravelEditUiState(isEditing = travelId != null)
    )
    val uiState: StateFlow<TravelEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val current = travelId?.let { travelRepository.getById(it) }
            existing = current
            if (current != null) {
                val destinations = travelDestinationRepository.getByTravel(current.id).first()
                // AJUSTE (Viajantes): viagem existente — carrega os viajantes já
                // persistidos (proprietário sempre presente, ver DatabaseSeeder/
                // BackupManager para viagens antigas/restauradas).
                val participants = tripParticipantRepository.getByTripList(current.id)
                _uiState.update {
                    it.copy(
                        isEditing = true,
                        name = current.name.orEmpty(),
                        destinationCity = current.destinationCity,
                        destinationState = current.destinationState,
                        stateCountry = current.stateCountry.orEmpty(),
                        destinationCountryCode = current.destinationCountryCode,
                        startDate = current.startDate,
                        endDate = current.endDate,
                        description = current.description.orEmpty(),
                        categories = current.categories.toTravelCategories().toSet(),
                        extraDestinations = destinations.map { d ->
                            DestinationDraft(
                                localId = d.id,
                                city = d.city,
                                state = d.state,
                                stateCountry = d.stateCountry.orEmpty(),
                                countryCode = d.countryCode
                            )
                        },
                        participants = participants.map { p -> ParticipantDraft(localId = p.id, name = p.name, isOwner = p.isOwner) },
                        loaded = true
                    )
                }
            } else {
                // AJUSTE (Duplicar viagem): "existing" permanece nulo de propósito —
                // mesmo pré-preenchendo os campos abaixo, save() ainda gera um ID
                // novo e cria uma viagem independente; a viagem original nunca é
                // tocada. Se a viagem de origem não existir mais, cai no mesmo
                // estado de "nova viagem em branco" do else abaixo.
                val duplicateSource = duplicateFromId?.let { travelRepository.getById(it) }
                if (duplicateSource != null) {
                    val sourceDestinations = travelDestinationRepository.getByTravel(duplicateSource.id).first()
                    val sourceParticipants = tripParticipantRepository.getByTripList(duplicateSource.id)
                    val originalTitle = duplicateSource.name?.takeIf { it.isNotBlank() } ?: duplicateSource.destinationCity
                    _uiState.update {
                        it.copy(
                            isEditing = false,
                            name = context.getString(R.string.travel_duplicate_name_prefix, originalTitle),
                            destinationCity = duplicateSource.destinationCity,
                            destinationState = duplicateSource.destinationState,
                            stateCountry = duplicateSource.stateCountry.orEmpty(),
                            destinationCountryCode = duplicateSource.destinationCountryCode,
                            // AJUSTE (Duplicar viagem): datas NUNCA copiadas — a
                            // duplicação é um modelo para uma viagem nova, não uma
                            // cópia pronta da viagem original.
                            startDate = "",
                            endDate = "",
                            description = duplicateSource.description.orEmpty(),
                            categories = duplicateSource.categories.toTravelCategories().toSet(),
                            extraDestinations = sourceDestinations.map { d ->
                                DestinationDraft(
                                    city = d.city,
                                    state = d.state,
                                    stateCountry = d.stateCountry.orEmpty(),
                                    countryCode = d.countryCode
                                )
                            },
                            participants = sourceParticipants.map { p -> ParticipantDraft(name = p.name, isOwner = p.isOwner) },
                            loaded = true
                        )
                    }
                } else {
                    // AJUSTE (Viajantes): nova viagem — o proprietário do app já entra
                    // automaticamente como viajante, identificado por isOwner (nunca pelo
                    // nome), a partir do nomeUsuario atual de Configurações.
                    val ownerName = userPreferences.nomeUsuario.first()
                    _uiState.update {
                        it.copy(
                            participants = listOf(ParticipantDraft(name = ownerName, isOwner = true)),
                            loaded = true
                        )
                    }
                }
            }
        }
    }

    fun setName(value: String) = _uiState.update { it.copy(name = value, dirty = true) }

    fun selectDestinationCity(city: CityEntity) = _uiState.update {
        it.copy(
            destinationCity = city.city,
            destinationState = city.state,
            stateCountry = city.country,
            destinationCountryCode = city.countryCode,
            dirty = true
        )
    }

    fun clearDestinationCity() = _uiState.update {
        it.copy(destinationCity = "", destinationState = null, stateCountry = "", destinationCountryCode = null, dirty = true)
    }

    fun setStartDate(value: String) = _uiState.update { it.copy(startDate = value, dirty = true) }
    fun setEndDate(value: String) = _uiState.update { it.copy(endDate = value, dirty = true) }
    fun setDescription(value: String) = _uiState.update { it.copy(description = value, dirty = true) }
    fun toggleCategory(category: TravelCategory) = _uiState.update {
        val updated = if (category in it.categories) it.categories - category else it.categories + category
        it.copy(categories = updated, dirty = true)
    }

    fun addDestination() = _uiState.update {
        it.copy(extraDestinations = it.extraDestinations + DestinationDraft(), dirty = true)
    }

    fun removeDestination(localId: String) = _uiState.update {
        it.copy(extraDestinations = it.extraDestinations.filterNot { d -> d.localId == localId }, dirty = true)
    }

    fun setNewParticipantName(value: String) = _uiState.update { it.copy(newParticipantName = value) }

    /** AJUSTE (Viajantes): "+ Adicionar pessoa" — cada viajante ganha seu próprio
     *  id (nunca o nome como identificador). Nome em branco é ignorado. */
    fun addParticipant() = _uiState.update {
        val name = it.newParticipantName.trim()
        if (name.isBlank()) return@update it
        it.copy(
            participants = it.participants + ParticipantDraft(name = name),
            newParticipantName = "",
            dirty = true
        )
    }

    /** AJUSTE (Viajantes) — REGRA ABSOLUTA: o proprietário nunca pode ser removido,
     *  mesmo por engano — esta função ignora silenciosamente uma tentativa de
     *  remover o participante com isOwner = true. */
    fun removeParticipant(localId: String) = _uiState.update {
        val target = it.participants.firstOrNull { p -> p.localId == localId }
        if (target == null || target.isOwner) return@update it
        it.copy(participants = it.participants.filterNot { p -> p.localId == localId }, dirty = true)
    }

    fun selectExtraDestinationCity(localId: String, city: CityEntity) = _uiState.update {
        it.copy(
            extraDestinations = it.extraDestinations.map { d ->
                if (d.localId == localId) {
                    d.copy(city = city.city, state = city.state, stateCountry = city.country, countryCode = city.countryCode)
                } else d
            },
            dirty = true
        )
    }

    fun clearExtraDestinationCity(localId: String) = _uiState.update {
        it.copy(
            extraDestinations = it.extraDestinations.map { d ->
                if (d.localId == localId) d.copy(city = "", state = null, stateCountry = "", countryCode = null) else d
            },
            dirty = true
        )
    }

    fun save(onSaved: (String) -> Unit) {
        val state = _uiState.value
        if (!state.canSave) return
        viewModelScope.launch {
            val id = existing?.id ?: UUID.randomUUID().toString()
            val entity = TravelEntity(
                id = id,
                name = state.name.trim().ifBlank { null },
                destinationCity = state.destinationCity.trim(),
                stateCountry = state.stateCountry.trim().ifBlank { null },
                destinationState = state.destinationState,
                destinationCountryCode = state.destinationCountryCode,
                startDate = state.startDate,
                endDate = state.endDate,
                description = state.description.trim().ifBlank { null },
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                categories = state.categories.toTravelCategoriesString()
            )
            if (existing != null) {
                travelRepository.update(entity)
            } else {
                travelRepository.save(entity)
            }
            travelDestinationRepository.replaceForTravel(
                id,
                state.extraDestinations
                    .filter { it.city.isNotBlank() }
                    .mapIndexed { index, d ->
                        TravelDestinationEntity(
                            id = d.localId,
                            travelId = id,
                            city = d.city.trim(),
                            stateCountry = d.stateCountry.trim().ifBlank { null },
                            state = d.state,
                            countryCode = d.countryCode,
                            order = index
                        )
                    }
            )
            // AJUSTE (Viajantes): mesmo padrão de replace-on-save já usado acima para
            // extraDestinations. A guarda contra remover o proprietário existe em
            // dois níveis: aqui (removeParticipant nunca tira isOwner=true do draft)
            // e na própria query de dados (TripParticipantDao.deleteRemoved só apaga
            // isOwner = 0), então mesmo um estado inconsistente nunca apagaria o
            // proprietário no banco.
            tripParticipantRepository.replaceForTravel(
                id,
                state.participants.map { p ->
                    TripParticipantEntity(id = p.localId, tripId = id, name = p.name.trim(), isOwner = p.isOwner)
                }
            )
            existing = entity

            // "Prepare as malas": always cancel + reschedule against the just-saved
            // dates/destination — covers both a brand-new trip and an edited one
            // (date/destination change) with a single code path, same pattern
            // already used for flight alerts on save.
            notificationManager.cancelBagsAlertForTravel(id)
            // AJUSTE ("Prepare as malas" com estado/UF): mesmo formatador de
            // localização já usado em todo o app (Cidade, UF, País).
            val mainDestination = formatCityStateCountry(entity.destinationCity, entity.destinationState, entity.stateCountry)
            notificationManager.scheduleBagsAlertForTravel(entity, mainDestination)

            onSaved(id)
        }
    }
}
