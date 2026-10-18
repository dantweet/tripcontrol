package com.dantweet.loungeflightcontrol.ui.screens.traveler_profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelCarRentalRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelLodgingRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelOtherTransportRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.domain.model.TravelerProfileUiState
import com.dantweet.loungeflightcontrol.domain.util.buildTravelerProfile
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightWithAirline
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Loads once per screen open (not a live dashboard) — a snapshot of all
 * historical stats is computed a single time from the existing repositories,
 * avoiding both a >5-flow `combine()` and any new reactive DAO query.
 */
@HiltViewModel
class TravelerProfileViewModel @Inject constructor(
    private val travelRepository: TravelRepository,
    private val travelDestinationRepository: TravelDestinationRepository,
    private val flightRepository: FlightRepository,
    private val airlineRepository: AirlineRepository,
    private val travelLodgingRepository: TravelLodgingRepository,
    private val travelCarRentalRepository: TravelCarRentalRepository,
    private val travelOtherTransportRepository: TravelOtherTransportRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TravelerProfileUiState())
    val uiState: StateFlow<TravelerProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val travels = travelRepository.getAllList()
            val destinations = travelDestinationRepository.getAllList()
            val flights = flightRepository.getAllList()
            val airlines = airlineRepository.getAllList()
            val airlineMap = airlines.associateBy { it.iata }
            val flightsWithAirline = flights.map { FlightWithAirline(it, airlineMap[it.airlineIata]) }
            val lodgings = travelLodgingRepository.getAllList()
            val carRentals = travelCarRentalRepository.getAllList()
            // "Meios Próprios" (category "OWN") reuses this same table but is a
            // separate, unrelated feature — excluded here so it doesn't affect
            // the pre-existing "Outros transportes" stats in this screen.
            val otherTransports = travelOtherTransportRepository.getAllList().filter { it.category != "OWN" }
            val crossRefs = travelRepository.getAllCrossRefs()

            _uiState.value = buildTravelerProfile(
                travels = travels,
                destinations = destinations,
                flights = flightsWithAirline,
                lodgings = lodgings,
                carRentals = carRentals,
                otherTransports = otherTransports,
                crossRefs = crossRefs
            )
        }
    }
}
