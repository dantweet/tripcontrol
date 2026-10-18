package com.dantweet.loungeflightcontrol.ui.screens.travel_transport

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.TravelOtherTransportEntity
import com.dantweet.loungeflightcontrol.domain.model.AutocompleteCategory
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.util.MoneyFormatter
import com.dantweet.loungeflightcontrol.domain.util.MoneyInput
import com.dantweet.loungeflightcontrol.ui.components.AppChip
import com.dantweet.loungeflightcontrol.ui.components.AppChipVariant
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.AutocompleteTextField
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.ui.components.CitySelector
import com.dantweet.loungeflightcontrol.ui.components.MoneyAmountField
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightType
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.FormLabel
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.SelectorButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.DragHandleHeight
import com.dantweet.loungeflightcontrol.ui.theme.DragHandleWidth
import com.dantweet.loungeflightcontrol.ui.theme.Icon24
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.ShapeXS
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

private enum class OtherTransportType { BUS, TRAIN, BOAT, HELICOPTER, WALK, HORSE, OTHER }

/**
 * Helicóptero/A pé/A cavalo were removed from the *selection* UI only — the
 * enum, schema and icon/label mapping are untouched so existing records of
 * those types keep working (and keep showing correctly in the timeline and
 * header indicators). Only these remain offered when picking a new type —
 * "Outro" (OTHER) added alongside the original 3 as a catch-all. Order here
 * drives the on-screen chip order.
 */
private val SELECTABLE_TRANSPORT_TYPES = listOf(OtherTransportType.BUS, OtherTransportType.TRAIN, OtherTransportType.BOAT, OtherTransportType.OTHER)

private enum class OwnTransportType { CAR, MOTORCYCLE, BICYCLE, OTHER }

/**
 * "Meios Próprios" reuses `TravelOtherTransportEntity` (via `category`) instead
 * of a parallel table — same fields, same DAO/repository/timeline wiring,
 * distinguished only by `category` ("OTHER" vs "OWN") and a different
 * selectable `type` enum/field set in the form below.
 */
private enum class TransportCategory { OTHER, OWN }

