package com.dantweet.loungeflightcontrol.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.normalizeGate
import com.dantweet.loungeflightcontrol.domain.util.IATA_CITY_MAP
import com.dantweet.loungeflightcontrol.domain.util.cityNameForIata
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.domain.util.isCheckinOpen
import com.dantweet.loungeflightcontrol.domain.util.planeForAirline
import com.dantweet.loungeflightcontrol.ui.util.LocalDateTimeFormat
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.Surface1Dark
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon11
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Icon26
import com.dantweet.loungeflightcontrol.ui.theme.ShapeL
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.TripBadgeBg
import com.dantweet.loungeflightcontrol.ui.theme.TripBadgeText
import com.dantweet.loungeflightcontrol.ui.theme.TripDetailIcon
import com.dantweet.loungeflightcontrol.ui.theme.TripDetailText
import com.dantweet.loungeflightcontrol.ui.theme.TripDivider
import com.dantweet.loungeflightcontrol.ui.theme.TripFlightIcon
import com.dantweet.loungeflightcontrol.ui.theme.TripGlow
import com.dantweet.loungeflightcontrol.ui.theme.TripRouteLine
import com.dantweet.loungeflightcontrol.ui.theme.White
import com.dantweet.loungeflightcontrol.ui.theme.White60
import com.dantweet.loungeflightcontrol.ui.theme.White88
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/**
 * Single "Próximo Voo" model shared by the Home card and "Voos Ativos" —
 * moved here (from HomeViewModel) so both screens can depend on it without a
 * reverse (screen → screen) import.
 */
data class NextFlightInfo(
    val flight: FlightEntity,
    val airline: AirlineEntity?
)

private val CardHPad = 18.dp
private val CardVPad = 16.dp

// ── "Voos Ativos" card background — airline plane illustration ─────────────
//
// Reproduces the design provided in Dados/designvoos (Voos Ativos.dc.html):
// a solid dark card background with the airline's plane art anchored to the
// right edge, scaled to 165% of the card's height, faded in via a horizontal
// mask (invisible on the left ~34%, fully visible from ~84%) and composited
// with a screen blend at 50% opacity — the plane's own dark-navy background
// contributes nothing under "screen", leaving only a discreet, translucent
// silhouette behind the text. Centralized here (single draw implementation +
// single companhia->asset resolver in domain/util/AirlinePlaneResolver.kt) so
// every "Voos Ativos" card resolves and renders identically, with no
// per-screen conditionals on airline name.
private const val PlaneHeightFraction = 1.65f
private val PlaneMaskBrush = Brush.horizontalGradient(
    0f to Color.Transparent,
    0.34f to Color.Transparent,
    0.58f to Color.Black.copy(alpha = 0.55f),
    0.84f to Color.Black,
    1f to Color.Black
)

fun Modifier.airlinePlaneCardBackground(
    airlineName: String?,
    airlineIata: String?,
    backgroundColor: Color = Surface1Dark
): Modifier = composed {
    val bitmap = ImageBitmap.imageResource(id = planeForAirline(airlineName, airlineIata))
    drawWithCache {
        val imageAspect = bitmap.width.toFloat() / bitmap.height.toFloat()
        val drawHeight = size.height * PlaneHeightFraction
        val drawWidth = drawHeight * imageAspect
        val dstOffset = IntOffset(
            (size.width - drawWidth).toInt(),
            ((size.height - drawHeight) / 2f).toInt()
        )
        val dstSize = IntSize(drawWidth.toInt(), drawHeight.toInt())
        val layerPaint = Paint().apply {
            alpha = 0.5f
            blendMode = BlendMode.Screen
        }
        onDrawBehind {
            drawRect(color = backgroundColor)
            val canvas = drawContext.canvas
            canvas.saveLayer(Rect(Offset.Zero, size), layerPaint)
            drawImage(image = bitmap, dstOffset = dstOffset, dstSize = dstSize)
            drawRect(brush = PlaneMaskBrush, blendMode = BlendMode.DstIn)
            canvas.restore()
        }
    }
}

