package com.dantweet.loungeflightcontrol.ui.screens.flight_settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.notifications.AlarmReconciler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FlightSettingsUiState(
    val airlines: List<AirlineEntity> = emptyList(),
    val editingAirline: AirlineEntity? = null,
    val showAirlineForm: Boolean = false
)

@HiltViewModel
class FlightSettingsViewModel @Inject constructor(
    private val airlineRepository: AirlineRepository,
    private val flightRepository: FlightRepository,
    private val userPreferences: UserPreferences,
    private val alarmReconciler: AlarmReconciler
) : ViewModel() {

    private val _extra = MutableStateFlow(
        Pair<AirlineEntity?, Boolean>(null, false) // editingAirline, showForm
    )

    val uiState: StateFlow<FlightSettingsUiState> = combine(
        airlineRepository.getAll(),
        _extra
    ) { airlines, (editingAirline, showForm) ->
        FlightSettingsUiState(
            airlines = airlines,
            editingAirline = editingAirline,
            showAirlineForm = showForm
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FlightSettingsUiState()
    )

    fun openAirlineForm(airline: AirlineEntity? = null) {
        _extra.update { Pair(airline, true) }
    }

    fun dismissAirlineForm() {
        _extra.update { Pair(null, false) }
    }

    fun saveAirline(airline: AirlineEntity) {
        viewModelScope.launch {
            val isNew = _extra.value.first == null
            val entity = if (isNew) {
                val maxOrder = airlineRepository.getAllList().maxOfOrNull { it.sortOrder } ?: 0
                airline.copy(sortOrder = maxOrder + 1)
            } else {
                airline.copy(sortOrder = _extra.value.first?.sortOrder ?: airline.sortOrder)
            }
            airlineRepository.save(entity)
            dismissAirlineForm()
            // As horas de check-in definem o horário do alerta "Check-in aberto" dos
            // voos já cadastrados desta companhia — reagenda agora, em vez de só na
            // próxima abertura do app.
            alarmReconciler.rescheduleAll()
        }
    }

    /** Used to warn the user, before deleting a custom airline, how many flights
     *  reference it — deletion is never blocked, only informed (see AJUSTE 5.1):
     *  those flights keep working normally but fall back to showing the IATA
     *  code instead of the custom airline name/check-in link. */
    suspend fun countFlightsForAirline(iata: String): Int = flightRepository.countByAirline(iata)

    fun deleteAirline(iata: String) {
        viewModelScope.launch { airlineRepository.delete(iata) }
    }

    fun moveAirlineUp(iata: String) {
        viewModelScope.launch {
            val airlines = airlineRepository.getAllList().toMutableList()
            val idx = airlines.indexOfFirst { it.iata == iata }
            if (idx <= 0) return@launch
            val tmp = airlines[idx]; airlines[idx] = airlines[idx - 1]; airlines[idx - 1] = tmp
            airlines.forEachIndexed { i, a -> airlineRepository.update(a.copy(sortOrder = i + 1)) }
            userPreferences.setAirlinesOrderCustomized(true)
        }
    }

    fun moveAirlineDown(iata: String) {
        viewModelScope.launch {
            val airlines = airlineRepository.getAllList().toMutableList()
            val idx = airlines.indexOfFirst { it.iata == iata }
            if (idx < 0 || idx >= airlines.lastIndex) return@launch
            val tmp = airlines[idx]; airlines[idx] = airlines[idx + 1]; airlines[idx + 1] = tmp
            airlines.forEachIndexed { i, a -> airlineRepository.update(a.copy(sortOrder = i + 1)) }
            userPreferences.setAirlinesOrderCustomized(true)
        }
    }
}
