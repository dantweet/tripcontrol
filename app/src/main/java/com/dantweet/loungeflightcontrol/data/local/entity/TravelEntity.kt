package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "travels")
@Serializable
data class TravelEntity(
    @PrimaryKey val id: String,
    val name: String? = null,
    val destinationCity: String,
    val stateCountry: String? = null,
    // Structured location, populated only when destinationCity/stateCountry came
    // from the city picker (or the one-time legacy-match backfill) — null means
    // unstructured free text or no destination set. See migration 28->29.
    val destinationState: String? = null,
    val destinationCountryCode: String? = null,
    val startDate: String,
    val endDate: String,
    val description: String? = null,
    val createdAt: Long,
    /** Comma-separated `TravelCategory` enum names — see `String.toTravelCategories()`. */
    val categories: String = ""
)
