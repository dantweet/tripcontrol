package com.dantweet.loungeflightcontrol.ui.screens.expenses

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.usecase.PaymentStatus
import com.dantweet.loungeflightcontrol.domain.usecase.buildParticipantSummaries
import com.dantweet.loungeflightcontrol.domain.usecase.expenseSummaryAmounts
import com.dantweet.loungeflightcontrol.domain.usecase.paymentStatusForShares
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// AJUSTE (seletor de ordenação das despesas): puramente de apresentação —
// nunca afeta a ordem de armazenamento (ExpenseDao.getByTrip continua
// "ORDER BY date DESC, createdAt DESC"). REGISTRATION preserva exatamente a
// ordem já existente (mais recentes primeiro); ALPHABETICAL reordena a lista
// em memória por ExpenseEntity.description. AJUSTE (ordenação por Valor):
// VALUE_DESC/VALUE_ASC reordenam por ExpenseEntity.amountMinor (o valor
// monetário efetivo, nunca o texto formatado exibido no card).
enum class ExpenseSortMode { REGISTRATION, ALPHABETICAL, VALUE_DESC, VALUE_ASC }

/** One card in the Despesas list — the expense plus the full names of who it's split between. */
data class ExpenseListItem(
    val expense: ExpenseEntity,
    val participantNames: List<String>,
    // AJUSTE (exibição de "Todos"): true quando o conjunto de participantes do
    // rateio coincide com TODOS os viajantes atuais da viagem (2+) — puramente
    // visual, derivado a cada exibição; os IDs concretos continuam gravados em
    // expense_shares e nada aqui altera cálculo de rateio/acertos.
    val isAllParticipants: Boolean
)

data class ExpensesUiState(
    val items: List<ExpenseListItem> = emptyList(),
    // AJUSTE 5: nunca somado entre moedas diferentes — uma entrada por moeda
    // presente nas despesas (ou uma única entrada na moeda padrão, zerada,
    // quando não há nenhuma despesa).
    val totalsByCurrency: List<Pair<ExpenseCurrency, Long>> = emptyList(),
    // AJUSTE 8 (4 cards — "Devem a você"/"Você deve"): agora somam somente
    // parcelas do rateio ainda PENDENTES (ExpenseShareEntity.isPaid == false)
    // — ver ExpensesViewModel.uiState/expenseSummaryAmounts para a fórmula.
    val owedToYouByCurrency: List<Pair<ExpenseCurrency, Long>> = emptyList(),
    val youOweByCurrency: List<Pair<ExpenseCurrency, Long>> = emptyList(),
    // AJUSTE 8 ("Gasto por você"/"Gasto pelos outros"): valor bruto das
    // despesas por quem efetivamente pagou — nunca netado pelo rateio nem
    // pelo status de pagamento.
    val userSpendByCurrency: List<Pair<ExpenseCurrency, Long>> = emptyList(),
    val othersSpendByCurrency: List<Pair<ExpenseCurrency, Long>> = emptyList(),
    // AJUSTE (resumo financeiro — "VOCÊ GASTOU"): participação efetiva do
    // usuário principal no rateio das despesas (mesma regra/fonte de
    // [buildParticipantSummaries], já usada em "Ver Resumo") — nunca o valor
    // bruto pago por ele (ver userSpendByCurrency acima, que é outra coisa).
    val yourShareByCurrency: List<Pair<ExpenseCurrency, Long>> = emptyList(),
    // AJUSTE (indicadores de status): puramente visual, ver paymentStatusForShares —
    // nunca influencia os valores acima.
    val owedToYouStatusByCurrency: List<Pair<ExpenseCurrency, PaymentStatus>> = emptyList(),
    val youOweStatusByCurrency: List<Pair<ExpenseCurrency, PaymentStatus>> = emptyList(),
    val loaded: Boolean = false,
    // AJUSTE 5: "ocultar valores" — hidden by default (see UserPreferences.expenseValuesHidden),
    // persisted across app restarts; purely visual, never touches the underlying amounts.
    val valuesHidden: Boolean = true,
    // AJUSTE (seletor de ordenação das despesas): apenas de apresentação, não
    // persistido — volta para REGISTRATION (padrão atual) a cada nova entrada
    // na tela, como qualquer outro estado de UI local do ViewModel.
    val sortMode: ExpenseSortMode = ExpenseSortMode.REGISTRATION
)

