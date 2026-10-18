package com.dantweet.loungeflightcontrol.ui.screens.travel_edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.model.TravelCategory
import com.dantweet.loungeflightcontrol.ui.components.AppChip
import com.dantweet.loungeflightcontrol.ui.components.AppChipVariant
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppDateRangePickerDialog
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.CitySelector
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.FormLabel
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.SelectorButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TravelEditScreen(
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
    viewModel: TravelEditViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showExitDialog by remember { mutableStateOf(false) }
    var showRangePicker by remember { mutableStateOf(false) }
    val handleBack: () -> Unit = { if (state.hasUnsavedChanges) showExitDialog = true else onBack() }

    BackHandler(enabled = state.hasUnsavedChanges) { showExitDialog = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(
            title = if (state.isEditing) stringResource(R.string.travel_edit_title_edit) else stringResource(R.string.travel_edit_title_add),
            onBack = handleBack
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
                value = state.name,
                onValueChange = viewModel::setName,
                label = stringResource(R.string.travel_field_name),
                placeholder = stringResource(R.string.label_optional),
                capitalization = KeyboardCapitalization.Sentences
            )
            CitySelector(
                label = stringResource(R.string.travel_field_destination_city),
                city = state.destinationCity,
                state = state.destinationState,
                country = state.stateCountry.ifBlank { null },
                onSelect = viewModel::selectDestinationCity,
                onClear = viewModel::clearDestinationCity
            )

            state.extraDestinations.forEach { destination ->
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space8)) {
                    CitySelector(
                        label = stringResource(R.string.travel_field_destination_city),
                        city = destination.city,
                        state = destination.state,
                        country = destination.stateCountry.ifBlank { null },
                        onSelect = { viewModel.selectExtraDestinationCity(destination.localId, it) },
                        onClear = { viewModel.clearExtraDestinationCity(destination.localId) },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.removeDestination(destination.localId) }) {
                        Icon(
                            imageVector = AppIcons.Delete,
                            contentDescription = stringResource(R.string.travel_field_destination_remove),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            TextButton(onClick = { viewModel.addDestination() }) {
                Icon(imageVector = AppIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(R.string.travel_field_add_destination),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = Space8)
                )
            }
            // AJUSTE (cidade obrigatória): mesmo padrão visual do erro de datas
            // acima — só aparece enquanto nenhuma cidade (principal ou destino
            // adicional) tiver sido selecionada via CitySelector.
            if (state.loaded && !state.hasAnyCitySelected) {
                Text(
                    text = stringResource(R.string.travel_error_city_required),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space12)) {
                Column(modifier = Modifier.weight(1f)) {
                    FormLabel(stringResource(R.string.travel_field_start_date))
                    SelectorButton(
                        text = if (state.startDate.isBlank()) stringResource(R.string.flight_form_select_date) else formatDateDisplay(state.startDate),
                        isPlaceholder = state.startDate.isBlank(),
                        onClick = { showRangePicker = true }
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    FormLabel(stringResource(R.string.travel_field_end_date))
                    SelectorButton(
                        text = if (state.endDate.isBlank()) stringResource(R.string.flight_form_select_date) else formatDateDisplay(state.endDate),
                        isPlaceholder = state.endDate.isBlank(),
                        onClick = { showRangePicker = true }
                    )
                }
            }
            if (state.startDate.isNotBlank() && state.endDate.isNotBlank() && state.endDate < state.startDate) {
                Text(
                    text = stringResource(R.string.travel_error_end_before_start),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            AppTextField(
                value = state.description,
                onValueChange = viewModel::setDescription,
                label = stringResource(R.string.travel_field_description),
                placeholder = stringResource(R.string.label_optional),
                imeAction = ImeAction.Done,
                singleLine = false
            )

            Column {
                FormLabel(stringResource(R.string.travel_field_categories))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Space8),
                    verticalArrangement = Arrangement.spacedBy(Space8)
                ) {
                    TravelCategory.entries.forEach { category ->
                        AppChip(
                            label = stringResource(category.labelResId),
                            selected = category in state.categories,
                            onClick = { viewModel.toggleCategory(category) },
                            variant = AppChipVariant.Outlined
                        )
                    }
                }
            }

            // AJUSTE (Viajantes): o proprietário sempre aparece primeiro e não é
            // removível — apenas os demais viajantes ganham o botão de remoção.
            Column {
                FormLabel(stringResource(R.string.travel_field_participants))
                state.participants.forEach { participant ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space8)
                    ) {
                        Text(
                            text = if (participant.isOwner) {
                                "${participant.name} (${stringResource(R.string.travel_field_participant_owner_tag)})"
                            } else {
                                participant.name
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (!participant.isOwner) {
                            IconButton(onClick = { viewModel.removeParticipant(participant.localId) }) {
                                Icon(
                                    imageVector = AppIcons.Delete,
                                    contentDescription = stringResource(R.string.travel_field_remove_participant),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space8)) {
                    AppTextField(
                        value = state.newParticipantName,
                        onValueChange = viewModel::setNewParticipantName,
                        label = stringResource(R.string.travel_field_participant_name_placeholder),
                        placeholder = stringResource(R.string.label_optional),
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                        modifier = Modifier.weight(1f)
                    )
                }
                TextButton(onClick = { viewModel.addParticipant() }) {
                    Icon(imageVector = AppIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.travel_field_add_participant),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = Space8)
                    )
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
                PrimaryButton(
                    text = stringResource(R.string.action_save),
                    onClick = { viewModel.save(onSaved) },
                    enabled = state.canSave
                )
            }
        }
    }

    if (showRangePicker) {
        AppDateRangePickerDialog(
            initialStartDate = state.startDate,
            initialEndDate = state.endDate.ifBlank { state.startDate },
            onDismiss = { showRangePicker = false },
            onConfirm = { start, end ->
                viewModel.setStartDate(start)
                viewModel.setEndDate(end)
                showRangePicker = false
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.flight_form_exit_title), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    stringResource(R.string.flight_form_exit_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { showExitDialog = false; onBack() }) {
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
}
