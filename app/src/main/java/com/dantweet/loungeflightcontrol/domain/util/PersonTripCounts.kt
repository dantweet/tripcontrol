package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import java.time.LocalDate

/** Mesmo critério de "viagem concluída" do Perfil do Viajante: termina antes de hoje (ISO yyyy-MM-dd). */
fun TravelEntity.isCompletedTrip(today: String = LocalDate.now().toString()): Boolean = endDate < today

/**
 * Única fonte da contagem de viagens por pessoa (tela Pessoas e estatísticas de companheiros do Perfil do
 * Viajante usam o mesmo conjunto: todas as viagens existentes às quais a pessoa está vinculada, concluídas,
 * em andamento ou futuras). Identifica a pessoa SEMPRE pelo id global (`personId`), conta cada viagem uma
 * vez por pessoa e ignora vínculos legados sem pessoa global.
 */
fun personTripCounts(
    travels: List<TravelEntity>,
    participants: List<TripParticipantEntity>
): Map<String, Int> {
    val existingTripIds = travels.map { it.id }.toSet()
    return participants
        .filter { it.personId != null && it.tripId in existingTripIds }
        .map { it.tripId to it.personId.orEmpty() }
        .distinct()
        .groupBy({ it.second }, { it.first })
        .mapValues { (_, trips) -> trips.size }
}