@HiltViewModel
class ExpensesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository,
    private val tripParticipantRepository: TripParticipantRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    val travelId: String = requireNotNull(savedStateHandle.get<String>(Screen.Expenses.ARG))

    // AJUSTE (seletor de ordenação das despesas): estado local do ViewModel,
    // igual a qualquer outro MutableStateFlow já usado aqui — não há campo
    // persistido novo no Room nem no DataStore.
    private val sortMode = MutableStateFlow(ExpenseSortMode.REGISTRATION)

    val uiState: StateFlow<ExpensesUiState> = combine(
        combine(
            expenseRepository.getByTrip(travelId),
            expenseRepository.getSharesByTrip(travelId),
            tripParticipantRepository.getByTrip(travelId)
        ) { expenses, shares, participants ->
            buildUiState(expenses, shares, participants)
        },
        userPreferences.expenseValuesHidden,
        sortMode
    ) { baseState, valuesHidden, mode ->
        baseState.copy(valuesHidden = valuesHidden, sortMode = mode, items = sortedItems(baseState.items, mode))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpensesUiState()
    )

    // AJUSTE (seletor de ordenação das despesas): só reordena a lista em
    // memória — totals/owed/youOwe/userSpend/othersSpend (calculados em
    // buildUiState a partir da lista original) não são recalculados aqui e
    // permanecem corretos independentemente da ordem de exibição dos cards.
    private fun sortedItems(items: List<ExpenseListItem>, mode: ExpenseSortMode): List<ExpenseListItem> =
        when (mode) {
            ExpenseSortMode.REGISTRATION -> items
            ExpenseSortMode.ALPHABETICAL -> items.sortedBy { it.expense.description.normalizeForSearch() }
            // AJUSTE (ordenação por Valor): amountMinor é o valor monetário
            // efetivo (inteiro, já em centavos/unidade mínima da moeda) — nunca
            // o texto formatado — então a ordenação funciona corretamente para
            // qualquer magnitude, incluindo centavos.
            ExpenseSortMode.VALUE_DESC -> items.sortedByDescending { it.expense.amountMinor }
            ExpenseSortMode.VALUE_ASC -> items.sortedBy { it.expense.amountMinor }
        }

    fun setSortMode(mode: ExpenseSortMode) {
        sortMode.value = mode
    }

    private suspend fun buildUiState(
        expenses: List<ExpenseEntity>,
        shares: List<ExpenseShareEntity>,
        participants: List<com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity>
    ): ExpensesUiState {
        val sharesByExpense = shares.groupBy { it.expenseId }
        val expensesById = expenses.associateBy { it.id }
        val allParticipantIds = participants.map { it.id }.toSet()
        val items = expenses.map { expense ->
            val expenseShares = sharesByExpense[expense.id].orEmpty()
            val shareIds = expenseShares.map { it.participantId }.toSet()
            ExpenseListItem(
                expense = expense,
                participantNames = expenseShares.map { it.participantName },
                isAllParticipants = allParticipantIds.size > 1 && shareIds == allParticipantIds
            )
        }
        val defaultCurrencyCode = ExpenseCurrency.defaultForAppLanguage(userPreferences.appLanguage.first()).code
        val totals = if (expenses.isEmpty()) {
            listOf(ExpenseCurrency.fromCode(defaultCurrencyCode) to 0L)
        } else {
            expenses.groupBy { it.currency }
                .toSortedMap()
                .map { (code, currencyExpenses) -> ExpenseCurrency.fromCode(code) to currencyExpenses.sumOf { it.amountMinor } }
        }
        // AJUSTE (resumo financeiro): "Devem a você"/"Você deve"/"Gasto por
        // você" calculados por moeda a partir das próprias despesas/rateio —
        // nunca dos acertos (status pago/não pago não interfere aqui).
        val ownerId = participants.firstOrNull { it.isOwner }?.id
        // AJUSTE ("VOCÊ GASTOU"): mesma fonte/regra de "Ver Resumo" —
        // [ParticipantSummary.totalsByCurrency] do participante-proprietário.
        val ownerShareTotals = buildParticipantSummaries(participants, expenses, shares, defaultCurrencyCode)
            .firstOrNull { it.participantId == ownerId }
            ?.totalsByCurrency
            .orEmpty()
        val owedToYou = mutableListOf<Pair<ExpenseCurrency, Long>>()
        val youOwe = mutableListOf<Pair<ExpenseCurrency, Long>>()
        val userSpend = mutableListOf<Pair<ExpenseCurrency, Long>>()
        val othersSpend = mutableListOf<Pair<ExpenseCurrency, Long>>()
        val yourShare = mutableListOf<Pair<ExpenseCurrency, Long>>()
        val owedToYouStatus = mutableListOf<Pair<ExpenseCurrency, PaymentStatus>>()
        val youOweStatus = mutableListOf<Pair<ExpenseCurrency, PaymentStatus>>()
        totals.forEach { (currency, _) ->
            val summary = expenseSummaryAmounts(ownerId, currency.code, expenses, shares)
            owedToYou += currency to summary.owedToYouMinor
            youOwe += currency to summary.youOweMinor
            userSpend += currency to summary.yourSpendMinor
            othersSpend += currency to summary.othersSpendMinor
            yourShare += currency to (ownerShareTotals.firstOrNull { it.first == currency.code }?.second ?: 0L)
            // AJUSTE 7 (indicadores de status): agora derivados diretamente das
            // parcelas (ExpenseShareEntity.isPaid) desta moeda envolvendo o
            // usuário — não depende mais de "Fechar e calcular despesas". Não
            // interfere nos valores acima, só decora visualmente as caixas.
            val currencyExpenseIds = expenses.filter { it.currency == currency.code }.map { it.id }.toSet()
            val currencyShares = shares.filter { it.expenseId in currencyExpenseIds }
            val owedToYouShares = currencyShares.filter { share ->
                share.participantId != ownerId && expensesById[share.expenseId]?.paidByParticipantId == ownerId
            }
            val youOweShares = currencyShares.filter { share ->
                share.participantId == ownerId && expensesById[share.expenseId]?.paidByParticipantId != ownerId
            }
            owedToYouStatus += currency to paymentStatusForShares(owedToYouShares.map { it.isPaid })
            youOweStatus += currency to paymentStatusForShares(youOweShares.map { it.isPaid })
        }
        return ExpensesUiState(
            items = items,
            totalsByCurrency = totals,
            owedToYouByCurrency = owedToYou,
            youOweByCurrency = youOwe,
            userSpendByCurrency = userSpend,
            othersSpendByCurrency = othersSpend,
            yourShareByCurrency = yourShare,
            owedToYouStatusByCurrency = owedToYouStatus,
            youOweStatusByCurrency = youOweStatus,
            loaded = true
        )
    }

    // AJUSTE 5: toggles the persisted "ocultar valores" preference — purely a
    // DataStore write, the displayed uiState.valuesHidden updates on its own
    // once the flow above re-emits.
    fun toggleValuesHidden() {
        viewModelScope.launch {
            userPreferences.setExpenseValuesHidden(!uiState.value.valuesHidden)
        }
    }
}
