package com.dantweet.loungeflightcontrol.domain.retrospective

import java.time.LocalDateTime

/**
 * AJUSTE (Retrospectiva do ano): decisões puras do agendamento anual (sem Android),
 * em cima de [RetrospectivePolicy] (1º de janeiro de `ano + 1`, 15h, hora local).
 *
 * - O alarme é sempre o do próximo lançamento ([RetrospectivePolicy.nextRelease]); quem
 *   instala depois das 15h do dia 1º só é avisado no ano seguinte (sem notificação
 *   retroativa) — a retrospectiva recém-liberada continua no card da Home.
 * - Reinício do aparelho/atualização do app apagam alarmes. Se o alarme daquele ano
 *   JÁ estava agendado ([scheduledYear]) e o aparelho perdeu as 15h, o aviso sai na
 *   reconciliação — mas só no próprio dia 1º, para nunca chegar fora de hora.
 * - Cada ano é notificado uma única vez ([notifiedYear]).
 */
object RetrospectiveSchedule {

    data class Plan(val catchUpYear: Int?, val nextYear: Int, val nextAt: LocalDateTime)

    fun plan(now: LocalDateTime, scheduledYear: Int?, notifiedYear: Int?): Plan {
        val (nextYear, nextAt) = RetrospectivePolicy.nextRelease(now)
        val latest = RetrospectivePolicy.latestReleasedYear(now)
        val catchUp = latest?.takeIf {
            scheduledYear == it &&
                !alreadyNotified(it, notifiedYear) &&
                now.toLocalDate() == RetrospectivePolicy.releaseAt(it).toLocalDate()
        }
        return Plan(catchUp, nextYear, nextAt)
    }

    /** Alarme do ano [year] disparou: notifica se já é a hora e o ano ainda não foi avisado. */
    fun shouldNotifyOnFire(year: Int, now: LocalDateTime, notifiedYear: Int?): Boolean =
        !now.isBefore(RetrospectivePolicy.releaseAt(year)) &&
            now.isBefore(RetrospectivePolicy.highlightEndExclusive(year)) &&
            !alreadyNotified(year, notifiedYear)

    private fun alreadyNotified(year: Int, notifiedYear: Int?) = notifiedYear != null && notifiedYear >= year

    /** Ano cujo card "Retrospectiva {ano}" a Home mostra em [now] (1º/jan 15h → 31/jan 23h59), ou null. */
    fun homeCardYear(now: LocalDateTime): Int? =
        RetrospectivePolicy.latestReleasedYear(now)?.takeIf { RetrospectivePolicy.isHighlighted(it, now) }

    /** Próximo instante em que o card da Home pode aparecer ou sumir (para reavaliar sem polling). */
    fun nextHomeCardBoundary(now: LocalDateTime): LocalDateTime =
        homeCardYear(now)?.let { RetrospectivePolicy.highlightEndExclusive(it) }
            ?: RetrospectivePolicy.nextRelease(now).second
}