// ── Generic flip wrapper ────────────────────────────────────────────────────

/**
 * 3D flip container — tap toggles between [front] and [back] with a
 * ~380ms rotationY animation eased in/out (Material "standard" easing), so
 * the flip reads as a physical card turning rather than an instant content
 * swap. Flip state is plain `remember` (not `rememberSaveable`) on purpose:
 * leaving the composition (navigation, tab switch, process death) must
 * always reset back to the front, never persist.
 */
@Composable
fun FlipCard(
    modifier: Modifier = Modifier,
    front: @Composable () -> Unit,
    back: @Composable () -> Unit
) {
    var flipped by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "cardFlip"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { flipped = !flipped }
            )
    ) {
        if (rotation <= 90f) {
            front()
        } else {
            Box(modifier = Modifier.graphicsLayer { rotationY = 180f }) {
                back()
            }
        }
    }
}

// ── Próximo Voo — shared between HomeScreen and FlightsScreen ──────────────

/**
 * AJUSTE 1: derives the 3 dark gradient stops from the user's Accent Color
 * (MaterialTheme.colorScheme.primary — same reactive source the rest of the
 * app already reads, driven by RootViewModel/UserPreferences.accentColor)
 * instead of the old fixed "Azul Petróleo" palette. Keeps the accent's own
 * hue/saturation, only varying lightness — the same deep, moody card look
 * the fixed TripGradient1/2/3 had, just re-tinted to whatever color the user
 * picked.
 */
private fun accentTripGradientStops(accent: Color): List<Color> {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(accent.toArgb(), hsl)
    fun atLightness(l: Float) = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1], l)))
    return listOf(atLightness(0.12f), atLightness(0.19f), atLightness(0.14f))
}

@Composable
fun NextFlightCard(info: NextFlightInfo?, linkedTravel: TravelEntity?, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val gradientStops = remember(accent) { accentTripGradientStops(accent) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(ShapeL)
            .background(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0f to gradientStops[0],
                        0.55f to gradientStops[1],
                        1f to gradientStops[2]
                    )
                )
            )
    ) {
        // Glow: absolute top-right, offset top:-40 right:-20
        Box(
            modifier = Modifier
                .size(160.dp)
                .align(Alignment.TopEnd)
                .padding(0.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(TripGlow, Color.Transparent),
                        radius = 80.dp.value * 3f
                    ),
                    CircleShape
                )
        )

        if (info == null) {
            TripCardEmpty()
        } else {
            FlipCard(
                front = { TripCardContent(info) },
                back = { FlightCardBack(flight = info.flight, travel = linkedTravel, onGradient = true) }
            )
        }
    }
}

@Composable
private fun TripCardEmpty() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = CardVPad, horizontal = CardHPad),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space8)
    ) {
        Spacer(Modifier.height(Space8))
        Icon(AppIcons.Flight, null, tint = TripFlightIcon, modifier = Modifier.size(Icon26))
        Text(stringResource(R.string.home_no_flights), style = AppTextStyles.tripDetail, color = TripDetailText)
        Spacer(Modifier.height(Space8))
    }
}

