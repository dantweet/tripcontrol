package com.dantweet.loungeflightcontrol.ui.screens.sala_edit

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import kotlinx.coroutines.CompletableDeferred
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
 * AJUSTE 3: Sala VIP's cidade/estado/país come from a single CitySelector
 * selection against the existing cities table — never assembled manually from
 * separate free-text fields.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SalaEditCitySelectionRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var salaRepository: SalaVipRepository
    private lateinit var programRepository: ProgramRepository

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        salaRepository = SalaVipRepository(db.salaVipDao())
        programRepository = ProgramRepository(db.programDao())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        db.close()
    }

    private fun viewModel(salaId: String? = null): SalaEditViewModel = SalaEditViewModel(
        savedStateHandle = SavedStateHandle(if (salaId != null) mapOf(Screen.SalaEdit.ARG to salaId) else emptyMap()),
        salaRepository = salaRepository,
        programRepository = programRepository
    )

    private suspend fun SalaEditViewModel.saveAndAwait() {
        val done = CompletableDeferred<Unit>()
        save { done.complete(Unit) }
        withTimeout(5_000) { done.await() }
    }

    private val brasilia = CityEntity(
        city = "Brasília", state = "Distrito Federal", country = "Brasil",
        countryCode = "BR", searchKey = "brasilia"
    )

    @Test
    fun `selecting a city from CitySelector sets cidade, estado and pais together`() = runBlocking {
        val vm = viewModel()
        vm.uiState.first { it.loaded }

        vm.setCitySelection(brasilia)

        val state = vm.uiState.value
        assertEquals("Brasília", state.cidade)
        assertEquals("Distrito Federal", state.estado)
        assertEquals("Brasil", state.pais)
    }

    @Test
    fun `saving a new custom lounge persists cidade, estado and pais from the selection`() = runBlocking {
        val vm = viewModel()
        vm.uiState.first { it.loaded }

        vm.setNome("Sala Nova")
        vm.setCodigoIATA("BSB")
        vm.setCitySelection(brasilia)
        vm.saveAndAwait()

        val saved = db.salaVipDao().getAllList().first { it.nome == "Sala Nova" }
        assertEquals("Brasília", saved.cidade)
        assertEquals("Distrito Federal", saved.estado)
        assertEquals("Brasil", saved.pais)
    }

    @Test
    fun `opening from LoungeDetailScreen's Anotações do Usuário card requests focus on regrasAcesso`() = runBlocking {
        db.salaVipDao().insertSala(
            com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity(
                id = "sala_focus", nome = "Sala", codigoIATA = "GRU", cidade = "São Paulo", isCustom = false
            )
        )
        val vm = SalaEditViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Screen.SalaEdit.ARG to "sala_focus", Screen.SalaEdit.ARG_FOCUS_RULES to true)),
            salaRepository = salaRepository,
            programRepository = programRepository
        )
        vm.uiState.first { it.loaded }

        assertTrue(vm.uiState.value.focusRules)
    }

    @Test
    fun `opening normally (from the edit button) never requests focus`() = runBlocking {
        val vm = viewModel()
        vm.uiState.first { it.loaded }

        assertEquals(false, vm.uiState.value.focusRules)
    }

    @Test
    fun `clearing the city selection blanks cidade, estado and pais together`() = runBlocking {
        val vm = viewModel()
        vm.uiState.first { it.loaded }

        vm.setCitySelection(brasilia)
        vm.clearCitySelection()

        val state = vm.uiState.value
        assertTrue(state.cidade.isBlank())
        assertTrue(state.estado.isBlank())
        assertTrue(state.pais.isBlank())
    }
}
