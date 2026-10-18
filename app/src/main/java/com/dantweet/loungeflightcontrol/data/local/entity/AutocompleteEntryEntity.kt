package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import kotlinx.serialization.Serializable

/**
 * Shared suggestion history for free-text fields (city, lodging name, car
 * rental agency, other-transport company, etc.). [category] namespaces the
 * history per field type (see `AutocompleteCategory`) so suggestions never
 * leak across unrelated fields. Primary key is (category, normalizedValue)
 * so re-using an existing value just bumps [updatedAt] instead of creating a
 * duplicate row — dedupe is enforced by the schema itself.
 */
@Entity(tableName = "autocomplete_entries", primaryKeys = ["category", "normalizedValue"])
@Serializable
data class AutocompleteEntryEntity(
    val category: String,
    val normalizedValue: String,
    val value: String,
    val updatedAt: Long
)
