package com.dantweet.loungeflightcontrol.domain.retrospective

import java.time.LocalDate
import java.time.Month

/*
 * Retrospectiva do Ano — modelos.
 *
 * Nada aqui conhece um ano fixo: todo cálculo recebe o `year` como parâmetro.
 * A retrospectiva de 2026 é aberta em 1º/jan/2027, a de 2027 em 1º/jan/2028, e assim por diante.
 */

// ── Entrada: registros "achatados" que o app mapeia a partir do Room ─────────

/** Um lugar visitado. `countryCode` = ISO 3166-1 alfa-2 ("BR", "CL", "PT"). */
data class RetroPlace(val city: String, val countryCode: String)

/**
 * Uma viagem. `startDate`/`endDate` inclusivos (dia de ida e dia de volta).
 * `primaryDestination` é o destino que dá nome à viagem (vai para o carimbo).
 * `companionIds` NÃO inclui o próprio usuário.
 */
data class RetroTripRecord(
    val id: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val primaryDestination: RetroPlace?,
    val places: List<RetroPlace>,
    val companionIds: List<String>
)

/** Um voo. IATA de 3 letras. */
data class RetroFlightRecord(
    val id: String,
    val date: LocalDate,
    val originIata: String,
    val destinationIata: String,
    val originCity: String?,
    val destinationCity: String?,
    val airlineName: String?
)

/** Uma visita a sala VIP. */
data class RetroLoungeVisitRecord(
    val id: String,
    val date: LocalDate,
    val loungeId: String,
    val loungeName: String,
    val airportIata: String,
    val programName: String?
)

/** Um acompanhante (o nome só aparece nas telas, nunca na imagem compartilhada). */
data class RetroCompanion(val id: String, val name: String)

/** Tudo o que a calculadora precisa. Passe o histórico completo: o "país inédito" depende dos anos anteriores. */
data class RetroInput(
    val userFirstName: String,
    val homeCountryCode: String = "BR",
    /** Aeroporto de casa (ex.: "BSB"). Fica de fora do "aeroporto favorito", senão ele sempre ganharia. */
    val homeAirportIata: String? = null,
    val trips: List<RetroTripRecord>,
    val flights: List<RetroFlightRecord>,
    val loungeVisits: List<RetroLoungeVisitRecord>,
    val companions: List<RetroCompanion>
)

// ── Saída: o ano consolidado ───────────────────────────────────────────────────

data class RetrospectiveYear(
    val year: Int,
    val userFirstName: String,
    val trips: TripsSection,
    val world: WorldSection?,
    val sky: SkySection?,
    val lounges: LoungesSection?,
    /** Empate no maior número de dias: todas as viagens empatadas, da mais antiga à mais recente. */
    val tripsOfTheYear: List<TripOfTheYearSection>,
    val company: CompanySection?
) {
    /** Ano seguinte, usado na frase de despedida ("Que 2027 venha…"). */
    val nextYear: Int get() = year + 1

    /** Poucas viagens: a Abertura usa a variação "Seu {ano} teve histórias pra contar." */
    val isLight: Boolean get() = trips.total <= 2

    /** Sequência de telas. Telas sem dado são puladas; o mínimo é Abertura → Viagens → Final. */
    val screens: List<RetroScreen> get() = buildList {
        add(RetroScreen.Opening)
        add(RetroScreen.Trips)
        if (world != null) add(RetroScreen.World)
        if (sky != null) add(RetroScreen.Sky)
        if (lounges != null) add(RetroScreen.Lounges)
        if (tripsOfTheYear.isNotEmpty()) add(RetroScreen.TripOfTheYear)
        if (company != null) add(RetroScreen.Company)
        add(RetroScreen.Final)
    }
}

enum class RetroScreen { Opening, Trips, World, Sky, Lounges, TripOfTheYear, Company, Final }

data class TripsSection(
    val total: Int,
    val nightsAway: Int,
    /** Mês(es) com mais noites fora no ano — todos os empatados, em ordem do calendário. */
    val topMonths: List<Month>
)

data class Country(val code: String) {
    /** Bandeira em emoji a partir do código ISO (BR → 🇧🇷). */
    val flagEmoji: String
        get() = code.uppercase().map { Character.toChars(0x1F1E6 + (it - 'A')) }.joinToString("") { String(it) }
}

data class WorldSection(
    /** Países do ano, na ordem da primeira visita. */
    val countries: List<Country>,
    val cities: Int,
    val leftHomeCountry: Boolean,
    /** Primeiro país visitado no ano que nunca tinha aparecido em anos anteriores. */
    val firstTimeCountry: Country?
)

data class SkySection(
    val flights: Int,
    /** Empates: todos os itens com a maior contagem (lista vazia = sem dado). */
    val favoriteAirports: List<AirportCount>,
    val favoriteAirlines: List<AirlineCount>,
    /** Só rotas que se repetiram (≥ 2 vezes); todas as empatadas. */
    val topRoutes: List<RouteCount>
)

data class AirportCount(val iata: String, val city: String?, val times: Int)
data class AirlineCount(val name: String, val flights: Int)
data class RouteCount(val originIata: String, val destinationIata: String, val times: Int)

data class LoungesSection(
    val visits: Int,
    /** Empates: todas as salas/programas com a maior contagem. */
    val favorites: List<LoungeCount>,
    val topPrograms: List<String>
)

data class LoungeCount(val name: String, val airportIata: String, val visits: Int)

data class TripOfTheYearSection(
    val destination: RetroPlace,
    val days: Int,
    val month: Month,
    /** Nomes só para a tela; a imagem compartilhada não usa este campo. */
    val companionNames: List<String>
)

/**
 * [topCompanionNames]: TODOS os companheiros empatados no maior número de viagens
 * (sem desempate artificial — mesma regra do Perfil do Viajante), em ordem alfabética.
 * [daysTogether]: dias (no ano) das viagens feitas com qualquer um deles, cada viagem contada uma vez.
 */
data class CompanySection(
    val topCompanionNames: List<String>,
    val tripsTogether: Int,
    val daysTogether: Int,
    val totalPeople: Int
)
