package com.dantweet.loungeflightcontrol.data.flight

import kotlinx.coroutines.delay
import java.time.LocalDate

/**
 * AJUSTE (Rodada 11): a AeroDataBox (via RapidAPI), chamada pelo servidor em toda
 * consulta, recusa com 429 uma segunda consulta no mesmo segundo. No cadastro a
 * consulta do portão vem logo depois da busca normal, por isso espera
 * [initialDelayMs] antes; em qualquer caso, um 429 ganha mais uma tentativa
 * depois de [GATE_RETRY_DELAY_MS]. Se a segunda tentativa também der 429, a
 * exceção segue para quem chamou (que trata como "sem portão").
 */
suspend fun FlightLookupProvider.lookupWithGate(
    airlineCode: String,
    flightNumber: String,
    date: LocalDate,
    initialDelayMs: Long = 0L,
    // AJUSTE (Rodada 12, auditoria B14): trecho que sai deste aeroporto.
    origin: String? = null
): FlightLookupResult? {
    if (initialDelayMs > 0) delay(initialDelayMs)
    return try {
        lookup(airlineCode, flightNumber, date, withGate = true, origin = origin)
    } catch (e: FlightApiRateLimitException) {
        delay(GATE_RETRY_DELAY_MS)
        lookup(airlineCode, flightNumber, date, withGate = true, origin = origin)
    }
}

/** Espera entre a busca normal e a do portão no cadastro, e antes da nova tentativa após 429. */
const val GATE_RETRY_DELAY_MS = 1_500L
