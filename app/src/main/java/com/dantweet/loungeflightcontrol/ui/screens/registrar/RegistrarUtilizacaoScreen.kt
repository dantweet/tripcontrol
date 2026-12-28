package com.dantweet.loungeflightcontrol.ui.screens.registrar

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.model.AccessOption
import com.dantweet.loungeflightcontrol.data.local.relation.SalaComProgramas
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.ProgramChip
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.components.Stepper
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThick
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.HorizontalConnector
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.ShapeS
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space6
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.SquareIcon36
import com.dantweet.loungeflightcontrol.ui.theme.StepConnectorWidth
import com.dantweet.loungeflightcontrol.ui.theme.StepDotSize

@Composable
fun RegistrarUtilizacaoScreen(
    onClose: () -> Unit,
    viewModel: RegistrarUtilizacaoViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(title = stringResource(R.string.register_title), onBack = onClose)

        StepIndicator(step = state.step, total = state.totalSteps)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = Space16, vertical = Space16),
            verticalArrangement = Arrangement.spacedBy(Space12)
        ) {
            when (state.step) {
                0 -> StepSelectSala(state.salas, state.selectedSala?.sala?.id) { viewModel.selectSala(it) }
                1 -> StepSelectBeneficio(state.options, state.selectedOption?.beneficio?.id) { viewModel.selectBeneficio(it) }
                2 -> StepAcompanhantes(
                    acompanhantes = state.acompanhantes,
                    consumoTotal = state.consumoTotal,
                    maxAcompanhantes = state.selectedOption?.remaining?.let { (it - 1).coerceAtLeast(0) } ?: 10,
                    onAcompanhantes = viewModel::setAcompanhantes
                )
                else -> StepConfirm(state)
            }
        }

        BottomBar(
            step = state.step,
            canProceed = state.canProceed,
            onBack = viewModel::back,
            onNext = viewModel::next,
            onConfirm = { viewModel.confirm(onClose) }
        )
    }
}

