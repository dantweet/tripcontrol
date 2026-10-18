package com.dantweet.loungeflightcontrol.data.preferences

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.util.Locale

object AppLocaleManager {

    const val SYSTEM = "system"
    const val PT_BR = "pt-BR"
    const val EN_US = "en-US"
    const val ES = "es"

    private val KEY = stringPreferencesKey("app_language")

    /**
     * Reads the persisted language tag from DataStore synchronously.
     * Called only from attachBaseContext, before any UI exists — runBlocking is safe here.
     */
    fun readLanguage(context: Context): String = runBlocking {
        context.dataStore.data
            .map { it[KEY] ?: SYSTEM }
            .first()
    }

    /**
     * Wraps the given context with the appropriate locale configuration.
     * Returns the original context unchanged when language is "system".
     */
    fun wrap(context: Context, language: String): Context {
        val locale = when (language) {
            PT_BR -> Locale.Builder().setLanguage("pt").setRegion("BR").build()
            EN_US -> Locale.Builder().setLanguage("en").setRegion("US").build()
            ES -> Locale.Builder().setLanguage("es").build()
            else -> return context
        }
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
}
