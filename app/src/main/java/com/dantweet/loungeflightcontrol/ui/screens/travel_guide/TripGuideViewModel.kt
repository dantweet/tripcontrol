package com.dantweet.loungeflightcontrol.ui.screens.travel_guide

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideEntryEntity
import com.dantweet.loungeflightcontrol.data.local.entity.travelGuideCityKey
import com.dantweet.loungeflightcontrol.data.repository.CityRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelGuideRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Um grupo de registros do Guia pertencentes à mesma cidade, dentro da lista
 *  contextual de uma viagem. */
data class TripGuideCityGroup(
    val cityKey: String,
    val cityName: String,
    val cityState: String?,
    val cityCountryCode: String?,
    val entries: List<TravelGuideEntryEntity>
)

data class TripGuideUiState(
    val groups: List<TripGuideCityGroup> = emptyList(),
    // AJUSTE (padronização "Cidade, Estado, País"): ver TravelGuidesUiState.countryNamesByCode.
    val countryNamesByCode: Map<String, String> = emptyMap(),
    val loaded: Boolean = false
)

/**
 * AJUSTE (Guia contextual à viagem): junta os registros do Guia de TODAS as
 * cidades cadastradas nesta viagem (destino principal + destinos extras) —
 * reaproveita o mesmo Guia compartilhado por cidade (TravelGuideRepository.
 * getByCityKey), só combinando o resultado de mais de uma cidade em vez de
 * uma só. Não é uma base de dados paralela: cada grupo aqui é exatamente o
 * mesmo Guia que apareceria abrindo aquela cidade a partir do acesso global
 * (TravelGuides -> TravelGuide).
 */
@HiltViewModel
class TripGuideViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val travelRepository: TravelRepository,
    private val travelDestinationRepository: TravelDestinationRepository,
    private val travelGuideRepository: TravelGuideRepository,
    private val cityRepository: CityRepository
) : ViewModel() {

    val travelId: String = requireNotNull(savedStateHandle.get<String>(Screen.TripGuide.ARG_TRAVEL_ID))

    val uiState: StateFlow<TripGuideUiState> = flow {
        val travel = travelRepository.getById(travelId)
        val extraDestinations = travelDestinationRepository.getByTravel(travelId).first()
        data class City(val name: String, val state: String?, val country: String?) {
            val key: String get() = travelGuideCityKey(name, state, country)
        }
        val cities = buildList {
            travel?.destinationCity?.let { add(City(it, travel.destinationState, travel.destinationCountryCode)) }
            extraDestinations.forEach { add(City(it.city, it.state, it.countryCode)) }
        }.distinctBy { it.key }

        val groupsFlow = if (cities.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(cities.map { travelGuideRepository.getByCityKey(it.key) }) { entriesByCity ->
                cities.mapIndexed { index, city ->
                    TripGuideCityGroup(
                        cityKey = city.key,
                        cityName = city.name,
                        cityState = city.state,
                        cityCountryCode = city.country,
                        entries = entriesByCity[index].sortedBy { it.name.normalizeForSearch() }
                    )
                }.filter { it.entries.isNotEmpty() }
                    .sortedBy { it.cityName.normalizeForSearch() }
            }
        }
        emitAll(groupsFlow)
    }.map { groups ->
        val countryNames = groups.mapNotNull { it.cityCountryCode }.distinct()
            .mapNotNull { code -> cityRepository.getCountryName(code)?.let { code to it } }
            .toMap()
        TripGuideUiState(groups = groups, countryNamesByCode = countryNames, loaded = true)
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TripGuideUiState()
        )
}
