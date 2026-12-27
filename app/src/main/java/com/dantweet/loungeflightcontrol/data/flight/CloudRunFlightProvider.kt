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
        withGate: Boolean
    ): FlightLookupResult? = withContext(Dispatchers.IO) {
        val result = runCatching {
            val urlStr = "$BASE_URL/flight" +
                "?airlineCode=${URLEncoder.encode(airlineCode, "UTF-8")}" +
                "&flightNumber=${URLEncoder.encode(flightNumber, "UTF-8")}" +
                "&date=${URLEncoder.encode(date.toString(), "UTF-8")}" +
                // AJUSTE (Rodada 07): pede o portão (FlightAware) só quando necessário.
                (if (withGate) "&withGate=1" else "")

            val conn = URL(urlStr).openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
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

            parseFlightLookupResult(body)
        }
        // Every other failure (network error, malformed JSON, other HTTP codes) keeps
        // collapsing to null exactly as before — only the rate-limit signal propagates.
        if (result.exceptionOrNull() is FlightApiRateLimitException) throw FlightApiRateLimitException()
        result.getOrNull()
    }

    companion object {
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
