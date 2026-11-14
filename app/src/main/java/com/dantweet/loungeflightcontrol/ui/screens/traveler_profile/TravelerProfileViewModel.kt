package com.dantweet.loungeflightcontrol.ui.screens.traveler_profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.PersonRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelCarRentalRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelLodgingRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelOtherTransportRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.domain.model.TravelerProfileUiState
import com.dantweet.loungeflightcontrol.domain.util.buildTravelerProfile
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightWithAirline
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Snapshot of all historical stats computed from the existing repositories. It is recomputed
 * whenever viagens, vínculos de viajantes or pessoas change (observed below), so the companions
 * stats never lag behind edits made to a trip's participants; the heavy reads themselves stay
 * one-shot, avoiding a >5-flow `combine()`.
 */
@HiltViewModel
class TravelerProfileViewModel @Inject constructor(
    private val travelRepository: TravelRepository,
    private val travelDestinationRepository: TravelDestinationRepository,
    private val flightRepository: FlightRepository,
    private val airlineRepository: AirlineRepository,
    private val travelLodgingRepository: TravelLodgingRepository,
    private val travelCarRentalRepository: TravelCarRentalRepository,
    private val travelOtherTransportRepository: TravelOtherTransportRepository,
    private val tripParticipantRepository: TripParticipantRepository,
    private val personRepository: PersonRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TravelerProfileUiState())
    val uiState: StateFlow<TravelerProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                travelRepository.getAll(),
                tripParticipantRepository.observeAll(),
                personRepository.observeAll()
            ) { _, _, _ -> }.collectLatest { _uiState.value = loadProfile() }
        }
    }

    private suspend fun loadProfile(): TravelerProfileUiState {
        run {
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

            return buildTravelerProfile(
                travels = travels,
                destinations = destinations,
                flights = flightsWithAirline,
                lodgings = lodgings,
                carRentals = carRentals,
                otherTransports = otherTransports,
                crossRefs = crossRefs,
                participants = tripParticipantRepository.getAllList(),
                people = personRepository.getAllList()
            )
        }
    }
}
