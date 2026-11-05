package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseCategory
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelOtherTransportEntity
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.model.ProfileStatLine
import com.dantweet.loungeflightcontrol.domain.model.RetrospectiveCard
import com.dantweet.loungeflightcontrol.domain.model.RetrospectiveCurrencyTotal
import com.dantweet.loungeflightcontrol.domain.model.RetrospectiveData
import com.dantweet.loungeflightcontrol.domain.model.RetrospectiveTopCategory
import com.dantweet.loungeflightcontrol.domain.model.StatArg
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * AJUSTE (Retrospectiva Anual): agregação pura (sem Context/Android) dos
 * dados de um único ano civil — mesmo espírito de [buildTravelerProfile]
 * (sem heurística nova além de agrupamento/normalização já usados no app),
 * mas sempre escopada a [year] e nunca associando acessos de sala VIP a
 * viagens (não existe esse vínculo no schema — ver UtilizacaoEntity).
 *
 * [distanceKmByFlightId] é pré-calculado pelo chamador (precisa de Context
 * para ler o catálogo de aeroportos via [airportByIata]/[haversineDistanceKm])
 * — mantém esta função pura e só com a distância dos voos que puderam ser
 * identificados com segurança (chave ausente = não estimado, nunca 0).
 */
fun buildRetrospectiveData(
    year: Int,
    travels: List<TravelEntity>,
    destinations: List<TravelDestinationEntity>,
    flights: List<FlightEntity>,
    airlinesByIata: Map<String, AirlineEntity>,
    otherTransports: List<TravelOtherTransportEntity>,
    utilizacoes: List<UtilizacaoEntity>,
    programsById: Map<String, ProgramEntity>,
    expenses: List<ExpenseEntity>,
    distanceKmByFlightId: Map<String, Double>
): RetrospectiveData {
    fun isoYear(date: String): Int? = runCatching { LocalDate.parse(date).year }.getOrNull()

    val yearTravels = travels.filter { isoYear(it.startDate) == year }
    val yearTravelIds = yearTravels.map { it.id }.toSet()
    val yearFlights = flights.filter { isoYear(it.date) == year }
    // Mesma exclusão de "Meios Próprios" já usada em buildTravelerProfile/Perfil do Viajante.
    val yearOtherTransports = otherTransports.filter { it.category != "OWN" && isoYear(it.date) == year }
    val yearUtilizacoes = utilizacoes.filter {
        Instant.ofEpochMilli(it.dataHora).atZone(ZoneId.systemDefault()).year == year
    }
    val yearExpenses = expenses.filter { isoYear(it.date) == year }

    // ── Cartão 2 — Suas aventuras ───────────────────────────────────────
    val totalDays = yearTravels.sumOf { tripDurationInDays(it.startDate, it.endDate).toInt() }
    val totalNights = yearTravels.sumOf { tripDurationInNights(it.startDate, it.endDate).toInt() }
    val busiestMonth = yearTravels
        .mapNotNull { runCatching { LocalDate.parse(it.startDate).monthValue }.getOrNull() }
        .singleMostCommonOrNull(MIN_FOR_COMPARISON)

    // ── Cartão 3 — Mundo visitado ───────────────────────────────────────
    data class Place(val travelId: String, val cityNormalized: String, val cityDisplay: String)

    val places = buildList {
        yearTravels.forEach { t ->
            if (t.destinationCity.isNotBlank()) {
                add(Place(t.id, t.destinationCity.normalizeForSearch(), t.destinationCity))
            }
        }
        destinations.filter { it.travelId in yearTravelIds && it.city.isNotBlank() }.forEach { d ->
            add(Place(d.travelId, d.city.normalizeForSearch(), d.city))
        }
    }
    val distinctCityPerTravel = places.map { it.travelId to it.cityNormalized }.distinct()
    val cityDisplayByNormalized = places.associate { it.cityNormalized to it.cityDisplay }
    val citiesCount = distinctCityPerTravel.map { it.second }.distinct().size
    val topDestination = distinctCityPerTravel.map { it.second }
        .singleMostCommonOrNull(MIN_FOR_COMPARISON)
        ?.let { (norm, count) -> (cityDisplayByNormalized[norm] ?: norm) to count }

    // AJUSTE (classificação nacional/internacional por campo estruturado):
    // usa exclusivamente destinationCountryCode — nunca o texto livre de
    // stateCountry — e só conta viagens onde esse campo foi realmente
    // preenchido (sem adivinhar as demais).
    val countriesCount = yearTravels.mapNotNull { it.destinationCountryCode }.distinct().size
    val domesticTripCount = yearTravels.count { it.destinationCountryCode == "BR" }
    val internationalTripCount = yearTravels.count { it.destinationCountryCode != null && it.destinationCountryCode != "BR" }

    // ── Cartão 4 — Voos ──────────────────────────────────────────────────
    val airlineIatas = yearFlights.map { it.airlineIata }
    val topAirline = airlineIatas.singleMostCommonOrNull(MIN_FOR_COMPARISON)
        ?.let { (iata, count) -> (airlinesByIata[iata]?.name ?: iata) to count }

    // ── Cartão 5 — Rotas ─────────────────────────────────────────────────
    val allAirports = yearFlights.flatMap { listOf(it.originIata, it.destinationIata) }
    val distinctAirportsCount = allAirports.distinct().size
    val topAirport = allAirports.singleMostCommonOrNull(MIN_FOR_COMPARISON)
    val topRoute = yearFlights.map { it.originIata to it.destinationIata }
        .singleMostCommonOrNull(MIN_FOR_COMPARISON)
        ?.let { (route, count) -> Triple(route.first, route.second, count) }
    val estimatedDistanceKm = yearFlights.mapNotNull { distanceKmByFlightId[it.id] }
        .takeIf { it.isNotEmpty() }
        ?.sum()

    // ── Cartão 6 — Salas VIP ─────────────────────────────────────────────
    // AJUSTE: acessos com salaVipId == null contam no total, mas nunca no
    // ranking de salas distintas (sala excluída depois do acesso — sem
    // informação confiável de qual era). Nenhum vínculo com viagem é criado.
    val loungesWithSala = yearUtilizacoes.mapNotNull { it.salaVipId }
    val distinctLoungesCount = loungesWithSala.distinct().size.takeIf { loungesWithSala.isNotEmpty() }
    val topProgram = yearUtilizacoes.map { it.programaId }
        .singleMostCommonOrNull(MIN_FOR_COMPARISON)
        ?.let { (id, count) -> (programsById[id]?.name ?: id) to count }

    // ── Cartão 7 — Além dos aviões ───────────────────────────────────────
    val otherTransportCounts = yearOtherTransports.groupingBy { it.type }.eachCount()

    // ── Cartão 8 — Seus gastos ───────────────────────────────────────────
    // AJUSTE (regra obrigatória): nunca soma moedas diferentes, nunca converte.
    val expensesByCurrency = yearExpenses
        .groupBy { it.currency }
        .map { (currency, list) ->
            RetrospectiveCurrencyTotal(
                currencyCode = currency,
                totalMinor = list.sumOf { it.amountMinor },
                tripsWithExpense = list.map { it.tripId }.distinct().size
            )
        }
    // Categoria mais frequente conta ocorrências, nunca soma valores entre
    // moedas diferentes — "Sem categoria" é um grupo explícito, nunca omitido
    // silenciosamente nem reatribuído a outra categoria.
    val topExpenseCategory = yearExpenses.map { it.category }
        .singleMostCommonOrNull(MIN_FOR_COMPARISON)
        ?.let { (category, count) -> RetrospectiveTopCategory(category, count) }

    // ── Cartão 9 — Recordes e curiosidades ───────────────────────────────
    val tripsWithDays = yearTravels.map { it to tripDurationInDays(it.startDate, it.endDate).toInt() }
    val longestTrip = tripsWithDays.maxByOrNull { it.second }?.let { (t, days) -> t.destinationCity to days }
    val shortestTrip = tripsWithDays.minByOrNull { it.second }?.let { (t, days) -> t.destinationCity to days }
    val firstDestination = yearTravels.minByOrNull { it.startDate }?.let { it.destinationCity to it.startDate }
    val lastDestination = yearTravels.maxByOrNull { it.startDate }?.let { it.destinationCity to it.startDate }

    return RetrospectiveData(
        year = year,
        tripCount = yearTravels.size,
        totalDays = totalDays,
        totalNights = totalNights,
        busiestMonth = busiestMonth,
        citiesCount = citiesCount,
        countriesCount = countriesCount,
        topDestination = topDestination,
        domesticTripCount = domesticTripCount,
        internationalTripCount = internationalTripCount,
        flightCount = yearFlights.size,
        airlineCount = airlineIatas.distinct().size,
        topAirline = topAirline,
        distinctAirportsCount = distinctAirportsCount,
        topAirport = topAirport,
        topRoute = topRoute,
        estimatedDistanceKm = estimatedDistanceKm,
        loungeAccessCount = yearUtilizacoes.size,
        distinctLoungesCount = distinctLoungesCount,
        topProgram = topProgram,
        otherTransportCounts = otherTransportCounts,
        expensesByCurrency = expensesByCurrency,
        topExpenseCategory = topExpenseCategory,
        longestTrip = longestTrip,
        shortestTrip = shortestTrip,
        firstDestination = firstDestination,
        lastDestination = lastDestination
    )
}

