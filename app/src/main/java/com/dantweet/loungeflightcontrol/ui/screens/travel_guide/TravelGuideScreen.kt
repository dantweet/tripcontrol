package com.dantweet.loungeflightcontrol.ui.screens.travel_guide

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideCategory
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideEntryEntity
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeL
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.SquareIcon36

/**
 * Lista o guia de viagem — tocar num registro abre o mesmo formulário usado
 * para criar (visualização + edição + exclusão ficam todas lá, mesmo padrão
 * já usado em SalaEditScreen/CardEditScreen), sem uma tela de "detalhe"
 * separada.
 */
@Composable
fun TravelGuideScreen(
    onBack: () -> Unit,
    onAddEntry: () -> Unit,
    onEntryClick: (String) -> Unit,
    viewModel: TravelGuideViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(
            // AJUSTE (Guia de Viagem por cidade): título mostra a própria
            // cidade — todo registro nesta tela já pertence a ela.
            title = formatCityStateCountry(state.cityName, state.cityState, state.cityCountryName).ifBlank { stringResource(R.string.travel_guide_title) },
            icon = AppIcons.Explore,
            onBack = onBack,
            actions = {
                Box(
                    modifier = Modifier
                        .size(Icon40)
                        .clip(ShapeM)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onAddEntry
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = stringResource(R.string.travel_guide_add),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Icon20)
                    )
                }
            }
        )

        if (state.entries.isEmpty()) {
            if (state.loaded) TravelGuideEmptyState()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space40),
                verticalArrangement = Arrangement.spacedBy(Space8)
            ) {
                items(state.entries, key = { it.id }) { entry ->
                    TravelGuideEntryCard(entry = entry, onClick = { onEntryClick(entry.id) })
                }
            }
        }
    }
}

@Composable
private fun TravelGuideEmptyState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(Space40),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = AppIcons.Explore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Icon40)
        )
        Text(
            text = stringResource(R.string.travel_guide_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space8)
        )
    }
}

/**
 * AJUSTE (ícones nos cards do Guia de Viagem): badge circular de ícone por
 * categoria (AppIcons.travelGuideCategory), mesmo padrão visual já usado em
 * ViewFieldRow (tela de visualização deste próprio Guia) e em RowItem
 * (SettingsScreen) — reaproveitado aqui em vez de um novo padrão. Nome e
 * Categoria continuam sendo as únicas informações do card; endereço não é
 * exibido. `internal` (em vez de `private`) porque TripGuideScreen também
 * lista registros do Guia e reaproveita este mesmo card.
 */
@Composable
internal fun TravelGuideEntryCard(entry: TravelGuideEntryEntity, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeL)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeL)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(Space16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space12)
    ) {
        Box(
            modifier = Modifier
                .size(SquareIcon36)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.travelGuideCategory(entry.category),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Icon18)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(Space2)) {
            Text(
                text = entry.name,
                style = AppTextStyles.historyName,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val categoryLabel = entry.category
                ?.let { raw -> TravelGuideCategory.entries.firstOrNull { it.name == raw } }
                ?.let { stringResource(it.labelResId) }
            if (categoryLabel != null) {
                Text(categoryLabel, style = AppTextStyles.historyMeta, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
