package com.dantweet.loungeflightcontrol.round12

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.backup.BackupManager
import com.dantweet.loungeflightcontrol.data.backup.InvalidBackupException
import com.dantweet.loungeflightcontrol.data.backup.NewerBackupVersionException
import com.dantweet.loungeflightcontrol.data.backup.TripRemovalNotConfirmedException
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupPreferences
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.db.LoungeSeedLoader
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.ExpenseLinkTarget
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Rodada 12: restauração de backup, gravação de despesas e revisão de backup pendente. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class Round12BackupRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var backupManager: BackupManager
    private lateinit var cloudPrefs: CloudBackupPreferences
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        cloudPrefs = CloudBackupPreferences(context)
        backupManager = BackupManager(
            context = context, db = db, programDao = db.programDao(), cardDao = db.cardDao(),
            beneficioDao = db.beneficioDao(), salaVipDao = db.salaVipDao(), cityDao = db.cityDao(),
            utilizacaoDao = db.utilizacaoDao(), flightDao = db.flightDao(), airlineDao = db.airlineDao(),
            travelDao = db.travelDao(), travelOtherTransportDao = db.travelOtherTransportDao(),
            travelLodgingDao = db.travelLodgingDao(), travelCarRentalDao = db.travelCarRentalDao(),
            travelDestinationDao = db.travelDestinationDao(), tripParticipantDao = db.tripParticipantDao(),
            personDao = db.personDao(), expenseDao = db.expenseDao(), expenseShareDao = db.expenseShareDao(),
            settlementDao = db.settlementDao(), expenseClosureDao = db.expenseClosureDao(),
            travelGuideDao = db.travelGuideDao(), loungeSeedLoader = LoungeSeedLoader(context, json),
            flightApiPreferences = FlightApiPreferences(context), userPreferences = UserPreferences(context),
            cloudBackupPreferences = cloudPrefs, json = json
        )
    }

    @After
    fun tearDown() {
        if (::db.isInitialized) db.close()
    }

    private fun trip(id: String) = TravelEntity(
        id = id, name = "Viagem $id", destinationCity = "Lisboa", startDate = "2026-09-01",
        endDate = "2026-09-10", createdAt = 0L
    )

    // ── B01: arquivo vazio, sem versão ou de versão mais nova é recusado sem mudar nada ──
    @Test
    fun `empty object, missing version and newer version are refused and nothing changes`() = runBlocking {
        db.travelDao().insert(trip("t1"))
        assertTrue(backupManager.importFromJson("{}").exceptionOrNull() is InvalidBackupException)
        assertTrue(backupManager.importFromJson("""{"travels":[]}""").exceptionOrNull() is InvalidBackupException)
        val newer = backupManager.importFromJson("""{"version":999,"travels":[]}""").exceptionOrNull()
        assertTrue(newer is NewerBackupVersionException)
        assertNotNull(db.travelDao().getById("t1"))
    }

    // ── B01: seção ausente do arquivo não apaga o que existe ──
    @Test
    fun `a section absent from the file is not cleared`() = runBlocking {
        db.travelDao().insert(trip("t1"))
        val result = backupManager.importFromJson("""{"version":12,"cards":[]}""")
        assertTrue(result.exceptionOrNull()?.toString(), result.isSuccess)
        assertNotNull(db.travelDao().getById("t1"))
    }

    // ── B03: viagem que sumiria pede confirmação ──
    @Test
    fun `restoring travels that remove a local trip requires confirmation`() = runBlocking {
        db.travelDao().insert(trip("local"))
        val first = backupManager.importFromJson("""{"version":12,"travels":[]}""").exceptionOrNull()
        assertTrue(first is TripRemovalNotConfirmedException)
        assertEquals(listOf("local"), (first as TripRemovalNotConfirmedException).trips.map { it.tripId })
        assertNotNull(db.travelDao().getById("local"))

        val confirmed = backupManager.importFromJson("""{"version":12,"travels":[]}""", confirmedTripRemoval = true)
        assertTrue(confirmed.exceptionOrNull()?.toString(), confirmed.isSuccess)
        assertNull(db.travelDao().getById("local"))
    }

    // ── B10 + B18: regra do rateio na gravação; vínculo só ao salvar ──
    @Test
    fun `invalid split is refused and the link is written together with the expense`() = runBlocking {
        val repo = ExpenseRepository(db, db.expenseDao(), db.expenseShareDao(), db.settlementDao(), db.flightDao(), db.travelLodgingDao(), db.travelCarRentalDao(), db.travelOtherTransportDao())
        db.travelDao().insert(trip("t1"))
        db.flightDao().insert(
            FlightEntity(
                id = "f1", airlineIata = "LA", flightNumber = "LA1", date = "2026-09-01", originIata = "GRU",
                destinationIata = "LIS", departureTimeLocal = "10:00", isInternational = true, flightType = "IDA", createdAt = 0L
            )
        )
        val expense = ExpenseEntity(
            id = "e1", tripId = "t1", description = "Voo", amountMinor = 1000, currency = "BRL",
            date = "2026-09-01", paidByParticipantId = "p1", paidByName = "Você"
        )
        fun share(id: String, person: String, amount: Long) =
            ExpenseShareEntity(id = id, expenseId = "e1", participantId = person, participantName = person, amountMinor = amount)

        assertTrue(runCatching { repo.save(expense, listOf(share("s1", "p1", 400))) }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(runCatching { repo.save(expense, listOf(share("s1", "p1", 500), share("s2", "p1", 500))) }.exceptionOrNull() is IllegalArgumentException)
        assertNull(db.expenseDao().getById("e1"))
        assertNull(db.flightDao().getById("f1")!!.linkedExpenseId)

        repo.save(expense, listOf(share("s1", "p1", 600), share("s2", "p2", 400)), ExpenseLinkTarget(ExpenseLinkTarget.Kind.FLIGHT, listOf("f1")))
        assertNotNull(db.expenseDao().getById("e1"))
        assertEquals("e1", db.flightDao().getById("f1")!!.linkedExpenseId)
    }

    // ── B05: alteração feita durante o envio mantém o backup pendente ──
    @Test
    fun `change made after the export snapshot keeps the backup pending`() = runBlocking {
        cloudPrefs.markChanged()
        val captured = cloudPrefs.changeRevision.first()
        cloudPrefs.markChanged()
        cloudPrefs.markUploaded(captured)
        assertTrue(cloudPrefs.pendingBackup.first())
        cloudPrefs.markUploaded(cloudPrefs.changeRevision.first())
        assertFalse(cloudPrefs.pendingBackup.first())
    }
}