@Composable
private fun TripCardContent(info: NextFlightInfo) {
    val flight = info.flight
    val daysUntil = calculateDaysUntil(flight.date)
    val bgColor = MaterialTheme.colorScheme.background

    Column(modifier = Modifier.fillMaxWidth()) {
        // Top section with horizontal padding
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = CardVPad, start = CardHPad, end = CardHPad)
        ) {
            Spacer(Modifier.height(4.dp))

            // Route row — IATA codes alone define line length; cities rendered in a separate
            // row below so long names (e.g. "São Paulo (Congonhas)") never shift the plane icon
            val originCity = iataCity(flight.originIata)
            val destCity = iataCity(flight.destinationIata)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(flight.originIata, style = AppTextStyles.tripCode, color = White)
                Row(
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(modifier = Modifier.weight(1f).height(1.dp)) {
                        drawLine(TripRouteLine, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
                    }
                    Icon(
                        AppIcons.Flight, null,
                        tint = TripFlightIcon,
                        modifier = Modifier.size(Icon16).padding(horizontal = 2.dp)
                    )
                    Canvas(modifier = Modifier.weight(1f).height(1.dp)) {
                        drawLine(TripRouteLine, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
                    }
                }
                Text(flight.destinationIata, style = AppTextStyles.tripCode, color = White)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = originCity,
                    style = AppTextStyles.tripDetail,
                    color = White60.copy(alpha = 0.45f)
                )
                Text(
                    text = destCity,
                    style = AppTextStyles.tripDetail,
                    color = White60.copy(alpha = 0.45f),
                    textAlign = TextAlign.End
                )
            }

            Spacer(Modifier.height(12.dp))
        }

        // Dashed divider — full width, with notches at edges
        Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
            drawBoardingDivider(bgColor, this)
        }

        // Details row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = CardHPad, end = CardHPad, top = 12.dp, bottom = Space8),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TripDetail(icon = AppIcons.Flight, text = flight.flightNumber)
            if (!flight.locator.isNullOrBlank()) {
                val clipboard = LocalClipboardManager.current
                val ctx = LocalContext.current
                val copiedMessage = stringResource(R.string.flights_locator_copied)
                TripDetail(
                    icon = AppIcons.ConfirmationNumber,
                    text = flight.locator!!,
                    onClick = {
                        clipboard.setText(AnnotatedString(flight.locator))
                        // AJUSTE (confirmação de cópia duplicada): a partir do Android 13
                        // (API 33) o próprio sistema já mostra sua confirmação visual ao
                        // gravar na área de transferência — sem API pública para suprimi-la,
                        // então este Toast próprio só aparece em versões anteriores, evitando
                        // as duas confirmações empilhadas.
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            Toast.makeText(ctx, copiedMessage, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
            val dateTimeFormat = LocalDateTimeFormat.current
            TripDetail(icon = AppIcons.CalendarToday, text = dateTimeFormat.shortDate(flight.date))
            TripDetail(icon = AppIcons.Schedule, text = dateTimeFormat.time(flight.departureTimeLocal))
            TripDetail(icon = AppIcons.Language, text = if (flight.isInternational) stringResource(R.string.label_international) else stringResource(R.string.label_domestic))
        }

        // Badges row: check-in (only while open) on the left, days-until on the right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = CardHPad, end = CardHPad, bottom = CardVPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CheckinBadge(info)
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(ShapeM)
                    .background(TripBadgeBg)
                    .padding(horizontal = Space8, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(AppIcons.Schedule, null, tint = TripBadgeText, modifier = Modifier.size(Icon11))
                Text(
                    text = when {
                        daysUntil <= 0L -> stringResource(R.string.label_today)
                        daysUntil == 1L -> stringResource(R.string.label_tomorrow)
                        else -> stringResource(R.string.label_days_until, daysUntil)
                    },
                    style = AppTextStyles.tripBadge,
                    color = TripBadgeText
                )
            }
        }
    }
}

/**
 * Check-in tag, same chip shape/padding as the "N dias" badge — only emitted
 * (no reserved space) while check-in is open, per the same rule already used
 * in "Meus Voos Ativos" (isCheckinOpen — per-airline domestic/international
 * hours). Disappears again once that window closes.
 */
