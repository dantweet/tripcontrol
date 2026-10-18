package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SettlementEntity

/**
 * AJUSTE ("Gasto por você"): quanto o usuário do app efetivamente gastou na
 * viagem, moeda a moeda — nunca somado/convertido entre moedas diferentes,
 * mesma regra já usada em "Total de despesas registradas". Reaproveita
 * exatamente os mesmos campos já usados por [SettlementRepository]/[SettlementCalculator]
 * (`ExpenseEntity.paidByParticipantId`/`amountMinor`, `SettlementEntity.fromParticipantId`/
 * `toParticipantId`/`amountMinor`/`isPaid`) — nenhuma lógica financeira nova.
 *
 * Fórmula: o que o usuário pagou diretamente pelas despesas + o que ele já
 * pagou de acertos em que era devedor (dinheiro que efetivamente saiu do
 * bolso dele para quitar o que devia) − o que ele já recebeu de acertos em
 * que era credor (dinheiro que voltou pra ele, compensando o que adiantou
 * para os outros). Só acertos marcados como pagos (`isPaid`) entram na
 * conta — um acerto pendente ainda não foi "efetivamente compensado". Uma
 * vez que todos os acertos daquela moeda estiverem pagos, este valor
 * converge matematicamente para a participação (rateio) do usuário nas
 * despesas daquela moeda — o mesmo total que `expense_shares` já representa
 * — sem precisar recalculá-la à parte.
 */
fun userSpendMinor(
    ownerParticipantId: String,
    currency: String,
    expenses: List<ExpenseEntity>,
    settlements: List<SettlementEntity>
): Long {
    val paid = expenses
        .filter { it.currency == currency && it.paidByParticipantId == ownerParticipantId }
        .sumOf { it.amountMinor }
    val settledAsDebtor = settlements
        .filter { it.currency == currency && it.isPaid && it.fromParticipantId == ownerParticipantId }
        .sumOf { it.amountMinor }
    val settledAsCreditor = settlements
        .filter { it.currency == currency && it.isPaid && it.toParticipantId == ownerParticipantId }
        .sumOf { it.amountMinor }
    return paid + settledAsDebtor - settledAsCreditor
}

/**
 * AJUSTE (resumo financeiro em Despesas da Viagem — 4 cards): dois grupos de
 * indicadores com significados distintos, ambos moeda a moeda:
 *
 * A) GASTOS ("Gasto por você"/"Gasto pelos outros") — representam quem
 * efetivamente PAGOU cada despesa (`ExpenseEntity.paidByParticipantId`/
 * `amountMinor`, valor bruto da despesa) — nunca os valores individuais do
 * rateio, nunca o status de pagamento.
 *
 * B) PENDÊNCIAS ("Devem a você"/"Você deve") — representam somente parcelas
 * do rateio (`ExpenseShareEntity`) ainda PENDENTES (`isPaid == false`). Uma
 * parcela marcada como paga deixa de compor esses valores; desmarcá-la a
 * traz de volta. "Devem a você" soma as parcelas de outros participantes em
 * despesas pagas pelo usuário; "Você deve" soma as próprias parcelas do
 * usuário em despesas pagas por outra pessoa.
 */
data class ExpenseSummaryAmounts(
    val totalMinor: Long,
    val yourSpendMinor: Long,
    val othersSpendMinor: Long,
    val owedToYouMinor: Long,
    val youOweMinor: Long
)

fun expenseSummaryAmounts(
    ownerParticipantId: String?,
    currency: String,
    expenses: List<ExpenseEntity>,
    shares: List<ExpenseShareEntity>
): ExpenseSummaryAmounts {
    val currencyExpenses = expenses.filter { it.currency == currency }
    val total = currencyExpenses.sumOf { it.amountMinor }
    if (ownerParticipantId == null) {
        return ExpenseSummaryAmounts(totalMinor = total, yourSpendMinor = 0L, othersSpendMinor = total, owedToYouMinor = 0L, youOweMinor = 0L)
    }
    val yourSpend = currencyExpenses.filter { it.paidByParticipantId == ownerParticipantId }.sumOf { it.amountMinor }
    val othersSpend = currencyExpenses.filter { it.paidByParticipantId != ownerParticipantId }.sumOf { it.amountMinor }
    val sharesByExpense = shares.groupBy { it.expenseId }
    var owedToYou = 0L
    var youOwe = 0L
    currencyExpenses.forEach { expense ->
        val expenseShares = sharesByExpense[expense.id].orEmpty()
        if (expense.paidByParticipantId == ownerParticipantId) {
            owedToYou += expenseShares
                .filter { it.participantId != ownerParticipantId && !it.isPaid }
                .sumOf { it.amountMinor }
        } else {
            youOwe += expenseShares
                .filter { it.participantId == ownerParticipantId && !it.isPaid }
                .sumOf { it.amountMinor }
        }
    }
    return ExpenseSummaryAmounts(
        totalMinor = total,
        yourSpendMinor = yourSpend,
        othersSpendMinor = othersSpend,
        owedToYouMinor = owedToYou,
        youOweMinor = youOwe
    )
}

/**
 * AJUSTE (indicadores de status no resumo financeiro): PUREMENTE visual —
 * nunca altera [ExpenseSummaryAmounts]/os valores de "Devem a você"/"Você
 * deve" exibidos, só decora as caixas já existentes com ✓/!/?. Reaproveita
 * [SettlementEntity.isPaid], sem nenhuma regra financeira nova. Sem acertos
 * calculados ainda (despesas abertas) não há nada "pago" — [PENDING].
 */
enum class PaymentStatus { PAID, PARTIAL, PENDING }

fun paymentStatusFor(settlementsInvolved: List<SettlementEntity>): PaymentStatus {
    if (settlementsInvolved.isEmpty()) return PaymentStatus.PENDING
    val paidCount = settlementsInvolved.count { it.isPaid }
    return when {
        paidCount == settlementsInvolved.size -> PaymentStatus.PAID
        paidCount == 0 -> PaymentStatus.PENDING
        else -> PaymentStatus.PARTIAL
    }
}

/**
 * AJUSTE 7 (separar despesa de status de acerto): mesma lógica de
 * [paymentStatusFor], agora aplicada diretamente sobre os flags `isPaid` das
 * parcelas (ExpenseShareEntity) envolvidas — os acertos deixaram de depender
 * de [SettlementEntity]/"Fechar e calcular despesas", que não é mais
 * recalculado. Nome diferente (em vez de sobrecarga) porque `List<Boolean>` e
 * `List<SettlementEntity>` colidem na JVM após erasure de tipo.
 */
fun paymentStatusForShares(isPaidFlags: List<Boolean>): PaymentStatus {
    if (isPaidFlags.isEmpty()) return PaymentStatus.PENDING
    val paidCount = isPaidFlags.count { it }
    return when {
        paidCount == isPaidFlags.size -> PaymentStatus.PAID
        paidCount == 0 -> PaymentStatus.PENDING
        else -> PaymentStatus.PARTIAL
    }
}
