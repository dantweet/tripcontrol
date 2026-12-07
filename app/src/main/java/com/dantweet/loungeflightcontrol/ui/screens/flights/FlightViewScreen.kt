package com.dantweet.loungeflightcontrol.ui.screens.flights

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.dantweet.loungeflightcontrol.notifications.GateFeature
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.GATE_NOT_AVAILABLE
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.util.MoneyFormatter
import com.dantweet.loungeflightcontrol.domain.util.searchAirports
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.SelectorButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay
import com.dantweet.loungeflightcontrol.ui.theme.AppAlpha
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.ShapeS
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.util.LocalDateTimeFormat

/**
 * AJUSTE (reformular visualização do voo): mesmo layout/estrutura/organização
 * de `FlightFormScreen` (Adicionar/Editar Voo) — não uma lista simples —
 * porém inteiramente SOMENTE LEITURA: todo `SelectorButton` recebe
 * `onClick = {}` (nenhum seletor abre) e todo `AppTextField` recebe
 * `enabled = false` (nenhum teclado abre, nenhum valor muda), reaproveitando
 * exatamente os mesmos componentes/estilos visuais — inclusive o visual
 * "desabilitado" já existente desses componentes, mesmo usado por outras
 * telas do app para exibir campos travados (ex.: `SalaEditScreen`). Nenhum
 * estado de `FlightsViewModel` é alterado por esta tela; os valores exibidos
 * vêm inteiramente de [item], já carregado pela lista "Voos Ativos".
 */
