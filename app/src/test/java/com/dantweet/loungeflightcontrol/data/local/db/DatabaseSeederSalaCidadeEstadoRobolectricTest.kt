package com.dantweet.loungeflightcontrol.data.local.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.entity.AmenityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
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
 * AJUSTE 3: Sala VIP's separate cidade/país fields are unified into a single
 * "Cidade, Estado, País" selection. DatabaseSeeder.migrateSalaCidadeEstadoIfNeeded()
 * backfills the new `estado` column for every existing Sala VIP by looking it
 * up (unambiguous match only) against the cities table — this exercises that
 * migration against a controlled synthetic city (not the real bundled catalog,
 * to keep assertions independent of its exact contents).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class DatabaseSeederSalaCidadeEstadoRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var userPreferences: UserPreferences
    private lateinit var seeder: DatabaseSeeder

    @Before
    fun setup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        userPreferences = UserPreferences(context)
        userPreferences.setOnboarded(true)
        userPreferences.setSalaCidadeEstadoLoungeSeedVersionProcessed(0)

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

    @Test
    fun `an unambiguous city match backfills estado and normalizes cidade-pais to the canonical record`() = runBlocking {
        db.cityDao().insertAll(
            listOf(
                CityEntity(
                    city = "Testópolis",
                    state = "Estado de Teste",
                    country = "País de Teste",
                    countryCode = "TT",
                    searchKey = "testopolis".normalizeForSearch()
                )
            )
        )
        db.salaVipDao().insertSala(
            SalaVipEntity(id = "sala_1", nome = "Sala 1", codigoIATA = "TST", cidade = "Testópolis", pais = "País de Teste", isCustom = false)
        )

        seeder.seedIfNeeded()

        val sala = db.salaVipDao().getSalaById("sala_1")!!
        assertEquals("Testópolis", sala.cidade)
        assertEquals("Estado de Teste", sala.estado)
        assertEquals("País de Teste", sala.pais)
    }

    @Test
    fun `an unmatched city preserves the old cidade-pais and leaves estado blank`() = runBlocking {
        db.salaVipDao().insertSala(
            SalaVipEntity(id = "sala_2", nome = "Sala 2", codigoIATA = "ZZZ", cidade = "CidadeInexistenteXYZ", pais = "PaísInexistente", isCustom = false)
        )

        seeder.seedIfNeeded()

        val sala = db.salaVipDao().getSalaById("sala_2")!!
        assertEquals("CidadeInexistenteXYZ", sala.cidade)
        assertEquals("PaísInexistente", sala.pais)
        assertTrue("no unambiguous match => estado must stay blank, never guessed", sala.estado.isBlank())
    }

    @Test
    fun `an ambiguous city (2+ candidates) preserves the old data instead of picking one`() = runBlocking {
        db.cityDao().insertAll(
            listOf(
                CityEntity(city = "Ambigua", state = "Estado A", country = "País A", countryCode = "AA", searchKey = "ambigua".normalizeForSearch()),
                CityEntity(city = "Ambigua", state = "Estado B", country = "País B", countryCode = "BB", searchKey = "ambigua".normalizeForSearch())
            )
        )
        db.salaVipDao().insertSala(
            SalaVipEntity(id = "sala_3", nome = "Sala 3", codigoIATA = "AMB", cidade = "Ambigua", pais = "", isCustom = false)
        )

        seeder.seedIfNeeded()

        val sala = db.salaVipDao().getSalaById("sala_3")!!
        assertEquals("Ambigua", sala.cidade)
        assertTrue("ambiguous match must never be auto-picked", sala.estado.isBlank())
    }

    @Test
    fun `programs and amenities of a migrated lounge are never lost`() = runBlocking {
        db.programDao().insert(com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity("prog1", "Programa 1", "P1", "#000000"))
        db.cityDao().insertAll(
            listOf(CityEntity(city = "Testópolis", state = "Estado de Teste", country = "País de Teste", countryCode = "TT", searchKey = "testopolis".normalizeForSearch()))
        )
        db.salaVipDao().insertSala(
            SalaVipEntity(id = "sala_4", nome = "Sala 4", codigoIATA = "TST", cidade = "Testópolis", pais = "País de Teste", isCustom = false)
        )
        db.salaVipDao().insertCrossRefs(listOf(SalaVipProgramaCrossRef("sala_4", "prog1")))
        db.salaVipDao().insertAmenities(listOf(AmenityEntity(salaVipId = "sala_4", tipo = "wifi")))

        seeder.seedIfNeeded()

        val sala = db.salaVipDao().getSalaById("sala_4")!!
        assertEquals("Estado de Teste", sala.estado)
        assertTrue(db.salaVipDao().getAllCrossRefs().any { it.salaVipId == "sala_4" && it.programaId == "prog1" })
        assertTrue(db.salaVipDao().getAllAmenities().any { it.salaVipId == "sala_4" && it.tipo == "wifi" })
    }

    @Test
    fun `running the migration twice does not reprocess an already-migrated sala`() = runBlocking {
        db.cityDao().insertAll(
            listOf(CityEntity(city = "Testópolis", state = "Estado de Teste", country = "País de Teste", countryCode = "TT", searchKey = "testopolis".normalizeForSearch()))
        )
        db.salaVipDao().insertSala(
            SalaVipEntity(id = "sala_5", nome = "Sala 5", codigoIATA = "TST", cidade = "Testópolis", pais = "País de Teste", isCustom = false)
        )

        seeder.seedIfNeeded()
        seeder.seedIfNeeded()

        val sala = db.salaVipDao().getSalaById("sala_5")!!
        assertEquals("Estado de Teste", sala.estado)
    }
}
