package com.dantweet.loungeflightcontrol.ui.screens.sala_edit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.util.Airport
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.ui.components.AppChip
import com.dantweet.loungeflightcontrol.ui.components.AppDeleteDialog
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.CitySelector
import com.dantweet.loungeflightcontrol.ui.components.IataSearchField
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppToggle
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Space5
import com.dantweet.loungeflightcontrol.ui.theme.Space6
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SalaEditScreen(
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: SalaEditViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var iataInput by remember { mutableStateOf(state.codigoIATA) }
    LaunchedEffect(state.loaded) { if (state.loaded) iataInput = state.codigoIATA }
    val handleBack: () -> Unit = { if (state.hasUnsavedChanges) showExitDialog = true else onBack() }

    // AJUSTE 1/2: opened from LoungeDetailScreen's "Anotações do Usuário" or
    // "Como Chegar" card (Screen.SalaEdit.ARG_FOCUS_RULES/ARG_FOCUS_LOCALIZACAO)
    // — focus the matching field once the sala's data has actually loaded, so
    // the request doesn't land on an empty/disabled field. The FocusRequester is
    // attached directly to the real text-input node via AppTextField's
    // textFieldModifier (not to an outer wrapper), so requestFocus() lands on
    // an actually-focusable target — BasicTextField's own built-in
    // scroll-into-view then correctly brings it above the IME within this
    // screen's existing verticalScroll()+imePadding() container.
    val regrasFocusRequester = remember { FocusRequester() }
    val localizacaoFocusRequester = remember { FocusRequester() }
    LaunchedEffect(state.loaded) {
        if (!state.loaded) return@LaunchedEffect
        if (state.focusRules) {
            // AJUSTE 3: regrasAcesso now sits near the very bottom of this form
            // (after cidade/terminal/horários/localização física/avaliação/
            // programas/comodidades/localização) — requesting focus in the same
            // frame this content first becomes visible can race this Column's
            // initial layout pass for a field that far down, so BasicTextField's
            // own built-in scroll-into-view (the same mechanism that already
            // correctly brings "Como Chegar" — much closer to the top — into
            // view) doesn't yet have settled bounds to act on. Waiting one frame
            // lets layout finish first; no fixed coordinates, no new focus/scroll
            // API, just giving the existing mechanism room to work.
            withFrameNanos { }
            regrasFocusRequester.requestFocus()
        }
        if (state.focusLocalizacao) localizacaoFocusRequester.requestFocus()
    }

    BackHandler(enabled = state.hasUnsavedChanges) { showExitDialog = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(title = if (state.isEditing) stringResource(R.string.sala_edit_title_edit) else stringResource(R.string.sala_edit_title_new), onBack = handleBack)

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
                value = state.nome,
                onValueChange = viewModel::setNome,
                label = stringResource(R.string.sala_edit_name_label),
                placeholder = stringResource(R.string.sala_edit_name_hint),
                enabled = state.structuralDataEditable
            )
            if (state.structuralDataEditable) {
                IataSearchField(
                    text = iataInput,
                    onTextChange = { input ->
                        iataInput = input
                        viewModel.setCodigoIATA(input)
                    },
                    onSelect = { airport: Airport ->
                        iataInput = airport.iata
                        viewModel.setCodigoIATA(airport.iata)
                    },
                    label = stringResource(R.string.sala_edit_iata_label),
                    placeholder = stringResource(R.string.sala_edit_iata_hint)
                )
            } else {
                AppTextField(
                    value = state.codigoIATA,
                    onValueChange = {},
                    label = stringResource(R.string.sala_edit_iata_label),
                    placeholder = stringResource(R.string.sala_edit_iata_hint),
                    enabled = false
                )
            }
            // AJUSTE 3: cidade/estado/pais unified into one selection against the
            // same cities table CitySelector already uses for Viagens/Hospedagem/
            // Transporte — no free-text city/country fields, no manual assembly.
            if (state.structuralDataEditable) {
                CitySelector(
                    label = stringResource(R.string.sala_edit_city_label),
                    city = state.cidade,
                    state = state.estado.ifBlank { null },
                    country = state.pais.ifBlank { null },
                    onSelect = viewModel::setCitySelection,
                    onClear = viewModel::clearCitySelection
                )
            } else {
                AppTextField(
                    value = formatCityStateCountry(state.cidade, state.estado, state.pais),
                    onValueChange = {},
                    label = stringResource(R.string.sala_edit_city_label),
                    enabled = false
                )
            }
            AppTextField(
                value = state.terminal,
                onValueChange = viewModel::setTerminal,
                label = stringResource(R.string.sala_edit_terminal_label),
                placeholder = stringResource(R.string.sala_edit_terminal_hint),
                enabled = state.structuralDataEditable
            )
            AppTextField(
                value = state.horarios,
                onValueChange = viewModel::setHorarios,
                label = stringResource(R.string.label_opening_hours),
                placeholder = stringResource(R.string.sala_edit_opening_hours_hint),
                enabled = state.structuralDataEditable
            )
            AppTextField(
                value = state.localizacaoFisica,
                onValueChange = viewModel::setLocalizacaoFisica,
                label = stringResource(R.string.label_localizacao),
                placeholder = stringResource(R.string.sala_edit_localizacao_hint),
                enabled = state.structuralDataEditable
            )
            Column(verticalArrangement = Arrangement.spacedBy(Space6)) {
                Text(stringResource(R.string.sala_edit_rating_label), style = AppTextStyles.fieldLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(Space5)) {
                    for (i in 1..5) {
                        val filled = i <= state.avaliacao
                        Icon(
                            imageVector = if (filled) AppIcons.Star else AppIcons.StarBorder,
                            contentDescription = stringResource(R.string.sala_edit_rating_desc, i),
                            tint = if (filled) AppTheme.colors.warning else MaterialTheme.colorScheme.outline,
                            modifier = Modifier
                                .size(Icon16)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { viewModel.setAvaliacao(i) }
                                )
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                OverlineLabel(stringResource(R.string.sala_edit_programs_section))
                if (state.programas.isEmpty()) {
                    Text(
                        text = stringResource(R.string.sala_edit_no_programs),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Space8),
                    verticalArrangement = Arrangement.spacedBy(Space8)
                ) {
                    state.programas.forEach { program ->
                        // Ao contrário dos demais dados desta seção estrutural,
                        // Programas de Acesso são editáveis mesmo em uma Sala VIP
                        // padrão (AJUSTE 2) — a definição padrão em si nunca é
                        // alterada; isto grava apenas a personalização do usuário.
                        AppChip(
                            label = program.shortName,
                            selected = program.id in state.selectedProgramas,
                            onClick = { viewModel.togglePrograma(program.id) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                OverlineLabel(stringResource(R.string.sala_edit_amenities_section))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Space8),
                    verticalArrangement = Arrangement.spacedBy(Space8)
                ) {
                    state.amenityCatalog.forEach { tipo ->
                        AppChip(
                            label = AppIcons.amenityLabel(LocalContext.current, tipo),
                            icon = AppIcons.amenity(tipo),
                            selected = tipo in state.selectedAmenities,
                            onClick = if (state.structuralDataEditable) {
                                { viewModel.toggleAmenity(tipo) }
                            } else {
                                null
                            }
                        )
                    }
                }
            }

            // AJUSTE 2/4 (reordenação): Como Chegar passa a ficar imediatamente
            // após Comodidades, tanto na edição quanto na criação de uma nova
            // Sala VIP — mesma tela/componente para os dois fluxos, então uma
            // única mudança de posição já cobre ambos.
            AppTextField(
                value = state.localizacao,
                onValueChange = viewModel::setLocalizacao,
                label = stringResource(R.string.label_howToGetThere),
                placeholder = stringResource(R.string.sala_edit_how_to_get_hint),
                initialCursorAtEnd = true,
                textFieldModifier = Modifier.focusRequester(localizacaoFocusRequester)
            )

            AppTextField(
                value = state.regrasAcesso,
                onValueChange = viewModel::setRegras,
                label = stringResource(R.string.label_access_rules),
                placeholder = stringResource(R.string.sala_edit_access_rules_hint),
                imeAction = ImeAction.Done,
                singleLine = false,
                initialCursorAtEnd = true,
                textFieldModifier = Modifier.focusRequester(regrasFocusRequester)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.sala_edit_mark_favorite), style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
                AppToggle(checked = state.isFavorita, onToggle = { viewModel.setFavorita(!state.isFavorita) })
            }

            if (state.isEditing && state.structuralDataEditable) {
                SecondaryButton(
                    text = stringResource(R.string.sala_edit_delete_button),
                    onClick = { showDeleteDialog = true },
                    icon = AppIcons.Delete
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
                    text = stringResource(R.string.sala_edit_save_button),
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
        AppDeleteDialog(
            title = stringResource(R.string.sala_edit_delete_title),
            subtitle = state.nome,
            items = listOfNotNull(
                stringResource(R.string.sala_edit_delete_item_programs, state.selectedProgramas.size)
                    .takeIf { state.selectedProgramas.isNotEmpty() }
            ),
            consequenceIntro = stringResource(R.string.sala_edit_delete_consequence_title),
            consequences = listOfNotNull(
                stringResource(R.string.sala_edit_delete_consequence_history),
                stringResource(R.string.sala_edit_delete_consequence_favorite).takeIf { state.isFavorita }
            ),
            onConfirm = {
                showDeleteDialog = false
                viewModel.delete(onDeleted)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

