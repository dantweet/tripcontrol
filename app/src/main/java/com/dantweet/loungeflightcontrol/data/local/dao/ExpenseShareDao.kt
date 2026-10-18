package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseShareDao {

    @Query("SELECT * FROM expense_shares WHERE expenseId = :expenseId")
    fun getByExpense(expenseId: String): Flow<List<ExpenseShareEntity>>

    @Query("SELECT * FROM expense_shares WHERE expenseId = :expenseId")
    suspend fun getByExpenseList(expenseId: String): List<ExpenseShareEntity>

    @Query("SELECT es.* FROM expense_shares es INNER JOIN expenses e ON es.expenseId = e.id WHERE e.tripId = :tripId")
    suspend fun getByTripList(tripId: String): List<ExpenseShareEntity>

    @Query("SELECT es.* FROM expense_shares es INNER JOIN expenses e ON es.expenseId = e.id WHERE e.tripId = :tripId")
    fun getByTripFlow(tripId: String): Flow<List<ExpenseShareEntity>>

    @Query("SELECT * FROM expense_shares")
    suspend fun getAllList(): List<ExpenseShareEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ExpenseShareEntity>)

    // AJUSTE 7 (separar despesa de status de acerto): marca/desmarca UMA
    // parcela específica como paga — nunca afeta outras parcelas da mesma
    // despesa nem de outras despesas.
    @Query("UPDATE expense_shares SET isPaid = :isPaid WHERE id = :id")
    suspend fun setPaid(id: String, isPaid: Boolean)

    // AJUSTE (Quitar Despesas em Lote): marca como paga toda parcela pendente
    // de um agrupamento específico devedor+credor+moeda — nunca afeta shares
    // já pagas, de outro devedor/credor, de outra moeda, ou de outra viagem.
    @Query(
        """
        UPDATE expense_shares
        SET isPaid = 1
        WHERE isPaid = 0
          AND participantId = :debtorId
          AND expenseId IN (
            SELECT id FROM expenses
            WHERE tripId = :tripId AND paidByParticipantId = :creditorId AND currency = :currency
          )
        """
    )
    suspend fun markGroupPaid(tripId: String, debtorId: String, creditorId: String, currency: String)

    @Query("DELETE FROM expense_shares WHERE expenseId = :expenseId")
    suspend fun deleteByExpense(expenseId: String)

    @Query("DELETE FROM expense_shares")
    suspend fun clear()
}
