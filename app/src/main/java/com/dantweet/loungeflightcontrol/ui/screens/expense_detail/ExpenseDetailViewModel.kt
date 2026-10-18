package com.dantweet.loungeflightcontrol.ui.screens.expense_detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExpenseDetailUiState(
    val expense: ExpenseEntity? = null,
    val shares: List<ExpenseShareEntity> = emptyList(),
    val loaded: Boolean = false
)

@HiltViewModel
class ExpenseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository
) : ViewModel() {

    val expenseId: String = requireNotNull(savedStateHandle.get<String>(Screen.ExpenseDetail.ARG_EXPENSE_ID))
    val travelId: String = requireNotNull(savedStateHandle.get<String>(Screen.ExpenseDetail.ARG_TRAVEL_ID))

    val uiState: StateFlow<ExpenseDetailUiState> = combine(
        expenseRepository.getByIdFlow(expenseId),
        expenseRepository.getSharesByExpense(expenseId)
    ) { expense, shares ->
        ExpenseDetailUiState(expense = expense, shares = shares, loaded = true)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpenseDetailUiState()
    )

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            expenseRepository.delete(expenseId)
            onDeleted()
        }
    }

    /**
     * AJUSTE (manter despesas pagas visíveis): alterna Pago/Pendente de UMA
     * parcela específica — reversível, nunca afeta as demais parcelas nem
     * remove/oculta a despesa.
     *
     * AJUSTE (regra do pagador): a parcela do próprio pagador nunca é
     * alternável — ele pagou a despesa inteira, então sua parcela é sempre
     * Paga (ver ExpenseFormViewModel.save()). Guarda aqui também, além da UI
     * não exibir o botão para essa linha, para nunca deixar essa parcela
     * voltar a Pendente por engano.
     */
    fun toggleSharePaid(share: ExpenseShareEntity) {
        val expense = uiState.value.expense ?: return
        if (share.participantId == expense.paidByParticipantId) return
        viewModelScope.launch {
            expenseRepository.setSharePaid(share.id, !share.isPaid)
        }
    }
}
