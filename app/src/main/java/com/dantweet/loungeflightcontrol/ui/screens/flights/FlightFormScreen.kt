package com.dantweet.loungeflightcontrol.ui.screens.flights

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.notifications.GateFeature
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.util.searchAirports
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.MoneyAmountField
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.SelectorButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay
import com.dantweet.loungeflightcontrol.ui.theme.AppAlpha
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space6
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import java.time.Instant
import java.time.ZoneOffset

/**
 * Full-screen replacement for the old `FlightFormSheet` ModalBottomSheet —
 * same container pattern as `TravelEditScreen`/`CardEditScreen` (AppTopBar +
 * scrollable content + fixed bottom Save bar). All the form logic, validation,
 * API lookup and persistence still live in [FlightsViewModel]; this screen
 * only changes how it's presented. [viewModel] is shared with the caller (see
 * `AppNavGraph.kt`) so `openAddForm`/`openEditForm` called before navigating
 * here populate the exact same state this screen reads.
 */
// AJUSTE 2: airline picker pagination.
private const val AIRLINE_PAGE_SIZE = 7

// AJUSTE (redesign visual das opções de salvamento): ~30% menor que o botão
// principal ("Salvar e Adicionar Volta", largura cheia) — ver diálogo de opções.
private const val SAVE_OPTION_MINOR_WIDTH_FRACTION = 0.7f

/**
 * AJUSTE (redesign Novo Voo/Editar Voo): rótulo local só para este formulário
 * — 12sp/weight 600/OnSurfaceVariant, batendo com o protótipo ("Flight Form
 * - Handoff para Claude Code.md" seção 2) e com o mesmo peso visual do label
 * usado dentro de [AppTextField]. Mantido local (em vez de alterar o
 * `FormLabel` compartilhado de TravelFormComponents.kt, usado por Viagem/
 * Cartão/Hospedagem/etc.) para não arriscar mudar a aparência de nenhuma
 * outra tela — puramente cosmético, nenhum comportamento muda.
 */
