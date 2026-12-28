package com.dantweet.loungeflightcontrol.ui.screens.history

import androidx.compose.runtime.produceState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppDeleteDialog
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.Stepper
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderMedium
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon14
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.ShapeSM
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space3
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space6
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space11
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space13
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.TimelineColumn
import com.dantweet.loungeflightcontrol.ui.theme.TimelineNode
import kotlinx.coroutines.launch

@Composable
fun HistoryScreen(
    onRegister: () -> Unit,
    onLoungeClick: (String) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var deleteId by remember { mutableStateOf<String?>(null) }
    var editItem by remember { mutableStateOf<HistoryUiItem?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .screenEnter()
        ) {
            AppTopBar(title = stringResource(R.string.history_title)) {
                Box(
                    modifier = Modifier
                        .size(Icon40)
                        .clip(CircleShape)
                        .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onRegister
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = stringResource(R.string.history_register_button),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Icon20)
                    )
                }
            }

            if (state.items.isEmpty()) {
                EmptyHistory(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space40)
                ) {
                    itemsIndexed(state.items, key = { _, item -> item.id }) { index, item ->
                        HistoryRow(
                            item = item,
                            isLast = index == state.items.lastIndex,
                            onView = { item.salaVipId?.let(onLoungeClick) },
                            onEdit = { editItem = item },
                            onDelete = { deleteId = item.id }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(Space16)
        )
    }

    deleteId?.let { id ->
        AppDeleteDialog(
            title = stringResource(R.string.history_delete_title),
            consequences = listOf(stringResource(R.string.history_delete_body)),
            onConfirm = {
                deleteId = null
                viewModel.delete(id)
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.history_deleted),
                        actionLabel = context.getString(R.string.action_undo),
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete()
                }
            },
            onDismiss = { deleteId = null }
        )
    }

    editItem?.let { item ->
        // AJUSTE (Rodada 12, auditoria B12): limite de acompanhantes pelo saldo.
        val maxAcompanhantes by produceState<Int?>(initialValue = null, item.id) {
            value = viewModel.maxAcompanhantes(item.id)
        }
        EditDialog(
            item = item,
            maxAcompanhantes = maxAcompanhantes,
            onDismiss = { editItem = null },
            onSave = { acompanhantes, voo, dataHora ->
                viewModel.editUtilizacao(item.id, acompanhantes, voo, dataHora)
                editItem = null
            }
        )
    }
}

@Composable
private fun HistoryRow(
    item: HistoryUiItem,
    isLast: Boolean,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space12)) {
        Column(
            modifier = Modifier.width(TimelineColumn),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(TimelineNode)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(BorderMedium, MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Lounge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Icon14)
                )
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

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = Space12)
                .clip(ShapeM)
                .background(AppTheme.colors.surface1)
                .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
                .padding(horizontal = Space13, vertical = Space11),
            verticalArrangement = Arrangement.spacedBy(Space3)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = item.salaNome,
                    style = AppTextStyles.historyName,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(ShapeSM)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = Space6, vertical = Space2)
                ) {
                    Text(text = item.iata, style = AppTextStyles.historyBadge, color = MaterialTheme.colorScheme.primary)
                }
            }
            val companionsText = if (item.acompanhantes > 0)
                pluralStringResource(R.plurals.companions_count, item.acompanhantes, item.acompanhantes)
            else null
            Text(
                text = buildString {
                    append(item.dataFormatada)
                    if (item.numeroVoo.isNotBlank()) append(" · ${item.numeroVoo}")
                    if (companionsText != null) append(" · $companionsText")
                },
                style = AppTextStyles.historyMeta,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.padding(top = Space4),
                horizontalArrangement = Arrangement.spacedBy(Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(ShapeSM)
                        .background(AppTheme.colors.surface3)
                        .border(BorderThin, MaterialTheme.colorScheme.outline, ShapeSM)
                        .padding(horizontal = Space6, vertical = Space2)
                ) {
                    Text(text = item.programaNome, style = AppTextStyles.historyTag, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = item.cardLabel,
                    style = AppTextStyles.historyTag,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Space6),
                horizontalArrangement = Arrangement.spacedBy(Space16)
            ) {
                ActionButton(icon = AppIcons.Visibility, label = stringResource(R.string.action_see), tint = MaterialTheme.colorScheme.onSurfaceVariant, onClick = onView)
                ActionButton(icon = AppIcons.Edit, label = stringResource(R.string.action_edit), tint = MaterialTheme.colorScheme.primary, onClick = onEdit)
                ActionButton(icon = AppIcons.Delete, label = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error, onClick = onDelete)
            }
        }
    }
}

@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(ShapeSM)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = Space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space4)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(Icon16))
        Text(text = label, style = AppTextStyles.historyTag, color = tint)
    }
}

@Composable
private fun EmptyHistory(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Space40),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = AppIcons.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(Icon40)
        )
        Text(
            text = stringResource(R.string.history_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space12)
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun EditDialog(
    item: HistoryUiItem,
    maxAcompanhantes: Int?,
    onDismiss: () -> Unit,
    onSave: (Int, String, Long) -> Unit
) {
    var acompanhantes by remember { mutableStateOf(item.acompanhantes) }
    var voo by remember { mutableStateOf(item.numeroVoo) }
    // AJUSTE 11: dataHora keeps whatever time-of-day it already had — only the
    // calendar date changes here, same as elsewhere in the app the date and
    // time of an event are edited separately.
    var dataHora by remember { mutableStateOf(item.dataHora) }
    var showDatePicker by remember { mutableStateOf(false) }
    val selectedDate = remember(dataHora) {
        java.time.Instant.ofEpochMilli(dataHora).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.history_edit_title), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space16)) {
                Text(
                    text = item.salaNome,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                    Text(stringResource(R.string.label_history_date), style = AppTextStyles.fieldLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    com.dantweet.loungeflightcontrol.ui.screens.travel_detail.SelectorButton(
                        text = com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay(selectedDate.toString()),
                        isPlaceholder = false,
                        onClick = { showDatePicker = true },
                        trailingIcon = AppIcons.CalendarToday
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                    Text(stringResource(R.string.label_companions), style = AppTextStyles.fieldLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Stepper(
                        value = acompanhantes,
                        onChange = { acompanhantes = it },
                        // Nunca abaixo do valor já gravado: um registro antigo acima do saldo continua editável.
                        max = maxOf(maxAcompanhantes ?: 10, item.acompanhantes),
                        label = stringResource(R.string.stepper_label_companions)
                    )
                    Text(
                        text = stringResource(R.string.history_total_consumption, 1 + acompanhantes),
                        style = AppTextStyles.settingsSub,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AppTextField(value = voo, onValueChange = { voo = it }, label = stringResource(R.string.label_flight_number))
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(acompanhantes, voo, dataHora) }) {
                Text(stringResource(R.string.action_save), color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )

    if (showDatePicker) {
        val initialMs = selectedDate.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = initialMs)
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val newDate = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                        val originalTime = java.time.Instant.ofEpochMilli(dataHora).atZone(java.time.ZoneId.systemDefault()).toLocalTime()
                        dataHora = java.time.LocalDateTime.of(newDate, originalTime)
                            .atZone(java.time.ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()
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
            androidx.compose.material3.DatePicker(state = datePickerState)
        }
    }
}
