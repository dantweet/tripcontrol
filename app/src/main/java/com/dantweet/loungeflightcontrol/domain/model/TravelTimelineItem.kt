package com.dantweet.loungeflightcontrol.domain.model

import com.dantweet.loungeflightcontrol.data.local.entity.TravelCarRentalEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelLodgingEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelOtherTransportEntity
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightWithAirline

/**
 * One row in a trip's chronological timeline. Lodging and car rental each
 * expand into two rows (check-in/check-out, pickup/return).
 */
sealed class TravelTimelineItem {
    abstract val date: String
    abstract val sortKey: String
    abstract val sourceId: String

    data class FlightItem(val flightWithAirline: FlightWithAirline) : TravelTimelineItem() {
        override val date get() = flightWithAirline.flight.date
        override val sortKey get() = flightWithAirline.flight.departureTimeLocal
        override val sourceId get() = flightWithAirline.flight.id
    }

    data class TransportItem(val transport: TravelOtherTransportEntity) : TravelTimelineItem() {
        override val date get() = transport.date
        override val sortKey get() = transport.time
        override val sourceId get() = transport.id
    }

    data class LodgingCheckIn(val lodging: TravelLodgingEntity) : TravelTimelineItem() {
        override val date get() = lodging.checkInDate
        override val sortKey get() = lodging.checkInTime
        override val sourceId get() = "${lodging.id}_checkin"
    }

    data class LodgingCheckOut(val lodging: TravelLodgingEntity) : TravelTimelineItem() {
        override val date get() = lodging.checkOutDate
        override val sortKey get() = lodging.checkOutTime
        override val sourceId get() = "${lodging.id}_checkout"
    }

    data class CarPickup(val rental: TravelCarRentalEntity) : TravelTimelineItem() {
        override val date get() = rental.pickupDate
        override val sortKey get() = rental.pickupTime
        override val sourceId get() = "${rental.id}_pickup"
    }

    data class CarReturn(val rental: TravelCarRentalEntity) : TravelTimelineItem() {
        override val date get() = rental.returnDate
        override val sortKey get() = rental.returnTime
        override val sourceId get() = "${rental.id}_return"
    }
}

data class TravelTimelineDay(
    val date: String,
    val items: List<TravelTimelineItem>
)

fun buildTravelTimeline(
    flights: List<FlightWithAirline>,
    transports: List<TravelOtherTransportEntity>,
    lodgings: List<TravelLodgingEntity>,
    carRentals: List<TravelCarRentalEntity>
): List<TravelTimelineDay> {
    val items = mutableListOf<TravelTimelineItem>()
    flights.forEach { items += TravelTimelineItem.FlightItem(it) }
    transports.forEach { items += TravelTimelineItem.TransportItem(it) }
    lodgings.forEach {
        items += TravelTimelineItem.LodgingCheckIn(it)
        items += TravelTimelineItem.LodgingCheckOut(it)
    }
    carRentals.forEach {
        items += TravelTimelineItem.CarPickup(it)
        items += TravelTimelineItem.CarReturn(it)
    }
    return items
        .sortedWith(compareBy({ it.date }, { it.sortKey }))
        .groupBy { it.date }
        .map { (date, dayItems) -> TravelTimelineDay(date, dayItems) }
}
