package com.dantweet.loungeflightcontrol.ui.screens.flights

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.CheckinLink
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.FlightCardBack
import com.dantweet.loungeflightcontrol.ui.components.FlipCard
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.airlinePlaneCardBackground
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.util.LocalDateTimeFormat
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeFull
import com.dantweet.loungeflightcontrol.ui.theme.ShapeL
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space24
import com.dantweet.loungeflightcontrol.ui.theme.White
import com.dantweet.loungeflightcontrol.ui.theme.White60
import com.dantweet.loungeflightcontrol.ui.theme.White65
import com.dantweet.loungeflightcontrol.domain.util.buildFlightStatusSearchUrl
import com.dantweet.loungeflightcontrol.domain.util.isCheckinOpen
import kotlinx.coroutines.launch

@Composable
fun FlightsScreen(
    onOpenSettings: () -> Unit,
    onOpenFlightForm: () -> Unit,
    // AJUSTE (visualização de voo separada da edição): ícone de olho no card —
    // abre a nova tela de visualização somente leitura, nunca a edição direta.
    onViewFlight: (String) -> Unit,
    autoOpenForm: Boolean = false,
    onAutoFormHandled: () -> Unit = {},
    viewModel: FlightsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var deleteTarget by remember { mutableStateOf<FlightEntity?>(null) }

    LaunchedEffect(autoOpenForm) {
        if (autoOpenForm) {
            viewModel.openAddForm()
            onOpenFlightForm()
            onAutoFormHandled()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .screenEnter()
        ) {
            AppTopBar(
                title = stringResource(R.string.flights_title),
                icon = AppIcons.Flight,
                actions = {
                    Box(
                        modifier = Modifier
                            .size(Icon40)
                            .clip(ShapeM)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { viewModel.openAddForm(); onOpenFlightForm() }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Add,
                            contentDescription = stringResource(R.string.home_add_flight),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Icon20)
                        )
                    }
                }
            )

            if (state.flights.isEmpty()) {
                FlightsEmptyState(onAdd = { viewModel.openAddForm(); onOpenFlightForm() })
            } else {
                // state.flights already excludes departed flights (FlightsViewModel
                // re-filters every 30s via the same isActive() rule as "Próximo Voo"), so
                // the first item here is always the correct, currently-valid next flight.
                val next = state.flights.first()
                val others = state.flights.drop(1)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space20),
                    verticalArrangement = Arrangement.spacedBy(Space8)
                ) {
                    item {
                        OverlineLabel(stringResource(R.string.flights_next_section))
                    }
                    item {
                        FlightRow(
                            item = next,
                            onView = { onViewFlight(next.flight.id) },
                            onDelete = { deleteTarget = next.flight },
                            // AJUSTE (confirmação de cópia duplicada): API 33+ já mostra a
                            // confirmação nativa do próprio Android — sem forma pública de
                            // suprimi-la, então este Snackbar só aparece em versões
                            // anteriores, evitando as duas confirmações empilhadas.
                            onCopyLocator = {
                                clipboardManager.setText(AnnotatedString(next.flight.locator ?: ""))
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(context.getString(R.string.flights_locator_copied))
                                    }
                                }
                            }
                        )
                    }

                    if (others.isNotEmpty()) {
                        item { Spacer(Modifier.height(Space8)) }
                        item { OverlineLabel(stringResource(R.string.flights_other_section)) }
                        items(others, key = { it.flight.id }) { item ->
                            FlightRow(
                                item = item,
                                onView = { onViewFlight(item.flight.id) },
                                onDelete = { deleteTarget = item.flight },
                                onCopyLocator = {
                                    clipboardManager.setText(AnnotatedString(item.flight.locator ?: ""))
                                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(context.getString(R.string.flights_locator_copied))
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(Space16)
        )
    }

    deleteTarget?.let { flight ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    stringResource(R.string.flights_delete_title),
                    style = AppTextStyles.sheetTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    stringResource(R.string.flights_delete_body, flight.flightNumber, flight.originIata, flight.destinationIata),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteFlight(flight.id)
                    deleteTarget = null
                }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun FlightsEmptyState(onAdd: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space12)
        ) {
            Icon(
                imageVector = AppIcons.Flight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Icon40)
            )
            Text(
                text = stringResource(R.string.flights_no_flights),
                style = AppTextStyles.sectionTitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.flights_empty_cta),
                style = AppTextStyles.city,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = Space24)
            )
            Box(
                modifier = Modifier
                    .clip(ShapeL)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onAdd
                    )
                    .padding(horizontal = Space20, vertical = Space12)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space8)
                ) {
                    Icon(AppIcons.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
                    Text(stringResource(R.string.flights_add_button), style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun FlightRow(
    item: FlightWithAirline,
    onView: () -> Unit,
    onDelete: () -> Unit,
    onCopyLocator: () -> Unit
) {
    val flight = item.flight
    val airline = item.airline
    val statusSearchContext = LocalContext.current

    FlipCard(
        modifier = Modifier.fillMaxWidth(),
        front = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeL)
                    .airlinePlaneCardBackground(airlineName = airline?.name, airlineIata = flight.airlineIata)
                    .padding(Space16)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = airline?.name ?: flight.airlineIata,
                                style = AppTextStyles.city,
                                color = White60
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Space8)
                            ) {
                                Text(
                                    text = flight.flightNumber,
                                    style = AppTextStyles.statValue,
                                    color = White
                                )
                                // AJUSTE (Rodada 12, auditoria S07): só link https:// (catálogo pelo catálogo).
                                val checkinUrl = airline?.let { CheckinLink.resolve(it) }
                                if (checkinUrl != null && isCheckinOpen(flight, airline)) {
                                    val ctx = LocalContext.current
                                    Box(
                                        modifier = Modifier
                                            .clip(ShapeFull)
                                            .border(BorderThin, MaterialTheme.colorScheme.primary, ShapeFull)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                CheckinLink.open(ctx, checkinUrl)
                                            }
                                            .padding(horizontal = Space8, vertical = Space4)
                                    ) {
                                        Text(stringResource(R.string.flights_checkin_label), style = AppTextStyles.city, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Space4)) {
                            // AJUSTE (visualização de voo separada da edição): este
                            // ícone (info_outline, desde a v3.3.43 — antes um olho,
                            // trocado por poder ser confundido com o de mostrar/ocultar
                            // valores de Despesas) é a primeira ação — abre a nova tela
                            // de visualização somente leitura (o lápis de edição direta
                            // foi removido do card; editar agora passa por "Editar Voo"
                            // naquela tela).
                            Box(
                                modifier = Modifier
                                    .size(Icon40)
                                    .clip(ShapeM)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onView
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    AppIcons.InfoOutline,
                                    stringResource(R.string.flights_view_flight),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(Icon18)
                                )
                            }
                            // AJUSTE (pesquisa de status do voo): abre uma busca do
                            // Google já pronta para o voo, usando o mesmo mecanismo de
                            // Intent.ACTION_VIEW já usado para o link de check-in acima
                            // — não é uma integração própria de status de voo.
                            Box(
                                modifier = Modifier
                                    .size(Icon40)
                                    .clip(ShapeM)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            statusSearchContext.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(buildFlightStatusSearchUrl(flight)))
                                            )
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(AppIcons.Search, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
                            }
                            Box(
                                modifier = Modifier
                                    .size(Icon40)
                                    .clip(ShapeM)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onDelete
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(AppIcons.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(Icon18))
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space8)
                    ) {
                        Text(flight.originIata, style = AppTextStyles.appTitle, color = White)
                        Icon(AppIcons.Flight, null, tint = White60, modifier = Modifier.size(Icon18))
                        Text(flight.destinationIata, style = AppTextStyles.appTitle, color = White)
                    }

                    val dateTimeFormat = LocalDateTimeFormat.current
                    Row(horizontalArrangement = Arrangement.spacedBy(Space10)) {
                        SurfaceBadge(dateTimeFormat.shortDate(flight.date))
                        SurfaceBadge(dateTimeFormat.time(flight.departureTimeLocal))
                        SurfaceBadge(if (flight.isInternational) stringResource(R.string.label_international) else stringResource(R.string.label_domestic))
                        SurfaceBadge(FlightType.entries.firstOrNull { it.name == flight.flightType }?.let { stringResource(it.labelResId) } ?: flight.flightType)
                        if (!flight.locator.isNullOrBlank()) {
                            SurfaceBadge(flight.locator!!, onClick = onCopyLocator)
                        }
                    }
                }
            }
        },
        back = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeL)
                    .background(AppTheme.colors.surface1)
                    .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeL)
            ) {
                FlightCardBack(flight = flight, travel = item.travel, onGradient = false)
            }
        }
    )
}

@Composable
private fun SurfaceBadge(text: String, onClick: (() -> Unit)? = null) {
    Box(
        modifier = Modifier
            .clip(ShapeM)
            .background(White.copy(alpha = 0.07f))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = Space8, vertical = Space4)
    ) {
        Text(text, style = AppTextStyles.city, color = White65)
    }
}

