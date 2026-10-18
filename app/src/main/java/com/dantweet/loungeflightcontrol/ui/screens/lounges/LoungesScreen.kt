package com.dantweet.loungeflightcontrol.ui.screens.lounges

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppChip
import com.dantweet.loungeflightcontrol.ui.components.AppChipVariant
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppSearchBar
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.LoungeCard
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space40

private data class ClassificationChipData(val label: String, val filter: LoungeClassificationFilter)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoungesScreen(
    onLoungeClick: (String) -> Unit,
    onAddSala: () -> Unit,
    onOpenHistory: () -> Unit = {},
    viewModel: LoungesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.lounges_title), icon = AppIcons.Lounge) {
            Box(
                modifier = Modifier
                    .size(Icon40)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenHistory
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.History,
                    contentDescription = stringResource(R.string.lounges_visit_history),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Icon20)
                )
            }
            Box(
                modifier = Modifier
                    .size(Icon40)
                    .clip(CircleShape)
                    .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onAddSala
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = stringResource(R.string.lounges_new_lounge),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Icon20)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(start = Space16, end = Space16, top = Space12, bottom = Space8)
        ) {
            AppSearchBar(
                query = state.query,
                onQueryChange = viewModel::setQuery,
                onClear = { viewModel.setQuery("") },
                placeholder = stringResource(R.string.lounges_search_hint)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = Space10, bottom = Space2),
                horizontalArrangement = Arrangement.spacedBy(Space8)
            ) {
                // AJUSTE (filtros combináveis): "Todos" = ausência de restrição neste
                // grupo; "Favoritos" e cada programa são toggles independentes —
                // múltiplos programas combinam via OR entre si (mostra salas que
                // aceitam qualquer um deles).
                AppChip(
                    label = stringResource(R.string.lounges_filter_all),
                    selected = !state.favoritesSelected && state.selectedProgramIds.isEmpty(),
                    onClick = { viewModel.clearProgramsFilter() }
                )
                AppChip(
                    label = stringResource(R.string.lounges_filter_favorites),
                    selected = state.favoritesSelected,
                    onClick = { viewModel.toggleFavorites() }
                )
                state.programs.forEach { program ->
                    AppChip(
                        label = program.name,
                        selected = program.id in state.selectedProgramIds,
                        onClick = { viewModel.toggleProgram(program.id) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = Space8, bottom = Space2),
                horizontalArrangement = Arrangement.spacedBy(Space8)
            ) {
                // AJUSTE (filtros combináveis): Todos/Próxima viagem/Nacional/
                // Internacional/Minhas Salas deixam de ser mutuamente exclusivos —
                // cada um (exceto Todos) é um toggle independente e todos combinam
                // via AND entre si (ex.: Próxima viagem + Nacional mostra só salas
                // nacionais da próxima viagem). "Todos" continua representando
                // ausência de restrição neste grupo, limpando os três.
                val classificationChips = listOf(
                    ClassificationChipData(stringResource(R.string.lounges_filter_national), LoungeClassificationFilter.National),
                    ClassificationChipData(stringResource(R.string.lounges_filter_international), LoungeClassificationFilter.International)
                )
                AppChip(
                    label = stringResource(R.string.lounges_filter_all),
                    selected = !state.nextTripSelected &&
                        state.classificationFilter == LoungeClassificationFilter.All &&
                        !state.mineSelected,
                    onClick = { viewModel.clearContextFilters() },
                    variant = AppChipVariant.Outlined
                )
                // AJUSTE (filtro "Próxima viagem"): segunda posição da linha, entre
                // "Todos" e "Nacional".
                AppChip(
                    label = stringResource(R.string.lounges_filter_next_trip),
                    selected = state.nextTripSelected,
                    onClick = { viewModel.toggleNextTrip() },
                    variant = AppChipVariant.Outlined
                )
                classificationChips.forEach { chip ->
                    AppChip(
                        label = chip.label,
                        selected = state.classificationFilter == chip.filter,
                        onClick = { viewModel.setClassificationFilter(chip.filter) },
                        variant = AppChipVariant.Outlined
                    )
                }
                AppChip(
                    label = stringResource(R.string.lounges_filter_mine),
                    selected = state.mineSelected,
                    onClick = { viewModel.toggleMine() },
                    variant = AppChipVariant.Outlined
                )
            }
        }
        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)

        if (state.visible.isEmpty()) {
            EmptyState(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = Space16, end = Space16, top = Space12, bottom = Space8),
                verticalArrangement = Arrangement.spacedBy(Space10)
            ) {
                items(state.visible, key = { it.sala.sala.id }) { item ->
                    LoungeCard(
                        sala = item.sala,
                        hasAccess = item.hasAccess,
                        onClick = { onLoungeClick(item.sala.sala.id) }
                    )
                }
            }
        }
    }

}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Space40),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = AppIcons.SearchOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(Icon40)
        )
        Text(
            text = stringResource(R.string.lounges_not_found),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space12)
        )
    }
}

