package com.dantweet.loungeflightcontrol.domain.util

import java.util.Locale

/**
 * Title-cases each word, preserving accents (e.g. "GOL LINHAS AÉREAS" →
 * "Gol Linhas Aéreas") — normalizes airline names regardless of how they were
 * typed/stored before they're shown to the user.
 */
fun String.toTitleCasePt(): String {
    val locale = Locale.Builder().setLanguage("pt").setRegion("BR").build()
    return trim().split(Regex("\\s+")).joinToString(" ") { word ->
        if (word.isEmpty()) word else word.substring(0, 1).uppercase(locale) + word.substring(1).lowercase(locale)
    }
}
