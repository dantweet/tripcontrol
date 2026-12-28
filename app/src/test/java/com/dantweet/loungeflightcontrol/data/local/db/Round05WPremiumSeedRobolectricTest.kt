package com.dantweet.loungeflightcontrol.data.local.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Rodada 05, item 2: as salas W Premium Lounge deixaram de aceitar Priority Pass e
 * LoungeKey. Rodada 07, item 4 (catálogo auditado, decisão do usuário): 15 delas voltam
 * a aceitar Priority Pass; nenhuma aceita LoungeKey.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class Round05WPremiumSeedRobolectricTest {

    /** As 15 W Premium com Priority Pass, confirmadas pelo usuário na Rodada 07. */
    private val withPriorityPass = setOf(
        "seed_bel_w_premium_lounge_belem_internacional",
        "seed_bel_w_premium_lounge_belem_nacional",
        "seed_cgb_w_premium_lounge_cuiaba",
        "seed_gru_w_premium_t1",
        "seed_gru_w_premium_t2_dom",
        "seed_gru_w_premium_lounge_guarulhos_t3_the_pier",
        "seed_ldb_w_premium_lounge_londrina",
        "seed_nvt_w_premium_lounge_navegantes",
        "seed_pmw_w_premium_lounge_palmas",
        "seed_rao_w_premium",
        "seed_rec_w_premium_lounge_recife_frevo",
        "seed_rec_w_premium_sao_joao",
        "seed_fte_w_premium_lounge_el_calafate",
        "seed_rel_w_premium_lounge_trelew_rel",
        "seed_ush_w_premium_lounge_ushuaia"
    )

    private lateinit var context: Context
    private lateinit var loader: LoungeSeedLoader
    private lateinit var db: AppDatabase
    private lateinit var userPreferences: UserPreferences
    private lateinit var seeder: DatabaseSeeder

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        loader = LoungeSeedLoader(context, Json { ignoreUnknownKeys = true })
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        userPreferences = UserPreferences(context)
        seeder = DatabaseSeeder(
            programDao = db.programDao(),
            salaVipDao = db.salaVipDao(),
            airlineDao = db.airlineDao(),
            loungeLoader = loader,
            userPreferences = userPreferences,
            cityDao = db.cityDao(),
            travelDao = db.travelDao(),
            travelDestinationDao = db.travelDestinationDao(),
            travelLodgingDao = db.travelLodgingDao(),
            tripParticipantDao = db.tripParticipantDao(),
            appDatabase = db,
            personRepository = com.dantweet.loungeflightcontrol.data.repository.PersonRepository(db, db.personDao(), db.tripParticipantDao())
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun wPremiumIds(): Set<String> =
        loader.loadLounges().filter { it.name.contains("W Premium", ignoreCase = true) }.map { it.id }.toSet()

    private fun catalogPrograms(id: String): Set<String> =
        loader.loadLoungePrograms().filter { it.loungeId == id }.map { it.programId }.toSet()

    @Test
    fun `seed real - so as 15 confirmadas aceitam Priority Pass e nenhuma aceita LoungeKey`() {
        val ids = wPremiumIds()
        assertTrue(withPriorityPass.all { it in ids })
        assertEquals(withPriorityPass, ids.filter { SeedData.PP in catalogPrograms(it) }.toSet())
        assertTrue(ids.none { "loungekey" in catalogPrograms(it) })
        withPriorityPass.forEach { assertTrue(it, SeedData.DP in catalogPrograms(it)) }
    }

    @Test
    fun `seed real - salas que nao sao W Premium continuam com Priority Pass e LoungeKey`() {
        val programs = loader.loadLoungePrograms()
        val others = programs.filter { it.loungeId !in wPremiumIds() }
        assertTrue(others.any { it.programId == SeedData.PP })
        assertTrue(others.any { it.programId == "loungekey" })
    }

    @Test
    fun `instalacao existente na versao 11 fica igual ao catalogo auditado`() = runBlocking {
        userPreferences.setOnboarded(true)
        userPreferences.setProgramsSeedVersion(SeedData.CURRENT_PROGRAM_SEED_VERSION)
        userPreferences.setSalasSeedVersion(11)
        userPreferences.setSalaCidadeEstadoLoungeSeedVersionProcessed(11)
        userPreferences.setCitiesSeedVersion(0)
        db.programDao().insertAll(SeedData.programs)
        // Estado da v11: CWB tinha Priority Pass e LoungeKey além do Dragon Pass.
        val sample = "seed_cwb_w_premium_lounge_curitiba"
        val lounge = loader.loadLounges().first { it.id == sample }
        db.salaVipDao().insertSala(
            com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity(
                id = sample, nome = lounge.name, codigoIATA = lounge.airportCode, cidade = lounge.city
            )
        )
        listOf(SeedData.PP, "loungekey", SeedData.DP).forEach {
            db.salaVipDao().insertCrossRef(SalaVipProgramaCrossRef(salaVipId = sample, programaId = it))
        }

        seeder.seedIfNeeded()

        val crossRefs = db.salaVipDao().getAllCrossRefs()
        assertEquals(setOf(SeedData.DP), crossRefs.filter { it.salaVipId == sample }.map { it.programaId }.toSet())
        wPremiumIds().forEach { id ->
            assertEquals(id, catalogPrograms(id), crossRefs.filter { it.salaVipId == id }.map { it.programaId }.toSet())
        }
    }

    /** Rodada 06: quem restaurou um backup antigo na 3.3.84 ficou com PP/LK de volta; a
     *  sincronização seguinte (agora a 14, da Rodada 07) deixa a sala igual ao catálogo. */
    @Test
    fun `instalacao na versao 12 com PP e LK devolvidos por restauracao e corrigida`() = runBlocking {
        assertEquals(15, SeedData.CURRENT_LOUNGE_SEED_VERSION)
        userPreferences.setOnboarded(true)
        userPreferences.setProgramsSeedVersion(SeedData.CURRENT_PROGRAM_SEED_VERSION)
        userPreferences.setSalasSeedVersion(12)
        userPreferences.setSalaCidadeEstadoLoungeSeedVersionProcessed(12)
        userPreferences.setCitiesSeedVersion(0)
        db.programDao().insertAll(SeedData.programs)
        val sample = "seed_rec_w_premium_lounge_recife_frevo"
        val lounge = loader.loadLounges().first { it.id == sample }
        db.salaVipDao().insertSala(
            com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity(
                id = sample, nome = lounge.name, codigoIATA = lounge.airportCode, cidade = lounge.city, isFavorita = true
            )
        )
        listOf(SeedData.PP, "loungekey", SeedData.DP, "amex_global_lounge_collection").forEach {
            db.salaVipDao().insertCrossRef(SalaVipProgramaCrossRef(salaVipId = sample, programaId = it))
        }

        seeder.seedIfNeeded()

        assertEquals(
            setOf(SeedData.PP, SeedData.DP, "amex_global_lounge_collection"),
            db.salaVipDao().getAllCrossRefs().filter { it.salaVipId == sample }.map { it.programaId }.toSet()
        )
        assertTrue("favorita é do usuário e não muda", db.salaVipDao().getSalaById(sample)!!.isFavorita)
    }
}
