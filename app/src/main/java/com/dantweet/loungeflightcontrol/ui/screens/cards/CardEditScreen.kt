package com.dantweet.loungeflightcontrol.ui.screens.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.ui.components.AppChip
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppToggle
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.CreditCardVisual
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.FormLabel
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.SelectorButton
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThick
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.util.hexToColor

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CardEditScreen(
    onBack: () -> Unit,
    viewModel: CardEditViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val removalWarningState by viewModel.removalWarning.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    // AJUSTE 1: which benefit's validade DatePicker is open, if any — one shared
    // dialog instance reused across all benefit rows, same shape as showDatePicker
    // in FlightFormScreen.kt.
    var validadeDatePickerProgramId by remember { mutableStateOf<String?>(null) }
    val handleBack: () -> Unit = { if (state.hasUnsavedChanges) showExitDialog = true else onBack() }

    BackHandler(enabled = state.hasUnsavedChanges) { showExitDialog = true }

    val previewCard = CardEntity(
        id = "preview",
        name = state.name.ifBlank { stringResource(R.string.card_edit_name_label) },
        bank = state.bank.ifBlank { stringResource(R.string.card_edit_bank_label) },
        network = state.network,
        last4 = state.last4.ifBlank { "0000" }.padStart(4, '0'),
        gradientStart = state.selectedGradient.start,
        gradientEnd = state.selectedGradient.end,
        accentColor = state.selectedGradient.accent
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(title = if (state.isEditing) stringResource(R.string.card_edit_title_edit) else stringResource(R.string.card_edit_title_new), onBack = handleBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Space16, vertical = Space16),
            verticalArrangement = Arrangement.spacedBy(Space16)
        ) {
            CreditCardVisual(card = previewCard)

            AppTextField(
                value = state.name,
                onValueChange = { viewModel.setName(capitalizeWords(it)) },
                label = stringResource(R.string.card_edit_name_label),
                placeholder = "Ex.: Personnalité Visa Infinite",
                capitalization = KeyboardCapitalization.Words
            )
            AppTextField(
                value = state.bank,
                onValueChange = { viewModel.setBank(capitalizeWords(it)) },
                label = stringResource(R.string.card_edit_bank_label),
                placeholder = "Ex.: Itaú",
                capitalization = KeyboardCapitalization.Words
            )

            Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                Text(stringResource(R.string.card_edit_brand_label), style = AppTextStyles.fieldLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Space8)
                ) {
                    viewModel.networks.forEach { network ->
                        AppChip(
                            label = if (network == CardEditUiState.OUTRO) stringResource(R.string.label_other) else network,
                            selected = state.networkOption == network,
                            onClick = { viewModel.setNetworkOption(network) }
                        )
                    }
                }
                if (state.isCustomNetwork) {
                    AppTextField(
                        value = state.customNetwork,
                        onValueChange = viewModel::setCustomNetwork,
                        label = stringResource(R.string.card_edit_brand_name_max),
                        placeholder = "Ex.: Hipercard"
                    )
                }
            }

            AppTextField(
                value = state.last4,
                onValueChange = viewModel::setLast4,
                label = stringResource(R.string.card_edit_last_four),
                placeholder = "0000",
                keyboardType = KeyboardType.Number
            )

            Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                Text(stringResource(R.string.card_edit_style), style = AppTextStyles.fieldLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Space10)
                ) {
                    state.gradients.forEachIndexed { index, preset ->
                        Box(
                            modifier = Modifier
                                .size(width = Space20 * 3, height = Space16 * 2)
                                .clip(ShapeM)
                                .background(
                                    Brush.linearGradient(
                                        listOf(hexToColor(preset.start), hexToColor(preset.end))
                                    )
                                )
                                .border(
                                    if (state.gradientIndex == index) BorderThick else BorderThin,
                                    if (state.gradientIndex == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    ShapeM
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { viewModel.setGradient(index) }
                                )
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                OverlineLabel(stringResource(R.string.card_edit_benefits))
                if (state.benefits.isEmpty()) {
                    Text(
                        text = stringResource(R.string.card_edit_no_programs),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                state.benefits.forEach { draft ->
                    BenefitEditor(
                        name = draft.programName,
                        shortName = draft.shortName,
                        enabled = draft.enabled,
                        ilimitado = draft.ilimitado,
                        quantidade = draft.quantidade,
                        validade = draft.validade,
                        onToggle = { viewModel.toggleBenefit(draft.programId) },
                        onIlimitado = { viewModel.setBenefitIlimitado(draft.programId, it) },
                        onQuantidade = { viewModel.setBenefitQuantidade(draft.programId, it) },
                        onValidadeClick = { validadeDatePickerProgramId = draft.programId },
                        onValidadeClear = { viewModel.setBenefitValidadeMillis(draft.programId, null) }
                    )
                }
            }

            AppTextField(
                value = state.observacoes,
                onValueChange = viewModel::setObservacoes,
                label = stringResource(R.string.label_notes),
                placeholder = stringResource(R.string.card_edit_notes_hint),
                imeAction = ImeAction.Done,
                singleLine = false
            )

            if (state.isEditing) {
                SecondaryButton(
                    text = stringResource(R.string.card_edit_delete_button),
                    onClick = { showDeleteDialog = true },
                    icon = com.dantweet.loungeflightcontrol.ui.components.AppIcons.Delete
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
                    text = stringResource(R.string.card_edit_save_button),
                    onClick = { viewModel.save(onBack) },
                    enabled = state.canSave
                )
            }
        }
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

    if (showDeleteDialog) {
        CardDeleteDialog(
            cardName = state.name,
            benefitCount = state.benefitCount,
            utilizacaoCount = state.utilizacaoCount,
            onConfirm = {
                showDeleteDialog = false
                viewModel.delete(onBack)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    val removalWarning = removalWarningState
    if (removalWarning != null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelProgramRemoval,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.card_edit_remove_program_title), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    stringResource(R.string.card_edit_remove_program_body, removalWarning.programName, removalWarning.utilizacaoCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmProgramRemoval) {
                    Text(stringResource(R.string.action_continue), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelProgramRemoval) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // AJUSTE 1: validade DatePicker — same DatePicker/DatePickerDialog pattern as
    // FlightFormScreen.kt's date field, replacing the old manual-mask text entry.
    val validadeProgramId = validadeDatePickerProgramId
    if (validadeProgramId != null) {
        val editingDraft = state.benefits.firstOrNull { it.programId == validadeProgramId }
        val initialMs = editingDraft?.validade?.takeIf { it.isNotBlank() }?.let { text ->
            runCatching {
                java.time.LocalDate.parse(text, java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    .atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrNull()
        }
        val validadeDatePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMs)
        DatePickerDialog(
            onDismissRequest = { validadeDatePickerProgramId = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setBenefitValidadeMillis(validadeProgramId, validadeDatePickerState.selectedDateMillis)
                    validadeDatePickerProgramId = null
                }) { Text("OK", color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { validadeDatePickerProgramId = null }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        ) {
            DatePicker(state = validadeDatePickerState)
        }
    }
}

private fun capitalizeWords(s: String): String =
    s.split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

@Composable
private fun BenefitEditor(
    name: String,
    shortName: String,
    enabled: Boolean,
    ilimitado: Boolean,
    quantidade: String,
    validade: String,
    onToggle: () -> Unit,
    onIlimitado: (Boolean) -> Unit,
    onQuantidade: (String) -> Unit,
    onValidadeClick: () -> Unit,
    onValidadeClear: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .padding(horizontal = Space14, vertical = Space12),
        verticalArrangement = Arrangement.spacedBy(Space10)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
                Text(text = shortName, style = AppTextStyles.settingsSub, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AppToggle(checked = enabled, onToggle = onToggle)
        }
        if (enabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = stringResource(R.string.label_unlimited), style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
                AppToggle(checked = ilimitado, onToggle = { onIlimitado(!ilimitado) })
            }
            if (!ilimitado) {
                AppTextField(
                    value = quantidade,
                    onValueChange = onQuantidade,
                    label = stringResource(R.string.card_edit_access_quantity),
                    keyboardType = KeyboardType.Number
                )
            }
            FormLabel(stringResource(R.string.card_edit_access_validity))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space8)) {
                SelectorButton(
                    text = validade.ifBlank { stringResource(R.string.label_optional) },
                    isPlaceholder = validade.isBlank(),
                    onClick = onValidadeClick,
                    modifier = Modifier.weight(1f)
                )
                if (validade.isNotBlank()) {
                    IconButton(onClick = onValidadeClear) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = stringResource(R.string.card_edit_access_validity_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
