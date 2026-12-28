package com.dantweet.loungeflightcontrol.ui.screens.cards

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.UtilizacaoRepository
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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TimeZone

/**
 * AJUSTE 1 (data de validade deslocada -1 dia): DatePickerState.selectedDateMillis
 * is UTC midnight of the picked day; formatting it with a device-default-timezone
 * SimpleDateFormat rolled it back to the previous LOCAL day for any timezone
 * behind UTC. Runs with a fixed UTC-3 default timezone (Brazil) — the exact
 * timezone the original bug report came from — so the test fails the same way
 * the real bug did if the fix regresses.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CardEditValidadeDateRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var cardRepository: CardRepository
    private lateinit var beneficioRepository: BeneficioRepository
    private lateinit var programRepository: ProgramRepository
    private lateinit var utilizacaoRepository: UtilizacaoRepository
    private val programId = "priority_pass"
    private lateinit var originalTimeZone: TimeZone

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo")) // UTC-3

        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        cardRepository = CardRepository(db.cardDao())
        beneficioRepository = BeneficioRepository(db.beneficioDao())
        programRepository = ProgramRepository(db.programDao())
        utilizacaoRepository = UtilizacaoRepository(db.utilizacaoDao())
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
        Dispatchers.resetMain()
        db.close()
    }

    // Same "UTC midnight of the picked day" shape DatePickerState.selectedDateMillis
    // always produces, regardless of device timezone.
    private fun pickerMillisFor(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun viewModel(): CardEditViewModel = CardEditViewModel(
        savedStateHandle = SavedStateHandle(),
        cardRepository = cardRepository,
        beneficioRepository = beneficioRepository,
        programRepository = programRepository,
        utilizacaoRepository = utilizacaoRepository,
        db = db
    )

    private suspend fun CardEditViewModel.saveAndAwait() {
        val done = CompletableDeferred<Unit>()
        save { done.complete(Unit) }
        withTimeout(5_000) { done.await() }
    }

    @Test
    fun `selecting 31-12 displays 31-12, never 30-12`() = runBlocking {
        db.programDao().insert(ProgramEntity(programId, "Priority Pass", "PP", "#1B4F8A"))
        val vm = viewModel()
        vm.uiState.first { it.benefits.isNotEmpty() }

        vm.setBenefitValidadeMillis(programId, pickerMillisFor(2026, 12, 31))

        val validade = vm.uiState.value.benefits.first { it.programId == programId }.validade
        assertEquals("31/12/2026", validade)
    }

    @Test
    fun `selecting 15-08 displays 15-08 exactly`() = runBlocking {
        db.programDao().insert(ProgramEntity(programId, "Priority Pass", "PP", "#1B4F8A"))
        val vm = viewModel()
        vm.uiState.first { it.benefits.isNotEmpty() }

        vm.setBenefitValidadeMillis(programId, pickerMillisFor(2026, 8, 15))

        val validade = vm.uiState.value.benefits.first { it.programId == programId }.validade
        assertEquals("15/08/2026", validade)
    }

    @Test
    fun `the persisted dataVencimento round-trips to the exact date the user picked`() = runBlocking {
        db.programDao().insert(ProgramEntity(programId, "Priority Pass", "PP", "#1B4F8A"))
        val vm = viewModel()
        vm.uiState.first { it.benefits.isNotEmpty() }

        vm.setName("Cartão Teste")
        vm.setBank("Banco Teste")
        vm.toggleBenefit(programId)
        vm.setBenefitValidadeMillis(programId, pickerMillisFor(2026, 12, 31))
        vm.saveAndAwait()

        val beneficio = db.beneficioDao().getAllList().first { it.programId == programId }
        val storedDate = Instant.ofEpochMilli(beneficio.dataVencimento!!).atZone(ZoneId.systemDefault()).toLocalDate()
        assertEquals(LocalDate.of(2026, 12, 31), storedDate)
    }
}