@Composable
private fun CheckinBadge(info: NextFlightInfo) {
    val airline = info.airline ?: return
    // AJUSTE (Rodada 12, auditoria S07): só link https:// (catálogo sempre pelo catálogo).
    val checkinUrl = CheckinLink.resolve(airline) ?: return

    // Re-evaluated every 30s so the badge appears/disappears on its own as the
    // check-in window opens and closes, without requiring any user interaction.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(info.flight.id) {
        while (true) {
            now = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val open = remember(info.flight.id, now) { isCheckinOpen(info.flight, airline) }
    if (!open) return

    val ctx = LocalContext.current
    Row(
        modifier = Modifier
            .clip(ShapeM)
            .background(TripBadgeBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { CheckinLink.open(ctx, checkinUrl) }
            .padding(horizontal = Space8, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(AppIcons.CheckCircle, null, tint = TripBadgeText, modifier = Modifier.size(Icon11))
        Text(stringResource(R.string.flights_checkin_label), style = AppTextStyles.tripBadge, color = TripBadgeText)
    }
}

private fun drawBoardingDivider(bgColor: Color, scope: DrawScope) {
    with(scope) {
        val midY = size.height / 2f
        val notchW = 9.dp.toPx()
        val notchH = size.height

        // Dashed line
        drawLine(
            color = TripDivider,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
        )
        // Left notch: right-facing semicircle (covers left edge)
        drawArc(
            color = bgColor,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(-notchW, 0f),
            size = Size(notchW * 2, notchH)
        )
        // Right notch: left-facing semicircle (covers right edge)
        drawArc(
            color = bgColor,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(size.width - notchW, 0f),
            size = Size(notchW * 2, notchH)
        )
    }
}

@Composable
private fun TripDetail(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = if (onClick != null) {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
        } else {
            Modifier
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = TripDetailIcon, modifier = Modifier.size(Icon11))
        Text(text, style = AppTextStyles.tripDetail, color = TripDetailText)
    }
}

// ── Verso — shared by NextFlightCard (Home + primeiro card de Voos Ativos)
//    and the "demais cards" of Voos Ativos ─────────────────────────────────

/**
 * Back face of a flight card — AJUSTE (Rodada 10), 5 linhas:
 * 1. viagem vinculada "Nome · Cidade, Estado, País" (ou "Sem viagem vinculada");
 * 2. cidade de origem → cidade de destino;
 * 3. partida à esquerda e chegada à direita (Rodada 11), com "+1" na chegada
 *    quando chega no dia seguinte;
 * 4. início da viagem à esquerda e fim à direita (Rodada 11); sem viagem, a data do voo;
 * 5. assento e portão.
 * Todos os valores já existem no app (voo + viagem vinculada), nada novo é gravado.
 * Linhas 1 e 2 cortam com reticências para nunca quebrar em duas.
 *
 * The row structure below is **fixed** — every row is always composed,
 * regardless of which optional data is present — so the back's height never
 * varies from flight to flight, and never differs from the front's height
 * (which is itself independent of optional data — a badge/chip that's
 * missing just leaves a Row narrower, never shorter). A field with no value
 * renders its icon with blank text instead of being omitted, so the card
 * never grows or shrinks depending on what happens to be filled in.
 *
 * [onGradient] only switches the color palette (white-on-gradient for the
 * "Próximo Voo" card vs. onSurface over the `surface1` background used by
 * "Voos Ativos") and the padding/spacing tuned to match that card's own
 * front — it no longer changes the row structure itself.
 */
@Composable
fun FlightCardBack(flight: FlightEntity, travel: TravelEntity?, onGradient: Boolean) {
    val titleColor = if (onGradient) White88 else MaterialTheme.colorScheme.onSurface
    val subColor = if (onGradient) White60 else MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = if (onGradient) White60.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space16, vertical = if (onGradient) Space16 else Space12),
        verticalArrangement = Arrangement.spacedBy(if (onGradient) Space8 else Space4)
    ) {
        if (travel != null) {
            BackRow(icon = AppIcons.Flight, text = travelSummary(travel), color = titleColor)
        } else {
            BackRow(icon = AppIcons.Flight, text = stringResource(R.string.flight_card_no_trip), color = subColor.copy(alpha = 0.7f))
        }
        val context = LocalContext.current
        val route = remember(flight.originIata, flight.destinationIata) {
            val origin = cityNameForIata(context, flight.originIata, keepAirportDetail = true) ?: flight.originIata
            val destination = cityNameForIata(context, flight.destinationIata, keepAirportDetail = true) ?: flight.destinationIata
            "$origin → $destination"
        }
        BackRow(icon = AppIcons.LocationOn, text = route, color = subColor)
        HorizontalDivider(thickness = BorderThin, color = dividerColor)

        // AJUSTE (Rodada 11): partida à esquerda e chegada à direita, como até a
        // 4.0.2; sem horário de chegada o lado direito fica vazio (a altura não muda).
        val dateTimeFormat = LocalDateTimeFormat.current
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BackRow(icon = AppIcons.FlightTakeoff, text = dateTimeFormat.time(flight.departureTimeLocal), color = titleColor)
            flight.arrivalTimeLocal?.takeIf { it.isNotBlank() }?.let { arrival ->
                val nextDay = if (arrivesNextDay(flight.departureTimeLocal, arrival)) " +1" else ""
                BackRow(icon = AppIcons.FlightLand, text = "${dateTimeFormat.time(arrival)}$nextDay", color = titleColor)
            }
        }

        HorizontalDivider(thickness = BorderThin, color = dividerColor)
        // AJUSTE (Rodada 11): início da viagem à esquerda e fim à direita, cada um
        // com o ícone de calendário; sem viagem, só a data do voo à esquerda.
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BackRow(icon = AppIcons.CalendarToday, text = dateTimeFormat.date(travel?.startDate ?: flight.date), color = subColor)
            travel?.let {
                BackRow(icon = AppIcons.CalendarToday, text = dateTimeFormat.date(it.endDate), color = subColor)
            }
        }
        // AJUSTE (Rodada 08): assento à esquerda e portão à direita, na mesma
        // linha. Sem portão gravado (vazio ou "N/A" antigo) o lado direito
        // fica vazio — a linha existe sempre, então a altura não muda.
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BackRow(icon = AppIcons.Seat, text = flight.seat.orEmpty(), color = subColor)
            normalizeGate(flight.gate)?.let { gate ->
                BackRow(icon = AppIcons.Gate, text = stringResource(R.string.flight_card_gate, gate), color = subColor)
            }
        }
    }
}