@Composable
fun FlightViewScreen(
    item: FlightWithAirline?,
    onBack: () -> Unit,
    onEditFlight: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = stringResource(R.string.flight_view_title), onBack = onBack)

        if (item != null) {
            val flight = item.flight
            val context = LocalContext.current
            val dateTimeFormat = LocalDateTimeFormat.current
            val flightNumberSuffix = flight.flightNumber.removePrefix(flight.airlineIata)
            val originAirport = remember(flight.originIata) {
                searchAirports(context, flight.originIata).firstOrNull { it.iata.equals(flight.originIata, ignoreCase = true) }
            }
            val destinationAirport = remember(flight.destinationIata) {
                searchAirports(context, flight.destinationIata).firstOrNull { it.iata.equals(flight.destinationIata, ignoreCase = true) }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space16, vertical = Space16)
            ) {
                // ── 1. Airline ──────────────────────────────────────────
                ViewFieldLabel(stringResource(R.string.flight_form_airline))
                SelectorButton(
                    text = item.airline?.let { "${flight.airlineIata} – ${it.name}" } ?: flight.airlineIata,
                    isPlaceholder = false,
                    onClick = {},
                    borderColor = MaterialTheme.colorScheme.outline
                )
                Spacer(Modifier.height(Space10))

                // ── 2. Data do Voo + Localizador ────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(Space8),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        ViewFieldLabel(stringResource(R.string.flight_form_date))
                        SelectorButton(
                            modifier = Modifier.weight(1f),
                            text = formatDateDisplay(flight.date),
                            isPlaceholder = false,
                            onClick = {},
                            borderColor = MaterialTheme.colorScheme.outline,
                            trailingIcon = AppIcons.CalendarToday
                        )
                    }
                    AppTextField(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        fillHeight = true,
                        value = flight.locator.orEmpty(),
                        onValueChange = {},
                        enabled = false,
                        label = stringResource(R.string.flight_form_locator)
                    )
                }
                Spacer(Modifier.height(Space10))

                // ── 3. Número do voo + Assento + Portão ─────────────────
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(Space8)
                ) {
                    AppTextField(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        fillHeight = true,
                        value = flightNumberSuffix,
                        onValueChange = {},
                        enabled = false,
                        label = stringResource(R.string.label_flight_number),
                        prefix = {
                            Text(
                                "${flight.airlineIata} ",
                                style = AppTextStyles.settingsLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                    // AJUSTE (Portão de embarque): a metade que era só do Assento
                    // agora é dividida igualmente entre Assento e Portão.
                    // Portão inativado (GateFeature): só o Assento, como antes.
                    if (!GateFeature.ENABLED) {
                        AppTextField(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            fillHeight = true,
                            value = flight.seat.orEmpty(),
                            onValueChange = {},
                            enabled = false,
                            label = stringResource(R.string.flight_form_seat)
                        )
                    } else Row(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(Space8)
                    ) {
                        AppTextField(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            fillHeight = true,
                            value = flight.seat.orEmpty(),
                            onValueChange = {},
                            enabled = false,
                            label = stringResource(R.string.flight_form_seat)
                        )
                        AppTextField(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            fillHeight = true,
                            value = flight.gate ?: GATE_NOT_AVAILABLE,
                            onValueChange = {},
                            enabled = false,
                            label = stringResource(R.string.flight_form_gate)
                        )
                    }
                }
                Spacer(Modifier.height(Space10))

                // ── 4. Valores pagos (dinheiro/milhas) ──────────────────
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(Space8)
                ) {
                    val currency = flight.cashCurrency?.let { ExpenseCurrency.fromCode(it) } ?: ExpenseCurrency.BRL
                    AppTextField(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        fillHeight = true,
                        value = flight.cashAmountMinor?.let { MoneyFormatter.formatAmount(it) }.orEmpty(),
                        onValueChange = {},
                        enabled = false,
                        label = stringResource(R.string.flight_form_cash_amount),
                        // AJUSTE: mesmo chip visual de moeda do formulário (ShapeS +
                        // surface3), sem `clickable` — nenhum seletor de moeda abre.
                        prefix = {
                            Box(modifier = Modifier.padding(end = Space4)) {
                                Text(
                                    text = currency.symbol,
                                    style = AppTextStyles.tripBadge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clip(ShapeS)
                                        .background(AppTheme.colors.surface3)
                                        .padding(horizontal = Space8, vertical = Space4)
                                )
                            }
                        }
                    )
                    AppTextField(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        fillHeight = true,
                        value = flight.milesAmount?.toString().orEmpty(),
                        onValueChange = {},
                        enabled = false,
                        label = stringResource(R.string.flight_form_miles_amount)
                    )
                }
                Spacer(Modifier.height(Space10))

                // ── 5. Rota (origem / destino) ──────────────────────────
                ViewFieldLabel(stringResource(R.string.flight_form_route))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space8),
                    verticalAlignment = Alignment.Top
                ) {
                    ReadOnlyIataField(
                        modifier = Modifier.weight(1f),
                        iata = flight.originIata,
                        airportName = originAirport?.name,
                        airportCity = originAirport?.city,
                        label = stringResource(R.string.flight_form_origin)
                    )
                    ReadOnlyIataField(
                        modifier = Modifier.weight(1f),
                        iata = flight.destinationIata,
                        airportName = destinationAirport?.name,
                        airportCity = destinationAirport?.city,
                        label = stringResource(R.string.flight_form_destination)
                    )
                }
                Spacer(Modifier.height(Space10))

                // ── 6. Horário de partida / chegada ─────────────────────
                Row(horizontalArrangement = Arrangement.spacedBy(Space8)) {
                    Column(modifier = Modifier.weight(1f)) {
                        ViewFieldLabel(stringResource(R.string.flight_form_departure_time))
                        SelectorButton(
                            text = dateTimeFormat.time(flight.departureTimeLocal),
                            isPlaceholder = false,
                            onClick = {},
                            borderColor = MaterialTheme.colorScheme.outline,
                            trailingIcon = AppIcons.Schedule
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        ViewFieldLabel(stringResource(R.string.flight_form_arrival_time))
                        SelectorButton(
                            text = flight.arrivalTimeLocal?.let { dateTimeFormat.time(it) } ?: stringResource(R.string.flight_form_select_time),
                            isPlaceholder = flight.arrivalTimeLocal.isNullOrBlank(),
                            onClick = {},
                            borderColor = MaterialTheme.colorScheme.outline,
                            trailingIcon = AppIcons.Schedule
                        )
                    }
                }
                Spacer(Modifier.height(Space10))

                // ── 7. Nacional / Internacional ─────────────────────────
                ViewFieldLabel(stringResource(R.string.flight_form_type))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ShapeM)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
                        .padding(Space4),
                    horizontalArrangement = Arrangement.spacedBy(Space4)
                ) {
                    listOf(false to stringResource(R.string.flight_form_domestic), true to stringResource(R.string.flight_form_international)).forEach { (isIntl, label) ->
                        val selected = flight.isInternational == isIntl
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(ShapeM)
                                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .padding(vertical = Space12),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                style = AppTextStyles.settingsLabel,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(Space10))

                // ── 8. Tipo de voo (Ida/Volta/Conexão) ──────────────────
                ViewFieldLabel(stringResource(R.string.flight_form_type_label))
                Row(horizontalArrangement = Arrangement.spacedBy(Space8)) {
                    FlightType.entries.forEach { type ->
                        val selected = flight.flightType == type.name
                        Box(
                            modifier = Modifier
                                .clip(ShapeM)
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else AppTheme.colors.surface1)
                                .border(
                                    BorderThin,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    ShapeM
                                )
                                .padding(horizontal = Space12, vertical = Space8),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                stringResource(type.labelResId),
                                style = AppTextStyles.city,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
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
                    text = stringResource(R.string.flight_view_edit_button),
                    onClick = onEditFlight,
                    enabled = item != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// AJUSTE: cópia local do rótulo usado em FlightFormScreen (privado naquele
// arquivo) — mesmo estilo/peso/cor, para não precisar expor um `internal`
// novo ali nem arriscar qualquer mudança na tela de Editar/Adicionar Voo.
@Composable
private fun ViewFieldLabel(text: String) {
    Text(
        text = text,
        style = AppTextStyles.fieldLabel.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = Space4)
    )
}

// AJUSTE: equivalente somente-leitura de `IataSearchField` — mesmo texto do
// IATA (enabled = false, nenhuma busca/sugestão interativa) e, quando
// conhecido, o mesmo chip de identificação do aeroporto (iata - cidade -
// nome) sempre visível, no lugar de só aparecer ao perder o foco.
@Composable
private fun ReadOnlyIataField(
    iata: String,
    airportName: String?,
    airportCity: String?,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        AppTextField(
            value = iata,
            onValueChange = {},
            enabled = false,
            label = label
        )
        if (!airportCity.isNullOrBlank()) {
            val display = if (!airportName.isNullOrBlank()) "$iata - $airportCity - $airportName" else "$iata - $airportCity"
            Box(
                modifier = Modifier
                    .padding(top = Space4)
                    .clip(ShapeM)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = Space8, vertical = Space4)
            ) {
                Text(text = display, style = AppTextStyles.city, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
