package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.AmenityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Real Room database (in-memory, real SQLite via Robolectric — no mocks) proving
 * both halves of the immutable-programs fix:
 *  1. The exact bug that caused it (insertSala's REPLACE conflict strategy
 *     cascade-deleting sala_programa/amenities when applied to a row that
 *     already exists) is reproduced here as a regression guard.
 *  2. updatePersonalizacoes — the surgical UPDATE now used by both the edit
 *     screen and backup restore — leaves every structural column, and every
 *     child row, untouched (AJUSTE — auditoria de backup, Problema 1:
 *     observacoes/politicaAcompanhantes/proximoPortao added to the
 *     personalizable set, on top of the original 4).
 */
@RunWith(RobolectricTestRunner::class)
// Bare Application, not the manifest's @HiltAndroidApp LoungeFlightControlApp —
// avoids a real DatabaseSeeder.seedIfNeeded() run (its own onCreate()) racing
// this test's isolated in-memory database.
@Config(sdk = [34], application = android.app.Application::class)
class SalaVipDaoRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: SalaVipDao

    private val standardLounge = SalaVipEntity(
        id = "seed_bsb_vip_club_dom",
        nome = "VIP Club Doméstica",
        codigoIATA = "BSB",
        cidade = "Brasília",
        pais = "Brasil",
        terminal = "Doméstico",
        horarios = "24h",
        localizacaoFisica = "Pós-embarque, 2º andar",
        classificacao = SalaVipEntity.NACIONAL,
        isCustom = false
    )

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.salaVipDao()

        runBlocking {
            db.programDao().insertAll(
                listOf(
                    ProgramEntity("bradesco_lounge", "Bradesco Lounge", "BL", "#CC0000"),
                    ProgramEntity("priority_pass", "Priority Pass", "PP", "#1B4F8A"),
                    ProgramEntity("loungekey", "Lounge Key", "LK", "#3A3A3A"),
                    ProgramEntity("dragon_pass", "Dragon Pass", "DP", "#1A1A2E")
                )
            )
            dao.insertSala(standardLounge)
            dao.insertCrossRefs(
                listOf("bradesco_lounge", "priority_pass", "loungekey", "dragon_pass")
                    .map { SalaVipProgramaCrossRef(standardLounge.id, it) }
            )
            dao.insertAmenities(
                listOf("wifi", "food", "quiet").map { AmenityEntity(salaVipId = standardLounge.id, tipo = it) }
            )
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `regression guard - insertSala REPLACE on an existing row cascade-deletes its programs and amenities`() = runBlocking {
        // Sanity check: the 4 programs and 3 amenities are really there before touching anything.
        assertEquals(4, dao.getAllCrossRefs().count { it.salaVipId == standardLounge.id })
        assertEquals(3, dao.getAllAmenities().count { it.salaVipId == standardLounge.id })

        // This is the exact pattern the old (buggy) code used: fetch, .copy() a
        // couple of fields, then insertSala (REPLACE) the whole entity back.
        val existing = dao.getSalaById(standardLounge.id)!!
        dao.insertSala(existing.copy(isFavorita = true))

        // The sala itself survives (REPLACE re-inserts it) — but SQLite's
        // internal DELETE-before-INSERT fires the FK CASCADE on salaVipId,
        // wiping every child row. This is the bug: 0, not 4/3.
        assertEquals(0, dao.getAllCrossRefs().count { it.salaVipId == standardLounge.id })
        assertEquals(0, dao.getAllAmenities().count { it.salaVipId == standardLounge.id })
    }

    @Test
    fun `updatePersonalizacoes changes only the allowed personalization fields and never touches programs or amenities`() = runBlocking {
        dao.updatePersonalizacoes(
            id = standardLounge.id,
            regrasAcesso = "Não escaneia o cartão de embarque pra Bradesco.",
            isFavorita = true,
            localizacao = "Escada rolante em frente a Dufry",
            avaliacao = 4.5f,
            observacoes = "Wi-Fi cai bastante à tarde.",
            politicaAcompanhantes = "Só 1 acompanhante por vez.",
            proximoPortao = "Portão 12"
        )

        val updated = dao.getSalaById(standardLounge.id)!!

        // The personalizable fields all changed.
        assertEquals("Não escaneia o cartão de embarque pra Bradesco.", updated.regrasAcesso)
        assertTrue(updated.isFavorita)
        assertEquals("Escada rolante em frente a Dufry", updated.localizacao)
        assertEquals(4.5f, updated.avaliacao)
        assertEquals("Wi-Fi cai bastante à tarde.", updated.observacoes)
        assertEquals("Só 1 acompanhante por vez.", updated.politicaAcompanhantes)
        assertEquals("Portão 12", updated.proximoPortao)

        // Every structural field is untouched.
        assertEquals(standardLounge.nome, updated.nome)
        assertEquals(standardLounge.codigoIATA, updated.codigoIATA)
        assertEquals(standardLounge.cidade, updated.cidade)
        assertEquals(standardLounge.pais, updated.pais)
        assertEquals(standardLounge.terminal, updated.terminal)
        assertEquals(standardLounge.horarios, updated.horarios)
        assertEquals(standardLounge.localizacaoFisica, updated.localizacaoFisica)
        assertEquals(standardLounge.classificacao, updated.classificacao)
        assertEquals(standardLounge.isCustom, updated.isCustom)

        // Programs and amenities: all 4/3 survive, untouched.
        val programIds = dao.getAllCrossRefs().filter { it.salaVipId == standardLounge.id }.map { it.programaId }.toSet()
        assertEquals(setOf("bradesco_lounge", "priority_pass", "loungekey", "dragon_pass"), programIds)
        val amenityTypes = dao.getAllAmenities().filter { it.salaVipId == standardLounge.id }.map { it.tipo }.toSet()
        assertEquals(setOf("wifi", "food", "quiet"), amenityTypes)
    }

    @Test
    fun `updatePersonalizacoes on an unknown id is a no-op, not an error`() = runBlocking {
        dao.updatePersonalizacoes(
            id = "does_not_exist",
            regrasAcesso = "x",
            isFavorita = true,
            localizacao = "y",
            avaliacao = 1f,
            observacoes = "z",
            politicaAcompanhantes = "w",
            proximoPortao = "v"
        )
        // No exception thrown, and the real lounge is untouched.
        val stillThere = dao.getSalaById(standardLounge.id)!!
        assertEquals(standardLounge.regrasAcesso, stillThere.regrasAcesso)
    }
}
