package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Per-trip open/closed state for the Despesas module — absence of a row means
 * "open" (the default for every trip, including ones that predate this
 * feature). A row only exists once the trip's despesas have been closed at
 * least once via "Fechar e calcular despesas".
 */
@Entity(
    tableName = "expense_closures",
    foreignKeys = [
        ForeignKey(
            entity = TravelEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class ExpenseClosureEntity(
    @PrimaryKey val tripId: String,
    val isClosed: Boolean = false,
    val closedAt: Long? = null
)
