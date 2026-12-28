package com.dantweet.loungeflightcontrol.round12

import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.notifications.FlightNotificationManager
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightFormState
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightsViewModel
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightType
import com.dantweet.loungeflightcontrol.ui.screens.flights.SaveFlightAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Rodada 12 (B20, B15): alterações não salvas por foto inicial e horário real. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class Round12FlightFormRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var viewModel: FlightsViewModel

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        db.airlineDao().insert(AirlineEntity(iata = "LA", name = "LATAM", checkinNacionalHours = 2, checkinInternacionalHours = 3))
        viewModel = FlightsViewModel(
            flightRepository = FlightRepository(db.flightDao()),
            airlineRepository = AirlineRepository(db.airlineDao(), UserPreferences(context)),
            travelRepository = TravelRepository(db.travelDao()),
            notificationManager = FlightNotificationManager(context),
            flightApiPreferences = FlightApiPreferences(context)
        )
    }

    @After
    fun tearDown() {
        try {
            if (::viewModel.isInitialized) viewModel.viewModelScope.coroutineContext[Job]?.cancelChildren()
            if (::db.isInitialized) db.close()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private suspend fun formWhere(pred: (FlightFormState) -> Boolean): FlightFormState =
        withTimeout(5_000) { viewModel.uiState.first { pred(it.form) }.form }

    @Test
    fun `form opened with a pre-filled date is not unsaved, a seat-only change is`() = runBlocking {
        viewModel.openAddForm(initialDate = "2026-09-01")
        assertFalse(formWhere { it.date == "2026-09-01" }.hasUnsavedChanges)
        viewModel.setSeat("12A")
        assertTrue(formWhere { it.seat == "12A" }.hasUnsavedChanges)
    }

    @Test
    fun `pre-filled return form is not unsaved until the user changes something`() = runBlocking {
        viewModel.openAddForm()
        viewModel.setAirline("LA")
        viewModel.setDate("2026-09-01")
        viewModel.setFlightNumberSuffix("1234")
        viewModel.setOrigin("GRU")
        viewModel.setDestination("MIA")
        viewModel.setDepartureTime("10:00")
        formWhere { it.departureTime == "10:00" }
        viewModel.saveFlight(SaveFlightAction.ADD_RETURN)
        assertFalse(formWhere { it.flightType == FlightType.VOLTA }.hasUnsavedChanges)
        viewModel.setDepartureTime("18:00")
        assertTrue(formWhere { it.departureTime == "18:00" }.hasUnsavedChanges)
    }

    @Test
    fun `impossible time like 25-90 blocks saving`() = runBlocking {
        viewModel.openAddForm()
        viewModel.setAirline("LA")
        viewModel.setDate("2026-09-01")
        viewModel.setOrigin("GRU")
        viewModel.setDestination("MIA")
        viewModel.setDepartureTime("25:90")
        assertFalse(formWhere { it.departureTime == "25:90" }.canSave)
        viewModel.setDepartureTime("10:00")
        assertTrue(formWhere { it.departureTime == "10:00" }.canSave)
        viewModel.setArrivalTime("24:61")
        assertFalse(formWhere { it.arrivalTime == "24:61" }.canSave)
    }
}