@Composable
private fun FlightFieldLabel(text: String) {
    Text(
        text = text,
        style = AppTextStyles.fieldLabel.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = Space4)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlightFormScreen(
    viewModel: FlightsViewModel,
    onBack: () -> Unit,
    /** [exit] is true only for "Salvar e sair" — false for "Salvar e adicionar
     *  volta/conexão", where this screen stays open showing the next pre-filled form. */
    onSaved: (id: String, exit: Boolean) -> Unit,
    /** Only supplied when this screen is opened from within a trip: removes the
     *  flight from that trip's history without touching the flight itself. */
    onRemoveFromTravel: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val form = state.form
    val airlines = state.airlines

    var showExitDialog by remember { mutableStateOf(false) }
    var showAirlinePicker by remember { mutableStateOf(false) }
    var showSaveOptions by remember { mutableStateOf(false) }
    var lastSaveAction by remember { mutableStateOf(SaveFlightAction.EXIT) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDepartureTimePicker by remember { mutableStateOf(false) }
    var showArrivalTimePicker by remember { mutableStateOf(false) }
    // AJUSTE (redesign Novo Voo/Editar Voo — diálogos como bottom sheet): mesmo
    // padrão já usado em LoungeDetailScreen.kt (Access Bottom Sheet) — só troca
    // a apresentação de AlertDialog centrado para ModalBottomSheet; mesmos
    // itens/paginação/ações/onDismissRequest de antes, ver seção 4 do handoff.
    val airlineSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val saveOptionsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Keyed on the ViewModel value (not unkeyed) so this local copy re-derives
    // whenever `form.originIata`/`form.destinationIata` change — including the
    // async update that lands just after this screen's first composition, when
    // `uiState` (a shared StateFlow combining Room flows) is still catching up
    // to the `openEditForm()` call made just before navigating here. Unkeyed
    // `remember` would freeze this copy at whatever value was current on the
    // very first frame, only re-syncing if the screen is fully left and reopened.
    var originInput by remember(form.originIata) { mutableStateOf(form.originIata) }
    var destInput by remember(form.destinationIata) { mutableStateOf(form.destinationIata) }

    LaunchedEffect(form.lookupState) {
        if (form.lookupState is LookupState.Found) {
            originInput = form.originIata
            destInput = form.destinationIata
        }
    }

    // Fires exactly once per successful save — see FlightsViewModel.saveFlight().
    // `lastSaveAction` (set right before calling saveFlight()) tells the caller
    // whether to navigate away (EXIT) or stay here, since the ViewModel already
    // opened the next pre-filled form for ADD_RETURN/ADD_CONNECTION.
    LaunchedEffect(Unit) {
        viewModel.savedFlightIdEvents.collect { id -> onSaved(id, lastSaveAction == SaveFlightAction.EXIT) }
    }

    val leaveForm: () -> Unit = {
        viewModel.dismissForm()
        onBack()
    }

    val handleBack: () -> Unit = {
        if (form.hasUnsavedChanges) showExitDialog = true else leaveForm()
    }

    // Always routed through handleBack (not just when there are unsaved changes) so the
    // system Back gesture/button lands through the same onBack callback as the top-bar
    // arrow — needed for AJUSTE 7.2 (Home quick-access "Adicionar Voo" must return to
    // Home on Back). When there's nothing unsaved, handleBack() calls onBack() directly,
    // exactly what the default NavHost back behavior already did for every other entry
    // path — no observable change there.
    BackHandler { handleBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(
            title = if (form.editingFlightId == null) stringResource(R.string.flight_form_title_new) else stringResource(R.string.flight_form_title_edit),
            onBack = handleBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Space16, vertical = Space16)
        ) {
            // ── 1. Airline ──────────────────────────────────────────
            FlightFieldLabel(stringResource(R.string.flight_form_airline))
            SelectorButton(
                text = if (form.selectedAirlineIata.isBlank()) stringResource(R.string.flight_form_select_airline)
                       else airlines.firstOrNull { it.iata == form.selectedAirlineIata }
                           ?.let { "${it.iata} – ${it.name}" } ?: form.selectedAirlineIata,
                isPlaceholder = form.selectedAirlineIata.isBlank(),
                onClick = { showAirlinePicker = true },
                borderColor = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(Space10))

            // ── 2. Data do Voo + Localizador ───────────────────────────
            // AJUSTE (reorganização visual Novo Voo/Editar Voo — referência de
            // print do usuário): Data do Voo à esquerda, Localizador à direita,
            // mesma linha, mesma largura (weight 1f cada) — mesmos componentes
            // (FormLabel/SelectorButton/AppTextField), mesmo comportamento,
            // mesma validação de intervalo da viagem.
            // AJUSTE (nivelamento de altura — Data do Voo × Localizador):
            // Row mede a maior altura intrínseca entre os dois lados
            // (IntrinsicSize.Max) e ambos preenchem essa altura
            // (fillMaxHeight) — o SelectorButton ganha weight(1f) dentro da
            // sua Column para a CAIXA (não só o container) crescer até essa
            // altura; AppTextField faz o mesmo internamente via fillHeight.
            // Nenhum texto/placeholder/comportamento de seleção muda.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Space8),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    FlightFieldLabel(stringResource(R.string.flight_form_date))
                    SelectorButton(
                        modifier = Modifier.weight(1f),
                        text = if (form.date.isBlank()) stringResource(R.string.flight_form_select_date) else formatDateDisplay(form.date),
                        isPlaceholder = form.date.isBlank(),
                        onClick = { showDatePicker = true },
                        borderColor = MaterialTheme.colorScheme.outline,
                        trailingIcon = AppIcons.CalendarToday
                    )
                    if (form.date.isNotBlank() && !form.dateInTravelRange) {
                        Text(
                            text = stringResource(R.string.travel_error_date_out_of_range),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                AppTextField(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    fillHeight = true,
                    value = form.locator,
                    onValueChange = { viewModel.setLocator(it) },
                    label = stringResource(R.string.flight_form_locator),
                    placeholder = "ex: TRIPTC"
                )
            }
            Spacer(Modifier.height(Space10))

            // ── 3. Flight number + Buscar voo (Assento/Portão na linha de baixo) ──
            // AJUSTE (layout Número do voo/Assento/Buscar voo — referência de
            // print do usuário): as três colunas dividem a mesma linha, agora
            // com largura EXATAMENTE igual (weight 1f cada, antes 1.1f/0.9f/1f).
            // O botão sempre aparece na 3ª coluna, desabilitado (opaco) quando
            // ainda não é possível buscar — mesma lógica/gate (form.canLookup)
            // e o mesmo clique (viewModel.triggerManualLookup()) de antes.
            // AJUSTE (nivelamento de altura — Número do Voo × Assento ×
            // Buscar Voo): mesma técnica estrutural do grupo Data/Localizador
            // — Row mede a maior altura intrínseca entre os três (IntrinsicSize.Max)
            // e os três preenchem essa altura (fillMaxHeight). Nenhuma lógica
            // de busca, gate ou estado muda.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(Space8)
            ) {
                AppTextField(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    fillHeight = true,
                    value = form.flightNumberSuffix,
                    onValueChange = { viewModel.setFlightNumberSuffix(it.take(6)) },
                    label = stringResource(R.string.label_flight_number),
                    placeholder = "1309",
                    keyboardType = KeyboardType.Number,
                    prefix = if (form.selectedAirlineIata.isNotBlank()) {
                        {
                            Text(
                                "${form.selectedAirlineIata} ",
                                style = AppTextStyles.settingsLabel,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null
                )
                // Portão inativado (GateFeature): Assento volta para esta linha,
                // entre Número do voo e Buscar voo, como antes da v3.3.75.
                if (!GateFeature.ENABLED) {
                    AppTextField(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        fillHeight = true,
                        value = form.seat,
                        onValueChange = { viewModel.setSeat(it) },
                        label = stringResource(R.string.flight_form_seat),
                        placeholder = "6C",
                        capitalization = KeyboardCapitalization.Characters
                    )
                }
                FlightSearchButtonColumn(
                    enabled = form.canLookup,
                    onClick = { viewModel.triggerManualLookup() },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            Spacer(Modifier.height(Space10))

            // AJUSTE (Portão de embarque): Assento e Portão lado a lado, 50% cada,
            // numa linha própria — dividir a coluna do Assento entre Número/Buscar
            // deixaria cada campo estreito demais para digitar. Ambos opcionais.
            // Só com o portão ativo (GateFeature).
            if (GateFeature.ENABLED) Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(Space8)
            ) {
                AppTextField(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    fillHeight = true,
                    value = form.seat,
                    onValueChange = { viewModel.setSeat(it) },
                    label = stringResource(R.string.flight_form_seat),
                    placeholder = "6C",
                    capitalization = KeyboardCapitalization.Characters
                )
                AppTextField(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    fillHeight = true,
                    value = form.gate,
                    onValueChange = { viewModel.setGate(it) },
                    label = stringResource(R.string.flight_form_gate),
                    placeholder = "N/A",
                    capitalization = KeyboardCapitalization.Characters
                )
            }
            if (GateFeature.ENABLED) Spacer(Modifier.height(Space10))

            // ── Lookup status (Loading / Found / Error) ──────────────
            LookupStatusRow(state = form.lookupState)
            Spacer(Modifier.height(Space10))

            // ── 4. Valores pagos (dinheiro/milhas) ────────────────────
            // AJUSTE (reorganização Novo Voo/Editar Voo): movido para logo
            // abaixo de Número do Voo/Assento/Buscar Voo — mesmos componentes,
            // mesmo comportamento, ambos opcionais e independentes (nunca
            // integrado a Despesas).
            // AJUSTE (nivelamento de altura — Valor Pago em Dinheiro × Valor
            // Pago em Milhas): mesma técnica estrutural dos grupos acima —
            // Row mede a maior altura intrínseca (IntrinsicSize.Max) e os
            // dois preenchem essa altura (fillMaxHeight). O chip de moeda
            // "R$" continua existindo exatamente como antes — MoneyAmountField
            // não foi alterado além do parâmetro opt-in fillHeight (default
            // false, não afeta Hospedagem/Aluguel de Carro/Transporte).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Space8)
            ) {
                MoneyAmountField(
                    rawText = form.cashAmountRawText,
                    currency = form.cashCurrency,
                    onAmountChange = { viewModel.setCashAmountRawText(it) },
                    onCurrencySelected = { viewModel.setCashCurrency(it) },
                    label = stringResource(R.string.flight_form_cash_amount),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    fillHeight = true
                )
                AppTextField(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    fillHeight = true,
                    value = form.milesRawText,
                    onValueChange = { viewModel.setMilesRawText(it) },
                    label = stringResource(R.string.flight_form_miles_amount),
                    placeholder = "0",
                    keyboardType = KeyboardType.Number
                )
            }
            Spacer(Modifier.height(Space10))

            // ── 5. Route (origin / destination) ─────────────────────
            FlightFieldLabel(stringResource(R.string.flight_form_route))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space8),
                verticalAlignment = Alignment.Top
            ) {
                IataSearchField(
                    modifier = Modifier.weight(1f),
                    text = originInput,
                    onTextChange = { text ->
                        originInput = text.uppercase().take(20)
                        if (text.length <= 3) viewModel.setOrigin(text)
                    },
                    onSelect = { iata ->
                        originInput = iata
                        viewModel.setOrigin(iata)
                    },
                    label = stringResource(R.string.flight_form_origin),
                    placeholder = "BSB"
                )
                IataSearchField(
                    modifier = Modifier.weight(1f),
                    text = destInput,
                    onTextChange = { text ->
                        destInput = text.uppercase().take(20)
                        if (text.length <= 3) viewModel.setDestination(text)
                    },
                    onSelect = { iata ->
                        destInput = iata
                        viewModel.setDestination(iata)
                    },
                    label = stringResource(R.string.flight_form_destination),
                    placeholder = "SDU"
                )
            }
            Spacer(Modifier.height(Space10))

            // ── 6. Departure / arrival time ──────────────────────────
            Row(horizontalArrangement = Arrangement.spacedBy(Space8)) {
                Column(modifier = Modifier.weight(1f)) {
                    FlightFieldLabel(stringResource(R.string.flight_form_departure_time))
                    SelectorButton(
                        text = if (form.departureTime.isBlank()) stringResource(R.string.flight_form_select_time) else form.departureTime,
                        isPlaceholder = form.departureTime.isBlank(),
                        onClick = { showDepartureTimePicker = true },
                        borderColor = MaterialTheme.colorScheme.outline,
                        trailingIcon = AppIcons.Schedule
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    FlightFieldLabel(stringResource(R.string.flight_form_arrival_time))
                    SelectorButton(
                        text = if (form.arrivalTime.isBlank()) stringResource(R.string.flight_form_select_time) else form.arrivalTime,
                        isPlaceholder = form.arrivalTime.isBlank(),
                        onClick = { showArrivalTimePicker = true },
                        borderColor = MaterialTheme.colorScheme.outline,
                        trailingIcon = AppIcons.Schedule
                    )
                }
            }
            Spacer(Modifier.height(Space10))

            // ── 7. International ─────────────────────────────────────
            FlightFieldLabel(stringResource(R.string.flight_form_type))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeM)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
                    .padding(Space4),
                horizontalArrangement = Arrangement.spacedBy(Space4)
            ) {
                listOf(false to stringResource(R.string.flight_form_domestic), true to stringResource(R.string.flight_form_international)).forEach { (isIntl, label) ->
                    val selected = form.isInternational == isIntl
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(ShapeM)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else Color.Transparent
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { viewModel.setInternational(isIntl) }
                            )
                            .padding(vertical = Space12),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = AppTextStyles.settingsLabel,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(Space10))

            // ── 8. Flight type ───────────────────────────────────────
            FlightFieldLabel(stringResource(R.string.flight_form_type_label))
            Row(horizontalArrangement = Arrangement.spacedBy(Space8)) {
                FlightType.entries.forEach { type ->
                    val selected = form.flightType == type
                    Box(
                        modifier = Modifier
                            .clip(ShapeM)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else AppTheme.colors.surface1
                            )
                            .border(
                                BorderThin,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                ShapeM
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { viewModel.setFlightType(type) }
                            )
                            .padding(horizontal = Space12, vertical = Space8),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(type.labelResId),
                            style = AppTextStyles.city,
                            color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (form.editingFlightId != null && onRemoveFromTravel != null) {
                Spacer(Modifier.height(Space20))
                SecondaryButton(
                    text = stringResource(R.string.travel_flight_remove_from_travel),
                    onClick = onRemoveFromTravel,
                    icon = AppIcons.Delete,
                    modifier = Modifier.fillMaxWidth()
                )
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
                PrimaryButton(
                    text = if (form.isSaving) stringResource(R.string.flight_form_saving) else stringResource(R.string.flight_form_save),
                    enabled = form.canSave,
                    // AJUSTE (editar não pergunta conexão/ida/volta): essas opções só
                    // fazem sentido no fluxo de CRIAÇÃO de um voo novo — editar um voo
                    // já existente (editingFlightId != null) salva e sai diretamente,
                    // sem abrir o popup abaixo. Fluxo de criação inalterado.
                    onClick = {
                        if (form.editingFlightId != null) {
                            lastSaveAction = SaveFlightAction.EXIT
                            viewModel.saveFlight(SaveFlightAction.EXIT)
                        } else {
                            showSaveOptions = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // ── Airline picker bottom sheet ───────────────────────────────
    if (showAirlinePicker) {
        // AJUSTE 2: 7 per page, over the airlines list exactly as ordered by the
        // Companhias Aéreas screen (state.airlines already comes sorted that way) —
        // no re-sorting, no search, no manual entry, just pagination.
        var airlinePage by remember { mutableIntStateOf(0) }
        val airlinePageCount = (airlines.size + AIRLINE_PAGE_SIZE - 1) / AIRLINE_PAGE_SIZE
        val pagedAirlines = airlines.drop(airlinePage * AIRLINE_PAGE_SIZE).take(AIRLINE_PAGE_SIZE)
        ModalBottomSheet(
            onDismissRequest = { showAirlinePicker = false },
            sheetState = airlineSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(horizontal = Space16)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = Space12),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.flight_form_airline), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface)
                    IconButton(onClick = { showAirlinePicker = false }) {
                        Icon(AppIcons.Close, contentDescription = stringResource(R.string.action_close), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(Space4)) {
                    pagedAirlines.forEach { airline ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(ShapeM)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        viewModel.setAirline(airline.iata)
                                        showAirlinePicker = false
                                    }
                                )
                                .padding(horizontal = Space8, vertical = Space12),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space12)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(ShapeM)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = Space8, vertical = Space4)
                            ) {
                                Text(airline.iata, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                airline.name,
                                style = AppTextStyles.settingsLabel,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (form.selectedAirlineIata == airline.iata) {
                                Icon(AppIcons.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
                            }
                        }
                    }
                    if (airlinePageCount > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = Space8, bottom = Space16),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { airlinePage-- }, enabled = airlinePage > 0) {
                                Icon(
                                    AppIcons.ChevronLeft,
                                    contentDescription = stringResource(R.string.action_previous),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = if (airlinePage > 0) 1f else AppAlpha.Disabled)
                                )
                            }
                            Text(
                                stringResource(R.string.flight_form_airline_page, airlinePage + 1, airlinePageCount),
                                style = AppTextStyles.city,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = { airlinePage++ }, enabled = airlinePage < airlinePageCount - 1) {
                                Icon(
                                    AppIcons.ChevronRight,
                                    contentDescription = stringResource(R.string.action_next),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = if (airlinePage < airlinePageCount - 1) 1f else AppAlpha.Disabled)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ── "Salvar Voo" options bottom sheet (save-and-exit / add return / add connection) ──
    if (showSaveOptions) {
        ModalBottomSheet(
            onDismissRequest = { showSaveOptions = false },
            sheetState = saveOptionsSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            fun choose(action: SaveFlightAction) {
                showSaveOptions = false
                lastSaveAction = action
                viewModel.saveFlight(action)
            }
            // AJUSTE (destaque contextual): a ação recomendada/padrão varia com o
            // tipo do voo em edição — reaproveita form.flightType, já existente,
            // sem uma segunda classificação. Ida/Conexão → "Adicionar Volta";
            // Volta → "Salvar e Sair" (nunca uma ação de encerramento por padrão
            // quando o contexto pede uma próxima etapa).
            val highlighted = if (form.flightType == FlightType.VOLTA) SaveFlightAction.EXIT else SaveFlightAction.ADD_RETURN
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space16)
                    .padding(bottom = Space16),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space12)
            ) {
                listOf(
                    SaveFlightAction.EXIT to R.string.flight_form_save_and_exit,
                    SaveFlightAction.ADD_RETURN to R.string.flight_form_save_and_add_return,
                    SaveFlightAction.ADD_CONNECTION to R.string.flight_form_save_and_add_connection
                ).filter { (action, _) ->
                    // AJUSTE (voo de volta): ao editar/adicionar uma VOLTA, o usuário já
                    // está cadastrando a volta — não faz sentido oferecer "adicionar volta"
                    // de novo.
                    action != SaveFlightAction.ADD_RETURN || form.flightType != FlightType.VOLTA
                }.forEach { (action, labelResId) ->
                    if (action == highlighted) {
                        PrimaryButton(
                            text = stringResource(labelResId),
                            onClick = { choose(action) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        SecondaryButton(
                            text = stringResource(labelResId),
                            onClick = { choose(action) },
                            modifier = Modifier.fillMaxWidth(SAVE_OPTION_MINOR_WIDTH_FRACTION),
                            compact = true
                        )
                    }
                }
                // AJUSTE (Cancelar centralizado): mesmo texto/clique de sempre, apenas
                // centralizado na largura da sheet em vez de alinhado à direita.
                TextButton(onClick = { showSaveOptions = false }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    // ── Departure time picker ─────────────────────────────────────
    if (showDepartureTimePicker) {
        FlightTimePickerDialog(
            initialTime = form.departureTime,
            title = stringResource(R.string.flight_form_departure_time),
            onDismiss = { showDepartureTimePicker = false },
            onConfirm = { viewModel.setDepartureTime(it); showDepartureTimePicker = false }
        )
    }

    // ── Arrival time picker ───────────────────────────────────────
    if (showArrivalTimePicker) {
        FlightTimePickerDialog(
            initialTime = form.arrivalTime,
            title = stringResource(R.string.flight_form_arrival_time),
            onDismiss = { showArrivalTimePicker = false },
            onConfirm = { viewModel.setArrivalTime(it); showArrivalTimePicker = false }
        )
    }

    // ── Exit dialog ──────────────────────────────────────────────
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    stringResource(R.string.flight_form_exit_title),
                    style = AppTextStyles.sheetTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    stringResource(R.string.flight_form_exit_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { showExitDialog = false; leaveForm() }) {
                    Text(stringResource(R.string.flight_form_exit_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // ── Date picker dialog ───────────────────────────────────────
    if (showDatePicker) {
        val todayMs = java.time.LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val initialMs = runCatching {
            java.time.LocalDate.parse(form.date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrDefault(todayMs)
        val rangeStartMs = form.travelStartDate?.let {
            runCatching { java.time.LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull()
        }
        val rangeEndMs = form.travelEndDate?.let {
            runCatching { java.time.LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMs,
            selectableDates = object : androidx.compose.material3.SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    (rangeStartMs == null || utcTimeMillis >= rangeStartMs) && (rangeEndMs == null || utcTimeMillis <= rangeEndMs)
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlightTimePickerDialog(
    initialTime: String,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val parts = initialTime.split(":")
    val timePickerState = rememberTimePickerState(
        initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 12,
        initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(title, style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface)
        },
        text = { TimePicker(state = timePickerState) },
        confirmButton = {
            TextButton(onClick = {
                val h = timePickerState.hour.toString().padStart(2, '0')
                val m = timePickerState.minute.toString().padStart(2, '0')
                onConfirm("$h:$m")
            }) { Text("OK", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

/**
 * AJUSTE (layout Número do voo/Assento/Buscar voo): coluna auxiliar que
 * reserva a mesma altura de rótulo dos `AppTextField` vizinhos (label em
 * branco) para o botão alinhar na mesma linha de base — mesmo texto, mesmo
 * clique (`onClick`) e mesmo gate (`enabled = form.canLookup`) de antes,
 * só sem a linha extra vazia abaixo dos campos.
 */
@Composable
private fun FlightSearchButtonColumn(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Space6)) {
        Text(text = "", style = AppTextStyles.fieldLabel)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .alpha(if (enabled) 1f else AppAlpha.Disabled)
                .clip(ShapeM)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = enabled,
                    onClick = onClick
                )
                .padding(horizontal = Space12, vertical = Space12),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.flight_form_search_button),
                style = AppTextStyles.settingsLabel,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}

// AJUSTE (redesign Novo Voo/Editar Voo — banner de status de busca): mesmo
// mapeamento LookupState -> texto de sempre, só com ícone por estado (ver
// "Flight Form - Handoff para Claude Code.md" seção 5) — Loading usa "sync"
// girando, Found usa "check_circle" na cor Success (não mais Primary, para
// bater com o token do protótipo), ApiError/RateLimited usam "error". Nenhuma
// mudança em LookupState/FlightsViewModel.
@Composable
private fun LookupStatusRow(state: LookupState) {
    when (state) {
        LookupState.Idle -> { /* button is inline next to the flight number field */ }
        LookupState.Loading -> {
            LookupBanner(
                text = stringResource(R.string.flight_form_searching),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                icon = AppIcons.Sync,
                spinning = true
            )
        }
        LookupState.Found -> {
            LookupBanner(
                text = stringResource(R.string.flight_form_found),
                color = AppTheme.colors.success,
                icon = AppIcons.CheckCircle
            )
        }
        LookupState.NotFound -> {
            LookupBanner(stringResource(R.string.flight_form_not_found), MaterialTheme.colorScheme.onSurfaceVariant)
        }
        is LookupState.ApiError -> {
            LookupBanner(
                text = stringResource(R.string.flight_form_api_error, state.message),
                color = MaterialTheme.colorScheme.error,
                icon = AppIcons.ErrorIcon
            )
        }
        LookupState.RateLimited -> {
            LookupBanner(
                text = stringResource(R.string.flight_form_rate_limited),
                color = MaterialTheme.colorScheme.error,
                icon = AppIcons.ErrorIcon
            )
        }
    }
}

@Composable
private fun LookupBanner(text: String, color: Color, icon: ImageVector? = null, spinning: Boolean = false) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(color.copy(alpha = 0.1f))
            .padding(horizontal = Space16, vertical = Space8)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space8)) {
            if (icon != null) {
                val rotation = if (spinning) {
                    val transition = rememberInfiniteTransition(label = "lookupSpin")
                    val angle by transition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
                        label = "lookupSpinAngle"
                    )
                    angle
                } else 0f
                Icon(
                    icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier
                        .size(Icon16)
                        .graphicsLayer { rotationZ = rotation }
                )
            }
            Text(text, style = AppTextStyles.city, color = color)
        }
    }
}

@Composable
private fun IataSearchField(
    text: String,
    onTextChange: (String) -> Unit,
    onSelect: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasFocus by remember { mutableStateOf(false) }
    val suggestions = remember(text) { searchAirports(context, text) }
    // Exact IATA match for the current text — independent of ranking position,
    // used only to decide what (if anything) to show once the field loses focus.
    val exactMatch = remember(text, suggestions) {
        suggestions.firstOrNull { it.iata.equals(text.trim(), ignoreCase = true) }
    }

    Column(modifier = modifier) {
        AppTextField(
            value = text,
            onValueChange = onTextChange,
            label = label,
            placeholder = placeholder,
            capitalization = KeyboardCapitalization.Characters,
            modifier = Modifier.onFocusChanged { hasFocus = it.hasFocus }
        )
        if (hasFocus) {
            // Search state: unchanged from before — same ranking, same list.
            if (suggestions.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(top = Space4),
                    verticalArrangement = Arrangement.spacedBy(Space4)
                ) {
                    suggestions.forEach { airport ->
                        FlightIataSuggestionRow(airport, onClick = { onSelect(airport.iata) })
                    }
                }
            }
        } else if (exactMatch != null) {
            // Selected state: field lost focus and the typed text is a valid
            // IATA — show only that one airport, no suggestion list.
            Column(modifier = Modifier.padding(top = Space4)) {
                FlightIataSuggestionRow(exactMatch, onClick = null)
            }
        }
    }
}

@Composable
private fun FlightIataSuggestionRow(airport: com.dantweet.loungeflightcontrol.domain.util.Airport, onClick: (() -> Unit)?) {
    Box(
        modifier = Modifier
            .clip(ShapeM)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .let {
                if (onClick != null) {
                    it.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    it
                }
            }
            .padding(horizontal = Space8, vertical = Space4)
    ) {
        val display = if (airport.name.isNotBlank())
            "${airport.iata} - ${airport.city} - ${airport.name}"
        else
            "${airport.iata} - ${airport.city}"
        Text(text = display, style = AppTextStyles.city, color = MaterialTheme.colorScheme.primary)
    }
}
