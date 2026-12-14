package com.dantweet.loungeflightcontrol.ui.screens.home

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE (mensagem de próxima viagem): validates the "próxima viagem" info row's
 * phase selection — vários dias antes, véspera, dia da viagem e durante o
 * período — and that the destination now carries "Cidade, UF".
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class HomeNextTripMessageRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var travelRepository: TravelRepository

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        travelRepository = TravelRepository(db.travelDao())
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
            flightRepository = FlightRepository(db.flightDao()),
            airlineRepository = AirlineRepository(db.airlineDao(), userPreferences),
            travelRepository = travelRepository,
            travelLodgingRepository = TravelLodgingRepository(db.travelLodgingDao()),
            travelDestinationRepository = TravelDestinationRepository(db.travelDestinationDao()),
            travelCarRentalRepository = TravelCarRentalRepository(db.travelCarRentalDao()),
            travelOtherTransportRepository = TravelOtherTransportRepository(db.travelOtherTransportDao()),
            userPreferences = userPreferences
        )
    }

    private fun travel(id: String, start: LocalDate, end: LocalDate, city: String = "São Luís", state: String? = "Maranhão") =
        TravelEntity(
            id = id,
            destinationCity = city,
            destinationState = state,
            startDate = start.format(DateTimeFormatter.ISO_LOCAL_DATE),
            endDate = end.format(DateTimeFormatter.ISO_LOCAL_DATE),
            createdAt = 0L
        )

    @Test
    fun `several days before the trip keeps the countdown phase and shows City, UF`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.plusDays(5), today.plusDays(10)))
        val vm = viewModel()

        val info = vm.uiState.first { it.nextTripInfo != null }.nextTripInfo!!
        assertEquals(NextTripPhase.UPCOMING, info.phase)
        assertEquals(5L, info.daysUntil)
        assertEquals("São Luís, MA", info.city)
    }

    @Test
    fun `the day before the trip is the TOMORROW phase`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.plusDays(1), today.plusDays(3)))
        val vm = viewModel()

        val info = vm.uiState.first { it.nextTripInfo != null }.nextTripInfo!!
        assertEquals(NextTripPhase.TOMORROW, info.phase)
    }

    @Test
    fun `the start date itself is the TODAY phase`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today, today.plusDays(2)))
        val vm = viewModel()

        val info = vm.uiState.first { it.nextTripInfo != null }.nextTripInfo!!
        assertEquals(NextTripPhase.TODAY, info.phase)
    }

    @Test
    fun `a date within the travel period (after start, up to end) is the ONGOING phase`() = runBlocking {
        val today = LocalDate.now()
        // Same worked example as the spec: travel spans 2 days before today through
        // 1 day after today — today is strictly after start and before/equal to end.
        travelRepository.save(travel("t1", today.minusDays(1), today.plusDays(1)))
        val vm = viewModel()

        val info = vm.uiState.first { it.nextTripInfo != null }.nextTripInfo!!
        assertEquals(NextTripPhase.ONGOING, info.phase)
        assertEquals("São Luís, MA", info.city)
    }

    @Test
    fun `an ongoing trip takes priority over a later upcoming trip`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("ongoing", today.minusDays(1), today.plusDays(2), city = "Recife", state = "Pernambuco"))
        travelRepository.save(travel("future", today.plusDays(10), today.plusDays(15)))
        val vm = viewModel()

        val info = vm.uiState.first { it.nextTripInfo != null }.nextTripInfo!!
        assertEquals("ongoing", info.travelId)
        assertEquals(NextTripPhase.ONGOING, info.phase)
    }

    @Test
    fun `a travel with no destinationState still shows just the city, no dangling comma`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.plusDays(3), today.plusDays(5), city = "Paris", state = null))
        val vm = viewModel()

        val info = vm.uiState.first { it.nextTripInfo != null }.nextTripInfo!!
        assertEquals("Paris", info.city)
    }

    @Test
    fun `no travels means no next trip info`() = runBlocking {
        val vm = viewModel()
        // onboardingState only becomes NO_CARD once the real (DB-backed) combine
        // emission lands — the StateFlow's placeholder initialValue is NONE — so
        // waiting for it avoids reading that placeholder instead of the real state.
        val state = vm.uiState.first { it.onboardingState == HomeOnboardingState.NO_CARD }
        assertNull(state.nextTripInfo)
    }

    // AJUSTE (Viagens ativas na Home): o card conta só viagens em andamento e futuras
    // (termina hoje ainda é ativa); concluídas ficam de fora.
    @Test
    fun `home travels card counts only active trips`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("past", today.minusDays(20), today.minusDays(10)))
        travelRepository.save(travel("ended_yesterday", today.minusDays(5), today.minusDays(1)))
        travelRepository.save(travel("ends_today", today.minusDays(3), today))
        travelRepository.save(travel("future", today.plusDays(5), today.plusDays(10)))
        val vm = viewModel()
        val state = vm.uiState.first { it.nextTripInfo != null }
        assertEquals(2, state.travelsCount)
    }
}
