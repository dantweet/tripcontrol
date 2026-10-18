package com.dantweet.loungeflightcontrol.ui.screens.sala_edit

import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE 2 (label "Regras de Acesso" -> "Anotações do Usuário"): confirms the
 * user-visible string actually changed, via the real Android resource system
 * (not a string comparison against source) — and, since this is the exact
 * same string resource used by both the sala-edit form and the lounge detail
 * screen, this single check covers the label wherever it's shown.
 */
@RunWith(RobolectricTestRunner::class)
class SalaEditLabelRobolectricTest {

    // Explicit qualifiers: without this, resource resolution follows the test
    // JVM's host default Locale (English on this machine), picking values-en
    // over the unqualified default (pt-BR) values/ set — unrelated to how the
    // real app resolves language (that's AppLocaleManager, untouched here).
    @Test
    @Config(sdk = [34], application = android.app.Application::class, qualifiers = "pt-rBR")
    fun `label_access_rules resolves to the new visual text in pt-BR (default values set)`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals("Anotações do Usuário", context.getString(R.string.label_access_rules))
    }

    @Test
    @Config(sdk = [34], application = android.app.Application::class, qualifiers = "en-rUS")
    fun `label_access_rules resolves to the new visual text in English`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals("User Notes", context.getString(R.string.label_access_rules))
    }

    @Test
    @Config(sdk = [34], application = android.app.Application::class, qualifiers = "es")
    fun `label_access_rules resolves to the new visual text in Spanish`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals("Notas del Usuario", context.getString(R.string.label_access_rules))
    }
}
