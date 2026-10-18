package com.dantweet.loungeflightcontrol.ui.screens.travel_detail

import android.content.Context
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.TravelCarRentalEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelLodgingEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelOtherTransportEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.domain.model.TravelCategory
import com.dantweet.loungeflightcontrol.domain.model.TravelTimelineDay
import com.dantweet.loungeflightcontrol.domain.model.TravelTimelineItem
import com.dantweet.loungeflightcontrol.domain.model.toTravelCategories
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import com.dantweet.loungeflightcontrol.domain.util.toTitleCasePt
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseCategory
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.ui.components.AppChip
import com.dantweet.loungeflightcontrol.ui.components.AppChipVariant
import com.dantweet.loungeflightcontrol.ui.components.AppDeleteDialog
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.expense_form.ExpensePrefill
import com.dantweet.loungeflightcontrol.ui.screens.expense_form.ExpenseFormViewModel
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightType
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightsViewModel
import com.dantweet.loungeflightcontrol.ui.screens.travel_car_rental.TravelCarRentalFormSheet
import com.dantweet.loungeflightcontrol.ui.screens.travel_lodging.TravelLodgingFormSheet
import com.dantweet.loungeflightcontrol.ui.screens.travel_transport.TravelFlightLinkPicker
import com.dantweet.loungeflightcontrol.ui.screens.travel_transport.TravelTransportFormSheet
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderMedium
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.DragHandleHeight
import com.dantweet.loungeflightcontrol.ui.theme.DragHandleWidth
import com.dantweet.loungeflightcontrol.ui.theme.ShapeXS
import com.dantweet.loungeflightcontrol.ui.theme.Icon14
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space11
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space13
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space3
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.TimelineColumn
import com.dantweet.loungeflightcontrol.ui.theme.TimelineNode
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

private sealed class ActiveSheet {
    data object AddChoice : ActiveSheet()
    data object TransportFlow : ActiveSheet()
    data class EditTransport(val item: TravelOtherTransportEntity) : ActiveSheet()
    data object LinkFlightPicker : ActiveSheet()
    data object AddLodging : ActiveSheet()
    data class EditLodging(val item: TravelLodgingEntity) : ActiveSheet()
    data object AddCarRental : ActiveSheet()
    data class EditCarRental(val item: TravelCarRentalEntity) : ActiveSheet()
}

private enum class DeleteDialogMode { SIMPLE, LINKED }

/**
 * AJUSTE (confirmação de exclusão): guarda o registro que o usuário tocou em
 * "Excluir" até ele confirmar/cancelar — [linkedExpenseId]/[onDelete] cobrem
 * os 3 tipos de registro sem precisar de um `when` por tipo na hora de excluir.
 */
private data class PendingDeleteRecord(
    val linkedExpenseId: String?,
    val onDelete: () -> Unit
)

