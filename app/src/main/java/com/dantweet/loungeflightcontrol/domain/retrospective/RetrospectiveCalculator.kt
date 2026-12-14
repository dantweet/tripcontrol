package com.dantweet.loungeflightcontrol.domain.retrospective

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.temporal.ChronoUnit

/**
 * Calcula a retrospectiva de QUALQUER ano a partir do histórico completo.
 *
 * Regras (as mesmas do roteiro, agora sem ano fixo):
 * - Uma viagem pertence ao ano em que TERMINA, e só conta se já tiver terminado (`endDate < asOf`).
 * - Noites e dias são recortados ao ano: uma viagem de 28/dez a 3/jan conta só as noites de janeiro
 *   no ano em que termina.
 * - Voos e visitas a salas VIP contam pela data, dentro do ano e até `asOf`.
 * - O "país inédito" compara com todas as viagens terminadas ANTES de 1º de janeiro do ano.
 */
object RetrospectiveCalculator {

    /** Retorna null se o ano não tem nenhuma viagem concluída (nesse caso não há retrospectiva nem notificação). */
    fun calculate(input: RetroInput, year: Int, asOf: LocalDate = LocalDate.now()): RetrospectiveYear? {
        val yearStart = LocalDate.of(year, 1, 1)
        val yearEnd = LocalDate.of(year, 12, 31)

        val trips = input.trips
            .filter { it.endDate.year == year && it.endDate.isBefore(asOf) }
            .sortedBy { it.startDate }
        if (trips.isEmpty()) return null

        // ── Viagens ──
        val nightsByMonth = IntArray(12)
        trips.forEach { t ->
            var d = maxOf(t.startDate, yearStart)
            while (d.isBefore(t.endDate) && !d.isAfter(yearEnd)) {
                nightsByMonth[d.monthValue - 1]++
                d = d.plusDays(1)
            }
        }
        val nights = nightsByMonth.sum()
        // Empates: todos os meses com a maior contagem aparecem (sem desempate artificial).
        val topMonths = if (nights > 0) {
            val max = nightsByMonth.max()
            nightsByMonth.indices.filter { nightsByMonth[it] == max }.map { Month.of(it + 1) }
        } else {
            tiedTop(trips.groupingBy { it.endDate.month }.eachCount()).sorted()
        }
        val tripsSection = TripsSection(trips.size, nights, topMonths)

        // ── O mundo ──
        val home = input.homeCountryCode.uppercase()
        val places = trips.flatMap { it.places }
        val countries = places.map { it.countryCode.uppercase() }.distinct().map(::Country)
        val cities = places.map { it.city.trim().lowercase() to it.countryCode.uppercase() }.distinct().size
        val leftHome = countries.any { it.code != home }
        val seenBefore = input.trips
            .filter { it.endDate.isBefore(yearStart) }
            .flatMap { t -> t.places.map { it.countryCode.uppercase() } }
            .toSet()
        val firstTime = countries.firstOrNull { it.code != home && it.code !in seenBefore }
        val world = if (leftHome || cities > 1) WorldSection(countries, cities, leftHome, firstTime) else null

        // ── O céu ──
        val flights = input.flights.filter { it.date.year == year && !it.date.isAfter(asOf) }
        val sky = if (flights.isEmpty()) null else {
            val homeIata = input.homeAirportIata?.uppercase()
            val airportGroups = flights
                .flatMap { listOf(it.originIata.uppercase() to it.originCity, it.destinationIata.uppercase() to it.destinationCity) }
                .filter { it.first != homeIata }
                .groupBy { it.first }
            val airports = tiedTop(airportGroups.mapValues { it.value.size }).sorted()
                .map { iata -> AirportCount(iata, airportGroups.getValue(iata).firstNotNullOfOrNull { it.second }, airportGroups.getValue(iata).size) }
            val airlineCounts = flights.mapNotNull { it.airlineName?.trim()?.takeIf(String::isNotEmpty) }.groupingBy { it }.eachCount()
            val airlines = tiedTop(airlineCounts).sortedBy { it.lowercase() }.map { AirlineCount(it, airlineCounts.getValue(it)) }
            val routeCounts = flights.groupingBy { it.originIata.uppercase() to it.destinationIata.uppercase() }.eachCount()
            val routes = tiedTop(routeCounts).filter { routeCounts.getValue(it) >= 2 }
                .sortedBy { it.first + it.second }
                .map { RouteCount(it.first, it.second, routeCounts.getValue(it)) }
            SkySection(flights.size, airports, airlines, routes)
        }

        // ── Salas VIP ──
        val visits = input.loungeVisits.filter { it.date.year == year && !it.date.isAfter(asOf) }
        val lounges = if (visits.isEmpty()) null else {
            val byLounge = visits.groupBy { it.loungeId }
            val favorites = tiedTop(byLounge.mapValues { it.value.size })
                .map { id -> byLounge.getValue(id).let { LoungeCount(it.first().loungeName, it.first().airportIata, it.size) } }
                .sortedBy { it.name.lowercase() }
            val programs = tiedTop(visits.mapNotNull { it.programName?.trim()?.takeIf(String::isNotEmpty) }.groupingBy { it }.eachCount())
                .sortedBy { it.lowercase() }
            LoungesSection(visits.size, favorites, programs)
        }

        // ── A viagem do ano (só com 2+ viagens; com uma, repetiria a tela Viagens) ──
        fun daysInYear(t: RetroTripRecord): Int =
            (ChronoUnit.DAYS.between(maxOf(t.startDate, yearStart), minOf(t.endDate, yearEnd)) + 1).toInt()

        val companionsById = input.companions.associateBy { it.id }
        // Empate no maior número de dias: todas as viagens empatadas (trips já está por data).
        val tripsOfYear = if (trips.size < 2) emptyList() else {
            val maxDays = trips.maxOf(::daysInYear)
            trips.filter { daysInYear(it) == maxDays }.mapNotNull { best ->
                val dest = best.primaryDestination
                    ?: best.places.firstOrNull { it.countryCode.uppercase() != home }
                    ?: best.places.firstOrNull()
                dest?.let {
                    TripOfTheYearSection(
                        destination = it,
                        days = maxDays,
                        month = maxOf(best.startDate, yearStart).month,
                        companionNames = best.companionIds.mapNotNull { id -> companionsById[id]?.name }
                    )
                }
            }
        }

        // ── Companhia ──
        val withCompanions = trips.flatMap { t -> t.companionIds.distinct().map { it to t } }
        val company = if (withCompanions.isEmpty()) null else {
            val byPerson = withCompanions.groupBy({ it.first }, { it.second })
            val known = byPerson.filterKeys { companionsById.containsKey(it) }
            val maxTrips = known.values.maxOfOrNull { it.size }
            // Empate: todos os que dividem o maior número de viagens aparecem.
            val tied = known.filterValues { it.size == maxTrips }
            if (tied.isEmpty()) null else CompanySection(
                topCompanionNames = tied.keys.map { companionsById.getValue(it).name }.sortedBy { it.lowercase() },
                tripsTogether = maxTrips!!,
                daysTogether = tied.values.flatten().distinctBy { it.id }.sumOf(::daysInYear),
                totalPeople = byPerson.size
            )
        }

        return RetrospectiveYear(
            year = year,
            userFirstName = input.userFirstName,
            trips = tripsSection,
            world = world,
            sky = sky,
            lounges = lounges,
            tripsOfTheYear = tripsOfYear,
            company = company
        )
    }

