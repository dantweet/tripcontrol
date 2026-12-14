package com.dantweet.loungeflightcontrol.ui.screens.travels

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.util.firstDistinctCountryFlags
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.domain.util.tripDurationInDays
import com.dantweet.loungeflightcontrol.domain.util.tripDurationInNights
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppSearchBar
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay
import com.dantweet.loungeflightcontrol.ui.theme.AppAlpha
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderMedium
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeL
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space24
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.TravelDurationColumnWidth
import java.time.LocalDate

@Composable
fun TravelsScreen(
    onAddTravel: () -> Unit = {},
    onTravelClick: (String) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    // AJUSTE (Guia de Viagem por cidade): novo botão no topo, entre o perfil
    // de viajantes e o "+" existente — abre a tela geral de Guias de Viagem.
    onOpenTravelGuides: () -> Unit = {},
    // AJUSTE (Duplicar viagem): pressão longa no card abre um menu com
    // "Duplicar" — encaminha só o id da viagem original, a tela de cadastro
    // reutilizada é quem busca e pré-preenche os dados.
    onDuplicateTravel: (String) -> Unit = {},
    viewModel: TravelsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pastExpanded by rememberSaveable { mutableStateOf(false) }
    var pastExpandedBeforeSearch by rememberSaveable { mutableStateOf(false) }
    // AJUSTE (posicionamento do menu "Duplicar"): o alvo da pressão longa vive
    // na tela (não mais por card) — o menu em si é um overlay único, centrado
    // na tela inteira, em vez de um DropdownMenu ancorado no card (que ficava
    // deslocado para a direita).
    var duplicateMenuTarget by remember { mutableStateOf<TravelListItem?>(null) }

    // Scroll position survives opening a travel and coming back. Captured explicitly on
    // dispose (rather than relying solely on LazyListState's own Saver) so the index isn't
    // silently clamped to 0 if this screen's list happens to still be empty for a frame
    // when the composition is restored (e.g. right after the ViewModel/StateFlow is
    // reattached) — the index/offset are only read once real content is already showing.
    var savedScrollIndex by rememberSaveable { mutableIntStateOf(0) }
    var savedScrollOffset by rememberSaveable { mutableIntStateOf(0) }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = savedScrollIndex,
        initialFirstVisibleItemScrollOffset = savedScrollOffset
    )
    DisposableEffect(Unit) {
        onDispose {
            savedScrollIndex = listState.firstVisibleItemIndex
            savedScrollOffset = listState.firstVisibleItemScrollOffset
        }
    }

    // While searching, "Viagens anteriores" is forced open so matches there are
    // visible without a manual tap; clearing the search restores whatever state
    // (expanded/collapsed) the section was in right before the search started.
    //
    // wasSearching is itself rememberSaveable so this effect can tell a genuine
    // search transition apart from the screen simply being restored (e.g. after
    // returning from Trip Detail, which disposes and freshly recomposes this
    // composable, re-running LaunchedEffect for whatever key it currently holds).
    // Without this guard, restoring with isSearching=false always re-ran the
    // "else" branch and stomped the just-restored pastExpanded back to false.
    val isSearching = state.query.isNotBlank()
    var wasSearching by rememberSaveable { mutableStateOf(isSearching) }
    LaunchedEffect(isSearching) {
        if (isSearching != wasSearching) {
            if (isSearching) {
                pastExpandedBeforeSearch = pastExpanded
                pastExpanded = true
            } else {
                pastExpanded = pastExpandedBeforeSearch
            }
            wasSearching = isSearching
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        // AJUSTE (padronização dos ícones do topo): mesmo espaçamento entre os
        // três elementos já usado no topo de TravelDetailScreen (TopBarIcon
        // reserva Space8 depois de cada ícone, além do Space4 já aplicado
        // pelo Row de AppTopBar) — tamanhos (Icon40/Icon20) já eram idênticos.
        AppTopBar(
            title = stringResource(R.string.travels_title),
            icon = AppIcons.Luggage,
            // AJUSTE (contador de viagens): "xx viagens registradas"; sem viagens a
            // linha não aparece (a tela já tem o estado vazio próprio).
            subtitle = state.totalCount.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.travels_registered_count, it, it) }
        ) {
            Box(
                modifier = Modifier
                    .size(Icon40)
                    .clip(CircleShape)
                    .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenProfile
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Person,
                    contentDescription = stringResource(R.string.travels_open_profile),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Icon20)
                )
            }
            Spacer(Modifier.width(Space8))
            Box(
                modifier = Modifier
                    .size(Icon40)
                    .clip(CircleShape)
                    .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenTravelGuides
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Explore,
                    contentDescription = stringResource(R.string.travels_open_travel_guides),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Icon20)
                )
            }
            Spacer(Modifier.width(Space8))
            Box(
                modifier = Modifier
                    .size(Icon40)
                    .clip(CircleShape)
                    .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onAddTravel
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = stringResource(R.string.travels_add),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Icon20)
                )
            }
            Spacer(Modifier.width(Space8))
        }

        if (state.hasAnyTravels) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(start = Space16, end = Space16, top = Space12, bottom = Space12)
            ) {
                AppSearchBar(
                    query = state.query,
                    onQueryChange = viewModel::setQuery,
                    onClear = { viewModel.setQuery("") },
                    placeholder = stringResource(R.string.travels_search_hint)
                )
            }
        }

        if (!state.hasAnyTravels) {
            EmptyTravels(modifier = Modifier.weight(1f))
        } else if (state.isEmpty) {
            EmptySearchResults(modifier = Modifier.weight(1f))
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space20),
                verticalArrangement = Arrangement.spacedBy(Space12)
            ) {
                items(state.upcomingTravels, key = { it.id }) { item ->
                    TravelCard(
                        item = item,
                        onClick = { onTravelClick(item.id) },
                        onLongPress = { duplicateMenuTarget = item }
                    )
                }
                if (state.pastTravels.isNotEmpty()) {
                    item(key = "past_travels_header") {
                        PastTravelsHeader(
                            expanded = pastExpanded,
                            onClick = { pastExpanded = !pastExpanded },
                            modifier = Modifier.padding(top = Space8)
                        )
                    }
                    if (pastExpanded) {
                        items(state.pastTravels, key = { it.id }) { item ->
                            TravelCard(
                                item = item,
                                onClick = { onTravelClick(item.id) },
                                onLongPress = { duplicateMenuTarget = item }
                            )
                        }
                    }
                }
            }
        }
    }

    // AJUSTE (posicionamento do menu "Duplicar"): overlay de tela inteira,
    // com scrim e a opção "Duplicar" centralizada horizontal e verticalmente
    // — nunca ancorado/deslocado em relação ao card que originou a pressão
    // longa, e sempre na mesma posição independentemente de qual card foi
    // pressionado. Tocar fora (no scrim) cancela sem duplicar.
    duplicateMenuTarget?.let { target ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { duplicateMenuTarget = null }
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .clip(ShapeL)
                    .background(AppTheme.colors.surface1)
                    .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeL)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            duplicateMenuTarget = null
                            onDuplicateTravel(target.id)
                        }
                    )
                    .padding(horizontal = Space24, vertical = Space16),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space12)
            ) {
                Icon(
                    imageVector = AppIcons.Duplicate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Icon20)
                )
                Text(
                    text = stringResource(R.string.travels_duplicate_action),
                    style = AppTextStyles.settingsLabel,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
    }
}

