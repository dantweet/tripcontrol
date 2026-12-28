package com.dantweet.loungeflightcontrol.data.flight

import java.time.LocalDate

interface FlightLookupProvider {
    suspend fun lookup(
        airlineCode: String,
        flightNumber: String,
        date: LocalDate,
        /** AJUSTE (Rodada 07): true só nas consultas de portão das notificações
         *  (o servidor então consulta a FlightAware); a busca do cadastro usa false. */
        withGate: Boolean = false,
        /** AJUSTE (Rodada 12, auditoria B14): aeroporto de saída do trecho desejado (voo com
         *  mais de um trecho no dia); null = o servidor escolhe o primeiro trecho válido. */
        origin: String? = null
    ): FlightLookupResult?
}

data class FlightLookupResult(
    val originIata: String,
    val destinationIata: String,
    val departureTimeLocal: String,
    val originCountryCode: String,
    val destinationCountryCode: String,
    /** UTC offset of the origin airport at departure, in minutes. Null when unknown. */
    val departureUtcOffsetMinutes: Int? = null,
    /** "HH:mm" local to the destination airport. Null when the API doesn't return it. */
    val arrivalTimeLocal: String? = null,
    /** AJUSTE (Portão de embarque): `originGate` da API; null quando ela não informa. */
    val gate: String? = null
)

enum class FlightProvider(val displayName: String) {
    AERODATABOX("AeroDataBox"),
    NONE("Manual (sem API)")
}

/** Thrown by a [FlightLookupProvider] when the API responds HTTP 429 (rate
 *  limit exceeded) — lets callers show a friendly message instead of the
 *  generic "not found" outcome used for every other non-200 response. */
class FlightApiRateLimitException : Exception()
