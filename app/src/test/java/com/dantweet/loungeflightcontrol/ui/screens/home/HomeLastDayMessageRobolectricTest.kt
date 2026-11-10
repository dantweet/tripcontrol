package com.dantweet.loungeflightcontrol.ui.screens.home

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelCarRentalRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelLodgingRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelOtherTransportRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightType
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE (mensagem do último dia com voo de volta): validates when the
 * "Hoje é seu último dia..." message (NextTripPhase.LAST_DAY) disappears —
 * at the linked VOLTA flight's departure instant when one exists, or only
 * when the date rolls over otherwise. Times are built relative to the real
 * current instant (`LocalTime.now()`), not a fixed clock, since
 * `FlightEntity.hasDeparted()` reads `System.currentTimeMillis()` directly
 * and isn't injectable — the same approach the production code itself uses.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class HomeLastDayMessageRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var travelRepository: TravelRepository
    private lateinit var flightRepository: FlightRepository

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        travelRepository = TravelRepository(db.travelDao())
        flightRepository = FlightRepository(db.flightDao())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        db.close()
    }

    private fun viewModel(): HomeViewModel {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val userPreferences = UserPreferences(context)
        return HomeViewModel(
            salaRepository = SalaVipRepository(db.salaVipDao()),
            cardRepository = CardRepository(db.cardDao()),
            beneficioRepository = BeneficioRepository(db.beneficioDao()),
            flightRepository = flightRepository,
            airlineRepository = AirlineRepository(db.airlineDao(), userPreferences),
            travelRepository = travelRepository,
            travelLodgingRepository = TravelLodgingRepository(db.travelLodgingDao()),
            travelDestinationRepository = TravelDestinationRepository(db.travelDestinationDao()),
            travelCarRentalRepository = TravelCarRentalRepository(db.travelCarRentalDao()),
            travelOtherTransportRepository = TravelOtherTransportRepository(db.travelOtherTransportDao()),
            userPreferences = userPreferences
        )
    }

    private fun travel(id: String, start: LocalDate, end: LocalDate) = TravelEntity(
        id = id, destinationCity = "Caldas Novas", destinationState = "GO",
        startDate = start.format(DateTimeFormatter.ISO_LOCAL_DATE),
        endDate = end.format(DateTimeFormatter.ISO_LOCAL_DATE),
        createdAt = 0L
    )

    private fun returnFlight(id: String, date: LocalDate, departure: LocalTime) = FlightEntity(
        id = id, airlineIata = "G3", flightNumber = "G31794", date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
        originIata = "CLV", destinationIata = "BSB", departureTimeLocal = departure.format(DateTimeFormatter.ofPattern("HH:mm")),
        isInternational = false, flightType = FlightType.VOLTA.name, createdAt = 0L
    )

    @Test
    fun `last day without a linked return flight shows the goodbye message all day`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.minusDays(5), today))
        val vm = viewModel()

        val info = vm.uiState.first { it.nextTripInfo != null }.nextTripInfo!!
        assertEquals(NextTripPhase.LAST_DAY, info.phase)
    }

    @Test
    fun `last day with a return flight still shows the goodbye message before departure`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.minusDays(5), today))
        val flight = returnFlight("f1", today, LocalTime.now().plusHours(2))
        flightRepository.save(flight)
        travelRepository.linkFlight("t1", "f1")
        val vm = viewModel()

        val info = vm.uiState.first { it.nextTripInfo != null }.nextTripInfo!!
        assertEquals(NextTripPhase.LAST_DAY, info.phase)
    }

    @Test
    fun `once the return flight has departed the goodbye message disappears`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.minusDays(5), today))
        // Departed 1 minute ago.
        val flight = returnFlight("f1", today, LocalTime.now().minusMinutes(1))
        flightRepository.save(flight)
        travelRepository.linkFlight("t1", "f1")
        val vm = viewModel()

        // Regra atual (HomeViewModel, "desaparecimento com voo de volta"): depois que
        // o voo de volta decola, a viagem deixa de ser candidata — a mensagem some
        // de vez, não vira o texto genérico de viagem em andamento. travelsCount
        // sinaliza que o estado já foi calculado com a viagem carregada.
        val state = vm.uiState.first { it.travelsCount == 1 }
        assertEquals(null, state.nextTripInfo)
    }

    @Test
    fun `a connection-type flight linked to the trip is never treated as the return flight`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.minusDays(5), today))
        val connection = returnFlight("f1", today, LocalTime.now().minusMinutes(1)).copy(flightType = FlightType.CONEXAO.name)
        flightRepository.save(connection)
        travelRepository.linkFlight("t1", "f1")
        val vm = viewModel()

        // No VOLTA-type flight linked -> old rule applies: shown all day,
        // regardless of the (irrelevant) connection flight's own time.
        val info = vm.uiState.first { it.nextTripInfo != null }.nextTripInfo!!
        assertEquals(NextTripPhase.LAST_DAY, info.phase)
    }

    @Test
    fun `the day before the last day is unaffected by a same-trip return flight`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.minusDays(5), today.plusDays(1)))
        val flight = returnFlight("f1", today.plusDays(1), LocalTime.now().minusMinutes(1))
        flightRepository.save(flight)
        travelRepository.linkFlight("t1", "f1")
        val vm = viewModel()

        val info = vm.uiState.first { it.nextTripInfo != null }.nextTripInfo!!
        assertEquals(NextTripPhase.ONGOING, info.phase)
    }

    @Test
    fun `an earlier departed connection before the true VOLTA leg does not hide the message early`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.minusDays(5), today))
        // A connection leg that already departed...
        val connection = returnFlight("f1", today, LocalTime.now().minusMinutes(30)).copy(flightType = FlightType.CONEXAO.name)
        // ...but the actual VOLTA leg (the one that matters) hasn't departed yet.
        val volta = returnFlight("f2", today, LocalTime.now().plusHours(1))
        flightRepository.save(connection)
        flightRepository.save(volta)
        travelRepository.linkFlight("t1", "f1")
        travelRepository.linkFlight("t1", "f2")
        val vm = viewModel()

        val info = vm.uiState.first { it.nextTripInfo != null }.nextTripInfo!!
        assertEquals(NextTripPhase.LAST_DAY, info.phase)
    }
}
