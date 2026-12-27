package com.dantweet.loungeflightcontrol.data.local.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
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
 * New standard lounge "BRT Lounge Porto Seguro" (BPS) — validates it against
 * the REAL bundled seed assets (no fixtures) and a full, real
 * DatabaseSeeder.seedIfNeeded() run (real cities.json lookup for
 * Cidade/Estado/País), matching the pattern already used by
 * NomadAmexSeedRobolectricTest for the previous lounge addition.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BrtLoungePortoSeguroSeedRobolectricTest {

    private val loungeId = "seed_bps_brt_lounge"
    private lateinit var loader: LoungeSeedLoader

    @Before
    fun setupLoader() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val json = Json { ignoreUnknownKeys = true }
        loader = LoungeSeedLoader(context, json)
    }

    @Test
    fun `the new lounge is present in the real bundled seed with the expected base fields`() {
        val lounge = loader.loadLounges().associateBy { it.id }.getValue(loungeId)

        assertEquals("BRT Lounge Porto Seguro", lounge.name)
        assertEquals("BPS", lounge.airportCode)
        assertEquals("Porto Seguro", lounge.city)
        assertEquals("Brasil", lounge.country)
        assertEquals("Doméstico", lounge.terminal)
        assertEquals("07:00–19:00", lounge.horarios)
        assertEquals(
            "Lado externo/terra, em frente ao terminal, do outro lado da Estrada do Aeroporto. Necessário sair do terminal para acessá-la.",
            lounge.localizacaoFisica
        )
        assertEquals("NACIONAL", lounge.classification)
    }

    @Test
    fun `the new lounge accepts exactly Priority Pass, Lounge Key and Dragon Pass`() {
        val programs = loader.loadLoungePrograms().filter { it.loungeId == loungeId }.map { it.programId }
        assertEquals(setOf("priority_pass", "loungekey", "dragon_pass"), programs.toSet())
        assertEquals("no duplicate program cross-refs", 3, programs.size)
    }

    @Test
    fun `the lounge has the eight amenities of the audited catalog (Rodada 07)`() {
        val amenities = loader.loadLoungeAmenities().filter { it.loungeId == loungeId }.map { it.amenityType }
        assertEquals(setOf("wifi", "food", "bar", "coffee", "shower", "quiet", "business", "kids"), amenities.toSet())
        assertEquals("no duplicate amenity cross-refs", 8, amenities.size)
    }

    @Test
    fun `no other lounge uses the BPS airport code, no duplicate or conflicting lounge`() {
        val bpsLounges = loader.loadLounges().filter { it.airportCode == "BPS" }
        assertEquals(listOf(loungeId), bpsLounges.map { it.id })
    }

    // ── Full seeder run: real DatabaseSeeder, real UserPreferences, real
    // cities.json lookup for Cidade/Estado/País, real in-memory Room DB ──

    private lateinit var db: AppDatabase
    private lateinit var userPreferences: UserPreferences
    private lateinit var seeder: DatabaseSeeder

    @Before
    fun setupSeeder() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        userPreferences = UserPreferences(context)
        // Explicit reset, not relying on defaults: DataStore state is not
        // test-isolated between @Test methods in this Robolectric setup (same
        // gotcha already documented elsewhere in this test suite). Without
        // this, a leaked onboarded=true from an earlier test skips
        // seedProgramsIfNeeded()'s fresh-install branch, leaving programDao
        // empty — the new lounge's program cross-refs then violate their FK
        // inside seedLoungesIfNeeded()'s transaction, rolling back the whole
        // lounge insert too.
        userPreferences.setOnboarded(true)
        userPreferences.setSalasSeedVersion(0)
        userPreferences.setCitiesSeedVersion(0)
        userPreferences.setSalaCidadeEstadoLoungeSeedVersionProcessed(0)
        db.programDao().insertAll(SeedData.programs)
        val json = Json { ignoreUnknownKeys = true }
        seeder = DatabaseSeeder(
            programDao = db.programDao(),
            salaVipDao = db.salaVipDao(),
            airlineDao = db.airlineDao(),
            loungeLoader = LoungeSeedLoader(context, json),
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
    fun tearDownSeeder() {
        db.close()
    }

    @Test
    fun `a fresh install seeds the lounge as standard, with a stable id and Cidade-Estado-Pais resolved from the cities base`() = runBlocking {
        seeder.seedIfNeeded()

        val sala = db.salaVipDao().getSalaById(loungeId)
        assertTrue("BRT Lounge Porto Seguro must be created by the seed", sala != null)
        assertFalse("must be a standard lounge, never editable as a custom one", sala!!.isCustom)
        assertEquals("BPS", sala.codigoIATA)
        assertEquals("Doméstico", sala.terminal)
        assertEquals("07:00–19:00", sala.horarios)
        assertEquals("NACIONAL", sala.classificacao)

        // Cidade/Estado/País: resolved from the real bundled cities.json (unique
        // match), same mechanism as any other Sala VIP — never a second lookup.
        assertEquals("Porto Seguro", sala.cidade)
        assertEquals("Bahia", sala.estado)
        assertEquals("Brasil", sala.pais)

        val programs = db.salaVipDao().getAllCrossRefs().filter { it.salaVipId == loungeId }.map { it.programaId }
        assertEquals(setOf("priority_pass", "loungekey", "dragon_pass"), programs.toSet())

        val amenities = db.salaVipDao().getAllAmenities().filter { it.salaVipId == loungeId }.map { it.tipo }
        assertEquals(setOf("wifi", "food", "bar", "coffee", "shower", "quiet", "business", "kids"), amenities.toSet())
    }

    @Test
    fun `running the seeder twice does not duplicate the lounge or its cross-refs`() = runBlocking {
        seeder.seedIfNeeded()
        seeder.seedIfNeeded()

        val allWithId = db.salaVipDao().getAllList().count { it.id == loungeId }
        assertEquals(1, allWithId)

        val programs = db.salaVipDao().getAllCrossRefs().filter { it.salaVipId == loungeId }
        assertEquals(3, programs.size)

        val amenities = db.salaVipDao().getAllAmenities().filter { it.salaVipId == loungeId }
        assertEquals(8, amenities.size)
    }

    @Test
    fun `an install already on the previous lounge seed version still receives the new lounge and its Estado`() = runBlocking {
        // Simulates an existing installation that already ran every migration
        // up to the previous catalog (v6) — the new lounge (v7) must still
        // arrive, and its estado must still be resolved even though this
        // install already finished the one-time-per-catalog city backfill.
        userPreferences.setSalasSeedVersion(6)
        userPreferences.setSalaCidadeEstadoLoungeSeedVersionProcessed(6)

        seeder.seedIfNeeded()

        val sala = db.salaVipDao().getSalaById(loungeId)
        assertTrue(sala != null)
        assertEquals("Bahia", sala!!.estado)
    }

    @Test
    fun `an existing lounge (unrelated to BPS) is not altered by the new seed version`() = runBlocking {
        seeder.seedIfNeeded()

        // Spot-check a real, pre-existing standard lounge's programs are exactly
        // as the bundled seed defines them — untouched by this addition.
        val someOtherLoungeId = loader.loadLounges().first { it.id != loungeId }.id
        val expectedPrograms = loader.loadLoungePrograms()
            .filter { it.loungeId == someOtherLoungeId }.map { it.programId }.toSet()
        val actualPrograms = db.salaVipDao().getAllCrossRefs()
            .filter { it.salaVipId == someOtherLoungeId }.map { it.programaId }.toSet()
        assertEquals(expectedPrograms, actualPrograms)
    }
}
