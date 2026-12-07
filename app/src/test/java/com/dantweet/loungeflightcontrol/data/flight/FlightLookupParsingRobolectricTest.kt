package com.dantweet.loungeflightcontrol.data.flight

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** ISSUE-012: um valor JSON null nunca pode virar o texto "null". */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class FlightLookupParsingRobolectricTest {

    @Test
    fun `JSON null fields never become the text null`() {
        val result = parseFlightLookupResult(
            """{"originIata":"GRU","destinationIata":"MIA","departureTimeLocal":"10:00",
               "originCountryCode":"BR","destinationCountryCode":null,
               "departureUtcOffsetMinutes":null,"arrivalTimeLocal":null}"""
        )

        assertNull(result.arrivalTimeLocal)
        assertEquals("", result.destinationCountryCode)
        assertNull(result.departureUtcOffsetMinutes)
        assertEquals("GRU", result.originIata)
    }

    @Test
    fun `present fields are read as before and absent ones fall back`() {
        val result = parseFlightLookupResult(
            """{"originIata":"GRU","destinationIata":"MIA","departureTimeLocal":"10:00",
               "originCountryCode":"BR","destinationCountryCode":"US",
               "departureUtcOffsetMinutes":-180,"arrivalTimeLocal":"17:35"}"""
        )
        assertEquals("17:35", result.arrivalTimeLocal)
        assertEquals(-180, result.departureUtcOffsetMinutes)
        assertEquals("US", result.destinationCountryCode)

        val minimal = parseFlightLookupResult("""{"originIata":"GRU"}""")
        assertNull(minimal.arrivalTimeLocal)
        assertEquals("", minimal.destinationIata)
    }

    @Test
    fun `originGate is read as the gate and blank or absent becomes null`() {
        assertEquals("B12", parseFlightLookupResult("""{"originIata":"GRU","originGate":" B12 "}""").gate)
        assertNull(parseFlightLookupResult("""{"originIata":"GRU","originGate":""}""").gate)
        assertNull(parseFlightLookupResult("""{"originIata":"GRU","originGate":null}""").gate)
        assertNull(parseFlightLookupResult("""{"originIata":"GRU"}""").gate)
    }
}