@Composable
fun TravelDetailScreen(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDeleted: () -> Unit,
    onNavigateToFlightForm: () -> Unit,
    onOpenExpenses: (String) -> Unit,
    // AJUSTE (Guia contextual à viagem): recebe o travelId — abre a tela
    // contextual de Guia daquela viagem (todas as cidades cadastradas nela).
    onOpenTravelGuide: (String) -> Unit,
    // AJUSTE (Valor Pago → Despesas): abre "Adicionar despesa" (expenseId
    // nulo) ou a edição de uma despesa já existente (expenseId não-nulo, ver
    // AJUSTE de vínculo), fora do fluxo normal Despesas → Adicionar — usada só
    // quando o usuário confirma a pergunta pós-salvar de Hospedagem/Aluguel de
    // Carro/Outro Transporte.
    onOpenExpenseForm: (travelId: String, expenseId: String?) -> Unit,
    viewModel: TravelDetailViewModel = hiltViewModel(),
    flightsViewModel: FlightsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }
    var deleteDialogMode by remember { mutableStateOf<DeleteDialogMode?>(null) }
    // AJUSTE (vínculo Voo → Despesas): movido para TravelDetailViewModel — ver
    // a documentação de PendingExpenseAction/resolveExpenseAction lá. Aqui só
    // se observa o StateFlow, igual a qualquer outro estado do uiState.
    val pendingExpenseAction by viewModel.pendingExpenseAction.collectAsStateWithLifecycle()
    // AJUSTE (confirmação de exclusão): Hospedagem/Aluguel de Carro/Outro
    // Transporte não excluem mais direto ao tocar "Excluir" — aguardam
    // confirmação (com aviso extra se houver despesa vinculada).
    var pendingDeleteRecord by remember { mutableStateOf<PendingDeleteRecord?>(null) }

    val travel = state.travel

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(
            title = travel?.name?.takeIf { it.isNotBlank() } ?: travel?.destinationCity.orEmpty(),
            onBack = onBack
        ) {
            if (!state.isEmpty) {
                TopBarIcon(icon = AppIcons.Add, contentDescription = stringResource(R.string.travel_detail_add), tint = MaterialTheme.colorScheme.primary) {
                    activeSheet = ActiveSheet.AddChoice
                }
            }
            TopBarIcon(icon = AppIcons.Edit, contentDescription = stringResource(R.string.action_edit)) {
                travel?.let { onEdit(it.id) }
            }
            TopBarIcon(icon = AppIcons.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error) {
                scope.launch {
                    deleteDialogMode = if (viewModel.hasLinkedFlights()) DeleteDialogMode.LINKED else DeleteDialogMode.SIMPLE
                }
            }
        }

        if (travel == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth())
        } else {
            TravelHeader(
                city = travel.destinationCity,
                state = travel.destinationState,
                stateCountry = travel.stateCountry,
                extraDestinations = state.destinations,
                startDate = travel.startDate,
                endDate = travel.endDate,
                description = travel.description,
                categories = travel.categories.toTravelCategories(),
                flightCount = state.flightCount,
                busCount = state.busCount,
                trainCount = state.trainCount,
                boatCount = state.boatCount,
                helicopterCount = state.helicopterCount,
                walkCount = state.walkCount,
                horseCount = state.horseCount,
                otherTransportCount = state.otherTransportCount,
                ownTransportCount = state.ownTransportCount,
                lodgingCount = state.lodgingCount,
                carRentalCount = state.carRentalCount,
                participants = state.participants
            )

            if (state.isEmpty) {
                EmptyTravelDetail(
                    modifier = Modifier.weight(1f),
                    onAddTransport = { activeSheet = ActiveSheet.TransportFlow },
                    onAddLodging = { activeSheet = ActiveSheet.AddLodging },
                    onAddCarRental = { activeSheet = ActiveSheet.AddCarRental }
                )
            } else {
                // AJUSTE 7: rotação de CONEXÃO herda dinamicamente a rotação do voo/trecho
                // cronologicamente anterior (IDA, VOLTA ou outra CONEXÃO já resolvida),
                // calculada a partir da ordem cronológica de TODOS os voos da timeline
                // (já vem ordenada por data+hora em buildTravelTimeline/state.timeline).
                val connectionFlightRotationById = remember(state.timeline) {
                    connectionFlightRotations(state.timeline)
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space40)
                ) {
                    state.timeline.forEach { day ->
                        item(key = "header_${day.date}") {
                            Text(
                                text = formatDayHeader(day.date),
                                style = AppTextStyles.overline,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = Space8, top = Space8)
                            )
                        }
                        itemsIndexed(day.items) { index, timelineItem ->
                            TimelineItemRow(
                                item = timelineItem,
                                connectionRotationById = connectionFlightRotationById,
                                isLast = index == day.items.lastIndex,
                                onClick = {
                                    when (timelineItem) {
                                        is TravelTimelineItem.FlightItem -> {
                                            flightsViewModel.openEditForm(
                                                timelineItem.flightWithAirline.flight,
                                                travelStartDate = travel.startDate,
                                                travelEndDate = travel.endDate
                                            )
                                            onNavigateToFlightForm()
                                        }
                                        is TravelTimelineItem.TransportItem -> activeSheet = ActiveSheet.EditTransport(timelineItem.transport)
                                        is TravelTimelineItem.LodgingCheckIn -> activeSheet = ActiveSheet.EditLodging(timelineItem.lodging)
                                        is TravelTimelineItem.LodgingCheckOut -> activeSheet = ActiveSheet.EditLodging(timelineItem.lodging)
                                        is TravelTimelineItem.CarPickup -> activeSheet = ActiveSheet.EditCarRental(timelineItem.rental)
                                        is TravelTimelineItem.CarReturn -> activeSheet = ActiveSheet.EditCarRental(timelineItem.rental)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // AJUSTE (Despesas + Guia de viagem na mesma linha): mesmos dois
            // SecondaryButton de sempre (cores/bordas/ícones/tipografia/
            // comportamento preservados), agora lado a lado numa Row — Despesas
            // à esquerda, Guia de viagem à direita, cada um com peso igual —
            // em vez de empilhados, só para ganhar espaço vertical e reduzir a
            // poluição visual do rodapé. compact=true reduz o padding vertical
            // do próprio SecondaryButton (já suportado por ele) pelo mesmo motivo.
            // AJUSTE (posicionamento): navigationBarsPadding() depois do padding
            // vertical, mesmo padrão já usado no rodapé de TravelEditScreen — evita
            // que a barra de navegação do Android sobreponha o botão, com um
            // pequeno espaçamento acima dela.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = Space16, vertical = Space12)
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(Space8)
            ) {
                SecondaryButton(
                    text = stringResource(R.string.travel_detail_expenses),
                    onClick = { onOpenExpenses(travel.id) },
                    // AJUSTE (ícone Despesas): Receipt (recibo) em vez de Payments —
                    // associação visual mais clara com despesas/gastos.
                    icon = AppIcons.Receipt,
                    modifier = Modifier.weight(1f),
                    compact = true
                )
                SecondaryButton(
                    text = stringResource(R.string.travel_detail_guide),
                    onClick = { onOpenTravelGuide(travel.id) },
                    icon = AppIcons.Explore,
                    modifier = Modifier.weight(1f),
                    compact = true
                )
            }
        }
    }

    }

    when (val sheet = activeSheet) {
        ActiveSheet.AddChoice -> TravelAddChoiceSheet(
            onTransport = { activeSheet = ActiveSheet.TransportFlow },
            onLodging = { activeSheet = ActiveSheet.AddLodging },
            onCarRental = { activeSheet = ActiveSheet.AddCarRental },
            onDismiss = { activeSheet = null }
        )
        ActiveSheet.TransportFlow -> travel?.let {
            TravelTransportFormSheet(
                editing = null,
                travelId = it.id,
                defaultDate = it.startDate,
                travelStartDate = it.startDate,
                travelEndDate = it.endDate,
                onNewFlight = {
                    activeSheet = null
                    flightsViewModel.openAddForm(it.startDate, travelStartDate = it.startDate, travelEndDate = it.endDate)
                    onNavigateToFlightForm()
                },
                onLinkExisting = { activeSheet = ActiveSheet.LinkFlightPicker },
                onSave = { entity ->
                    viewModel.saveTransport(entity)
                    activeSheet = null
                    viewModel.resolveExpenseAction(transportExpensePrefill(context, entity), entity.linkedExpenseId) { newId ->
                        viewModel.saveTransport(entity.copy(linkedExpenseId = newId))
                    }
                },
                onDelete = null,
                onDismiss = { activeSheet = null }
            )
        }
        is ActiveSheet.EditTransport -> travel?.let {
            TravelTransportFormSheet(
                editing = sheet.item,
                travelId = it.id,
                travelStartDate = it.startDate,
                travelEndDate = it.endDate,
                onNewFlight = {},
                onLinkExisting = {},
                onSave = { entity ->
                    viewModel.saveTransport(entity)
                    activeSheet = null
                    viewModel.resolveExpenseAction(transportExpensePrefill(context, entity), entity.linkedExpenseId) { newId ->
                        viewModel.saveTransport(entity.copy(linkedExpenseId = newId))
                    }
                },
                onDelete = { id ->
                    activeSheet = null
                    pendingDeleteRecord = PendingDeleteRecord(sheet.item.linkedExpenseId) { viewModel.deleteTransport(id) }
                },
                onDismiss = { activeSheet = null }
            )
        }
        ActiveSheet.LinkFlightPicker -> travel?.let {
            TravelFlightLinkPicker(
                flights = state.linkableFlights,
                travelStartDate = it.startDate,
                travelEndDate = it.endDate,
                onSelect = { id -> viewModel.linkFlight(id); activeSheet = null },
                onNewFlight = {
                    activeSheet = null
                    flightsViewModel.openAddForm(it.startDate, travelStartDate = it.startDate, travelEndDate = it.endDate)
                    onNavigateToFlightForm()
                },
                onDismiss = { activeSheet = null }
            )
        }
        ActiveSheet.AddLodging -> travel?.let {
            TravelLodgingFormSheet(
                travelId = it.id,
                editing = null,
                defaultCheckInDate = it.startDate,
                defaultCheckOutDate = it.endDate,
                defaultCity = it.destinationCity,
                defaultStateCountry = it.stateCountry.orEmpty(),
                defaultState = it.destinationState,
                travelStartDate = it.startDate,
                travelEndDate = it.endDate,
                onSave = { entity ->
                    viewModel.saveLodging(entity)
                    activeSheet = null
                    viewModel.resolveExpenseAction(lodgingExpensePrefill(context, entity), entity.linkedExpenseId) { newId ->
                        viewModel.saveLodging(entity.copy(linkedExpenseId = newId))
                    }
                },
                onDelete = null,
                onDismiss = { activeSheet = null }
            )
        }
        is ActiveSheet.EditLodging -> travel?.let {
            TravelLodgingFormSheet(
                travelId = it.id,
                editing = sheet.item,
                travelStartDate = it.startDate,
                travelEndDate = it.endDate,
                onSave = { entity ->
                    viewModel.saveLodging(entity)
                    activeSheet = null
                    viewModel.resolveExpenseAction(lodgingExpensePrefill(context, entity), entity.linkedExpenseId) { newId ->
                        viewModel.saveLodging(entity.copy(linkedExpenseId = newId))
                    }
                },
                onDelete = { id ->
                    activeSheet = null
                    pendingDeleteRecord = PendingDeleteRecord(sheet.item.linkedExpenseId) { viewModel.deleteLodging(id) }
                },
                onDismiss = { activeSheet = null }
            )
        }
        ActiveSheet.AddCarRental -> travel?.let {
            TravelCarRentalFormSheet(
                travelId = it.id,
                editing = null,
                defaultPickupDate = it.startDate,
                defaultReturnDate = it.endDate,
                travelStartDate = it.startDate,
                travelEndDate = it.endDate,
                onSave = { entity ->
                    viewModel.saveCarRental(entity)
                    activeSheet = null
                    viewModel.resolveExpenseAction(carRentalExpensePrefill(context, entity), entity.linkedExpenseId) { newId ->
                        viewModel.saveCarRental(entity.copy(linkedExpenseId = newId))
                    }
                },
                onDelete = null,
                onDismiss = { activeSheet = null }
            )
        }
        is ActiveSheet.EditCarRental -> travel?.let {
            TravelCarRentalFormSheet(
                travelId = it.id,
                editing = sheet.item,
                travelStartDate = it.startDate,
                travelEndDate = it.endDate,
                onSave = { entity ->
                    viewModel.saveCarRental(entity)
                    activeSheet = null
                    viewModel.resolveExpenseAction(carRentalExpensePrefill(context, entity), entity.linkedExpenseId) { newId ->
                        viewModel.saveCarRental(entity.copy(linkedExpenseId = newId))
                    }
                },
                onDelete = { id ->
                    activeSheet = null
                    pendingDeleteRecord = PendingDeleteRecord(sheet.item.linkedExpenseId) { viewModel.deleteCarRental(id) }
                },
                onDismiss = { activeSheet = null }
            )
        }
        null -> Unit
    }

    // AJUSTE (Valor Pago → Despesas + vínculo; extraído para Voos): "Deseja
    // registrar..."/"Deseja atualizar..." — ver PendingExpenseActionDialogs
    // (abaixo, neste arquivo) para a lógica completa, agora reaproveitada
    // também pelo onSaved da rota FlightForm em AppNavGraph.kt.
    travel?.let { currentTravel ->
        PendingExpenseActionDialogs(
            pendingAction = pendingExpenseAction,
            travelId = currentTravel.id,
            onDismiss = { viewModel.clearPendingExpenseAction() },
            onOpenExpenseForm = onOpenExpenseForm
        )
    }

    // AJUSTE (confirmação de exclusão): Hospedagem/Aluguel de Carro/Outro
    // Transporte sempre pedem confirmação antes de excluir. Sem despesa
    // vinculada, confirmação simples. Com despesa vinculada, oferece excluir
    // junto (confirmButton) ou preservá-la (extraContent) — mesmo padrão de
    // 3 opções já usado no delete de Viagem com voos vinculados.
    pendingDeleteRecord?.let { pending ->
        if (pending.linkedExpenseId == null) {
            AppDeleteDialog(
                title = stringResource(R.string.travel_record_delete_simple_title),
                onConfirm = { pendingDeleteRecord = null; pending.onDelete() },
                onDismiss = { pendingDeleteRecord = null }
            )
        } else {
            AppDeleteDialog(
                title = stringResource(R.string.travel_record_delete_linked_title),
                intro = stringResource(R.string.travel_record_delete_linked_body),
                confirmLabel = stringResource(R.string.travel_record_delete_with_expense),
                onConfirm = {
                    pendingDeleteRecord = null
                    pending.onDelete()
                    viewModel.deleteLinkedExpense(pending.linkedExpenseId)
                },
                onDismiss = { pendingDeleteRecord = null },
                extraContent = {
                    TextButton(
                        onClick = { pendingDeleteRecord = null; pending.onDelete() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(R.string.travel_record_delete_keep_expense),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            )
        }
    }

    deleteDialogMode?.let { mode ->
        if (mode == DeleteDialogMode.SIMPLE) {
            AppDeleteDialog(
                title = stringResource(R.string.travel_delete_simple_title),
                onConfirm = { deleteDialogMode = null; viewModel.deleteAll(onDeleted) },
                onDismiss = { deleteDialogMode = null }
            )
        } else {
            AppDeleteDialog(
                title = stringResource(R.string.travel_delete_linked_title),
                items = listOfNotNull(
                    stringResource(R.string.travel_delete_item_flights, state.flightCount).takeIf { state.flightCount > 0 },
                    stringResource(R.string.travel_delete_item_lodgings, state.lodgingCount).takeIf { state.lodgingCount > 0 },
                    stringResource(R.string.travel_delete_item_car_rentals, state.carRentalCount).takeIf { state.carRentalCount > 0 }
                ),
                confirmLabel = stringResource(R.string.travel_delete_all),
                onConfirm = { deleteDialogMode = null; viewModel.deleteAll(onDeleted) },
                onDismiss = { deleteDialogMode = null },
                extraContent = {
                    TextButton(
                        onClick = { deleteDialogMode = null; viewModel.deleteKeepingFlights(onDeleted) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            stringResource(R.string.travel_delete_keep_flights),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TravelAddChoiceSheet(
    onTransport: () -> Unit,
    onLodging: () -> Unit,
    onCarRental: () -> Unit,
    onDismiss: () -> Unit
) {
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
                .padding(horizontal = Space16)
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
                text = stringResource(R.string.travel_detail_add),
                style = AppTextStyles.sheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(Space20))
            AddChoiceRow(icon = AppIcons.Flight, label = stringResource(R.string.travel_detail_add_transport), onClick = onTransport)
            Spacer(Modifier.height(Space8))
            AddChoiceRow(icon = AppIcons.Hotel, label = stringResource(R.string.travel_detail_add_lodging), onClick = onLodging)
            Spacer(Modifier.height(Space8))
            AddChoiceRow(icon = AppIcons.DirectionsCar, label = stringResource(R.string.travel_detail_add_car_rental), onClick = onCarRental)
            Spacer(Modifier.height(Space20 + Space20))
        }
    }
}

@Composable
private fun AddChoiceRow(icon: ImageVector, label: String, onClick: () -> Unit) {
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
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon20))
        Text(text = label, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Icon(AppIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(Icon18))
    }
}

@Composable
private fun TopBarIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(Icon40)
            .clip(CircleShape)
            .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(Icon20))
    }
    Spacer(Modifier.width(Space8))
}

@Composable
private fun DestinationRow(city: String, state: String?, stateCountry: String?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space4)) {
        Icon(imageVector = AppIcons.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Icon16))
        val place = formatCityStateCountry(city, state, stateCountry)
        Text(text = place, style = AppTextStyles.airportFull, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TravelHeader(
    city: String,
    state: String?,
    stateCountry: String?,
    extraDestinations: List<TravelDestinationEntity>,
    startDate: String,
    endDate: String,
    description: String?,
    categories: List<TravelCategory>,
    flightCount: Int,
    busCount: Int,
    trainCount: Int,
    boatCount: Int,
    helicopterCount: Int,
    walkCount: Int,
    horseCount: Int,
    otherTransportCount: Int,
    ownTransportCount: Int,
    lodgingCount: Int,
    carRentalCount: Int,
    participants: List<TripParticipantEntity>
) {
    // AJUSTE (recolher/expandir viajantes): oculto por padrão — só o indicador
    // de contagem aparece de início; tocar nele expande/recolhe os chips de
    // nome na própria tela (sem pop-up, sem navegação).
    var participantsExpanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = Space16, vertical = Space12)
    ) {
        DestinationRow(city = city, state = state, stateCountry = stateCountry)
        extraDestinations.forEach { destination ->
            DestinationRow(city = destination.city, state = destination.state, stateCountry = destination.stateCountry)
        }
        Text(
            text = "${formatDateDisplay(startDate)} • ${formatDateDisplay(endDate)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space4)
        )
        if (!description.isNullOrBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = Space4)
            )
        }
        Row(
            modifier = Modifier
                .padding(top = Space12)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Space20)
        ) {
            // Every indicator only ever appears when its count is greater than
            // zero — never a zeroed-out chip cluttering the header.
            if (flightCount > 0) IndicatorChip(icon = AppIcons.Flight, count = flightCount)
            if (lodgingCount > 0) IndicatorChip(icon = AppIcons.Hotel, count = lodgingCount)
            if (carRentalCount > 0) IndicatorChip(icon = AppIcons.DirectionsCar, count = carRentalCount)
            if (ownTransportCount > 0) IndicatorChip(icon = AppIcons.Car, count = ownTransportCount)
            if (busCount > 0) IndicatorChip(icon = transportTypeIcon("BUS"), count = busCount)
            if (trainCount > 0) IndicatorChip(icon = transportTypeIcon("TRAIN"), count = trainCount)
            if (boatCount > 0) IndicatorChip(icon = transportTypeIcon("BOAT"), count = boatCount)
            if (helicopterCount > 0) IndicatorChip(icon = transportTypeIcon("HELICOPTER"), count = helicopterCount)
            if (walkCount > 0) IndicatorChip(icon = transportTypeIcon("WALK"), count = walkCount)
            if (horseCount > 0) IndicatorChip(icon = transportTypeIcon("HORSE"), count = horseCount)
            if (otherTransportCount > 0) IndicatorChip(icon = transportTypeIcon("OTHER"), count = otherTransportCount)
            // AJUSTE (Viajantes): sempre > 0 (proprietário é obrigatório em toda
            // viagem), então este indicador aparece incondicionalmente, ao lado dos
            // demais indicadores do resumo — sem redesenhar o cabeçalho.
            // AJUSTE (recolher/expandir viajantes): tocar no indicador alterna a
            // lista de chips abaixo. AJUSTE (affordance visual): seta ao lado da
            // contagem, mesmo padrão de troca ChevronDown/ChevronUp já usado em
            // TravelsScreen/SettlementsScreen/TravelerProfileScreen, na cor de
            // destaque do app — deixa claro que o indicador é tocável.
            Row(
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { participantsExpanded = !participantsExpanded }
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IndicatorChip(icon = AppIcons.Person, count = participants.size)
                Icon(
                    imageVector = if (participantsExpanded) AppIcons.ChevronUp else AppIcons.ChevronDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Icon18)
                )
            }
        }
        if (categories.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(top = Space12),
                horizontalArrangement = Arrangement.spacedBy(Space8),
                verticalArrangement = Arrangement.spacedBy(Space8)
            ) {
                categories.forEach { category ->
                    AppChip(label = stringResource(category.labelResId), selected = true, variant = AppChipVariant.Outlined)
                }
            }
        }
        if (participantsExpanded && participants.isNotEmpty()) {
            // AJUSTE (ordenação): o dono (usuário do app) sempre primeiro, os
            // demais em ordem alfabética pelo nome.
            val sortedParticipants = participants.sortedWith(
                compareByDescending<TripParticipantEntity> { it.isOwner }.thenBy { it.name.normalizeForSearch() }
            )
            FlowRow(
                modifier = Modifier.padding(top = Space12),
                horizontalArrangement = Arrangement.spacedBy(Space8),
                verticalArrangement = Arrangement.spacedBy(Space8)
            ) {
                sortedParticipants.forEach { participant ->
                    val label = if (participant.isOwner) {
                        "${participant.name} (${stringResource(R.string.travel_field_participant_owner_tag)})"
                    } else {
                        participant.name
                    }
                    AppChip(label = label, selected = false, variant = AppChipVariant.Outlined)
                }
            }
        }
    }
}

