package com.dantweet.loungeflightcontrol.domain.retrospective

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/**
 * AJUSTE (Retrospectiva do ano): regras de data/agendamento/ano de referência
 * (cenários 1, 4, 5, 6, 7, 8, 9 e 16 do pedido). Nada fixo: os mesmos testes
 * valem para qualquer ano (ver `repete em qualquer ano`).
 */
class RetrospectiveScheduleTest {

    private fun t(s: String) = LocalDateTime.parse(s)

    @Test fun `1 - liberacao em 1 de janeiro as 15h, horario local`() {
        val plan = RetrospectiveSchedule.plan(t("2026-12-13T10:00"), scheduledYear = null, notifiedYear = null)
        assertEquals(2026, plan.nextYear)
        assertEquals(t("2027-01-01T15:00"), plan.nextAt)
        assertNull(plan.catchUpYear)
    }

    @Test fun `2 - alarme so notifica a partir das 15h e uma vez por ano`() {
        assertFalse(RetrospectiveSchedule.shouldNotifyOnFire(2026, t("2027-01-01T14:59"), null))
        assertTrue(RetrospectiveSchedule.shouldNotifyOnFire(2026, t("2027-01-01T15:00"), null))
        assertTrue(RetrospectiveSchedule.shouldNotifyOnFire(2026, t("2027-01-01T15:00"), 2025))
        assertFalse(RetrospectiveSchedule.shouldNotifyOnFire(2026, t("2027-01-01T15:01"), 2026))
        // Alarme muito atrasado (fora de janeiro) não avisa mais.
        assertFalse(RetrospectiveSchedule.shouldNotifyOnFire(2026, t("2027-02-01T00:00"), null))
    }

    @Test fun `4 e 5 - card da Home de 1 de janeiro 15h ate 31 de janeiro 23h59`() {
        assertNull(RetrospectiveSchedule.homeCardYear(t("2027-01-01T14:59:59")))
        assertEquals(2026, RetrospectiveSchedule.homeCardYear(t("2027-01-01T15:00")))
        assertEquals(2026, RetrospectiveSchedule.homeCardYear(t("2027-01-15T08:00")))
        assertEquals(2026, RetrospectiveSchedule.homeCardYear(t("2027-01-31T23:59:59")))
        assertNull(RetrospectiveSchedule.homeCardYear(t("2027-02-01T00:00")))
        assertNull(RetrospectiveSchedule.homeCardYear(t("2027-07-10T12:00")))
        assertNull(RetrospectiveSchedule.homeCardYear(t("2026-12-31T23:59")))
    }

    @Test fun `4 e 5 - proxima virada do card sem polling`() {
        assertEquals(t("2027-01-01T15:00"), RetrospectiveSchedule.nextHomeCardBoundary(t("2026-12-13T10:00")))
        assertEquals(t("2027-02-01T00:00"), RetrospectiveSchedule.nextHomeCardBoundary(t("2027-01-01T15:00")))
        assertEquals(t("2028-01-01T15:00"), RetrospectiveSchedule.nextHomeCardBoundary(t("2027-02-01T00:00")))
    }

    @Test fun `6 - ano de referencia e sempre o ano que terminou`() {
        assertEquals(2025, RetrospectivePolicy.latestReleasedYear(t("2027-01-01T14:59")))
        assertEquals(2026, RetrospectivePolicy.latestReleasedYear(t("2027-01-01T15:00")))
        assertEquals(2026, RetrospectivePolicy.latestReleasedYear(t("2027-12-31T23:59")))
        assertEquals(2027, RetrospectivePolicy.latestReleasedYear(t("2028-01-01T15:00")))
    }

    @Test fun `7 e 8 - reinicio ou atualizacao no dia 1 depois das 15h entrega o aviso perdido`() {
        // Alarme de 2026 estava agendado, o aparelho estava desligado às 15h e voltou às 18h.
        val plan = RetrospectiveSchedule.plan(t("2027-01-01T18:00"), scheduledYear = 2026, notifiedYear = 2025)
        assertEquals(2026, plan.catchUpYear)
        assertEquals(2027, plan.nextYear)
        assertEquals(t("2028-01-01T15:00"), plan.nextAt)
    }

    @Test fun `7 e 8 - reinicio antes das 15h so reagenda`() {
        val plan = RetrospectiveSchedule.plan(t("2027-01-01T09:00"), scheduledYear = 2026, notifiedYear = 2025)
        assertNull(plan.catchUpYear)
        assertEquals(2026, plan.nextYear)
        assertEquals(t("2027-01-01T15:00"), plan.nextAt)
    }

    @Test fun `7 - aviso perdido nao sai em outro dia`() {
        assertNull(RetrospectiveSchedule.plan(t("2027-01-02T09:00"), scheduledYear = 2026, notifiedYear = 2025).catchUpYear)
    }

    @Test fun `9 - sem duplicata quando o ano ja foi avisado`() {
        assertNull(RetrospectiveSchedule.plan(t("2027-01-01T18:00"), scheduledYear = 2026, notifiedYear = 2026).catchUpYear)
        // Depois do aviso, o agendamento já aponta para o ano seguinte.
        assertNull(RetrospectiveSchedule.plan(t("2027-01-01T18:00"), scheduledYear = 2027, notifiedYear = 2026).catchUpYear)
    }

    @Test fun `16 - instalado depois das 15h do dia 1 nao recebe notificacao retroativa`() {
        val plan = RetrospectiveSchedule.plan(t("2027-01-01T16:00"), scheduledYear = null, notifiedYear = null)
        assertNull(plan.catchUpYear)
        assertEquals(2027, plan.nextYear)
        // ...mas o card da Home já mostra a retrospectiva de 2026.
        assertEquals(2026, RetrospectiveSchedule.homeCardYear(t("2027-01-01T16:00")))
    }

    @Test fun `repete em qualquer ano`() {
        for (year in listOf(2026, 2030, 2045)) {
            val plan = RetrospectiveSchedule.plan(t("${year}-06-01T12:00"), null, null)
            assertEquals(year, plan.nextYear)
            assertEquals(t("${year + 1}-01-01T15:00"), plan.nextAt)
            assertEquals(year, RetrospectiveSchedule.homeCardYear(t("${year + 1}-01-20T12:00")))
        }
    }
}