/**
 * AJUSTE (redesign dos cards de Viagens): segue a mesma linguagem visual do
 * card de Salas VIP ([com.dantweet.loungeflightcontrol.ui.components.LoungeCard]) —
 * Row de altura mínima intrínseca, bloco lateral esquerdo com gradiente na cor
 * de destaque e divisor tracejado à direita, conteúdo principal numa coluna
 * à direita. Adaptado ao contexto de Viagens: o bloco lateral não tem código
 * geográfico (IATA/cidade/estado/país) nem estrela de favorito — viagens não
 * têm esse conceito — mostra exclusivamente a duração (noites/dias), sempre
 * fixa e sem nenhuma interação própria (sem o antigo ícone "ⓘ"/easter egg).
 */
// AJUSTE (destaque de viagem em andamento): startDate/endDate inclusivos,
// comparados com a data local do dispositivo — recalculado a cada
// recomposição (mesmo padrão de "computado, não armazenado" já usado em
// FlightEntity.isActive()/hasDeparted()), nunca precisa de edição manual.
// Datas em formato inválido (não deveria ocorrer, mas por segurança) não
// aplicam o destaque, em vez de derrubar a tela.
private fun isTravelOngoing(startDate: String, endDate: String): Boolean = runCatching {
    val today = LocalDate.now()
    val start = LocalDate.parse(startDate)
    val end = LocalDate.parse(endDate)
    !today.isBefore(start) && !today.isAfter(end)
}.getOrDefault(false)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TravelCard(item: TravelListItem, onClick: () -> Unit, onLongPress: () -> Unit) {
    val ongoing = isTravelOngoing(item.startDate, item.endDate)
    val borderWidth = if (ongoing) BorderMedium else BorderThin
    val borderColor = if (ongoing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(ShapeL)
            .background(AppTheme.colors.surface1)
            .border(borderWidth, borderColor, ShapeL)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress
            )
    ) {
        TravelDurationColumn(
            startDate = item.startDate,
            endDate = item.endDate,
            countryCodes = item.destinationCountryCodesInOrder
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = Space16, vertical = Space14),
            verticalArrangement = Arrangement.spacedBy(Space4)
        ) {
            Text(
                text = item.title,
                style = AppTextStyles.travelName,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space4)) {
                Icon(
                    imageVector = AppIcons.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Icon16)
                )
                val place = formatCityStateCountry(item.destinationCity, item.destinationState, item.stateCountry)
                Text(text = place, style = AppTextStyles.tripCity, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                text = "${formatDateDisplay(item.startDate)} • ${formatDateDisplay(item.endDate)}",
                style = AppTextStyles.tripDetail,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space4)
            )
        }
    }
}

