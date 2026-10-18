package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(
    tableName = "travel_lodging",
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
data class TravelLodgingEntity(
    @PrimaryKey val id: String,
    val travelId: String,
    val type: String,
    val name: String,
    val checkInDate: String,
    val checkOutDate: String,
    val checkInTime: String = "12:00",
    val checkOutTime: String = "12:00",
    val reservationCode: String? = null,
    val observations: String? = null,
    // AJUSTE (Valor Pago): opcional, mesmo componente financeiro/moeda do
    // módulo de Despesas (ExpenseCurrency.code) — independente de qualquer
    // despesa eventualmente criada a partir dele.
    val paidAmountMinor: Long? = null,
    val paidCurrency: String? = null,
    // AJUSTE (vínculo Valor Pago → Despesas): id da despesa criada a partir
    // deste registro, se houver — permite que uma edição futura ofereça
    // "atualizar a despesa vinculada" em vez de criar uma nova. Sem FK (mesma
    // convenção de paidByParticipantId em ExpenseEntity): se a despesa for
    // excluída depois, o vínculo fica só órfão, sem quebrar nada.
    val linkedExpenseId: String? = null,
    val createdAt: Long,
    /** Pre-filled from the parent Travel's primary destination on add, editable. */
    val city: String? = null,
    val stateCountry: String? = null,
    // Structured location, populated only when city/stateCountry came from the
    // city picker (or the legacy-match backfill) — see TravelEntity.destinationState.
    val state: String? = null,
    val countryCode: String? = null
)