/** Single source of truth for a `TravelOtherTransportEntity.type` → icon mapping. */
private fun transportTypeIcon(type: String): ImageVector = when (type) {
    "TRAIN" -> AppIcons.Train
    "BOAT" -> AppIcons.DirectionsBoat
    "HELICOPTER" -> AppIcons.Helicopter
    "WALK" -> AppIcons.Walk
    "HORSE" -> AppIcons.Horse
    "OTHER" -> AppIcons.Commute
    else -> AppIcons.DirectionsBus
}

/** Single source of truth for a "Meios Próprios" `type` → icon mapping. */
private fun ownTransportTypeIcon(type: String): ImageVector = when (type) {
    "MOTORCYCLE" -> AppIcons.Motorcycle
    "BICYCLE" -> AppIcons.Bicycle
    "OTHER" -> AppIcons.Commute
    else -> AppIcons.Car
}

/** Single source of truth for a "Meios Próprios" `type` → label mapping. */
private fun ownTransportTypeLabel(type: String): Int = when (type) {
    "MOTORCYCLE" -> R.string.own_transport_type_motorcycle
    "BICYCLE" -> R.string.own_transport_type_bicycle
    "OTHER" -> R.string.own_transport_type_other
    else -> R.string.own_transport_type_car
}

// AJUSTE (Valor Pago → Despesas): mesmo mapeamento tipo→rótulo já usado nos
// próprios formulários de Hospedagem/Outro Transporte (TravelLodgingFormSheet/
// TravelTransportFormSheet), só que via Context em vez de stringResource —
// essas funções são chamadas de dentro de callbacks onSave (não-@Composable),
// mesmo padrão de AppIcons.amenityLabel(context, tipo).
private fun lodgingTypeLabel(context: Context, type: String): String = context.getString(
    when (type) {
        "HOTEL" -> R.string.travel_lodging_type_hotel
        "AIRBNB" -> R.string.travel_lodging_type_airbnb
        "BOOKING" -> R.string.travel_lodging_type_booking
        "POUSADA" -> R.string.travel_lodging_type_pousada
        "HOSTEL" -> R.string.travel_lodging_type_hostel
        "MOTEL" -> R.string.travel_lodging_type_motel
        "CASA_OUTROS" -> R.string.travel_lodging_type_casa_outros
        else -> R.string.travel_lodging_type_other
    }
)

