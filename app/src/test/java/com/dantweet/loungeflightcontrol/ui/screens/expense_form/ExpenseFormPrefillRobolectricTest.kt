package com.dantweet.loungeflightcontrol.ui.screens.expense_form

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupPreferences
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.domain.util.MoneyInput
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import kotlinx.coroutines.Dispatchers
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
import java.util.UUID

/**
 * AJUSTE 2 (bug do botão Salvar ao vincular despesa): reproduz o cenário real
 * do bug — uma Hospedagem/Aluguel de carro com Valor Pago >= R$ 1.000,00
 * vinculada a uma despesa nova via [ExpenseFormViewModel.pendingPrefill] — e
 * confirma que o formulário chega em estado válido (canSave == true) sem
 * nenhuma ação manual do usuário.
 *
 * Causa raiz (ver MoneyInputTest): o prefill usava MoneyFormatter.formatAmount,
 * que insere separador de milhar ("1.234,56"); MoneyInput.parseToMinor trata
 * "." como caractere inválido e devolve null, então amountValid ficava falso
 * mesmo com o campo visualmente preenchido — só para valores >= R$ 1.000,00,
 * o que explica o relato de "intermitência" (dependia do valor testado).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ExpenseFormPrefillRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var tripParticipantRepository: TripParticipantRepository
    private lateinit var userPreferences: UserPreferences
    private lateinit var travelRepository: TravelRepository
    private lateinit var cloudBackupPreferences: CloudBackupPreferences
    private lateinit var appContext: android.content.Context
    private val tripId = "trip_prefill"
    private val ownerId = "owner_prefill"

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        appContext = context
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        travelRepository = TravelRepository(db.travelDao())
        expenseRepository = ExpenseRepository(db, db.expenseDao(), db.expenseShareDao(), db.settlementDao(), db.flightDao(), db.travelLodgingDao(), db.travelCarRentalDao(), db.travelOtherTransportDao())
        tripParticipantRepository = TripParticipantRepository(db.tripParticipantDao())
        userPreferences = UserPreferences(context)
        cloudBackupPreferences = CloudBackupPreferences(context)

        travelRepository.save(
            TravelEntity(id = tripId, destinationCity = "Gramado", destinationState = "RS", startDate = "2026-10-01", endDate = "2026-10-05", createdAt = 0L)
        )
        tripParticipantRepository.insertAll(
            listOf(TripParticipantEntity(id = ownerId, tripId = tripId, name = "Daniel", isOwner = true))
        )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun viewModel(expenseId: String? = null): ExpenseFormViewModel = ExpenseFormViewModel(
        savedStateHandle = SavedStateHandle(
            buildMap {
                put(Screen.ExpenseForm.ARG_TRAVEL_ID, tripId)
                if (expenseId != null) put(Screen.ExpenseForm.ARG_EXPENSE_ID, expenseId)
            }
        ),
        expenseRepository = expenseRepository,
        tripParticipantRepository = tripParticipantRepository,
        userPreferences = userPreferences,
        travelRepository = travelRepository,
        cloudBackupPreferences = cloudBackupPreferences,
        appContext = appContext
    )

    @Test
    fun `a new expense prefilled with an amount over R$ 1000 is immediately valid to save`() = runBlocking {
        ExpenseFormViewModel.pendingPrefill = ExpensePrefill(
            description = "Pousada Lírios do Campo",
            amountMinor = 123_456L, // R$ 1.234,56 — reproduz exatamente o bug relatado
            currencyCode = "BRL",
            date = "2026-10-01"
        )

        val vm = viewModel()
        val state = vm.uiState.first { it.loaded }

        assertEquals(123_456L, state.amountMinor)
        assertTrue("amountValid deveria ser true para um valor pré-preenchido >= R$ 1.000,00", state.amountValid)
        assertTrue("payerValid deveria ser true (proprietário definido automaticamente)", state.payerValid)
        assertTrue("canSave deveria ser true — formulário pré-preenchido precisa estar pronto para salvar", state.canSave)
    }

    @Test
    fun `saving a prefilled expense over R$ 1000 persists the exact amount typed`() = runBlocking {
        ExpenseFormViewModel.pendingPrefill = ExpensePrefill(
            description = "Aluguel de Carro Movida",
            amountMinor = 150_000L, // R$ 1.500,00
            currencyCode = "BRL",
            date = "2026-10-02"
        )
        val vm = viewModel()
        vm.uiState.first { it.loaded }

        val saved = java.util.concurrent.CountDownLatch(1)
        vm.save { saved.countDown() }
        // save() persists inside a Room transaction, which runs on Room's own
        // transaction thread — wait for it instead of racing it.
        assertTrue(saved.await(5, java.util.concurrent.TimeUnit.SECONDS))

        val persisted = expenseRepository.getByTripList(tripId)
        assertEquals(1, persisted.size)
        assertEquals(150_000L, persisted.first().amountMinor)
    }

    @Test
    fun `updating an existing linked expense with a new amount over R$ 1000 stays valid`() = runBlocking {
        val expenseId = UUID.randomUUID().toString()
        expenseRepository.save(
            com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity(
                id = expenseId, tripId = tripId, description = "Pousada Lírios do Campo", amountMinor = 50_000L,
                currency = "BRL", date = "2026-10-01", paidByParticipantId = ownerId, paidByName = "Daniel"
            ),
            listOf(
                com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity(
                    id = "share1", expenseId = expenseId, participantId = ownerId, participantName = "Daniel", amountMinor = 50_000L
                )
            )
        )

        // Usuário edita a Hospedagem e aumenta o Valor Pago para R$ 1.800,00 — "Atualizar despesa vinculada?" -> Sim.
        ExpenseFormViewModel.pendingPrefill = ExpensePrefill(
            description = "Pousada Lírios do Campo",
            amountMinor = 180_000L,
            currencyCode = "BRL",
            date = "2026-10-01"
        )
        val vm = viewModel(expenseId = expenseId)
        val state = vm.uiState.first { it.loaded }

        assertEquals(180_000L, state.amountMinor)
        assertTrue(state.amountValid)
        assertTrue(state.canSave)
    }

    // Also proven directly at the pure-function level (see MoneyInputTest), kept
    // here too since it's the exact value that reproduces the reported bug.
    @Test
    fun `MoneyInput round-trip fix handles the exact reported amount`() {
        val raw = MoneyInput.fromMinor(123_456L)
        assertEquals(123_456L, MoneyInput.parseToMinor(raw))
    }
}
