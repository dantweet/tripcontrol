package com.dantweet.loungeflightcontrol.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * AJUSTE (easter egg dias da viagem): pure inclusive date-math, plain JUnit —
 * same precedent as FileSizeFormatterTest, no Android dependency to justify
 * Robolectric here.
 */
class TripDurationTest {

    @Test
    fun `20-22 November is 3 days, inclusive of both ends, per the exact example`() {
        assertEquals(3L, tripDurationInDays("2026-11-20", "2026-11-22"))
    }

    @Test
    fun `a single-day trip is 1 day`() {
        assertEquals(1L, tripDurationInDays("2026-11-20", "2026-11-20"))
    }

    @Test
    fun `a two-day trip is 2 days`() {
        assertEquals(2L, tripDurationInDays("2026-11-20", "2026-11-21"))
    }

    @Test
    fun `a trip crossing a month boundary counts correctly`() {
        assertEquals(4L, tripDurationInDays("2026-11-29", "2026-12-02"))
    }

    @Test
    fun `a trip crossing a year boundary counts correctly`() {
        assertEquals(3L, tripDurationInDays("2026-12-31", "2027-01-02"))
    }

    @Test
    fun `an unparseable date falls back to 1 day instead of crashing`() {
        assertEquals(1L, tripDurationInDays("not-a-date", "2026-11-22"))
    }

    // ── AJUSTE (easter egg: dias e noites) ────────────────────────────

    @Test
    fun `a single-day trip has 0 nights`() {
        assertEquals(0L, tripDurationInNights("2026-11-20", "2026-11-20"))
    }

    @Test
    fun `a two-day trip has 1 night`() {
        assertEquals(1L, tripDurationInNights("2026-11-20", "2026-11-21"))
    }

    @Test
    fun `20-22 November is 2 nights, per the exact example`() {
        assertEquals(2L, tripDurationInNights("2026-11-20", "2026-11-22"))
    }

    @Test
    fun `20-23 November is 3 nights, per the exact example`() {
        assertEquals(3L, tripDurationInNights("2026-11-20", "2026-11-23"))
    }

    @Test
    fun `nights is always exactly days minus one`() {
        val days = tripDurationInDays("2026-11-29", "2026-12-02")
        val nights = tripDurationInNights("2026-11-29", "2026-12-02")
        assertEquals(days - 1, nights)
    }

    @Test
    fun `an unparseable date falls back to 0 nights instead of crashing`() {
        assertEquals(0L, tripDurationInNights("not-a-date", "2026-11-22"))
    }
}
