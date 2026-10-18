package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "sala_programa",
    primaryKeys = ["salaVipId", "programaId"],
    foreignKeys = [
        ForeignKey(
            entity = SalaVipEntity::class,
            parentColumns = ["id"],
            childColumns = ["salaVipId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("salaVipId"), Index("programaId")]
)
data class SalaVipProgramaCrossRef(
    val salaVipId: String,
    val programaId: String
)
