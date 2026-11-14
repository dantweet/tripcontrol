package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * The LINK between a trip and a person of the global registry
 * ([PersonEntity], via [personId]). Its own [id] is the historical participant
 * identity that Despesas references (`paidByParticipantId`/`participantId`) —
 * it is never rewritten, so old expenses keep resolving after the Cadastro
 * Global de Pessoas was introduced. [name] mirrors the person's current name
 * (the link's display name; expense snapshots are separate and never change).
 *
 * [personId] is null only for legacy rows that could not be linked (blank name,
 * or a second row of the same person in the same trip) — they stay untouched so
 * old expenses keep their participant, but they are ignored by statistics.
 * (tripId, personId) is unique: a person appears at most once per trip.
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
    indices = [Index("tripId"), Index(value = ["tripId", "personId"], unique = true)]
)
@Serializable
data class TripParticipantEntity(
    @PrimaryKey val id: String,
    val tripId: String,
    val name: String,
    val isOwner: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val personId: String? = null
)
