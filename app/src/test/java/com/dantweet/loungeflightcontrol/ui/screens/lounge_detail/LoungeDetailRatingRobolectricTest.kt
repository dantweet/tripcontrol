package com.dantweet.loungeflightcontrol.ui.screens.lounge_detail

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.data.repository.UtilizacaoRepository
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
 * AJUSTE 2.1: tapping a star count persists `avaliacao` immediately (no edit
 * screen, no Save button) — same narrow single-column DAO update shape as
 * the already-existing toggleFavorite()/setFavorita, reused here for rating.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class LoungeDetailRatingRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var salaRepository: SalaVipRepository
    private val loungeId = "seed_test_lounge"

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        salaRepository = SalaVipRepository(db.salaVipDao())
        db.salaVipDao().insertSala(
            SalaVipEntity(id = loungeId, nome = "Sala Teste", codigoIATA = "GRU", cidade = "São Paulo", avaliacao = 0f)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        db.close()
    }

    private fun viewModel(): LoungeDetailViewModel = LoungeDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf(Screen.LoungeDetail.ARG to loungeId)),
        salaRepository = salaRepository,
        cardRepository = CardRepository(db.cardDao()),
        programRepository = ProgramRepository(db.programDao()),
        beneficioRepository = BeneficioRepository(db.beneficioDao()),
        utilizacaoRepository = UtilizacaoRepository(db.utilizacaoDao())
    )

    @Test
    fun `tapping 1 star saves 1_0 immediately`() = runBlocking {
        val vm = viewModel()
        vm.uiState.first { it.sala != null }

        vm.setAvaliacao(1)

        val updated = vm.uiState.first { it.sala?.sala?.avaliacao == 1f }
        assertEquals(1f, updated.sala!!.sala.avaliacao)
        assertEquals(1f, db.salaVipDao().getSalaById(loungeId)!!.avaliacao)
    }

    @Test
    fun `tapping 3 stars saves 3_0 immediately`() = runBlocking {
        val vm = viewModel()
        vm.uiState.first { it.sala != null }

        vm.setAvaliacao(3)

        val updated = vm.uiState.first { it.sala?.sala?.avaliacao == 3f }
        assertEquals(3f, updated.sala!!.sala.avaliacao)
    }

    @Test
    fun `tapping 5 stars saves 5_0 immediately`() = runBlocking {
        val vm = viewModel()
        vm.uiState.first { it.sala != null }

        vm.setAvaliacao(5)

        val updated = vm.uiState.first { it.sala?.sala?.avaliacao == 5f }
        assertEquals(5f, updated.sala!!.sala.avaliacao)
        assertEquals(5f, db.salaVipDao().getSalaById(loungeId)!!.avaliacao)
    }

    @Test
    fun `changing an existing rating overwrites it`() = runBlocking {
        val vm = viewModel()
        vm.uiState.first { it.sala != null }
        vm.setAvaliacao(2)
        vm.uiState.first { it.sala?.sala?.avaliacao == 2f }

        vm.setAvaliacao(4)

        val updated = vm.uiState.first { it.sala?.sala?.avaliacao == 4f }
        assertEquals(4f, updated.sala!!.sala.avaliacao)
        assertEquals(4f, db.salaVipDao().getSalaById(loungeId)!!.avaliacao)
    }

    @Test
    fun `undoing a rating (tapping the current star again) clears it back to no rating, not note 0`() = runBlocking {
        val vm = viewModel()
        vm.uiState.first { it.sala != null }
        vm.setAvaliacao(3)
        vm.uiState.first { it.sala?.sala?.avaliacao == 3f }

        // RatingFooter's onClick maps re-tapping the current star to setAvaliacao(0) —
        // reusing the lounge's pre-existing "sem avaliação" representation (0f),
        // not a new field.
        vm.setAvaliacao(0)

        val updated = vm.uiState.first { it.sala?.sala?.avaliacao == 0f }
        assertEquals(0f, updated.sala!!.sala.avaliacao)
        assertEquals(0f, db.salaVipDao().getSalaById(loungeId)!!.avaliacao)
    }

    @Test
    fun `a lounge never rated starts in the no-rating state`() = runBlocking {
        val vm = viewModel()
        val state = vm.uiState.first { it.sala != null }
        assertEquals(0f, state.sala!!.sala.avaliacao)
    }

    @Test
    fun `rating a standard lounge does not require entering the edit screen or a save button`() = runBlocking {
        // A STANDARD (isCustom = false) lounge — normally most structural fields
        // are locked, but avaliacao must remain directly settable regardless,
        // exactly as favorita already is via toggleFavorite().
        val vm = viewModel()
        vm.uiState.first { it.sala != null }
        assertEquals(false, vm.uiState.value.sala!!.sala.isCustom)

        vm.setAvaliacao(4)

        assertEquals(4f, db.salaVipDao().getSalaById(loungeId)!!.avaliacao)
    }
}
