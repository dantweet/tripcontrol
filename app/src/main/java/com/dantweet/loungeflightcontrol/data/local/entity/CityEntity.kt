package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Closed, curated reference set of cities (IBGE for Brazil + GeoNames for the
 * rest of the world — see `cities.json`'s attribution). Immutable at runtime:
 * users can only pick a row here, never create/edit one, so unlike
 * [SalaVipEntity]/[AirlineEntity] this table has no `isCustom` origin concept.
 */
@Entity(
    tableName = "cities",
    indices = [Index("searchKey")]
)
data class CityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val city: String,
    val state: String,
    val country: String,
    val countryCode: String,
    // Lowercased, diacritic-stripped `city` — precomputed at seed time so
    // every search query only needs the same normalization, not a per-row
    // computation at query time. See String.normalizeForSearch().
    val searchKey: String
)
