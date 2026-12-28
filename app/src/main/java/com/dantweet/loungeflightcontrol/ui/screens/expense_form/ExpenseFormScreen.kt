package com.dantweet.loungeflightcontrol.ui.screens.expense_form

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseCategory
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.util.MoneyFormatter
import com.dantweet.loungeflightcontrol.ui.components.AppChip
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.MoneyAmountField
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.FormLabel
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.SelectorButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ExpenseFormViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(state.loaded, state.isEditing) {
        // AJUSTE 8: foco automático no campo Descrição ao abrir "Adicionar despesa".
        if (state.loaded && !state.isEditing) {
            focusRequester.requestFocus()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = if (state.isEditing) stringResource(R.string.expense_form_title_edit) else stringResource(R.string.expense_form_title_add),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Space16, vertical = Space16),
            verticalArrangement = Arrangement.spacedBy(Space16)
        ) {
            AppTextField(
                value = state.description,
                onValueChange = viewModel::setDescription,
                label = stringResource(R.string.expense_field_description),
                capitalization = KeyboardCapitalization.Sentences,
                textFieldModifier = Modifier.focusRequester(focusRequester)
            )
            if (state.saveAttempted && !state.descriptionValid) {
                ErrorText(stringResource(R.string.expense_error_description_required))
            }

            Column {
                // AJUSTE 4 (ordem dos campos): Categoria é o 2º campo do formulário,
                // logo após Nome/Descrição. Mesmo padrão visual/comportamental de
                // Categoria do Guia de Viagem (FormLabel + FlowRow de AppChip, ver
                // TravelGuideEntryFormScreen.kt) — nenhuma categoria selecionada é
                // um estado válido (campo opcional, não entra em canSave).
                // AJUSTE 4 (fallback "Outros"): despesas legadas sem categoria salva
                // (state.category == null, despesa em edição) mostram o chip "Outros"
                // já selecionado — puramente de apresentação, não altera state.category
                // nem o banco a menos que o usuário toque em algum chip.
                val isLegacyWithoutCategory = state.isEditing && state.category == null
                FormLabel(stringResource(R.string.expense_form_field_category))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space8), verticalArrangement = Arrangement.spacedBy(Space8)) {
                    ExpenseCategory.entries.forEach { option ->
                        val selected = state.category == option.name ||
                            (isLegacyWithoutCategory && option == ExpenseCategory.OTHER)
                        AppChip(
                            label = stringResource(option.labelResId),
                            selected = selected,
                            onClick = { viewModel.setCategory(if (state.category == option.name) null else option.name) }
                        )
                    }
                }
            }

            MoneyAmountField(
                rawText = state.amountRawText,
                currency = state.currency,
                onAmountChange = viewModel::setAmountRawText,
                onCurrencySelected = viewModel::setCurrency,
                label = stringResource(R.string.expense_field_amount)
            )
            if (state.saveAttempted && !state.amountValid) {
                ErrorText(stringResource(R.string.expense_error_amount_required))
            }

            Column {
                FormLabel(stringResource(R.string.expense_field_date))
                SelectorButton(
                    text = if (state.date.isBlank()) stringResource(R.string.flight_form_select_date) else formatDateDisplay(state.date),
                    isPlaceholder = state.date.isBlank(),
                    onClick = { showDatePicker = true }
                )
            }
            if (state.saveAttempted && !state.dateValid) {
                ErrorText(stringResource(R.string.expense_error_date_required))
            }

            Column {
                FormLabel(stringResource(R.string.expense_field_paid_by))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space8), verticalArrangement = Arrangement.spacedBy(Space8)) {
                    state.participantCandidates.forEach { participant ->
                        AppChip(
                            label = participant.name,
                            selected = participant.id == state.payerId,
                            onClick = { viewModel.setPayer(participant) }
                        )
                    }
                }
            }
            if (state.saveAttempted && !state.payerValid) {
                ErrorText(stringResource(R.string.expense_error_payer_required))
            }

            Column {
                FormLabel(stringResource(R.string.expense_field_split_between))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space8), verticalArrangement = Arrangement.spacedBy(Space8)) {
                    AppChip(
                        label = stringResource(R.string.expense_split_all),
                        selected = state.allSelected,
                        onClick = { viewModel.toggleAll() }
                    )
                    state.participantCandidates.forEach { participant ->
                        AppChip(
                            label = participant.name,
                            selected = participant.id in state.selectedParticipantIds,
                            onClick = { viewModel.toggleParticipant(participant.id) }
                        )
                    }
                }
            }

            if (state.showsSplitModeToggle) {
                Column {
                    FormLabel(stringResource(R.string.expense_field_split_between))
                    Row(horizontalArrangement = Arrangement.spacedBy(Space8)) {
                        AppChip(
                            label = stringResource(R.string.expense_split_equal),
                            selected = state.splitMode == ExpenseEntity.EQUAL,
                            onClick = { viewModel.setSplitMode(ExpenseEntity.EQUAL) }
                        )
                        AppChip(
                            label = stringResource(R.string.expense_split_custom),
                            selected = state.splitMode == ExpenseEntity.CUSTOM,
                            onClick = { viewModel.setSplitMode(ExpenseEntity.CUSTOM) }
                        )
                    }
                }

                if (state.splitMode == ExpenseEntity.CUSTOM) {
                    Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                        state.participantCandidates.filter { it.id in state.selectedParticipantIds }.forEach { participant ->
                            AppTextField(
                                value = state.customAmounts[participant.id].orEmpty(),
                                onValueChange = { viewModel.setCustomAmount(participant.id, it) },
                                label = participant.name,
                                keyboardType = KeyboardType.Decimal,
                                prefix = { Text(state.currency.symbol, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            )
                        }
                        // AJUSTE (Rodada 12, auditoria B10): pessoa selecionada sem valor.
                        val missing = state.participantCandidates.filter { it.id in state.customSplitMissingIds }
                        if (missing.isNotEmpty()) {
                            ErrorText(stringResource(R.string.expense_error_custom_split_missing, missing.joinToString(", ") { it.name }))
                        }
                        if (!state.customSplitValid) {
                            val difference = state.customSplitDifferenceMinor
                            if (difference != null) {
                                ErrorText(
                                    stringResource(
                                        R.string.expense_error_custom_split_mismatch,
                                        MoneyFormatter.formatSigned(difference, state.currency)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space16, vertical = Space12)
                    .navigationBarsPadding()
            ) {
                if (state.saveFailed) {
                    ErrorText(stringResource(R.string.expense_save_error))
                    Spacer(Modifier.height(Space8))
                }
                PrimaryButton(
                    text = stringResource(R.string.expense_save),
                    onClick = {
                        if (state.canSave) viewModel.save(onSaved) else viewModel.markSaveAttempted()
                    },
                    // isSaving: só reflexo visual — a trava contra toques repetidos está no ViewModel.
                    enabled = state.canSave && !state.isSaving
                )
            }
        }
    }

    if (showDatePicker) {
        val initialMs = runCatching {
            LocalDate.parse(state.date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val localDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.setDate(localDate.toString())
                    }
                    showDatePicker = false
                }) { Text("OK", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

