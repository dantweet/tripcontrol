package com.dantweet.loungeflightcontrol.ui.screens.travel_detail

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelLodgingEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.AutocompleteRepository
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelCarRentalRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelLodgingRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelOtherTransportRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.notifications.FlightNotificationManager
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE 1 (confirmação de exclusão com despesa vinculada): valida, no nível
 * de ViewModel/Room, a lógica que a UI (TravelDetailScreen) usa para decidir
 * entre "excluir/registrar despesa nova" e "atualizar despesa existente".
 *
 * A confirmação em si (o AlertDialog) vive inteiramente em TravelDetailScreen.kt
 * — mesma limitação técnica objetiva já documentada em
 * SalaEditFocusFieldsRobolectricTest.kt: `androidx.compose.ui:ui-test-junit4`
 * (createComposeRule) só está no androidTest (instrumentado) deste projeto,
 * não em testImplementation, então um teste Robolectric (JVM) não pode abrir
 * ou tocar nos botões do diálogo. O que É totalmente coberto aqui é a lógica
 * de dados por trás de cada decisão do diálogo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class TravelDetailDeleteAndReopenRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var lodgingRepository: TravelLodgingRepository
    private lateinit var viewModel: TravelDetailViewModel
    private val tripId = "trip_delete_reopen"
    private val ownerId = "owner_delete_reopen"

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val travelRepository = TravelRepository(db.travelDao())
        val flightRepository = FlightRepository(db.flightDao())
        val userPreferences = UserPreferences(context)
        val airlineRepository = AirlineRepository(db.airlineDao(), userPreferences)
        val otherTransportRepository = TravelOtherTransportRepository(db.travelOtherTransportDao())
        lodgingRepository = TravelLodgingRepository(db.travelLodgingDao())
        val carRentalRepository = TravelCarRentalRepository(db.travelCarRentalDao())
        val travelDestinationRepository = TravelDestinationRepository(db.travelDestinationDao())
        val tripParticipantRepository = TripParticipantRepository(db.tripParticipantDao())
        val autocompleteRepository = AutocompleteRepository(
            db.autocompleteDao(), travelRepository, travelDestinationRepository,
            lodgingRepository, carRentalRepository, otherTransportRepository
        )
        val notificationManager = FlightNotificationManager(context)
        expenseRepository = ExpenseRepository(db, db.expenseDao(), db.expenseShareDao(), db.settlementDao(), db.flightDao(), db.travelLodgingDao(), db.travelCarRentalDao(), db.travelOtherTransportDao())

        travelRepository.save(
            TravelEntity(id = tripId, destinationCity = "Bonito", destinationState = "MS", startDate = "2026-11-01", endDate = "2026-11-05", createdAt = 0L)
        )

        viewModel = TravelDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Screen.TravelDetail.ARG to tripId)),
            travelRepository = travelRepository,
            flightRepository = flightRepository,
            airlineRepository = airlineRepository,
            otherTransportRepository = otherTransportRepository,
            lodgingRepository = lodgingRepository,
            carRentalRepository = carRentalRepository,
            travelDestinationRepository = travelDestinationRepository,
            tripParticipantRepository = tripParticipantRepository,
            autocompleteRepository = autocompleteRepository,
            notificationManager = notificationManager,
            expenseRepository = expenseRepository
        )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private suspend fun saveClosableExpense() {
        expenseRepository.save(
            ExpenseEntity(
                id = "exp1", tripId = tripId, description = "Hospedagem", amountMinor = 100_000L,
                currency = "BRL", date = "2026-11-01", paidByParticipantId = ownerId, paidByName = "Daniel"
            ),
            listOf(ExpenseShareEntity(id = "s1", expenseId = "exp1", participantId = ownerId, participantName = "Daniel", amountMinor = 100_000L))
        )
    }

    // ── AJUSTE (vínculo Valor Pago → Despesas): Create vs. Update ─────────

    @Test
    fun `linkedExpenseExists is false when the record has no linked expense`() = runBlocking {
        assertFalse(viewModel.linkedExpenseExists(null))
    }

    @Test
    fun `linkedExpenseExists is true right after the linked expense is created`() = runBlocking {
        saveClosableExpense()
        assertTrue(viewModel.linkedExpenseExists("exp1"))
    }

    @Test
    fun `linkedExpenseExists is false (self-healing) when the linked expense was deleted independently`() = runBlocking {
        saveClosableExpense()
        expenseRepository.delete("exp1")

        assertFalse(viewModel.linkedExpenseExists("exp1"))
    }

    // ── AJUSTE 1: exclusão com despesa vinculada ──────────────────────────

    @Test
    fun `deleting the lodging while keeping the linked expense preserves it in Despesas`() = runBlocking {
        val lodging = TravelLodgingEntity(
            id = "lodging1", travelId = tripId, type = "HOTEL", name = "Pousada Lírios do Campo",
            checkInDate = "2026-11-01", checkOutDate = "2026-11-03", createdAt = 0L,
            paidAmountMinor = 100_000L, paidCurrency = "BRL", linkedExpenseId = "exp1"
        )
        lodgingRepository.save(lodging)
        saveClosableExpense()

        // "Excluir só o registro" — preserva a despesa vinculada.
        lodgingRepository.delete(lodging.id)

        assertNull(lodgingRepository.getById(lodging.id))
        assertTrue(expenseRepository.getByTripList(tripId).any { it.id == "exp1" })
    }

    @Test
    fun `deleting the lodging together with the linked expense removes both`() = runBlocking {
        val lodging = TravelLodgingEntity(
            id = "lodging2", travelId = tripId, type = "HOTEL", name = "Pousada Lírios do Campo",
            checkInDate = "2026-11-01", checkOutDate = "2026-11-03", createdAt = 0L,
            paidAmountMinor = 100_000L, paidCurrency = "BRL", linkedExpenseId = "exp1"
        )
        lodgingRepository.save(lodging)
        saveClosableExpense()

        // "Excluir tudo" — remove o registro original e a despesa vinculada.
        lodgingRepository.delete(lodging.id)
        viewModel.deleteLinkedExpense("exp1")

        assertNull(lodgingRepository.getById(lodging.id))
        assertFalse(expenseRepository.getByTripList(tripId).any { it.id == "exp1" })
    }

    @Test
    fun `deleting a lodging with no linked expense never touches Despesas`() = runBlocking {
        val lodging = TravelLodgingEntity(
            id = "lodging3", travelId = tripId, type = "HOTEL", name = "Hostel Sem Valor Pago",
            checkInDate = "2026-11-01", checkOutDate = "2026-11-03", createdAt = 0L
        )
        lodgingRepository.save(lodging)
        saveClosableExpense() // despesa não relacionada, não deve ser afetada

        lodgingRepository.delete(lodging.id)

        assertNull(lodgingRepository.getById(lodging.id))
        assertTrue(expenseRepository.getByTripList(tripId).any { it.id == "exp1" })
    }
}
