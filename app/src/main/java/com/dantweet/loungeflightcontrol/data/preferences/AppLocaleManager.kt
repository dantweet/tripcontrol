package com.dantweet.loungeflightcontrol.data.preferences

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.util.Locale

object AppLocaleManager {

    const val SYSTEM = "system"
    const val PT_BR = "pt-BR"
    const val EN_US = "en-US"
    const val ES = "es"

    private val KEY = stringPreferencesKey("app_language")

    // AJUSTE (Rodada 12, auditoria Q10): cópia do idioma em SharedPreferences, lida na hora
    // (sem esperar o DataStore) ao abrir a Activity. O DataStore continua sendo a fonte oficial.
    private const val CACHE_FILE = "app_locale_cache"
    private const val CACHE_KEY = "app_language"

    /**
     * Idioma salvo, lido de forma síncrona em attachBaseContext. Usa o cache; só na primeira
     * abertura depois da atualização lê o DataStore uma vez e preenche o cache. Se a leitura
     * falhar, usa o idioma do aparelho em vez de interromper a abertura.
     */
    fun readLanguage(context: Context): String {
        val cache = context.getSharedPreferences(CACHE_FILE, Context.MODE_PRIVATE)
        cache.getString(CACHE_KEY, null)?.let { return it }
        val stored = try {
            runBlocking { context.dataStore.data.map { it[KEY] ?: SYSTEM }.first() }
        } catch (e: IOException) {
            return SYSTEM
        }
        cache.edit().putString(CACHE_KEY, stored).apply()
        return stored
    }

    /** Mantém o cache igual ao valor gravado no DataStore. */
    fun cacheLanguage(context: Context, language: String) {
        context.getSharedPreferences(CACHE_FILE, Context.MODE_PRIVATE)
            .edit().putString(CACHE_KEY, language).apply()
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
