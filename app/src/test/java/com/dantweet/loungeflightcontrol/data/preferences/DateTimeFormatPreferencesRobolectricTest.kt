package com.dantweet.loungeflightcontrol.data.preferences

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.runner.RunWith

/**
 * AJUSTE (Idioma e Região): validates persistence + safe-fallback behavior for
 * the new date/time format preferences — default Automático, valid values
 * persist, and an unknown/corrupted stored value never propagates, always
 * resolving back to Automático.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class DateTimeFormatPreferencesRobolectricTest {

    private fun prefs(): UserPreferences = UserPreferences(ApplicationProvider.getApplicationContext())

    @Before
    fun clearPreferences(): Unit = runBlocking {
        ApplicationProvider.getApplicationContext<android.content.Context>().dataStore.edit { it.clear() }
    }

    @Test
    fun `date format defaults to Automatic`() = runBlocking {
        assertEquals("AUTOMATIC", prefs().dateFormat.first())
    }

    @Test
    fun `time format defaults to Automatic`() = runBlocking {
        assertEquals("AUTOMATIC", prefs().timeFormat.first())
    }

    @Test
    fun `setting DMY and MDY date formats persists each value`() = runBlocking {
        val p = prefs()
        p.setDateFormat("DMY")
        assertEquals("DMY", p.dateFormat.first())
        p.setDateFormat("MDY")
        assertEquals("MDY", p.dateFormat.first())
    }

    @Test
    fun `setting H24 and H12 time formats persists each value`() = runBlocking {
        val p = prefs()
        p.setTimeFormat("H24")
        assertEquals("H24", p.timeFormat.first())
        p.setTimeFormat("H12")
        assertEquals("H12", p.timeFormat.first())
    }

    @Test
    fun `an unknown stored date format value safely falls back to Automatic`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.dataStore.edit { it[stringPreferencesKey("date_format")] = "GARBAGE" }

        assertEquals("AUTOMATIC", prefs().dateFormat.first())
    }

    @Test
    fun `an unknown stored time format value safely falls back to Automatic`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.dataStore.edit { it[stringPreferencesKey("time_format")] = "GARBAGE" }

        assertEquals("AUTOMATIC", prefs().timeFormat.first())
    }

    @Test
    fun `changing date and time format does not touch appLanguage or other preferences`() = runBlocking {
        val p = prefs()
        p.setAppLanguage("en-US")
        p.setNomeUsuario("Ana")

        p.setDateFormat("MDY")
        p.setTimeFormat("H12")

        assertEquals("en-US", p.appLanguage.first())
        assertEquals("Ana", p.nomeUsuario.first())
    }
}
