package com.dantweet.loungeflightcontrol.notifications

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** AJUSTE (Rodada 10, item 3): portão no "Buscar voo" só quando a consulta de "ir para o aeroporto" já passou. */
class Round10CadastroGateWindowTest {

    private val now = 1_800_000_000_000L
    private val hour = 3_600_000L
    private fun window(departure: Long, international: Boolean) =
        FlightNotificationManager.isWithinCadastroGateWindow(departure, international, now)

    @Test
    fun `nacional - menos de 3 h pede portao, mais de 3 h nao`() {
        assertTrue(window(now + 2 * hour, international = false))
        assertTrue("exatamente 3 h", window(now + 3 * hour, international = false))
        assertFalse(window(now + 3 * hour + 60_000L, international = false))
        assertFalse(window(now + 5 * hour, international = false))
    }

    @Test
    fun `internacional - limite de 4 h`() {
        assertTrue(window(now + 3 * hour + 30 * 60_000L, international = true))
        assertFalse(window(now + 4 * hour + 60_000L, international = true))
    }

    @Test
    fun `voo ja decolado nao pede portao`() {
        assertFalse(window(now, international = false))
        assertFalse(window(now - hour, international = false))
    }
}
