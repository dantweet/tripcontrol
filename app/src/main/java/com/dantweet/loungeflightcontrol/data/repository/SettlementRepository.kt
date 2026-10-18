package com.dantweet.loungeflightcontrol.data.repository

import androidx.room.withTransaction
import com.dantweet.loungeflightcontrol.data.local.dao.ExpenseClosureDao
import com.dantweet.loungeflightcontrol.data.local.dao.ExpenseDao
import com.dantweet.loungeflightcontrol.data.local.dao.ExpenseShareDao
import com.dantweet.loungeflightcontrol.data.local.dao.SettlementDao
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseClosureEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SettlementEntity
import com.dantweet.loungeflightcontrol.domain.usecase.SettlementCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettlementRepository @Inject constructor(
    private val db: AppDatabase,
    private val settlementDao: SettlementDao,
    private val closureDao: ExpenseClosureDao,
    private val expenseDao: ExpenseDao,
    private val expenseShareDao: ExpenseShareDao
) {

    fun getByTrip(tripId: String): Flow<List<SettlementEntity>> = settlementDao.getByTrip(tripId)

    /** Absence of a row means "aberta" — true for every trip that predates this feature. */
    fun isClosed(tripId: String): Flow<Boolean> = closureDao.getByTrip(tripId).map { it?.isClosed == true }

    suspend fun setPaid(id: String, isPaid: Boolean) = settlementDao.setPaid(id, isPaid)

    /**
     * AJUSTE 27/28/29/30/31/32: calcula os saldos de CADA moeda separadamente
     * (nunca soma/converte entre moedas), gera os acertos diretamente a partir
     * dos saldos (ver [SettlementCalculator] — sem otimização do número de
     * transferências), substitui o conjunto anterior de acertos da viagem e
     * marca as despesas como fechadas.
     */
    suspend fun closeAndCalculate(tripId: String) {
        db.withTransaction {
            val expenses = expenseDao.getByTripList(tripId)
            val sharesByExpense = expenseShareDao.getByTripList(tripId).groupBy { it.expenseId }

            val newSettlements = expenses.groupBy { it.currency }.flatMap { (currency, currencyExpenses) ->
                val paidTotals = mutableMapOf<String, Pair<String, Long>>()
                currencyExpenses.forEach { expense ->
                    val (name, total) = paidTotals[expense.paidByParticipantId] ?: (expense.paidByName to 0L)
                    paidTotals[expense.paidByParticipantId] = name to (total + expense.amountMinor)
                }
                val owedTotals = mutableMapOf<String, Pair<String, Long>>()
                currencyExpenses.forEach { expense ->
                    sharesByExpense[expense.id].orEmpty().forEach { share ->
                        val (name, total) = owedTotals[share.participantId] ?: (share.participantName to 0L)
                        owedTotals[share.participantId] = name to (total + share.amountMinor)
                    }
                }
                SettlementCalculator.calculate(paidTotals, owedTotals).map { draft ->
                    SettlementEntity(
                        id = UUID.randomUUID().toString(),
                        tripId = tripId,
                        currency = currency,
                        fromParticipantId = draft.fromParticipantId,
                        fromName = draft.fromName,
                        toParticipantId = draft.toParticipantId,
                        toName = draft.toName,
                        amountMinor = draft.amountMinor
                    )
                }
            }

            settlementDao.deleteByTrip(tripId)
            settlementDao.insertAll(newSettlements)
            closureDao.upsert(ExpenseClosureEntity(tripId = tripId, isClosed = true, closedAt = System.currentTimeMillis()))
        }
    }

    /** AJUSTE 38: reabre para edição — a viagem e os acertos já calculados permanecem intactos. */
    suspend fun reopen(tripId: String) {
        closureDao.upsert(ExpenseClosureEntity(tripId = tripId, isClosed = false, closedAt = null))
    }

    suspend fun getAllList(): List<SettlementEntity> = settlementDao.getAllList()

    suspend fun clear() {
        settlementDao.clear()
        closureDao.clear()
    }
}
