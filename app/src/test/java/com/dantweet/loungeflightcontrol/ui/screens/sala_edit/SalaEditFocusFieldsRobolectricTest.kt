package com.dantweet.loungeflightcontrol.ui.screens.sala_edit

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE 1 (Anotações do Usuário) / AJUSTE 2 (Como Chegar): validates the
 * ViewModel-level plumbing behind the direct-edit-with-focus flow — which
 * field's focus flag is set, that opening for focus never mutates the
 * existing text, and that saving still goes through the exact same
 * regrasAcesso/localizacao persistence as before.
 *
 * The actual cursor-position (TextRange at end of text) and keyboard/scroll
 * behavior live entirely inside AppTextField's Compose UI tree (see
 * AppTextField.kt's `initialCursorAtEnd`/`textFieldModifier`), which this
 * project's Robolectric setup cannot exercise: `androidx.compose.ui:ui-test-junit4`
 * is only on the androidTest (instrumented) source set here, not testImplementation,
 * so there is no createComposeRule()-based harness to assert Compose's internal
 * TextFieldValue selection or its BringIntoView/IME interaction from a JVM unit
 * test. That is an objective technical limitation of the existing test
 * infrastructure, not something this test works around.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SalaEditFocusFieldsRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var salaRepository: SalaVipRepository
    private lateinit var programRepository: ProgramRepository
    private val loungeId = "seed_focus_test_lounge"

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

    private suspend fun seedStandardLounge() {
        db.salaVipDao().insertSala(
            SalaVipEntity(
                id = loungeId, nome = "Sala Foco", codigoIATA = "GRU", cidade = "São Paulo",
                regrasAcesso = "Escaneia o cartão de embarque",
                localizacao = "Próximo aos portões B27 e B28.",
                isCustom = false
            )
        )
    }

    private fun viewModel(focusRules: Boolean = false, focusLocalizacao: Boolean = false): SalaEditViewModel =
        SalaEditViewModel(
            savedStateHandle = SavedStateHandle(
                mapOf(
                    Screen.SalaEdit.ARG to loungeId,
                    Screen.SalaEdit.ARG_FOCUS_RULES to focusRules,
                    Screen.SalaEdit.ARG_FOCUS_LOCALIZACAO to focusLocalizacao
                )
            ),
            salaRepository = salaRepository,
            programRepository = programRepository
        )

    private suspend fun SalaEditViewModel.saveAndAwait() {
        val done = CompletableDeferred<Unit>()
        save { done.complete(Unit) }
        withTimeout(5_000) { done.await() }
    }

    @Test
    fun `opened via Anotações do Usuário sets focusRules and not focusLocalizacao`() = runBlocking {
        seedStandardLounge()
        val vm = viewModel(focusRules = true)
        vm.uiState.first { it.loaded }

        assertTrue(vm.uiState.value.focusRules)
        assertFalse(vm.uiState.value.focusLocalizacao)
    }

    @Test
    fun `opened via Como Chegar sets focusLocalizacao and not focusRules`() = runBlocking {
        seedStandardLounge()
        val vm = viewModel(focusLocalizacao = true)
        vm.uiState.first { it.loaded }

        assertTrue(vm.uiState.value.focusLocalizacao)
        assertFalse(vm.uiState.value.focusRules)
    }

    @Test
    fun `opening for focus never alters the existing regrasAcesso or localizacao text`() = runBlocking {
        seedStandardLounge()
        val vm = viewModel(focusRules = true)
        vm.uiState.first { it.loaded }

        assertEquals("Escaneia o cartão de embarque", vm.uiState.value.regrasAcesso)
        assertEquals("Próximo aos portões B27 e B28.", vm.uiState.value.localizacao)
    }

    @Test
    fun `an empty regrasAcesso still loads correctly when opened for focus`() = runBlocking {
        db.salaVipDao().insertSala(
            SalaVipEntity(id = "sala_empty", nome = "Sala Vazia", codigoIATA = "GRU", cidade = "São Paulo", isCustom = false)
        )
        val vm = SalaEditViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Screen.SalaEdit.ARG to "sala_empty", Screen.SalaEdit.ARG_FOCUS_RULES to true)),
            salaRepository = salaRepository,
            programRepository = programRepository
        )
        vm.uiState.first { it.loaded }

        assertEquals("", vm.uiState.value.regrasAcesso)
    }

    @Test
    fun `editing and saving regrasAcesso after opening via Anotações persists to the regrasAcesso column`() = runBlocking {
        seedStandardLounge()
        val vm = viewModel(focusRules = true)
        vm.uiState.first { it.loaded }

        vm.setRegras("Escaneia o cartão de embarque na entrada da sala.")
        vm.saveAndAwait()

        val saved = db.salaVipDao().getSalaById(loungeId)!!
        assertEquals("Escaneia o cartão de embarque na entrada da sala.", saved.regrasAcesso)
        // AJUSTE 2 field must remain untouched by this save.
        assertEquals("Próximo aos portões B27 e B28.", saved.localizacao)
    }

    @Test
    fun `editing and saving localizacao after opening via Como Chegar persists to the localizacao column`() = runBlocking {
        seedStandardLounge()
        val vm = viewModel(focusLocalizacao = true)
        vm.uiState.first { it.loaded }

        vm.setLocalizacao("Próximo aos portões B27 e B28, ao lado da cafeteria.")
        vm.saveAndAwait()

        val saved = db.salaVipDao().getSalaById(loungeId)!!
        assertEquals("Próximo aos portões B27 e B28, ao lado da cafeteria.", saved.localizacao)
        // AJUSTE 1 field must remain untouched by this save.
        assertEquals("Escaneia o cartão de embarque", saved.regrasAcesso)
    }

    @Test
    fun `opening normally (Edit button, no focus request) sets neither focus flag`() = runBlocking {
        seedStandardLounge()
        val vm = viewModel()
        vm.uiState.first { it.loaded }

        assertFalse(vm.uiState.value.focusRules)
        assertFalse(vm.uiState.value.focusLocalizacao)
    }
}
