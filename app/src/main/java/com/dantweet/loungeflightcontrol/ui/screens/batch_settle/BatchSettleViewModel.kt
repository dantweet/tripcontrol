package com.dantweet.loungeflightcontrol.ui.screens.batch_settle

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.domain.usecase.PendingSettlementGroup
import com.dantweet.loungeflightcontrol.domain.usecase.buildPendingSettlementGroups
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * AJUSTE (Quitar Despesas em Lote): visão agregada, ao vivo, das parcelas
 * pendentes (isPaid = false) agrupadas por devedor+credor+moeda — nenhuma
 * entidade nova, só leitura de ExpenseEntity/ExpenseShareEntity já existentes.
 */
data class BatchSettleUiState(
    val groups: List<PendingSettlementGroup> = emptyList(),
    val loaded: Boolean = false
)

@HiltViewModel
class BatchSettleViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository
) : ViewModel() {

    val travelId: String = requireNotNull(savedStateHandle.get<String>(Screen.BatchSettle.ARG))

    val uiState: StateFlow<BatchSettleUiState> = combine(
        expenseRepository.getByTrip(travelId),
        expenseRepository.getSharesByTrip(travelId)
    ) { expenses, shares ->
        BatchSettleUiState(
            groups = buildPendingSettlementGroups(expenses, shares),
            loaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BatchSettleUiState()
    )

    fun markGroupPaid(group: PendingSettlementGroup) {
        viewModelScope.launch {
            expenseRepository.markGroupPaid(travelId, group.debtorId, group.creditorId, group.currencyCode)
        }
    }
}