private fun formatGroupedInt(value: Long): String =
    value.toString().reversed().chunked(3).joinToString(".").reversed()

/**
 * AJUSTE (Retrospectiva Anual): monta as frases finais a partir de
 * [RetrospectiveData], reaproveitando [ProfileStatLine]/[StatArg] — mesmo
 * modelo de apresentação do Perfil do Viajante, resolvido depois via
 * [com.dantweet.loungeflightcontrol.ui.util.resolveStatLine]. Função pura
 * (sem Context) — [busiestMonthName] já vem resolvido pelo chamador (que tem
 * acesso ao Locale correto via Context), nunca calculado aqui. Cartão sem
 * nenhuma linha aplicável simplesmente não entra na lista final.
 */
fun buildRetrospectiveCards(data: RetrospectiveData, busiestMonthName: String?): List<RetrospectiveCard> = buildList {
    fun plural(resId: Int, quantity: Int) = StatArg.Plural(resId, quantity)
    fun text(value: String) = StatArg.Text(value)
    fun res(resId: Int) = StatArg.Res(resId)

    // Cartão — Suas aventuras
    buildList {
        add(ProfileStatLine(R.string.retrospective_adv_trip_count, listOf(plural(R.plurals.profile_plural_trips, data.tripCount))))
        if (data.totalDays > 0) add(ProfileStatLine(R.string.retrospective_adv_total_days, listOf(plural(R.plurals.profile_plural_days, data.totalDays))))
        if (data.totalNights > 0) add(ProfileStatLine(R.string.retrospective_adv_total_nights, listOf(plural(R.plurals.profile_plural_nights, data.totalNights))))
        val (_, monthCount) = data.busiestMonth ?: (null to null)
        if (busiestMonthName != null && monthCount != null) {
            add(ProfileStatLine(R.string.retrospective_adv_busiest_month, listOf(text(busiestMonthName), plural(R.plurals.profile_plural_trips, monthCount))))
        }
    }.takeIf { it.isNotEmpty() }?.let { add(RetrospectiveCard(AppIcons.Luggage, R.string.retrospective_card_adventures_title, it)) }

    // Cartão — Mundo visitado
    buildList {
        if (data.citiesCount > 0 || data.countriesCount > 0) {
            add(ProfileStatLine(R.string.retrospective_world_cities_countries, listOf(plural(R.plurals.profile_plural_cities, data.citiesCount), plural(R.plurals.profile_plural_countries, data.countriesCount))))
        }
        data.topDestination?.let { (city, count) ->
            add(ProfileStatLine(R.string.retrospective_world_top_destination, listOf(text(city), plural(R.plurals.profile_plural_trips, count))))
        }
        if (data.domesticTripCount > 0 || data.internationalTripCount > 0) {
            add(ProfileStatLine(R.string.retrospective_world_domestic_international, listOf(plural(R.plurals.profile_plural_trips, data.domesticTripCount), plural(R.plurals.profile_plural_trips, data.internationalTripCount))))
        }
    }.takeIf { it.isNotEmpty() }?.let { add(RetrospectiveCard(AppIcons.Language, R.string.retrospective_card_world_title, it)) }

    // Cartão — Voos
    buildList {
        if (data.flightCount > 0) add(ProfileStatLine(R.string.retrospective_flights_count, listOf(plural(R.plurals.profile_plural_flights, data.flightCount))))
        if (data.airlineCount > 0) add(ProfileStatLine(R.string.retrospective_flights_airlines, listOf(plural(R.plurals.profile_plural_airlines, data.airlineCount))))
        data.topAirline?.let { (name, _) -> add(ProfileStatLine(R.string.retrospective_flights_top_airline, listOf(text(name)))) }
    }.takeIf { it.isNotEmpty() }?.let { add(RetrospectiveCard(AppIcons.Flight, R.string.retrospective_card_flights_title, it)) }

    // Cartão — Rotas
    buildList {
        if (data.distinctAirportsCount > 0) add(ProfileStatLine(R.string.retrospective_routes_airports, listOf(plural(R.plurals.retrospective_plural_airports, data.distinctAirportsCount))))
        data.topAirport?.let { (iata, count) ->
            add(ProfileStatLine(R.string.retrospective_routes_top_airport, listOf(text(iata), plural(R.plurals.profile_plural_times, count))))
        }
        data.topRoute?.let { (origin, destination, count) ->
            add(ProfileStatLine(R.string.retrospective_routes_top_route, listOf(text(origin), text(destination), plural(R.plurals.profile_plural_times, count))))
        }
        data.estimatedDistanceKm?.let { km ->
            add(ProfileStatLine(R.string.retrospective_routes_distance, listOf(text(formatGroupedInt(km.toLong())))))
        }
    }.takeIf { it.isNotEmpty() }?.let { add(RetrospectiveCard(AppIcons.Route, R.string.retrospective_card_routes_title, it)) }

    // Cartão — Salas VIP (AJUSTE: nunca associa acesso a viagem — campo não existe no schema)
    buildList {
        if (data.loungeAccessCount > 0) add(ProfileStatLine(R.string.retrospective_lounges_accesses, listOf(plural(R.plurals.retrospective_plural_accesses, data.loungeAccessCount))))
        data.distinctLoungesCount?.let { count -> add(ProfileStatLine(R.string.retrospective_lounges_distinct, listOf(plural(R.plurals.retrospective_plural_lounges, count)))) }
        data.topProgram?.let { (name, count) -> add(ProfileStatLine(R.string.retrospective_lounges_top_program, listOf(text(name), plural(R.plurals.profile_plural_times, count)))) }
    }.takeIf { it.isNotEmpty() }?.let { add(RetrospectiveCard(AppIcons.Lounge, R.string.retrospective_card_lounges_title, it)) }

    // Cartão — Além dos aviões
    data.otherTransportCounts.entries.sortedByDescending { it.value }
        .map { (type, count) -> ProfileStatLine(R.string.retrospective_other_transport_line, listOf(res(transportTypeLabel(type)), plural(R.plurals.profile_plural_times, count))) }
        .takeIf { it.isNotEmpty() }
        ?.let { add(RetrospectiveCard(AppIcons.Train, R.string.retrospective_card_other_transport_title, it)) }

    // Cartão — Seus gastos (AJUSTE: nunca soma moedas diferentes, nunca converte)
    buildList {
        data.expensesByCurrency.forEach { total ->
            val currency = ExpenseCurrency.fromCode(total.currencyCode)
            add(ProfileStatLine(R.string.retrospective_expenses_total_line, listOf(text(MoneyFormatter.format(total.totalMinor, currency)))))
            if (total.tripsWithExpense > 0) {
                val avgMinor = total.totalMinor / total.tripsWithExpense
                add(ProfileStatLine(R.string.retrospective_expenses_avg_line, listOf(text(MoneyFormatter.format(avgMinor, currency)))))
            }
        }
        data.topExpenseCategory?.let { top ->
            val categoryResId = top.categoryName
                ?.let { runCatching { ExpenseCategory.valueOf(it) }.getOrNull()?.labelResId }
                ?: R.string.retrospective_expense_no_category
            add(ProfileStatLine(R.string.retrospective_expenses_top_category, listOf(res(categoryResId))))
        }
    }.takeIf { it.isNotEmpty() }?.let { add(RetrospectiveCard(AppIcons.Money, R.string.retrospective_card_expenses_title, it)) }

    // Cartão — Recordes e curiosidades
    buildList {
        data.longestTrip?.let { (city, days) -> add(ProfileStatLine(R.string.retrospective_records_longest_trip, listOf(text(city), plural(R.plurals.profile_plural_days, days)))) }
        data.shortestTrip?.let { (city, days) -> add(ProfileStatLine(R.string.retrospective_records_shortest_trip, listOf(text(city), plural(R.plurals.profile_plural_days, days)))) }
        data.firstDestination?.let { (city, _) -> add(ProfileStatLine(R.string.retrospective_records_first_destination, listOf(text(city)))) }
        data.lastDestination?.let { (city, _) -> add(ProfileStatLine(R.string.retrospective_records_last_destination, listOf(text(city)))) }
    }.takeIf { it.isNotEmpty() }?.let { add(RetrospectiveCard(AppIcons.Star, R.string.retrospective_card_records_title, it)) }
}
