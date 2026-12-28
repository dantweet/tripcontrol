package com.dantweet.loungeflightcontrol.ui.screens.flight_settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.ShapeL
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space13
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space6
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.SquareIcon36
import com.dantweet.loungeflightcontrol.ui.theme.TopBarHeight
import kotlinx.coroutines.launch

@Composable
fun FlightSettingsScreen(
    onBack: () -> Unit,
    viewModel: FlightSettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteAirline by remember { mutableStateOf<AirlineEntity?>(null) }
    var deleteAirlineFlightCount by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.flight_settings_title), onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = Space40)
        ) {
            // ── Airlines ──────────────────────────────────────────
            OverlineLabel(
                text = stringResource(R.string.flight_settings_airlines_section),
                modifier = Modifier.padding(start = Space20, end = Space20, top = Space8, bottom = Space4)
            )
            GroupedCard {
                state.airlines.forEachIndexed { index, airline ->
                    if (index > 0) HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                    AirlineRow(
                        airline = airline,
                        onEdit = { viewModel.openAirlineForm(airline) },
                        onDelete = {
                            scope.launch {
                                deleteAirlineFlightCount = viewModel.countFlightsForAirline(airline.iata)
                                showDeleteAirline = airline
                            }
                        },
                        onMoveUp = { viewModel.moveAirlineUp(airline.iata) },
                        onMoveDown = { viewModel.moveAirlineDown(airline.iata) }
                    )
                }
                HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = AppIcons.Add,
                    label = stringResource(R.string.flight_settings_add_airline),
                    onClick = { viewModel.openAirlineForm() }
                )
            }
        }
    }

    if (state.showAirlineForm) {
        AirlineFormDialog(
            initial = state.editingAirline,
            onDismiss = { viewModel.dismissAirlineForm() },
            onSave = { viewModel.saveAirline(it) }
        )
    }

    showDeleteAirline?.let { airline ->
        AlertDialog(
            onDismissRequest = { showDeleteAirline = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.flight_settings_delete_airline_title), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                    Text(
                        stringResource(R.string.flight_settings_airline_removed, airline.name, airline.iata),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (deleteAirlineFlightCount > 0) {
                        Text(
                            stringResource(R.string.flight_settings_airline_in_use_warning, deleteAirlineFlightCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAirline(airline.iata)
                    showDeleteAirline = null
                }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAirline = null }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun AirlineRow(
    airline: AirlineEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {}
) {
    // Airlines shipped with the app (isCustom = false) are part of the official
    // seed data — they can't be deleted, only their check-in settings are editable.
    val canDelete = airline.isCustom
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space14, vertical = Space12),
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
        Column(modifier = Modifier.weight(1f)) {
            Text(airline.name, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
            Text(
                stringResource(R.string.flight_settings_checkin_sub, airline.checkinNacionalHours, airline.checkinInternacionalHours),
                style = AppTextStyles.city,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space2)
            )
        }
        Box(
            modifier = Modifier
                .size(SquareIcon36)
                .clip(CircleShape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onMoveUp),
            contentAlignment = Alignment.Center
        ) {
            Icon(AppIcons.ChevronUp, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Icon18))
        }
        Box(
            modifier = Modifier
                .size(SquareIcon36)
                .clip(CircleShape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onMoveDown),
            contentAlignment = Alignment.Center
        ) {
            Icon(AppIcons.ChevronDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Icon18))
        }
        Box(
            modifier = Modifier
                .size(SquareIcon36)
                .clip(CircleShape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onEdit),
            contentAlignment = Alignment.Center
        ) {
            Icon(AppIcons.Edit, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
        }
        if (canDelete) {
            Box(
                modifier = Modifier
                    .size(SquareIcon36)
                    .clip(CircleShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(AppIcons.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(Icon18))
            }
        }
    }
}

@Composable
private fun AirlineFormDialog(
    initial: AirlineEntity?,
    onDismiss: () -> Unit,
    onSave: (AirlineEntity) -> Unit
) {
    var iata by remember { mutableStateOf(initial?.iata ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var nacHours by remember { mutableStateOf(initial?.checkinNacionalHours?.toString() ?: "48") }
    var intHours by remember { mutableStateOf(initial?.checkinInternacionalHours?.toString() ?: "48") }
    var checkinUrl by remember { mutableStateOf(initial?.checkinUrl ?: "") }
    var urlError by remember { mutableStateOf(false) }
    val isEditing = initial != null
    // Identity fields (name, IATA) of the airlines shipped with the app can't be
    // changed — only their check-in settings can. User-created airlines are unrestricted.
    val isDefaultAirline = isEditing && initial?.isCustom == false

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                if (isEditing) stringResource(R.string.flight_settings_edit_airline) else stringResource(R.string.flight_settings_new_airline),
                style = AppTextStyles.sheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                AppTextField(
                    value = iata,
                    onValueChange = { if (!isEditing) iata = it.uppercase().take(3) },
                    label = stringResource(R.string.flight_settings_iata_code_label),
                    placeholder = "G3",
                    enabled = !isDefaultAirline
                )
                AppTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.flight_settings_airline_name_label),
                    placeholder = "Gol Linhas Aéreas",
                    enabled = !isDefaultAirline
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Space8)) {
                    AppTextField(
                        modifier = Modifier.weight(1f),
                        value = nacHours,
                        onValueChange = { nacHours = it.filter { c -> c.isDigit() }.take(3) },
                        label = stringResource(R.string.flight_settings_checkin_nac_label),
                        placeholder = "48"
                    )
                    AppTextField(
                        modifier = Modifier.weight(1f),
                        value = intHours,
                        onValueChange = { intHours = it.filter { c -> c.isDigit() }.take(3) },
                        label = stringResource(R.string.flight_settings_checkin_int_label),
                        placeholder = "48"
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(Space6)) {
                    AppTextField(
                        value = checkinUrl,
                        onValueChange = {
                            checkinUrl = it
                            urlError = false
                        },
                        label = stringResource(R.string.flight_settings_checkin_url_label),
                        placeholder = "https://",
                        keyboardType = KeyboardType.Uri
                    )
                    if (urlError) {
                        Text(
                            stringResource(R.string.flight_settings_url_error),
                            style = AppTextStyles.city,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedUrl = checkinUrl.trim()
                    // AJUSTE (Rodada 12, auditoria S07): só https://.
                    val urlValid = trimmedUrl.isEmpty() ||
                        com.dantweet.loungeflightcontrol.ui.components.CheckinLink.isSafe(trimmedUrl)
                    if (!urlValid) {
                        urlError = true
                        return@TextButton
                    }
                    // 0 (ou vazio) não é uma janela de check-in válida — o alerta cairia
                    // no próprio horário do voo. Volta ao padrão de 48h.
                    val nac = nacHours.toIntOrNull()?.takeIf { it > 0 } ?: 48
                    val int = intHours.toIntOrNull()?.takeIf { it > 0 } ?: 48
                    if (iata.isNotBlank() && name.isNotBlank()) {
                        onSave(
                            AirlineEntity(
                                iata = iata.uppercase(),
                                name = name.trim(),
                                checkinNacionalHours = nac,
                                checkinInternacionalHours = int,
                                isCustom = !isEditing || (initial?.isCustom == true),
                                checkinUrl = trimmedUrl.ifEmpty { null }
                            )
                        )
                    }
                },
                enabled = iata.isNotBlank() && name.isNotBlank()
            ) {
                Text(stringResource(R.string.action_save), color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun GroupedCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space16, vertical = Space4)
            .clip(ShapeL)
            .background(MaterialTheme.colorScheme.surface)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeL)
    ) { content() }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    sub: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TopBarHeight)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
            .padding(horizontal = Space14, vertical = Space13),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space14)
    ) {
        Box(
            modifier = Modifier
                .size(SquareIcon36)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
            if (sub != null) Text(sub, style = AppTextStyles.settingsSub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Space2))
        }
        trailing?.invoke()
    }
}
