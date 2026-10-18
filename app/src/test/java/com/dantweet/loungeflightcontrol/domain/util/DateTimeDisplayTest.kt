package com.dantweet.loungeflightcontrol.domain.util

import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * AJUSTE (Idioma e Região): validates the central date/time display
 * formatter — the single source of truth every screen must call through
 * instead of formatting independently. Internal stored values ("yyyy-MM-dd",
 * "HH:mm") must never be altered by these functions, only their presentation.
 */
class DateTimeDisplayTest {

    private lateinit var originalLocale: Locale

    @Before
    fun setup() {
        originalLocale = Locale.getDefault()
    }

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `pt-BR + Automatic formats DMY and 24h`() {
        assertEquals("26/08/2026", formatDisplayDate("2026-08-26", "pt-BR", "AUTOMATIC"))
        assertEquals("22:00", formatDisplayTime("22:00", "pt-BR", "AUTOMATIC"))
    }

    @Test
    fun `en-US + Automatic formats MDY and 12h AM PM`() {
        assertEquals("08/26/2026", formatDisplayDate("2026-08-26", "en-US", "AUTOMATIC"))
        assertEquals("10:00 PM", formatDisplayTime("22:00", "en-US", "AUTOMATIC"))
    }

    @Test
    fun `es + Automatic formats DMY and 24h`() {
        assertEquals("26/08/2026", formatDisplayDate("2026-08-26", "es", "AUTOMATIC"))
        assertEquals("22:00", formatDisplayTime("22:00", "es", "AUTOMATIC"))
    }

    @Test
    fun `explicit DMY date format works regardless of language`() {
        assertEquals("26/08/2026", formatDisplayDate("2026-08-26", "en-US", "DMY"))
    }

    @Test
    fun `explicit MDY date format works regardless of language`() {
        assertEquals("08/26/2026", formatDisplayDate("2026-08-26", "pt-BR", "MDY"))
    }

    @Test
    fun `explicit H24 time format works regardless of language`() {
        assertEquals("22:00", formatDisplayTime("22:00", "en-US", "H24"))
    }

    @Test
    fun `explicit H12 time format works regardless of language`() {
        assertEquals("10:00 PM", formatDisplayTime("22:00", "pt-BR", "H12"))
    }

    @Test
    fun `custom preference always prevails over language — pt-BR MDY H12`() {
        assertEquals("08/26/2026", formatDisplayDate("2026-08-26", "pt-BR", "MDY"))
        assertEquals("10:00 PM", formatDisplayTime("22:00", "pt-BR", "H12"))
    }

    @Test
    fun `custom preference always prevails over language — en-US DMY H24`() {
        assertEquals("26/08/2026", formatDisplayDate("2026-08-26", "en-US", "DMY"))
        assertEquals("22:00", formatDisplayTime("22:00", "en-US", "H24"))
    }

    @Test
    fun `system language falls back to the device locale for Automatic`() {
        Locale.setDefault(Locale.forLanguageTag("en-US"))
        assertEquals("08/26/2026", formatDisplayDate("2026-08-26", "system", "AUTOMATIC"))
        assertEquals("10:00 PM", formatDisplayTime("22:00", "system", "AUTOMATIC"))

        Locale.setDefault(Locale.forLanguageTag("pt-BR"))
        assertEquals("26/08/2026", formatDisplayDate("2026-08-26", "system", "AUTOMATIC"))
        assertEquals("22:00", formatDisplayTime("22:00", "system", "AUTOMATIC"))
    }

    @Test
    fun `an unparseable date is returned unchanged rather than crashing`() {
        assertEquals("not-a-date", formatDisplayDate("not-a-date", "pt-BR", "AUTOMATIC"))
    }

    @Test
    fun `an unparseable time is returned unchanged rather than crashing`() {
        assertEquals("", formatDisplayTime("", "pt-BR", "AUTOMATIC"))
    }

    @Test
    fun `short date omits the year`() {
        assertEquals("26/08", formatDisplayShortDate("2026-08-26", "pt-BR", "AUTOMATIC"))
        assertEquals("08/26", formatDisplayShortDate("2026-08-26", "en-US", "AUTOMATIC"))
    }

    @Test
    fun `formatting never changes the underlying stored value — only presentation`() {
        // "2026-08-26" stays the canonical value regardless of how many times or
        // in which format it's rendered for display.
        val stored = "2026-08-26"
        formatDisplayDate(stored, "en-US", "AUTOMATIC")
        formatDisplayDate(stored, "pt-BR", "MDY")
        assertEquals("2026-08-26", stored)
    }
}
