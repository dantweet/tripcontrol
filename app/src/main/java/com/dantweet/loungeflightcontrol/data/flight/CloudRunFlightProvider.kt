package com.dantweet.loungeflightcontrol.data.flight

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate

class CloudRunFlightProvider : FlightLookupProvider {

    override suspend fun lookup(
        airlineCode: String,
        flightNumber: String,
        date: LocalDate,
        withGate: Boolean,
        origin: String?
    ): FlightLookupResult? = withContext(Dispatchers.IO) {
        val result = runCatching {
            val urlStr = "$BASE_URL/flight" +
                "?airlineCode=${URLEncoder.encode(airlineCode, "UTF-8")}" +
                "&flightNumber=${URLEncoder.encode(flightNumber, "UTF-8")}" +
                "&date=${URLEncoder.encode(date.toString(), "UTF-8")}" +
                // AJUSTE (Rodada 07): pede o portão (FlightAware) só quando necessário.
                (if (withGate) "&withGate=1" else "") +
                // AJUSTE (Rodada 12, auditoria B14): trecho que sai deste aeroporto.
                (origin?.takeIf { it.isNotBlank() }?.let { "&origin=" + URLEncoder.encode(it.uppercase(), "UTF-8") } ?: "")

            val conn = URL(urlStr).openConnection() as HttpURLConnection
            // AJUSTE (Rodada 12, auditoria B17): 4 s para conectar e 6 s para ler — cabem no
            // orçamento de 8 s da consulta de portão feita pelo alarme.
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.setRequestProperty("Content-Type", "application/json")

            val body = try {
                val code = conn.responseCode
                // AJUSTE (mensagem amigável no limite de requisições): 429 propaga
                // como exceção dedicada em vez de cair no "não encontrado" genérico
                // — o limite de 10 req/min em si não muda, só a mensagem exibida.
                if (code == 429) throw FlightApiRateLimitException()
                if (code != 200) return@runCatching null

                conn.inputStream.bufferedReader().readText()
            } finally {
                conn.disconnect()
            }

            // AJUSTE (Rodada 12, auditorias B14/B15): resposta sem origem, destino ou horário
            // válido é "não encontrado"; deslocamento fora de −12h..+14h é descartado.
            parseFlightLookupResult(body).sanitized()
        }
        // Every other failure (network error, malformed JSON, other HTTP codes) keeps
        // collapsing to null exactly as before — only the rate-limit signal propagates.
        if (result.exceptionOrNull() is FlightApiRateLimitException) throw FlightApiRateLimitException()
        result.getOrNull()
    }

    companion object {
        const val CONNECT_TIMEOUT_MS = 4_000
        const val READ_TIMEOUT_MS = 6_000
        private const val BASE_URL = "https://lounge-flight-control-api-655957581949.southamerica-east1.run.app"
    }
}

/**
 * org.json devolve o texto literal "null" em optString() quando a chave existe
 * com valor JSON null — todo campo de texto passa por [stringOrEmpty] para que
 * isso nunca chegue à UI/banco como a palavra "null".
 */
internal fun parseFlightLookupResult(body: String): FlightLookupResult {
    val obj = JSONObject(body)
    fun stringOrEmpty(key: String): String = if (obj.isNull(key)) "" else obj.optString(key, "")

    return FlightLookupResult(
        originIata = stringOrEmpty("originIata"),
        destinationIata = stringOrEmpty("destinationIata"),
        departureTimeLocal = stringOrEmpty("departureTimeLocal"),
        originCountryCode = stringOrEmpty("originCountryCode"),
        destinationCountryCode = stringOrEmpty("destinationCountryCode"),
        departureUtcOffsetMinutes = if (obj.has("departureUtcOffsetMinutes") && !obj.isNull("departureUtcOffsetMinutes")) {
            obj.getInt("departureUtcOffsetMinutes")
        } else {
            null
        },
        // Not returned by the backend today — parsed defensively so arrival
        // time auto-fills automatically if the API ever starts sending it.
        arrivalTimeLocal = stringOrEmpty("arrivalTimeLocal").ifBlank { null },
        // AJUSTE (Portão de embarque): o backend manda "" quando não sabe o portão.
        gate = stringOrEmpty("originGate").trim().ifBlank { null }
    )
}

/**
 * AJUSTE (Rodada 12, auditorias B14/B15): só um resultado completo e coerente chega ao
 * cadastro. Sem origem, destino ou horário de saída válido (HH:mm) = null ("não encontrado").
 * Deslocamento UTC fora de −12h..+14h vira null (o app usa o fuso do aparelho, como sem a
 * informação); horário de chegada inválido vira null.
 */
internal fun FlightLookupResult.sanitized(): FlightLookupResult? {
    if (originIata.isBlank() || destinationIata.isBlank()) return null
    if (!isValidLocalTime(departureTimeLocal)) return null
    return copy(
        departureUtcOffsetMinutes = departureUtcOffsetMinutes?.takeIf { it in MIN_UTC_OFFSET_MINUTES..MAX_UTC_OFFSET_MINUTES },
        arrivalTimeLocal = arrivalTimeLocal?.takeIf { isValidLocalTime(it) }
    )
}

private fun isValidLocalTime(text: String): Boolean =
    text.length == 5 && runCatching { java.time.LocalTime.parse(text) }.isSuccess

internal const val MIN_UTC_OFFSET_MINUTES = -12 * 60
internal const val MAX_UTC_OFFSET_MINUTES = 14 * 60
