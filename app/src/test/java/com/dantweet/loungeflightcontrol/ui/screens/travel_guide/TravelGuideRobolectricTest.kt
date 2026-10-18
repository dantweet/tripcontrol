package com.dantweet.loungeflightcontrol.ui.screens.travel_guide

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideEntryEntity
import com.dantweet.loungeflightcontrol.data.local.entity.travelGuideCityKey
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.CityRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelGuideRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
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

/**
 * AJUSTE (correção de compilação — suíte de testes bloqueada): este arquivo
 * testava o modelo ANTIGO do Guia de Viagem (escopado por `tripId`, com um
 * campo `setCity(String)` de texto livre) — substituído há várias rodadas
 * pelo modelo atual, compartilhado por CIDADE (`cityKey`, ver
 * TravelGuideEntryEntity/travelGuideCityKey). Portado aqui campo a campo para
 * a API atual, preservando a intenção original de cada teste — nenhuma
 * cobertura nova foi adicionada nesta rodada (fora do escopo dos 4 ajustes).
 *
 * save()/delete() launch a coroutine that calls into a Room suspend DAO
 * function — Room dispatches the actual write onto its own query executor
 * (a real thread pool), not the calling dispatcher, so the launched
 * coroutine does NOT complete synchronously just because the test uses
 * UnconfinedTestDispatcher. Every call site here awaits completion via
 * CompletableDeferred, same pattern as SalaEditFocusFieldsRobolectricTest.saveAndAwait().
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class TravelGuideRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: TravelGuideRepository
    private lateinit var travelRepository: TravelRepository
    private lateinit var travelDestinationRepository: TravelDestinationRepository
    private lateinit var userPreferences: UserPreferences
    private lateinit var cityRepository: CityRepository

    private val gramadoKey = travelGuideCityKey("Gramado", null, null)

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TravelGuideRepository(db.travelGuideDao())
        travelRepository = TravelRepository(db.travelDao())
        travelDestinationRepository = TravelDestinationRepository(db.travelDestinationDao())
        userPreferences = UserPreferences(context)
        cityRepository = CityRepository(db.cityDao())

        db.travelDao().insert(TravelEntity(id = "t1", destinationCity = "Gramado", startDate = "2026-01-01", endDate = "2026-01-05", createdAt = 0L))
        db.travelDao().insert(TravelEntity(id = "t2", destinationCity = "Bonito", startDate = "2026-02-01", endDate = "2026-02-05", createdAt = 0L))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        db.close()
    }

    private fun listViewModel(city: String, state: String? = null, country: String? = null) = TravelGuideViewModel(
        savedStateHandle = SavedStateHandle(
            buildMap {
                put(Screen.TravelGuide.ARG_CITY, city)
                if (state != null) put(Screen.TravelGuide.ARG_STATE, state)
                if (country != null) put(Screen.TravelGuide.ARG_COUNTRY, country)
            }
        ),
        travelGuideRepository = repository,
        cityRepository = cityRepository
    )

    /** Cidade já fixa (editar um registro existente, ou criar um novo a partir do Guia global de uma cidade). */
    private fun formViewModel(city: String, state: String? = null, country: String? = null, entryId: String? = null) = TravelGuideEntryFormViewModel(
        savedStateHandle = SavedStateHandle(
            buildMap {
                put(Screen.TravelGuideEntryForm.ARG_CITY, city)
                if (state != null) put(Screen.TravelGuideEntryForm.ARG_STATE, state)
                if (country != null) put(Screen.TravelGuideEntryForm.ARG_COUNTRY, country)
                if (entryId != null) put(Screen.TravelGuideEntryForm.ARG_ENTRY_ID, entryId)
            }
        ),
        travelGuideRepository = repository,
        travelRepository = travelRepository,
        travelDestinationRepository = travelDestinationRepository,
        userPreferences = userPreferences,
        cityRepository = cityRepository
    )

    /** AJUSTE (Guia contextual à viagem): sem cidade fixa — usuário escolhe entre as cidades cadastradas na viagem. */
    private fun contextualFormViewModel(travelId: String) = TravelGuideEntryFormViewModel(
        savedStateHandle = SavedStateHandle(mapOf(Screen.TravelGuideEntryForm.ARG_TRAVEL_ID to travelId)),
        travelGuideRepository = repository,
        travelRepository = travelRepository,
        travelDestinationRepository = travelDestinationRepository,
        userPreferences = userPreferences,
        cityRepository = cityRepository
    )

    // save() never invokes its callback when canSave is false (markSaveAttempted()
    // is called instead) — timing out means "did not save", not a test failure.
    private suspend fun TravelGuideEntryFormViewModel.saveAndAwait(): Boolean {
        val done = CompletableDeferred<Boolean>()
        save { done.complete(true) }
        return try {
            withTimeout(1_000) { done.await() }
        } catch (e: TimeoutCancellationException) {
            false
        }
    }

    private suspend fun TravelGuideEntryFormViewModel.deleteAndAwait() {
        val done = CompletableDeferred<Unit>()
        delete { done.complete(Unit) }
        withTimeout(5_000) { done.await() }
    }

    @Test
    fun `creating a record with only the name filled in saves successfully`() = runBlocking {
        val vm = formViewModel("Gramado")
        vm.uiState.first { it.loaded }

        vm.setName("Restaurante X")
        val saved = vm.saveAndAwait()

        assertTrue(saved)
        val entries = repository.getByCityKey(gramadoKey).first { it.isNotEmpty() }
        assertEquals(1, entries.size)
        assertEquals("Restaurante X", entries.single().name)
        assertNull(entries.single().category)
        assertNull(entries.single().address)
        assertNull(entries.single().contact)
        assertNull(entries.single().phone)
        assertNull(entries.single().notes)
    }

    @Test
    fun `an empty name blocks saving`() = runBlocking {
        val vm = formViewModel("Gramado")
        vm.uiState.first { it.loaded }

        val saved = vm.saveAndAwait()

        assertFalse(saved)
        assertTrue(vm.uiState.value.saveAttempted)
        assertTrue(repository.getByCityKey(gramadoKey).first().isEmpty())
    }

    @Test
    fun `every optional field can be filled in and is persisted exactly as entered`() = runBlocking {
        val vm = formViewModel("Gramado")
        vm.uiState.first { it.loaded }

        vm.setName("Restaurante X")
        vm.setCategory("RESTAURANT")
        vm.setAddress("Rua das Flores, 123")
        vm.setContact("(11) 99999-0000")
        vm.setPhone("(54) 3286-1234")
        vm.setNotes("Pedir o risoto de camarão")
        vm.saveAndAwait()

        val entry = repository.getByCityKey(gramadoKey).first { it.isNotEmpty() }.single()
        assertEquals("RESTAURANT", entry.category)
        assertEquals("Rua das Flores, 123", entry.address)
        assertEquals("(11) 99999-0000", entry.contact)
        // AJUSTE (Telefone): persistido sem máscara (E.164) — ver PhoneFormatTest
        // para a formatação legível usada só na apresentação.
        assertEquals("+555432861234", entry.phone)
        assertEquals("Pedir o risoto de camarão", entry.notes)
    }

    // ── AJUSTE (Guia contextual à viagem — Cidade) ────────────────────

    @Test
    fun `city candidates come only from this trip's registered destinations`() = runBlocking {
        travelDestinationRepository.insertAll(
            listOf(TravelDestinationEntity(id = "d1", travelId = "t1", city = "Canela"))
        )
        val vm = contextualFormViewModel("t1")
        val state = vm.uiState.first { it.loaded }

        assertEquals(listOf("Gramado", "Canela"), state.cityCandidates.map { it.city })
    }

    @Test
    fun `a different trip's destinations never leak into this trip's city candidates`() = runBlocking {
        travelDestinationRepository.insertAll(
            listOf(TravelDestinationEntity(id = "d2", travelId = "t2", city = "Jardim"))
        )
        val vm = contextualFormViewModel("t1")
        val state = vm.uiState.first { it.loaded }

        assertEquals(listOf("Gramado"), state.cityCandidates.map { it.city })
        assertTrue("Jardim" !in state.cityCandidates.map { it.city })
    }

    @Test
    fun `selecting a city candidate persists it linked to the entry`() = runBlocking {
        val vm = contextualFormViewModel("t1")
        vm.uiState.first { it.loaded }
        vm.setName("Restaurante X")
        val candidate = vm.uiState.value.cityCandidates.single { it.city == "Gramado" }
        vm.selectCity(candidate)
        vm.saveAndAwait()

        val entry = repository.getByCityKey(gramadoKey).first { it.isNotEmpty() }.single()
        assertEquals("Gramado", entry.cityName)
    }

    // ── AJUSTE (Telefone) ────────────────────────────────────────────

    @Test
    fun `phone is stored independently of contact — neither field overwrites the other`() = runBlocking {
        val vm = formViewModel("Gramado")
        vm.uiState.first { it.loaded }
        vm.setName("Restaurante X")
        vm.setContact("Fale com o Sr. Silva")
        vm.setPhone("(54) 3286-1234")
        vm.saveAndAwait()

        val entry = repository.getByCityKey(gramadoKey).first { it.isNotEmpty() }.single()
        assertEquals("Fale com o Sr. Silva", entry.contact)
        assertEquals("+555432861234", entry.phone)
    }

    // ── AJUSTE (visualização/edição) ─────────────────────────────────

    @Test
    fun `a newly created entry starts directly in edit mode`() = runBlocking {
        val vm = formViewModel("Gramado")
        val state = vm.uiState.first { it.loaded }

        assertEquals(TravelGuideEntryFormMode.EDIT, state.mode)
    }

    @Test
    fun `opening an existing entry starts in read-only view mode, not edit`() = runBlocking {
        val createVm = formViewModel("Gramado")
        createVm.uiState.first { it.loaded }
        createVm.setName("Restaurante X")
        createVm.saveAndAwait()
        val created = repository.getByCityKey(gramadoKey).first { it.isNotEmpty() }.single()

        val viewVm = formViewModel("Gramado", entryId = created.id)
        val state = viewVm.uiState.first { it.loaded }

        assertEquals(TravelGuideEntryFormMode.VIEW, state.mode)
        assertEquals("Restaurante X", state.name)
    }

    @Test
    fun `tapping Editar switches an existing entry from view to edit mode`() = runBlocking {
        val createVm = formViewModel("Gramado")
        createVm.uiState.first { it.loaded }
        createVm.setName("Restaurante X")
        createVm.saveAndAwait()
        val created = repository.getByCityKey(gramadoKey).first { it.isNotEmpty() }.single()

        val viewVm = formViewModel("Gramado", entryId = created.id)
        viewVm.uiState.first { it.loaded }
        assertEquals(TravelGuideEntryFormMode.VIEW, viewVm.uiState.value.mode)

        viewVm.enterEditMode()

        assertEquals(TravelGuideEntryFormMode.EDIT, viewVm.uiState.value.mode)
        // Entering edit mode never touches the already-loaded field values.
        assertEquals("Restaurante X", viewVm.uiState.value.name)
    }

    @Test
    fun `an old entry saved before the newer optional fields existed still loads normally`() = runBlocking {
        db.travelGuideDao().insert(
            TravelGuideEntryEntity(id = "legacy1", cityKey = gramadoKey, cityName = "Gramado", name = "Registro antigo")
        )

        val viewVm = formViewModel("Gramado", entryId = "legacy1")
        val state = viewVm.uiState.first { it.loaded }

        assertEquals(TravelGuideEntryFormMode.VIEW, state.mode)
        assertEquals("Registro antigo", state.name)
        assertEquals("", state.phone)
    }

    @Test
    fun `editing an existing entry updates it in place without creating a duplicate`() = runBlocking {
        val createVm = formViewModel("Gramado")
        createVm.uiState.first { it.loaded }
        createVm.setName("Nome original")
        createVm.saveAndAwait()
        val created = repository.getByCityKey(gramadoKey).first { it.isNotEmpty() }.single()

        val editVm = formViewModel("Gramado", entryId = created.id)
        editVm.uiState.first { it.loaded }
        assertEquals("Nome original", editVm.uiState.value.name)
        assertTrue(editVm.uiState.value.isEditing)

        editVm.setName("Nome editado")
        editVm.saveAndAwait()

        val entries = repository.getByCityKey(gramadoKey).first { list -> list.any { it.name == "Nome editado" } }
        assertEquals(1, entries.size)
        assertEquals("Nome editado", entries.single().name)
        assertEquals(created.id, entries.single().id)
    }

    @Test
    fun `deleting an entry removes it`() = runBlocking {
        val createVm = formViewModel("Gramado")
        createVm.uiState.first { it.loaded }
        createVm.setName("A apagar")
        createVm.saveAndAwait()
        val created = repository.getByCityKey(gramadoKey).first { it.isNotEmpty() }.single()

        val editVm = formViewModel("Gramado", entryId = created.id)
        editVm.uiState.first { it.loaded }
        editVm.deleteAndAwait()

        val entries = repository.getByCityKey(gramadoKey).first { it.isEmpty() }
        assertTrue(entries.isEmpty())
    }

    @Test
    fun `entries stay scoped to their own city and never leak into another city's list`() = runBlocking {
        val vmGramado = formViewModel("Gramado")
        vmGramado.uiState.first { it.loaded }
        vmGramado.setName("Só de Gramado")
        vmGramado.saveAndAwait()

        val vmBonito = formViewModel("Bonito")
        vmBonito.uiState.first { it.loaded }
        vmBonito.setName("Só de Bonito")
        vmBonito.saveAndAwait()

        val listGramado = listViewModel("Gramado").uiState.first { it.loaded && it.entries.isNotEmpty() }
        val listBonito = listViewModel("Bonito").uiState.first { it.loaded && it.entries.isNotEmpty() }

        assertEquals(1, listGramado.entries.size)
        assertEquals("Só de Gramado", listGramado.entries.single().name)
        assertEquals(1, listBonito.entries.size)
        assertEquals("Só de Bonito", listBonito.entries.single().name)
    }

    @Test
    fun `a city with no guide entries starts with an empty, loaded list`() = runBlocking {
        val state = listViewModel("Gramado").uiState.first { it.loaded }
        assertTrue(state.entries.isEmpty())
    }

    // ── AJUSTE (ordenação alfabética) ─────────────────────────────────

    @Test
    fun `entries are always listed alphabetically by name, regardless of insertion order`() = runBlocking {
        val vmZ = formViewModel("Gramado"); vmZ.uiState.first { it.loaded }
        vmZ.setName("Zebra Bar"); vmZ.saveAndAwait()
        val vmA = formViewModel("Gramado"); vmA.uiState.first { it.loaded }
        vmA.setName("Água na Boca"); vmA.saveAndAwait()
        val vmM = formViewModel("Gramado"); vmM.uiState.first { it.loaded }
        vmM.setName("Mercado Central"); vmM.saveAndAwait()

        val state = listViewModel("Gramado").uiState.first { it.loaded && it.entries.size == 3 }

        assertEquals(listOf("Água na Boca", "Mercado Central", "Zebra Bar"), state.entries.map { it.name })
    }

    @Test
    fun `renaming an entry re-sorts the list without a manual refresh`() = runBlocking {
        val vmA = formViewModel("Gramado"); vmA.uiState.first { it.loaded }
        vmA.setName("Alfa"); vmA.saveAndAwait()
        val created = repository.getByCityKey(gramadoKey).first { it.isNotEmpty() }.single()
        val vmB = formViewModel("Gramado"); vmB.uiState.first { it.loaded }
        vmB.setName("Beta"); vmB.saveAndAwait()

        // Rename "Alfa" to something that alphabetically sorts after "Beta".
        val editVm = formViewModel("Gramado", entryId = created.id)
        editVm.uiState.first { it.loaded }
        editVm.setName("Zeta")
        editVm.saveAndAwait()

        val state = listViewModel("Gramado").uiState.first { it.loaded && it.entries.any { e -> e.name == "Zeta" } }
        assertEquals(listOf("Beta", "Zeta"), state.entries.map { it.name })
    }

    @Test
    fun `deleting an entry keeps the remaining list sorted`() = runBlocking {
        val vmB = formViewModel("Gramado"); vmB.uiState.first { it.loaded }
        vmB.setName("Bravo"); vmB.saveAndAwait()
        val toDelete = repository.getByCityKey(gramadoKey).first { it.isNotEmpty() }.single()
        val vmA = formViewModel("Gramado"); vmA.uiState.first { it.loaded }
        vmA.setName("Alfa"); vmA.saveAndAwait()
        val vmC = formViewModel("Gramado"); vmC.uiState.first { it.loaded }
        vmC.setName("Charlie"); vmC.saveAndAwait()

        val editVm = formViewModel("Gramado", entryId = toDelete.id)
        editVm.uiState.first { it.loaded }
        editVm.deleteAndAwait()

        val state = listViewModel("Gramado").uiState.first { it.loaded && it.entries.size == 2 }
        assertEquals(listOf("Alfa", "Charlie"), state.entries.map { it.name })
    }
}
