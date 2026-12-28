package com.dantweet.loungeflightcontrol.data.flight

import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** AJUSTE (Rodada 11, item 2): consulta do portão com espera e nova tentativa após 429. */
class Round11GateLookupTest {

    private val date = LocalDate.of(2026, 12, 27)

    /** Responde 429 nas [failures] primeiras chamadas e registra o horário virtual de cada uma. */
    private class Provider(private val failures: Int, private val clock: () -> Long) : FlightLookupProvider {
        val callTimes = mutableListOf<Long>()
        override suspend fun lookup(airlineCode: String, flightNumber: String, date: LocalDate, withGate: Boolean, origin: String?): FlightLookupResult {
            assertTrue(withGate)
            callTimes += clock()
            if (callTimes.size <= failures) throw FlightApiRateLimitException()
            return FlightLookupResult("VIX", "GRU", "19:40", "BR", "BR", gate = "8")
        }
    }

    @Test
    fun `no cadastro espera 1,5 s antes de pedir o portao`() = runTest {
        val p = Provider(failures = 0) { currentTime }
        val result = p.lookupWithGate("LA", "3335", date, initialDelayMs = GATE_RETRY_DELAY_MS)
        assertEquals("8", result?.gate)
        assertEquals(listOf(1_500L), p.callTimes)
    }

    @Test
    fun `429 ganha uma nova tentativa depois de 1,5 s`() = runTest {
        val p = Provider(failures = 1) { currentTime }
        val result = p.lookupWithGate("LA", "3335", date)
        assertEquals("8", result?.gate)
        assertEquals(listOf(0L, 1_500L), p.callTimes)
    }

    @Test(expected = FlightApiRateLimitException::class)
    fun `dois 429 seguidos desistem e repassam o erro`() = runTest {
        val p = Provider(failures = 2) { currentTime }
        try {
            p.lookupWithGate("LA", "3335", date)
        } finally {
            assertEquals(2, p.callTimes.size)
        }
    }
}
