package com.dantweet.loungeflightcontrol.domain.util

import androidx.annotation.DrawableRes
import com.dantweet.loungeflightcontrol.R

/**
 * Centralized companhia aérea -> avião de fundo resolution for the "Voos
 * Ativos" cards (design provided in Dados/designvoos). Keeping this mapping
 * in a single place means new airline art only needs one new map entry, and
 * every card in "Voos Ativos" resolves the same way — no per-screen
 * conditionals on airline name.
 *
 * Any airline without a specific entry — including every user-created
 * custom airline — always falls back to [TRIP_CONTROL_PLANE], never left
 * blank and never borrowed from another airline.
 */
private val AIRLINE_PLANE_BY_KEY: Map<String, Int> = mapOf(
    "azul" to R.drawable.plane_azul,
    "azul linhas aereas" to R.drawable.plane_azul,
    "ad" to R.drawable.plane_azul,

    "gol" to R.drawable.plane_gol,
    "gol linhas aereas" to R.drawable.plane_gol,
    "g3" to R.drawable.plane_gol,

    "latam" to R.drawable.plane_latam,
    "latam airlines" to R.drawable.plane_latam,
    "la" to R.drawable.plane_latam,

    "air france" to R.drawable.plane_air_france,
    "af" to R.drawable.plane_air_france,

    "american" to R.drawable.plane_american,
    "american airlines" to R.drawable.plane_american,
    "aa" to R.drawable.plane_american,

    "copa" to R.drawable.plane_copa,
    "copa airlines" to R.drawable.plane_copa,
    "cm" to R.drawable.plane_copa,

    "tap" to R.drawable.plane_tap,
    "tap air portugal" to R.drawable.plane_tap,
    "tp" to R.drawable.plane_tap,

    "united" to R.drawable.plane_united,
    "united airlines" to R.drawable.plane_united,
    "ua" to R.drawable.plane_united,

    // AJUSTE 1 (Cias Aereas.xlsx expansion to 31 airlines) — art from Dados/designnovosvoos.
    "aerolineas argentinas" to R.drawable.plane_aerolineas_argentinas,
    "ar" to R.drawable.plane_aerolineas_argentinas,

    "avianca" to R.drawable.plane_avianca,
    "av" to R.drawable.plane_avianca,

    "delta air lines" to R.drawable.plane_delta,
    "delta" to R.drawable.plane_delta,
    "dl" to R.drawable.plane_delta,

    "jetsmart" to R.drawable.plane_jetsmart,
    "ja" to R.drawable.plane_jetsmart,

    "sky airline" to R.drawable.plane_sky_airline,
    "h2" to R.drawable.plane_sky_airline,

    "klm" to R.drawable.plane_klm,
    "kl" to R.drawable.plane_klm,

    "qatar airways" to R.drawable.plane_qatar,
    "qr" to R.drawable.plane_qatar,

    "emirates" to R.drawable.plane_emirates,
    "ek" to R.drawable.plane_emirates,

    "iberia" to R.drawable.plane_iberia,
    "ib" to R.drawable.plane_iberia,

    "air canada" to R.drawable.plane_air_canada,
    "ac" to R.drawable.plane_air_canada,

    "turkish airlines" to R.drawable.plane_turkish_airlines,
    "tk" to R.drawable.plane_turkish_airlines,

    "lufthansa" to R.drawable.plane_lufthansa,
    "lh" to R.drawable.plane_lufthansa,

    "ita airways" to R.drawable.plane_ita_airways,
    "az" to R.drawable.plane_ita_airways,

    "british airways" to R.drawable.plane_british_airways,
    "ba" to R.drawable.plane_british_airways,

    "air europa" to R.drawable.plane_air_europa,
    "ux" to R.drawable.plane_air_europa,

    "aeromexico" to R.drawable.plane_aeromexico,
    "am" to R.drawable.plane_aeromexico,

    "flybondi" to R.drawable.plane_flybondi,
    "fo" to R.drawable.plane_flybondi,

    "arajet" to R.drawable.plane_arajet,
    "dm" to R.drawable.plane_arajet,

    "ethiopian airlines" to R.drawable.plane_ethiopian_airlines,
    "et" to R.drawable.plane_ethiopian_airlines,

    "swiss int. air lines" to R.drawable.plane_swiss,
    "swiss" to R.drawable.plane_swiss,
    "lx" to R.drawable.plane_swiss,

    "royal air maroc" to R.drawable.plane_royal_air_maroc,
    "at" to R.drawable.plane_royal_air_maroc,

    "south african airways" to R.drawable.plane_south_african_airways,
    "sa" to R.drawable.plane_south_african_airways,

    "ryanair" to R.drawable.plane_ryanair,
    "fr" to R.drawable.plane_ryanair,

    // AJUSTE 13: TAAG Angola Airlines (art from Dados/designnovosvoos).
    "taag angola airlines" to R.drawable.plane_taag_angola_airlines,
    "taag" to R.drawable.plane_taag_angola_airlines,
    "dt" to R.drawable.plane_taag_angola_airlines,

    "trip control" to R.drawable.plane_trip_control
)

@DrawableRes
val TRIP_CONTROL_PLANE: Int = R.drawable.plane_trip_control

/**
 * Resolves by airline name first (normalized case/accent/whitespace-insensitive,
 * matching how autocomplete already treats free-text fields elsewhere in the
 * app), then by IATA code, then falls back to the Trip Control plane.
 */
@DrawableRes
fun planeForAirline(airlineName: String?, airlineIata: String?): Int {
    val nameKey = airlineName?.normalizeForSearch()?.replace(Regex("\\s+"), " ")?.takeIf { it.isNotBlank() }
    val iataKey = airlineIata?.normalizeForSearch()?.takeIf { it.isNotBlank() }
    return nameKey?.let { AIRLINE_PLANE_BY_KEY[it] }
        ?: iataKey?.let { AIRLINE_PLANE_BY_KEY[it] }
        ?: TRIP_CONTROL_PLANE
}