@Composable
private fun StepIndicator(step: Int, total: Int) {
    val labels = listOf(
        stringResource(R.string.register_step_lounge),
        stringResource(R.string.register_step_benefit),
        stringResource(R.string.register_step_people),
        stringResource(R.string.register_step_confirm)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = Space16, vertical = Space12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until total) {
            val active = i <= step
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(StepDotSize)
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            BorderThin,
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (i < step) {
                        Icon(
                            imageVector = AppIcons.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(Icon16)
                        )
                    } else {
                        Text(
                            text = "${i + 1}",
                            style = AppTextStyles.stepNumber,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = labels[i],
                    style = AppTextStyles.stepLabel,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Space4)
                )
            }
            if (i < total - 1) {
                Box(
                    modifier = Modifier
                        .width(StepConnectorWidth)
                        .height(HorizontalConnector)
                        .padding(horizontal = Space4)
                        .background(if (i < step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
    }
}

@Composable
private fun StepSelectSala(
    salas: List<SalaComProgramas>,
    selectedId: String?,
    onSelect: (String) -> Unit
) {
    OverlineLabel(stringResource(R.string.register_select_lounge))
    salas.forEach { sala ->
        SelectableRow(
            iata = sala.sala.codigoIATA,
            title = sala.sala.nome,
            subtitle = "${sala.sala.cidade} · T${sala.sala.terminal}",
            selected = sala.sala.id == selectedId,
            onClick = { onSelect(sala.sala.id) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepSelectBeneficio(
    options: List<AccessOption>,
    selectedId: String?,
    onSelect: (String) -> Unit
) {
    OverlineLabel(stringResource(R.string.register_select_benefit))
    if (options.isEmpty()) {
        Text(
            text = stringResource(R.string.register_no_benefit),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    options.forEach { option ->
        val selected = option.beneficio.id == selectedId
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ShapeM)
                .background(AppTheme.colors.surface1)
                .border(
                    if (selected) BorderThick else BorderThin,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ShapeM
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onSelect(option.beneficio.id) }
                )
                .padding(horizontal = Space14, vertical = Space12),
            verticalArrangement = Arrangement.spacedBy(Space8)
        ) {
            Text(text = option.card.name, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space6), verticalArrangement = Arrangement.spacedBy(Space6)) {
                ProgramChip(program = option.program, showFullName = true)
            }
            Text(
                text = option.remaining?.let { pluralStringResource(R.plurals.remaining_accesses, it, it) } ?: stringResource(R.string.label_unlimited),
                style = AppTextStyles.settingsSub,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun StepAcompanhantes(
    acompanhantes: Int,
    consumoTotal: Int,
    maxAcompanhantes: Int,
    onAcompanhantes: (Int) -> Unit
) {
    OverlineLabel(stringResource(R.string.register_companions_label))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .padding(horizontal = Space14, vertical = Space16),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space12)
    ) {
        // The stepper now displays the total visit count (1 = titular only, matching
        // consumoTotal = 1 + acompanhantes) instead of the raw "acompanhantes" value,
        // so it never starts at/drops to 0 — the underlying acompanhantes state and
        // balance/limit logic are untouched, only the displayed number is shifted by 1.
        Stepper(
            value = acompanhantes + 1,
            onChange = { onAcompanhantes(it - 1) },
            min = 1,
            max = maxAcompanhantes + 1,
            label = stringResource(R.string.stepper_label_visits)
        )
        Text(
            text = pluralStringResource(R.plurals.total_consumption_accesses, consumoTotal, consumoTotal),
            style = AppTextStyles.settingsSub,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = pluralStringResource(R.plurals.register_limit_accesses, maxAcompanhantes + 1, maxAcompanhantes + 1),
            style = AppTextStyles.settingsSub,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StepConfirm(state: RegistrarUiState) {
    OverlineLabel(stringResource(R.string.register_confirm_data))
    val sala = state.selectedSala
    val option = state.selectedOption
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .padding(horizontal = Space14, vertical = Space14),
        verticalArrangement = Arrangement.spacedBy(Space12)
    ) {
        SummaryRow(stringResource(R.string.register_summary_lounge), sala?.sala?.nome ?: "-")
        SummaryRow(stringResource(R.string.register_summary_airport), sala?.let { "${it.sala.codigoIATA} · ${it.sala.cidade}" } ?: "-")
        SummaryRow(stringResource(R.string.register_summary_card), option?.card?.name ?: "-")
        SummaryRow(stringResource(R.string.register_summary_program), option?.program?.name ?: "-")
        SummaryRow(stringResource(R.string.register_summary_companions), state.acompanhantes.toString())
        SummaryRow(stringResource(R.string.register_summary_total), "${state.consumoTotal}")
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = AppTextStyles.settingsSub, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = AppTextStyles.settingsLabel,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = Space12)
        )
    }
}

@Composable
private fun SelectableRow(
    iata: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(
                if (selected) BorderThick else BorderThin,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ShapeM
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = Space14, vertical = Space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space12)
    ) {
        Box(
            modifier = Modifier
                .size(SquareIcon36)
                .clip(ShapeS)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(text = iata, style = AppTextStyles.iataSquare, color = MaterialTheme.colorScheme.primary)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitle, style = AppTextStyles.settingsSub, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected) {
            Icon(
                imageVector = AppIcons.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Icon16)
            )
        }
    }
}

@Composable
private fun BottomBar(
    step: Int,
    canProceed: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onConfirm: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        androidx.compose.material3.HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space16, vertical = Space12)
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(Space12)
        ) {
            if (step > 0) {
                SecondaryButton(text = stringResource(R.string.action_back), onClick = onBack, modifier = Modifier.weight(1f))
            }
            if (step >= 3) {
                PrimaryButton(
                    text = stringResource(R.string.action_confirm),
                    onClick = onConfirm,
                    icon = AppIcons.Check,
                    enabled = canProceed,
                    modifier = Modifier.weight(1f)
                )
            } else {
                PrimaryButton(
                    text = stringResource(R.string.action_next),
                    onClick = onNext,
                    enabled = canProceed,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