private fun otherTransportTypeLabelForExpense(context: Context, type: String): String = context.getString(
    when (type) {
        "BUS" -> R.string.travel_transport_type_bus
        "TRAIN" -> R.string.travel_transport_type_train
        "BOAT" -> R.string.travel_transport_type_boat
        "HELICOPTER" -> R.string.travel_transport_type_helicopter
        "WALK" -> R.string.travel_transport_type_walk
        "HORSE" -> R.string.travel_transport_type_horse
        else -> R.string.travel_transport_type_other
    }
)

/**
 * AJUSTE (Valor Pago → Despesas, 3.5/3.6): null quando o registro não tem
 * Valor Pago preenchido (nenhuma pergunta é exibida nesse caso). Descrição
 * automática: "[Tipo] [Nome]" para Hospedagem, "Aluguel de Carro [Agência]",
 * "[Tipo] [Companhia]" para Outro Transporte — usuário pode editar antes de
 * salvar. Data usa a data do próprio registro (check-in/retirada/partida).
 */
/**
 * AJUSTE (vínculo Voo → Despesas): extraído do corpo de [TravelDetailScreen]
 * para ser reaproveitado também pelo `onSaved` da rota `Screen.FlightForm`
 * (`AppNavGraph.kt`) — o formulário de voo é uma rota de navegação
 * independente desta tela, então a mesma confirmação "Deseja
 * registrar/atualizar..." precisa poder aparecer também enquanto o usuário
 * ainda está em `FlightFormScreen` (ex.: após "Adicionar Volta"), não só
 * quando ele volta para esta tela. [pendingAction] vem de
 * `TravelDetailViewModel.pendingExpenseAction` em ambos os lugares.
 * Cancelar/Não nunca altera o registro original (já salvo antes desta
 * pergunta) nem a despesa já existente.
 */
