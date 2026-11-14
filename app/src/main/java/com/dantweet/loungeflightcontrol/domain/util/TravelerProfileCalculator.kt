package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelCarRentalEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelFlightCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TravelLodgingEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelOtherTransportEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.domain.model.CompanionRank
import com.dantweet.loungeflightcontrol.domain.model.ProfileStatLine
import com.dantweet.loungeflightcontrol.domain.model.StatArg
import com.dantweet.loungeflightcontrol.domain.model.TravelerCompanionStats
import com.dantweet.loungeflightcontrol.domain.model.TravelerProfileCategory
import com.dantweet.loungeflightcontrol.domain.model.TravelerProfileSummary
import com.dantweet.loungeflightcontrol.domain.model.TravelerProfileUiState
import com.dantweet.loungeflightcontrol.domain.model.toTravelCategories
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightWithAirline
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure (no Android Context) aggregation over already-persisted data — no new
 * tables, no heuristic invented beyond simple grouping/normalization already
 * used elsewhere in the app (`normalizeForSearch`). Every "most common"/"top"
 * style statistic requires at least 2 comparable items and a single winner
 * (a tie is treated as unreliable and omitted, never guessed).
 */
private const val MIN_FOR_COMPARISON = 2

private fun <T> List<T>.singleMostCommonOrNull(minCount: Int = 1): Pair<T, Int>? {
    if (isEmpty()) return null
    val counts = groupingBy { it }.eachCount()
    val maxCount = counts.values.max()
    if (maxCount < minCount) return null
    val topKeys = counts.filterValues { it == maxCount }.keys
    if (topKeys.size != 1) return null
    return topKeys.first() to maxCount
}

private fun daysBetween(start: String, end: String): Int? = runCatching {
    ChronoUnit.DAYS.between(LocalDate.parse(start), LocalDate.parse(end)).toInt()
}.getOrNull()

private fun num(value: Int) = StatArg.Number(value)
private fun text(value: String) = StatArg.Text(value)
private fun res(resId: Int) = StatArg.Res(resId)
private fun plural(pluralsResId: Int, quantity: Int) = StatArg.Plural(pluralsResId, quantity)

private fun lodgingTypeLabel(type: String): Int = when (type) {
    "HOTEL" -> R.string.travel_lodging_type_hotel
    "AIRBNB" -> R.string.travel_lodging_type_airbnb
    "BOOKING" -> R.string.travel_lodging_type_booking
    "POUSADA" -> R.string.travel_lodging_type_pousada
    "HOSTEL" -> R.string.travel_lodging_type_hostel
    "MOTEL" -> R.string.travel_lodging_type_motel
    "CASA_OUTROS" -> R.string.travel_lodging_type_casa_outros
    else -> R.string.travel_lodging_type_other
}

private fun transportTypeLabel(type: String): Int = when (type) {
    "BUS" -> R.string.travel_transport_type_bus
    "TRAIN" -> R.string.travel_transport_type_train
    "BOAT" -> R.string.travel_transport_type_boat
    "HELICOPTER" -> R.string.travel_transport_type_helicopter
    "WALK" -> R.string.travel_transport_type_walk
    "HORSE" -> R.string.travel_transport_type_horse
    else -> R.string.travel_transport_type_other
}

private fun flightTypeLabel(type: String): Int = when (type) {
    "IDA" -> R.string.flight_type_outbound
    "VOLTA" -> R.string.flight_type_return
    else -> R.string.flight_type_connection
}

private data class Place(val travelId: String, val cityNormalized: String, val cityDisplay: String, val countryNormalized: String, val countryDisplay: String)

