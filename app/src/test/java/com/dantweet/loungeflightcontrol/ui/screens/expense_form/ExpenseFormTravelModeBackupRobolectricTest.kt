package com.dantweet.loungeflightcontrol.ui.screens.expense_form

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupPreferences
import com.dantweet.loungeflightcontrol.data.cloud.TravelModeBackupWorker
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * AJUSTE 3 (Backup no Modo Viagem — debounce de 30s): confirma, sem esperar
 * 30s reais nem mockar o `CloudBackupManager`, que:
 * 1. `save()` chama `onSaved()` de forma síncrona — a despesa é persistida e a
 *    UI é liberada ANTES de qualquer decisão de backup ser tomada, ao
 *    contrário do comportamento anterior (`runCatching { triggerTravelModeBackupIfNeeded() }`
 *    aguardava a chamada de rede antes de `onSaved()`).
 * 2. Uma despesa elegível (preferência ativada + hoje dentro do período da
 *    viagem) agenda EXATAMENTE UM `WorkManager` único
 *    (`TravelModeBackupWorker.WORK_NAME`), nunca dispara o upload
 *    diretamente.
 * 3. Uma segunda despesa elegível, salva logo em seguida, REAGENDA o mesmo
 *    trabalho único (`ExistingWorkPolicy.REPLACE` — mesmo nome, ainda
 *    exatamente 1 entrada, mas com um novo id de agendamento) em vez de
 *    empilhar um segundo backup — é isso que implementa o "reinício da janela
 *    de 30s" sem precisar de um `delay()` em memória.
 * 4. Preferência desativada ou despesa fora do período da viagem não agenda
 *    nada.
 *
 * `WorkManagerTestInitHelper` + `SynchronousExecutor` substituem o
 * `androidx.startup`/`Configuration.Provider` reais do app só para este
 * teste — o próprio `TravelModeBackupWorker.doWork()` (que chama
 * `CloudBackupManager.backupNow()`) não é exercido aqui: rede/autenticação
 * real do Google Drive estão fora de escopo, mesma fronteira já documentada
 * em `ManageCloudBackupsSizeRobolectricTest`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ExpenseFormTravelModeBackupRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var tripParticipantRepository: TripParticipantRepository
    private lateinit var userPreferences: UserPreferences
    private lateinit var travelRepository: TravelRepository
    private lateinit var cloudBackupPreferences: CloudBackupPreferences
    private lateinit var appContext: android.content.Context
    private val ownerId = "owner_travel_mode"

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        appContext = context

        val workConfig = Configuration.Builder().setExecutor(SynchronousExecutor()).build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, workConfig)

        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        travelRepository = TravelRepository(db.travelDao())
        expenseRepository = ExpenseRepository(db, db.expenseDao(), db.expenseShareDao(), db.settlementDao(), db.flightDao(), db.travelLodgingDao(), db.travelCarRentalDao(), db.travelOtherTransportDao())
        tripParticipantRepository = TripParticipantRepository(db.tripParticipantDao())
        userPreferences = UserPreferences(context)
        cloudBackupPreferences = CloudBackupPreferences(context)
        cloudBackupPreferences.setSignedInEmail("tester@example.com")
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun ongoingTravelId(): String {
        val id = "trip_ongoing_${System.nanoTime()}"
        val today = LocalDate.now()
        runBlocking {
            travelRepository.save(
                TravelEntity(
                    id = id,
                    destinationCity = "Gramado",
                    destinationState = "RS",
                    startDate = today.minusDays(1).toString(),
                    endDate = today.plusDays(1).toString(),
                    createdAt = 0L
                )
            )
            tripParticipantRepository.insertAll(
                listOf(TripParticipantEntity(id = ownerId, tripId = id, name = "Daniel", isOwner = true))
            )
        }
        return id
    }

    private fun viewModel(travelId: String): ExpenseFormViewModel = ExpenseFormViewModel(
        savedStateHandle = SavedStateHandle(mapOf(Screen.ExpenseForm.ARG_TRAVEL_ID to travelId)),
        expenseRepository = expenseRepository,
        tripParticipantRepository = tripParticipantRepository,
        userPreferences = userPreferences,
        travelRepository = travelRepository,
        cloudBackupPreferences = cloudBackupPreferences,
        appContext = appContext
    )

    private fun workInfos(): List<WorkInfo> =
        WorkManager.getInstance(appContext).getWorkInfosForUniqueWork(TravelModeBackupWorker.WORK_NAME).get()

    private fun fillAndSave(vm: ExpenseFormViewModel, description: String): Boolean {
        vm.setDescription(description)
        vm.setAmountRawText("50,00")
        val saved = java.util.concurrent.CountDownLatch(1)
        vm.save { saved.countDown() }
        // save() persists inside a Room transaction, which runs on Room's own
        // transaction thread — wait for it instead of racing it.
        return saved.await(5, java.util.concurrent.TimeUnit.SECONDS)
    }

    /** The debounce is scheduled right after onSaved(), still off the test thread. */
    private fun awaitWorkInfos(condition: (List<WorkInfo>) -> Boolean): List<WorkInfo> {
        val deadline = System.currentTimeMillis() + 5_000
        while (true) {
            val infos = workInfos()
            if (condition(infos) || System.currentTimeMillis() > deadline) return infos
            Thread.sleep(20)
        }
    }

    @Test
    fun `saving an expense calls onSaved immediately, without waiting for any backup decision`() = runBlocking {
        cloudBackupPreferences.setTravelModeBackupEnabled(true)
        val travelId = ongoingTravelId()
        val vm = viewModel(travelId)
        vm.uiState.first { it.loaded }

        val saved = fillAndSave(vm, "Jantar")
        assertTrue("onSaved() deveria ter sido chamado logo após salvar, sem depender de backup", saved)
        assertEquals(1, expenseRepository.getByTripList(travelId).size)
    }

    @Test
    fun `an eligible expense schedules exactly one debounced WorkManager job`() = runBlocking {
        cloudBackupPreferences.setTravelModeBackupEnabled(true)
        val travelId = ongoingTravelId()
        val vm = viewModel(travelId)
        vm.uiState.first { it.loaded }

        fillAndSave(vm, "Almoço")

        val infos = awaitWorkInfos { it.isNotEmpty() }
        assertEquals(1, infos.size)
        assertEquals(WorkInfo.State.ENQUEUED, infos.first().state)
    }

    @Test
    fun `a second eligible expense reschedules (debounces) the same unique work instead of stacking a second one`() = runBlocking {
        cloudBackupPreferences.setTravelModeBackupEnabled(true)
        val travelId = ongoingTravelId()
        val vm = viewModel(travelId)
        vm.uiState.first { it.loaded }

        fillAndSave(vm, "Despesa 1")
        val firstId = awaitWorkInfos { it.isNotEmpty() }.single().id

        // v3.3.72: cada despesa é um formulário novo (como no app) — o mesmo formulário só grava uma vez.
        val vm2 = viewModel(travelId).also { it.uiState.first { s -> s.loaded } }
        fillAndSave(vm2, "Despesa 2")
        val afterSecond = awaitWorkInfos { infos -> infos.isNotEmpty() && infos.none { it.id == firstId } }
        assertEquals("ExistingWorkPolicy.REPLACE deve manter só 1 entrada para o trabalho único", 1, afterSecond.size)
        assertNotEquals("o reagendamento deve gerar um novo WorkRequest (janela de 30s reiniciada)", firstId, afterSecond.single().id)

        val secondId = afterSecond.single().id
        val vm3 = viewModel(travelId).also { it.uiState.first { s -> s.loaded } }
        fillAndSave(vm3, "Despesa 3")
        val afterThird = awaitWorkInfos { infos -> infos.isNotEmpty() && infos.none { it.id == secondId } }
        assertEquals(1, afterThird.size)
        assertEquals(3, expenseRepository.getByTripList(travelId).size)
    }

    @Test
    fun `no work is scheduled when Backup no Modo Viagem is disabled`() = runBlocking {
        cloudBackupPreferences.setTravelModeBackupEnabled(false)
        val travelId = ongoingTravelId()
        val vm = viewModel(travelId)
        vm.uiState.first { it.loaded }

        fillAndSave(vm, "Despesa fora do modo viagem")

        assertTrue(workInfos().none { it.state == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun `no work is scheduled when today is outside the trip's date range`() = runBlocking {
        cloudBackupPreferences.setTravelModeBackupEnabled(true)
        val pastTravelId = "trip_past_${System.nanoTime()}"
        val today = LocalDate.now()
        travelRepository.save(
            TravelEntity(
                id = pastTravelId,
                destinationCity = "Bariloche",
                destinationState = null,
                startDate = today.minusDays(20).toString(),
                endDate = today.minusDays(15).toString(),
                createdAt = 0L
            )
        )
        tripParticipantRepository.insertAll(
            listOf(TripParticipantEntity(id = "owner2", tripId = pastTravelId, name = "Daniel", isOwner = true))
        )
        val vm = viewModel(pastTravelId)
        vm.uiState.first { it.loaded }

        fillAndSave(vm, "Despesa de viagem já encerrada")

        assertTrue(workInfos().none { it.state == WorkInfo.State.ENQUEUED })
    }
}
