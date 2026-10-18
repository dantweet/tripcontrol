package com.dantweet.loungeflightcontrol.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * AJUSTE (Telefone do Guia de Viagem): pure logic on top of Google
 * libphonenumber (no Android dependency), plain JUnit — same precedent as
 * BrazilianStatesTest/TripDurationTest.
 */
class PhoneFormatTest {

    @Test
    fun `a Brazilian number typed with a local mask is normalized to E164 for storage`() {
        assertEquals("+5511987654321", normalizePhoneForStorage("(11) 98765-4321"))
    }

    @Test
    fun `a number typed with an explicit country code keeps that country, not the BR default`() {
        assertEquals("+12125551234", normalizePhoneForStorage("+1 (212) 555-1234"))
    }

    @Test
    fun `a value with no digits at all falls back to itself filtered, instead of crashing or blocking save`() {
        assertEquals("", normalizePhoneForStorage("telefone da recepcao"))
    }

    @Test
    fun `blank input normalizes to blank`() {
        assertEquals("", normalizePhoneForStorage("   "))
    }

    @Test
    fun `a stored Brazilian E164 number displays with the exact example format`() {
        assertEquals("+55 (11) 98765-4321", formatPhoneForDisplay("+5511987654321"))
    }

    @Test
    fun `a stored US E164 number displays with the exact example format`() {
        assertEquals("+1 (212) 555-1234", formatPhoneForDisplay("+12125551234"))
    }

    @Test
    fun `display is never plain E164 for a recognizable number`() {
        val displayed = formatPhoneForDisplay("+5511987654321")
        assertEquals(false, displayed == "+5511987654321")
    }

    @Test
    fun `an unrecognizable legacy free-text value displays exactly as stored`() {
        assertEquals("Fale com a recepção", formatPhoneForDisplay("Fale com a recepção"))
    }

    @Test
    fun `round trip - normalize then display reproduces the readable form regardless of typed mask`() {
        val stored = normalizePhoneForStorage("11987654321")
        assertEquals("+55 (11) 98765-4321", formatPhoneForDisplay(stored))
    }
}
