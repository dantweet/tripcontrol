package com.dantweet.loungeflightcontrol.ui.screens.travel_guide

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideCitySummary
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.CitySelector
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeL
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.Space8

/**
 * AJUSTE (Guia de Viagem por cidade): tela geral acessível a partir de
 * "Viagens" — lista as cidades que já têm um Guia, independentemente de
 * qualquer viagem específica. Mesmo esqueleto visual (AppTopBar + LazyColumn
 * de cards) já usado em TravelGuideScreen/LoungesScreen.
 */
@Composable
fun TravelGuidesScreen(
    onBack: () -> Unit,
    onCityClick: (city: String, state: String?, country: String?) -> Unit,
    viewModel: TravelGuidesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showPickCity by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(
            title = stringResource(R.string.travel_guides_title),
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
                            onClick = { showPickCity = !showPickCity }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = stringResource(R.string.travel_guides_add),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Icon20)
                    )
                }
            }
        )

        // AJUSTE (seleção de cidade no Guia de Viagens): campo de seleção fica
        // no topo da tela — mesmo princípio de organização já usado pela caixa
        // de pesquisa de TravelsScreen (Column com fundo/padding logo abaixo
        // do AppTopBar) — em vez de um ModalBottomSheet, que empurrava o
        // componente para o rodapé e disputava espaço com o teclado.
        if (showPickCity) {
            BackHandler { showPickCity = false }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(start = Space16, end = Space16, top = Space12, bottom = Space12)
            ) {
                CitySelector(
                    label = stringResource(R.string.travel_guide_field_city),
                    city = "",
                    state = null,
                    country = null,
                    onSelect = { selected ->
                        showPickCity = false
                        onCityClick(selected.city, selected.state, selected.countryCode)
                    },
                    onClear = {},
                    maxSuggestions = MAX_CITY_SUGGESTIONS
                )
            }
        }

        if (state.cities.isEmpty()) {
            if (state.loaded) TravelGuidesEmptyState()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space40),
                verticalArrangement = Arrangement.spacedBy(Space8)
            ) {
                items(state.cities, key = { it.cityKey }) { city ->
                    TravelGuideCityCard(
                        city = city,
                        countryName = city.cityCountryCode?.let { state.countryNamesByCode[it] },
                        onClick = { onCityClick(city.cityName, city.cityState, city.cityCountryCode) }
                    )
                }
            }
        }
    }
}

private const val MAX_CITY_SUGGESTIONS = 5

@Composable
private fun TravelGuidesEmptyState() {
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
            text = stringResource(R.string.travel_guides_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space8)
        )
    }
}

@Composable
private fun TravelGuideCityCard(city: TravelGuideCitySummary, countryName: String?, onClick: () -> Unit) {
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
        horizontalArrangement = Arrangement.spacedBy(Space16)
    ) {
        Icon(
            imageVector = AppIcons.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(Icon20)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space2)) {
            Text(
                text = formatCityStateCountry(city.cityName, city.cityState, countryName),
                style = AppTextStyles.historyName,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.travel_guides_entry_count, city.entryCount),
                style = AppTextStyles.historyMeta,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Icon20)
        )
    }
}
