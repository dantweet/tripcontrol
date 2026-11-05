package com.dantweet.loungeflightcontrol.ui.screens.home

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.NextFlightCard
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.lounges.LoungesViewModel
import com.dantweet.loungeflightcontrol.ui.model.LoungeUiItem
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.AvatarHome
import com.dantweet.loungeflightcontrol.ui.theme.BorderMedium
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Icon26
import com.dantweet.loungeflightcontrol.ui.theme.ShapeL
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.SquareIcon36
import com.dantweet.loungeflightcontrol.ui.theme.Space3
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.StatIconSize
import com.dantweet.loungeflightcontrol.ui.util.resolveStatLine

@Composable
fun HomeScreen(
    onOpenCards: () -> Unit,
    onOpenLounges: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFlights: () -> Unit,
    onOpenTravels: () -> Unit,
    onAddSala: () -> Unit,
    onAddCard: () -> Unit,
    onAddFlight: () -> Unit,
    onAddTravel: () -> Unit,
    onManagePrograms: () -> Unit,
    onLoungeClick: (String) -> Unit,
    onOpenTravel: (String) -> Unit,
    // AJUSTE (Card de curiosidades do Perfil do Viajante na Home): same
    // existing screen/route the Travels tab already opens it from — never a
    // new screen/route.
    onOpenProfile: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val travelerCuriosity by viewModel.travelerCuriosity.collectAsStateWithLifecycle()
    // AJUSTE (Retrospectiva Anual).
    val retrospective by viewModel.retrospective.collectAsStateWithLifecycle()
    var showRetrospective by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PermissionChecker.PERMISSION_GRANTED
            if (!granted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    // Battery optimization can silently drop pending flight alarms on some OEMs. The
    // system dialog has no "don't ask again", so — unlike the POST_NOTIFICATIONS request
    // above, which the OS itself stops re-prompting for — the app must remember on its
    // own that it already asked (regardless of the answer) and never ask a second time.
    val batteryOptRequested by viewModel.batteryOptRequested.collectAsStateWithLifecycle()
    val batteryOptLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
    LaunchedEffect(batteryOptRequested) {
        if (batteryOptRequested == false) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!powerManager.isIgnoringBatteryOptimizations(context.packageName)) {
                val intent = Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}")
                )
                runCatching { batteryOptLauncher.launch(intent) }
            }
            viewModel.markBatteryOptRequested()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        HomeHeader(
            initial = state.nomeUsuario.firstOrNull()?.uppercase() ?: "?",
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space20),
            verticalArrangement = Arrangement.spacedBy(Space16)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                    OverlineLabel(stringResource(R.string.home_next_flight))
                    NextFlightCard(info = state.nextFlight, linkedTravel = state.nextFlightTravel)
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Space10)) {
                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = AppIcons.Luggage,
                        value = state.travelsCount.toString(),
                        label = stringResource(R.string.home_tab_travels),
                        onClick = onOpenTravels
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = AppIcons.Flight,
                        value = state.flightsCount.toString(),
                        label = stringResource(R.string.home_tab_flights),
                        onClick = onOpenFlights
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = AppIcons.Lounge,
                        value = state.salasCount.toString(),
                        label = stringResource(R.string.home_tab_lounges),
                        onClick = onOpenLounges
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = AppIcons.CreditCard,
                        value = state.cardsCount.toString(),
                        label = stringResource(R.string.home_tab_cards),
                        onClick = onOpenCards
                    )
                }
            }

            // AJUSTE (Retrospectiva Anual): abaixo dos indicadores (Viagens/Voos/
            // Salas/Cartões) acima, e antes do onboarding/"próxima viagem" — nunca
            // mexe no card Déjà Vu, que fica mais abaixo, dentro de "Informações".
            retrospective?.let { data ->
                item {
                    RetrospectiveEntryCard(year = data.year, onClick = { showRetrospective = true })
                }
            }

            when (state.onboardingState) {
                HomeOnboardingState.NO_CARD -> item {
                    OnboardingCard(
                        icon = AppIcons.CreditCard,
                        title = stringResource(R.string.home_onboarding_no_card_title),
                        message = stringResource(R.string.home_onboarding_no_card_message),
                        ctaLabel = stringResource(R.string.home_onboarding_no_card_cta),
                        onClick = onAddCard
                    )
                }
                HomeOnboardingState.NO_FLIGHT -> item {
                    OnboardingCard(
                        icon = AppIcons.Flight,
                        title = stringResource(R.string.home_onboarding_has_card_title),
                        message = stringResource(R.string.home_onboarding_has_card_message),
                        ctaLabel = stringResource(R.string.home_onboarding_has_card_cta),
                        onClick = onAddFlight
                    )
                }
                HomeOnboardingState.NO_TRAVEL -> item {
                    OnboardingCard(
                        icon = AppIcons.Luggage,
                        title = stringResource(R.string.home_onboarding_no_travel_title),
                        message = stringResource(R.string.home_onboarding_no_travel_message),
                        ctaLabel = stringResource(R.string.home_onboarding_no_travel_cta),
                        onClick = onAddTravel
                    )
                }
                HomeOnboardingState.NO_LODGING -> item {
                    OnboardingCard(
                        icon = AppIcons.Hotel,
                        title = stringResource(R.string.home_onboarding_no_lodging_title),
                        message = stringResource(R.string.home_onboarding_no_lodging_message),
                        ctaLabel = stringResource(R.string.home_onboarding_no_lodging_cta),
                        onClick = onOpenTravels
                    )
                }
                HomeOnboardingState.NONE -> Unit
            }

            item { OverlineLabel(stringResource(R.string.home_information)) }

            item {
                val trip = state.nextTripInfo
                InfoRow(
                    icon = AppIcons.Luggage,
                    text = if (trip != null) {
                        when (trip.phase) {
                            NextTripPhase.ONGOING -> stringResource(R.string.home_info_ongoing_trip, trip.city)
                            NextTripPhase.LAST_DAY -> stringResource(R.string.home_info_last_day_trip, trip.city)
                            NextTripPhase.TODAY -> stringResource(R.string.home_info_next_trip_today, trip.city)
                            NextTripPhase.TOMORROW -> stringResource(R.string.home_info_next_trip_tomorrow, trip.city)
                            NextTripPhase.UPCOMING -> stringResource(R.string.home_info_next_trip, trip.city, trip.daysUntil)
                        }
                    } else {
                        stringResource(R.string.home_info_no_next_trip)
                    },
                    onClick = trip?.let { { onOpenTravel(it.travelId) } }
                )
            }
            val dejaVu = state.dejaVuInfo
            if (dejaVu != null) {
                item {
                    InfoRow(
                        icon = AppIcons.History,
                        text = if (dejaVu.isLastYear) {
                            stringResource(R.string.home_info_deja_vu_last_year, dejaVu.city)
                        } else {
                            stringResource(R.string.home_info_deja_vu_year, dejaVu.year, dejaVu.city)
                        },
                        onClick = { onOpenTravel(dejaVu.travelId) }
                    )
                }
            } else {
                // AJUSTE (Card de curiosidades do Perfil do Viajante na Home): only
                // ever shown in the déjà vu row's place, never alongside it — same
                // InfoRow shape, opens the existing Perfil do Viajante screen.
                travelerCuriosity?.let { line ->
                    item {
                        InfoRow(
                            icon = AppIcons.Person,
                            text = resolveStatLine(line),
                            onClick = onOpenProfile
                        )
                    }
                }
            }

            if (state.nextTripLounges.isNotEmpty()) {
                // AJUSTE 3: Home shows at most 5 (same order already used here — no
                // new sort); "Ver mais" only appears past that, and just navigates to
                // Lounges via the same callback as the bottom nav tab, so the
                // screen's own persisted filters (untouched here) apply as-is.
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OverlineLabel(stringResource(R.string.home_favorite_lounges))
                        if (state.nextTripLounges.size > 5) {
                            Text(
                                text = stringResource(R.string.label_see_all),
                                style = AppTextStyles.city,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            // AJUSTE (filtro "Próxima viagem"): pré-seleciona o
                                            // filtro na tela de Salas VIP para este acesso apenas.
                                            LoungesViewModel.pendingNextTripFilter = true
                                            onOpenLounges()
                                        }
                                    )
                                    .padding(Space4)
                            )
                        }
                    }
                }
                state.nextTripLounges.take(5).forEach { item ->
                    item(key = item.sala.sala.id) {
                        FavoriteLoungeRow(
                            item = item,
                            onClick = { onLoungeClick(item.sala.sala.id) }
                        )
                    }
                }
            }
        }
    }

    // AJUSTE (Retrospectiva Anual).
    if (showRetrospective) {
        retrospective?.let { data ->
            RetrospectiveDialog(retrospective = data, onDismiss = { showRetrospective = false })
        }
    }
}

