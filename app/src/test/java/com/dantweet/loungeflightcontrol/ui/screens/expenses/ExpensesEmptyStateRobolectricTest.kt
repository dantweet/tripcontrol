package com.dantweet.loungeflightcontrol.ui.screens.expenses

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE 4 (estrutura única na tela de Despesas, mesmo sem registros):
 * - `ExpensesViewModel.buildUiState` já produzia (de uma rodada anterior) uma
 *   única entrada zerada em `totalsByCurrency`/`owedToYouByCurrency`/
 *   `youOweByCurrency`/`userSpendByCurrency` quando não há despesas — nunca
 *   uma lista vazia. Este teste prova isso diretamente no `uiState`, que é
 *   exatamente o que `ExpensesScreen.kt` agora usa para decidir se mostra o
 *   painel de resumo (sempre mostra, incondicionalmente).
 * - `EXPENSE_VALUES_HIDDEN` (`UserPreferences`) é uma preferência global —
 *   este teste confirma que o mesmo `UserPreferences` (mesmo DataStore)
 *   produz o mesmo `valuesHidden` para DUAS viagens diferentes, e que a
 *   preferência sobrevive à troca de viagem sem precisar de nenhum dado por
 *   viagem (sem tripId em nenhum lugar da chave).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ExpensesEmptyStateRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var tripParticipantRepository: TripParticipantRepository
    private lateinit var travelRepository: TravelRepository
    private lateinit var userPreferences: UserPreferences
    private lateinit var context: android.content.Context

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        travelRepository = TravelRepository(db.travelDao())
        expenseRepository = ExpenseRepository(db, db.expenseDao(), db.expenseShareDao(), db.settlementDao(), db.flightDao(), db.travelLodgingDao(), db.travelCarRentalDao(), db.travelOtherTransportDao())
        tripParticipantRepository = TripParticipantRepository(db.tripParticipantDao())
        userPreferences = UserPreferences(context)
        // O DataStore e um singleton do processo: sem voltar ao padrao aqui, o valor
        // deixado por um teste vaza para o seguinte e o resultado depende da ordem.
        userPreferences.setExpenseValuesHidden(true)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    // Uma espera que nunca se cumpre vira falha com rotulo, em vez de travar a suite inteira.
    private suspend fun <T> step(label: String, block: suspend () -> T): T =
        kotlinx.coroutines.withTimeoutOrNull(10_000) { block() } ?: throw AssertionError("timed out: $label")

    // O toggle grava via viewModelScope; sem dar vez ao looper principal do Robolectric a
    // gravacao pode ficar parada e o runBlocking esperando — por isso a espera por polling.
    private suspend fun waitUntil(label: String, condition: suspend () -> Boolean) {
        val deadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            if (condition()) return
            kotlinx.coroutines.delay(25)
        }
        throw AssertionError("timed out: $label")
    }

    private fun viewModel(travelId: String): ExpensesViewModel = ExpensesViewModel(
        savedStateHandle = SavedStateHandle(mapOf(Screen.Expenses.ARG to travelId)),
        expenseRepository = expenseRepository,
        tripParticipantRepository = tripParticipantRepository,
        userPreferences = userPreferences
    )

    @Test
    fun `a trip with no expenses still produces one zeroed currency entry, never an empty list`() = runBlocking {
        val travelId = "trip_no_expenses"
        travelRepository.save(TravelEntity(id = travelId, destinationCity = "Foz do Iguaçu", destinationState = "PR", startDate = "2026-11-01", endDate = "2026-11-05", createdAt = 0L))

        val vm = viewModel(travelId)
        val state = vm.uiState.first { it.loaded }

        assertTrue("com zero despesas, o item de despesas deve estar vazio", state.items.isEmpty())
        assertEquals("mas totalsByCurrency deve ter exatamente 1 entrada (nunca vazio)", 1, state.totalsByCurrency.size)
        assertEquals(0L, state.totalsByCurrency.first().second)
        assertEquals(1, state.owedToYouByCurrency.size)
        assertEquals(0L, state.owedToYouByCurrency.first().second)
        assertEquals(1, state.youOweByCurrency.size)
        assertEquals(0L, state.youOweByCurrency.first().second)
        assertEquals(1, state.userSpendByCurrency.size)
        assertEquals(0L, state.userSpendByCurrency.first().second)
    }

    @Test
    fun `EXPENSE_VALUES_HIDDEN defaults to hidden on a clean install`() = runBlocking {
        val travelId = "trip_default_hidden"
        travelRepository.save(TravelEntity(id = travelId, destinationCity = "Ushuaia", destinationState = null, startDate = "2026-11-01", endDate = "2026-11-05", createdAt = 0L))

        val vm = viewModel(travelId)
        val state = vm.uiState.first { it.loaded }

        assertTrue("instalação limpa (nenhuma preferência gravada ainda) deve começar oculta", state.valuesHidden)
    }

    @Test
    fun `toggling values visibility is global, not tied to any single travelId`() = runBlocking {
        val travelA = "trip_a"
        val travelB = "trip_b"
        travelRepository.save(TravelEntity(id = travelA, destinationCity = "Salvador", destinationState = "BA", startDate = "2026-11-01", endDate = "2026-11-05", createdAt = 0L))
        travelRepository.save(TravelEntity(id = travelB, destinationCity = "Recife", destinationState = "PE", startDate = "2026-12-01", endDate = "2026-12-05", createdAt = 0L))

        val vmA = viewModel(travelA)
        // Espera a tela refletir o padrao (oculto): o DataStore e um singleton e o primeiro estado
        // carregado pode ainda trazer o valor deixado por um teste anterior.
        step("A loaded and hidden") { vmA.uiState.first { it.loaded && it.valuesHidden } }
        assertTrue(vmA.uiState.value.valuesHidden) // default: oculto

        // Usuário reexibe os valores a partir da tela de Despesas da viagem A.
        vmA.toggleValuesHidden()
        // A gravacao e assincrona — espera persistir antes de abrir outra tela.
        waitUntil("pref visible; vmA=${vmA.uiState.value.valuesHidden}") { !userPreferences.expenseValuesHidden.first() }

        // Uma nova instância de ExpensesViewModel para a viagem B (troca de viagem)
        // lê o MESMO UserPreferences (DataStore único/global) — sem tripId em
        // nenhum lugar da chave EXPENSE_VALUES_HIDDEN.
        val vmB = viewModel(travelB)
        val stateB = step("B loaded") { vmB.uiState.first { it.loaded } }
        assertTrue("a preferência deve valer para qualquer viagem, não só a que a alterou", !stateB.valuesHidden)

        // E volta a valer para a viagem A também ao reabrir suas Despesas depois.
        val vmAAgain = viewModel(travelA)
        val stateAAgain = step("A again loaded") { vmAAgain.uiState.first { it.loaded } }
        assertTrue(!stateAAgain.valuesHidden)

        // Também vale quando os valores exibidos são zero (viagem sem despesas).
        assertEquals(0L, stateB.totalsByCurrency.first().second)
        assertTrue(!stateB.valuesHidden)
    }

    @Test
    fun `hiding values again is also global and persists across a fresh ViewModel instance`() = runBlocking {
        val travelId = "trip_hide_again"
        travelRepository.save(TravelEntity(id = travelId, destinationCity = "Manaus", destinationState = "AM", startDate = "2026-11-01", endDate = "2026-11-05", createdAt = 0L))

        val vm1 = viewModel(travelId)
        step("vm1 loaded and hidden") { vm1.uiState.first { it.loaded && it.valuesHidden } }
        vm1.toggleValuesHidden() // oculto -> visível
        waitUntil("pref visible; vm1=${vm1.uiState.value.valuesHidden}") { !userPreferences.expenseValuesHidden.first() }
        // toggleValuesHidden() inverte o valor que a tela esta mostrando — espera
        // a tela refletir o primeiro toque antes do segundo, como um usuario faria.
        waitUntil("vm1 shows visible") { !vm1.uiState.value.valuesHidden }

        vm1.toggleValuesHidden() // visível -> oculto de novo
        waitUntil("pref hidden again") { userPreferences.expenseValuesHidden.first() }

        val vm2 = viewModel(travelId)
        val state2 = step("vm2 loaded") { vm2.uiState.first { it.loaded } }
        assertTrue(state2.valuesHidden)
    }
}
