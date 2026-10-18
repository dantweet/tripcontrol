package com.dantweet.loungeflightcontrol.ui.screens.cards

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TIPO_ILIMITADO
import com.dantweet.loungeflightcontrol.data.local.entity.TIPO_LIMITADO
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.data.repository.UtilizacaoRepository
import com.dantweet.loungeflightcontrol.domain.model.CardSaldo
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
 * Reproduces the exact "Elo Diners" bug report: a card with an Ilimitado
 * Bradesco Lounge benefit AND a 4-of-4 Priority Pass benefit must show BOTH
 * in Meus Cartões — not collapse into a single card-wide status.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CardsViewModelRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var viewModel: CardsViewModel

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        db.programDao().insertAll(
            listOf(
                ProgramEntity("bradesco_lounge", "Bradesco Lounge", "BL", "#CC0000"),
                ProgramEntity("priority_pass", "Priority Pass", "PP", "#1B4F8A"),
                ProgramEntity("loungekey", "Lounge Key", "LK", "#3A3A3A")
            )
        )

        db.cardDao().insert(
            CardEntity(
                id = "card_elo_diners",
                name = "Elo Diners",
                bank = "Elo",
                network = "Diners",
                last4 = "1234",
                gradientStart = "#000000",
                gradientEnd = "#333333",
                accentColor = "#FFFFFF"
            )
        )
        db.beneficioDao().insert(
            BeneficioEntity(
                id = "ben_bl",
                cardId = "card_elo_diners",
                programId = "bradesco_lounge",
                tipoBeneficio = TIPO_ILIMITADO,
                quantidadeAcessos = null,
                dataVencimento = null
            )
        )
        db.beneficioDao().insert(
            BeneficioEntity(
                id = "ben_pp",
                cardId = "card_elo_diners",
                programId = "priority_pass",
                tipoBeneficio = TIPO_LIMITADO,
                quantidadeAcessos = 4,
                dataVencimento = null
            )
        )

        // A second card with a single benefit — must keep working exactly as before.
        db.cardDao().insert(
            CardEntity(
                id = "card_single",
                name = "Cartão Simples",
                bank = "Banco",
                network = "Visa",
                last4 = "5678",
                gradientStart = "#000000",
                gradientEnd = "#333333",
                accentColor = "#FFFFFF"
            )
        )
        db.beneficioDao().insert(
            BeneficioEntity(
                id = "ben_lk",
                cardId = "card_single",
                programId = "loungekey",
                tipoBeneficio = TIPO_LIMITADO,
                quantidadeAcessos = 2,
                dataVencimento = null
            )
        )

        viewModel = CardsViewModel(
            cardRepository = CardRepository(db.cardDao()),
            programRepository = ProgramRepository(db.programDao()),
            beneficioRepository = BeneficioRepository(db.beneficioDao()),
            salaRepository = SalaVipRepository(db.salaVipDao()),
            utilizacaoRepository = UtilizacaoRepository(db.utilizacaoDao())
        )
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `card with two benefits shows both, each with its own saldo`() = runBlocking {
        val state = viewModel.uiState.first { !it.loading }
        val eloDiners = state.cards.first { it.card.id == "card_elo_diners" }

        assertEquals(2, eloDiners.benefits.size)

        val bl = eloDiners.benefits.first { it.program.id == "bradesco_lounge" }
        assertEquals(CardSaldo.Unlimited, bl.saldo)

        val pp = eloDiners.benefits.first { it.program.id == "priority_pass" }
        assertTrue(pp.saldo is CardSaldo.Finite)
        assertEquals(4, (pp.saldo as CardSaldo.Finite).total)
        assertEquals(4, (pp.saldo as CardSaldo.Finite).remaining)
    }

    @Test
    fun `card with a single benefit keeps working exactly as before`() = runBlocking {
        val state = viewModel.uiState.first { !it.loading }
        val single = state.cards.first { it.card.id == "card_single" }

        assertEquals(1, single.benefits.size)
        val lk = single.benefits.first()
        assertEquals("loungekey", lk.program.id)
        assertTrue(lk.saldo is CardSaldo.Finite)
        assertEquals(2, (lk.saldo as CardSaldo.Finite).total)
    }
}
