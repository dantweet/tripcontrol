package com.dantweet.loungeflightcontrol.round13

import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.LoungeSeedLoader
import com.dantweet.loungeflightcontrol.data.local.db.SeedData
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Rodada 13, item 1: 11 salas novas no Brasil (planilha 07). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class Round13LoungeCatalogRobolectricTest {

    private val loader = LoungeSeedLoader(
        ApplicationProvider.getApplicationContext(), Json { ignoreUnknownKeys = true }
    )

    private data class Expected(val airport: String, val classification: String, val programs: Set<String>, val amenities: Set<String>)

    private val expected = mapOf(
        "seed_cgb_brt_lounges_cuiaba" to Expected("CGB", "NACIONAL", setOf("dragon_pass"), setOf("wifi", "food")),
        "seed_cnf_brt_lounges_confins_sala_terra" to Expected("CNF", "NACIONAL", setOf("dragon_pass"), setOf("food", "business", "quiet", "shower")),
        "seed_cwb_break_travel_lounge" to Expected("CWB", "NACIONAL", setOf("dragon_pass"), setOf("wifi", "coffee", "food", "business")),
        "seed_fen_blue_lounge_noronha" to Expected("FEN", "NACIONAL", emptySet(), setOf("food")),
        "seed_fln_amae_lounge_area_publica" to Expected("FLN", "NACIONAL", setOf("dragon_pass"), setOf("wifi", "food", "quiet", "shower")),
        "seed_fln_amae_lounge_embarque_domestico" to Expected("FLN", "NACIONAL", setOf("dragon_pass"), setOf("food", "business", "quiet")),
        "seed_gig_american_airlines_admirals_club" to Expected("GIG", "INTERNACIONAL", emptySet(), setOf("wifi", "food", "bar", "shower", "kids")),
        "seed_gig_star_alliance_lounge" to Expected("GIG", "INTERNACIONAL", emptySet(), setOf("food", "shower")),
        "seed_gru_visa_infinite_privilege_lounge" to Expected("GRU", "INTERNACIONAL", emptySet(), setOf("food", "bar")),
        "seed_igu_emerald_lounge_foz_do_iguacu" to Expected("IGU", "NACIONAL", setOf("dragon_pass"), setOf("wifi", "food")),
        "seed_vcp_brt_lounges_viracopos" to Expected("VCP", "INTERNACIONAL", setOf("dragon_pass"), setOf("kids", "business", "food", "bar", "quiet"))
    )

    @Test
    fun `the 11 new lounges are in the catalog with the approved programs and amenities`() {
        val lounges = loader.loadLounges().associateBy { it.id }
        val programs = loader.loadLoungePrograms().groupBy({ it.loungeId }, { it.programId })
        val amenities = loader.loadLoungeAmenities().groupBy({ it.loungeId }, { it.amenityType })
        expected.forEach { (id, e) ->
            val l = lounges.getValue(id)
            assertEquals(id, e.airport, l.airportCode)
            assertEquals(id, "Brasil", l.country)
            assertEquals(id, e.classification, l.classification)
            assertTrue(id, l.name.isNotBlank() && l.horarios.isNotBlank() && l.localizacaoFisica.isNotBlank())
            assertEquals(id, e.programs, programs[id].orEmpty().toSet())
            assertEquals(id, e.amenities, amenities[id].orEmpty().toSet())
        }
    }

    @Test
    fun `public-area lounges say so in the terminal and the catalog stays consistent`() {
        val lounges = loader.loadLounges()
        listOf("seed_cgb_brt_lounges_cuiaba", "seed_cnf_brt_lounges_confins_sala_terra", "seed_cwb_break_travel_lounge", "seed_fln_amae_lounge_area_publica")
            .forEach { id -> assertTrue(id, lounges.first { it.id == id }.terminal.endsWith("– Área pública")) }
        assertEquals(275, lounges.size)
        assertEquals(lounges.size, lounges.map { it.id }.toSet().size)
        val known = SeedData.programs.map { it.id }.toSet()
        assertTrue(loader.loadLoungePrograms().all { it.programId in known })
        val amenityTypes = setOf("wifi", "food", "shower", "business", "quiet", "bar", "coffee", "kids")
        assertTrue(loader.loadLoungeAmenities().all { it.amenityType in amenityTypes })
        assertEquals(15, SeedData.CURRENT_LOUNGE_SEED_VERSION)
    }
}
