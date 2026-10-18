package com.dantweet.loungeflightcontrol.domain.util

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Inclusive day count of a trip — counts both the first and last day (e.g.
 * 20/11 -> 22/11 = 3 days: 20, 21 and 22). Used exclusively by the "3 toques
 * no nome da viagem" easter egg (`TravelDetailScreen.kt`) — every other
 * days-related calculation in the app (e.g. "N dias até o voo") keeps its
 * own existing, exclusive rule and is untouched by this function.
 */
fun tripDurationInDays(startDate: String, endDate: String): Long =
    runCatching {
        ChronoUnit.DAYS.between(LocalDate.parse(startDate), LocalDate.parse(endDate)) + 1
    }.getOrDefault(1L)

/**
 * AJUSTE (Easter egg: dias e noites): number of date rollovers within the
 * trip — exclusively date-based (no time-of-day involved), same concept as
 * [tripDurationInDays] minus one (e.g. 20/11 -> 22/11 = 2 nights: the 20->21
 * and 21->22 rollovers). Used only by the same "3 toques no nome da viagem"
 * easter egg.
 */
fun tripDurationInNights(startDate: String, endDate: String): Long =
    runCatching {
        ChronoUnit.DAYS.between(LocalDate.parse(startDate), LocalDate.parse(endDate))
    }.getOrDefault(0L)
