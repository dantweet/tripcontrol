package com.dantweet.loungeflightcontrol.data.flight

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.flightDataStore: DataStore<Preferences> by preferencesDataStore(name = "flight_settings")

@Singleton
class FlightApiPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val PROVIDER = stringPreferencesKey("provider")
    }

    val provider: Flow<String> =
        context.flightDataStore.data.map { it[Keys.PROVIDER] ?: FlightProvider.AERODATABOX.name }

    suspend fun setProvider(value: String) {
        context.flightDataStore.edit { it[Keys.PROVIDER] = value }
    }

    // AJUSTE (auditoria de backup — Problema 3): chave de API personalizada
    // removida — não é mais usada (CloudRunFlightProvider não aceita nenhuma
    // chave própria; o backend Cloud Run já protege a chave de terceiros).
    suspend fun resolveProvider(): FlightLookupProvider? {
        val providerName = provider.first()
        return when (FlightProvider.entries.firstOrNull { it.name == providerName }) {
            FlightProvider.AERODATABOX -> CloudRunFlightProvider()
            FlightProvider.NONE, null -> null
        }
    }
}