@Composable
fun PendingExpenseActionDialogs(
    pendingAction: PendingExpenseAction?,
    travelId: String,
    onDismiss: () -> Unit,
    onOpenExpenseForm: (travelId: String, expenseId: String?) -> Unit
) {
    val scope = rememberCoroutineScope()
    when (pendingAction) {
        is PendingExpenseAction.Create -> AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.expense_link_confirm_title), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(stringResource(R.string.expense_link_confirm_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    onDismiss()
                    scope.launch {
                        val newExpenseId = UUID.randomUUID().toString()
                        pendingAction.onLinked(newExpenseId)
                        ExpenseFormViewModel.pendingPrefill = pendingAction.prefill.copy(expenseId = newExpenseId)
                        onOpenExpenseForm(travelId, null)
                    }
                }) {
                    Text(stringResource(R.string.action_yes), color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_no), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
        is PendingExpenseAction.Update -> AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.expense_link_update_confirm_title), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(stringResource(R.string.expense_link_update_confirm_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    onDismiss()
                    scope.launch {
                        ExpenseFormViewModel.pendingPrefill = pendingAction.prefill
                        onOpenExpenseForm(travelId, pendingAction.expenseId)
                    }
                }) {
                    Text(stringResource(R.string.action_yes), color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_no), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
        null -> Unit
    }
}

