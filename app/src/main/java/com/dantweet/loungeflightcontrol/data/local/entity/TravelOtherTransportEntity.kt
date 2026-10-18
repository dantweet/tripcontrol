package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(
    tableName = "travel_other_transport",
    foreignKeys = [
        ForeignKey(
            entity = TravelEntity::class,
            parentColumns = ["id"],
            childColumns = ["travelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("travelId")]
)
@Serializable
data class TravelOtherTransportEntity(
    @PrimaryKey val id: String,
    val travelId: String,
    val type: String,
    val company: String,
    val origin: String,
    val destination: String,
    val locator: String? = null,
    val date: String,
    val time: String,
    val directionType: String,
    val createdAt: Long,
    /** "HH:mm", optional. Null for records saved before this field existed. */
    val arrivalTime: String? = null,
    /** "OTHER" (Outro Transporte) or "OWN" (Meios Próprios) — default keeps every
     *  pre-existing row classified as "Outro Transporte". */
    val category: String = "OTHER",
    /** Free-text notes, only collected for "Meios Próprios" (category "OWN"). */
    val notes: String? = null,
    // AJUSTE (Valor Pago + Código de Confirmação): campos novos, opcionais,
    // exibidos abaixo dos horários — distintos de [locator] (que já existia,
    // ao lado da Data), preservado como estava.
    val paidAmountMinor: Long? = null,
    val paidCurrency: String? = null,
    val confirmationCode: String? = null,
    // AJUSTE (vínculo Valor Pago → Despesas): ver TravelLodgingEntity.linkedExpenseId.
    val linkedExpenseId: String? = null
)
