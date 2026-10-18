package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import java.net.URLEncoder

/**
 * "flight status <IATA> <número> <origem> <destino> <data>" — número do voo
 * sempre separado do IATA da companhia (ex.: "G31794" -> "G3 1794"), mesma
 * convenção de prefixo já usada em [com.dantweet.loungeflightcontrol.ui.screens.flights.FlightsViewModel]
 * (`flightNumber.removePrefix(airlineIata)`). `flight.date` já está em
 * "yyyy-MM-dd" (formato nativo de [FlightEntity.date]).
 */
fun buildFlightStatusSearchQuery(flight: FlightEntity): String {
    val numberSuffix = flight.flightNumber.removePrefix(flight.airlineIata)
    return "flight status ${flight.airlineIata} $numberSuffix ${flight.originIata} ${flight.destinationIata} ${flight.date}"
}

/**
 * Deeplink de pesquisa do Google para o status do voo — apenas um atalho
 * externo, não é uma API própria de status de voo. `q` usa "+" para espaços
 * (form-encoding padrão de query string); o fragmento `pi` usa "%20", igual
 * ao padrão de URL fornecido.
 */
fun buildFlightStatusSearchUrl(flight: FlightEntity): String {
    val query = buildFlightStatusSearchQuery(flight)
    val encoded = URLEncoder.encode(query, "UTF-8")
    val qParam = encoded
    val piParam = encoded.replace("+", "%20")
    return "https://www.google.com/search?q=$qParam&skip=s#sbfbu=1&pi=$piParam"
}
