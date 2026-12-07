package com.dantweet.loungeflightcontrol.ui.screens.expenses

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.export.Split2UExportFile
import com.dantweet.loungeflightcontrol.data.export.Split2UExportOutcome
import com.dantweet.loungeflightcontrol.data.export.Split2UExporter
import com.dantweet.loungeflightcontrol.domain.usecase.Split2UExportError
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface Split2UExportEvent {
    /** Arquivo gerado: a tela tenta abrir o Split2U; se não estiver instalado, oferece a reserva. */
    data class Deliver(val file: Split2UExportFile) : Split2UExportEvent
    data class Message(@StringRes val resId: Int) : Split2UExportEvent
}

/**
 * AJUSTE (Exportar despesas para o Split2U): ViewModel próprio do botão, separado
 * de [ExpensesViewModel] — gera o arquivo da viagem aberta e devolve à tela o que
 * fazer. Nunca altera dados: só lê.
 */
@HiltViewModel
class Split2UExportViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exporter: Split2UExporter
) : ViewModel() {

    private val travelId: String = requireNotNull(savedStateHandle.get<String>(Screen.Expenses.ARG))

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _events = MutableSharedFlow<Split2UExportEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<Split2UExportEvent> = _events.asSharedFlow()

    fun export() {
        if (_busy.value) return // toque duplo não gera dois arquivos
        _busy.value = true
        viewModelScope.launch {
            val event = runCatching { exporter.export(travelId) }.fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        is Split2UExportOutcome.Ready -> Split2UExportEvent.Deliver(outcome.file)
                        is Split2UExportOutcome.Invalid -> Split2UExportEvent.Message(messageFor(outcome.error))
                        Split2UExportOutcome.TripNotFound -> Split2UExportEvent.Message(R.string.split2u_error_generic)
                    }
                },
                onFailure = { Split2UExportEvent.Message(R.string.split2u_error_generic) }
            )
            _events.emit(event)
            _busy.value = false
        }
    }

    companion object {
        @StringRes
        fun messageFor(error: Split2UExportError): Int = when (error) {
            Split2UExportError.NO_EXPENSES -> R.string.split2u_error_no_expenses
            Split2UExportError.MIXED_CURRENCIES -> R.string.split2u_error_mixed_currencies
            Split2UExportError.CURRENCY_WITHOUT_ISO_CODE -> R.string.split2u_error_currency_iso
            Split2UExportError.INVALID_AMOUNT -> R.string.split2u_error_invalid_amount
            Split2UExportError.SHARES_MISMATCH -> R.string.split2u_error_shares
        }
    }
}
