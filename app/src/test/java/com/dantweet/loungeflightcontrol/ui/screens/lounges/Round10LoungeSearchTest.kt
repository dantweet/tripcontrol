package com.dantweet.loungeflightcontrol.ui.screens.lounges

import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** AJUSTE (Rodada 10, item 2): busca de salas sem depender de acento, também por estado e país. */
class Round10LoungeSearchTest {

    private val belem = SalaVipEntity(id = "s1", nome = "Sala VIP Amazônia", codigoIATA = "BEL", cidade = "Belém", estado = "Pará", pais = "Brasil")
    private val lisboa = SalaVipEntity(id = "s2", nome = "ANA Lounge", codigoIATA = "LIS", cidade = "Lisboa", pais = "Portugal")

    private fun SalaVipEntity.finds(query: String) = matchesSearch(query.normalizeForSearch())

    @Test
    fun `cidade com ou sem acento e maiusculas`() {
        for (q in listOf("belem", "Belém", "BELEM", "BELÉM", "  belem  ", "bel")) assertTrue(q, belem.finds(q))
        assertFalse(lisboa.finds("belem"))
    }

    @Test
    fun `nome da sala e codigo IATA sem acento`() {
        assertTrue(belem.finds("amazonia"))
        assertTrue(belem.finds("bel"))
        assertTrue(lisboa.finds("lis"))
    }

    @Test
    fun `estado e pais tambem entram na busca`() {
        assertTrue(belem.finds("para"))
        assertTrue(belem.finds("Pará"))
        assertTrue(lisboa.finds("portugal"))
        assertTrue(belem.finds("brasil"))
        assertFalse(belem.finds("portugal"))
    }
}
