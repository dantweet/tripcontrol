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
        date: LocalDate
    ): FlightLookupResult? = withContext(Dispatchers.IO) {
        val result = runCatching {
            val urlStr = "$BASE_URL/flight" +
                "?airlineCode=${URLEncoder.encode(airlineCode, "UTF-8")}" +
                "&flightNumber=${URLEncoder.encode(flightNumber, "UTF-8")}" +
                "&date=${URLEncoder.encode(date.toString(), "UTF-8")}"

            val conn = URL(urlStr).openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Content-Type", "application/json")

            val code = conn.responseCode
            // AJUSTE (mensagem amigável no limite de requisições): 429 propaga
            // como exceção dedicada em vez de cair no "não encontrado" genérico
            // — o limite de 10 req/min em si não muda, só a mensagem exibida.
            if (code == 429) throw FlightApiRateLimitException()
            if (code != 200) return@runCatching null

            val body = conn.inputStream.bufferedReader().readText()
            conn.disconnect()

            val obj = JSONObject(body)

            FlightLookupResult(
                originIata = obj.optString("originIata", ""),
                destinationIata = obj.optString("destinationIata", ""),
                departureTimeLocal = obj.optString("departureTimeLocal", ""),
                originCountryCode = obj.optString("originCountryCode", ""),
                destinationCountryCode = obj.optString("destinationCountryCode", ""),
                departureUtcOffsetMinutes = if (obj.has("departureUtcOffsetMinutes") && !obj.isNull("departureUtcOffsetMinutes")) {
                    obj.getInt("departureUtcOffsetMinutes")
                } else {
                    null
                },
                // Not returned by the backend today — parsed defensively so arrival
                // time auto-fills automatically if the API ever starts sending it.
                arrivalTimeLocal = obj.optString("arrivalTimeLocal", "").ifBlank { null }
            )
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
