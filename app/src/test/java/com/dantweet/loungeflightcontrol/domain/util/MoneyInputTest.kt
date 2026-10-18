package com.dantweet.loungeflightcontrol.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * AJUSTE 2 (bug do botão Salvar ao vincular despesa) — causa raiz e correção:
 * [MoneyFormatter.formatAmount] é só para EXIBIÇÃO e insere separador de
 * milhar ("1.234,56"), que [MoneyInput.parseToMinor] não reconhece (trata "."
 * como caractere inválido) e devolve null. [MoneyInput.fromMinor] é o inverso
 * correto para preencher um campo EDITÁVEL — sem separador de milhar — e por
 * isso sempre reconstrói exatamente o valor original via parseToMinor.
 */
class MoneyInputTest {

    @Test
    fun `fromMinor round-trips through parseToMinor for amounts under R$ 1000`() {
        val raw = MoneyInput.fromMinor(5_000L) // R$ 50,00
        assertEquals("50,00", raw)
        assertEquals(5_000L, MoneyInput.parseToMinor(raw))
    }

    @Test
    fun `fromMinor round-trips through parseToMinor for amounts at and over R$ 1000 (the reported bug)`() {
        val values = listOf(100_000L, 123_456L, 150_000L, 1_000_000L, 9_999_999L)
        values.forEach { minor ->
            val raw = MoneyInput.fromMinor(minor)
            assertEquals("MoneyInput.fromMinor($minor) = \"$raw\" deveria voltar a $minor via parseToMinor", minor, MoneyInput.parseToMinor(raw))
        }
    }

    @Test
    fun `the old display formatter is NOT safe to round-trip for amounts over R$ 1000 (documents the bug that was fixed)`() {
        // Mantido só como documentação viva do defeito: MoneyFormatter.formatAmount
        // é para exibição, nunca para preencher um campo editável.
        val display = MoneyFormatter.formatAmount(123_456L)
        assertEquals("1.234,56", display)
        // O "." de milhar faz parseToMinor rejeitar o texto — exatamente a causa do botão Salvar inativo.
        assertEquals(null, MoneyInput.parseToMinor(display))
    }

    @Test
    fun `fromMinor handles zero and negative amounts`() {
        assertEquals("0,00", MoneyInput.fromMinor(0L))
        assertEquals(0L, MoneyInput.parseToMinor(MoneyInput.fromMinor(0L)))
        assertEquals("-10,50", MoneyInput.fromMinor(-1050L))
    }

    @Test
    fun `sanitize drops thousand-separator dots from manually typed input, unaffected by this fix`() {
        assertEquals("1234,56", MoneyInput.sanitize("1.234,56"))
        assertNotNull(MoneyInput.parseToMinor(MoneyInput.sanitize("1.234,56")))
    }
}