    /** Todas as chaves com a maior contagem (empate = todas; mapa vazio = nenhuma). */
    internal fun <K> tiedTop(counts: Map<K, Int>): List<K> {
        val max = counts.values.maxOrNull() ?: return emptyList()
        return counts.filterValues { it == max }.keys.toList()
    }

    /** Anos passados com retrospectiva disponível (ex.: para "Retrospectivas anteriores" nos Ajustes). */
    fun availableYears(input: RetroInput, now: LocalDateTime = LocalDateTime.now()): List<Int> {
        val latest = RetrospectivePolicy.latestReleasedYear(now) ?: return emptyList()
        return input.trips.map { it.endDate.year }.filter { it <= latest }.distinct().sortedDescending()
    }
}

/** Quando cada retrospectiva fica disponível. Única fonte da regra "1º de janeiro, 15h". */
object RetrospectivePolicy {
    val RELEASE_TIME: LocalTime = LocalTime.of(15, 0)


    /** Momento em que a retrospectiva de `year` é liberada: 1º/jan de `year + 1`, às 15h (hora local). */
    fun releaseAt(year: Int): LocalDateTime = LocalDateTime.of(LocalDate.of(year + 1, 1, 1), RELEASE_TIME)

    /** Ano da retrospectiva mais recente já liberada em `now` (em 1º/jan/2028 às 14h, ainda é 2026). */
    fun latestReleasedYear(now: LocalDateTime): Int? {
        val candidate = now.year - 1
        return when {
            !now.isBefore(releaseAt(candidate)) -> candidate
            else -> candidate - 1
        }
    }

    /** Próxima liberação depois de `now` (para agendar a notificação). */
    fun nextRelease(now: LocalDateTime): Pair<Int, LocalDateTime> {
        val thisCycle = releaseAt(now.year - 1)
        return if (now.isBefore(thisCycle)) (now.year - 1) to thisCycle else now.year to releaseAt(now.year)
    }

    /**
     * Fim do destaque na Home: o card some ao fim de 31 de janeiro de `year + 1`
     * (aparece até 31/01 às 23h59). Ver [isHighlighted].
     */
    fun highlightEndExclusive(year: Int): LocalDateTime = LocalDate.of(year + 1, 2, 1).atStartOfDay()

    /** A Home mostra o card "Retrospectiva {ano}" de 1º/jan às 15h até 31/jan às 23h59 do ano seguinte. */
    fun isHighlighted(year: Int, now: LocalDateTime): Boolean =
        !now.isBefore(releaseAt(year)) && now.isBefore(highlightEndExclusive(year))
}