private fun lodgingExpensePrefill(context: Context, entity: TravelLodgingEntity): ExpensePrefill? {
    val amount = entity.paidAmountMinor ?: return null
    if (amount <= 0L) return null
    val description = "${lodgingTypeLabel(context, entity.type)} ${entity.name}".trim()
    return ExpensePrefill(
        description = description,
        amountMinor = amount,
        currencyCode = entity.paidCurrency ?: ExpenseCurrency.BRL.code,
        date = entity.checkInDate,
        // AJUSTE (categoria automática ao gerar despesa a partir de item da viagem)
        category = ExpenseCategory.LODGING.name
    )
}

private fun carRentalExpensePrefill(context: Context, entity: TravelCarRentalEntity): ExpensePrefill? {
    val amount = entity.paidAmountMinor ?: return null
    if (amount <= 0L) return null
    val description = "${context.getString(R.string.expense_desc_car_rental_prefix)} ${entity.agency}".trim()
    return ExpensePrefill(
        description = description,
        amountMinor = amount,
        currencyCode = entity.paidCurrency ?: ExpenseCurrency.BRL.code,
        date = entity.pickupDate,
        // AJUSTE (categoria automática ao gerar despesa a partir de item da viagem)
        category = ExpenseCategory.TRANSPORT.name
    )
}

