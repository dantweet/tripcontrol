package com.dantweet.loungeflightcontrol.ui.screens.travels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import javax.inject.Inject

private val exactDateQueryFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val exactDateQueryPattern = Regex("""\d{2}/\d{2}/\d{4}""")

/**
 * AJUSTE (busca por data exata): DD/MM/AAAA typed into the existing free-text
 * search field is interpreted as a reference date, not text — null for
 * anything else (including a syntactically-shaped but invalid date).
 */
private fun String.toExactDateOrNull(): LocalDate? {
    if (!exactDateQueryPattern.matches(this)) return null
    return try {
        LocalDate.parse(this, exactDateQueryFormatter)
    } catch (e: DateTimeParseException) {
        null
    }
}

data class TravelListItem(
    val id: String,
    val title: String,
    val destinationCity: String,
    val stateCountry: String?,
    val destinationState: String?,
    val startDate: String,
    val endDate: String,
    val extraDestinationCities: List<String> = emptyList(),
    val extraDestinationStates: List<String> = emptyList(),
    val extraDestinationCountries: List<String> = emptyList(),
    // AJUSTE (bandeiras dos países no card de Viagens): códigos ISO (ex.: "BR"),
    // na ordem real de cadastro das cidades — destino principal primeiro, depois
    // os destinos extras ordenados por `order` (nunca pela ordem bruta do banco,
    // que [TravelDestinationRepository.getAll] não garante). Cidades sem código
    // de país estruturado (cadastradas antes do seletor de cidade existir) são
    // simplesmente omitidas desta lista — nunca uma bandeira adivinhada.
    val destinationCountryCodesInOrder: List<String> = emptyList()
)

data class TravelsUiState(
    val query: String = "",
    val upcomingTravels: List<TravelListItem> = emptyList(),
    val pastTravels: List<TravelListItem> = emptyList(),
    // True when the user has any trip at all, regardless of the current search —
    // distinguishes "nothing cadastrado yet" from "search matched nothing".
    val hasAnyTravels: Boolean = false,
    // AJUSTE (contador de viagens): total cadastrado (passadas + em andamento +
    // futuras), independente da busca — mostrado abaixo do título da tela.
    val totalCount: Int = 0
) {
    val isEmpty: Boolean get() = upcomingTravels.isEmpty() && pastTravels.isEmpty()
}

@HiltViewModel
class TravelsViewModel @Inject constructor(
    private val travelRepository: TravelRepository,
    private val travelDestinationRepository: TravelDestinationRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")

    val uiState: StateFlow<TravelsUiState> = combine(
        travelRepository.getAll(),
        travelDestinationRepository.getAll(),
        _query
    ) { travels, destinations, query ->
        val today = LocalDate.now().toString()
        val destinationsByTravel = destinations.groupBy { it.travelId }
        val items = travels.map { it.toListItem(destinationsByTravel[it.id].orEmpty()) }

        val normalizedQuery = query.normalizeForSearch()
        val exactDateQuery = query.trim().toExactDateOrNull()
        val filtered = if (exactDateQuery != null) {
            items.filter { item ->
                val start = LocalDate.parse(item.startDate)
                val end = LocalDate.parse(item.endDate)
                !exactDateQuery.isBefore(start) && !exactDateQuery.isAfter(end)
            }
        } else if (normalizedQuery.isBlank()) {
            items
        } else {
            items.filter { item ->
                item.title.normalizeForSearch().contains(normalizedQuery) ||
                    item.destinationCity.normalizeForSearch().contains(normalizedQuery) ||
                    item.stateCountry.orEmpty().normalizeForSearch().contains(normalizedQuery) ||
                    item.destinationState.orEmpty().normalizeForSearch().contains(normalizedQuery) ||
                    item.extraDestinationCities.any { it.normalizeForSearch().contains(normalizedQuery) } ||
                    item.extraDestinationStates.any { it.normalizeForSearch().contains(normalizedQuery) } ||
                    item.extraDestinationCountries.any { it.normalizeForSearch().contains(normalizedQuery) } ||
                    // Ano: bate tanto pela data da viagem (ano de início ou término)
                    // quanto pelo nome, caso o usuário tenha incluído o ano no título
                    // (ex.: "Férias 2014" mesmo que a viagem em si não seja de 2014).
                    item.startDate.take(4).contains(normalizedQuery) ||
                    item.endDate.take(4).contains(normalizedQuery)
            }
        }
        val (past, upcoming) = filtered.partition { it.endDate < today }
        TravelsUiState(
            query = query,
            // Nearest trip first — future/ongoing sorted by start date ascending.
            upcomingTravels = upcoming.sortedBy { it.startDate },
            // Most recently finished trip first.
            pastTravels = past.sortedByDescending { it.endDate },
            hasAnyTravels = travels.isNotEmpty(),
            totalCount = travels.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TravelsUiState()
    )

    fun setQuery(value: String) {
        _query.value = value
    }
}

private fun TravelEntity.toListItem(extraDestinations: List<TravelDestinationEntity>) = TravelListItem(
    id = id,
    title = name?.takeIf { it.isNotBlank() } ?: destinationCity,
    destinationCity = destinationCity,
    stateCountry = stateCountry,
    destinationState = destinationState,
    startDate = startDate,
    endDate = endDate,
    extraDestinationCities = extraDestinations.map { it.city },
    extraDestinationStates = extraDestinations.mapNotNull { it.state },
    extraDestinationCountries = extraDestinations.mapNotNull { it.stateCountry },
    destinationCountryCodesInOrder = buildList {
        destinationCountryCode?.takeIf { it.isNotBlank() }?.let { add(it) }
        extraDestinations.sortedBy { it.order }.forEach { destination ->
            destination.countryCode?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
    }
)
