package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelFlightCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.LocalDate

/**
 * AJUSTE (filtro "Próxima viagem" nas Salas VIP): single source of truth for
 * "which travel is the user's next trip" and "which airports its flights
 * touch" — used by both the Home "próxima viagem" card/lounges row
 * ([com.dantweet.loungeflightcontrol.ui.screens.home.HomeViewModel]) and the
 * Salas VIP "Próxima viagem" filter
 * ([com.dantweet.loungeflightcontrol.ui.screens.lounges.LoungesViewModel]),
 * so both always agree on exactly the same trip and airports. Never
 * duplicate this selection elsewhere.
 */
object NextTripResolver {

    /** [isOngoing] — today strictly after [startDate], up to (inclusive) the
     *  travel's end date; false means the trip starts today or later. */
    data class Result(val travel: TravelEntity, val startDate: LocalDate, val isOngoing: Boolean)

    /** A currently-ongoing trip takes priority over any future trip;
     *  otherwise the nearest trip starting today or later. Null when there
     *  is no such trip. */
    fun resolve(travels: List<TravelEntity>, today: LocalDate = LocalDate.now()): Result? {
        val parsed = travels.mapNotNull { travel ->
            val start = runCatching { LocalDate.parse(travel.startDate) }.getOrNull() ?: return@mapNotNull null
            val end = runCatching { LocalDate.parse(travel.endDate) }.getOrNull() ?: return@mapNotNull null
            Triple(travel, start, end)
        }
        val ongoing = parsed
            .filter { (_, start, end) -> start.isBefore(today) && !today.isAfter(end) }
            .minByOrNull { (_, start, _) -> start }
        if (ongoing != null) {
            val (travel, start, _) = ongoing
            return Result(travel, start, isOngoing = true)
        }
        return parsed
            .filter { (_, start, _) -> !start.isBefore(today) }
            .minByOrNull { (_, start, _) -> start }
            ?.let { (travel, start, _) -> Result(travel, start, isOngoing = false) }
    }

    /** Every origin/connection/destination airport (IATA) across the flights linked to [travelId]. */
    fun airportIatas(travelId: String, crossRefs: List<TravelFlightCrossRef>, flights: List<FlightEntity>): Set<String> =
        crossRefs.filter { it.travelId == travelId }
            .mapNotNull { ref -> flights.firstOrNull { it.id == ref.flightId } }
            .flatMap { listOf(it.originIata, it.destinationIata) }
            .toSet()

    /**
     * AJUSTE (Salas para sua próxima viagem: Nacional/Internacional) — every
     * (airport IATA, categoria) pair touched by the flights linked to
     * [travelId], where categoria is [SalaVipEntity.NACIONAL] or
     * [SalaVipEntity.INTERNACIONAL] per [FlightEntity.isInternational]. If the
     * same airport is touched by both a national and an international flight
     * of the trip, both pairs are present, so lounges of either category at
     * that airport match.
     */
    fun airportCategoryPairs(travelId: String, crossRefs: List<TravelFlightCrossRef>, flights: List<FlightEntity>): Set<Pair<String, String>> =
        crossRefs.filter { it.travelId == travelId }
            .mapNotNull { ref -> flights.firstOrNull { it.id == ref.flightId } }
            .flatMap { flight ->
                val categoria = if (flight.isInternational) SalaVipEntity.INTERNACIONAL else SalaVipEntity.NACIONAL
                listOf(flight.originIata to categoria, flight.destinationIata to categoria)
            }
            .toSet()

    /**
     * AJUSTE (Salas VIP para o próximo voo): the soonest currently-active
     * flight — same notion of "próximo voo" already shown on Home's
     * "Próximo Voo" card ([com.dantweet.loungeflightcontrol.ui.screens.home.HomeViewModel]) —
     * independent of whether it's linked to any travel. [flights] is
     * expected in the DAO's natural order (date/time ascending,
     * [com.dantweet.loungeflightcontrol.data.local.dao.FlightDao.getAll]), so the
     * first [FlightEntity.isActive] match is the next one.
     */
    fun nextFlight(flights: List<FlightEntity>): FlightEntity? = flights.firstOrNull { it.isActive() }

    /**
     * (airport IATA, categoria) pair of a single flight — used by the "Salas
     * VIP para o próximo voo" section/filter, which must work whether or not
     * [flight] is linked to any travel.
     *
     * AJUSTE (Rodada 05 — só o aeroporto de partida): only the flight's
     * **origin** counts — the lounges shown are the ones the traveller can
     * use before boarding this flight, not the ones at its destination.
     */
    fun airportCategoryPairsForFlight(flight: FlightEntity): Set<Pair<String, String>> {
        val categoria = if (flight.isInternational) SalaVipEntity.INTERNACIONAL else SalaVipEntity.NACIONAL
        return setOf(flight.originIata to categoria)
    }

    /** Re-emits every 30s so "próximo voo" is re-evaluated as time passes — a flight
     *  that just departed must stop being "next" on its own, not only after a Room change.
     *  Shared by Home ("Próximo Voo" card + lounges row) and the Lounges tab filter. */
    val nextFlightTicker: Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(30_000L)
        }
    }
}
