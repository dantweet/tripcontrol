package com.dantweet.loungeflightcontrol.ui.screens.travel_lodging

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelLodgingEntity
import com.dantweet.loungeflightcontrol.domain.model.AutocompleteCategory
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.util.MoneyFormatter
import com.dantweet.loungeflightcontrol.domain.util.MoneyInput
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.AutocompleteTextField
import com.dantweet.loungeflightcontrol.ui.components.CitySelector
import com.dantweet.loungeflightcontrol.ui.components.MoneyAmountField
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.FormLabel
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.SelectorButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import java.util.UUID

private enum class LodgingType { HOTEL, AIRBNB, BOOKING, POUSADA, HOSTEL, MOTEL, CASA_OUTROS, OUTRO }

/**
 * Motel/Casa dos outros were removed from the *selection* UI only — the enum,
 * schema and label mapping are untouched so existing records of those types
 * keep working (and keep showing correctly when editing). "Outro" (OUTRO) was
 * added as a catch-all in their place.
 *
 * AJUSTE (categoria Booking): inserida na 3ª posição (Hotel, Airbnb, Booking,
 * Pousada, Hostel, Outro) — persistida por `.name` como as demais, então
 * hospedagens/backups existentes (que nunca usam BOOKING) continuam intactos.
 */