private fun transportExpensePrefill(context: Context, entity: TravelOtherTransportEntity): ExpensePrefill? {
    if (entity.category == "OWN") return null
    val amount = entity.paidAmountMinor ?: return null
    if (amount <= 0L) return null
    val description = "${otherTransportTypeLabelForExpense(context, entity.type)} ${entity.company}".trim()
    return ExpensePrefill(
        description = description,
        amountMinor = amount,
        currencyCode = entity.paidCurrency ?: ExpenseCurrency.BRL.code,
        date = entity.date,
        // AJUSTE (categoria automática ao gerar despesa a partir de item da viagem)
        category = ExpenseCategory.TRANSPORT.name
    )
}

@Composable
private fun IndicatorChip(icon: ImageVector, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space4)) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
        Text(text = count.toString(), style = AppTextStyles.statValue, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun EmptyTravelDetail(
    modifier: Modifier = Modifier,
    onAddTransport: () -> Unit,
    onAddLodging: () -> Unit,
    onAddCarRental: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Space40),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.travel_detail_empty_title),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Space20)
        )
        PrimaryButton(text = stringResource(R.string.travel_detail_add_transport), onClick = onAddTransport, icon = AppIcons.Flight)
        Spacer(Modifier.height(Space12))
        SecondaryButton(text = stringResource(R.string.travel_detail_add_lodging), onClick = onAddLodging, icon = AppIcons.Hotel)
        Spacer(Modifier.height(Space12))
        SecondaryButton(text = stringResource(R.string.travel_detail_add_car_rental), onClick = onAddCarRental, icon = AppIcons.DirectionsCar)
    }
}

