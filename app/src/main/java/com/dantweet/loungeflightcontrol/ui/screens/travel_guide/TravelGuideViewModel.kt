package com.dantweet.loungeflightcontrol.ui.screens.travel_guide

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideEntryEntity
import com.dantweet.loungeflightcontrol.data.local.entity.travelGuideCityKey
import com.dantweet.loungeflightcontrol.data.repository.CityRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelGuideRepository
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TravelGuideUiState(
    val cityName: String = "",
    val cityState: String? = null,
    // AJUSTE (padronização "Cidade, Estado, País"): nome completo do país
    // resolvido a partir do countryCode (ver CityRepository.getCountryName) —
    // o ARG_COUNTRY de navegação só carrega o código de 2 letras.
    val cityCountryName: String? = null,
    val entries: List<TravelGuideEntryEntity> = emptyList(),
    val loaded: Boolean = false
)

/**
 * AJUSTE (Guia de Viagem por cidade): lista os registros de UMA cidade
 * (identificada por [cityKey], derivado de city/state/country — os mesmos
 * três argumentos de navegação já usados em Screen.TravelGuide) —
 * compartilhados por toda viagem para o mesmo destino, nunca mais
 * escopados a uma única viagem (`travelId`).
 */
@HiltViewModel
class TravelGuideViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val travelGuideRepository: TravelGuideRepository,
    private val cityRepository: CityRepository
) : ViewModel() {

    val city: String = requireNotNull(savedStateHandle.get<String>(Screen.TravelGuide.ARG_CITY))
    val state: String? = savedStateHandle.get<String>(Screen.TravelGuide.ARG_STATE)
    val country: String? = savedStateHandle.get<String>(Screen.TravelGuide.ARG_COUNTRY)
    private val cityKey: String = travelGuideCityKey(city, state, country)

    val uiState: StateFlow<TravelGuideUiState> = combine(
        travelGuideRepository.getByCityKey(cityKey),
        flow { emit(cityRepository.getCountryName(country)) }
    ) { entries, countryName ->
        // AJUSTE (ordenação alfabética): sempre por Nome — o Flow do Room já
        // reemite após adicionar/editar/excluir, então a ordenação é reaplicada
        // automaticamente a cada mudança, sem nenhum estado extra.
        TravelGuideUiState(
            cityName = city,
            cityState = state,
            cityCountryName = countryName,
            entries = entries.sortedBy { it.name.normalizeForSearch() },
            loaded = true
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TravelGuideUiState(cityName = city, cityState = state)
        )

    fun deleteEntry(id: String) {
        viewModelScope.launch { travelGuideRepository.delete(id) }
    }
}