fun buildTravelerProfile(
    travels: List<TravelEntity>,
    destinations: List<TravelDestinationEntity>,
    flights: List<FlightWithAirline>,
    lodgings: List<TravelLodgingEntity>,
    carRentals: List<TravelCarRentalEntity>,
    otherTransports: List<TravelOtherTransportEntity>,
    @Suppress("UNUSED_PARAMETER") crossRefs: List<TravelFlightCrossRef>,
    participants: List<TripParticipantEntity> = emptyList(),
    people: List<PersonEntity> = emptyList()
): TravelerProfileUiState {
    val today = LocalDate.now().toString()

    val completedTravels = travels.filter { it.isCompletedTrip(today) }
    val completedTravelIds = completedTravels.map { it.id }.toSet()
    val completedFlights = flights.filter { it.flight.date < today }
    val completedLodgings = lodgings.filter { it.checkOutDate < today }
    val completedCarRentals = carRentals.filter { it.returnDate < today }
    val completedOtherTransports = otherTransports.filter { it.date < today }

    val hasAnyData = travels.isNotEmpty()

    val places = buildList {
        completedTravels.forEach { t ->
            add(Place(t.id, t.destinationCity.normalizeForSearch(), t.destinationCity, t.stateCountry.orEmpty().normalizeForSearch(), t.stateCountry.orEmpty()))
        }
        destinations.filter { it.travelId in completedTravelIds }.forEach { d ->
            add(Place(d.travelId, d.city.normalizeForSearch(), d.city, d.stateCountry.orEmpty().normalizeForSearch(), d.stateCountry.orEmpty()))
        }
    }
    val distinctCityPerTravel = places.filter { it.cityNormalized.isNotBlank() }.map { it.travelId to it.cityNormalized }.distinct()
    val distinctCountryPerTravel = places.filter { it.countryNormalized.isNotBlank() }.map { it.travelId to it.countryNormalized }.distinct()
    val cityDisplayByNormalized = places.associate { it.cityNormalized to it.cityDisplay }
    val countryDisplayByNormalized = places.associate { it.countryNormalized to it.countryDisplay }

    val summary = TravelerProfileSummary(
        tripsCompleted = completedTravels.size,
        countriesVisited = distinctCountryPerTravel.map { it.second }.distinct().size,
        citiesVisited = distinctCityPerTravel.map { it.second }.distinct().size,
        flightsCompleted = completedFlights.size,
        carRentalsCount = completedCarRentals.map { it.travelId }.distinct().size
    )

    val categories = listOf(
        buildTravelsCategory(completedTravels),
        buildDestinationsCategory(completedTravels, places, distinctCityPerTravel, distinctCountryPerTravel, cityDisplayByNormalized, countryDisplayByNormalized),
        buildFlightsCategory(completedFlights),
        buildLodgingsCategory(completedLodgings),
        buildCarRentalsCategory(completedCarRentals),
        buildOtherTransportCategory(completedOtherTransports)
    )

    return TravelerProfileUiState(
        loaded = true,
        hasAnyData = hasAnyData,
        summary = summary,
        categories = categories,
        companions = buildCompanionStats(travels, participants, people)
    )
}

/**
 * Estatísticas de companheiros de viagem. Consideram TODAS as viagens cadastradas — já realizadas, em
 * andamento e futuras, sem olhar a data de término. Não existe estado "cancelada" no modelo de viagem e
 * uma viagem excluída deixa de existir (os vínculos vão junto por CASCADE), então nenhuma das duas chega
 * aqui. Duração inclusiva em dias (início e fim contam, como em "dias fora de casa"). Regras:
 *
 * - a pessoa é identificada pelo id GLOBAL (nunca pelo nome); vínculos sem pessoa global (viajante
 *   legado) são ignorados; pessoas inativas continuam contando;
 * - o proprietário nunca é companheiro, nem entra em ranking ou contagens;
 * - cada viagem conta uma vez no total geral e nos dias, e uma vez para cada companheiro — o total geral
 *   nunca é somado a partir do ranking individual;
 * - empates dividem a mesma posição em ranking denso (1, 2, 3, 3, 4...), sem critério artificial de desempate;
 *   o ranking exibido cobre as cinco primeiras posições distintas, com todos os empatados
 */
