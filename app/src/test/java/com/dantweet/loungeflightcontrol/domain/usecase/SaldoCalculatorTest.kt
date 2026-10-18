package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TIPO_ILIMITADO
import com.dantweet.loungeflightcontrol.data.local.entity.TIPO_LIMITADO
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import com.dantweet.loungeflightcontrol.domain.model.CardSaldo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * AJUSTE 1: dataVencimento must be valid for its ENTIRE day — renewal only
 * starts the day AFTER, never on the due date itself regardless of time of
 * day. Pure Kotlin/java.time logic with no Android dependency, so this
 * follows the project's existing precedent for pure-logic tests
 * (BrazilianStatesTest) and runs as plain JUnit rather than Robolectric —
 * Robolectric would add nothing here since nothing under test touches the
 * Android framework, and the whole suite (this file included) still runs
 * under the same `testDebugUnitTest` task.
 */
class SaldoCalculatorTest {

    private fun millisAt(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    // dataVencimento is always local midnight of the chosen day, matching
    // CardEditViewModel.parseValidade (SimpleDateFormat("dd/MM/yyyy").parse).
    private fun vencimentoMillis(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun beneficio(venc: Long?, quantidade: Int? = 4, tipo: String = TIPO_LIMITADO) = BeneficioEntity(
        id = "ben1", cardId = "card1", programId = "prog1",
        tipoBeneficio = tipo, quantidadeAcessos = quantidade, dataVencimento = venc
    )

    private fun usoAt(millis: Long, consumo: Int = 1) = UtilizacaoEntity(
        id = "u_$millis", salaVipId = "sala1", beneficioId = "ben1", cardId = "card1",
        programaId = "prog1", dataHora = millis, consumoTotal = consumo
    )

    @Test
    fun `vencimento 31-12 - on 31-12 itself does not renew`() {
        val venc = vencimentoMillis(2026, 12, 31)
        val ben = beneficio(venc)
        val usos = listOf(usoAt(millisAt(2026, 12, 20)), usoAt(millisAt(2026, 12, 25)))
        val now = millisAt(2026, 12, 31, 23, 59)

        assertFalse("must not be considered vencido on the due date itself", SaldoCalculator.isVencido(ben, now))
        assertEquals(2, SaldoCalculator.saldo(ben, usos, now)?.let { 4 - it })
    }

    @Test
    fun `vencimento 31-12 - on 01-01 renews`() {
        val venc = vencimentoMillis(2026, 12, 31)
        val ben = beneficio(venc)
        val usos = listOf(usoAt(millisAt(2026, 12, 20)), usoAt(millisAt(2026, 12, 25)))
        val now = millisAt(2027, 1, 1, 0, 0)

        assertTrue("must be vencido starting the day after", SaldoCalculator.isVencido(ben, now))
        assertEquals(4, SaldoCalculator.saldo(ben, usos, now)) // renewed: old usages no longer count
    }

    @Test
    fun `vencimento 15-08 - on 15-08 itself does not renew`() {
        val venc = vencimentoMillis(2026, 8, 15)
        val ben = beneficio(venc)
        val now = millisAt(2026, 8, 15, 12, 0)

        assertFalse(SaldoCalculator.isVencido(ben, now))
    }

    @Test
    fun `vencimento 15-08 - on 16-08 renews`() {
        val venc = vencimentoMillis(2026, 8, 15)
        val ben = beneficio(venc)
        val now = millisAt(2026, 8, 16, 0, 1)

        assertTrue(SaldoCalculator.isVencido(ben, now))
    }

    @Test
    fun `no time of day on the due date itself triggers early renewal`() {
        val venc = vencimentoMillis(2026, 12, 31)
        val ben = beneficio(venc)
        val usos = listOf(usoAt(millisAt(2026, 12, 20)))

        listOf(
            millisAt(2026, 12, 31, 0, 1),
            millisAt(2026, 12, 31, 12, 0),
            millisAt(2026, 12, 31, 23, 59)
        ).forEach { now ->
            assertFalse("time $now on the due date must not renew early", SaldoCalculator.isVencido(ben, now))
            assertEquals("consumption from before venc must still count on the due date itself", 3, SaldoCalculator.saldo(ben, usos, now))
        }
    }

    @Test
    fun `unlimited benefit continues to work as before across the renewal boundary`() {
        val venc = vencimentoMillis(2026, 12, 31)
        val ben = beneficio(venc, quantidade = null, tipo = TIPO_ILIMITADO)

        assertTrue(SaldoCalculator.isIlimitado(ben))
        assertEquals(null, SaldoCalculator.saldo(ben, emptyList(), millisAt(2026, 12, 31, 23, 59)))
        assertTrue("unlimited still available on the due date", SaldoCalculator.isDisponivel(ben, emptyList(), millisAt(2026, 12, 31, 23, 59)))
        assertFalse("unlimited becomes unavailable only the day after", SaldoCalculator.isDisponivel(ben, emptyList(), millisAt(2027, 1, 1, 0, 0)))
    }

    @Test
    fun `configured quantidadeAcessos is never altered by the renewal boundary fix`() {
        val venc = vencimentoMillis(2026, 12, 31)
        val ben = beneficio(venc, quantidade = 7)
        assertEquals(7, ben.quantidadeAcessos)
        // Saldo before and after the boundary is derived, never mutates the entity.
        SaldoCalculator.saldo(ben, emptyList(), millisAt(2026, 12, 31, 23, 59))
        SaldoCalculator.saldo(ben, emptyList(), millisAt(2027, 1, 1, 0, 0))
        assertEquals(7, ben.quantidadeAcessos)
    }

    @Test
    fun `a benefit without a validade never renews, consumption always counts fully`() {
        val ben = beneficio(venc = null, quantidade = 4)
        val usos = listOf(usoAt(millisAt(2020, 1, 1)), usoAt(millisAt(2026, 6, 6)))
        assertEquals(2, SaldoCalculator.saldo(ben, usos, millisAt(2030, 1, 1)))
    }

    @Test
    fun `cardSaldo aggregates finite benefits without renewing early on the due date`() {
        val ben1 = beneficio(vencimentoMillis(2026, 12, 31), quantidade = 4).copy(id = "b1")
        val usos = listOf(usoAt(millisAt(2026, 12, 20)).copy(beneficioId = "b1"))
        val now = millisAt(2026, 12, 31, 23, 59)

        val result = SaldoCalculator.cardSaldo(listOf(ben1), usos, now)
        assertTrue(result is CardSaldo.Finite)
        assertEquals(4, (result as CardSaldo.Finite).total)
        assertEquals(1, result.used)
    }
}
