package com.dantweet.loungeflightcontrol.ui.screens.sala_edit

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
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
 * AJUSTE 2: a Sala VIP padrão passa a permitir personalizar sua seleção de
 * Programas de Acesso, exatamente como já acontece com localizacao/
 * regrasAcesso/isFavorita/avaliacao — sem alterar a definição estrutural da
 * sala (nome, IATA, etc.) nem a base seed em si.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SalaEditStandardLoungeProgramsRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var salaRepository: SalaVipRepository
    private lateinit var programRepository: ProgramRepository
    private val standardLoungeId = "seed_standard_lounge"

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
        db.programDao().insertAll(
            listOf(
                ProgramEntity("bradesco_lounge", "Bradesco Lounge", "BL", "#CC0000"),
                ProgramEntity("priority_pass", "Priority Pass", "PP", "#1B4F8A"),
                ProgramEntity("loungekey", "Lounge Key", "LK", "#3A3A3A")
            )
        )
        db.salaVipDao().insertSala(
            SalaVipEntity(
                id = standardLoungeId,
                nome = "Sala Padrão",
                codigoIATA = "GRU",
                cidade = "São Paulo",
                localizacaoFisica = "Portão 10",
                isCustom = false
            )
        )
        db.salaVipDao().insertCrossRefs(
            listOf("bradesco_lounge", "priority_pass", "loungekey").map {
                SalaVipProgramaCrossRef(standardLoungeId, it)
            }
        )
    }

    private fun viewModel(): SalaEditViewModel = SalaEditViewModel(
        savedStateHandle = SavedStateHandle(mapOf(Screen.SalaEdit.ARG to standardLoungeId)),
        salaRepository = salaRepository,
        programRepository = programRepository
    )

    // save()/delete() run inside viewModelScope.launch (not a suspend fun
    // callable directly), so control returns to the test before the DB write
    // is guaranteed to have completed. A CompletableDeferred synchronizes on
    // the onDone callback itself — fired only after the write finishes,
    // regardless of which thread the coroutine resumes on.
    private suspend fun SalaEditViewModel.saveAndAwait() {
        val done = CompletableDeferred<Unit>()
        save { done.complete(Unit) }
        withTimeout(5_000) { done.await() }
    }


    @Test
    fun `deselecting a program on a standard lounge persists the personalized selection`() = runBlocking {
        seedStandardLounge()
        val vm = viewModel()
        vm.uiState.first { it.loaded }

        vm.togglePrograma("loungekey")
        vm.saveAndAwait()

        val restoredProgramIds = db.salaVipDao().getAllCrossRefs()
            .filter { it.salaVipId == standardLoungeId }.map { it.programaId }.toSet()
        assertEquals(setOf("bradesco_lounge", "priority_pass"), restoredProgramIds)
    }

    @Test
    fun `structural fields remain untouched when personalizing programs on a standard lounge`() = runBlocking {
        seedStandardLounge()
        val vm = viewModel()
        vm.uiState.first { it.loaded }

        vm.setNome("Nome Hackeado")
        vm.setCitySelection(
            com.dantweet.loungeflightcontrol.data.local.entity.CityEntity(
                city = "Cidade Hackeada", state = "Estado Hackeado", country = "País Hackeado",
                countryCode = "XX", searchKey = "cidade hackeada"
            )
        )
        vm.togglePrograma("loungekey")
        vm.saveAndAwait()

        val restored = db.salaVipDao().getSalaById(standardLoungeId)!!
        assertEquals("Sala Padrão", restored.nome)
        assertEquals("São Paulo", restored.cidade)
    }

    @Test
    fun `the 4 previously editable fields keep working alongside program personalization`() = runBlocking {
        seedStandardLounge()
        val vm = viewModel()
        vm.uiState.first { it.loaded }

        vm.setLocalizacao("Perto do portão 10")
        vm.setRegras("Não aceita acompanhante")
        vm.setFavorita(true)
        vm.setAvaliacao(5)
        vm.togglePrograma("loungekey")
        vm.saveAndAwait()

        val restored = db.salaVipDao().getSalaById(standardLoungeId)!!
        assertEquals("Perto do portão 10", restored.localizacao)
        assertEquals("Não aceita acompanhante", restored.regrasAcesso)
        assertTrue(restored.isFavorita)
        assertEquals(5f, restored.avaliacao)
    }

    @Test
    fun `a standard lounge still cannot be deleted even after personalizing its programs`() = runBlocking {
        seedStandardLounge()
        val vm = viewModel()
        vm.uiState.first { it.loaded }

        vm.togglePrograma("loungekey")
        vm.saveAndAwait()
        var onDoneCalled = false
        vm.delete { onDoneCalled = true }

        assertTrue("delete() must no-op for a standard lounge", db.salaVipDao().getSalaById(standardLoungeId) != null)
        assertTrue("onDone must never fire for a blocked delete", !onDoneCalled)
    }
}