fun buildCompanionStats(
    travels: List<TravelEntity>,
    participants: List<TripParticipantEntity>,
    people: List<PersonEntity>
): TravelerCompanionStats {
    val peopleById = people.associateBy { it.id }
    val ownerIds = people.filter { it.isOwner }.map { it.id }.toSet() + PersonEntity.OWNER_ID
    val travelsById = travels.associateBy { it.id }

    val tripPersonPairs = participants
        .filter { !it.isOwner && it.personId != null && it.personId !in ownerIds && it.tripId in travelsById && it.personId in peopleById }
        .map { it.tripId to it.personId.orEmpty() }
        .distinct()
    if (tripPersonPairs.isEmpty()) return TravelerCompanionStats()

    val sharedTripIds = tripPersonPairs.map { it.first }.toSet()
    val tripsByPerson = tripPersonPairs.groupBy({ it.second }, { it.first })
    val daysTogether = sharedTripIds.sumOf { id ->
        travelsById[id]?.let { trip -> daysBetween(trip.startDate, trip.endDate)?.plus(1) } ?: 0
    }

    val sorted = tripsByPerson
        .map { (personId, trips) -> Triple(personId, peopleById.getValue(personId).name, trips.size) }
        .sortedWith(compareByDescending<Triple<String, String, Int>> { it.third }.thenBy { it.second.normalizeForSearch() })
    // Ranking denso: a posição é a quantidade de valores DISTINTOS maiores que o da pessoa, mais um
    // — empatados dividem a posição e a seguinte é sempre o próximo número (1, 2, 3, 3, 4...).
    val distinctCountsDescending = sorted.map { it.third }.distinct()
    val ranked = sorted.map { (personId, name, count) ->
        CompanionRank(distinctCountsDescending.indexOf(count) + 1, personId, name, count)
    }

    val mostFrequent = ranked.filter { it.tripsTogether == ranked.first().tripsTogether }
    // As cinco primeiras POSIÇÕES distintas (ranking denso), com todos os empatados em cada uma —
    // nunca "cinco pessoas": dez empatados em 4º lugar entram os dez e ainda a 5ª posição.
    val ranking = ranked.filter { it.position <= 5 }

    return TravelerCompanionStats(
        totalCompanions = ranked.size,
        sharedTrips = sharedTripIds.size,
        daysTogether = daysTogether,
        stats = listOf(
            ProfileStatLine(R.string.profile_companions_stat_total, listOf(plural(R.plurals.profile_plural_companions, ranked.size))),
            ProfileStatLine(R.string.profile_companions_stat_shared_trips, listOf(plural(R.plurals.profile_plural_trips, sharedTripIds.size))),
            ProfileStatLine(R.string.profile_companions_stat_days, listOf(plural(R.plurals.profile_plural_days, daysTogether)))
        ),
        mostFrequent = mostFrequent,
        ranking = ranking
    )
}

private fun buildTravelsCategory(completedTravels: List<TravelEntity>): TravelerProfileCategory {
    if (completedTravels.isEmpty()) {
        return TravelerProfileCategory("viagens", AppIcons.Luggage, R.string.profile_category_travels, null, emptyList(), emptyList(), emptyList(), true)
    }
    val stats = buildList {
        add(ProfileStatLine(R.string.profile_travel_stat_completed, listOf(plural(R.plurals.profile_plural_trips, completedTravels.size))))
        if (completedTravels.size >= MIN_FOR_COMPARISON) {
            val sorted = completedTravels.sortedBy { it.startDate }
            val diffs = sorted.zipWithNext { a, b -> daysBetween(a.startDate, b.startDate) }.filterNotNull()
            if (diffs.isNotEmpty()) add(ProfileStatLine(R.string.profile_travel_stat_avg_interval, listOf(plural(R.plurals.profile_plural_days, diffs.average().toInt()))))
        }
        val allCategories = completedTravels.flatMap { it.categories.toTravelCategories() }
        allCategories.singleMostCommonOrNull()?.let { (category, _) ->
            add(ProfileStatLine(R.string.profile_travel_stat_top_category, listOf(res(category.labelResId))))
        }
    }
    val records = buildList {
        completedTravels
            .mapNotNull { t -> daysBetween(t.startDate, t.endDate)?.let { (it + 1) to t } }
            .maxByOrNull { it.first }
            ?.let { (days, t) -> add(ProfileStatLine(R.string.profile_travel_record_longest, listOf(plural(R.plurals.profile_plural_days, days), text(t.destinationCity)))) }
        val years = completedTravels.map { it.startDate.take(4) }
        if (years.distinct().size >= MIN_FOR_COMPARISON) {
            years.singleMostCommonOrNull()?.let { (year, count) -> add(ProfileStatLine(R.string.profile_travel_record_top_year, listOf(text(year), plural(R.plurals.profile_plural_trips, count)))) }
        }
    }
    val facts = buildList {
        val totalDays = completedTravels.mapNotNull { daysBetween(it.startDate, it.endDate)?.plus(1) }.sum()
        if (totalDays > 0) add(ProfileStatLine(R.string.profile_travel_fact_total_days, listOf(plural(R.plurals.profile_plural_days, totalDays))))
        completedTravels.minByOrNull { it.startDate }?.let { add(ProfileStatLine(R.string.profile_travel_fact_first_year, listOf(text(it.startDate.take(4))))) }
    }
    return TravelerProfileCategory(
        "viagens", AppIcons.Luggage, R.string.profile_category_travels,
        ProfileStatLine(R.string.profile_count_travels, listOf(plural(R.plurals.profile_plural_trips_completed, completedTravels.size))),
        stats, records, facts, false
    )
}

