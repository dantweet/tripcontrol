package com.dantweet.loungeflightcontrol.domain.util

/** Sigla (UF) -> nome completo dos 26 estados brasileiros + Distrito Federal. */
val BRAZIL_UF_TO_STATE: Map<String, String> = mapOf(
    "AC" to "Acre", "AL" to "Alagoas", "AP" to "Amapá", "AM" to "Amazonas",
    "BA" to "Bahia", "CE" to "Ceará", "DF" to "Distrito Federal", "ES" to "Espírito Santo",
    "GO" to "Goiás", "MA" to "Maranhão", "MT" to "Mato Grosso", "MS" to "Mato Grosso do Sul",
    "MG" to "Minas Gerais", "PA" to "Pará", "PB" to "Paraíba", "PR" to "Paraná",
    "PE" to "Pernambuco", "PI" to "Piauí", "RJ" to "Rio de Janeiro", "RN" to "Rio Grande do Norte",
    "RS" to "Rio Grande do Sul", "RO" to "Rondônia", "RR" to "Roraima", "SC" to "Santa Catarina",
    "SP" to "São Paulo", "SE" to "Sergipe", "TO" to "Tocantins"
)

/** Nome completo -> sigla (UF), derivado de [BRAZIL_UF_TO_STATE]. */
val BRAZIL_STATE_TO_UF: Map<String, String> =
    BRAZIL_UF_TO_STATE.entries.associate { (uf, name) -> name to uf }

/** Abrevia o estado para sua sigla (UF) quando é um estado brasileiro
 *  reconhecido pelo nome completo; mantém o valor original nos demais casos
 *  (já abreviado, ou estado/província de outro país). */
fun abbreviateState(state: String?): String? = state?.let { BRAZIL_STATE_TO_UF[it] ?: it }

/** Formata "Cidade, UF, País" — padrão de exibição de localização usado em
 *  todo o app quando cidade, estado e país estão disponíveis. Partes vazias
 *  ou nulas são omitidas. */
fun formatCityStateCountry(city: String?, state: String?, country: String?): String =
    listOfNotNull(
        city?.takeIf { it.isNotBlank() },
        abbreviateState(state)?.takeIf { it.isNotBlank() },
        country?.takeIf { it.isNotBlank() }
    ).joinToString(", ")

/**
 * AJUSTE 2: strips a leading "UF, " (or full state name) prefix from a legacy
 * free-text `stateCountry` value when it already duplicates the structured
 * `state` field — e.g. stateCountry="BA, Brasil" + state="Bahia" both being
 * combined by [formatCityStateCountry] would otherwise render "Cidade, BA, BA,
 * Brasil". Only strips when the prefix genuinely matches `state` (by UF or by
 * full name, accent/case-insensitive) — any other prefix, or no separator at
 * all, is left untouched. Generic (no per-city/per-state special-casing).
 */
fun normalizeStateCountry(stateCountry: String?, state: String?): String? {
    if (stateCountry.isNullOrBlank() || state.isNullOrBlank()) return stateCountry
    val separatorIndex = stateCountry.indexOfFirst { it == ',' || it == '/' }
    if (separatorIndex < 0) return stateCountry
    val prefix = stateCountry.substring(0, separatorIndex).trim()
    val rest = stateCountry.substring(separatorIndex + 1).trim()
    if (prefix.isBlank() || rest.isBlank()) return stateCountry
    val prefixNormalized = prefix.normalizeForSearch()
    val matchesUf = abbreviateState(state)?.normalizeForSearch() == prefixNormalized
    val matchesFullName = state.normalizeForSearch() == prefixNormalized
    return if (matchesUf || matchesFullName) rest else stateCountry
}

/**
 * AJUSTE: strips a trailing ", UF" (or "/UF") suffix from a city name when the
 * suffix's full state name matches [state] — e.g. city="Curitiba, PR" +
 * state="Paraná" -> "Curitiba" (used for `TravelEntity.destinationCity` on
 * backup restore, same rule already applied to lodging `city` in
 * DatabaseSeeder.fixLodgingCityStateDuplicationIfNeeded). Only strips when the
 * suffix is a real Brazilian UF whose full name matches [state] exactly
 * (accent/case-insensitive) — any other suffix, or no separator at all, is
 * left untouched, so an unrelated comma or address detail is never stripped.
 */
fun stripRedundantCityUfSuffix(city: String, state: String?): String {
    if (state.isNullOrBlank()) return city
    val separatorIndex = city.indexOfFirst { it == '/' || it == ',' }
    if (separatorIndex < 0) return city
    val cityPart = city.substring(0, separatorIndex).trim()
    val suffix = city.substring(separatorIndex + 1).trim().uppercase()
    if (cityPart.isBlank()) return city
    val suffixStateName = BRAZIL_UF_TO_STATE[suffix] ?: return city
    if (suffixStateName.normalizeForSearch() != state.normalizeForSearch()) return city
    return cityPart
}
