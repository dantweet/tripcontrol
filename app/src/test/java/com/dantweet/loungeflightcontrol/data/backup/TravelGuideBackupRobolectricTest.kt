package com.dantweet.loungeflightcontrol.data.backup

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.db.LoungeSeedLoader
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideEntryEntity
import com.dantweet.loungeflightcontrol.data.local.entity.travelGuideCityKey
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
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
 * AJUSTE (correção de compilação — suíte de testes bloqueada): este arquivo
 * testava o modelo ANTIGO do Guia de Viagem (escopado por `tripId`) —
 * substituído há várias rodadas pelo modelo compartilhado por CIDADE
 * (`cityKey`). Portado campo a campo para a API atual, preservando a
 * intenção original — nenhuma cobertura nova adicionada.
 *
 * AJUSTE (Guia de viagem): full BackupManager export/import round-trip
 * against a real in-memory Room database — same pattern as
 * BackupManagerRestoreRobolectricTest, no mocks for the DB layer.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class TravelGuideBackupRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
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
            userPreferences = UserPreferences(context),
            cloudBackupPreferences = com.dantweet.loungeflightcontrol.data.cloud.CloudBackupPreferences(context),
            json = json
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun travel(id: String) = TravelEntity(
        id = id, destinationCity = "Gramado", destinationState = "RS",
        startDate = "2026-01-01", endDate = "2026-01-05", createdAt = 0L
    )

    private val gramadoKey = travelGuideCityKey("Gramado", "RS", null)
    private val bonitoKey = travelGuideCityKey("Bonito", null, null)

    @Test
    fun `exporting a city's guide entries includes every field, and importing restores them linked to the correct city`() = runBlocking {
        db.travelDao().insert(travel("t1"))
        db.travelGuideDao().insert(
            TravelGuideEntryEntity(
                id = "g1", cityKey = gramadoKey, cityName = "Gramado", cityState = "RS",
                name = "Restaurante X", category = "RESTAURANT",
                address = "Rua das Flores, 123", contact = "(11) 99999-0000", notes = "Pedir o risoto"
            )
        )
        // Only the required field filled — must round-trip with every optional field null.
        db.travelGuideDao().insert(TravelGuideEntryEntity(id = "g2", cityKey = gramadoKey, cityName = "Gramado", cityState = "RS", name = "Guia turístico Z"))
        // A different city's entry must never leak into Gramado's on restore.
        db.travelGuideDao().insert(TravelGuideEntryEntity(id = "g3", cityKey = bonitoKey, cityName = "Bonito", name = "Hotel Y"))

        val exported = backupManager.exportToJson()

        db.travelGuideDao().clear()
        db.travelDao().clear()
        assertTrue(db.travelGuideDao().getAllList().isEmpty())

        backupManager.importFromJson(exported)

        val restoredGramado = db.travelGuideDao().getByCityKeyList(gramadoKey)
        val restoredBonito = db.travelGuideDao().getByCityKeyList(bonitoKey)
        assertEquals(2, restoredGramado.size)
        assertEquals(1, restoredBonito.size)
        assertEquals("Hotel Y", restoredBonito.single().name)

        val restoredFull = restoredGramado.first { it.id == "g1" }
        assertEquals("Restaurante X", restoredFull.name)
        assertEquals("RESTAURANT", restoredFull.category)
        assertEquals("Rua das Flores, 123", restoredFull.address)
        assertEquals("(11) 99999-0000", restoredFull.contact)
        assertEquals("Pedir o risoto", restoredFull.notes)

        val restoredMinimal = restoredGramado.first { it.id == "g2" }
        assertEquals("Guia turístico Z", restoredMinimal.name)
        assertEquals(null, restoredMinimal.category)
        assertEquals(null, restoredMinimal.address)
    }

    @Test
    fun `importing a backup with no travelGuideEntries field at all never fails, never creates fictitious records and never erases the local guide`() = runBlocking {
        db.travelDao().insert(travel("t1"))
        db.travelGuideDao().insert(TravelGuideEntryEntity(id = "g1", cityKey = gramadoKey, cityName = "Gramado", cityState = "RS", name = "Já existente"))

        // An old backup, from before this field existed — same shape a real
        // pre-upgrade export would have.
        val oldBackupJson = """{ "version": 6, "travels": [ { "id": "t1", "destinationCity": "Gramado", "startDate": "2026-01-01", "endDate": "2026-01-05", "createdAt": 0 } ] }"""

        val result = backupManager.importFromJson(oldBackupJson)

        assertTrue(result.isSuccess)
        // Guia de Viagem é categoria própria desde o formato v12 e o campo ausente (null) significa "o
        // arquivo não traz o módulo" — restaurar Viagens de um backup antigo nunca apaga o guia local,
        // nem inventa registros que não existiam.
        val entries = db.travelGuideDao().getAllList()
        assertEquals(1, entries.size)
        assertEquals("Já existente", entries.single().name)
    }

    @Test
    fun `restoring only a non-TRAVELS section leaves existing guide entries untouched`() = runBlocking {
        db.travelDao().insert(travel("t1"))
        db.travelGuideDao().insert(TravelGuideEntryEntity(id = "g1", cityKey = gramadoKey, cityName = "Gramado", cityState = "RS", name = "Preservado"))

        val settingsOnlyBackup = """{ "version": 9, "includedSections": ["settings"], "nomeUsuario": "Ana" }"""
        backupManager.importFromJson(settingsOnlyBackup, sections = setOf(BackupSection.SETTINGS))

        val entries = db.travelGuideDao().getByCityKeyList(gramadoKey)
        assertEquals(1, entries.size)
        assertEquals("Preservado", entries.single().name)
    }
}
