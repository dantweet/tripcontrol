package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "amenities",
    foreignKeys = [
        ForeignKey(
            entity = SalaVipEntity::class,
            parentColumns = ["id"],
            childColumns = ["salaVipId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("salaVipId"), Index(value = ["salaVipId", "tipo"], unique = true)]
)
data class AmenityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salaVipId: String,
    val tipo: String
)
