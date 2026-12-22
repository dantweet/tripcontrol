package com.dantweet.loungeflightcontrol.data.local.db

import android.content.Context
import android.content.res.Configuration
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.screens.sala_edit.SalaEditUiState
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
import java.util.Locale

/**
 * Rodada 04 (docs/Ajustes.md, itens 1 e 2): 8 salas padrão novas, 4 programas
 * padrão novos (Nubank Lounge, Inter, Banco do Brasil, Itaú) e a comodidade
 * "Área infantil" (`kids`). Usa os assets reais do seed e um DatabaseSeeder real.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class Round04LoungesSeedRobolectricTest {

    private data class Expected(
        val id: String, val name: String, val iata: String, val city: String, val estado: String,
        val terminal: String, val horarios: String, val local: String, val classification: String,
        val programs: Set<String>, val amenities: Set<String>
    )

    private val expected = listOf(
        Expected("seed_gru_nubank_ultravioleta_t3", "Nubank Ultravioleta Lounge", "GRU", "São Paulo", "São Paulo", "T3", "06:00–23:00",
            "Próximo ao portão 329", "INTERNACIONAL", setOf("nubank_lounge"),
            setOf("wifi", "food", "bar", "coffee", "business", "quiet", "kids")),
        Expected("seed_for_inter_lounge", "Inter Lounge", "FOR", "Fortaleza", "Ceará", "Terminal 1 Doméstico", "06:00–22:00",
            "Sala de embarque doméstico, em frente ao portão 12", "NACIONAL", setOf("inter"),
            setOf("wifi", "food", "bar", "coffee", "business", "quiet", "shower", "kids")),
        Expected("seed_gru_casa_bb_t3", "Casa BB", "GRU", "São Paulo", "São Paulo", "T3", "24h",
            "Área de embarque internacional, mezanino, acesso em frente ao Duty Free", "INTERNACIONAL", setOf("banco_do_brasil"),
            setOf("wifi", "food", "bar", "business", "quiet")),
        Expected("seed_cgh_w_premium_lounge_congonhas", "W Premium Lounge Congonhas", "CGH", "São Paulo", "São Paulo", "Doméstico", "04:00–23:00",
            "Mezanino, antes da segurança, à esquerda das escadas rolantes que levam ao raio-x", "NACIONAL", setOf("dragon_pass"),
            setOf("wifi", "food", "bar", "business")),
        Expected("seed_gru_pedra_preta_itau_t3", "Sala Pedra Preta (Itaú)", "GRU", "São Paulo", "São Paulo", "T3", "24h",
            "Área internacional, após a segurança e o controle de passaportes", "INTERNACIONAL", setOf("itau"),
            setOf("wifi", "food", "bar", "business", "quiet", "shower", "kids")),
        Expected("seed_sdu_harmony_lounge", "Harmony Lounge Santos Dumont", "SDU", "Rio de Janeiro", "Rio de Janeiro", "Doméstico", "05:30–21:00",
            "1º pavimento, lado direito, antes da inspeção de segurança", "NACIONAL", setOf("dragon_pass"),
            setOf("wifi", "food", "bar", "coffee", "business", "quiet")),
        Expected("seed_sjp_zenith_vip_lounge", "Zenith VIP Lounge", "SJP", "São José do Rio Preto", "São Paulo", "Terminal principal", "06:00–22:00",
            "Térreo, área pública, antes da segurança, em frente aos balcões de check-in, à esquerda", "NACIONAL", setOf("dragon_pass"),
            setOf("food", "business", "quiet")),
        Expected("seed_ssa_amani_lounge", "Amaní Lounge", "SSA", "Salvador", "Bahia", "Pós-embarque", "08:00–00:00",
            "1º piso, após a inspeção de segurança, sentido portões 18 a 26", "NACIONAL", setOf("dragon_pass"),
            setOf("food", "bar", "coffee", "business", "quiet", "shower"))
    )

    private val newPrograms = mapOf(
        "nubank_lounge" to Triple("Nubank Lounge", "NU", "#820AD1"),
        "inter" to Triple("Inter", "IN", "#FF7A00"),
        "banco_do_brasil" to Triple("Banco do Brasil", "BB", "#F9DD16"),
        "itau" to Triple("Itaú", "IT", "#EC7000")
    )

    private lateinit var context: Context
    private lateinit var loader: LoungeSeedLoader
    private lateinit var db: AppDatabase
    private lateinit var userPreferences: UserPreferences
    private lateinit var seeder: DatabaseSeeder

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        val json = Json { ignoreUnknownKeys = true }
        loader = LoungeSeedLoader(context, json)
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

    /** Instalação já existente, no catálogo anterior: só os 7 programas antigos, seeds nas versões anteriores. */
    private suspend fun simulateExistingInstallOnPreviousCatalog() {
        userPreferences.setOnboarded(true)
        userPreferences.setProgramsSeedVersion(1)
        userPreferences.setSalasSeedVersion(10)
        userPreferences.setSalaCidadeEstadoLoungeSeedVersionProcessed(10)
        userPreferences.setCitiesSeedVersion(0)
        db.programDao().insertAll(SeedData.programs.filter { it.id !in newPrograms.keys })
    }

    @Test
    fun `seed real traz as 8 salas novas com os dados informados`() {
        val lounges = loader.loadLounges()
        assertEquals(127, lounges.size)
        assertEquals("ids sem duplicata", lounges.size, lounges.map { it.id }.toSet().size)
        val byId = lounges.associateBy { it.id }
        expected.forEach { e ->
            val l = byId.getValue(e.id)
            assertEquals(e.name, l.name)
            assertEquals(e.iata, l.airportCode)
            assertEquals(e.city, l.city)
            assertEquals("Brasil", l.country)
            assertEquals(e.terminal, l.terminal)
            assertEquals(e.horarios, l.horarios)
            assertEquals(e.local, l.localizacaoFisica)
            assertEquals(e.classification, l.classification)
        }
    }

    @Test
    fun `programas e comodidades de cada sala nova batem, sem duplicatas`() {
        val programs = loader.loadLoungePrograms()
        val amenities = loader.loadLoungeAmenities()
        expected.forEach { e ->
            val p = programs.filter { it.loungeId == e.id }.map { it.programId }
            val a = amenities.filter { it.loungeId == e.id }.map { it.amenityType }
            assertEquals(e.id, e.programs, p.toSet())
            assertEquals(e.id, p.size, p.toSet().size)
            assertEquals(e.id, e.amenities, a.toSet())
            assertEquals(e.id, a.size, a.toSet().size)
        }
        // Todo programa usado no seed existe entre os programas padrão (senão a FK derruba a sincronização).
        assertTrue(programs.map { it.programId }.toSet().all { it in SeedData.DEFAULT_PROGRAM_IDS })
    }

    @Test
    fun `os 4 programas novos sao padrao com nome, sigla e cor definidos`() {
        val byId = SeedData.programs.associateBy { it.id }
        assertEquals(11, SeedData.programs.size)
        newPrograms.forEach { (id, v) ->
            val p = byId.getValue(id)
            assertEquals(v.first, p.name)
            assertEquals(v.second, p.shortName)
            assertEquals(v.third, p.colorHex)
        }
        assertEquals("siglas únicas", SeedData.programs.size, SeedData.programs.map { it.shortName }.toSet().size)
    }

    @Test
    fun `instalacao existente recebe os 4 programas e as 8 salas com Estado resolvido`() = runBlocking {
        simulateExistingInstallOnPreviousCatalog()

        seeder.seedIfNeeded()

        val programs = db.programDao().getAllList().associateBy { it.id }
        newPrograms.forEach { (id, v) ->
            val p = programs[id]
            assertNotNull("programa $id deve chegar à instalação existente", p)
            assertEquals(v.first, p!!.name)
            assertEquals(v.second, p.shortName)
        }
        val crossRefs = db.salaVipDao().getAllCrossRefs()
        val amenities = db.salaVipDao().getAllAmenities()
        expected.forEach { e ->
            val sala = db.salaVipDao().getSalaById(e.id)
            assertNotNull(e.id, sala)
            assertFalse(sala!!.isCustom)
            assertEquals(e.city, sala.cidade)
            assertEquals(e.estado, sala.estado)
            assertEquals("Brasil", sala.pais)
            assertEquals(e.programs, crossRefs.filter { it.salaVipId == e.id }.map { it.programaId }.toSet())
            assertEquals(e.amenities, amenities.filter { it.salaVipId == e.id }.map { it.tipo }.toSet())
        }
    }

    @Test
    fun `sincronizacao nao mexe em programa existente nem em programa criado pelo usuario`() = runBlocking {
        simulateExistingInstallOnPreviousCatalog()
        val pp = db.programDao().getById(SeedData.PP)!!
        db.programDao().update(pp.copy(colorHex = "#123456"))
        db.programDao().insert(ProgramEntity("user_prog_x", "Meu Programa", "MP", "#000000"))

        seeder.seedIfNeeded()

        assertEquals("#123456", db.programDao().getById(SeedData.PP)!!.colorHex)
        assertEquals("Meu Programa", db.programDao().getById("user_prog_x")!!.name)
        assertEquals(12, db.programDao().getAllList().size)
    }

    @Test
    fun `rodar o seeder duas vezes nao duplica programas, salas nem vinculos`() = runBlocking {
        simulateExistingInstallOnPreviousCatalog()

        seeder.seedIfNeeded()
        seeder.seedIfNeeded()

        assertEquals(11, db.programDao().getAllList().size)
        expected.forEach { e ->
            assertEquals(1, db.salaVipDao().getAllList().count { it.id == e.id })
            assertEquals(e.programs.size, db.salaVipDao().getAllCrossRefs().count { it.salaVipId == e.id })
            assertEquals(e.amenities.size, db.salaVipDao().getAllAmenities().count { it.salaVipId == e.id })
        }
    }

    @Test
    fun `instalacao nova recebe os 11 programas e as 127 salas`() = runBlocking {
        userPreferences.setOnboarded(false)
        userPreferences.setProgramsSeedVersion(0)
        userPreferences.setSalasSeedVersion(0)
        userPreferences.setSalaCidadeEstadoLoungeSeedVersionProcessed(0)
        userPreferences.setCitiesSeedVersion(0)

        seeder.seedIfNeeded()

        assertEquals(11, db.programDao().getAllList().size)
        assertEquals(127, db.salaVipDao().getAllList().count { !it.isCustom })
    }

    @Test
    fun `comodidade Area infantil no catalogo, com rotulo nos tres idiomas`() {
        assertTrue("kids" in SalaEditUiState.AMENITY_CATALOG)
        fun label(tag: String): String {
            val conf = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
            return AppIcons.amenityLabel(context.createConfigurationContext(conf), "kids")
        }
        assertEquals("Área infantil", label("pt-BR"))
        assertEquals("Kids area", label("en"))
        assertEquals("Área infantil", label("es"))
        assertTrue(AppIcons.amenity("kids") != AppIcons.amenity("desconhecida"))
    }
}
