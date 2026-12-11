package com.dantweet.loungeflightcontrol.ui.screens.cards

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.db.MIGRATION_43_44
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.data.repository.UtilizacaoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** AJUSTE (ordenar cartões arrastando): ordem gravada no banco, só na tela de Cartões. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CardReorderRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: CardRepository
    private lateinit var viewModel: CardsViewModel

    private fun card(id: String, createdAt: Long, sortOrder: Int = 0) = CardEntity(
        id = id, name = id, bank = "Banco", network = "Visa", last4 = "1234",
        gradientStart = "#000000", gradientEnd = "#333333", accentColor = "#FFFFFF",
        createdAt = createdAt, sortOrder = sortOrder
    )

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        repository = CardRepository(db.cardDao())
        viewModel = CardsViewModel(
            cardRepository = repository,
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

    private suspend fun screenIds(): List<String> =
        viewModel.uiState.first { !it.loading && it.cards.isNotEmpty() }.cards.map { it.card.id }

    @Test
    fun `sem ordem escolhida a tela continua mostrando o mais recente primeiro`() = runBlocking {
        db.cardDao().insertAll(listOf(card("antigo", 1_000), card("meio", 2_000), card("novo", 3_000)))
        assertEquals(listOf("novo", "meio", "antigo"), screenIds())
    }

    @Test
    fun `ordem arrastada e gravada no banco e a tela segue ela`() = runBlocking {
        db.cardDao().insertAll(listOf(card("a", 1_000), card("b", 2_000), card("c", 3_000)))
        assertEquals(listOf("c", "b", "a"), screenIds())

        viewModel.reorderCards(listOf("a", "c", "b"))

        assertEquals(listOf("a", "c", "b"), viewModel.uiState.first { it.cards.map { c -> c.card.id } == listOf("a", "c", "b") }.cards.map { it.card.id })
        val gravado = db.cardDao().getAllList().associate { it.id to it.sortOrder }
        assertEquals(mapOf("a" to 0, "c" to 1, "b" to 2), gravado)
    }

    @Test
    fun `outras telas continuam pela data de cadastro`() = runBlocking {
        db.cardDao().insertAll(listOf(card("a", 1_000), card("b", 2_000), card("c", 3_000)))
        repository.updateOrder(listOf("c", "a", "b"))
        assertEquals(listOf("a", "b", "c"), repository.getActiveCards().first().map { it.id })
    }

    @Test
    fun `cartao novo entra no topo e editar mantem a posicao`() = runBlocking {
        db.cardDao().insertAll(listOf(card("a", 1_000), card("b", 2_000)))
        repository.updateOrder(listOf("a", "b"))

        repository.insert(card("novo", 3_000, sortOrder = repository.nextTopSortOrder()))
        assertEquals(listOf("novo", "a", "b"), screenIds())

        val b = db.cardDao().getById("b")!!
        repository.update(b.copy(name = "B editado"))
        assertEquals(1, db.cardDao().getById("b")!!.sortOrder)
        assertEquals(listOf("novo", "a", "b"), screenIds())
    }

    @Test
    fun `primeiro cartao cadastrado comeca na posicao zero`() = runBlocking {
        assertEquals(0, repository.nextTopSortOrder())
    }

    @Test
    fun `migracao 43 para 44 numera os cartoes na ordem que a tela ja mostrava`() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(43) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        // Tabela `cards` exatamente como no schema 43.
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `cards` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `bank` TEXT NOT NULL, " +
                                "`network` TEXT NOT NULL, `last4` TEXT NOT NULL, `gradientStart` TEXT NOT NULL, `gradientEnd` TEXT NOT NULL, " +
                                "`accentColor` TEXT NOT NULL, `observacoes` TEXT NOT NULL, `isActive` INTEGER NOT NULL, " +
                                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                    }

                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqlite = helper.writableDatabase
        listOf("antigo" to 1_000L, "novo" to 3_000L, "meio" to 2_000L).forEach { (id, createdAt) ->
            sqlite.execSQL(
                "INSERT INTO cards VALUES (?, ?, 'Banco', 'Visa', '1234', '#000', '#333', '#FFF', '', 1, ?)",
                arrayOf<Any>(id, id, createdAt)
            )
        }

        MIGRATION_43_44.migrate(sqlite)

        val ordem = mutableMapOf<String, Int>()
        sqlite.query("SELECT id, sortOrder FROM cards").use { c ->
            while (c.moveToNext()) ordem[c.getString(0)] = c.getInt(1)
        }
        assertEquals(mapOf("novo" to 0, "meio" to 1, "antigo" to 2), ordem)
        helper.close()
    }

    @Test
    fun `backup antigo sem o campo de ordem restaura com a ordem padrao`() {
        val json = Json { ignoreUnknownKeys = true }
        val antigo = """
            {"id":"c1","name":"Cartão","bank":"Banco","network":"Visa","last4":"1234",
             "gradientStart":"#000","gradientEnd":"#333","accentColor":"#FFF",
             "observacoes":"","isActive":true,"createdAt":1000}
        """.trimIndent()
        assertEquals(0, json.decodeFromString<CardEntity>(antigo).sortOrder)
    }

    @Test
    fun `empate de posicao cai na regra anterior, mais recente primeiro`() {
        val ordenados = listOf(card("x", 1_000, 0), card("y", 2_000, 0), card("z", 500, -1)).sortedWith(CARDS_SCREEN_ORDER)
        assertEquals(listOf("z", "y", "x"), ordenados.map { it.id })
    }
}
