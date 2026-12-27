package com.dantweet.loungeflightcontrol.data.local.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.domain.util.findAirportByIata
import com.dantweet.loungeflightcontrol.ui.screens.sala_edit.SalaEditUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Rodada 07, item 4 (docs/Ajustes.md): catálogo de salas VIP auditado — 127 salas
 * revisadas (todos os IDs mantidos) + 137 novas = 264, gerado da planilha
 * dados/Referencias/DadosBrutos/salasvip/02_Catalogo_auditado.xlsx.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class Round07LoungeCatalogRobolectricTest {

    /** Os 127 IDs do catálogo da 3.3.85: nenhum pode sumir (favoritas, avaliações, visitas). */
    private val previousIds = listOf(
        "seed_bsb_vip_club_dom",
        "seed_bsb_brb_vip_club",
        "seed_cgh_bradesco_gate5",
        "seed_cgh_bradesco_gate8",
        "seed_cgh_advantage_emerald",
        "seed_cgh_ambaar",
        "seed_gru_bradesco_t2_dom",
        "seed_gru_bradesco_t3_int",
        "seed_gru_w_premium_t1",
        "seed_gru_w_premium_t2_dom",
        "seed_gru_plaza_dom",
        "seed_gru_advantage",
        "seed_sdu_bradesco",
        "seed_sdu_advantage",
        "seed_sdu_plaza",
        "seed_sdu_ambaar",
        "seed_gig_plaza_dom",
        "seed_gig_plaza_int",
        "seed_gig_plaza_arrivals",
        "seed_vcp_ambaar",
        "seed_vcp_w_premium",
        "seed_cnf_ambaar_gate7",
        "seed_cnf_ambaar_gate2",
        "seed_cnf_advantage",
        "seed_poa_ambaar_dom",
        "seed_cwb_bradesco",
        "seed_ssa_ambaar_pre",
        "seed_ssa_ambaar_pos",
        "seed_for_ambaar_dom",
        "seed_mgf_advantage",
        "seed_rec_w_premium_sao_joao",
        "seed_rao_w_premium",
        "seed_mia_av_tap",
        "seed_mco_the_club",
        "seed_jfk_hellosky",
        "seed_ewr_minute_suites",
        "seed_lax_virgin_clubhouse",
        "seed_ord_swissport",
        "seed_dfw_plaza_premium",
        "seed_atl_the_club",
        "seed_yyz_plaza_premium_int",
        "seed_mex_grand_lounge_elite",
        "seed_cun_the_lounge",
        "seed_pty_copa_club",
        "seed_eze_ezeiza_lounge",
        "seed_scl_skyteam",
        "seed_lim_the_club",
        "seed_bog_el_dorado_lounge",
        "seed_lis_ana_lounge",
        "seed_mad_cibeles",
        "seed_lhr_no1_lounge",
        "seed_cdg_yotelair",
        "seed_ams_aspire_26",
        "seed_fco_plaza_premium",
        "seed_ist_iga_lounge",
        "seed_dxb_marhaba",
        "seed_doh_al_maha",
        "seed_sin_sats_premier",
        "seed_hkg_plaza_premium",
        "seed_icn_sky_hub",
        "seed_bkk_miracle",
        "seed_nrt_ana_lounge",
        "seed_syd_plaza_premium_int",
        "seed_fte_w_premium_lounge_el_calafate",
        "seed_rel_w_premium_lounge_trelew_rel",
        "seed_ush_w_premium_lounge_ushuaia",
        "seed_bel_w_premium_lounge_belem",
        "seed_bel_w_premium_lounge_belem_internacional",
        "seed_bel_w_premium_lounge_belem_nacional",
        "seed_bsb_brb_vip_club_internacional",
        "seed_bsb_vip_club_express_norte",
        "seed_bsb_vip_club_express_sul",
        "seed_bsb_vip_club_internacional",
        "seed_cpv_advantage_vip_lounge",
        "seed_vcp_advantage_vip_lounge",
        "seed_cgr_advantage_vip_lounge",
        "seed_cgb_w_premium_lounge_cuiaba",
        "seed_cwb_advantage_vip_lounge",
        "seed_cwb_advantage_vip_lounge_internacional",
        "seed_cwb_w_premium_lounge_curitiba",
        "seed_for_ambaar_club",
        "seed_for_w_premium_lounge_fortaleza_arrival_lounge",
        "seed_for_w_premium_lounge_fortaleza_internacional",
        "seed_for_w_premium_lounge_fortaleza_nacional",
        "seed_igu_advantage_vip_lounge",
        "seed_gyn_w_premium_lounge_goiania",
        "seed_rrj_advantage_vip_lounge",
        "seed_jjd_advantage_vip_lounge",
        "seed_jpa_advantage_vip_lounge",
        "seed_joi_advantage_vip_lounge",
        "seed_jdo_advantage_vip_lounge",
        "seed_ldb_w_premium_lounge_londrina",
        "seed_mcz_advantage_vip_lounge",
        "seed_mgf_w_premium_lounge_maringa",
        "seed_nat_advantage_vip_lounge",
        "seed_nvt_w_premium_lounge_navegantes",
        "seed_pmw_w_premium_lounge_palmas",
        "seed_poa_ambaar_club",
        "seed_poa_w_premium_lounge_porto_alegre",
        "seed_rec_w_premium_lounge_recife_frevo",
        "seed_sdu_advantage_vip_lounge",
        "seed_sdu_advantage_vip_lounge_bossa_nova_mall",
        "seed_cgh_advantage_vip_lounge",
        "seed_gru_plaza_premium_lounge",
        "seed_gru_w_premium_lounge_guarulhos_t3_the_pier",
        "seed_udi_w_premium_lounge_uberlandia",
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
        "seed_eze_centurion_lounge",
        "seed_bps_brt_lounge",
        "seed_aju_ambaar",
        "seed_gru_nubank_ultravioleta_t3",
        "seed_for_inter_lounge",
        "seed_gru_casa_bb_t3",
        "seed_cgh_w_premium_lounge_congonhas",
        "seed_gru_pedra_preta_itau_t3",
        "seed_sdu_harmony_lounge",
        "seed_sjp_zenith_vip_lounge",
        "seed_ssa_amani_lounge"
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

    @Test
    fun `catalogo tem 264 salas, IDs unicos e todos os 127 anteriores`() {
        val ids = loader.loadLounges().map { it.id }
        assertEquals(127, previousIds.toSet().size)
        assertEquals(264, ids.size)
        assertEquals(ids.size, ids.toSet().size)
        assertTrue("IDs anteriores ausentes: ${previousIds - ids.toSet()}", ids.containsAll(previousIds))
        assertTrue(ids.all { Regex("[a-z0-9_]+").matches(it) })
    }

    @Test
    fun `toda sala tem campos obrigatorios e aeroporto conhecido, inclusive BER`() {
        val lounges = loader.loadLounges()
        lounges.forEach { l ->
            assertTrue(l.id, l.name.isNotBlank() && l.city.isNotBlank() && l.country.isNotBlank())
            assertTrue(l.id, l.classification in setOf("NACIONAL", "INTERNACIONAL"))
            assertNotNull("${l.id}: aeroporto ${l.airportCode} fora da base", findAirportByIata(context, l.airportCode))
        }
        assertEquals("Berlin Brandenburg Airport", findAirportByIata(context, "BER")?.name)
        assertEquals(147, lounges.count { it.classification == "INTERNACIONAL" })
        assertEquals(117, lounges.count { it.classification == "NACIONAL" })
    }

    @Test
    fun `programas e comodidades so usam o que o app conhece, sem duplicatas`() {
        val ids = loader.loadLounges().map { it.id }.toSet()
        val programs = loader.loadLoungePrograms()
        val amenities = loader.loadLoungeAmenities()
        assertEquals(380, programs.size)
        assertEquals(939, amenities.size)
        assertTrue(programs.all { it.loungeId in ids && it.programId in SeedData.programs.map { p -> p.id } })
        assertTrue(amenities.all { it.loungeId in ids && it.amenityType in SalaEditUiState.AMENITY_CATALOG })
        assertEquals(programs.size, programs.map { it.loungeId to it.programId }.toSet().size)
        assertEquals(amenities.size, amenities.map { it.loungeId to it.amenityType }.toSet().size)
    }

    @Test
    fun `dados auditados de amostra`() {
        val lounges = loader.loadLounges().associateBy { it.id }
        val programs = loader.loadLoungePrograms().groupBy({ it.loungeId }, { it.programId })
        assertEquals("AMBAAR Lounge Aracaju", lounges.getValue("seed_aju_ambaar").name)
        assertEquals("INTERNACIONAL", lounges.getValue("seed_gig_plaza_int").classification)
        assertEquals("Países Baixos", lounges.getValue("seed_ams_aspire_26").country)
        assertEquals(setOf(SeedData.BL, "amex_global_lounge_collection"), programs.getValue("seed_cnf_ambaar_gate2").toSet())
        assertEquals("The Lounge Cuiabá", lounges.getValue("seed_cgb_the_lounge_cuiaba").name)
        assertEquals("Bidvest Premier Lounge", lounges.getValue("seed_cpt_bidvest_premier_lounge").name)
    }

    @Test
    fun `instalacao na versao 13 recebe as novas e mantem favorita, avaliacao e sala do usuario`() = runBlocking {
        userPreferences.setOnboarded(true)
        userPreferences.setProgramsSeedVersion(SeedData.CURRENT_PROGRAM_SEED_VERSION)
        userPreferences.setSalasSeedVersion(13)
        userPreferences.setSalaCidadeEstadoLoungeSeedVersionProcessed(13)
        userPreferences.setCitiesSeedVersion(0)
        db.programDao().insertAll(SeedData.programs)
        val old = loader.loadLounges().first { it.id == "seed_aju_ambaar" }
        db.salaVipDao().insertSala(
            SalaVipEntity(id = old.id, nome = "Ambaar Club", codigoIATA = old.airportCode, cidade = old.city, isFavorita = true, avaliacao = 4.5f)
        )
        db.salaVipDao().insertCrossRef(SalaVipProgramaCrossRef(salaVipId = old.id, programaId = SeedData.DP))
        db.salaVipDao().insertSala(SalaVipEntity(id = "custom_1", nome = "Minha sala", codigoIATA = "AJU", cidade = "Aracaju", isCustom = true))
        db.salaVipDao().insertCrossRef(SalaVipProgramaCrossRef(salaVipId = "custom_1", programaId = SeedData.DP))

        seeder.seedIfNeeded()

        val salas = db.salaVipDao().getAllList()
        assertEquals(264, salas.count { !it.isCustom })
        val aju = salas.first { it.id == old.id }
        assertEquals("AMBAAR Lounge Aracaju", aju.nome)
        assertTrue(aju.isFavorita)
        assertEquals(4.5f, aju.avaliacao)
        assertEquals(
            loader.loadLoungePrograms().filter { it.loungeId == old.id }.map { it.programId }.toSet(),
            db.salaVipDao().getAllCrossRefs().filter { it.salaVipId == old.id }.map { it.programaId }.toSet()
        )
        val custom = salas.first { it.id == "custom_1" }
        assertEquals("Minha sala", custom.nome)
        assertEquals(listOf(SeedData.DP), db.salaVipDao().getAllCrossRefs().filter { it.salaVipId == "custom_1" }.map { it.programaId })
        assertTrue(salas.any { it.id == "seed_cpt_bidvest_premier_lounge" })
        assertEquals(14, userPreferences.salasSeedVersion.first())
    }
}
