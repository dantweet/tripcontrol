package com.dantweet.loungeflightcontrol.data.local.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TIPO_LIMITADO
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE 1 (rename "American Express Global Lounge Collection"/AGL -> "Amex
 * Lounge"/AMX, id `amex_global_lounge_collection` unchanged): DatabaseSeeder's
 * seedProgramsIfNeeded() only auto-inserts SeedData.programs once, on first-
 * ever onboarding — an already-onboarded install (i.e. every real user right
 * now) never re-reads SeedData.programs on its own, so the rename needs its
 * own version-gated sync (syncDefaultProgramNamesIfNeeded, mirroring the
 * existing airline-name sync) to actually reach them. This test simulates
 * exactly that: an already-onboarded install still holding the OLD name.
 *
 * UserPreferences is backed by a real (Robolectric) DataStore file rather
 * than in-memory state, so every test explicitly resets the one flag it
 * cares about (programsSeedVersion) instead of relying on it starting at 0 —
 * DataStore state is not guaranteed to reset between @Test methods.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class DatabaseSeederProgramRenameRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var userPreferences: UserPreferences
    private lateinit var seeder: DatabaseSeeder
    private val amexId = "amex_global_lounge_collection"

    @Before
    fun setup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        userPreferences = UserPreferences(context)
        userPreferences.setOnboarded(true) // simulates an existing, already-onboarded install
        userPreferences.setProgramsSeedVersion(0) // explicit reset: DataStore isn't test-isolated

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
    fun tearDown() {
        db.close()
    }

    // Realistic already-onboarded snapshot: every OTHER default program already
    // at its current (correct) definition, only Amex still holding the pre-rename
    // data — matches what a real existing install looks like, and avoids an FK
    // violation from seedLoungesIfNeeded() (runs unconditionally as part of
    // seeder.seedIfNeeded()) trying to cross-ref lounges against program ids that
    // were never inserted at all.
    private suspend fun insertOldAmexProgram() {
        db.programDao().insertAll(
            SeedData.programs.map { if (it.id == amexId) it.copy(name = "American Express Global Lounge Collection", shortName = "AGL") else it }
        )
    }

    private suspend fun insertAssociations() {
        val loungeId = "seed_test_lounge"
        db.salaVipDao().insertSala(SalaVipEntity(id = loungeId, nome = "Sala Teste", codigoIATA = "GRU", cidade = "São Paulo", isCustom = false))
        db.salaVipDao().insertCrossRefs(listOf(SalaVipProgramaCrossRef(loungeId, amexId)))

        db.cardDao().insert(
            CardEntity(
                id = "card_amex", name = "Cartão Amex", bank = "Amex", network = "Amex", last4 = "1234",
                gradientStart = "#000000", gradientEnd = "#333333", accentColor = "#FFFFFF"
            )
        )
        db.beneficioDao().insert(
            BeneficioEntity(
                id = "ben_amex", cardId = "card_amex", programId = amexId,
                tipoBeneficio = TIPO_LIMITADO, quantidadeAcessos = 4, dataVencimento = null
            )
        )
    }

    @Test
    fun `an already-onboarded install gets the Amex program renamed without touching its id or color`() = runBlocking {
        insertOldAmexProgram()

        seeder.seedIfNeeded()

        val programs = db.programDao().getAllList().filter { it.id == amexId }
        assertEquals("exactly one program with this id — never duplicated", 1, programs.size)

        val program = programs.first()
        assertEquals(amexId, program.id)
        assertEquals("Amex Lounge", program.name)
        assertEquals("AMX", program.shortName)
        assertEquals("#006FC9", program.colorHex)
        assertTrue("must remain a default program (same id, still in SeedData)", program.id in SeedData.DEFAULT_PROGRAM_IDS)

        val allShortNames = db.programDao().getAllList().map { it.shortName }
        assertFalse("AGL must not remain as an active sigla", "AGL" in allShortNames)
    }

    @Test
    fun `existing lounge and benefício associations survive the rename untouched`() = runBlocking {
        insertOldAmexProgram()
        insertAssociations()

        seeder.seedIfNeeded()

        val loungeAssociations = db.salaVipDao().getAllCrossRefs().filter { it.salaVipId == "seed_test_lounge" }
        assertTrue("lounge -> Amex association must survive", loungeAssociations.any { it.programaId == amexId })

        val beneficio = db.beneficioDao().getAllList().firstOrNull { it.id == "ben_amex" }
        assertNotNull("benefício must survive the rename (same program id)", beneficio)
        assertEquals(amexId, beneficio!!.programId)
        assertEquals(4, beneficio.quantidadeAcessos)

        val program = db.programDao().getById(amexId)!!
        assertEquals("Amex Lounge", program.name)
        assertEquals("AMX", program.shortName)
    }

    @Test
    fun `running the sync twice does not create a duplicate program`() = runBlocking {
        insertOldAmexProgram()

        seeder.seedIfNeeded()
        seeder.seedIfNeeded()

        val programs = db.programDao().getAllList().filter { it.id == amexId }
        assertEquals(1, programs.size)
        assertEquals("Amex Lounge", programs.first().name)
    }

    @Test
    fun `a fresh install (never onboarded) gets the new name directly from SeedData, no old AGL row ever created`() = runBlocking {
        userPreferences.setOnboarded(false) // truly fresh install — overrides @Before's already-onboarded default

        seeder.seedIfNeeded()

        val program = db.programDao().getById(amexId)
        assertNotNull(program)
        assertEquals("Amex Lounge", program!!.name)
        assertEquals("AMX", program.shortName)
    }
}
