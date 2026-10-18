package com.dantweet.loungeflightcontrol.ui.screens.lounges

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TIPO_ILIMITADO
import com.dantweet.loungeflightcontrol.data.local.entity.TIPO_LIMITADO
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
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
 * AJUSTE 2: the "Programas de Acesso" filter chips on the Salas VIP list must
 * reflect only programs the user actually has via some card's benefício —
 * never the full program catalog, and never gated by remaining saldo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class LoungesViewModelProgramFilterRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var viewModel: LoungesViewModel

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        db.programDao().insertAll(
            listOf(
                ProgramEntity("priority_pass", "Priority Pass", "PP", "#1B4F8A"),
                ProgramEntity("loungekey", "Lounge Key", "LK", "#3A3A3A"),
                ProgramEntity("dragon_pass", "Dragon Pass", "DP", "#1A1A2E"), // not on any card
                ProgramEntity("bradesco_lounge", "Bradesco Lounge", "BL", "#CC0000"), // not on any card
                ProgramEntity("brb_lounge", "BRB Lounge", "BRB", "#000000"), // not on any card
                ProgramEntity("amex_global_lounge_collection", "Amex Lounge", "AMX", "#006FC9"),
                ProgramEntity("nomad_pass", "Nomad Pass", "NP", "#FFD400"),
                ProgramEntity("custom_program_user", "Meu Programa", "MP", "#00FF00") // user-created
            )
        )

        fun card(id: String) = CardEntity(
            id = id, name = id, bank = "Banco", network = "Visa", last4 = "0000",
            gradientStart = "#000000", gradientEnd = "#333333", accentColor = "#FFFFFF"
        )

        // Cartão A: PP com 4 acessos
        db.cardDao().insert(card("card_a"))
        db.beneficioDao().insert(
            BeneficioEntity("ben_pp", "card_a", "priority_pass", TIPO_LIMITADO, 4, null)
        )

        // Cartão B: LK ilimitado
        db.cardDao().insert(card("card_b"))
        db.beneficioDao().insert(
            BeneficioEntity("ben_lk", "card_b", "loungekey", TIPO_ILIMITADO, null, null)
        )

        // Cartão C: AMX com 0 acessos restantes
        db.cardDao().insert(card("card_c"))
        db.beneficioDao().insert(
            BeneficioEntity("ben_amx", "card_c", "amex_global_lounge_collection", TIPO_LIMITADO, 0, null)
        )

        // Cartão D: NP com 2 acessos + também PP (mesmo programa que o Cartão A -> não deve duplicar)
        db.cardDao().insert(card("card_d"))
        db.beneficioDao().insert(
            BeneficioEntity("ben_np", "card_d", "nomad_pass", TIPO_LIMITADO, 2, null)
        )
        db.beneficioDao().insert(
            BeneficioEntity("ben_pp2", "card_d", "priority_pass", TIPO_LIMITADO, 4, null)
        )

        // Cartão E: programa personalizado do usuário
        db.cardDao().insert(card("card_e"))
        db.beneficioDao().insert(
            BeneficioEntity("ben_custom", "card_e", "custom_program_user", TIPO_LIMITADO, 1, null)
        )

        val context2 = context
        viewModel = LoungesViewModel(
            salaRepository = SalaVipRepository(db.salaVipDao()),
            cardRepository = CardRepository(db.cardDao()),
            beneficioRepository = BeneficioRepository(db.beneficioDao()),
            programRepository = ProgramRepository(db.programDao()),
            travelRepository = TravelRepository(db.travelDao()),
            flightRepository = FlightRepository(db.flightDao()),
            userPreferences = UserPreferences(context2)
        )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `filter chips show only programs present in some card benefício`() = runBlocking {
        val state = viewModel.uiState.first { it.programs.isNotEmpty() }
        val ids = state.programs.map { it.id }.toSet()

        assertEquals(
            setOf("priority_pass", "loungekey", "amex_global_lounge_collection", "nomad_pass", "custom_program_user"),
            ids
        )
    }

    @Test
    fun `a program not linked to any card benefício does not appear as a filter`() = runBlocking {
        val state = viewModel.uiState.first { it.programs.isNotEmpty() }
        val ids = state.programs.map { it.id }.toSet()

        assertFalse("dragon_pass" in ids)
        assertFalse("bradesco_lounge" in ids)
        assertFalse("brb_lounge" in ids)
    }

    @Test
    fun `a program with zero remaining saldo still appears as a filter`() = runBlocking {
        val state = viewModel.uiState.first { it.programs.isNotEmpty() }
        assertTrue(state.programs.any { it.id == "amex_global_lounge_collection" })
    }

    @Test
    fun `an unlimited benefício's program appears as a filter`() = runBlocking {
        val state = viewModel.uiState.first { it.programs.isNotEmpty() }
        assertTrue(state.programs.any { it.id == "loungekey" })
    }

    @Test
    fun `a program present on multiple cards appears only once`() = runBlocking {
        val state = viewModel.uiState.first { it.programs.isNotEmpty() }
        assertEquals(1, state.programs.count { it.id == "priority_pass" })
    }

    @Test
    fun `a user-created (custom) program with a benefício also appears as a filter`() = runBlocking {
        val state = viewModel.uiState.first { it.programs.isNotEmpty() }
        assertTrue(state.programs.any { it.id == "custom_program_user" })
    }
}
