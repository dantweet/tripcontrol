package com.dantweet.loungeflightcontrol.domain.usecase

/**
 * Turns per-person "total paid" / "total owed" (already summed for ONE
 * currency — callers must group by currency themselves, settlements never mix
 * or convert currencies) into concrete debtor→creditor obligations.
 *
 * Deliberately NOT a minimum-transaction-count optimizer (AJUSTE 30 — "não
 * otimizar acertos"): debtors and creditors are each sorted alphabetically by
 * name (a stable, arbitrary-but-deterministic order — not by balance
 * magnitude, which is what a real optimizer would do) and matched with a
 * straightforward two-pointer sweep, settling the smaller of the two
 * outstanding amounts at each step until every balance reaches zero.
 */
object SettlementCalculator {

    data class PersonTotal(val participantId: String, val name: String, val amountMinor: Long)

    data class SettlementDraft(
        val fromParticipantId: String,
        val fromName: String,
        val toParticipantId: String,
        val toName: String,
        val amountMinor: Long
    )

    /**
     * [paidTotals]/[owedTotals]: participantId -> (name, total), already
     * restricted to a single currency. A person absent from one map is
     * treated as 0 for that side (e.g. someone who only paid, never owed, or
     * vice versa). A person whose net balance is exactly 0 never appears in
     * the result — this is also what guarantees no self-settlement is ever
     * produced (AJUSTE 31): a balance can't be simultaneously positive and
     * negative for the same person.
     */
    fun calculate(
        paidTotals: Map<String, Pair<String, Long>>,
        owedTotals: Map<String, Pair<String, Long>>
    ): List<SettlementDraft> {
        val ids = (paidTotals.keys + owedTotals.keys).distinct()
        val balances = ids.mapNotNull { id ->
            val name = paidTotals[id]?.first ?: owedTotals[id]?.first ?: return@mapNotNull null
            val paid = paidTotals[id]?.second ?: 0L
            val owed = owedTotals[id]?.second ?: 0L
            val net = paid - owed
            if (net == 0L) null else PersonTotal(id, name, net)
        }

        val creditors = balances.filter { it.amountMinor > 0L }
            .sortedBy { it.name.lowercase() }
            .toMutableList()
        val debtors = balances.filter { it.amountMinor < 0L }
            .sortedBy { it.name.lowercase() }
            .map { it.copy(amountMinor = -it.amountMinor) }
            .toMutableList()

        val result = mutableListOf<SettlementDraft>()
        var ci = 0
        var di = 0
        while (ci < creditors.size && di < debtors.size) {
            val creditor = creditors[ci]
            val debtor = debtors[di]
            val amount = minOf(creditor.amountMinor, debtor.amountMinor)
            if (amount > 0L) {
                result += SettlementDraft(
                    fromParticipantId = debtor.participantId,
                    fromName = debtor.name,
                    toParticipantId = creditor.participantId,
                    toName = creditor.name,
                    amountMinor = amount
                )
            }
            creditors[ci] = creditor.copy(amountMinor = creditor.amountMinor - amount)
            debtors[di] = debtor.copy(amountMinor = debtor.amountMinor - amount)
            if (creditors[ci].amountMinor == 0L) ci++
            if (debtors[di].amountMinor == 0L) di++
        }
        return result
    }
}
