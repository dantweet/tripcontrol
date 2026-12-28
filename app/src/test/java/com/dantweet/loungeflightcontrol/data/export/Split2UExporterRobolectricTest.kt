package com.dantweet.loungeflightcontrol.data.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.data.repository.PersonRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.domain.usecase.Split2UExportError
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class Split2UExporterRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var exporter: Split2UExporter
    private lateinit var expenseRepository: ExpenseRepository

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        expenseRepository = ExpenseRepository(db, db.expenseDao(), db.expenseShareDao(), db.settlementDao(), db.flightDao(), db.travelLodgingDao(), db.travelCarRentalDao(), db.travelOtherTransportDao())
        exporter = Split2UExporter(
            context,
            TravelRepository(db.travelDao()),
            TripParticipantRepository(db.tripParticipantDao()),
            PersonRepository(db, db.personDao(), db.tripParticipantDao()),
            expenseRepository
        )
        db.travelDao().insert(TravelEntity("trip1", "Lisboa 2026", "Lisboa", startDate = "2026-03-01", endDate = "2026-03-08", createdAt = 1))
        db.tripParticipantDao().insertAll(
            listOf(
                TripParticipantEntity("p1", "trip1", "Daniel", isOwner = true, createdAt = 1),
                TripParticipantEntity("p2", "trip1", "Ana", createdAt = 2)
            )
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun addExpense(id: String, amount: Long, currency: String = "EUR") {
        expenseRepository.save(
            ExpenseEntity(id, "trip1", "Jantar", amount, currency, "2026-03-02", "p1", "Daniel", category = "FOOD"),
            listOf(
                ExpenseShareEntity("$id-a", id, "p1", "Daniel", amount / 2),
                ExpenseShareEntity("$id-b", id, "p2", "Ana", amount - amount / 2)
            )
        )
    }

    // O FileProvider do androidx compara caminhos com '/', então no Robolectric
    // rodando em Windows (separador '\') ele nunca reconhece a pasta — limitação
    // só do ambiente de teste. Em Linux/macOS (e no Android real) o teste roda.
    private fun assumeNotWindows() = assumeFalse(File.separatorChar == '\\')

    @Test
    fun `grava o arquivo em cache split2u e expoe por content uri do FileProvider`() = runBlocking {
        assumeNotWindows()
        addExpense("e1", 5001)
        val outcome = exporter.export("trip1", now = 1_700_000_000_000)
        val file = (outcome as Split2UExportOutcome.Ready).file

        assertEquals("content", file.uri.scheme)
        assertEquals("${context.packageName}.fileprovider", file.uri.authority)
        assertTrue(file.fileName.startsWith("tripcontrol-split2u-lisboa-2026-"))
        assertTrue(file.fileName.endsWith(".json"))

        val onDisk = File(File(context.cacheDir, "split2u"), file.fileName)
        assertTrue(onDisk.exists())
        assertEquals(file.json, onDisk.readText(Charsets.UTF_8))
        assertTrue(file.json.contains("\"currency\": \"EUR\""))
        assertTrue(file.json.contains("\"format\": \"split2u-trip-import\""))
    }

    @Test
    fun `grava em cache split2u e cada exportacao apaga o arquivo anterior`() {
        val first = Split2UExporter.writeToCache(context, "a.json", "{\"x\":1}")
        assertEquals(File(context.cacheDir, "split2u").canonicalPath, first.parentFile!!.canonicalPath)
        assertEquals("{\"x\":1}", first.readText(Charsets.UTF_8))
        val second = Split2UExporter.writeToCache(context, "b.json", "{}")
        assertEquals(listOf(second.name), File(context.cacheDir, "split2u").listFiles()!!.map { it.name })
    }

    @Test
    fun `viagem invalida nao grava arquivo`() = runBlocking {
        addExpense("e1", 1000, currency = "PESO")
        val outcome = exporter.export("trip1")
        assertEquals(Split2UExportOutcome.Invalid(Split2UExportError.CURRENCY_WITHOUT_ISO_CODE), outcome)
        assertEquals(Split2UExportOutcome.TripNotFound, exporter.export("nao-existe"))
    }

    @Test
    fun `intent do Split2U e explicito, com tipo, arquivo e permissao de leitura`() {
        val uri = Uri.parse("content://${context.packageName}.fileprovider/split2u/x.json")
        val intent = Split2UExporter.buildSplit2UIntent(uri)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("application/json", intent.type)
        assertEquals("com.split2u.app", intent.`package`)
        @Suppress("DEPRECATION")
        assertEquals(uri, intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)

        val share = Split2UExporter.buildShareIntent(uri, "Compartilhar")
        assertEquals(Intent.ACTION_CHOOSER, share.action)
        @Suppress("DEPRECATION")
        val inner = share.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(null, inner.`package`)
        assertEquals("application/json", inner.type)
    }
}
