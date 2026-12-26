package com.dantweet.loungeflightcontrol.ui.screens.home

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelFlightCrossRef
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
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE (Salas para sua próxima viagem): validates that the Home "próxima
 * viagem" lounges row is now sourced from the next trip's flights (origin/
 * connection/destination airports) filtered by access, instead of favorites.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class HomeNextTripLoungesRobolectricTest {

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
        id = id,
        destinationCity = "City $id",
        startDate = start.format(DateTimeFormatter.ISO_LOCAL_DATE),
        endDate = end.format(DateTimeFormatter.ISO_LOCAL_DATE),
        createdAt = 0L
    )

    // Sempre no futuro: a seção usa o próximo voo ATIVO (NextTripResolver.nextFlight),
    // então uma data fixa deixaria estes testes inválidos assim que ela passasse.
    private fun flight(id: String, origin: String, destination: String, departure: String = "10:00") = FlightEntity(
        id = id,
        airlineIata = "LA",
        flightNumber = "LA1234",
        date = LocalDate.now().plusDays(3).toString(),
        originIata = origin,
        destinationIata = destination,
        departureTimeLocal = departure,
        isInternational = false,
        flightType = "IDA",
        createdAt = 0L
    )

    private fun sala(id: String, iata: String) = SalaVipEntity(
        id = id, nome = "Sala $id", codigoIATA = iata, cidade = "City"
    )

    /** Grants access to [salaId] via a fresh card+program+benefício chain. */
    private suspend fun grantAccess(programId: String, salaId: String, cardId: String) {
        db.programDao().insert(ProgramEntity(id = programId, name = programId, shortName = programId, colorHex = "#000000"))
        db.salaVipDao().insertCrossRef(SalaVipProgramaCrossRef(salaVipId = salaId, programaId = programId))
        db.cardDao().insert(
            CardEntity(id = cardId, name = cardId, bank = "Bank", network = "Visa", last4 = "1234", gradientStart = "#000", gradientEnd = "#000", accentColor = "#000")
        )
        db.beneficioDao().insert(
            BeneficioEntity(id = "$cardId-$programId", cardId = cardId, programId = programId, tipoBeneficio = "UNLIMITED", quantidadeAcessos = null, dataVencimento = null)
        )
    }

    @Test
    fun `shows accessible lounges only at the origin airport of the next flight`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.plusDays(3), today.plusDays(5)))
        flightRepository.save(flight("f1", "GRU", "MIA"))
        flightRepository.save(flight("f2", "MIA", "JFK", departure = "18:00"))
        travelRepository.linkFlight("t1", "f1")
        travelRepository.linkFlight("t1", "f2")

        db.salaVipDao().insertSala(sala("s_gru", "GRU"))
        db.salaVipDao().insertSala(sala("s_mia", "MIA"))
        db.salaVipDao().insertSala(sala("s_jfk", "JFK"))
        // Distinct card per grant: CardEntity uses REPLACE-on-conflict, and
        // BeneficioEntity cascades on card delete — reusing the same card id
        // across grantAccess() calls would have each REPLACE (delete+insert)
        // wipe out the previous grant's benefício. Distinct ids sidestep that
        // entirely (also more realistic: 3 separate cards, one per program).
        grantAccess("prog_gru", "s_gru", "card_gru")
        grantAccess("prog_mia", "s_mia", "card_mia")
        grantAccess("prog_jfk", "s_jfk", "card_jfk")

        val vm = viewModel()
        // Rodada 05: só o aeroporto de PARTIDA do próximo voo (f1, GRU→MIA) —
        // MIA (destino) e JFK (voo seguinte) não entram.
        val state = withTimeout(8_000) { vm.uiState.first { it.nextTripLounges.isNotEmpty() } }
        val ids = state.nextTripLounges.map { it.sala.sala.id }.toSet()
        assertEquals(setOf("s_gru"), ids)
    }

    @Test
    fun `a lounge without matching access is not shown`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.plusDays(3), today.plusDays(5)))
        flightRepository.save(flight("f1", "GRU", "MIA"))
        travelRepository.linkFlight("t1", "f1")

        db.salaVipDao().insertSala(sala("s_mia", "MIA"))
        // No card/program/benefício granted for this lounge's program.

        val vm = viewModel()
        val state = withTimeout(8_000) { vm.uiState.first { it.nextTripInfo != null } }
        assertTrue(state.nextTripLounges.isEmpty())
    }

    @Test
    fun `a lounge at the destination airport of the next flight is not shown`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.plusDays(3), today.plusDays(5)))
        // MIA is f1's destination and f2's origin — f2 is not the next flight yet.
        flightRepository.save(flight("f1", "GRU", "MIA"))
        flightRepository.save(flight("f2", "MIA", "JFK", departure = "18:00"))
        travelRepository.linkFlight("t1", "f1")
        travelRepository.linkFlight("t1", "f2")

        db.salaVipDao().insertSala(sala("s_gru", "GRU"))
        db.salaVipDao().insertSala(sala("s_mia", "MIA"))
        grantAccess("prog_gru", "s_gru", "card_gru")
        grantAccess("prog_mia", "s_mia", "card_mia")

        val vm = viewModel()
        val state = withTimeout(8_000) { vm.uiState.first { it.nextTripLounges.isNotEmpty() } }
        assertEquals(listOf("s_gru"), state.nextTripLounges.map { it.sala.sala.id })
    }

    @Test
    fun `a lounge at an airport unrelated to the next trip is not shown`() = runBlocking {
        val today = LocalDate.now()
        travelRepository.save(travel("t1", today.plusDays(3), today.plusDays(5)))
        flightRepository.save(flight("f1", "GRU", "MIA"))
        travelRepository.linkFlight("t1", "f1")

        db.salaVipDao().insertSala(sala("s_cgh", "CGH"))
        grantAccess("prog_cgh", "s_cgh", "card1")

        val vm = viewModel()
        val state = withTimeout(8_000) { vm.uiState.first { it.nextTripInfo != null } }
        assertTrue(state.nextTripLounges.isEmpty())
    }

    @Test
    fun `no next trip means no lounges shown`() = runBlocking {
        db.salaVipDao().insertSala(sala("s_gru", "GRU"))
        grantAccess("prog_gru", "s_gru", "card1")

        val vm = viewModel()
        // salasCount only reflects the real (DB-backed) emission once it lands —
        // the StateFlow's placeholder initialValue has salasCount == 0 too, so
        // waiting for it > 0 avoids reading that placeholder instead.
        val state = withTimeout(8_000) { vm.uiState.first { it.salasCount > 0 } }
        assertTrue(state.nextTripLounges.isEmpty())
    }
}
