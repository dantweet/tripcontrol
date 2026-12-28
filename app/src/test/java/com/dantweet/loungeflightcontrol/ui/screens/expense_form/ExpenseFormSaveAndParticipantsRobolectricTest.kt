package com.dantweet.loungeflightcontrol.ui.screens.expense_form

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupPreferences
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * v3.3.72 — formulário de despesa: (1) toques repetidos em "Salvar despesa" gravam uma única
 * despesa, e uma falha permite tentar de novo com o formulário intacto; (2.1) quem pagou entra em
 * "Dividir entre"; (2.2) grupo recorrente por viagem pré-selecionado na despesa nova.
 * Banco Room real em memória, com chaves estrangeiras ativas.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ExpenseFormSaveAndParticipantsRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var tripParticipantRepository: TripParticipantRepository
    private lateinit var travelRepository: TravelRepository
    private lateinit var appContext: android.content.Context

    private val tripA = "trip_a"
    private val tripB = "trip_b"
    private val group5 = setOf("a_daniel", "a_alef", "a_carol", "a_igor", "a_josue")
    private var clock = 1_000L

    private fun travel(id: String) =
        TravelEntity(id = id, destinationCity = "Gramado", destinationState = "RS", startDate = "2020-01-01", endDate = "2020-01-05", createdAt = 0L)

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        appContext = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(appContext, AppDatabase::class.java).allowMainThreadQueries().build()
        travelRepository = TravelRepository(db.travelDao())
        expenseRepository = ExpenseRepository(db, db.expenseDao(), db.expenseShareDao(), db.settlementDao(), db.flightDao(), db.travelLodgingDao(), db.travelCarRentalDao(), db.travelOtherTransportDao())
        tripParticipantRepository = TripParticipantRepository(db.tripParticipantDao())

        travelRepository.save(travel(tripA))
        travelRepository.save(travel(tripB))
        tripParticipantRepository.insertAll(
            listOf(
                TripParticipantEntity(id = "a_daniel", tripId = tripA, name = "Daniel Poiares", isOwner = true),
                TripParticipantEntity(id = "a_alef", tripId = tripA, name = "Alef", isOwner = false),
                TripParticipantEntity(id = "a_carol", tripId = tripA, name = "Carol Oliveira", isOwner = false),
                TripParticipantEntity(id = "a_igor", tripId = tripA, name = "Igor Loran", isOwner = false),
                TripParticipantEntity(id = "a_josue", tripId = tripA, name = "Josué", isOwner = false),
                TripParticipantEntity(id = "a_extra", tripId = tripA, name = "Zeca", isOwner = false),
                TripParticipantEntity(id = "b_daniel", tripId = tripB, name = "Daniel Poiares", isOwner = true),
                TripParticipantEntity(id = "b_carol", tripId = tripB, name = "Carol Oliveira", isOwner = false)
            )
        )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun viewModel(tripId: String = tripA, expenseId: String? = null) = ExpenseFormViewModel(
        savedStateHandle = SavedStateHandle(
            buildMap {
                put(Screen.ExpenseForm.ARG_TRAVEL_ID, tripId)
                if (expenseId != null) put(Screen.ExpenseForm.ARG_EXPENSE_ID, expenseId)
            }
        ),
        expenseRepository = expenseRepository,
        tripParticipantRepository = tripParticipantRepository,
        userPreferences = UserPreferences(appContext),
        travelRepository = travelRepository,
        cloudBackupPreferences = CloudBackupPreferences(appContext),
        appContext = appContext
    )

    private suspend fun loaded(vm: ExpenseFormViewModel) = withTimeout(5_000) { vm.uiState.first { it.loaded } }

    private fun ExpenseFormViewModel.fill(description: String = "Jantar") {
        setDescription(description)
        setAmountRawText("100,00")
    }

    private fun ExpenseFormViewModel.saveAndWait(): Boolean {
        val latch = CountDownLatch(1)
        save { latch.countDown() }
        return latch.await(5, TimeUnit.SECONDS)
    }

    /** Despesa registrada direto no banco, com createdAt crescente (ordem de registro). */
    private suspend fun registered(tripId: String, participants: Set<String>, payer: String = participants.first()) {
        val id = "e${clock}"
        expenseRepository.save(
            ExpenseEntity(
                // Rodada 12 (B10): o total precisa ser a soma das parcelas (1 centavo por pessoa).
                id = id, tripId = tripId, description = "Despesa $clock", amountMinor = participants.size.toLong(), currency = "BRL",
                date = "2020-01-02", paidByParticipantId = payer, paidByName = payer, createdAt = clock++
            ),
            participants.map { p -> ExpenseShareEntity(id = "$id-$p", expenseId = id, participantId = p, participantName = p, amountMinor = 1L) }
        )
    }

    private suspend fun newFormSelection(tripId: String = tripA) = loaded(viewModel(tripId)).selectedParticipantIds

    // ---------------- Ajuste 1 ----------------

    @Test
    fun `many rapid taps on save create exactly one expense and finish the flow once`() = runBlocking {
        val vm = viewModel()
        loaded(vm)
        vm.fill()

        val callbacks = AtomicInteger(0)
        val latch = CountDownLatch(1)
        repeat(10) { vm.save { callbacks.incrementAndGet(); latch.countDown() } }
        assertTrue(latch.await(5, TimeUnit.SECONDS))
        Thread.sleep(300) // deixa qualquer gravação extra (se houvesse) terminar

        assertEquals(1, expenseRepository.getByTripList(tripA).size)
        assertEquals(1, callbacks.get())
        // Após o sucesso a trava continua: um novo toque não grava outra despesa.
        vm.save { callbacks.incrementAndGet() }
        Thread.sleep(300)
        assertEquals(1, expenseRepository.getByTripList(tripA).size)
        assertEquals(1, callbacks.get())
    }

    @Test
    fun `a single tap saves the expense with its shares`() = runBlocking {
        val vm = viewModel()
        loaded(vm)
        vm.fill("Almoço")
        assertTrue(vm.saveAndWait())

        val saved = expenseRepository.getByTripList(tripA).single()
        assertEquals("Almoço", saved.description)
        assertEquals(10_000L, saved.amountMinor)
        assertEquals(listOf("a_daniel"), expenseRepository.getSharesByExpenseList(saved.id).map { it.participantId })
    }

    @Test
    fun `a failed save keeps the form filled and can be retried`() = runBlocking {
        val vm = viewModel()
        loaded(vm)
        vm.fill("Passeio de barco")
        vm.toggleParticipant("a_carol")

        // Força a falha real da gravação: a viagem some (FK de expenses.tripId).
        db.travelDao().deleteById(tripA)
        var finished = false
        vm.save { finished = true }
        val failed = withTimeout(5_000) { vm.uiState.first { it.saveFailed } }

        assertFalse(finished)
        assertFalse(failed.isSaving)
        assertEquals("Passeio de barco", failed.description)
        assertEquals(10_000L, failed.amountMinor)
        assertEquals(setOf("a_daniel", "a_carol"), failed.selectedParticipantIds)
        assertTrue(expenseRepository.getByTripList(tripA).isEmpty())

        // Nova tentativa, com a causa resolvida, grava normalmente (uma vez só).
        travelRepository.save(travel(tripA))
        assertTrue(vm.saveAndWait())
        assertFalse(vm.uiState.value.saveFailed)
        assertEquals(1, expenseRepository.getByTripList(tripA).size)
    }

    // ---------------- Ajuste 2.1 ----------------

    @Test
    fun `choosing a payer adds them to the split and keeps everyone else`() = runBlocking {
        val vm = viewModel()
        val state = loaded(vm)
        assertEquals(setOf("a_daniel"), state.selectedParticipantIds)

        val carol = state.participantCandidates.first { it.id == "a_carol" }
        vm.setPayer(carol)
        assertEquals("a_carol", vm.uiState.value.payerId)
        assertEquals(setOf("a_daniel", "a_carol"), vm.uiState.value.selectedParticipantIds)

        // Já selecionado: nada muda nem duplica.
        vm.setPayer(carol)
        assertEquals(setOf("a_daniel", "a_carol"), vm.uiState.value.selectedParticipantIds)

        // Trocar de novo o pagador só acrescenta o novo; ninguém sai.
        vm.setPayer(state.participantCandidates.first { it.id == "a_igor" })
        assertEquals(setOf("a_daniel", "a_carol", "a_igor"), vm.uiState.value.selectedParticipantIds)

        // O usuário ainda pode tirar o pagador da divisão manualmente.
        vm.toggleParticipant("a_igor")
        assertEquals("a_igor", vm.uiState.value.payerId)
        assertEquals(setOf("a_daniel", "a_carol"), vm.uiState.value.selectedParticipantIds)
    }

    @Test
    fun `adding the payer to a custom split goes back to equal split like any other participant change`() = runBlocking {
        val vm = viewModel()
        val state = loaded(vm)
        vm.fill()
        vm.toggleParticipant("a_alef")
        vm.setSplitMode(ExpenseEntity.CUSTOM)
        vm.setPayer(state.participantCandidates.first { it.id == "a_carol" })
        assertEquals(ExpenseEntity.EQUAL, vm.uiState.value.splitMode)
        assertEquals(setOf("a_daniel", "a_alef", "a_carol"), vm.uiState.value.selectedParticipantIds)
    }

    // ---------------- Ajuste 2.2 ----------------

    @Test
    fun `three consecutive expenses with the same group preselect that group on the fourth`() = runBlocking {
        assertEquals("sem padrão: só o proprietário", setOf("a_daniel"), newFormSelection())
        registered(tripA, group5)
        assertEquals(setOf("a_daniel"), newFormSelection())
        registered(tripA, group5)
        assertEquals(setOf("a_daniel"), newFormSelection())
        registered(tripA, group5)
        assertEquals(group5, newFormSelection())
    }

    @Test
    fun `the full flow through the form learns the group and the suggestion can be changed`() = runBlocking {
        repeat(3) { i ->
            val vm = viewModel()
            loaded(vm)
            vm.fill("Despesa ${i + 1}")
            group5.filter { it != "a_daniel" }.forEach { vm.toggleParticipant(it) }
            assertEquals(group5, vm.uiState.value.selectedParticipantIds)
            assertTrue(vm.saveAndWait())
            Thread.sleep(5) // createdAt distinto entre registros
        }
        val fourth = viewModel()
        assertEquals(group5, loaded(fourth).selectedParticipantIds)

        // Sugestão é só o ponto de partida: o usuário ajusta à vontade.
        fourth.toggleParticipant("a_josue")
        fourth.toggleParticipant("a_extra")
        assertEquals(group5 - "a_josue" + "a_extra", fourth.uiState.value.selectedParticipantIds)
    }

    @Test
    fun `a different group breaks the pattern until it repeats three times again`() = runBlocking {
        repeat(3) { registered(tripA, group5) }
        assertEquals(group5, newFormSelection())

        val other = setOf("a_daniel", "a_carol")
        registered(tripA, other)
        assertEquals(setOf("a_daniel"), newFormSelection())
        registered(tripA, other)
        assertEquals(setOf("a_daniel"), newFormSelection())
        registered(tripA, other)
        assertEquals(other, newFormSelection())
    }

    @Test
    fun `patterns stay inside their own trip`() = runBlocking {
        repeat(3) { registered(tripA, group5) }
        assertEquals(setOf("b_daniel"), newFormSelection(tripB))
        assertEquals(group5, newFormSelection(tripA))
    }

    @Test
    fun `no suggestion for single-person groups or groups with someone no longer in the trip`() = runBlocking {
        repeat(3) { registered(tripA, setOf("a_carol")) }
        assertEquals(setOf("a_daniel"), newFormSelection())

        val withGone = setOf("a_daniel", "a_alef", "removido")
        repeat(3) { registered(tripA, withGone) }
        assertEquals(setOf("a_daniel"), newFormSelection())
    }

    @Test
    fun `existing expenses are never changed by the suggestion`() = runBlocking {
        registered(tripA, setOf("a_daniel", "a_carol"))
        repeat(3) { registered(tripA, group5) }
        val before = expenseRepository.getByTripList(tripA).associate { e ->
            e.id to expenseRepository.getSharesByExpenseList(e.id).map { it.participantId }.toSet()
        }

        assertEquals(group5, newFormSelection())
        // Abrir uma despesa existente mostra os participantes dela, não o grupo sugerido.
        val oldest = expenseRepository.getByTripList(tripA).minBy { it.createdAt }
        assertEquals(setOf("a_daniel", "a_carol"), loaded(viewModel(expenseId = oldest.id)).selectedParticipantIds)

        val after = expenseRepository.getByTripList(tripA).associate { e ->
            e.id to expenseRepository.getSharesByExpenseList(e.id).map { it.participantId }.toSet()
        }
        assertEquals(before, after)
        assertNull(ExpenseFormViewModel.pendingPrefill)
    }

    // ---------------- LIM-019 (v3.3.73) ----------------

    @Test
    fun `editing an expense keeps its original registration time and does not reorder the recurring pattern`() = runBlocking {
        registered(tripA, setOf("a_daniel", "a_carol")) // a mais antiga (createdAt 1000)
        repeat(3) { registered(tripA, group5) }
        assertEquals(group5, newFormSelection())

        val oldest = expenseRepository.getByTripList(tripA).minBy { it.createdAt }
        val vm = viewModel(expenseId = oldest.id)
        loaded(vm)
        vm.setDescription("Despesa antiga corrigida")
        assertTrue(vm.saveAndWait())

        val edited = expenseRepository.getById(oldest.id)!!
        assertEquals("Despesa antiga corrigida", edited.description)
        assertEquals(oldest.createdAt, edited.createdAt)
        // A edição não faz a despesa antiga contar como a mais recente: o padrão continua.
        assertEquals(group5, newFormSelection())
    }

    @Test
    fun `a new expense still gets the current time as its registration time`() = runBlocking {
        val before = System.currentTimeMillis()
        val vm = viewModel()
        loaded(vm)
        vm.fill()
        assertTrue(vm.saveAndWait())
        assertTrue(expenseRepository.getByTripList(tripA).single().createdAt >= before)
    }
}