private fun buildDestinationsCategory(
    completedTravels: List<TravelEntity>,
    places: List<Place>,
    distinctCityPerTravel: List<Pair<String, String>>,
    distinctCountryPerTravel: List<Pair<String, String>>,
    cityDisplayByNormalized: Map<String, String>,
    countryDisplayByNormalized: Map<String, String>
): TravelerProfileCategory {
    if (completedTravels.isEmpty()) {
        return TravelerProfileCategory("destinos", AppIcons.Language, R.string.profile_category_destinations, null, emptyList(), emptyList(), emptyList(), true)
    }
    val citiesCount = distinctCityPerTravel.map { it.second }.distinct().size
    val countriesCount = distinctCountryPerTravel.map { it.second }.distinct().size

    val stats = buildList {
        add(ProfileStatLine(R.string.profile_dest_stat_cities_countries, listOf(plural(R.plurals.profile_plural_cities, citiesCount), plural(R.plurals.profile_plural_countries, countriesCount))))
        val knownCountryTravels = distinctCountryPerTravel.map { it.first }.distinct()
        if (knownCountryTravels.isNotEmpty()) {
            val domesticTravels = distinctCountryPerTravel.filter { it.second == "brasil" }.map { it.first }.distinct()
            if (countriesCount <= 1) {
                if (domesticTravels.size == knownCountryTravels.size) add(ProfileStatLine(R.string.profile_dest_stat_all_domestic))
            } else {
                val pct = (domesticTravels.size * 100) / knownCountryTravels.size
                add(ProfileStatLine(R.string.profile_dest_stat_domestic_pct, listOf(num(pct))))
            }
        }
    }
    val records = buildList {
        distinctCityPerTravel.map { it.second }.singleMostCommonOrNull(MIN_FOR_COMPARISON)?.let { (city, count) ->
            add(ProfileStatLine(R.string.profile_dest_record_top_city, listOf(text(cityDisplayByNormalized[city] ?: city), plural(R.plurals.profile_plural_trips, count))))
        }
        if (countriesCount >= MIN_FOR_COMPARISON) {
            distinctCountryPerTravel.map { it.second }.singleMostCommonOrNull(MIN_FOR_COMPARISON)?.let { (country, count) ->
                add(ProfileStatLine(R.string.profile_dest_record_top_country, listOf(text(countryDisplayByNormalized[country] ?: country), plural(R.plurals.profile_plural_trips, count))))
            }
        }
    }
    val facts = buildList {
        completedTravels.maxByOrNull { it.startDate }?.let {
            add(ProfileStatLine(R.string.profile_dest_fact_most_recent, listOf(text(it.destinationCity), text(it.startDate.take(4)))))
        }
        val multiDestinationCount = completedTravels.count { t -> places.count { it.travelId == t.id } > 1 }
        if (multiDestinationCount > 0) add(ProfileStatLine(R.string.profile_dest_fact_multi_destination, listOf(plural(R.plurals.profile_plural_trips, multiDestinationCount))))
    }
    return TravelerProfileCategory(
        "destinos", AppIcons.Language, R.string.profile_category_destinations,
        ProfileStatLine(R.string.profile_count_destinations, listOf(plural(R.plurals.profile_plural_cities, citiesCount), plural(R.plurals.profile_plural_countries, countriesCount))),
        stats, records, facts, false
    )
}