private val SELECTABLE_LODGING_TYPES = listOf(
    LodgingType.HOTEL, LodgingType.AIRBNB, LodgingType.BOOKING, LodgingType.POUSADA, LodgingType.HOSTEL, LodgingType.OUTRO
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TravelLodgingFormSheet(
    travelId: String,
    editing: TravelLodgingEntity?,
    defaultCheckInDate: String = "",
    defaultCheckOutDate: String = "",
    defaultCity: String = "",
    defaultStateCountry: String = "",
    // AJUSTE (Cidade/Estado/País com UF): mesma UF estruturada já usada em
    // TravelEntity.destinationState (vinda da base de cidades) — sem isso, o
    // valor pré-preenchido ao abrir "Nova Hospedagem" não tinha UF alguma.
    defaultState: String? = null,
    travelStartDate: String,
    travelEndDate: String,
    onSave: (TravelLodgingEntity) -> Unit,
    onDelete: ((String) -> Unit)?,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(editing?.type?.let { t -> LodgingType.entries.firstOrNull { it.name == t } } ?: LodgingType.HOTEL) }
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var city by remember { mutableStateOf(editing?.city ?: defaultCity) }
    var cityState by remember { mutableStateOf(editing?.state ?: defaultState) }
    var stateCountry by remember { mutableStateOf(editing?.stateCountry ?: defaultStateCountry) }
    var countryCode by remember { mutableStateOf(editing?.countryCode) }
    var checkIn by remember { mutableStateOf(editing?.checkInDate ?: defaultCheckInDate) }
    var checkOut by remember { mutableStateOf(editing?.checkOutDate ?: defaultCheckOutDate) }
    var checkInTime by remember { mutableStateOf(editing?.checkInTime ?: "12:00") }
    var checkOutTime by remember { mutableStateOf(editing?.checkOutTime ?: "12:00") }
    var reservationCode by remember { mutableStateOf(editing?.reservationCode ?: "") }
    // AJUSTE (Valor Pago): opcional, mesmo componente financeiro do módulo de
    // Despesas — independente de qualquer despesa eventualmente criada a
    // partir dele (ver TravelDetailScreen, integração pós-salvar).
    var paidAmountRawText by remember {
        mutableStateOf(editing?.paidAmountMinor?.let { MoneyFormatter.formatAmount(it) } ?: "")
    }
    var paidCurrency by remember { mutableStateOf(editing?.paidCurrency?.let { ExpenseCurrency.fromCode(it) } ?: ExpenseCurrency.BRL) }
    var observations by remember { mutableStateOf(editing?.observations ?: "") }
    var showCheckInPicker by remember { mutableStateOf(false) }
    var showCheckOutPicker by remember { mutableStateOf(false) }
    var showCheckInTimePicker by remember { mutableStateOf(false) }
    var showCheckOutTimePicker by remember { mutableStateOf(false) }

    val datesInRange = (checkIn.isBlank() || checkIn >= travelStartDate) && (checkOut.isBlank() || checkOut <= travelEndDate)
    val canSave = name.isNotBlank() && checkIn.isNotBlank() && checkOut.isNotBlank() &&
        checkInTime.isNotBlank() && checkOutTime.isNotBlank() && checkOut >= checkIn && datesInRange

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
                title = if (editing == null) stringResource(R.string.travel_lodging_title_add) else stringResource(R.string.travel_lodging_title_edit),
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

            FormLabel(stringResource(R.string.travel_lodging_field_type))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space8), verticalArrangement = Arrangement.spacedBy(Space8)) {
                val labels = mapOf(
                    LodgingType.HOTEL to stringResource(R.string.travel_lodging_type_hotel),
                    LodgingType.AIRBNB to stringResource(R.string.travel_lodging_type_airbnb),
                    LodgingType.BOOKING to stringResource(R.string.travel_lodging_type_booking),
                    LodgingType.POUSADA to stringResource(R.string.travel_lodging_type_pousada),
                    LodgingType.HOSTEL to stringResource(R.string.travel_lodging_type_hostel),
                    LodgingType.MOTEL to stringResource(R.string.travel_lodging_type_motel),
                    LodgingType.CASA_OUTROS to stringResource(R.string.travel_lodging_type_casa_outros),
                    LodgingType.OUTRO to stringResource(R.string.travel_lodging_type_other)
                )
                // Always offer the selectable types, plus the current value if
                // it's Motel/Casa dos outros (editing an old record) — so it
                // still shows as selected instead of silently vanishing.
                (SELECTABLE_LODGING_TYPES + listOfNotNull(type.takeIf { it !in SELECTABLE_LODGING_TYPES })).forEach { option ->
                    val selected = type == option
                    Box(
                        modifier = Modifier
                            .clip(ShapeM)
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else AppTheme.colors.surface1)
                            .border(BorderThin, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, ShapeM)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { type = option }
                            )
                            .padding(horizontal = Space12, vertical = Space8),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(labels.getValue(option), style = AppTextStyles.city, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(Space12))

            AutocompleteTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.travel_lodging_field_name),
                category = AutocompleteCategory.LODGING_NAME,
                capitalization = KeyboardCapitalization.Words
            )
            Spacer(Modifier.height(Space12))

            CitySelector(
                label = stringResource(R.string.travel_lodging_field_city),
                city = city,
                state = cityState,
                country = stateCountry.ifBlank { null },
                onSelect = { selected: CityEntity ->
                    city = selected.city
                    cityState = selected.state
                    stateCountry = selected.country
                    countryCode = selected.countryCode
                },
                onClear = {
                    city = ""
                    cityState = null
                    stateCountry = ""
                    countryCode = null
                }
            )
            Spacer(Modifier.height(Space12))

            Row(horizontalArrangement = Arrangement.spacedBy(Space12)) {
                Column(modifier = Modifier.weight(1f)) {
                    FormLabel(stringResource(R.string.travel_lodging_field_checkin))
                    SelectorButton(
                        text = if (checkIn.isBlank()) stringResource(R.string.flight_form_select_date) else formatDateDisplay(checkIn),
                        isPlaceholder = checkIn.isBlank(),
                        onClick = { showCheckInPicker = true }
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    FormLabel(stringResource(R.string.travel_lodging_field_checkout))
                    SelectorButton(
                        text = if (checkOut.isBlank()) stringResource(R.string.flight_form_select_date) else formatDateDisplay(checkOut),
                        isPlaceholder = checkOut.isBlank(),
                        onClick = { showCheckOutPicker = true }
                    )
                }
            }
            if (checkIn.isNotBlank() && checkOut.isNotBlank() && checkOut < checkIn) {
                Text(
                    text = stringResource(R.string.travel_error_end_before_start),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (checkIn.isNotBlank() && checkOut.isNotBlank() && !datesInRange) {
                Text(
                    text = stringResource(R.string.travel_error_date_out_of_range),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(Space12))

            Row(horizontalArrangement = Arrangement.spacedBy(Space12)) {
                Column(modifier = Modifier.weight(1f)) {
                    FormLabel(stringResource(R.string.travel_lodging_field_checkin_time))
                    SelectorButton(
                        text = checkInTime,
                        isPlaceholder = checkInTime.isBlank(),
                        onClick = { showCheckInTimePicker = true }
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    FormLabel(stringResource(R.string.travel_lodging_field_checkout_time))
                    SelectorButton(
                        text = checkOutTime,
                        isPlaceholder = checkOutTime.isBlank(),
                        onClick = { showCheckOutTimePicker = true }
                    )
                }
            }
            Spacer(Modifier.height(Space12))

            // AJUSTE (Valor Pago + Código da Reserva lado a lado): mesmo padrão
            // de duas colunas já usado no restante do formulário — Valor Pago à
            // esquerda, Código da Reserva à direita, ambos opcionais.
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
                    value = reservationCode,
                    onValueChange = { reservationCode = it.uppercase().take(16) },
                    label = stringResource(R.string.travel_lodging_field_reservation_code),
                    placeholder = stringResource(R.string.label_optional),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(Space12))

            AppTextField(
                value = observations,
                onValueChange = { observations = it },
                label = stringResource(R.string.label_notes),
                placeholder = stringResource(R.string.label_optional),
                imeAction = ImeAction.Done,
                singleLine = false
            )
            Spacer(Modifier.height(Space20))

            PrimaryButton(
                text = stringResource(R.string.action_save),
                enabled = canSave,
                onClick = {
                    onSave(
                        TravelLodgingEntity(
                            id = editing?.id ?: UUID.randomUUID().toString(),
                            travelId = travelId,
                            type = type.name,
                            name = name.trim(),
                            checkInDate = checkIn,
                            checkOutDate = checkOut,
                            checkInTime = checkInTime,
                            checkOutTime = checkOutTime,
                            reservationCode = reservationCode.trim().ifBlank { null },
                            observations = observations.trim().ifBlank { null },
                            createdAt = editing?.createdAt ?: System.currentTimeMillis(),
                            city = city.trim().ifBlank { null },
                            stateCountry = stateCountry.trim().ifBlank { null },
                            state = cityState,
                            countryCode = countryCode,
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

    // Check-in and check-out are edited independently (v2.2.4): each field opens
    // its own single-date picker, so changing one never touches the other. The
    // travel-period constraint and the checkOut >= checkIn validation (error
    // message + save gate) are unchanged.
    if (showCheckInPicker) {
        LodgingDatePickerDialog(
            initialDate = checkIn,
            minDate = travelStartDate,
            maxDate = travelEndDate,
            onDismiss = { showCheckInPicker = false },
            onConfirm = { checkIn = it; showCheckInPicker = false }
        )
    }
    if (showCheckOutPicker) {
        LodgingDatePickerDialog(
            initialDate = checkOut,
            minDate = travelStartDate,
            maxDate = travelEndDate,
            onDismiss = { showCheckOutPicker = false },
            onConfirm = { checkOut = it; showCheckOutPicker = false }
        )
    }
    if (showCheckInTimePicker) {
        LodgingTimePickerDialog(
            initialTime = checkInTime,
            onDismiss = { showCheckInTimePicker = false },
            onConfirm = { checkInTime = it; showCheckInTimePicker = false }
        )
    }
    if (showCheckOutTimePicker) {
        LodgingTimePickerDialog(
            initialTime = checkOutTime,
            onDismiss = { showCheckOutTimePicker = false },
            onConfirm = { checkOutTime = it; showCheckOutTimePicker = false }
        )
    }
}

/** Single-date picker limited to the travel period — same pattern as the transport form. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LodgingDatePickerDialog(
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
private fun LodgingTimePickerDialog(initialTime: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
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
