package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import kotlinx.coroutines.delay

private const val SearchDebounceMillis = 200L
private const val MinQueryLength = 2

/**
 * Reusable city picker backed by the local, curated `cities` table (IBGE +
 * GeoNames — see cities.json) — selection-only, no free text is ever
 * committed. [city]/[state]/[country] reflect the current committed value
 * (either a prior structured selection, or old free text carried over from
 * before this picker existed); typing only drives the dropdown search and
 * never changes them on its own — a value only changes via [onSelect] or
 * [onClear].
 */
@Composable
fun CitySelector(
    label: String,
    city: String,
    state: String?,
    country: String?,
    onSelect: (CityEntity) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    // AJUSTE (seleção de cidade no Guia de Viagens): opt-in — default preserva
    // o comportamento atual (até MAX_RESULTS de CityRepository) em todo
    // chamador existente; só a tela de Guias de Viagem passa um valor menor.
    maxSuggestions: Int = Int.MAX_VALUE,
    viewModel: CityLookupViewModel = hiltViewModel()
) {
    val committedText = remember(city, state, country) { formatCityStateCountry(city, state, country) }
    var query by remember(committedText) { mutableStateOf(committedText) }
    var suggestions by remember { mutableStateOf(emptyList<CityEntity>()) }
    var fieldWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    Column(modifier = modifier) {
        // AJUSTE (ícone de remoção de Origem/Destino): Alignment.Bottom em vez
        // de CenterVertically — o Row centralizava o ícone em relação à
        // Column inteira do AppTextField (rótulo + campo), deixando-o alto
        // demais em relação à caixa do campo; alinhar ao fundo aproxima o
        // ícone do centro visual da caixa, já que o rótulo fica acima dela.
        Row(verticalAlignment = Alignment.Bottom) {
            Box(modifier = Modifier.weight(1f).onSizeChanged { fieldWidthPx = it.width }) {
                AppTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        suggestions = emptyList()
                    },
                    label = label,
                    placeholder = stringResource(R.string.city_selector_placeholder),
                    capitalization = KeyboardCapitalization.Words
                )
                DropdownMenu(
                    expanded = suggestions.isNotEmpty(),
                    onDismissRequest = { suggestions = emptyList() },
                    properties = PopupProperties(focusable = false),
                    modifier = Modifier
                        .width(with(density) { fieldWidthPx.toDp() })
                        .heightIn(max = 240.dp)
                ) {
                    suggestions.forEach { suggestion ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(suggestion.city, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        formatCityStateCountry(null, suggestion.state, suggestion.country),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                onSelect(suggestion)
                                query = formatCityStateCountry(suggestion.city, suggestion.state, suggestion.country)
                                suggestions = emptyList()
                            }
                        )
                    }
                }
            }
            if (city.isNotBlank()) {
                IconButton(onClick = {
                    onClear()
                    query = ""
                    suggestions = emptyList()
                }) {
                    Icon(
                        // AJUSTE (ícone de remoção de Origem/Destino): lixeira
                        // vermelha padrão do app (mesma usada em outras telas,
                        // ex. FlightsScreen/CardsScreen) em vez do X, que
                        // ficava desalinhado em relação ao campo.
                        imageVector = AppIcons.Delete,
                        contentDescription = stringResource(R.string.city_selector_clear),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(Icon20)
                    )
                }
            }
        }
    }

    LaunchedEffect(query) {
        if (query == committedText || query.length < MinQueryLength) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(SearchDebounceMillis)
        suggestions = viewModel.search(query).take(maxSuggestions)
    }
}
