package com.dantweet.loungeflightcontrol.data.local.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.entity.AmenityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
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
 * Validates the 11 lounges added from Dados/Salas_VIP_Nomad_AmexGLC.xlsx (1
 * Nomad Lounge + 10 Centurion Lounge/Sidecar), against the REAL bundled
 * assets (no fixtures) — loaded exactly the way DatabaseSeeder does, and
 * inserted into a real in-memory Room database to confirm the base
 * fields/program/amenity cross-refs all survive intact.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class NomadAmexSeedRobolectricTest {

    private val expectedIds = setOf(
        "seed_gru_nomad_lounge",
        "seed_jfk_centurion_lounge",
        "seed_lax_centurion_lounge",
        "seed_sfo_centurion_lounge",
        "seed_dfw_centurion_lounge",
        "seed_las_sidecar_by_the_centurion_lounge",
        "seed_mia_centurion_lounge",
        "seed_sea_centurion_lounge",
        "seed_lhr_centurion_lounge",
        "seed_hkg_centurion_lounge",
        "seed_eze_centurion_lounge"
    )

    private lateinit var loader: LoungeSeedLoader

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val json = Json { ignoreUnknownKeys = true }
        loader = LoungeSeedLoader(context, json)
    }

    @Test
    fun `all 11 new lounges are present in the real bundled seed with the expected program`() {
        val lounges = loader.loadLounges().associateBy { it.id }
        val programs = loader.loadLoungePrograms()

        assertTrue(
            "expected all 11 ids present, missing: ${expectedIds - lounges.keys}",
            lounges.keys.containsAll(expectedIds)
        )

        val nomad = lounges.getValue("seed_gru_nomad_lounge")
        assertEquals("Nomad Lounge", nomad.name)
        assertEquals("GRU", nomad.airportCode)
        assertEquals("São Paulo", nomad.city)
        assertEquals("INTERNACIONAL", nomad.classification)
        val nomadPrograms = programs.filter { it.loungeId == "seed_gru_nomad_lounge" }.map { it.programId }
        assertEquals(listOf("nomad_pass"), nomadPrograms)

        val centurionIds = expectedIds - "seed_gru_nomad_lounge"
        centurionIds.forEach { id ->
            val loungePrograms = programs.filter { it.loungeId == id }.map { it.programId }
            assertEquals("$id should accept exactly amex_global_lounge_collection", listOf("amex_global_lounge_collection"), loungePrograms)
        }

        // City is preserved verbatim from the table, including the "(LHR)"
        // suffix the source table used for these international entries — not
        // "corrected" to match the plain-city-name style other lounges use.
        val lhr = lounges.getValue("seed_lhr_centurion_lounge")
        assertEquals("Londres", lhr.city)
        assertEquals("Reino Unido", lhr.country)
        assertEquals("LHR", lhr.airportCode)
    }

    @Test
    fun `all 11 new lounges have at least one amenity, all within the known catalog`() {
        val amenities = loader.loadLoungeAmenities()
        val knownTypes = setOf("wifi", "food", "bar", "shower", "quiet", "coffee", "business", "kids")

        expectedIds.forEach { id ->
            val types = amenities.filter { it.loungeId == id }.map { it.amenityType }
            assertTrue("$id should have at least one amenity", types.isNotEmpty())
            assertTrue("$id has an amenity outside the known catalog: $types", knownTypes.containsAll(types))
        }
    }

    @Test
    fun `inserting the new lounges into a real Room database preserves their program and amenity cross-refs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        db.programDao().insertAll(
            listOf(
                com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity(
                    "nomad_pass", "Nomad Pass", "NP", "#FFD400"
                ),
                com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity(
                    "amex_global_lounge_collection", "American Express Global Lounge Collection", "AGL", "#006FC9"
                )
            )
        )

        val allLounges = loader.loadLounges().filter { it.id in expectedIds }
        val allPrograms = loader.loadLoungePrograms().filter { it.loungeId in expectedIds }
        val allAmenities = loader.loadLoungeAmenities().filter { it.loungeId in expectedIds }

        allLounges.forEach { db.salaVipDao().insertSala(it.toEntity()) }
        db.salaVipDao().insertCrossRefs(allPrograms.map { SalaVipProgramaCrossRef(it.loungeId, it.programId) })
        db.salaVipDao().insertAmenities(allAmenities.map { AmenityEntity(salaVipId = it.loungeId, tipo = it.amenityType) })

        expectedIds.forEach { id ->
            val sala = db.salaVipDao().getSalaById(id)
            assertTrue("$id must exist and be standard (isCustom = false)", sala != null && !sala.isCustom)

            val storedPrograms = db.salaVipDao().getAllCrossRefs().filter { it.salaVipId == id }.map { it.programaId }
            val expectedPrograms = allPrograms.filter { it.loungeId == id }.map { it.programId }
            assertEquals("$id programs mismatch", expectedPrograms.toSet(), storedPrograms.toSet())

            val storedAmenities = db.salaVipDao().getAllAmenities().filter { it.salaVipId == id }.map { it.tipo }
            val expectedAmenities = allAmenities.filter { it.loungeId == id }.map { it.amenityType }
            assertEquals("$id amenities mismatch", expectedAmenities.toSet(), storedAmenities.toSet())
        }

        db.close()
    }
}
