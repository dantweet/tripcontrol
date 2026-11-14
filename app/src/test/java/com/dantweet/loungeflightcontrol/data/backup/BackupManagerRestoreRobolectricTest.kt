package com.dantweet.loungeflightcontrol.data.backup

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.db.LoungeSeedLoader
import com.dantweet.loungeflightcontrol.data.local.db.SeedData
import com.dantweet.loungeflightcontrol.data.local.db.toEntity
import com.dantweet.loungeflightcontrol.data.local.entity.AmenityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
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
 * Full BackupManager.importFromJson() integration test against a real,
 * in-memory Room database (Robolectric) and the app's real bundled
 * lounges_seed.json — no mocks, no fakes for the DB layer. Reproduces the
 * exact user-reported bug: restoring an old backup that still carries
 * structural lounge fields (name, IATA, programs, amenities) must leave the
 * current base padrão untouched, and must only apply the 4 personalization
 * fields.
 */
@RunWith(RobolectricTestRunner::class)
// Without this, Robolectric instantiates the real LoungeFlightControlApp (the
// manifest's @HiltAndroidApp class), which fires up its own onCreate() —
// including a real DatabaseSeeder.seedIfNeeded() run on a background coroutine
// against a *different*, file-backed AppDatabase — racing this test's own
// isolated in-memory database and its shared Context.dataStore. A bare
// Application sidesteps Hilt entirely, keeping this test's database the only
// one running.
@Config(sdk = [34], application = android.app.Application::class)
class BackupManagerRestoreRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var backupManager: BackupManager
    private lateinit var standardLoungeId: String
    private lateinit var originalProgramIds: Set<String>
    private lateinit var originalAmenityTypes: Set<String>
    private lateinit var originalNome: String
    private lateinit var originalIata: String

    @Before
    fun setup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val loungeSeedLoader = LoungeSeedLoader(context, json)

        // Seed the real base padrão for one real standard lounge, exactly like
        // DatabaseSeeder does — not a synthetic fixture.
        val seedLounges = loungeSeedLoader.loadLounges()
        require(seedLounges.isNotEmpty()) { "lounges_seed.json must be on the Robolectric classpath (isIncludeAndroidResources)" }
        val seedLounge = seedLounges.first()
        standardLoungeId = seedLounge.id
        originalNome = seedLounge.name
        originalIata = seedLounge.airportCode

        db.programDao().insertAll(
            loungeSeedLoader.loadLoungePrograms()
                .map { it.programId }
                .distinct()
                .map { com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity(it, it, it.take(3).uppercase(), "#000000") }
        )
        db.salaVipDao().insertSala(seedLounge.toEntity())
        val programs = loungeSeedLoader.loadLoungePrograms().filter { it.loungeId == standardLoungeId }
        db.salaVipDao().insertCrossRefs(programs.map { SalaVipProgramaCrossRef(it.loungeId, it.programId) })
        val amenities = loungeSeedLoader.loadLoungeAmenities().filter { it.loungeId == standardLoungeId }
        db.salaVipDao().insertAmenities(amenities.map { AmenityEntity(salaVipId = it.loungeId, tipo = it.amenityType) })
        originalProgramIds = programs.map { it.programId }.toSet()
        originalAmenityTypes = amenities.map { it.amenityType }.toSet()

        backupManager = BackupManager(
            context = context,
            db = db,
            programDao = db.programDao(),
            cardDao = db.cardDao(),
            beneficioDao = db.beneficioDao(),
            salaVipDao = db.salaVipDao(),
            cityDao = db.cityDao(),
            utilizacaoDao = db.utilizacaoDao(),
            flightDao = db.flightDao(),
            airlineDao = db.airlineDao(),
            travelDao = db.travelDao(),
            travelOtherTransportDao = db.travelOtherTransportDao(),
            travelLodgingDao = db.travelLodgingDao(),
            travelCarRentalDao = db.travelCarRentalDao(),
            travelDestinationDao = db.travelDestinationDao(),
            tripParticipantDao = db.tripParticipantDao(),
            personDao = db.personDao(),
            expenseDao = db.expenseDao(),
            expenseShareDao = db.expenseShareDao(),
            settlementDao = db.settlementDao(),
            expenseClosureDao = db.expenseClosureDao(),
            travelGuideDao = db.travelGuideDao(),
            loungeSeedLoader = loungeSeedLoader,
            flightApiPreferences = FlightApiPreferences(context),
            userPreferences = UserPreferences(context),
            cloudBackupPreferences = com.dantweet.loungeflightcontrol.data.cloud.CloudBackupPreferences(context),
            json = json
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `restoring an old backup with structural fields never overwrites base padrão structural data or amenities`() = runBlocking {
        // Simulates a backup file from before the LoungeOverride split existed:
        // the standard lounge's full (and, on purpose, WRONG/stale) structural
        // data sits directly in "salas" and "amenities". None of it may have
        // any effect — only loungeOverrides' 4 personalization fields plus (as
        // of AJUSTE 2) an explicit programaIds selection are ever applied.
        val oldBackupJson = """
            {
              "version": 6,
              "programs": [
                { "id": "bradesco_lounge", "name": "Bradesco Lounge", "shortName": "BL", "colorHex": "#CC0000" },
                { "id": "priority_pass", "name": "Priority Pass", "shortName": "PP", "colorHex": "#1B4F8A" },
                { "id": "loungekey", "name": "Lounge Key", "shortName": "LK", "colorHex": "#3A3A3A" },
                { "id": "dragon_pass", "name": "Dragon Pass", "shortName": "DP", "colorHex": "#1A1A2E" }
              ],
              "salas": [
                {
                  "id": "$standardLoungeId",
                  "nome": "NOME ERRADO DO BACKUP ANTIGO",
                  "codigoIATA": "ZZZ",
                  "cidade": "Cidade Errada",
                  "pais": "Brasil",
                  "terminal": "",
                  "proximoPortao": "",
                  "horarios": "",
                  "localizacaoFisica": "LOCAL ERRADO DO BACKUP ANTIGO",
                  "localizacao": "",
                  "politicaAcompanhantes": "",
                  "regrasAcesso": "",
                  "avaliacao": 0.0,
                  "isFavorita": false,
                  "observacoes": "",
                  "classificacao": "NACIONAL",
                  "isCustom": false
                }
              ],
              "salaProgramas": [
                { "salaVipId": "$standardLoungeId", "programaId": "programa_que_nao_deveria_existir" }
              ],
              "amenities": [
                { "id": 0, "salaVipId": "$standardLoungeId", "tipo": "cinema" }
              ],
              "loungeOverrides": [
                {
                  "salaId": "$standardLoungeId",
                  "localizacaoFisica": "TAMBEM ERRADO",
                  "localizacao": "Escada rolante em frente a Dufry",
                  "regrasAcesso": "Não escaneia o cartão de embarque pra Bradesco.",
                  "isFavorita": true,
                  "avaliacao": 4.5
                }
              ]
            }
        """.trimIndent()

        val result = backupManager.importFromJson(oldBackupJson)
        assertTrue("restore should succeed, not throw: ${result.exceptionOrNull()}", result.isSuccess)

        val restored = db.salaVipDao().getSalaById(standardLoungeId)!!

        // Structural fields: exactly what base padrão had before restore —
        // never the backup's wrong values.
        assertEquals(originalNome, restored.nome)
        assertEquals(originalIata, restored.codigoIATA)
        assertFalse(restored.nome.contains("ERRADO"))
        assertFalse(restored.localizacaoFisica.contains("ERRADO"))

        // The 4 personalizations: applied from loungeOverrides.
        assertEquals("Escada rolante em frente a Dufry", restored.localizacao)
        assertEquals("Não escaneia o cartão de embarque pra Bradesco.", restored.regrasAcesso)
        assertTrue(restored.isFavorita)
        assertEquals(4.5f, restored.avaliacao)

        // Programs and amenities: exactly the base padrão set, unaffected by
        // the backup's fabricated "programa_que_nao_deveria_existir"/"cinema"
        // (this loungeOverride has no programaIds field at all — absent, not
        // an explicit empty selection — so AJUSTE 2 must leave programs alone).
        val restoredProgramIds = db.salaVipDao().getAllCrossRefs()
            .filter { it.salaVipId == standardLoungeId }.map { it.programaId }.toSet()
        assertEquals(originalProgramIds, restoredProgramIds)

        val restoredAmenityTypes = db.salaVipDao().getAllAmenities()
            .filter { it.salaVipId == standardLoungeId }.map { it.tipo }.toSet()
        assertEquals(originalAmenityTypes, restoredAmenityTypes)
    }

    @Test
    fun `restoring a very old backup with no loungeOverrides field at all leaves the standard lounge fully untouched`() = runBlocking {
        // Still realistic: a v1-v3 backup always had "programs" (that field
        // predates loungeOverrides by several versions) — only loungeOverrides
        // itself is missing here.
        val veryOldBackupJson = """
            {
              "version": 3,
              "programs": [
                { "id": "bradesco_lounge", "name": "Bradesco Lounge", "shortName": "BL", "colorHex": "#CC0000" },
                { "id": "priority_pass", "name": "Priority Pass", "shortName": "PP", "colorHex": "#1B4F8A" },
                { "id": "loungekey", "name": "Lounge Key", "shortName": "LK", "colorHex": "#3A3A3A" },
                { "id": "dragon_pass", "name": "Dragon Pass", "shortName": "DP", "colorHex": "#1A1A2E" }
              ]
            }
        """.trimIndent()

        val result = backupManager.importFromJson(veryOldBackupJson)
        assertTrue(result.isSuccess)

        val restored = db.salaVipDao().getSalaById(standardLoungeId)!!
        assertEquals(originalNome, restored.nome)
        val restoredProgramIds = db.salaVipDao().getAllCrossRefs()
            .filter { it.salaVipId == standardLoungeId }.map { it.programaId }.toSet()
        assertEquals(originalProgramIds, restoredProgramIds)
    }

    // ── AJUSTE 1: programas padrão atuais sobrevivem a backups antigos ──────

    @Test
    fun `restoring an old backup that predates a current default program does not delete it`() = runBlocking {
        // AGL/NP are current default programs (SeedData.programs) not present
        // in this backup's "programs" list — simulating a backup taken before
        // they existed. Neither the mechanism nor the test hardcodes those two
        // ids as a special case: it asserts against the full current default
        // set (SeedData.DEFAULT_PROGRAM_IDS), whatever it happens to contain.
        db.programDao().insertAll(SeedData.programs)

        val oldBackupJson = """
            {
              "version": 3,
              "programs": [
                { "id": "bradesco_lounge", "name": "Bradesco Lounge", "shortName": "BL", "colorHex": "#CC0000" }
              ]
            }
        """.trimIndent()

        val result = backupManager.importFromJson(oldBackupJson)
        assertTrue("restore should succeed: ${result.exceptionOrNull()}", result.isSuccess)

        val remainingProgramIds = db.programDao().getAllList().map { it.id }.toSet()
        assertTrue(
            "every current default program must survive a restore that predates it: missing ${SeedData.DEFAULT_PROGRAM_IDS - remainingProgramIds}",
            remainingProgramIds.containsAll(SeedData.DEFAULT_PROGRAM_IDS)
        )
    }

    @Test
    fun `a standard lounge's association with a default program missing from an old backup is preserved`() = runBlocking {
        db.programDao().insertAll(SeedData.programs)
        db.salaVipDao().insertCrossRefs(
            listOf(SalaVipProgramaCrossRef(standardLoungeId, "amex_global_lounge_collection"))
        )

        val oldBackupJson = """
            {
              "version": 3,
              "programs": [
                { "id": "bradesco_lounge", "name": "Bradesco Lounge", "shortName": "BL", "colorHex": "#CC0000" }
              ]
            }
        """.trimIndent()

        val result = backupManager.importFromJson(oldBackupJson)
        assertTrue(result.isSuccess)

        val restoredProgramIds = db.salaVipDao().getAllCrossRefs()
            .filter { it.salaVipId == standardLoungeId }.map { it.programaId }.toSet()
        assertTrue(
            "lounge → AGL association must survive an old backup that predates AGL",
            "amex_global_lounge_collection" in restoredProgramIds
        )
    }

    // ── AJUSTE 2: personalização de Programas de Acesso em Sala VIP padrão ──

    @Test
    fun `a backup with an explicit programaIds selection restores exactly that selection for a standard lounge`() = runBlocking {
        db.programDao().insertAll(SeedData.programs)
        // Local pre-existing state: full base padrão (BL, PP, LK, DP).
        db.salaVipDao().insertCrossRefs(
            listOf("bradesco_lounge", "priority_pass", "loungekey", "dragon_pass")
                .map { SalaVipProgramaCrossRef(standardLoungeId, it) }
        )

        val backupJson = """
            {
              "version": 7,
              "programs": [
                { "id": "bradesco_lounge", "name": "Bradesco Lounge", "shortName": "BL", "colorHex": "#CC0000" },
                { "id": "priority_pass", "name": "Priority Pass", "shortName": "PP", "colorHex": "#1B4F8A" },
                { "id": "loungekey", "name": "Lounge Key", "shortName": "LK", "colorHex": "#3A3A3A" },
                { "id": "dragon_pass", "name": "Dragon Pass", "shortName": "DP", "colorHex": "#1A1A2E" },
                { "id": "amex_global_lounge_collection", "name": "American Express Global Lounge Collection", "shortName": "AGL", "colorHex": "#006FC9" }
              ],
              "loungeOverrides": [
                {
                  "salaId": "$standardLoungeId",
                  "localizacao": "",
                  "regrasAcesso": "",
                  "isFavorita": false,
                  "avaliacao": 0.0,
                  "programaIds": ["priority_pass", "amex_global_lounge_collection"]
                }
              ]
            }
        """.trimIndent()

        val result = backupManager.importFromJson(backupJson)
        assertTrue("restore should succeed: ${result.exceptionOrNull()}", result.isSuccess)

        val restoredProgramIds = db.salaVipDao().getAllCrossRefs()
            .filter { it.salaVipId == standardLoungeId }.map { it.programaId }.toSet()
        // Exactly the personalized selection — not the full base padrão (LK,
        // DP dropped by the user) and not empty either.
        assertEquals(setOf("priority_pass", "amex_global_lounge_collection"), restoredProgramIds)
    }

    @Test
    fun `a backup with an explicit empty programaIds selection restores zero programs, not the base padrão`() = runBlocking {
        db.programDao().insertAll(SeedData.programs)
        db.salaVipDao().insertCrossRefs(
            listOf("bradesco_lounge", "priority_pass")
                .map { SalaVipProgramaCrossRef(standardLoungeId, it) }
        )

        val backupJson = """
            {
              "version": 7,
              "programs": [
                { "id": "bradesco_lounge", "name": "Bradesco Lounge", "shortName": "BL", "colorHex": "#CC0000" },
                { "id": "priority_pass", "name": "Priority Pass", "shortName": "PP", "colorHex": "#1B4F8A" }
              ],
              "loungeOverrides": [
                {
                  "salaId": "$standardLoungeId",
                  "localizacao": "",
                  "regrasAcesso": "",
                  "isFavorita": false,
                  "avaliacao": 0.0,
                  "programaIds": []
                }
              ]
            }
        """.trimIndent()

        val result = backupManager.importFromJson(backupJson)
        assertTrue(result.isSuccess)

        val restoredProgramIds = db.salaVipDao().getAllCrossRefs()
            .filter { it.salaVipId == standardLoungeId }.map { it.programaId }.toSet()
        assertTrue(
            "an explicit empty selection ([]) must be applied as zero programs, not fall back to the base padrão",
            restoredProgramIds.isEmpty()
        )
    }

    @Test
    fun `exporting then reimporting a standard lounge's personalized programs round-trips exactly`() = runBlocking {
        db.programDao().insertAll(SeedData.programs)
        db.salaVipDao().deleteCrossRefsBySala(standardLoungeId)
        db.salaVipDao().insertCrossRefs(
            listOf("priority_pass", "dragon_pass").map { SalaVipProgramaCrossRef(standardLoungeId, it) }
        )

        val exported = backupManager.exportToJson()

        // Simulate a fresh install: local association reset back to nothing.
        db.salaVipDao().deleteCrossRefsBySala(standardLoungeId)

        val result = backupManager.importFromJson(exported)
        assertTrue(result.isSuccess)

        val restoredProgramIds = db.salaVipDao().getAllCrossRefs()
            .filter { it.salaVipId == standardLoungeId }.map { it.programaId }.toSet()
        assertEquals(setOf("priority_pass", "dragon_pass"), restoredProgramIds)
    }

    // ── AJUSTE 3: unificação Cidade/Estado/País, compatibilidade com backups antigos ──

    @Test
    fun `restoring an old backup (no estado field) resolves a custom lounge's cidade-pais against the current cities table`() = runBlocking {
        db.cityDao().insertAll(
            listOf(
                CityEntity(
                    city = "Testópolis", state = "Estado de Teste", country = "País de Teste",
                    countryCode = "TT", searchKey = "Testópolis".normalizeForSearch()
                )
            )
        )

        val oldBackupJson = """
            {
              "version": 6,
              "salas": [
                {
                  "id": "custom_sala_old",
                  "nome": "Minha Sala Custom",
                  "codigoIATA": "TST",
                  "cidade": "Testópolis",
                  "pais": "País de Teste",
                  "terminal": "",
                  "proximoPortao": "",
                  "horarios": "",
                  "localizacaoFisica": "",
                  "localizacao": "",
                  "politicaAcompanhantes": "",
                  "regrasAcesso": "",
                  "avaliacao": 0.0,
                  "isFavorita": false,
                  "observacoes": "",
                  "classificacao": "NACIONAL",
                  "isCustom": true
                }
              ]
            }
        """.trimIndent()

        val result = backupManager.importFromJson(oldBackupJson)
        assertTrue("restore should succeed: ${result.exceptionOrNull()}", result.isSuccess)

        val restored = db.salaVipDao().getSalaById("custom_sala_old")!!
        assertEquals("Testópolis", restored.cidade)
        assertEquals("Estado de Teste", restored.estado)
        assertEquals("País de Teste", restored.pais)
    }

    @Test
    fun `restoring an old backup whose city has no unambiguous match preserves the old cidade-pais, estado stays blank`() = runBlocking {
        val oldBackupJson = """
            {
              "version": 6,
              "salas": [
                {
                  "id": "custom_sala_unmatched",
                  "nome": "Minha Sala Sem Match",
                  "codigoIATA": "ZZZ",
                  "cidade": "CidadeQueNaoExisteXYZ",
                  "pais": "PaísInexistente",
                  "terminal": "",
                  "proximoPortao": "",
                  "horarios": "",
                  "localizacaoFisica": "",
                  "localizacao": "",
                  "politicaAcompanhantes": "",
                  "regrasAcesso": "",
                  "avaliacao": 0.0,
                  "isFavorita": false,
                  "observacoes": "",
                  "classificacao": "NACIONAL",
                  "isCustom": true
                }
              ]
            }
        """.trimIndent()

        val result = backupManager.importFromJson(oldBackupJson)
        assertTrue(result.isSuccess)

        val restored = db.salaVipDao().getSalaById("custom_sala_unmatched")!!
        assertEquals("CidadeQueNaoExisteXYZ", restored.cidade)
        assertEquals("PaísInexistente", restored.pais)
        assertTrue("no unambiguous match => never lose the sala, estado stays blank", restored.estado.isBlank())
    }

    @Test
    fun `a new-format backup that already carries estado is trusted as-is, no re-resolution`() = runBlocking {
        // If a lookup happened here it would find nothing (no matching city row
        // inserted), which would wrongly blank out an estado the backup already
        // had explicitly.
        val oldBackupJson = """
            {
              "version": 7,
              "salas": [
                {
                  "id": "custom_sala_new_format",
                  "nome": "Sala Formato Novo",
                  "codigoIATA": "NEW",
                  "cidade": "Cidade Nova",
                  "estado": "Estado Já Resolvido",
                  "pais": "País Novo",
                  "terminal": "",
                  "proximoPortao": "",
                  "horarios": "",
                  "localizacaoFisica": "",
                  "localizacao": "",
                  "politicaAcompanhantes": "",
                  "regrasAcesso": "",
                  "avaliacao": 0.0,
                  "isFavorita": false,
                  "observacoes": "",
                  "classificacao": "NACIONAL",
                  "isCustom": true
                }
              ]
            }
        """.trimIndent()

        val result = backupManager.importFromJson(oldBackupJson)
        assertTrue(result.isSuccess)

        val restored = db.salaVipDao().getSalaById("custom_sala_new_format")!!
        assertEquals("Estado Já Resolvido", restored.estado)
    }
}
