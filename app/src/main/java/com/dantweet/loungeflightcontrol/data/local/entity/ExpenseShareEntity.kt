package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * One participant's concrete share of one [ExpenseEntity] — always the
 * RESOLVED set (see AJUSTE 15 "regra histórica do Todos"): selecting "Todos"
 * or leaving the split empty (100% to the payer) is resolved into explicit
 * rows at save time, never stored as an abstract rule, so a later change to
 * the trip's participant list never alters an old expense's rateio.
 *
 * [participantId] has no FK to `trip_participants`, same reasoning as
 * [ExpenseEntity.paidByParticipantId] — [participantName] is the snapshot
 * that keeps the name displayable after the participant is removed.
 */
@Entity(
    tableName = "expense_shares",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("expenseId")]
)
@Serializable
data class ExpenseShareEntity(
    @PrimaryKey val id: String,
    val expenseId: String,
    val participantId: String,
    val participantName: String,
    val amountMinor: Long,
    // AJUSTE 7 (separar despesa de status de acerto): status de pagamento
    // DESTA parcela especificamente — independente de qualquer outra despesa
    // da viagem. Editar a despesa (ExpenseRepository.save reinsere as shares)
    // volta a parcela para "pendente", já que um rateio alterado não pode
    // presumir que o pagamento anterior ainda corresponde ao valor novo.
    val isPaid: Boolean = false
)
