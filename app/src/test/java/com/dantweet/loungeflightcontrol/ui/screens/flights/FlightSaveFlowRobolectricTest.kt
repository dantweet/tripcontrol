package com.dantweet.loungeflightcontrol.ui.screens.flights

import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.Job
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
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE (salvar voo e adicionar volta/conexão): validates the 3-option
 * "Salvar Voo" flow at the ViewModel level — each option's autofill for the
 * next flight, that saving never depends on what happens next, and that
 * every flight remains an individually persisted record (no grouping entity).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class FlightSaveFlowRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var flightRepository: FlightRepository
    private lateinit var viewModel: FlightsViewModel

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.airlineDao().insert(AirlineEntity(iata = "LA", name = "LATAM", checkinNacionalHours = 2, checkinInternacionalHours = 3))

        flightRepository = FlightRepository(db.flightDao())
        val userPreferences = UserPreferences(context)
        viewModel = FlightsViewModel(
            flightRepository = flightRepository,
            airlineRepository = AirlineRepository(db.airlineDao(), userPreferences),
            travelRepository = TravelRepository(db.travelDao()),
            notificationManager = FlightNotificationManager(context),
            flightApiPreferences = FlightApiPreferences(context)
        )
    }

    // AJUSTE (Rodada 12, auditoria Q06): limpeza robusta — o Main é sempre restaurado e o banco
    // só é fechado se chegou a ser aberto; trabalhos pendentes do ViewModel são encerrados antes.
    @After
    fun tearDown() {
        try {
            if (::viewModel.isInitialized) viewModel.viewModelScope.coroutineContext[Job]?.cancelChildren()
            if (::db.isInitialized) db.close()
        } finally {
            Dispatchers.resetMain()
        }
    }

    /** Fills the outbound form and waits for uiState's shared combine to pick it
     *  up — this both starts the WhileSubscribed(5s) sharing (so later `.first{}`
     *  calls in the same test observe real transitions) and confirms the fields
     *  landed before saving. */
    private suspend fun fillOutboundForm(origin: String = "GRU", destination: String = "MIA") {
        viewModel.openAddForm()
        viewModel.setAirline("LA")
        viewModel.setDate("2026-09-01")
        viewModel.setFlightNumberSuffix("1234")
        viewModel.setLocator("ABC123")
        viewModel.setOrigin(origin)
        viewModel.setDestination(destination)
        viewModel.setDepartureTime("10:00")
        viewModel.uiState.first { it.form.selectedAirlineIata == "LA" && it.form.destinationIata == destination }
    }

    @Test
    fun `save and exit persists the flight and clears the form`() = runBlocking {
        fillOutboundForm()
        viewModel.saveFlight(SaveFlightAction.EXIT)
        val state = viewModel.uiState.first { it.form.selectedAirlineIata.isBlank() }

        val saved = flightRepository.getAllList()
        assertEquals(1, saved.size)
        assertEquals(FlightType.IDA.name, saved.single().flightType)
        assertEquals(null, state.form.editingFlightId)
    }

    @Test
    fun `save and add return saves the outbound flight and pre-fills a swapped return form`() = runBlocking {
        fillOutboundForm(origin = "GRU", destination = "MIA")
        viewModel.saveFlight(SaveFlightAction.ADD_RETURN)
        val state = viewModel.uiState.first { it.form.flightType == FlightType.VOLTA }

        val saved = flightRepository.getAllList()
        assertEquals(1, saved.size)
        assertEquals("MIA", saved.single().destinationIata)

        val form = state.form
        assertEquals("LA", form.selectedAirlineIata)
        assertEquals("ABC123", form.locator)
        assertEquals("MIA", form.originIata)
        assertEquals("GRU", form.destinationIata)
        assertEquals(null, form.editingFlightId)
    }

    @Test
    fun `save and add connection saves the flight and pre-fills a blank-destination connection form`() = runBlocking {
        fillOutboundForm(origin = "GRU", destination = "MIA")
        viewModel.saveFlight(SaveFlightAction.ADD_CONNECTION)
        val state = viewModel.uiState.first { it.form.flightType == FlightType.CONEXAO }

        assertEquals(1, flightRepository.getAllList().size)

        val form = state.form
        assertEquals("LA", form.selectedAirlineIata)
        assertEquals("ABC123", form.locator)
        assertEquals("2026-09-01", form.date)
        assertEquals("MIA", form.originIata)
        assertEquals("", form.destinationIata)
    }

    @Test
    fun `add connection pre-fills the same date as the previous flight, but the user can still change it`() = runBlocking {
        fillOutboundForm(origin = "GRU", destination = "MIA")
        viewModel.saveFlight(SaveFlightAction.ADD_CONNECTION)
        val state = viewModel.uiState.first { it.form.flightType == FlightType.CONEXAO }
        assertEquals("2026-09-01", state.form.date)

        // Not locked/mandatory — a plain initial value the user can still edit.
        viewModel.setDate("2026-09-02")
        val updated = viewModel.uiState.first { it.form.date == "2026-09-02" }
        assertEquals("2026-09-02", updated.form.date)
    }

    @Test
    fun `add return does not pre-fill the date when the flight has no linked trip`() = runBlocking {
        fillOutboundForm(origin = "GRU", destination = "MIA")
        viewModel.saveFlight(SaveFlightAction.ADD_RETURN)
        val state = viewModel.uiState.first { it.form.flightType == FlightType.VOLTA }

        assertEquals("", state.form.date)
    }

    // ── AJUSTE (data do voo de volta) ───────────────────────────────

    /** Same as [fillOutboundForm] but opened as if from within a trip — mirrors
     *  TravelDetailScreen's `flightsViewModel.openAddForm(it.startDate, travelStartDate = it.startDate, travelEndDate = it.endDate)`. */
    private suspend fun fillOutboundFormLinkedToTrip(
        origin: String = "GRU",
        destination: String = "MIA",
        travelStartDate: String = "2026-09-01",
        travelEndDate: String = "2026-09-10"
    ) {
        viewModel.openAddForm(initialDate = travelStartDate, travelStartDate = travelStartDate, travelEndDate = travelEndDate)
        viewModel.setAirline("LA")
        viewModel.setDate(travelStartDate)
        viewModel.setFlightNumberSuffix("1234")
        viewModel.setLocator("ABC123")
        viewModel.setOrigin(origin)
        viewModel.setDestination(destination)
        viewModel.setDepartureTime("10:00")
        viewModel.uiState.first { it.form.selectedAirlineIata == "LA" && it.form.destinationIata == destination }
    }

    @Test
    fun `add return pre-fills the date with the trip's end date when the outbound flight is linked to a trip`() = runBlocking {
        fillOutboundFormLinkedToTrip(origin = "GRU", destination = "MIA", travelStartDate = "2026-09-01", travelEndDate = "2026-09-10")

        viewModel.saveFlight(SaveFlightAction.ADD_RETURN)
        val state = viewModel.uiState.first { it.form.flightType == FlightType.VOLTA }

        // The just-saved outbound flight went through the exact same persistence
        // path as any other save (no special-casing for the linked-trip scenario).
        val saved = flightRepository.getAllList().single()
        assertEquals("2026-09-01", saved.date)
        assertEquals("MIA", saved.destinationIata)

        val form = state.form
        assertEquals("2026-09-10", form.date)
        assertEquals("MIA", form.originIata)
        assertEquals("GRU", form.destinationIata)
        assertEquals("LA", form.selectedAirlineIata)
        assertEquals("ABC123", form.locator)
        assertEquals(FlightType.VOLTA, form.flightType)
    }

    @Test
    fun `add return keeps the trip period so the pre-filled return date still validates against it`() = runBlocking {
        fillOutboundFormLinkedToTrip(travelStartDate = "2026-09-01", travelEndDate = "2026-09-10")
        viewModel.saveFlight(SaveFlightAction.ADD_RETURN)
        val state = viewModel.uiState.first { it.form.flightType == FlightType.VOLTA }

        assertEquals("2026-09-10", state.form.date)
        assertTrue(state.form.dateInTravelRange)
    }

    @Test
    fun `continuing a connection with add connection chains origin from the last flight`() = runBlocking {
        fillOutboundForm(origin = "GRU", destination = "MIA")
        viewModel.saveFlight(SaveFlightAction.ADD_CONNECTION)
        viewModel.uiState.first { it.form.flightType == FlightType.CONEXAO && it.form.originIata == "MIA" }

        // Date is already pre-filled with the previous flight's date (AJUSTE 2)
        // and reset here just to demonstrate the user can still change it freely.
        viewModel.setDate("2026-09-01")
        viewModel.setDestination("JFK")
        viewModel.setDepartureTime("14:00")
        viewModel.saveFlight(SaveFlightAction.ADD_CONNECTION)
        val state = viewModel.uiState.first { it.form.flightType == FlightType.CONEXAO && it.form.originIata == "JFK" }

        assertEquals(2, flightRepository.getAllList().size)
        assertEquals("", state.form.destinationIata)
    }

    @Test
    fun `continuing a connection with add return swaps origin and destination of the last flight`() = runBlocking {
        fillOutboundForm(origin = "GRU", destination = "MIA")
        viewModel.saveFlight(SaveFlightAction.ADD_CONNECTION)
        viewModel.uiState.first { it.form.flightType == FlightType.CONEXAO && it.form.originIata == "MIA" }

        viewModel.setDate("2026-09-01")
        viewModel.setDestination("JFK")
        viewModel.setDepartureTime("14:00")
        viewModel.saveFlight(SaveFlightAction.ADD_RETURN)
        val state = viewModel.uiState.first { it.form.flightType == FlightType.VOLTA }

        assertEquals("JFK", state.form.originIata)
        assertEquals("MIA", state.form.destinationIata)
    }

    @Test
    fun `cancelling the return form leaves the previously saved outbound flight intact`() = runBlocking {
        fillOutboundForm(origin = "GRU", destination = "MIA")
        viewModel.saveFlight(SaveFlightAction.ADD_RETURN)
        viewModel.uiState.first { it.form.flightType == FlightType.VOLTA }

        // Abandon the pre-filled return form without saving it.
        viewModel.dismissForm()
        viewModel.uiState.first { it.form.selectedAirlineIata.isBlank() }

        val saved = flightRepository.getAllList()
        assertEquals(1, saved.size)
        assertEquals(FlightType.IDA.name, saved.single().flightType)
    }

    @Test
    fun `each flight is saved as an independent record with no grouping entity`() = runBlocking {
        fillOutboundForm(origin = "GRU", destination = "MIA")
        viewModel.saveFlight(SaveFlightAction.ADD_RETURN)
        viewModel.uiState.first { it.form.flightType == FlightType.VOLTA }

        viewModel.setDate("2026-09-01")
        viewModel.setDepartureTime("18:00")
        viewModel.saveFlight(SaveFlightAction.EXIT)
        viewModel.uiState.first { it.form.selectedAirlineIata.isBlank() }

        val saved = flightRepository.getAllList()
        assertEquals(2, saved.size)
        // No shared/parent id between them, and each is independently deletable.
        assertTrue(saved[0].id != saved[1].id)
        flightRepository.delete(saved[0].id)
        assertEquals(1, flightRepository.getAllList().size)
    }

    // ── AJUSTE (conexão após volta) ─────────────────────────────────

    @Test
    fun `add connection after a return flight reuses the same generalized flow as after an outbound flight`() = runBlocking {
        // Register the return flight directly (as if it were the flight the user
        // is currently registering), not via the ida-then-volta chain — the
        // point is that ADD_CONNECTION only ever looks at "the flight that was
        // just saved", regardless of its type.
        fillOutboundForm(origin = "BSB", destination = "GIG")
        viewModel.setFlightType(FlightType.VOLTA)
        viewModel.uiState.first { it.form.flightType == FlightType.VOLTA }

        viewModel.saveFlight(SaveFlightAction.ADD_CONNECTION)
        val state = viewModel.uiState.first { it.form.flightType == FlightType.CONEXAO }

        val savedReturn = flightRepository.getAllList().single()
        assertEquals(FlightType.VOLTA.name, savedReturn.flightType)
        assertEquals("GIG", savedReturn.destinationIata)
        assertEquals("2026-09-01", savedReturn.date)

        val form = state.form
        // 4.1 — same internal date value as the just-saved return, untouched.
        assertEquals("2026-09-01", form.date)
        // 4.2 — origin is the IATA of the return's destination.
        assertEquals("GIG", form.originIata)
        assertEquals("", form.destinationIata)
        assertEquals("LA", form.selectedAirlineIata)
        assertEquals("ABC123", form.locator)
    }

    @Test
    fun `add connection after an outbound flight is unaffected by the return-flight extension`() = runBlocking {
        fillOutboundForm(origin = "GRU", destination = "MIA")
        viewModel.saveFlight(SaveFlightAction.ADD_CONNECTION)
        val state = viewModel.uiState.first { it.form.flightType == FlightType.CONEXAO }

        assertEquals("2026-09-01", state.form.date)
        assertEquals("MIA", state.form.originIata)
        assertEquals("", state.form.destinationIata)
    }

    @Test
    fun `editing a flight preserves the fields the form does not edit`() = runBlocking {
        val original = FlightEntity(
            id = "flight-1",
            airlineIata = "LA",
            flightNumber = "LA1234",
            date = "2026-09-01",
            originIata = "GRU",
            destinationIata = "MIA",
            departureTimeLocal = "10:00",
            isInternational = true,
            flightType = FlightType.IDA.name,
            createdAt = 1234L,
            hiddenFromActive = true,
            linkedExpenseId = "expense-1"
        )
        flightRepository.save(original)

        viewModel.openEditForm(original)
        viewModel.setSeat("12A")
        viewModel.uiState.first { it.form.seat == "12A" }
        val finished = async(start = CoroutineStart.UNDISPATCHED) {
            withTimeout(5_000) { viewModel.flightOperationFinishedEvents.first() }
        }
        viewModel.saveFlight(SaveFlightAction.EXIT)
        val emitted = finished.await().single()

        val saved = flightRepository.getById("flight-1")
        assertEquals("12A", saved?.seat)
        assertEquals("the expense link must survive an edit", "expense-1", saved?.linkedExpenseId)
        assertEquals(1234L, saved?.createdAt)
        assertEquals("a hidden flight stays hidden when edited", true, saved?.hiddenFromActive)
        // TravelDetailViewModel.resolveFlightExpenseAction reads the link from this event.
        assertEquals("expense-1", emitted.linkedExpenseId)
    }

    // AJUSTE (Rodada 07): Portão só automático — novo voo sai sem portão, "N/A" antigo
    // aparece em branco e salvar o formulário mantém o portão que as notificações gravaram.
    @Test
    fun `gate starts blank, legacy N A shows blank and editing keeps the stored gate`() = runBlocking {
        fillOutboundForm()
        viewModel.saveFlight(SaveFlightAction.EXIT)
        viewModel.uiState.first { it.form.selectedAirlineIata.isBlank() }
        val saved = flightRepository.getAllList().single()
        assertEquals(null, saved.gate)

        flightRepository.updateGate(saved.id, "N/A")
        viewModel.openEditForm(flightRepository.getById(saved.id)!!)
        assertEquals("", viewModel.uiState.first { it.form.editingFlightId == saved.id }.form.gate)
        viewModel.saveFlight(SaveFlightAction.EXIT)
        viewModel.uiState.first { it.form.editingFlightId == null }
        assertEquals("N/A legado passa a ser vazio", null, flightRepository.getById(saved.id)!!.gate)

        viewModel.openEditForm(flightRepository.getById(saved.id)!!)
        viewModel.uiState.first { it.form.editingFlightId == saved.id }
        // Consulta da notificação grava o portão enquanto o formulário está aberto.
        flightRepository.updateGate(saved.id, "12")
        viewModel.saveFlight(SaveFlightAction.EXIT)
        viewModel.uiState.first { it.form.editingFlightId == null }
        assertEquals("12", flightRepository.getById(saved.id)!!.gate)
    }
}
