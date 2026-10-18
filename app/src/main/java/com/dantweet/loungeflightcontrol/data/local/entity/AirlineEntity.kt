package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "airlines")
@Serializable
data class AirlineEntity(
    @PrimaryKey val iata: String,
    val name: String,
    val checkinNacionalHours: Int,
    val checkinInternacionalHours: Int,
    val isCustom: Boolean = false,
    val sortOrder: Int = 999,
    val checkinUrl: String? = null
)
