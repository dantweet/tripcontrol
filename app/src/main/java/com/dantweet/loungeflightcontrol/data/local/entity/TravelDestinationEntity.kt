package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Additional destinations for a [TravelEntity], beyond its own primary
 * destinationCity/stateCountry fields (kept as "destination 1" for backward
 * compatibility). Rows here are always optional/additive.
 */
@Entity(
    tableName = "travel_destination",
    foreignKeys = [ForeignKey(entity = TravelEntity::class, parentColumns = ["id"], childColumns = ["travelId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("travelId")]
)
@Serializable
data class TravelDestinationEntity(
    @PrimaryKey val id: String,
    val travelId: String,
    val city: String,
    val stateCountry: String? = null,
    // Structured location, populated only when city/stateCountry came from the
    // city picker (or the legacy-match backfill) — see TravelEntity.destinationState.
    val state: String? = null,
    val countryCode: String? = null,
    val order: Int = 0
)
