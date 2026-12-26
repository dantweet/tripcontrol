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
 * Rodada 05, item 2 (docs/Ajustes.md): as salas W Premium Lounge deixaram de
 * aceitar Priority Pass e LoungeKey — só Dragon Pass; as 4 que também aceitam
 * Amex Global Lounge Collection mantêm o Amex.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class Round05WPremiumSeedRobolectricTest {

    private val amexKept = setOf(
        "seed_for_w_premium_lounge_fortaleza_internacional",
        "seed_poa_w_premium_lounge_porto_alegre",
        "seed_rec_w_premium_lounge_recife_frevo",
        "seed_gru_w_premium_lounge_guarulhos_t3_the_pier"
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

    private fun expectedPrograms(id: String): Set<String> =
        if (id in amexKept) setOf(SeedData.DP, "amex_global_lounge_collection") else setOf(SeedData.DP)

    @Test
    fun `seed real - todas as 26 W Premium aceitam so Dragon Pass, mais Amex nas 4`() {
        val ids = wPremiumIds()
        assertEquals(26, ids.size)
        assertTrue(amexKept.all { it in ids })
        val programs = loader.loadLoungePrograms()
        ids.forEach { id ->
            assertEquals(id, expectedPrograms(id), programs.filter { it.loungeId == id }.map { it.programId }.toSet())
        }
    }

    @Test
    fun `seed real - salas que nao sao W Premium continuam com Priority Pass e LoungeKey`() {
        val programs = loader.loadLoungePrograms()
        val others = programs.filter { it.loungeId !in wPremiumIds() }
        assertTrue(others.any { it.programId == SeedData.PP })
        assertTrue(others.any { it.programId == "loungekey" })
    }

    @Test
    fun `instalacao existente na versao 11 perde Priority Pass e LoungeKey das W Premium`() = runBlocking {
        userPreferences.setOnboarded(true)
        userPreferences.setProgramsSeedVersion(SeedData.CURRENT_PROGRAM_SEED_VERSION)
        userPreferences.setSalasSeedVersion(11)
        userPreferences.setSalaCidadeEstadoLoungeSeedVersionProcessed(11)
        userPreferences.setCitiesSeedVersion(0)
        db.programDao().insertAll(SeedData.programs)
        // Estado da v11: a sala tinha Priority Pass e LoungeKey além do Dragon Pass.
        val sample = "seed_gru_w_premium_t1"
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
        wPremiumIds().forEach { id ->
            assertEquals(id, expectedPrograms(id), crossRefs.filter { it.salaVipId == id }.map { it.programaId }.toSet())
        }
    }

    /** Rodada 06: quem restaurou um backup antigo na 3.3.84 ficou com PP/LK de volta e o
     *  catálogo marcado como 12; a versão 13 força uma nova sincronização que corrige. */
    @Test
    fun `instalacao na versao 12 com PP e LK devolvidos por restauracao e corrigida`() = runBlocking {
        assertEquals(13, SeedData.CURRENT_LOUNGE_SEED_VERSION)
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
            setOf(SeedData.DP, "amex_global_lounge_collection"),
            db.salaVipDao().getAllCrossRefs().filter { it.salaVipId == sample }.map { it.programaId }.toSet()
        )
        assertTrue("favorita é do usuário e não muda", db.salaVipDao().getSalaById(sample)!!.isFavorita)
    }
}
