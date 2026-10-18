package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity

/**
 * AJUSTE (tela "Ver Resumo"): "Quanto de cada despesa da viagem compete a
 * cada participante" — a soma BRUTA de todas as parcelas (`ExpenseShareEntity`)
 * de um participante, em TODAS as despesas da viagem, deliberadamente
 * IGNORANDO `isPaid`. Não é quanto a pessoa pagou, nem quanto ela deve, nem
 * quanto lhe devem — só a participação dela no rateio. Nunca soma entre
 * moedas diferentes.
 */
data class ParticipantExpenseDetail(
    val description: String,
    val date: String,
    val amountMinor: Long
)

data class ParticipantSummary(
    val participantId: String,
    val participantName: String,
    /** Ordenado por código de moeda; sempre ao menos 1 entrada (0 quando o
     *  participante não tem nenhuma parcela em nenhuma despesa). */
    val totalsByCurrency: List<Pair<String, Long>>,
    /** Chave = código da moeda — só existe entrada aqui para moedas com pelo
     *  menos uma despesa; nunca mistura despesas de moedas diferentes. */
    val detailsByCurrency: Map<String, List<ParticipantExpenseDetail>>
)

fun buildParticipantSummaries(
    participants: List<TripParticipantEntity>,
    expenses: List<ExpenseEntity>,
    shares: List<ExpenseShareEntity>,
    defaultCurrencyCode: String
): List<ParticipantSummary> {
    val expensesById = expenses.associateBy { it.id }
    val sharesByParticipant = shares.groupBy { it.participantId }
    return participants.map { participant ->
        val detailsByCurrency = linkedMapOf<String, MutableList<ParticipantExpenseDetail>>()
        sharesByParticipant[participant.id].orEmpty().forEach { share ->
            val expense = expensesById[share.expenseId] ?: return@forEach
            detailsByCurrency.getOrPut(expense.currency) { mutableListOf() }
                .add(ParticipantExpenseDetail(expense.description, expense.date, share.amountMinor))
        }
        val totals = if (detailsByCurrency.isEmpty()) {
            listOf(defaultCurrencyCode to 0L)
        } else {
            detailsByCurrency.toSortedMap().map { (code, details) -> code to details.sumOf { it.amountMinor } }
        }
        ParticipantSummary(
            participantId = participant.id,
            participantName = participant.name,
            totalsByCurrency = totals,
            detailsByCurrency = detailsByCurrency.mapValues { (_, details) -> details.sortedBy { it.date } }
        )
    }
}
