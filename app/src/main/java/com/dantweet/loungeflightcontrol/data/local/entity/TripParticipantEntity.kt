package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * A traveler on a specific trip — never a global "person" record. The same
 * human on two different trips is two independent rows with different ids;
 * the app never tries to reconcile them (see AJUSTE Viajantes).
 *
 * [isOwner] is the stable, name-independent identifier of "the app's own
 * user" (the person behind [com.dantweet.loungeflightcontrol.data.preferences.UserPreferences.nomeUsuario])
 * on this trip — never the name, which can change. Exactly one owner row
 * exists per trip, it is never removable (see TripParticipantDao.deleteById's
 * `AND isOwner = 0` guard), and every trip always has at least this one row.
 */
@Entity(
    tableName = "trip_participants",
    foreignKeys = [
        ForeignKey(
            entity = TravelEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tripId")]
)
@Serializable
data class TripParticipantEntity(
    @PrimaryKey val id: String,
    val tripId: String,
    val name: String,
    val isOwner: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
