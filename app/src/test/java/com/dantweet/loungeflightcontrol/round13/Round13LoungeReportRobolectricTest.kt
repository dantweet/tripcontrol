package com.dantweet.loungeflightcontrol.round13

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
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
import com.dantweet.loungeflightcontrol.ui.screens.lounge_detail.LoungeDetailScreen
import com.dantweet.loungeflightcontrol.ui.screens.lounge_detail.LoungeDetailViewModel
import com.dantweet.loungeflightcontrol.ui.screens.lounge_detail.LoungeErrorReport
import com.dantweet.loungeflightcontrol.ui.theme.SalasVipTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Rodada 13, item 2: "Reportar erro" abre o e-mail preenchido, só em sala padrão. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "pt")
class Round13LoungeReportRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        try {
            if (::db.isInitialized) db.close()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `email intent goes to the project address with lounge name and id in the subject`() {
        val intent = LoungeErrorReport.intent("Break Travel Lounge", "seed_cwb_break_travel_lounge")
        assertEquals(Intent.ACTION_SENDTO, intent.action)
        assertEquals("mailto", intent.data?.scheme)
        assertArrayEquals(arrayOf("tripcontrol@dantweet.com.br"), intent.getStringArrayExtra(Intent.EXTRA_EMAIL))
        assertEquals(
            "Erro na sala: Break Travel Lounge [seed_cwb_break_travel_lounge]",
            intent.getStringExtra(Intent.EXTRA_SUBJECT)
        )
    }

    private fun show(sala: SalaVipEntity) {
        runBlocking { db.salaVipDao().insertSala(sala) }
        val vm = LoungeDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Screen.LoungeDetail.ARG to sala.id)),
            salaRepository = SalaVipRepository(db.salaVipDao()),
            cardRepository = CardRepository(db.cardDao()),
            programRepository = ProgramRepository(db.programDao()),
            beneficioRepository = BeneficioRepository(db.beneficioDao()),
            utilizacaoRepository = UtilizacaoRepository(db.utilizacaoDao())
        )
        compose.setContent {
            SalasVipTheme(darkTheme = false) {
                LoungeDetailScreen(
                    onBack = {}, onRegister = {}, onEdit = {}, onEditRules = {},
                    onEditLocalizacao = {}, onDeleted = {}, viewModel = vm
                )
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithContentDescription("Editar sala").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `standard lounge shows the report button next to edit`() {
        show(SalaVipEntity(id = "seed_test", nome = "Sala Padrão", codigoIATA = "GRU", cidade = "São Paulo"))
        compose.waitUntil(5_000) {
            compose.onAllNodesWithContentDescription("Reportar erro na sala").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Reportar erro na sala").assertIsDisplayed()
    }

    @Test
    fun `lounge created by the user has no report button`() {
        show(SalaVipEntity(id = "custom_1", nome = "Minha sala", codigoIATA = "AJU", cidade = "Aracaju", isCustom = true))
        compose.waitUntil(5_000) {
            compose.onAllNodesWithContentDescription("Excluir sala").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(0, compose.onAllNodesWithContentDescription("Reportar erro na sala").fetchSemanticsNodes().size)
    }
}
