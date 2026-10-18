package com.dantweet.loungeflightcontrol.data.repository

import androidx.room.withTransaction
import com.dantweet.loungeflightcontrol.data.local.dao.ExpenseDao
import com.dantweet.loungeflightcontrol.data.local.dao.ExpenseShareDao
import com.dantweet.loungeflightcontrol.data.local.dao.SettlementDao
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExpenseRepository @Inject constructor(
    private val db: AppDatabase,
    private val expenseDao: ExpenseDao,
    private val expenseShareDao: ExpenseShareDao,
    private val settlementDao: SettlementDao
) {

    fun getByTrip(tripId: String): Flow<List<ExpenseEntity>> = expenseDao.getByTrip(tripId)

    suspend fun getByTripList(tripId: String): List<ExpenseEntity> = expenseDao.getByTripList(tripId)

    suspend fun getById(id: String): ExpenseEntity? = expenseDao.getById(id)

    fun getByIdFlow(id: String): Flow<ExpenseEntity?> = expenseDao.getByIdFlow(id)

    fun getSharesByExpense(expenseId: String): Flow<List<ExpenseShareEntity>> = expenseShareDao.getByExpense(expenseId)

    suspend fun getSharesByExpenseList(expenseId: String): List<ExpenseShareEntity> = expenseShareDao.getByExpenseList(expenseId)

    fun getSharesByTrip(tripId: String): Flow<List<ExpenseShareEntity>> = expenseShareDao.getByTripFlow(tripId)

    /** AJUSTE 7 (separar despesa de status de acerto): marca/desmarca uma
     *  parcela específica de uma despesa como paga — a despesa em si e as
     *  demais parcelas não são afetadas. */
    suspend fun setSharePaid(shareId: String, isPaid: Boolean) = expenseShareDao.setPaid(shareId, isPaid)

    /** AJUSTE (Quitar Despesas em Lote): quita de uma vez todas as parcelas
     *  pendentes de um agrupamento devedor+credor+moeda — visão agregada sobre
     *  ExpenseShareEntity já existente, sem nova entidade de banco de dados. */
    suspend fun markGroupPaid(tripId: String, debtorId: String, creditorId: String, currency: String) =
        expenseShareDao.markGroupPaid(tripId, debtorId, creditorId, currency)

    /**
     * AJUSTE 22/37: persiste a despesa e o rateio resolvido em uma única
     * transação e, se a viagem já tiver acertos calculados, marca todos como
     * Não pago — nunca só o afetado (regra absoluta da etapa de Acertos).
     */
    suspend fun save(expense: ExpenseEntity, shares: List<ExpenseShareEntity>) {
        db.withTransaction {
            if (expenseDao.getById(expense.id) != null) {
                expenseDao.update(expense)
            } else {
                expenseDao.insert(expense)
            }
            expenseShareDao.deleteByExpense(expense.id)
            expenseShareDao.insertAll(shares)
            settlementDao.resetAllUnpaid(expense.tripId)
        }
    }

    suspend fun delete(id: String) {
        val expense = expenseDao.getById(id) ?: return
        db.withTransaction {
            // expense_shares is FK CASCADE on expenses.id — removed automatically.
            expenseDao.deleteById(id)
            settlementDao.resetAllUnpaid(expense.tripId)
        }
    }

    suspend fun getAllList(): List<ExpenseEntity> = expenseDao.getAllList()

    suspend fun clear() {
        expenseShareDao.clear()
        expenseDao.clear()
    }
}
