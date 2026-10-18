package com.dantweet.loungeflightcontrol.ui.screens.travel_guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideCitySummary
import com.dantweet.loungeflightcontrol.data.repository.CityRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelGuideRepository
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class TravelGuidesUiState(
    val cities: List<TravelGuideCitySummary> = emptyList(),
    // AJUSTE (padronização "Cidade, Estado, País"): TravelGuideCitySummary só
    // guarda cityCountryCode (2 letras); este mapa resolve o nome completo do
    // mesmo país já exibido em Viagem/Hospedagem/Sala VIP/Transporte — ver
    // CityRepository.getCountryName.
    val countryNamesByCode: Map<String, String> = emptyMap(),
    val loaded: Boolean = false
)

/**
 * AJUSTE (Guia de Viagem por cidade): tela geral — uma linha por cidade que
 * já possui ao menos um registro no Guia, em ordem alfabética. Reaproveita o
 * mesmo Flow reativo do Room (DISTINCT/GROUP BY em cityKey), então adicionar/
 * editar/excluir um registro em qualquer tela do Guia atualiza esta lista
 * automaticamente.
 */
@HiltViewModel
class TravelGuidesViewModel @Inject constructor(
    private val travelGuideRepository: TravelGuideRepository,
    private val cityRepository: CityRepository
) : ViewModel() {

    val uiState: StateFlow<TravelGuidesUiState> = travelGuideRepository.getCityGuides()
        .map { cities ->
            val countryNames = cities.mapNotNull { it.cityCountryCode }.distinct()
                .mapNotNull { code -> cityRepository.getCountryName(code)?.let { code to it } }
                .toMap()
            TravelGuidesUiState(
                cities = cities.sortedBy { it.cityName.normalizeForSearch() },
                countryNamesByCode = countryNames,
                loaded = true
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TravelGuidesUiState()
        )
}