@Composable
private fun TimelineItemRow(
    item: TravelTimelineItem,
    connectionRotationById: Map<String, Float>,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val (icon, title, subtitle, time, tag, iconRotation) = timelineDisplayInfo(item, connectionRotationById)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space12)) {
        Column(modifier = Modifier.width(TimelineColumn), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(TimelineNode)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(BorderMedium, MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon14).rotate(iconRotation))
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(BorderMedium)
                        .weight(1f)
                        .padding(vertical = Space4)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = Space12)
                .clip(ShapeM)
                .background(AppTheme.colors.surface1)
                .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = Space13, vertical = Space11),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space3)) {
                Text(text = title, style = AppTextStyles.historyName, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = subtitle, style = AppTextStyles.historyMeta, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (time != null || tag != null) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Space2)) {
                    if (time != null) {
                        Text(text = time, style = AppTextStyles.historyBadge, color = MaterialTheme.colorScheme.primary)
                    }
                    if (tag != null) {
                        Text(text = tag, style = AppTextStyles.tripBadge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private data class TimelineDisplayInfo(val icon: ImageVector, val title: String, val subtitle: String, val time: String?, val tag: String? = null, val iconRotation: Float = 0f)

/** AppIcons.Flight points UP at 0° rotation. IDA rotates it 90° clockwise to
 *  point right, VOLTA rotates it 90° counter-clockwise to point left. CONEXÃO
 *  não tem rotação fixa — ver [connectionFlightRotations] — herda
 *  dinamicamente a rotação do voo cronologicamente anterior na timeline. */
private fun FlightType.iconRotationDegrees(): Float = when (this) {
    FlightType.IDA -> 90f
    FlightType.VOLTA -> -90f
    FlightType.CONEXAO -> 0f
}

/**
 * AJUSTE 7: para cada voo de tipo CONEXÃO, resolve a rotação do ícone como a
 * MESMA rotação do voo/trecho imediatamente anterior na ordem cronológica da
 * timeline (por data+hora completas), considerando IDA, VOLTA e outras
 * CONEXÕES já resolvidas. IDA/VOLTA continuam com rotação fixa (90°/-90°).
 * [timeline] já vem ordenada cronologicamente por dia e, dentro de cada dia,
 * por horário (ver [buildTravelTimeline]), então basta percorrer os
 * TravelTimelineDay/FlightItem na ordem em que aparecem.
 */
private fun connectionFlightRotations(timeline: List<TravelTimelineDay>): Map<String, Float> {
    var lastRotation = 0f
    val rotationByFlightId = mutableMapOf<String, Float>()
    timeline
        .flatMap { day -> day.items }
        .filterIsInstance<TravelTimelineItem.FlightItem>()
        .forEach { flightItem ->
            val flight = flightItem.flightWithAirline.flight
            val flightType = FlightType.entries.firstOrNull { it.name == flight.flightType }
            val rotation = when (flightType) {
                FlightType.IDA, FlightType.VOLTA -> flightType.iconRotationDegrees()
                FlightType.CONEXAO, null -> lastRotation
            }
            rotationByFlightId[flight.id] = rotation
            lastRotation = rotation
        }
    return rotationByFlightId
}

@Composable
private fun timelineDisplayInfo(item: TravelTimelineItem, connectionRotationById: Map<String, Float>): TimelineDisplayInfo = when (item) {
    is TravelTimelineItem.FlightItem -> {
        val flight = item.flightWithAirline.flight
        val airlineName = (item.flightWithAirline.airline?.name ?: flight.airlineIata).toTitleCasePt()
        val flightType = FlightType.entries.firstOrNull { it.name == flight.flightType }
        TimelineDisplayInfo(
            icon = AppIcons.Flight,
            title = stringResource(R.string.travel_timeline_flight_title, airlineName, flight.flightNumber),
            subtitle = "${flight.originIata} → ${flight.destinationIata}",
            time = flight.arrivalTimeLocal?.let { arrival -> "${flight.departureTimeLocal} → $arrival" } ?: flight.departureTimeLocal,
            tag = flightType?.let { stringResource(it.labelResId) },
            iconRotation = if (flightType == FlightType.CONEXAO) {
                connectionRotationById[flight.id] ?: 0f
            } else {
                flightType?.iconRotationDegrees() ?: 0f
            }
        )
    }
    is TravelTimelineItem.TransportItem -> {
        val isOwn = item.transport.category == "OWN"
        val icon = if (isOwn) ownTransportTypeIcon(item.transport.type) else transportTypeIcon(item.transport.type)
        val directionType = FlightType.entries.firstOrNull { it.name == item.transport.directionType }
        TimelineDisplayInfo(
            icon = icon,
            title = if (isOwn) stringResource(ownTransportTypeLabel(item.transport.type)) else item.transport.company,
            subtitle = "${item.transport.origin} → ${item.transport.destination}",
            time = item.transport.arrivalTime?.let { arrival -> "${item.transport.time} → $arrival" } ?: item.transport.time,
            tag = directionType?.let { stringResource(it.labelResId) }
            // Icon rotation intentionally not applied here (Correção 10) — only
            // flights rotate by direction; other-transport icons stay upright.
        )
    }
    // AJUSTE 2: same visual structure as a flight card — big title (name),
    // secondary line (place), time on the right and a chip below it — with the
    // hospedagem name as title, its city/state/country as subtitle (same
    // formatCityStateCountry helper used for destination rows above) and a
    // CHECK-IN/CHECK-OUT chip in place of the flight's IDA/VOLTA/CONEXÃO tag.
    is TravelTimelineItem.LodgingCheckIn -> TimelineDisplayInfo(
        icon = AppIcons.Hotel,
        title = item.lodging.name,
        subtitle = formatCityStateCountry(item.lodging.city, item.lodging.state, item.lodging.stateCountry),
        time = item.lodging.checkInTime,
        tag = stringResource(R.string.travel_timeline_checkin_tag)
    )
    is TravelTimelineItem.LodgingCheckOut -> TimelineDisplayInfo(
        icon = AppIcons.Hotel,
        title = item.lodging.name,
        subtitle = formatCityStateCountry(item.lodging.city, item.lodging.state, item.lodging.stateCountry),
        time = item.lodging.checkOutTime,
        tag = stringResource(R.string.travel_timeline_checkout_tag)
    )
    is TravelTimelineItem.CarPickup -> TimelineDisplayInfo(
        icon = AppIcons.DirectionsCar,
        title = stringResource(R.string.travel_timeline_pickup),
        subtitle = item.rental.agency,
        time = item.rental.pickupTime
    )
    is TravelTimelineItem.CarReturn -> TimelineDisplayInfo(
        icon = AppIcons.DirectionsCar,
        title = stringResource(R.string.travel_timeline_return),
        subtitle = item.rental.agency,
        time = item.rental.returnTime
    )
}

private fun formatDayHeader(date: String): String = runCatching {
    val localDate = LocalDate.parse(date)
    val ptBR = Locale.forLanguageTag("pt-BR")
    val month = localDate.month.getDisplayName(TextStyle.SHORT, ptBR).uppercase(ptBR)
    "${localDate.dayOfMonth} $month ${localDate.year}"
}.getOrDefault(date)