@Composable
private fun BackRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space8)
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(Icon16))
        Text(text, style = AppTextStyles.settingsLabel, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** "Férias · São Paulo, SP, Brasil"; sem nome só o local, sem local só o nome. */
private fun travelSummary(travel: TravelEntity): String {
    val name = travel.name?.trim().orEmpty()
    val location = formatCityStateCountry(travel.destinationCity, travel.destinationState, travel.stateCountry)
    return listOf(name, location).filter { it.isNotBlank() }.joinToString(" · ")
}

/**
 * O voo só guarda a data de partida: chegada com hora menor que a da partida
 * é tratada como "dia seguinte". Horário inválido nunca marca "+1".
 */
internal fun arrivesNextDay(departureHhmm: String, arrivalHhmm: String): Boolean {
    val departure = runCatching { LocalTime.parse(departureHhmm.trim()) }.getOrNull() ?: return false
    val arrival = runCatching { LocalTime.parse(arrivalHhmm.trim()) }.getOrNull() ?: return false
    return arrival.isBefore(departure)
}

// ── Helpers ──────────────────────────────────────────────────────────────────

private fun calculateDaysUntil(dateStr: String): Long = runCatching {
    ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(dateStr))
}.getOrDefault(-1L)

/** Falls back to the IATA code itself when the airport isn't in [IATA_CITY_MAP] — the city label must never be left blank. */
private fun iataCity(iata: String): String = IATA_CITY_MAP[iata] ?: iata

