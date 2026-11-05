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
            expenseDao = db.expenseDao(),
            expenseShareDao = db.expenseShareDao(),
            settlementDao = db.settlementDao(),
            expenseClosureDao = db.expenseClosureDao(),
            travelGuideDao = db.travelGuideDao(),
            loungeSeedLoader = LoungeSeedLoader(context, json),
            flightApiPreferences = FlightApiPreferences(context),
            userPreferences = userPreferences,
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
}
