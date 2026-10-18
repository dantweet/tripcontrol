package com.dantweet.loungeflightcontrol.ui.screens.travel_car_rental

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.TravelCarRentalEntity
import com.dantweet.loungeflightcontrol.domain.model.AutocompleteCategory
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.util.MoneyFormatter
import com.dantweet.loungeflightcontrol.domain.util.MoneyInput
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.AutocompleteTextField
import com.dantweet.loungeflightcontrol.ui.components.MoneyAmountField
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.FormLabel
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.SelectorButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelCarRentalFormSheet(
    travelId: String,
    editing: TravelCarRentalEntity?,
    defaultPickupDate: String = "",
    defaultReturnDate: String = "",
    travelStartDate: String,
    travelEndDate: String,
    onSave: (TravelCarRentalEntity) -> Unit,
    onDelete: ((String) -> Unit)?,
    onDismiss: () -> Unit
) {
    var agency by remember { mutableStateOf(editing?.agency ?: "") }
    var pickupDate by remember { mutableStateOf(editing?.pickupDate ?: defaultPickupDate) }
    var pickupTime by remember { mutableStateOf(editing?.pickupTime ?: "12:00") }
    var returnDate by remember { mutableStateOf(editing?.returnDate ?: defaultReturnDate) }
    var returnTime by remember { mutableStateOf(editing?.returnTime ?: "12:00") }
    // While false, changing pickupTime also updates returnTime (Correção 1).
    // Editing returnTime manually (or opening an existing record) stops the sync.
    var returnTimeManuallyEdited by remember { mutableStateOf(editing != null) }
    var confirmationCode by remember { mutableStateOf(editing?.confirmationCode ?: "") }
    // AJUSTE (Valor Pago): opcional, mesmo componente financeiro do módulo de
    // Despesas — independente de qualquer despesa eventualmente criada a
    // partir dele (ver TravelDetailScreen, integração pós-salvar).
    var paidAmountRawText by remember {
        mutableStateOf(editing?.paidAmountMinor?.let { MoneyFormatter.formatAmount(it) } ?: "")
    }
    var paidCurrency by remember { mutableStateOf(editing?.paidCurrency?.let { ExpenseCurrency.fromCode(it) } ?: ExpenseCurrency.BRL) }
    var showPickupDatePicker by remember { mutableStateOf(false) }
    var showReturnDatePicker by remember { mutableStateOf(false) }
    var showPickupTimePicker by remember { mutableStateOf(false) }
    var showReturnTimePicker by remember { mutableStateOf(false) }

    val datesInRange = (pickupDate.isBlank() || pickupDate >= travelStartDate) && (returnDate.isBlank() || returnDate <= travelEndDate)
    val canSave = agency.isNotBlank() && pickupDate.isNotBlank() && pickupTime.isNotBlank() &&
        returnDate.isNotBlank() && returnTime.isNotBlank() && returnDate >= pickupDate && datesInRange

    // AJUSTE (não descartável por swipe): mesmo padrão aplicado em "Novo Voo" —
    // tela cheia via Dialog (sem gesto de arrastar para dispensar) em vez de
    // ModalBottomSheet; onDismissRequest cobre o botão/gesto de voltar do
    // sistema, substituindo o BackHandler que o sheet precisava antes.
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            AppTopBar(
                title = if (editing == null) stringResource(R.string.travel_car_rental_title_add) else stringResource(R.string.travel_car_rental_title_edit),
                onBack = onDismiss
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = Space16)
                    .verticalScroll(rememberScrollState())
            ) {
            Spacer(Modifier.height(Space16))

            AutocompleteTextField(
                value = agency,
                onValueChange = { agency = it },
                label = stringResource(R.string.travel_car_rental_field_agency),
                category = AutocompleteCategory.CAR_RENTAL_AGENCY,
                capitalization = KeyboardCapitalization.Words
            )
            Spacer(Modifier.height(Space12))

            FormLabel(stringResource(R.string.travel_car_rental_field_pickup_date))
            Row(horizontalArrangement = Arrangement.spacedBy(Space12)) {
                Column(modifier = Modifier.weight(1f)) {
                    SelectorButton(
                        text = if (pickupDate.isBlank()) stringResource(R.string.flight_form_select_date) else formatDateDisplay(pickupDate),
                        isPlaceholder = pickupDate.isBlank(),
                        onClick = { showPickupDatePicker = true }
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    SelectorButton(
                        text = if (pickupTime.isBlank()) stringResource(R.string.flight_form_select_time) else pickupTime,
                        isPlaceholder = pickupTime.isBlank(),
                        onClick = { showPickupTimePicker = true }
                    )
                }
            }
            Spacer(Modifier.height(Space12))

            FormLabel(stringResource(R.string.travel_car_rental_field_return_date))
            Row(horizontalArrangement = Arrangement.spacedBy(Space12)) {
                Column(modifier = Modifier.weight(1f)) {
                    SelectorButton(
                        text = if (returnDate.isBlank()) stringResource(R.string.flight_form_select_date) else formatDateDisplay(returnDate),
                        isPlaceholder = returnDate.isBlank(),
                        onClick = { showReturnDatePicker = true }
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    SelectorButton(
                        text = if (returnTime.isBlank()) stringResource(R.string.flight_form_select_time) else returnTime,
                        isPlaceholder = returnTime.isBlank(),
                        onClick = { showReturnTimePicker = true }
                    )
                }
            }
            if (pickupDate.isNotBlank() && returnDate.isNotBlank() && returnDate < pickupDate) {
                Text(
                    text = stringResource(R.string.travel_error_end_before_start),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (pickupDate.isNotBlank() && returnDate.isNotBlank() && !datesInRange) {
                Text(
                    text = stringResource(R.string.travel_error_date_out_of_range),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(Space12))

            // AJUSTE (Valor Pago + Código de Confirmação lado a lado): mesmo
            // padrão de duas colunas já usado no restante do formulário —
            // Valor Pago à esquerda, Código de Confirmação à direita, ambos
            // opcionais.
            Row(horizontalArrangement = Arrangement.spacedBy(Space12)) {
                MoneyAmountField(
                    rawText = paidAmountRawText,
                    currency = paidCurrency,
                    onAmountChange = { paidAmountRawText = MoneyInput.sanitize(it) },
                    onCurrencySelected = { paidCurrency = it },
                    label = stringResource(R.string.label_paid_amount),
                    modifier = Modifier.weight(1f)
                )
                AppTextField(
                    value = confirmationCode,
                    onValueChange = { confirmationCode = it.uppercase().take(16) },
                    label = stringResource(R.string.travel_car_rental_field_confirmation_code),
                    placeholder = stringResource(R.string.label_optional),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(Space20))

            PrimaryButton(
                text = stringResource(R.string.action_save),
                enabled = canSave,
                onClick = {
                    onSave(
                        TravelCarRentalEntity(
                            id = editing?.id ?: UUID.randomUUID().toString(),
                            travelId = travelId,
                            agency = agency.trim(),
                            pickupDate = pickupDate,
                            pickupTime = pickupTime,
                            returnDate = returnDate,
                            returnTime = returnTime,
                            confirmationCode = confirmationCode.trim().ifBlank { null },
                            createdAt = editing?.createdAt ?: System.currentTimeMillis(),
                            paidAmountMinor = MoneyInput.parseToMinor(paidAmountRawText),
                            paidCurrency = if (MoneyInput.parseToMinor(paidAmountRawText) != null) paidCurrency.code else null,
                            linkedExpenseId = editing?.linkedExpenseId
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(Space8))
            if (editing != null && onDelete != null) {
                SecondaryButton(
                    text = stringResource(R.string.action_delete),
                    onClick = { onDelete(editing.id) },
                    icon = AppIcons.Delete,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Space8))
            }
            SecondaryButton(text = stringResource(R.string.action_cancel), onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(Space20))
            }
        }
    }

    // Pickup and return dates are edited independently (same fix as the lodging
    // form): each field opens its own single-date picker, so changing one never
    // touches the other. Travel-period constraint and the returnDate >= pickupDate
    // validation (error message + save gate) are unchanged.
    if (showPickupDatePicker) {
        CarRentalDatePickerDialog(
            initialDate = pickupDate,
            minDate = travelStartDate,
            maxDate = travelEndDate,
            onDismiss = { showPickupDatePicker = false },
            onConfirm = { pickupDate = it; showPickupDatePicker = false }
        )
    }
    if (showReturnDatePicker) {
        CarRentalDatePickerDialog(
            initialDate = returnDate,
            minDate = travelStartDate,
            maxDate = travelEndDate,
            onDismiss = { showReturnDatePicker = false },
            onConfirm = { returnDate = it; showReturnDatePicker = false }
        )
    }
    if (showPickupTimePicker) {
        CarRentalTimePickerDialog(pickupTime, { showPickupTimePicker = false }) {
            pickupTime = it
            if (!returnTimeManuallyEdited) returnTime = it
            showPickupTimePicker = false
        }
    }
    if (showReturnTimePicker) {
        CarRentalTimePickerDialog(returnTime, { showReturnTimePicker = false }) {
            returnTime = it
            returnTimeManuallyEdited = true
            showReturnTimePicker = false
        }
    }
}

/** Single-date picker limited to the travel period — same pattern as the lodging form. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CarRentalDatePickerDialog(
    initialDate: String,
    minDate: String,
    maxDate: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    fun toMillis(date: String): Long? =
        runCatching { java.time.LocalDate.parse(date).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull()

    val minMillis = toMillis(minDate)
    val maxMillis = toMillis(maxDate)
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = toMillis(initialDate)
            ?: minMillis
            ?: java.time.LocalDate.now().atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                (minMillis == null || utcTimeMillis >= minMillis) && (maxMillis == null || utcTimeMillis <= maxMillis)
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let {
                    onConfirm(java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString())
                } ?: onDismiss()
            }) { Text("OK", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    ) { DatePicker(state = datePickerState) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CarRentalTimePickerDialog(initialTime: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val parts = initialTime.split(":")
    val timePickerState = rememberTimePickerState(
        initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 12,
        initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.flight_form_departure_time), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
        text = { TimePicker(state = timePickerState) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm("${timePickerState.hour.toString().padStart(2, '0')}:${timePickerState.minute.toString().padStart(2, '0')}")
            }) { Text("OK", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
