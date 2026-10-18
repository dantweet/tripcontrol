package com.dantweet.loungeflightcontrol.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure Kotlin logic, no Android dependency — plain JUnit, same precedent as
 * SaldoCalculatorTest/BrazilianStatesTest.
 */
class ExpenseSplitCalculatorTest {

    // ── equalSplit ──────────────────────────────────────────────

    @Test
    fun `equal split with exact division`() {
        // R$ 100,00 / 4 pessoas = R$ 25,00 cada, sem sobra.
        val shares = ExpenseSplitCalculator.equalSplit(10_000L, listOf("owner", "a", "b", "c"), "owner")
        assertEquals(4, shares.size)
        shares.values.forEach { assertEquals(2_500L, it) }
        assertEquals(10_000L, shares.values.sum())
    }

    @Test
    fun `equal split with leftover cent goes to owner`() {
        // R$ 100,00 / 3 pessoas: 33,34 / 33,33 / 33,33 — sobra vai para o proprietário.
        val shares = ExpenseSplitCalculator.equalSplit(10_000L, listOf("owner", "igor", "carol"), "owner")
        assertEquals(3_334L, shares.getValue("owner"))
        assertEquals(3_333L, shares.getValue("igor"))
        assertEquals(3_333L, shares.getValue("carol"))
        assertEquals(10_000L, shares.values.sum())
    }

    @Test
    fun `equal split leftover falls back to first participant when owner not selected`() {
        val shares = ExpenseSplitCalculator.equalSplit(10_000L, listOf("igor", "carol", "alef"), "owner")
        assertEquals(3_334L, shares.getValue("igor"))
        assertEquals(3_333L, shares.getValue("carol"))
        assertEquals(3_333L, shares.getValue("alef"))
        assertEquals(10_000L, shares.values.sum())
    }

    @Test
    fun `equal split with single participant assigns the whole amount`() {
        val shares = ExpenseSplitCalculator.equalSplit(10_000L, listOf("owner"), "owner")
        assertEquals(mapOf("owner" to 10_000L), shares)
    }

    @Test
    fun `equal split works the same regardless of currency`() {
        // A regra do centavo extra não depende da moeda — só de amountMinor/n.
        val shares = ExpenseSplitCalculator.equalSplit(100L, listOf("owner", "a", "b"), "owner")
        assertEquals(34L, shares.getValue("owner"))
        assertEquals(33L, shares.getValue("a"))
        assertEquals(33L, shares.getValue("b"))
    }

    // ── custom split validation ─────────────────────────────────

    @Test
    fun `valid custom split sums exactly to the total`() {
        // 100 = 30 + 20 + 25 + 25
        val shares = mapOf("daniel" to 3_000L, "igor" to 2_000L, "carol" to 2_500L, "alef" to 2_500L)
        assertTrue(ExpenseSplitCalculator.isValidCustomSplit(10_000L, shares))
        assertEquals(10_000L, ExpenseSplitCalculator.customSplitTotal(shares))
    }

    @Test
    fun `custom split below total is invalid`() {
        // 95 != 100
        val shares = mapOf("daniel" to 3_000L, "igor" to 2_000L, "carol" to 2_000L, "alef" to 2_500L)
        assertFalse(ExpenseSplitCalculator.isValidCustomSplit(10_000L, shares))
    }

    @Test
    fun `custom split above total is invalid`() {
        // 105 != 100
        val shares = mapOf("daniel" to 3_500L, "igor" to 2_000L, "carol" to 2_500L, "alef" to 2_500L)
        assertFalse(ExpenseSplitCalculator.isValidCustomSplit(10_000L, shares))
    }

    @Test
    fun `custom split with a participant at zero is invalid`() {
        val shares = mapOf("daniel" to 10_000L, "igor" to 0L)
        assertFalse(ExpenseSplitCalculator.isValidCustomSplit(10_000L, shares))
    }

    @Test
    fun `custom split with no participants is invalid`() {
        assertFalse(ExpenseSplitCalculator.isValidCustomSplit(10_000L, emptyMap()))
    }
}
