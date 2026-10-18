package com.dantweet.loungeflightcontrol.domain.util

/**
 * AJUSTE (bandeiras dos países no card de Viagens): converte um código ISO
 * 3166-1 alpha-2 (ex.: "BR", "PY" — mesmo formato já usado em
 * [com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity.countryCode]/
 * [com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity.destinationCountryCode])
 * no emoji de bandeira correspondente, combinando os dois Regional Indicator
 * Symbols Unicode (ex.: "BR" -> 🇧🇷). Retorna null para qualquer entrada que
 * não seja exatamente duas letras — nunca um palpite/placeholder.
 */
fun countryCodeToFlagEmoji(countryCode: String): String? {
    if (countryCode.length != 2) return null
    val upper = countryCode.uppercase()
    if (upper.any { it < 'A' || it > 'Z' }) return null
    return upper.map { 0x1F1E6 + (it - 'A') }
        .joinToString("") { String(Character.toChars(it)) }
}

/**
 * Os emojis dos até [max] primeiros países DISTINTOS encontrados em
 * [countryCodes], respeitando a ordem em que aparecem (ordem das cidades
 * cadastradas na viagem) — um país já visto nunca é repetido, e a busca para
 * assim que [max] países distintos já tiverem sido encontrados (os países
 * seguintes, mesmo que distintos, são ignorados).
 */
fun firstDistinctCountryFlags(countryCodes: List<String>, max: Int = 6): List<String> {
    val distinctCodes = LinkedHashSet<String>()
    for (code in countryCodes) {
        if (distinctCodes.size >= max) break
        distinctCodes.add(code.uppercase())
    }
    return distinctCodes.mapNotNull { countryCodeToFlagEmoji(it) }
}
