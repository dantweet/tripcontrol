package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import java.time.LocalDate

/** Mesmo critério de "viagem concluída" do Perfil do Viajante: termina antes de hoje (ISO yyyy-MM-dd). */
fun TravelEntity.isCompletedTrip(today: String = LocalDate.now().toString()): Boolean = endDate < today

/**
 * [linkedTrips]: viagens (existentes) às quais a pessoa está vinculada, concluídas ou não —
 * base da regra "só exclui quem nunca participou". [completedTrips]: as que já terminaram — a
 * mesma contagem usada nas estatísticas de companheiros do Perfil do Viajante.
 */
data class PersonTripCounts(val linkedTrips: Int, val completedTrips: Int)

/**
 * Única fonte da contagem de viagens por pessoa, compartilhada pela tela Pessoas e (pelo mesmo
 * critério de conclusão) pelo Perfil do Viajante. Identifica a pessoa SEMPRE pelo id global
 * (`personId`), conta cada viagem uma vez por pessoa e ignora vínculos legados sem pessoa global.
 */
fun personTripCounts(
    travels: List<TravelEntity>,
    participants: List<TripParticipantEntity>,
    today: String = LocalDate.now().toString()
): Map<String, PersonTripCounts> {
    val existingTripIds = travels.map { it.id }.toSet()
    val completedTripIds = travels.filter { it.isCompletedTrip(today) }.map { it.id }.toSet()
    return participants
        .filter { it.personId != null && it.tripId in existingTripIds }
        .map { it.tripId to it.personId.orEmpty() }
        .distinct()
        .groupBy({ it.second }, { it.first })
        .mapValues { (_, trips) -> PersonTripCounts(trips.size, trips.count { it in completedTripIds }) }
}
