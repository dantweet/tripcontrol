package com.dantweet.loungeflightcontrol.domain.model

import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.preferences.AppLocaleManager
import java.util.Locale

/**
 * The four currencies the Despesas module supports — deliberately closed-set
 * (no cambial conversion, no arbitrary currency entry). [code] is what's
 * persisted (Room/backup); [symbol] is what's shown in the UI; [nameResId] is
 * only used for the Acertos currency-group header ("REAL (R$)") — the currency
 * SELECTOR itself only ever shows symbols, per AJUSTE 9.
 */
enum class ExpenseCurrency(val code: String, val symbol: String, val nameResId: Int) {
    BRL("BRL", "R$", R.string.currency_name_brl),
    USD("USD", "$", R.string.currency_name_usd),
    PESO("PESO", "₱", R.string.currency_name_peso),
    EUR("EUR", "€", R.string.currency_name_eur);

    companion object {
        fun fromCode(code: String): ExpenseCurrency = entries.firstOrNull { it.code == code } ?: BRL

        /**
         * Default currency for a NEW expense — driven by the app's language
         * setting (`UserPreferences.appLanguage`), never by device region.
         * "system" resolves against the language actually in effect right now.
         */
        fun defaultForAppLanguage(appLanguage: String): ExpenseCurrency = when (appLanguage) {
            AppLocaleManager.EN_US -> USD
            AppLocaleManager.ES -> PESO
            AppLocaleManager.PT_BR -> BRL
            else -> when (Locale.getDefault().language) {
                "en" -> USD
                "es" -> PESO
                else -> BRL
            }
        }
    }
}