private fun buildFlightsCategory(completedFlights: List<FlightWithAirline>): TravelerProfileCategory {
    if (completedFlights.isEmpty()) {
        return TravelerProfileCategory("voos", AppIcons.Flight, R.string.profile_category_flights, null, emptyList(), emptyList(), emptyList(), true)
    }
    val stats = buildList {
        add(ProfileStatLine(R.string.profile_flight_stat_total, listOf(plural(R.plurals.profile_plural_flights, completedFlights.size))))
        val airlineIatas = completedFlights.map { it.flight.airlineIata }
        add(ProfileStatLine(R.string.profile_flight_stat_airlines, listOf(plural(R.plurals.profile_plural_airlines, airlineIatas.distinct().size))))
        if (completedFlights.size >= MIN_FOR_COMPARISON) {
            airlineIatas.singleMostCommonOrNull()?.let { (iata, _) ->
                val name = completedFlights.firstOrNull { it.flight.airlineIata == iata }?.airline?.name ?: iata
                add(ProfileStatLine(R.string.profile_flight_stat_top_airline, listOf(text(name))))
            }
        }
    }
    val records = buildList {
        completedFlights.map { it.flight.originIata to it.flight.destinationIata }
            .singleMostCommonOrNull(MIN_FOR_COMPARISON)?.let { (route, count) ->
                add(ProfileStatLine(R.string.profile_flight_record_top_route, listOf(text(route.first), text(route.second), plural(R.plurals.profile_plural_times, count))))
            }
        val years = completedFlights.map { it.flight.date.take(4) }
        if (years.distinct().size >= MIN_FOR_COMPARISON) {
            years.singleMostCommonOrNull()?.let { (year, count) -> add(ProfileStatLine(R.string.profile_flight_record_top_year, listOf(text(year), plural(R.plurals.profile_plural_flights, count)))) }
        }
    }
    val facts = buildList {
        val pct = (completedFlights.count { it.flight.isInternational } * 100) / completedFlights.size
        add(ProfileStatLine(R.string.profile_flight_fact_international_pct, listOf(num(pct))))
        if (completedFlights.size >= MIN_FOR_COMPARISON) {
            completedFlights.map { it.flight.flightType }.singleMostCommonOrNull(MIN_FOR_COMPARISON)?.let { (type, _) ->
                add(ProfileStatLine(R.string.profile_flight_fact_top_type, listOf(res(flightTypeLabel(type)))))
            }
        }
    }
    return TravelerProfileCategory(
        "voos", AppIcons.Flight, R.string.profile_category_flights,
        ProfileStatLine(R.string.profile_count_flights, listOf(plural(R.plurals.profile_plural_flights_completed, completedFlights.size))),
        stats, records, facts, false
    )
}

private fun buildLodgingsCategory(completedLodgings: List<TravelLodgingEntity>): TravelerProfileCategory {
    if (completedLodgings.isEmpty()) {
        return TravelerProfileCategory("hospedagens", AppIcons.Hotel, R.string.profile_category_lodgings, null, emptyList(), emptyList(), emptyList(), true)
    }
    val nightsByLodging = completedLodgings.mapNotNull { l -> daysBetween(l.checkInDate, l.checkOutDate)?.let { it to l } }
    val totalNights = nightsByLodging.sumOf { it.first }

    val stats = buildList {
        if (totalNights > 0) add(ProfileStatLine(R.string.profile_lodging_stat_nights, listOf(plural(R.plurals.profile_plural_nights, totalNights))))
        if (completedLodgings.size >= MIN_FOR_COMPARISON) {
            completedLodgings.map { it.type }.singleMostCommonOrNull(MIN_FOR_COMPARISON)?.let { (type, _) ->
                add(ProfileStatLine(R.string.profile_lodging_stat_top_type, listOf(res(lodgingTypeLabel(type)))))
            }
            if (nightsByLodging.isNotEmpty()) add(ProfileStatLine(R.string.profile_lodging_stat_avg_nights, listOf(plural(R.plurals.profile_plural_nights, totalNights / nightsByLodging.size))))
        }
    }
    val records = buildList {
        nightsByLodging.maxByOrNull { it.first }?.let { (nights, l) -> add(ProfileStatLine(R.string.profile_lodging_record_longest, listOf(plural(R.plurals.profile_plural_nights, nights), text(l.name)))) }
    }
    val facts = buildList {
        if (completedLodgings.size >= MIN_FOR_COMPARISON) {
            val distinctNames = completedLodgings.map { it.name.normalizeForSearch() }.distinct().size
            add(ProfileStatLine(R.string.profile_lodging_fact_distinct, listOf(plural(R.plurals.profile_plural_places, distinctNames))))
        }
        val withCity = completedLodgings.filter { !it.city.isNullOrBlank() }
        if (withCity.size >= MIN_FOR_COMPARISON) {
            withCity.map { it.city!!.normalizeForSearch() }.singleMostCommonOrNull(MIN_FOR_COMPARISON)?.let { (cityNorm, _) ->
                val display = withCity.first { it.city!!.normalizeForSearch() == cityNorm }.city
                add(ProfileStatLine(R.string.profile_lodging_fact_top_city, listOf(text(display.orEmpty()))))
            }
        }
    }
    return TravelerProfileCategory(
        "hospedagens", AppIcons.Hotel, R.string.profile_category_lodgings,
        ProfileStatLine(R.string.profile_count_lodgings, listOf(plural(R.plurals.profile_plural_nights_hosted, totalNights))),
        stats, records, facts, false
    )
}

