package com.dantweet.loungeflightcontrol.ui.screens.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.PersonRepository
import com.dantweet.loungeflightcontrol.data.repository.PersonSaveResult
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.domain.util.PersonTripCounts
import com.dantweet.loungeflightcontrol.domain.util.personTripCounts
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Pessoa + suas contagens de viagens (mesma fonte do Perfil do Viajante — ver [personTripCounts]). */
data class PersonWithTrips(val person: PersonEntity, val counts: PersonTripCounts)

data class PeopleUiState(
    val owner: PersonEntity? = null,
    val active: List<PersonWithTrips> = emptyList(),
    val inactive: List<PersonWithTrips> = emptyList(),
    val loaded: Boolean = false
)

/**
 * Tela global de Pessoas (Configurações → Cadastros → Pessoas). Toda regra de
 * nome, exclusão e inativação vive em [PersonRepository]/[com.dantweet.loungeflightcontrol.data.local.dao.PersonDao]
 * — aqui só se organiza a lista e se repassam as ações da tela.
 */
@HiltViewModel
class PeopleViewModel @Inject constructor(
    private val personRepository: PersonRepository,
    private val travelRepository: TravelRepository,
    private val tripParticipantRepository: TripParticipantRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    // Reativo às três fontes (pessoas, viagens, vínculos): qualquer mudança de participantes ou de
    // datas recalcula as contagens, sem valor guardado.
    val uiState: StateFlow<PeopleUiState> = combine(
        personRepository.observeAll(),
        travelRepository.getAll(),
        tripParticipantRepository.observeAll()
    ) { people, travels, participants ->
        val counts = personTripCounts(travels, participants)
        val noTrips = PersonTripCounts(0, 0)
        val others = people.filter { !it.isOwner }
            .map { PersonWithTrips(it, counts[it.id] ?: noTrips) }
            .sortedBy { it.person.name.normalizeForSearch() }
        PeopleUiState(
            owner = people.firstOrNull { it.isOwner },
            active = others.filter { it.person.isActive },
            inactive = others.filter { !it.person.isActive },
            loaded = true
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PeopleUiState())

    init {
        // O nome do proprietário vem sempre de Configurações — garante pessoa e nome em dia.
        viewModelScope.launch { personRepository.syncOwnerName(userPreferences.nomeUsuario.first()) }
    }

    /** [id] nulo = nova pessoa; senão renomeia. O resultado orienta a mensagem de erro da tela. */
    fun save(id: String?, rawName: String, onResult: (PersonSaveResult) -> Unit) {
        viewModelScope.launch {
            onResult(if (id == null) personRepository.create(rawName) else personRepository.rename(id, rawName))
        }
    }

    fun setActive(id: String, active: Boolean) {
        viewModelScope.launch { personRepository.setActive(id, active) }
    }

    fun delete(id: String) {
        viewModelScope.launch { personRepository.deleteIfUnused(id) }
    }
}
