package com.dantweet.loungeflightcontrol.domain.util

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Airport(
    val iata: String,
    val icao: String? = null,
    val name: String = "",
    val city: String = "",
    val country: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val source: String = ""
)

private const val AIRPORTS_ASSET = "airports_tripcontrol.json"
private val airportJson = Json { ignoreUnknownKeys = true }
private val loadLock = Any()

@Volatile
private var cachedAirports: List<Airport>? = null

/**
 * Loads app/src/main/assets/airports_tripcontrol.json exactly once per process
 * (double-checked lazy singleton) and keeps it cached in memory — this is now
 * the single official source of airport data (OpenFlights base + the Trip
 * Control exclusives, corrections and "source" tagging already applied in the
 * JSON itself), replacing the old hardcoded ~159-entry list. Same loading
 * pattern already used for the lounge seed JSON (LoungeSeedLoader).
 */
private fun loadAirports(context: Context): List<Airport> {
    cachedAirports?.let { return it }
    synchronized(loadLock) {
        cachedAirports?.let { return it }
        val text = context.applicationContext.assets.open(AIRPORTS_ASSET)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val parsed = airportJson.decodeFromString<List<Airport>>(text)
        cachedAirports = parsed
        return parsed
    }
}

private fun String.normalize(): String = this
    .uppercase()
    .replace("Á", "A").replace("À", "A").replace("Â", "A").replace("Ã", "A")
    .replace("É", "E").replace("Ê", "E")
    .replace("Í", "I")
    .replace("Ó", "O").replace("Ô", "O").replace("Õ", "O")
    .replace("Ú", "U").replace("Ü", "U")
    .replace("Ç", "C").replace("Ñ", "N")

/**
 * Searches only IATA and city (ICAO/name/country no longer participate — with
 * 6.000+ airports, matching against name/country buried the airport the user
 * actually meant, e.g. "SSA" matching "Hassi Messaoud" before "SSA — Salvador").
 * Case-insensitive and accent-insensitive as before. Results are ranked so the
 * airport the user is typing always surfaces first:
 *   1. IATA exactly equal to the query       (e.g. "SSA" -> SSA — Salvador, always first)
 *   2. IATA starting with the query          (e.g. "GR" -> GRU, GRJ, ...)
 *   3. City starting with the query          (e.g. "Sal" -> Salvador, Salinas, Salt Lake City)
 *   4. City containing the query             (e.g. "York" -> New York, York)
 * Any airport not matching one of these four is excluded, same as before.
 */
// AJUSTE (Estatísticas para nerds): reaproveita o mesmo cache em memória de
// [loadAirports] — nunca reabre/reparseia o JSON. Tamanho do catálogo
// embarcado (OpenFlights + exclusivos do Trip Control), nunca dado do usuário.
fun airportsCatalogCount(context: Context): Int = loadAirports(context).size

/**
 * AJUSTE (Retrospectiva Anual — distância aérea estimada): busca um aeroporto
 * do catálogo pelo código IATA exato (case-insensitive) — reaproveita o mesmo
 * cache em memória de [loadAirports], nunca reabre/reparseia o JSON.
 */
fun airportByIata(context: Context, iata: String): Airport? =
    loadAirports(context).firstOrNull { it.iata.equals(iata, ignoreCase = true) }

/**
 * AJUSTE (Retrospectiva Anual — distância aérea estimada): distância em linha
 * reta (fórmula de Haversine) entre dois pontos geográficos, em quilômetros.
 * Usada apenas como ESTIMATIVA de distância aérea total — nunca a rota real
 * de voo (que pode ter desvios, espera em pátio, etc.).
 */
fun haversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
        kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
        kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
    val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    return earthRadiusKm * c
}

fun searchAirports(context: Context, query: String): List<Airport> {
    if (query.length < 2) return emptyList()
    val q = query.normalize()
    return loadAirports(context)
        .asSequence()
        .mapNotNull { a ->
            val iata = a.iata.normalize()
            val city = a.city.normalize()
            val priority = when {
                iata == q -> 1
                iata.startsWith(q) -> 2
                city.startsWith(q) -> 3
                city.contains(q) -> 4
                else -> null
            }
            priority?.let { it to a }
        }
        .sortedBy { it.first }
        .map { it.second }
        .take(5)
        .toList()
}
