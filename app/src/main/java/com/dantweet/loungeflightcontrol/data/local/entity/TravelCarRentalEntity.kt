package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(
    tableName = "travel_car_rental",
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
data class TravelCarRentalEntity(
    @PrimaryKey val id: String,
    val travelId: String,
    val agency: String,
    val pickupDate: String,
    val pickupTime: String,
    val returnDate: String,
    val returnTime: String,
    val confirmationCode: String? = null,
    val createdAt: Long,
    // AJUSTE (Valor Pago): opcional, mesmo componente financeiro/moeda do
    // módulo de Despesas (ExpenseCurrency.code) — independente de qualquer
    // despesa eventualmente criada a partir dele.
    val paidAmountMinor: Long? = null,
    val paidCurrency: String? = null,
    // AJUSTE (vínculo Valor Pago → Despesas): ver TravelLodgingEntity.linkedExpenseId.
    val linkedExpenseId: String? = null
)
