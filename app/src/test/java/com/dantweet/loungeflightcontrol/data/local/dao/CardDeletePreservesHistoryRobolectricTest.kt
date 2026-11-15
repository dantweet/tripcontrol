package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.db.MIGRATION_41_42
import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TIPO_LIMITADO
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Excluir um cartão remove seus benefícios, mas o histórico de utilizações fica — com a
 * identificação histórica do cartão e do benefício (programa). Banco Room real em memória,
 * com chaves estrangeiras ativas, mais a migração 41→42 sobre tabelas no formato antigo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CardDeletePreservesHistoryRobolectricTest {

    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun card(id: String, name: String, createdAt: Long = 0L) = CardEntity(
        id = id, name = name, bank = "Bradesco", network = "ELO", last4 = "2926",
        gradientStart = "#000000", gradientEnd = "#111111", accentColor = "#222222", createdAt = createdAt
    )

    private fun benefit(id: String, cardId: String) = BeneficioEntity(
        id = id, cardId = cardId, programId = "p1", tipoBeneficio = TIPO_LIMITADO, quantidadeAcessos = 4, dataVencimento = null
    )

    private fun usage(id: String, beneficioId: String, cardId: String) = UtilizacaoEntity(
        id = id, salaVipId = null, beneficioId = beneficioId, cardId = cardId, programaId = "p1",
        dataHora = 1_000L, consumoTotal = 1
    )

    @Test
    fun `deleting a card removes its benefits and keeps the usage history with the card and benefit identification`() = runBlocking {
        db.programDao().insert(ProgramEntity(id = "p1", name = "LoungeKey", shortName = "LK", colorHex = "#FFFFFF"))
        db.cardDao().insert(card("c1", "Elo Diners"))
        db.cardDao().insert(card("c2", "Outro"))
        db.beneficioDao().insert(benefit("b1", "c1"))
        db.beneficioDao().insert(benefit("b2", "c2"))
        db.utilizacaoDao().insert(usage("u1", "b1", "c1"))
        db.utilizacaoDao().insert(usage("u2", "b2", "c2"))

        db.cardDao().deletePreservingHistory(db.cardDao().getById("c1")!!)

        assertNull(db.cardDao().getById("c1"))
        assertEquals(listOf("b2"), db.beneficioDao().getAllList().map { it.id })

        val kept = db.utilizacaoDao().getById("u1")!!
        assertNull("the link to the deleted benefit is cleared, never left dangling", kept.beneficioId)
        assertEquals("Elo Diners", kept.cardNome)
        assertEquals("Bradesco", kept.cardBanco)
        assertEquals("2926", kept.cardLast4)
        assertEquals("LoungeKey", kept.programaNome)
        assertEquals(1, kept.consumoTotal)

        // The other card's history is untouched.
        val other = db.utilizacaoDao().getById("u2")!!
        assertEquals("b2", other.beneficioId)
        assertNull(other.cardNome)
    }

    @Test
    fun `migration 41 to 42 keeps every usage row and fills the historical identification from the current records`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(41) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE cards (id TEXT NOT NULL, name TEXT NOT NULL, bank TEXT NOT NULL, last4 TEXT NOT NULL, PRIMARY KEY(id))")
                        db.execSQL("CREATE TABLE programs (id TEXT NOT NULL, name TEXT NOT NULL, PRIMARY KEY(id))")
                        db.execSQL("CREATE TABLE salas_vip (id TEXT NOT NULL, PRIMARY KEY(id))")
                        db.execSQL("CREATE TABLE beneficios (id TEXT NOT NULL, PRIMARY KEY(id))")
                        db.execSQL(
                            "CREATE TABLE utilizacoes (`id` TEXT NOT NULL, `salaVipId` TEXT, `beneficioId` TEXT NOT NULL, " +
                                "`cardId` TEXT NOT NULL, `programaId` TEXT NOT NULL, `dataHora` INTEGER NOT NULL, " +
                                "`acompanhantes` INTEGER NOT NULL, `consumoTotal` INTEGER NOT NULL, `numeroVoo` TEXT NOT NULL, " +
                                "`observacoes` TEXT NOT NULL, PRIMARY KEY(`id`), " +
                                "FOREIGN KEY(`salaVipId`) REFERENCES `salas_vip`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , " +
                                "FOREIGN KEY(`beneficioId`) REFERENCES `beneficios`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val raw = helper.writableDatabase
        raw.execSQL("INSERT INTO cards VALUES ('c1', 'Elo Diners', 'Bradesco', '2926')")
        raw.execSQL("INSERT INTO programs VALUES ('p1', 'LoungeKey')")
        raw.execSQL("INSERT INTO beneficios VALUES ('b1')")
        raw.execSQL("INSERT INTO utilizacoes VALUES ('u1', NULL, 'b1', 'c1', 'p1', 5, 2, 3, 'G31234', 'obs')")
        // A row whose card no longer resolves: kept, with no historical identification.
        raw.execSQL("INSERT INTO utilizacoes VALUES ('u2', NULL, 'b1', 'gone', 'gone', 6, 0, 1, '', '')")

        MIGRATION_41_42.migrate(raw)

        raw.query("SELECT id, beneficioId, dataHora, acompanhantes, consumoTotal, numeroVoo, observacoes, cardNome, cardBanco, cardLast4, programaNome FROM utilizacoes ORDER BY id").use { c ->
            assertEquals(2, c.count)
            assertTrue(c.moveToNext())
            assertEquals(listOf("u1", "b1", "5", "2", "3", "G31234", "obs", "Elo Diners", "Bradesco", "2926", "LoungeKey"), (0..10).map { c.getString(it) })
            assertTrue(c.moveToNext())
            assertEquals("u2", c.getString(0))
            assertTrue(c.isNull(7) && c.isNull(10))
        }

        // The benefit link is now SET NULL instead of CASCADE.
        raw.execSQL("PRAGMA foreign_keys = ON")
        raw.execSQL("DELETE FROM beneficios WHERE id = 'b1'")
        raw.query("SELECT COUNT(*), COUNT(beneficioId) FROM utilizacoes").use { c ->
            assertTrue(c.moveToNext())
            assertEquals(2, c.getInt(0))
            assertEquals(0, c.getInt(1))
        }
        helper.close()
    }
}
