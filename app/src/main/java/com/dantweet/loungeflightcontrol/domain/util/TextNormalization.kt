package com.dantweet.loungeflightcontrol.domain.util

import java.text.Normalizer

/**
 * Lowercases and strips diacritics (e.g. "São Paulo" -> "sao paulo") so
 * autocomplete matching is case- and accent-insensitive regardless of how
 * the value was originally typed.
 */
fun String.normalizeForSearch(): String {
    val decomposed = Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{Mn}+"), "")
}
