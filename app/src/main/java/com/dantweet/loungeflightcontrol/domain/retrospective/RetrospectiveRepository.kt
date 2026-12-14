package com.dantweet.loungeflightcontrol.domain.retrospective

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Ponte entre o banco (Room) e a calculadora. Implemente [RetroInputSource] mapeando as suas entidades
 * (Travel, Flight, Lounge visit, Traveler) para os registros da retrospectiva. Veja docs/IMPLEMENTACAO.md.
 */
interface RetroInputSource {
    /** Histórico COMPLETO (todos os anos): o "país inédito" compara com anos anteriores. */
    suspend fun load(): RetroInput
}

class RetrospectiveRepository(private val source: RetroInputSource) {

    /** Retrospectiva de um ano qualquer; null se não houve viagem concluída nele. */
    suspend fun forYear(year: Int, today: LocalDate = LocalDate.now()): RetrospectiveYear? =
        RetrospectiveCalculator.calculate(source.load(), year, today)

    /** A mais recente já liberada (1º/jan, 15h), se tiver dados. É a que a notificação e a Home abrem. */
    suspend fun latest(now: LocalDateTime = LocalDateTime.now()): RetrospectiveYear? =
        RetrospectivePolicy.latestReleasedYear(now)?.let { forYear(it, now.toLocalDate()) }

    /** Anos com retrospectiva disponível, do mais recente ao mais antigo ("Retrospectivas anteriores"). */
    suspend fun availableYears(now: LocalDateTime = LocalDateTime.now()): List<Int> =
        RetrospectiveCalculator.availableYears(source.load(), now)
}
