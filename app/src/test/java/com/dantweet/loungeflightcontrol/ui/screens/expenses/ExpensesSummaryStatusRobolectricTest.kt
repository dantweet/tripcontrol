package com.dantweet.loungeflightcontrol.ui.screens.expenses

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.usecase.PaymentStatus
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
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
 * AJUSTE 7 (separar despesa de status de acerto): os indicadores de status
 * (✓ pago / ! parcial / ? pendente) para "Devem a você"/"Você deve" agora
 * refletem diretamente `ExpenseShareEntity.isPaid` das parcelas envolvendo o
 * usuário — não dependem mais de "Fechar e calcular despesas"/SettlementEntity.
 * Os VALORES numéricos do resumo (owedToYouByCurrency/youOweByCurrency) nunca
 * mudam com o status de pagamento — só o indicador visual reflete isso.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ExpensesSummaryStatusRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var tripParticipantRepository: TripParticipantRepository
    private val tripId = "trip_status"
    private val ownerId = "owner_status"
    private val otherId = "other_status"
    private val thirdId = "third_status"

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        expenseRepository = ExpenseRepository(db, db.expenseDao(), db.expenseShareDao(), db.settlementDao(), db.flightDao(), db.travelLodgingDao(), db.travelCarRentalDao(), db.travelOtherTransportDao())
        tripParticipantRepository = TripParticipantRepository(db.tripParticipantDao())

        db.travelDao().insert(
            TravelEntity(id = tripId, destinationCity = "Ouro Preto", destinationState = "MG", startDate = "2026-12-01", endDate = "2026-12-05", createdAt = 0L)
        )
        tripParticipantRepository.insertAll(
            listOf(
                TripParticipantEntity(id = ownerId, tripId = tripId, name = "Daniel", isOwner = true),
                TripParticipantEntity(id = otherId, tripId = tripId, name = "Igor", isOwner = false)
            )
        )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun viewModel(): ExpensesViewModel = ExpensesViewModel(
        savedStateHandle = SavedStateHandle(mapOf(Screen.Expenses.ARG to tripId)),
        expenseRepository = expenseRepository,
        tripParticipantRepository = tripParticipantRepository,
        userPreferences = UserPreferences(ApplicationProvider.getApplicationContext())
    )

    private suspend fun ownerPaysForOther(amountMinor: Long) {
        expenseRepository.save(
            ExpenseEntity(
                id = "exp1", tripId = tripId, description = "Jantar", amountMinor = amountMinor,
                currency = ExpenseCurrency.BRL.code, date = "2026-12-02", paidByParticipantId = ownerId, paidByName = "Daniel"
            ),
            listOf(ExpenseShareEntity(id = "s1", expenseId = "exp1", participantId = otherId, participantName = "Igor", amountMinor = amountMinor))
        )
    }

    @Test
    fun `share not yet marked as paid shows PENDING for owed to you`() = runBlocking {
        ownerPaysForOther(10_000L)

        val state = viewModel().uiState.first { it.loaded }

        assertEquals(PaymentStatus.PENDING, state.owedToYouStatusByCurrency.first { it.first == ExpenseCurrency.BRL }.second)
        // O valor numérico continua correto e independente do status.
        assertEquals(10_000L, state.owedToYouByCurrency.first { it.first == ExpenseCurrency.BRL }.second)
    }

    @Test
    fun `share marked as paid shows PAID, value unchanged`() = runBlocking {
        ownerPaysForOther(10_000L)
        expenseRepository.setSharePaid("s1", true)

        val state = viewModel().uiState.first { it.loaded }

        assertEquals(PaymentStatus.PAID, state.owedToYouStatusByCurrency.first { it.first == ExpenseCurrency.BRL }.second)
        // "Devem a Você" soma só parcelas ainda pendentes (PRODUCT.md §5.10, desde a
        // v3.3.26): marcar a parcela como paga tira seu valor do indicador.
        assertEquals(0L, state.owedToYouByCurrency.first { it.first == ExpenseCurrency.BRL }.second)
    }

    @Test
    fun `two shares owed to the owner, only one paid, show PARTIAL`() = runBlocking {
        tripParticipantRepository.insertAll(
            listOf(TripParticipantEntity(id = thirdId, tripId = tripId, name = "Carlos", isOwner = false))
        )
        // Duas despesas separadas pagas pelo dono, uma para cada devedor -> duas parcelas distintas devidas ao dono.
        expenseRepository.save(
            ExpenseEntity(id = "exp1", tripId = tripId, description = "Táxi", amountMinor = 5_000L, currency = "BRL", date = "2026-12-02", paidByParticipantId = ownerId, paidByName = "Daniel"),
            listOf(ExpenseShareEntity(id = "s1", expenseId = "exp1", participantId = otherId, participantName = "Igor", amountMinor = 5_000L))
        )
        expenseRepository.save(
            ExpenseEntity(id = "exp2", tripId = tripId, description = "Lanche", amountMinor = 3_000L, currency = "BRL", date = "2026-12-03", paidByParticipantId = ownerId, paidByName = "Daniel"),
            listOf(ExpenseShareEntity(id = "s2", expenseId = "exp2", participantId = thirdId, participantName = "Carlos", amountMinor = 3_000L))
        )
        expenseRepository.setSharePaid("s1", true)
        // A parcela do Carlos (s2) permanece não paga.

        val state = viewModel().uiState.first { it.loaded }

        assertEquals(PaymentStatus.PARTIAL, state.owedToYouStatusByCurrency.first { it.first == ExpenseCurrency.BRL }.second)
        // Só a parcela ainda pendente (Carlos, 3.000) continua no indicador.
        assertEquals(3_000L, state.owedToYouByCurrency.first { it.first == ExpenseCurrency.BRL }.second)
    }
}
