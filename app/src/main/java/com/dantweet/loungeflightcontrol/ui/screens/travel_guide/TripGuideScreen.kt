package com.dantweet.loungeflightcontrol.ui.screens.travel_guide

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.Space8

/**
 * AJUSTE (Guia de Viagem contextual à viagem): lista, dentro de UMA viagem,
 * os registros do Guia de todas as cidades cadastradas nela — cada cidade
 * aparece como uma seção (OverlineLabel, mesmo padrão de cabeçalho de seção
 * já usado em HomeScreen/TravelsScreen), com os cards de sempre
 * (TravelGuideEntryCard, reaproveitado de TravelGuideScreen). "+" pede para
 * escolher a cidade do novo registro entre as cadastradas na viagem (ver
 * TravelGuideEntryFormViewModel).
 */
@Composable
fun TripGuideScreen(
    onBack: () -> Unit,
    onAddEntry: () -> Unit,
    onEntryClick: (city: String, cityState: String?, country: String?, entryId: String) -> Unit,
    viewModel: TripGuideViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(
            title = stringResource(R.string.travel_guide_title),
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

        if (state.groups.isEmpty()) {
            if (state.loaded) TripGuideEmptyState()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space40),
                verticalArrangement = Arrangement.spacedBy(Space8)
            ) {
                state.groups.forEach { group ->
                    item(key = "header_${group.cityKey}") {
                        OverlineLabel(
                            text = formatCityStateCountry(
                                group.cityName,
                                group.cityState,
                                group.cityCountryCode?.let { state.countryNamesByCode[it] }
                            ),
                            modifier = Modifier.padding(bottom = Space8, top = Space8)
                        )
                    }
                    items(group.entries, key = { it.id }) { entry ->
                        TravelGuideEntryCard(
                            entry = entry,
                            onClick = { onEntryClick(group.cityName, group.cityState, group.cityCountryCode, entry.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TripGuideEmptyState() {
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
            text = stringResource(R.string.trip_guide_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space8)
        )
    }
}
