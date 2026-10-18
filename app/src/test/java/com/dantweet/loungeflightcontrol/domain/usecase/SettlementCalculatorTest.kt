package com.dantweet.loungeflightcontrol.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure Kotlin logic, no Android dependency — plain JUnit, same precedent as ExpenseSplitCalculatorTest. */
class SettlementCalculatorTest {

    @Test
    fun `no expenses produces no settlements`() {
        val result = SettlementCalculator.calculate(emptyMap(), emptyMap())
        assertTrue(result.isEmpty())
    }

    @Test
    fun `trip with only the owner never generates a self-settlement`() {
        // Daniel pagou 100 e deve 100 — saldo zero, nenhum acerto.
        val paid = mapOf("daniel" to ("Daniel" to 10_000L))
        val owed = mapOf("daniel" to ("Daniel" to 10_000L))
        val result = SettlementCalculator.calculate(paid, owed)
        assertTrue(result.isEmpty())
    }

    @Test
    fun `two people simple settlement`() {
        // AJUSTE 29: Daniel pagou 200, deve assumir 150 (+50). Igor pagou 100, deve assumir 130 (-30).
        val paid = mapOf("daniel" to ("Daniel Fernandes" to 20_000L), "igor" to ("Igor Loran" to 10_000L))
        val owed = mapOf("daniel" to ("Daniel Fernandes" to 15_000L), "igor" to ("Igor Loran" to 13_000L))
        val result = SettlementCalculator.calculate(paid, owed)
        assertEquals(1, result.size)
        val settlement = result.first()
        assertEquals("igor", settlement.fromParticipantId)
        assertEquals("daniel", settlement.toParticipantId)
        assertEquals(3_000L, settlement.amountMinor)
    }

    @Test
    fun `several people generate several settlements without optimization`() {
        // A +80, B -30, C -50: dois débitos distintos, nunca somados/otimizados em um só.
        val paid = mapOf(
            "a" to ("Ana" to 8_000L),
            "b" to ("Bruno" to 0L),
            "c" to ("Carla" to 0L)
        )
        val owed = mapOf(
            "a" to ("Ana" to 0L),
            "b" to ("Bruno" to 3_000L),
            "c" to ("Carla" to 5_000L)
        )
        val result = SettlementCalculator.calculate(paid, owed)
        assertEquals(2, result.size)
        val toAna = result.filter { it.toParticipantId == "a" }
        assertEquals(2, toAna.size)
        assertEquals(8_000L, toAna.sumOf { it.amountMinor })
    }

    @Test
    fun `settlements are grouped by currency by the caller, never mixed here`() {
        // O calculator já recebe só uma moeda por chamada — aqui simulamos BRL isoladamente.
        val paid = mapOf("daniel" to ("Daniel" to 5_000L))
        val owed = mapOf("igor" to ("Igor" to 5_000L))
        val result = SettlementCalculator.calculate(paid, owed)
        assertEquals(1, result.size)
        assertEquals(5_000L, result.first().amountMinor)
    }

    @Test
    fun `person who only paid and never owed becomes a pure creditor`() {
        val paid = mapOf("daniel" to ("Daniel" to 10_000L))
        val owed = mapOf("daniel" to ("Daniel" to 4_000L), "igor" to ("Igor" to 6_000L))
        val result = SettlementCalculator.calculate(paid, owed)
        assertEquals(1, result.size)
        assertEquals("igor", result.first().fromParticipantId)
        assertEquals("daniel", result.first().toParticipantId)
        assertEquals(6_000L, result.first().amountMinor)
    }
}
