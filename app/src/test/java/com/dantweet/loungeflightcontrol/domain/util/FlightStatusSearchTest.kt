package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * AJUSTE (pesquisa de status do voo): pure URL-building logic, plain JUnit —
 * same precedent as FileSizeFormatterTest/BrazilianStatesTest, no Android
 * dependency to justify Robolectric here.
 */
class FlightStatusSearchTest {

    private fun flight(
        airlineIata: String,
        flightNumber: String,
        originIata: String,
        destinationIata: String,
        date: String
    ) = FlightEntity(
        id = "f1",
        airlineIata = airlineIata,
        flightNumber = flightNumber,
        date = date,
        originIata = originIata,
        destinationIata = destinationIata,
        departureTimeLocal = "10:00",
        isInternational = false,
        flightType = "COMMERCIAL",
        createdAt = 0L
    )

    @Test
    fun `query separates airline IATA from flight number, per the exact example`() {
        val flight = flight("G3", "G31794", "BSB", "POA", "2026-09-14")
        assertEquals("flight status G3 1794 BSB POA 2026-09-14", buildFlightStatusSearchQuery(flight))
    }

    @Test
    fun `url matches the exact q and pi encoding pattern from the example`() {
        val flight = flight("G3", "G31794", "BSB", "POA", "2026-09-14")
        val expected = "https://www.google.com/search?q=flight+status+G3+1794+BSB+POA+2026-09-14" +
            "&skip=s#sbfbu=1&pi=flight%20status%20G3%201794%20BSB%20POA%202026-09-14"
        assertEquals(expected, buildFlightStatusSearchUrl(flight))
    }

    @Test
    fun `builds dynamically for a different airline, route and date`() {
        val flight = flight("LA", "LA3285", "GRU", "MIA", "2026-12-01")
        assertEquals("flight status LA 3285 GRU MIA 2026-12-01", buildFlightStatusSearchQuery(flight))
        val expected = "https://www.google.com/search?q=flight+status+LA+3285+GRU+MIA+2026-12-01" +
            "&skip=s#sbfbu=1&pi=flight%20status%20LA%203285%20GRU%20MIA%202026-12-01"
        assertEquals(expected, buildFlightStatusSearchUrl(flight))
    }

    @Test
    fun `two-letter numeric-suffixed IATA is still separated correctly`() {
        // Airline IATA can include a digit (e.g. "G3", "B6") — removePrefix must
        // still isolate only the flight number suffix, never part of the IATA.
        val flight = flight("B6", "B6945", "JFK", "MCO", "2026-01-05")
        assertEquals("flight status B6 945 JFK MCO 2026-01-05", buildFlightStatusSearchQuery(flight))
    }
}
