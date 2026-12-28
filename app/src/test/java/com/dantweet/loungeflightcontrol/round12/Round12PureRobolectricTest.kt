package com.dantweet.loungeflightcontrol.round12

import com.dantweet.loungeflightcontrol.data.backup.BackupFileIo
import com.dantweet.loungeflightcontrol.data.backup.BackupFileIo.BackupTooLargeException
import com.dantweet.loungeflightcontrol.data.cloud.DriveBackupFile
import com.dantweet.loungeflightcontrol.data.cloud.DriveBackupService
import com.dantweet.loungeflightcontrol.data.flight.FlightLookupResult
import com.dantweet.loungeflightcontrol.data.flight.sanitized
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.domain.util.MoneyInput
import com.dantweet.loungeflightcontrol.ui.components.CheckinLink
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.flightExpenseGroups
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream

/** Rodada 12: regras puras corrigidas a partir da auditoria externa. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class Round12PureRobolectricTest {

    // ── B09: valor com ponto decimal, estouro e limite de 12 dígitos ──
    @Test
    fun `dot decimal is read as cents, thousands dot is still dropped`() {
        assertEquals("12,34", MoneyInput.sanitize("12.34"))
        assertEquals(1234L, MoneyInput.parseToMinor(MoneyInput.sanitize("12.34")))
        assertEquals("12,5", MoneyInput.sanitize("12.5"))
        assertEquals("1234", MoneyInput.sanitize("1.234"))
    }

    @Test
    fun `amount with more than 12 whole digits is invalid and sanitize caps it`() {
        assertNull(MoneyInput.parseToMinor("1234567890123"))
        assertEquals(99_999_999_999_999L, MoneyInput.parseToMinor("999999999999,99"))
        assertEquals("123456789012", MoneyInput.sanitize("1234567890123"))
    }

    // ── B11: uma despesa por moeda ──
    private fun flight(id: String, amount: Long?, currency: String?) = FlightEntity(
        id = id, airlineIata = "LA", flightNumber = "LA1", date = "2026-09-01", originIata = "GRU",
        destinationIata = "MIA", departureTimeLocal = "10:00", isInternational = true, flightType = "IDA",
        createdAt = 0L, cashAmountMinor = amount, cashCurrency = currency
    )

    @Test
    fun `flights are grouped by currency in first-seen order and unpaid join the first group`() {
        val groups = flightExpenseGroups(
            listOf(flight("a", 100, "USD"), flight("b", null, null), flight("c", 200, "BRL"), flight("d", 300, "USD"))
        )
        assertEquals(listOf(listOf("a", "d", "b"), listOf("c")), groups.map { g -> g.map { it.id } })
        assertTrue(flightExpenseGroups(listOf(flight("x", null, null))).isEmpty())
    }

    // ── B04: retenção do Drive ──
    @Test
    fun `prune keeps locked and the 10 newest by Drive creation time`() {
        val files = (1..12).map { i ->
            DriveBackupFile(
                id = "f$i", name = "tripcontrol-backup-2026-01-%02d-1200.json".format(i),
                createdAtMillis = i * 1000L, locked = i == 1
            )
        } + DriveBackupFile(id = "other", name = "notes.json", createdAtMillis = 0L)
        val pruned = DriveBackupService.pruneCandidates(files).map { it.id }
        assertEquals(listOf("f2"), pruned)
    }

    // ── Resposta da API de voo validada ──
    @Test
    fun `lookup result without times or airports is discarded and bad extras are dropped`() {
        val ok = FlightLookupResult("GRU", "MIA", "10:00", "BR", "US", departureUtcOffsetMinutes = 5000, arrivalTimeLocal = "99:99")
        val clean = ok.sanitized()!!
        assertNull(clean.departureUtcOffsetMinutes)
        assertNull(clean.arrivalTimeLocal)
        assertNull(ok.copy(departureTimeLocal = "").sanitized())
        assertNull(ok.copy(originIata = " ").sanitized())
    }

    // ── Backup grande demais ──
    @Test
    fun `backup larger than the limit is refused`() {
        val bytes = ByteArray(2048) { 'a'.code.toByte() }
        assertEquals(2048, BackupFileIo.readLimited(ByteArrayInputStream(bytes), maxBytes = 4096).length)
        try {
            BackupFileIo.readLimited(ByteArrayInputStream(bytes), maxBytes = 1024)
            fail("expected BackupTooLargeException")
        } catch (e: BackupTooLargeException) {
            // esperado
        }
    }

    // ── S07: link de check-in ──
    @Test
    fun `check-in opens only https and catalog airlines use the catalog link`() {
        assertTrue(CheckinLink.isSafe("https://example.com/checkin"))
        assertFalse(CheckinLink.isSafe("http://example.com"))
        assertFalse(CheckinLink.isSafe("javascript:alert(1)"))
        assertFalse(CheckinLink.isSafe("intent://x#Intent;end"))
        val tampered = AirlineEntity(iata = "LA", name = "LATAM", checkinNacionalHours = 48, checkinInternacionalHours = 48, checkinUrl = "https://evil.example")
        assertEquals("https://www.latamairlines.com/br/pt/check-in", CheckinLink.resolve(tampered))
        val custom = AirlineEntity(iata = "ZZ", name = "Custom", checkinNacionalHours = 24, checkinInternacionalHours = 24, isCustom = true, checkinUrl = "http://x.example")
        assertNull(CheckinLink.resolve(custom))
    }
}