/**
 * Bloco lateral esquerdo — mesma estrutura visual do bloco de aeroporto do
 * [com.dantweet.loungeflightcontrol.ui.components.LoungeCard] (gradiente na
 * cor de destaque + divisor tracejado à direita), só com conteúdo diferente:
 * a duração da viagem, sempre em duas linhas ("X NOITES" / "X DIAS"), sem
 * nenhuma interação própria. Cálculo preservado exatamente — ver
 * [tripDurationInNights]/[tripDurationInDays].
 *
 * AJUSTE (bandeiras dos países): terceira linha opcional, abaixo de "X DIAS"
 * — até 3 bandeiras (emoji), sempre numa única linha, dos primeiros países
 * distintos encontrados na ordem das cidades cadastradas ([countryCodes], já
 * nessa ordem — ver [TravelListItem.destinationCountryCodesInOrder]). Omitida
 * por completo quando não há nenhum país com código estruturado.
 *
 * AJUSTE (cores de "NOITES"/"DIAS"): "X NOITES" continua na cor de destaque
 * (`colorScheme.primary`, inalterada); "X DIAS" passou a usar o mesmo cinza
 * das informações secundárias do card (`colorScheme.onSurfaceVariant`, igual
 * ao ícone de localização ao lado da cidade). Fonte/tamanho/alinhamento/
 * espaçamento/estrutura do bloco inalterados.
 */
@Composable
private fun TravelDurationColumn(startDate: String, endDate: String, countryCodes: List<String>) {
    val outlineColor = MaterialTheme.colorScheme.outline
    val flags = remember(countryCodes) { firstDistinctCountryFlags(countryCodes) }
    Column(
        modifier = Modifier
            .width(TravelDurationColumnWidth)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = AppAlpha.LoungeColumnTop),
                        MaterialTheme.colorScheme.primary.copy(alpha = AppAlpha.LoungeColumnBottom)
                    )
                )
            )
            .drawBehind {
                val x = size.width - BorderThin.toPx() / 2f
                drawLine(
                    color = outlineColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = BorderThin.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                )
            }
            .padding(horizontal = Space4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val nights = tripDurationInNights(startDate, endDate)
        val days = tripDurationInDays(startDate, endDate)
        Text(
            text = pluralStringResource(R.plurals.travel_card_duration_nights, nights.toInt(), nights),
            style = AppTextStyles.historyBadge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = pluralStringResource(R.plurals.travel_card_duration_days, days.toInt(), days),
            style = AppTextStyles.historyBadge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(top = Space2)
        )
        flagRows(flags).forEach { row ->
            Text(
                text = row.joinToString(" "),
                style = AppTextStyles.terminal,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(top = Space2)
            )
        }
    }
}

/**
 * AJUSTE (bandeiras — distribuição em linhas, até 6 países): nunca mais de 3
 * bandeiras por linha e nunca mais de 2 linhas. 1/2/3 bandeiras ficam em uma
 * única linha; 4 vira 2+2; 5 vira 3+2; 6 vira 3+3. Cada linha é centralizada
 * independentemente (herdado do `horizontalAlignment` do [Column] pai).
 */
private fun flagRows(flags: List<String>): List<List<String>> = when {
    flags.isEmpty() -> emptyList()
    flags.size <= 3 -> listOf(flags)
    flags.size == 4 -> listOf(flags.subList(0, 2), flags.subList(2, 4))
    flags.size == 5 -> listOf(flags.subList(0, 3), flags.subList(3, 5))
    else -> listOf(flags.subList(0, 3), flags.subList(3, 6))
}

@Composable
private fun PastTravelsHeader(expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = Space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        OverlineLabel(text = stringResource(R.string.travels_past_section_title))
        Icon(
            imageVector = if (expanded) AppIcons.ChevronUp else AppIcons.ChevronDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Icon20)
        )
    }
}

@Composable
private fun EmptySearchResults(modifier: Modifier = Modifier) {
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
            text = stringResource(R.string.travels_search_empty),
            style = AppTextStyles.sheetTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = Space12)
        )
    }
}

@Composable
private fun EmptyTravels(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Space40),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = AppIcons.Luggage,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(Icon40)
        )
        Text(
            text = stringResource(R.string.travels_empty_title),
            style = AppTextStyles.sheetTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = Space12)
        )
        Text(
            text = stringResource(R.string.travels_empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space8)
        )
    }
}
