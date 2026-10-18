package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity

/**
 * AJUSTE (Quitar Despesas em Lote): consolida todas as parcelas pendentes
 * (`isPaid = false`) por devedor + credor + moeda. O credor é sempre
 * [ExpenseEntity.paidByParticipantId]; o devedor é [ExpenseShareEntity.participantId].
 * Usa os valores individuais de cada share — nunca o total da despesa.
 * Moedas diferentes nunca são combinadas. A própria parcela do pagador nunca
 * gera um agrupamento (pessoa não pode dever a si mesma).
 */
data class PendingSettlementGroup(
    val debtorId: String,
    val debtorName: String,
    val creditorId: String,
    val creditorName: String,
    val currencyCode: String,
    val totalMinor: Long
)

fun buildPendingSettlementGroups(
    expenses: List<ExpenseEntity>,
    shares: List<ExpenseShareEntity>
): List<PendingSettlementGroup> {
    val expensesById = expenses.associateBy { it.id }
    data class Key(val debtorId: String, val creditorId: String, val currency: String)

    val totals = linkedMapOf<Key, Long>()
    val debtorNames = mutableMapOf<String, String>()
    val creditorNames = mutableMapOf<String, String>()

    shares.forEach { share ->
        if (share.isPaid) return@forEach
        val expense = expensesById[share.expenseId] ?: return@forEach
        val creditorId = expense.paidByParticipantId
        // Regra do pagador: a própria parcela dele já nasce/permanece paga —
        // esta checagem é só uma rede de segurança contra dados legados.
        if (share.participantId == creditorId) return@forEach

        val key = Key(share.participantId, creditorId, expense.currency)
        totals[key] = (totals[key] ?: 0L) + share.amountMinor
        debtorNames.putIfAbsent(share.participantId, share.participantName)
        creditorNames.putIfAbsent(creditorId, expense.paidByName)
    }

    return totals.entries
        .map { (key, total) ->
            PendingSettlementGroup(
                debtorId = key.debtorId,
                debtorName = debtorNames[key.debtorId] ?: key.debtorId,
                creditorId = key.creditorId,
                creditorName = creditorNames[key.creditorId] ?: key.creditorId,
                currencyCode = key.currency,
                totalMinor = total
            )
        }
        .sortedWith(compareBy({ it.debtorName }, { it.creditorName }, { it.currencyCode }))
}
