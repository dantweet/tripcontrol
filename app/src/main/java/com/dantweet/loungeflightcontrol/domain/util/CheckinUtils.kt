package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Single source of truth for "check-in is open" — reused by "Meus Voos Ativos"
 * (FlightsScreen) and the Home "Próximo Voo" card, so both respect the same
 * per-airline domestic/international check-in window.
 *
 * Closes automatically 1h before departure — past that point check-in is no
 * longer useful (the counter/kiosk window has effectively passed), so the
 * button stops being shown regardless of the airline's opening hours.
 */
fun isCheckinOpen(flight: FlightEntity, airline: AirlineEntity): Boolean {
    val date = runCatching { LocalDate.parse(flight.date) }.getOrNull() ?: return false
    val time = runCatching { LocalTime.parse(flight.departureTimeLocal) }.getOrNull() ?: return false
    val departureMillis = LocalDateTime.of(date, time)
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    val checkinHours = if (flight.isInternational) airline.checkinInternacionalHours else airline.checkinNacionalHours
    val checkinOpenMillis = departureMillis - checkinHours * 3_600_000L
    val checkinClosesMillis = departureMillis - 3_600_000L
    val now = System.currentTimeMillis()
    return now >= checkinOpenMillis && now < checkinClosesMillis
}