// ── Retrospectiva Anual — card de entrada ──────────────────────────────────

/** AJUSTE (Retrospectiva Anual): mesma linguagem visual de [InfoRow], com
 *  contorno na cor Accent (mesmo padrão já usado para destacar o que é
 *  "especial" em outras telas do app) para se diferenciar visualmente de um
 *  InfoRow comum — nunca reaproveita nem altera o card Déjà Vu. */
@Composable
private fun RetrospectiveEntryCard(year: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderMedium, MaterialTheme.colorScheme.primary, ShapeM)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = Space14, vertical = Space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space14)
    ) {
        Box(
            modifier = Modifier.size(SquareIcon36).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = AppIcons.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.retrospective_home_title, year),
                style = AppTextStyles.settingsLabel,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.retrospective_home_subtitle),
                style = AppTextStyles.city,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(AppIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(Icon18))
    }
}

@Composable
private fun HomeHeader(initial: String, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Space20, end = Space20, top = Space14, bottom = Space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space10)
            ) {
                Icon(AppIcons.Flight, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon26))
                Text(
                    text = "Trip Control",
                    style = AppTextStyles.appTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Box(
                modifier = Modifier
                    .size(AvatarHome)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenSettings
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Settings,
                    contentDescription = stringResource(R.string.nav_settings),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(Icon26)
                )
            }
        }
        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

