package com.dantweet.loungeflightcontrol.data.backup

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.db.LoungeSeedLoader
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE (auditoria de segurança — integridade do backup, ver SECURITY_AUDIT_2026-10-18.md
 * / KNOWN_ISSUES.md SEC-003): [BackupData.contentChecksum] é um SHA-256 do
 * conteúdo (sem chave — detecta corrupção/edição, não é uma assinatura contra
 * um atacante que recalcule o hash de propósito). Verifica o round-trip real
 * via [BackupManager.exportToJson]/[BackupManager.importFromJson], que um
 * arquivo com o conteúdo alterado é rejeitado SEM gravar nada no banco, e que
 * um backup antigo sem o campo (contentChecksum == null) continua sendo
 * aceito normalmente — a verificação nunca bloqueia restaurações legítimas
 * de backups anteriores a esta versão.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BackupIntegrityChecksumRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var backupManager: BackupManager
    private lateinit var userPreferences: UserPreferences

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }
        userPreferences = UserPreferences(context)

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
            loungeSeedLoader = LoungeSeedLoader(context, json),
            flightApiPreferences = FlightApiPreferences(context),
            userPreferences = userPreferences,
            cloudBackupPreferences = com.dantweet.loungeflightcontrol.data.cloud.CloudBackupPreferences(context),
            json = json
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `exportToJson writes a non-null contentChecksum and importFromJson of that same file succeeds`() = runBlocking {
        userPreferences.setNomeUsuario("Ana")

        val exported = backupManager.exportToJson()
        val data = Json { ignoreUnknownKeys = true }.decodeFromString<BackupData>(exported)
        assertNotNull("export must always stamp a checksum", data.contentChecksum)

        val result = backupManager.importFromJson(exported)
        assertTrue("importing the exact exported file must succeed: ${result.exceptionOrNull()}", result.isSuccess)
    }

    @Test
    fun `importFromJson rejects a file whose content was altered without recomputing the checksum`() = runBlocking {
        userPreferences.setNomeUsuario("Ana")
        val exported = backupManager.exportToJson()

        // Tampers with a value while leaving "contentChecksum" untouched — the
        // scenario this check exists for: a casually edited/corrupted file.
        val tampered = exported.replace("\"Ana\"", "\"Pedro\"")
        require(tampered != exported) { "test setup: expected nomeUsuario \"Ana\" in the exported JSON" }

        val result = backupManager.importFromJson(tampered)

        assertFalse("a tampered backup must never be silently accepted", result.isSuccess)
        assertTrue(
            "failure must be the checksum check, not something else: ${result.exceptionOrNull()}",
            result.exceptionOrNull()?.message?.contains("checksum") == true
        )
        // Nothing from the tampered file may have reached the DB/preferences.
        assertTrue(userPreferences.nomeUsuario.first() == "Ana")
    }

    @Test
    fun `importFromJson still accepts a legacy backup with no contentChecksum field at all`() = runBlocking {
        val legacyBackupJson = """{ "version": 9, "nomeUsuario": "Backup Antigo" }"""

        val result = backupManager.importFromJson(legacyBackupJson)

        assertTrue("a pre-existing backup without a checksum must never be blocked by this check: ${result.exceptionOrNull()}", result.isSuccess)
    }

    private val backupJson = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

    private fun sha256Hex(input: String): String =
        MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    /**
     * Um arquivo como uma versão ANTERIOR do app o teria gravado: sem um campo
     * que o modelo atual tem ([BackupData.flightRunnerHighScore]) e com o
     * checksum calculado sobre o texto daquela época. Reserializar com o modelo
     * atual reintroduz o campo — só a verificação sobre o próprio arquivo passa.
     */
    private suspend fun backupFromOlderModelShape(): String {
        val tree = backupJson.parseToJsonElement(backupManager.exportToJson()).jsonObject
        val olderShape = JsonObject(
            tree.toMutableMap().apply {
                remove("flightRunnerHighScore")
                put("contentChecksum", JsonNull)
            }
        )
        val checksum = sha256Hex(backupJson.encodeToString(JsonElement.serializer(), olderShape))
        return backupJson.encodeToString(
            JsonElement.serializer(),
            JsonObject(olderShape.toMutableMap().apply { put("contentChecksum", JsonPrimitive(checksum)) })
        )
    }

    @Test
    fun `a checksummed backup written before a field existed is still accepted`() = runBlocking {
        userPreferences.setNomeUsuario("Ana")
        val olderBackup = backupFromOlderModelShape()

        val result = backupManager.importFromJson(olderBackup)

        assertTrue("adding a field to the model must never invalidate existing backups: ${result.exceptionOrNull()}", result.isSuccess)
    }

    @Test
    fun `a checksummed backup from an older model shape is still rejected when tampered`() = runBlocking {
        userPreferences.setNomeUsuario("Ana")
        val tampered = backupFromOlderModelShape().replace("\"Ana\"", "\"Pedro\"")

        val result = backupManager.importFromJson(tampered)

        assertFalse(result.isSuccess)
        assertTrue(result.exceptionOrNull()?.message?.contains("checksum") == true)
        assertTrue(userPreferences.nomeUsuario.first() == "Ana")
    }

    @Test
    fun `re-encoding a backup JSON tree reproduces the exported text byte for byte`() {
        // What makes the file-based verification valid for real files: the text a
        // data-class export produced must survive parse + re-encode unchanged.
        val data = BackupData(
            version = 10,
            exportedAt = 1_762_000_000_123L,
            nomeUsuario = "José \"Zé\" D'Ávila\n— São Paulo / 東京",
            themeDark = null,
            loungeOverrides = listOf(
                LoungeOverride(salaId = "s1", avaliacao = 3.7f, programaIds = emptyList()),
                LoungeOverride(salaId = "s2", avaliacao = 0f, programaIds = null, localizacao = "Piso 2\tAla <Norte> & Sul")
            ),
            flightSettings = FlightSettingsBackup(),
            flightRunnerHighScore = 42
        )
        val exported = backupJson.encodeToString(BackupData.serializer(), data)

        val reEncoded = backupJson.encodeToString(JsonElement.serializer(), backupJson.parseToJsonElement(exported))

        assertEquals(exported, reEncoded)
    }
}