/**
 * "Adicionar transporte" flow. When [editing] is null, opens on the 3-way
 * choice (novo voo / vincular voo existente / outro transporte); when
 * non-null, skips straight to the "outro transporte" form for that entity.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelTransportFormSheet(
    editing: TravelOtherTransportEntity?,
    travelId: String,
    defaultDate: String = "",
    travelStartDate: String,
    travelEndDate: String,
    onNewFlight: () -> Unit,
    onLinkExisting: () -> Unit,
    onSave: (TravelOtherTransportEntity) -> Unit,
    onDelete: ((String) -> Unit)?,
    onDismiss: () -> Unit
) {
    var formCategory by remember {
        mutableStateOf(editing?.let { if (it.category == "OWN") TransportCategory.OWN else TransportCategory.OTHER })
    }

    if (formCategory == null) {
        // AJUSTE (primeiro nível permanece bottom sheet): a escolha entre Novo
        // voo / Vincular voo / Outro transporte / Meios próprios continua sendo
        // um ModalBottomSheet, exatamente como antes — só as telas abertas a
        // partir daqui (Outro transporte / Meios próprios) viram tela cheia.
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            BackHandler { onDismiss() }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = Space16)
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .size(width = DragHandleWidth, height = DragHandleHeight)
                        .clip(ShapeXS)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                        .align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(Space16))
                Text(
                    text = stringResource(R.string.travel_detail_add_transport),
                    style = AppTextStyles.sheetTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(Space20))
                TransportOptionRow(
                    icon = AppIcons.Flight,
                    label = stringResource(R.string.travel_transport_option_new_flight),
                    onClick = onNewFlight
                )
                Spacer(Modifier.height(Space8))
                TransportOptionRow(
                    icon = AppIcons.ConfirmationNumber,
                    label = stringResource(R.string.travel_transport_option_link_flight),
                    onClick = onLinkExisting
                )
                Spacer(Modifier.height(Space8))
                TransportOptionRow(
                    icon = AppIcons.DirectionsBus,
                    label = stringResource(R.string.travel_transport_option_other),
                    onClick = { formCategory = TransportCategory.OTHER }
                )
                Spacer(Modifier.height(Space8))
                TransportOptionRow(
                    icon = AppIcons.Car,
                    label = stringResource(R.string.travel_transport_option_own),
                    onClick = { formCategory = TransportCategory.OWN }
                )
                Spacer(Modifier.height(Space20))
            }
        }
    } else {
        // AJUSTE (não descartável por swipe): mesmo comportamento visado por
        // "Novo Voo" (tela cheia, sem gesto de arrastar para dispensar) — em vez
        // de ModalBottomSheet, um Dialog em tela cheia com AppTopBar/onBack,
        // mesmo componente de topo já usado nas telas navegáveis do app.
        // onDismissRequest já cobre o botão/gesto de voltar do sistema.
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                AppTopBar(
                    title = when {
                        editing != null -> stringResource(R.string.action_edit)
                        formCategory == TransportCategory.OWN -> stringResource(R.string.travel_transport_option_own)
                        else -> stringResource(R.string.travel_transport_option_other)
                    },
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
                    TransportForm(
                        category = formCategory!!,
                        travelId = travelId,
                        editing = editing,
                        defaultDate = defaultDate,
                        travelStartDate = travelStartDate,
                        travelEndDate = travelEndDate,
                        onSave = onSave,
                        onDelete = onDelete,
                        onCancel = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun TransportOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = Space16, vertical = Space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space12)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon24))
        Text(text = label, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Icon(AppIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.outline)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TransportForm(
    category: TransportCategory,
    travelId: String,
    editing: TravelOtherTransportEntity?,
    defaultDate: String = "",
    travelStartDate: String,
    travelEndDate: String,
    onSave: (TravelOtherTransportEntity) -> Unit,
    onDelete: ((String) -> Unit)?,
    onCancel: () -> Unit
) {
    val isOwn = category == TransportCategory.OWN
    var type by remember {
        mutableStateOf(editing?.type ?: if (isOwn) OwnTransportType.CAR.name else OtherTransportType.BUS.name)
    }
    var company by remember { mutableStateOf(editing?.company ?: "") }
    var origin by remember { mutableStateOf(editing?.origin ?: "") }
    var destination by remember { mutableStateOf(editing?.destination ?: "") }
    var locator by remember { mutableStateOf(editing?.locator ?: "") }
    // AJUSTE (Valor Pago + Código de Confirmação): opcionais, exibidos abaixo
    // dos horários — só para "Outro Transporte" (não "Meios Próprios", que não
    // tem contraparte a pagar). Independentes de qualquer despesa
    // eventualmente criada a partir deles (ver TravelDetailScreen).
    var paidAmountRawText by remember {
        mutableStateOf(editing?.paidAmountMinor?.let { MoneyFormatter.formatAmount(it) } ?: "")
    }
    var paidCurrency by remember { mutableStateOf(editing?.paidCurrency?.let { ExpenseCurrency.fromCode(it) } ?: ExpenseCurrency.BRL) }
    var confirmationCode by remember { mutableStateOf(editing?.confirmationCode ?: "") }
    var notes by remember { mutableStateOf(editing?.notes ?: "") }
    var date by remember { mutableStateOf(editing?.date ?: defaultDate) }
    var time by remember { mutableStateOf(editing?.time ?: "") }
    var arrivalTime by remember { mutableStateOf(editing?.arrivalTime ?: "") }
    var direction by remember { mutableStateOf(editing?.directionType?.let { d -> FlightType.entries.firstOrNull { it.name == d } } ?: FlightType.IDA) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showArrivalTimePicker by remember { mutableStateOf(false) }
    var showSameTimeError by remember { mutableStateOf(false) }

    val dateInRange = date.isBlank() || (date >= travelStartDate && date <= travelEndDate)
    val sameTime = time.isNotBlank() && arrivalTime.isNotBlank() && time == arrivalTime
    val canSave = (isOwn || company.isNotBlank()) && origin.isNotBlank() && destination.isNotBlank() && date.isNotBlank() && time.isNotBlank() && dateInRange

    FormLabel(stringResource(R.string.travel_transport_field_type))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space8), verticalArrangement = Arrangement.spacedBy(Space8)) {
        if (isOwn) {
            val labels = mapOf(
                OwnTransportType.CAR to stringResource(R.string.own_transport_type_car),
                OwnTransportType.MOTORCYCLE to stringResource(R.string.own_transport_type_motorcycle),
                OwnTransportType.BICYCLE to stringResource(R.string.own_transport_type_bicycle),
                OwnTransportType.OTHER to stringResource(R.string.own_transport_type_other)
            )
            OwnTransportType.entries.forEach { option ->
                AppChip(label = labels.getValue(option), selected = type == option.name, onClick = { type = option.name }, variant = AppChipVariant.Outlined)
            }
        } else {
            val labels = mapOf(
                OtherTransportType.BUS to stringResource(R.string.travel_transport_type_bus),
                OtherTransportType.TRAIN to stringResource(R.string.travel_transport_type_train),
                OtherTransportType.BOAT to stringResource(R.string.travel_transport_type_boat),
                OtherTransportType.HELICOPTER to stringResource(R.string.travel_transport_type_helicopter),
                OtherTransportType.WALK to stringResource(R.string.travel_transport_type_walk),
                OtherTransportType.HORSE to stringResource(R.string.travel_transport_type_horse),
                OtherTransportType.OTHER to stringResource(R.string.travel_transport_type_other)
            )
            val currentEnum = OtherTransportType.entries.firstOrNull { it.name == type }
            // Always offer the selectable types, plus the current value if it's
            // one of the removed ones (editing an old record) — so it still shows
            // as selected instead of silently vanishing from the form.
            (SELECTABLE_TRANSPORT_TYPES + listOfNotNull(currentEnum?.takeIf { it !in SELECTABLE_TRANSPORT_TYPES })).forEach { option ->
                AppChip(label = labels.getValue(option), selected = type == option.name, onClick = { type = option.name }, variant = AppChipVariant.Outlined)
            }
        }
    }
    Spacer(Modifier.height(Space12))

    if (!isOwn) {
        AutocompleteTextField(
            value = company,
            onValueChange = { company = it },
            label = stringResource(R.string.travel_transport_field_company),
            category = AutocompleteCategory.TRANSPORT_COMPANY,
            capitalization = KeyboardCapitalization.Words
        )
        Spacer(Modifier.height(Space12))
    }

    Row(horizontalArrangement = Arrangement.spacedBy(Space8)) {
        // Reuses the same curated cities table (IBGE + GeoNames) CitySelector
        // already uses for the travel's own destination field, instead of the
        // free-text-only AutocompleteTextField(category = CITY) this used before
        // — same source of truth for "what is a city" everywhere in the app.
        // origin/destination stay flat Strings (no schema change): the picked
        // city/state/country are combined into the same "Cidade, UF, País" text
        // this field already stored.
        CitySelector(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.travel_transport_field_origin),
            city = origin,
            state = null,
            country = null,
            onSelect = { origin = formatCityStateCountry(it.city, it.state, it.country) },
            onClear = { origin = "" }
        )
        CitySelector(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.travel_transport_field_destination),
            city = destination,
            state = null,
            country = null,
            onSelect = { destination = formatCityStateCountry(it.city, it.state, it.country) },
            onClear = { destination = "" }
        )
    }
    Spacer(Modifier.height(Space12))

    // Outro Transporte: Data + Localizador lado a lado. Meios Próprios: Data
    // sozinha na linha (não há Localizador nessa categoria).
    if (!isOwn) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space12)) {
            Column(modifier = Modifier.weight(1f)) {
                FormLabel(stringResource(R.string.travel_transport_field_date))
                SelectorButton(
                    text = if (date.isBlank()) stringResource(R.string.flight_form_select_date) else formatDateDisplay(date),
                    isPlaceholder = date.isBlank(),
                    onClick = { showDatePicker = true }
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                AppTextField(
                    value = locator,
                    onValueChange = { locator = it.uppercase().take(16) },
                    label = stringResource(R.string.travel_transport_field_locator),
                    placeholder = stringResource(R.string.label_optional)
                )
            }
        }
    } else {
        Column {
            FormLabel(stringResource(R.string.travel_transport_field_date))
            SelectorButton(
                text = if (date.isBlank()) stringResource(R.string.flight_form_select_date) else formatDateDisplay(date),
                isPlaceholder = date.isBlank(),
                onClick = { showDatePicker = true }
            )
        }
    }
    if (date.isNotBlank() && !dateInRange) {
        Text(
            text = stringResource(R.string.travel_error_date_out_of_range),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
    Spacer(Modifier.height(Space12))

    Row(horizontalArrangement = Arrangement.spacedBy(Space12)) {
        Column(modifier = Modifier.weight(1f)) {
            FormLabel(stringResource(R.string.flight_form_departure_time))
            SelectorButton(
                text = if (time.isBlank()) stringResource(R.string.flight_form_select_time) else time,
                isPlaceholder = time.isBlank(),
                onClick = { showTimePicker = true }
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            FormLabel(stringResource(R.string.flight_form_arrival_time))
            SelectorButton(
                text = if (arrivalTime.isBlank()) stringResource(R.string.flight_form_select_time) else arrivalTime,
                isPlaceholder = arrivalTime.isBlank(),
                onClick = { showArrivalTimePicker = true }
            )
        }
    }
    Spacer(Modifier.height(Space12))

    // AJUSTE (Valor Pago + Código de Confirmação): só para "Outro Transporte" —
    // "Meios Próprios" não tem contraparte a pagar/confirmar.
    if (!isOwn) {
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
                label = stringResource(R.string.label_confirmation_code),
                placeholder = stringResource(R.string.label_optional),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(Space12))
    }

    AppTextField(
        value = notes,
        onValueChange = { notes = it },
        label = stringResource(R.string.label_notes),
        placeholder = stringResource(R.string.label_optional),
        singleLine = false
    )
    Spacer(Modifier.height(Space12))

    FormLabel(stringResource(R.string.travel_transport_field_direction))
    Row(horizontalArrangement = Arrangement.spacedBy(Space8)) {
        FlightType.entries.forEach { option ->
            AppChip(
                label = stringResource(option.labelResId),
                selected = direction == option,
                onClick = { direction = option },
                variant = AppChipVariant.Outlined
            )
        }
    }
    Spacer(Modifier.height(Space20))

    PrimaryButton(
        text = stringResource(R.string.action_save),
        enabled = canSave,
        onClick = {
            if (sameTime) {
                showSameTimeError = true
            } else {
                onSave(
                    TravelOtherTransportEntity(
                        id = editing?.id ?: UUID.randomUUID().toString(),
                        travelId = travelId,
                        type = type,
                        company = if (isOwn) "" else company.trim(),
                        origin = origin.trim(),
                        destination = destination.trim(),
                        locator = if (isOwn) null else locator.trim().ifBlank { null },
                        date = date,
                        time = time,
                        directionType = direction.name,
                        createdAt = editing?.createdAt ?: System.currentTimeMillis(),
                        arrivalTime = arrivalTime.trim().ifBlank { null },
                        category = category.name,
                        notes = notes.trim().ifBlank { null },
                        paidAmountMinor = if (isOwn) null else MoneyInput.parseToMinor(paidAmountRawText),
                        paidCurrency = if (!isOwn && MoneyInput.parseToMinor(paidAmountRawText) != null) paidCurrency.code else null,
                        confirmationCode = if (isOwn) null else confirmationCode.trim().ifBlank { null },
                        linkedExpenseId = editing?.linkedExpenseId
                    )
                )
            }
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
    SecondaryButton(text = stringResource(R.string.action_cancel), onClick = onCancel, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(Space20))

    if (showDatePicker) {
        val initialMillis = runCatching {
            java.time.LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull() ?: java.time.LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val rangeStartMillis = runCatching {
            java.time.LocalDate.parse(travelStartDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
        val rangeEndMillis = runCatching {
            java.time.LocalDate.parse(travelEndDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    (rangeStartMillis == null || utcTimeMillis >= rangeStartMillis) &&
                        (rangeEndMillis == null || utcTimeMillis <= rangeEndMillis)
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { Text("OK", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        ) { DatePicker(state = datePickerState) }
    }

    if (showTimePicker) {
        val parts = time.split(":")
        val timePickerState = rememberTimePickerState(
            initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 12,
            initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.flight_form_departure_time), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    time = "${timePickerState.hour.toString().padStart(2, '0')}:${timePickerState.minute.toString().padStart(2, '0')}"
                    showTimePicker = false
                }) { Text("OK", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showArrivalTimePicker) {
        val parts = arrivalTime.split(":")
        val timePickerState = rememberTimePickerState(
            initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 12,
            initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showArrivalTimePicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.flight_form_arrival_time), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    arrivalTime = "${timePickerState.hour.toString().padStart(2, '0')}:${timePickerState.minute.toString().padStart(2, '0')}"
                    showArrivalTimePicker = false
                }) { Text("OK", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showArrivalTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showSameTimeError) {
        AlertDialog(
            onDismissRequest = { showSameTimeError = false },
            containerColor = MaterialTheme.colorScheme.surface,
            text = { Text(stringResource(R.string.travel_transport_error_same_time), color = MaterialTheme.colorScheme.onSurface) },
            confirmButton = {
                TextButton(onClick = { showSameTimeError = false }) { Text("OK", color = MaterialTheme.colorScheme.primary) }
            }
        )
    }
}