// ── Lounge row ───────────────────────────────────────────────────────────────

@Composable
private fun FavoriteLoungeRow(item: LoungeUiItem, onClick: () -> Unit) {
    val sala = item.sala.sala
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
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
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(AppIcons.Lounge, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = sala.nome,
                style = AppTextStyles.settingsLabel,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${sala.codigoIATA} · ${sala.cidade}",
                style = AppTextStyles.city,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (item.hasAccess) {
            Box(
                modifier = Modifier
                    .clip(ShapeM)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = Space8, vertical = Space4)
            ) {
                Text(stringResource(R.string.home_access_badge), style = AppTextStyles.city, color = MaterialTheme.colorScheme.primary)
            }
        }
        Icon(AppIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(Icon18))
    }
}

// ── Stat card ────────────────────────────────────────────────────────────────

@Composable
private fun StatCard(
    icon: ImageVector,
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = Space10, vertical = Space12),
        verticalArrangement = Arrangement.spacedBy(Space3)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(StatIconSize))
        Text(text = value, style = AppTextStyles.statValue, color = MaterialTheme.colorScheme.onSurface)
        Text(text = label, style = AppTextStyles.city, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ── Info row (AJUSTE 5) ──────────────────────────────────────────────────────

/** Informational row — same card shape as the old QuickAction it replaces.
 *  AJUSTE 2: [onClick] navigates straight to the travel the info was built
 *  from, when there is one (null keeps the row non-interactive, e.g. the "no
 *  next trip" fallback text — nothing to navigate to). */
@Composable
private fun InfoRow(icon: ImageVector, text: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
            .padding(horizontal = Space14, vertical = Space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space14)
    ) {
        Box(
            modifier = Modifier.size(SquareIcon36).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
        }
        Text(text = text, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
    }
}

// ── Onboarding card ──────────────────────────────────────────────────────────

@Composable
private fun OnboardingCard(
    icon: ImageVector,
    title: String,
    message: String,
    ctaLabel: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeL)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeL)
            .padding(Space16),
        verticalArrangement = Arrangement.spacedBy(Space12)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space12)
        ) {
            Box(
                modifier = Modifier
                    .size(SquareIcon36)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
            }
            Text(
                text = title,
                style = AppTextStyles.settingsLabel,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = message,
            style = AppTextStyles.city,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Row(
                modifier = Modifier
                    .clip(ShapeM)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                    .padding(horizontal = Space12, vertical = Space8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space4)
            ) {
                Icon(AppIcons.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon16))
                Text(ctaLabel, style = AppTextStyles.city, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