private fun buildCarRentalsCategory(completedCarRentals: List<TravelCarRentalEntity>): TravelerProfileCategory {
    if (completedCarRentals.isEmpty()) {
        return TravelerProfileCategory("veiculos", AppIcons.DirectionsCar, R.string.profile_category_car_rentals, null, emptyList(), emptyList(), emptyList(), true)
    }
    val daysByRental = completedCarRentals.mapNotNull { r -> daysBetween(r.pickupDate, r.returnDate)?.let { it to r } }
    val tripsWithCar = completedCarRentals.map { it.travelId }.distinct().size

    val stats = buildList {
        add(ProfileStatLine(R.string.profile_car_stat_trips, listOf(plural(R.plurals.profile_plural_car_trips, tripsWithCar))))
        val totalDays = daysByRental.sumOf { it.first }
        if (totalDays > 0) add(ProfileStatLine(R.string.profile_car_stat_total_days, listOf(plural(R.plurals.profile_plural_days, totalDays))))
    }
    val records = buildList {
        daysByRental.maxByOrNull { it.first }?.let { (days, r) -> add(ProfileStatLine(R.string.profile_car_record_longest, listOf(plural(R.plurals.profile_plural_days, days), text(r.agency)))) }
    }
    val facts = buildList {
        if (completedCarRentals.size >= MIN_FOR_COMPARISON) {
            completedCarRentals.map { it.agency.normalizeForSearch() }.singleMostCommonOrNull(MIN_FOR_COMPARISON)?.let { (norm, _) ->
                val display = completedCarRentals.first { it.agency.normalizeForSearch() == norm }.agency
                add(ProfileStatLine(R.string.profile_car_fact_top_agency, listOf(text(display))))
            }
        }
    }
    return TravelerProfileCategory(
        "veiculos", AppIcons.DirectionsCar, R.string.profile_category_car_rentals,
        ProfileStatLine(R.string.profile_count_car_rentals, listOf(plural(R.plurals.profile_plural_car_trips, tripsWithCar))),
        stats, records, facts, false
    )
}

private fun buildOtherTransportCategory(completedOther: List<TravelOtherTransportEntity>): TravelerProfileCategory {
    if (completedOther.isEmpty()) {
        return TravelerProfileCategory("outros", AppIcons.Train, R.string.profile_category_other_transport, null, emptyList(), emptyList(), emptyList(), true)
    }
    val stats = buildList {
        add(ProfileStatLine(R.string.profile_other_stat_total, listOf(plural(R.plurals.profile_plural_transports, completedOther.size))))
        if (completedOther.size >= MIN_FOR_COMPARISON) {
            completedOther.map { it.type }.singleMostCommonOrNull(MIN_FOR_COMPARISON)?.let { (type, _) ->
                add(ProfileStatLine(R.string.profile_other_stat_top_type, listOf(res(transportTypeLabel(type)))))
            }
        }
    }
    val records = buildList {
        val years = completedOther.map { it.date.take(4) }
        if (years.distinct().size >= MIN_FOR_COMPARISON) {
            years.singleMostCommonOrNull()?.let { (year, count) -> add(ProfileStatLine(R.string.profile_other_record_top_year, listOf(text(year), plural(R.plurals.profile_plural_records, count)))) }
        }
    }
    val facts = buildList {
        completedOther.minByOrNull { it.date }?.let {
            add(ProfileStatLine(R.string.profile_other_fact_first_type_year, listOf(res(transportTypeLabel(it.type)), text(it.date.take(4)))))
        }
    }
    return TravelerProfileCategory(
        "outros", AppIcons.Train, R.string.profile_category_other_transport,
        ProfileStatLine(R.string.profile_count_other_transport, listOf(plural(R.plurals.profile_plural_transports_recorded, completedOther.size))),
        stats, records, facts, false
    )
}
