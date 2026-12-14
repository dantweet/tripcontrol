@file:OptIn(ExperimentalLayoutApi::class)

package com.dantweet.loungeflightcontrol.ui.retrospective

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.domain.retrospective.Country
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroScreen
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveYear
import kotlinx.coroutines.delay
import java.time.Month
import java.time.format.TextStyle as JTextStyle
import java.util.Locale

// ── Localização ──────────────────────────────────────────────────────────────

@Composable
fun currentLocale(): Locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()

fun Month.fullName(locale: Locale): String =
    getDisplayName(JTextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) }

fun Month.shortUpper(locale: Locale): String =
    getDisplayName(JTextStyle.SHORT_STANDALONE, locale).replace(".", "").uppercase(locale).take(3)

fun monthInitials(locale: Locale): List<String> =
    Month.entries.map { it.getDisplayName(JTextStyle.NARROW_STANDALONE, locale).uppercase(locale) }

fun countryName(code: String, locale: Locale): String = Locale("", code).getDisplayCountry(locale).ifBlank { code }

@Composable
fun screenTitle(s: RetroScreen): String = stringResource(
    when (s) {
        RetroScreen.Opening -> R.string.retro_title_opening
        RetroScreen.Trips -> R.string.retro_title_trips
        RetroScreen.World -> R.string.retro_title_world
        RetroScreen.Sky -> R.string.retro_title_sky
        RetroScreen.Lounges -> R.string.retro_title_lounges
        RetroScreen.TripOfTheYear -> R.string.retro_title_trip_of_year
        RetroScreen.Company -> R.string.retro_title_company
        RetroScreen.Final -> R.string.retro_title_final
    }
)

// ── Dispatcher ───────────────────────────────────────────────────────────────

/**
 * Conteúdo de uma tela (abaixo da rota). Ocupa a área de conteúdo inteira.
 * `animate = false` para prévias, pôster e movimento reduzido.
 */
@Composable
fun RetroScreenContent(
    screen: RetroScreen,
    data: RetrospectiveYear,
    colors: RetroColors,
    animate: Boolean,
    onStart: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit
) {
    when (screen) {
        RetroScreen.Opening -> OpeningScreen(data, colors, animate, onStart)
        RetroScreen.Trips -> TripsScreen(data, colors, animate)
        RetroScreen.World -> WorldScreen(data, colors, animate)
        RetroScreen.Sky -> SkyScreen(data, colors, animate)
        RetroScreen.Lounges -> LoungesScreen(data, colors, animate)
        RetroScreen.TripOfTheYear -> TripOfTheYearScreen(data, colors, animate)
        RetroScreen.Company -> CompanyScreen(data, colors, animate)
        RetroScreen.Final -> FinalScreen(data, colors, animate, onShare, onClose)
    }
}

/** Telas sem botão: bloco centralizado verticalmente, com 64dp de respiro embaixo. */
@Composable
private fun CenteredStack(content: @Composable () -> Unit) {
    // Centralizado como no design; se o conteúdo passar da altura (ex.: muitos empates
    // em tela pequena), rola na vertical em vez de cortar.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val minHeight = maxHeight
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = minHeight).padding(bottom = 64.dp),
            verticalArrangement = Arrangement.spacedBy(RetroDimens.BlockGap, Alignment.CenterVertically)
        ) { content() }
    }
}

// ── 0. Abertura ──────────────────────────────────────────────────────────────

@Composable
fun OpeningScreen(d: RetrospectiveYear, c: RetroColors, animate: Boolean, onStart: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        // pista em perspectiva, esmaecendo para o alto
        Image(
            painterResource(R.drawable.retro_runway), contentDescription = null,
            colorFilter = ColorFilter.tint(c.ink),
            contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(300.dp)
                .offset(y = RetroDimens.ContentBottom)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.55f to Color.Black), blendMode = BlendMode.DstIn)
                }
        )
        Column(Modifier.padding(top = 36.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.retro_opening_greeting, d.userFirstName), style = RetroType.Body, color = c.text2, modifier = Modifier.retroEnter(0, animate))
            Text(d.year.toString(), style = RetroType.Year, color = c.ink, modifier = Modifier.offset(x = (-4).dp).retroEnter(1, animate))
            Headline(
                stringResource(if (d.isLight) R.string.retro_opening_headline_light else R.string.retro_opening_headline, d.year),
                c, Modifier.retroEnter(2, animate)
            )
        }
        PrimaryButton(stringResource(R.string.retro_start), c, onStart, modifier = Modifier.align(Alignment.BottomCenter).retroEnter(3, animate))
    }
}

// ── 1. Viagens ───────────────────────────────────────────────────────────────

@Composable
fun TripsScreen(d: RetrospectiveYear, c: RetroColors, animate: Boolean) {
    val t = d.trips
    val locale = currentLocale()
    val headline = when {
        t.total == 1 -> stringResource(R.string.retro_trips_one)
        t.total <= 5 -> stringResource(R.string.retro_trips_few, t.total)
        else -> stringResource(R.string.retro_trips_many, t.total)
    }
    CenteredStack {
        Overline(stringResource(R.string.retro_trips_overline), c, Modifier.retroEnter(0, animate))
        Headline(headline, c, Modifier.retroEnter(1, animate))
        HeroNumber(t.total, pluralStringResource(R.plurals.retro_trips_done, t.total), c, animate, Modifier.retroEnter(2, animate))
        if (t.nightsAway > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.retroEnter(3, animate)) {
                IconDisc(Icons.Rounded.DarkMode, c)
                Text(pluralStringResource(R.plurals.retro_nights_away, t.nightsAway, t.nightsAway), style = RetroType.Body, color = c.text)
            }
        }
        Box(Modifier.retroEnter(4, animate)) { MonthStrip(t.topMonths.map { it.value - 1 }.toSet(), monthInitials(locale), c) }
        val months = joinNames(t.topMonths.map { it.fullName(locale) }, stringResource(R.string.retro_list_and))
        Text(
            if (t.topMonths.size == 1) stringResource(R.string.retro_top_month, months) else stringResource(R.string.retro_top_months, months),
            style = RetroType.Caption, color = c.text2, modifier = Modifier.retroEnter(5, animate)
        )
    }
}

// ── 2. O mundo ───────────────────────────────────────────────────────────────

@Composable
fun WorldScreen(d: RetrospectiveYear, c: RetroColors, animate: Boolean) {
    val w = d.world ?: return
    val locale = currentLocale()
    Box(Modifier.fillMaxSize()) {
        Image(
            painterResource(R.drawable.retro_globe), null, colorFilter = ColorFilter.tint(c.ink),
            modifier = Modifier.align(Alignment.TopEnd).offset(x = 70.dp, y = (-20).dp).size(220.dp)
        )
        CenteredStack {
            Overline(stringResource(R.string.retro_world_overline), c, Modifier.retroEnter(0, animate))
            Headline(stringResource(if (w.leftHomeCountry) R.string.retro_world_abroad else R.string.retro_world_home), c, Modifier.retroEnter(1, animate))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.retroEnter(2, animate)) {
                w.countries.take(5).forEach { FlagDisc(it.flagEmoji, c) }
            }
            Box(Modifier.retroEnter(3, animate)) {
                StatPair(
                    c, animate,
                    w.countries.size to pluralStringResource(R.plurals.retro_countries, w.countries.size),
                    w.cities to pluralStringResource(R.plurals.retro_cities, w.cities)
                )
            }
            w.firstTimeCountry?.let {
                Box(Modifier.retroEnter(4, animate)) {
                    VisaChip(stringResource(R.string.retro_first_time), "${it.flagEmoji} ${countryName(it.code, locale)}", d.year, c)
                }
            }
        }
    }
}

// ── 3. O céu ─────────────────────────────────────────────────────────────────

@Composable
fun SkyScreen(d: RetrospectiveYear, c: RetroColors, animate: Boolean) {
    val s = d.sky ?: return
    Box(Modifier.fillMaxSize()) {
        val cloud = painterResource(R.drawable.retro_cloud)
        val tint = ColorFilter.tint(c.cloud)
        Image(cloud, null, colorFilter = tint, modifier = Modifier.align(Alignment.TopEnd).offset(x = 30.dp, y = (-10).dp).width(150.dp).height(60.dp))
        Image(cloud, null, colorFilter = tint, modifier = Modifier.align(Alignment.BottomStart).offset(x = (-34).dp, y = (-150).dp).width(100.dp).height(40.dp))
        Image(cloud, null, colorFilter = tint, modifier = Modifier.align(Alignment.BottomEnd).offset(x = 50.dp, y = (-40).dp).width(180.dp).height(72.dp))
        CenteredStack {
            Overline(stringResource(R.string.retro_sky_overline), c, Modifier.retroEnter(0, animate))
            Headline(if (s.flights >= 12) stringResource(R.string.retro_sky_many, s.flights) else stringResource(R.string.retro_sky_few), c, Modifier.retroEnter(1, animate))
            HeroNumber(s.flights, pluralStringResource(R.plurals.retro_flights, s.flights), c, animate, Modifier.retroEnter(2, animate))
            val and = stringResource(R.string.retro_list_and)
            val airports = s.favoriteAirports
            if (airports.isNotEmpty()) {
                val times = airports.first().times
                val iatas = joinNames(airports.map { it.iata }, and)
                val cities = joinNames(airports.map { it.city ?: it.iata }, and)
                RetroCard(c, Modifier.retroEnter(3, animate)) {
                    IconDisc(Icons.Rounded.Flight, c)
                    Column {
                        Text(
                            if (airports.size == 1) stringResource(R.string.retro_sky_airport, iatas) else stringResource(R.string.retro_sky_airports, iatas),
                            style = RetroType.CardTitle, color = c.text
                        )
                        Text(
                            pluralStringResource(if (airports.size == 1) R.plurals.retro_sky_airport_times else R.plurals.retro_sky_airports_times, times, times, cities),
                            style = RetroType.Caption, color = c.text2
                        )
                    }
                }
            }
            val airlines = s.favoriteAirlines
            if (airlines.isNotEmpty()) {
                val names = joinNames(airlines.map { it.name }, and)
                RetroCard(c, Modifier.retroEnter(4, animate)) {
                    IconDisc(Icons.Rounded.Luggage, c)
                    Column {
                        Text(
                            if (airlines.size == 1) stringResource(R.string.retro_sky_airline, names) else stringResource(R.string.retro_sky_airlines, names),
                            style = RetroType.CardTitle, color = c.text
                        )
                        Text(
                            stringResource(if (airlines.size == 1) R.string.retro_sky_airline_count else R.string.retro_sky_airlines_count, airlines.first().flights, s.flights),
                            style = RetroType.Caption, color = c.text2
                        )
                    }
                }
            }
            s.topRoutes.forEach { r ->
                RetroCard(c, Modifier.retroEnter(5, animate)) {
                    MiniRoute(r.originIata, r.destinationIata, c, Modifier.weight(1f))
                    RetroChip("${r.times}×", c)
                }
            }
        }
    }
}

// ── 4. Salas VIP ─────────────────────────────────────────────────────────────

@Composable
fun LoungesScreen(d: RetrospectiveYear, c: RetroColors, animate: Boolean) {
    val l = d.lounges ?: return
    CenteredStack {
        Overline(stringResource(R.string.retro_lounges_overline), c, Modifier.retroEnter(0, animate))
        Headline(stringResource(if (l.visits >= 3) R.string.retro_lounges_many else R.string.retro_lounges_few), c, Modifier.retroEnter(1, animate))
        HeroNumber(l.visits, pluralStringResource(R.plurals.retro_visits, l.visits), c, animate, Modifier.retroEnter(2, animate))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.retroEnter(3, animate)) {
            repeat(minOf(l.visits, 12)) { Box(Modifier.size(14.dp).background(c.fill, CircleShape)) }
        }
        RetroCard(c, Modifier.retroEnter(4, animate)) {
            IconDisc(Icons.Rounded.Weekend, c)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Overline(stringResource(if (l.favorites.size == 1) R.string.retro_lounge_favorite else R.string.retro_lounge_favorites), c)
                // Empate: todas as salas com o maior número de visitas.
                l.favorites.forEach { f ->
                    Text(f.name, style = RetroType.CardTitle, color = c.text)
                    Text(pluralStringResource(R.plurals.retro_lounge_visits, f.visits, f.visits, f.airportIata), style = RetroType.Caption, color = c.text2)
                }
            }
        }
        if (l.topPrograms.isNotEmpty()) {
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.retroEnter(5, animate)
            ) {
                Text(stringResource(if (l.topPrograms.size == 1) R.string.retro_lounge_program else R.string.retro_lounge_programs), style = RetroType.Caption, color = c.text2)
                l.topPrograms.forEach { RetroChip(it, c) }
            }
        }
    }
}

// ── 5. A viagem do ano ───────────────────────────────────────────────────────

@Composable
fun TripOfTheYearScreen(d: RetrospectiveYear, c: RetroColors, animate: Boolean) {
    val trips = d.tripsOfTheYear
    if (trips.isEmpty()) return
    val locale = currentLocale()
    // carimbo: escala 1,5 → 1 e −24° → −10°, com leve overshoot
    val p = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) { delay(RetroMotion.STAMP_DELAY_MS.toLong()); p.animateTo(1f, tween(RetroMotion.STAMP_MS, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 1.4f, 0.4f, 1f))) }
    }
    val single = trips.size == 1
    CenteredStack {
        Overline(stringResource(if (single) R.string.retro_toy_overline else R.string.retro_toy_overline_many), c, Modifier.retroEnter(0, animate))
        Headline(stringResource(if (single) R.string.retro_toy_headline else R.string.retro_toy_headline_many), c, Modifier.retroEnter(1, animate))
        // Empate no número de dias: um carimbo por viagem (menores, lado a lado).
        val stampSize = when (trips.size) { 1 -> 200.dp; 2 -> 140.dp; else -> 96.dp }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            trips.forEach { t ->
                PassportStamp(
                    t.destination.city, countryName(t.destination.countryCode, locale), t.days, t.month.shortUpper(locale), d.year, c.ink,
                    size = stampSize,
                    rotationDeg = 0f,
                    modifier = Modifier.graphicsLayer {
                        alpha = p.value.coerceIn(0f, 1f)
                        val s = 1.5f - 0.5f * p.value; scaleX = s; scaleY = s
                        rotationZ = -24f + 14f * p.value
                    }
                )
            }
        }
        trips.forEachIndexed { index, t ->
            val country = countryName(t.destination.countryCode, locale)
            val flag = Country(t.destination.countryCode).flagEmoji
            Column(Modifier.retroEnter(3 + index, animate)) {
                Text(stringResource(R.string.retro_toy_place, t.destination.city, country) + " " + flag, style = RetroType.Title, color = c.text)
                val with = if (t.companionNames.isEmpty()) "" else stringResource(R.string.retro_toy_with, t.companionNames.joinToString(", "))
                Text(
                    pluralStringResource(R.plurals.retro_toy_days, t.days, t.days, t.month.fullName(locale).lowercase(locale)) + with,
                    style = RetroType.Body, color = c.text2
                )
            }
        }
    }
}

// ── 6. Companhia ─────────────────────────────────────────────────────────────

@Composable
fun CompanyScreen(d: RetrospectiveYear, c: RetroColors, animate: Boolean) {
    val k = d.company ?: return
    val names = k.topCompanionNames
    val initials = names.map { it.take(1).uppercase() }
    CenteredStack {
        Overline(stringResource(R.string.retro_company_overline), c, Modifier.retroEnter(0, animate))
        Headline(stringResource(R.string.retro_company_headline), c, Modifier.retroEnter(1, animate))
        // Empate: um disco por companheiro (até 4, depois "+n"), sobrepostos.
        val shown = if (initials.size > MAX_COMPANION_DISCS) initials.take(MAX_COMPANION_DISCS - 1) + "+${initials.size - MAX_COMPANION_DISCS + 1}" else initials
        val disc = if (shown.size == 1) 96.dp else 72.dp
        Box(Modifier.retroEnter(2, animate)) {
            shown.forEachIndexed { index, label ->
                Box(
                    Modifier.padding(start = disc * 0.75f * index).size(disc).background(c.ground, CircleShape).background(c.tint, CircleShape).border(2.dp, c.ink, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text(label, style = RetroType.Stat.copy(fontSize = if (shown.size == 1) 44.sp else 30.sp), color = c.ink) }
            }
        }
        val joined = joinNames(names, stringResource(R.string.retro_list_and))
        val sentence = if (names.size == 1) {
            pluralStringResource(R.plurals.retro_company_trips, k.tripsTogether, k.tripsTogether, joined)
        } else {
            pluralStringResource(R.plurals.retro_company_trips_tied, k.tripsTogether, k.tripsTogether, joined)
        }
        Text(
            buildAnnotatedString {
                val n = k.tripsTogether.toString()
                // O número vem depois dos nomes (nome com dígito não é destacado por engano).
                val afterNames = sentence.indexOf(joined).let { if (it < 0) 0 else it + joined.length }
                val i = sentence.indexOf(n, afterNames).takeIf { it >= 0 } ?: sentence.indexOf(n)
                if (i < 0) append(sentence) else {
                    append(sentence.substring(0, i))
                    withStyle(SpanStyle(color = c.ink, fontWeight = FontWeight.W800)) { append(n) }
                    append(sentence.substring(i + n.length))
                }
            },
            style = RetroType.Title, color = c.text, modifier = Modifier.retroEnter(3, animate)
        )
        Box(Modifier.retroEnter(4, animate)) {
            StatPair(
                c, animate,
                k.daysTogether to pluralStringResource(R.plurals.retro_company_days, k.daysTogether),
                k.totalPeople to pluralStringResource(R.plurals.retro_company_people, k.totalPeople)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.retroEnter(5, animate)) {
            repeat(minOf(k.totalPeople, 8)) { i ->
                val top = i < initials.size
                Box(
                    Modifier.size(28.dp)
                        .background(if (top) c.fill else c.surface, CircleShape)
                        .border(1.dp, if (top) Color.Transparent else c.hairlineStrong, CircleShape),
                    contentAlignment = Alignment.Center
                ) { if (top) Text(initials[i], style = RetroType.Caption.copy(fontWeight = FontWeight.W700, fontSize = 12.sp), color = c.onFill) }
            }
        }
    }
}

private const val MAX_COMPANION_DISCS = 4

/** "Ana", "Ana e Bia", "Ana, Bia e Caio" (conectivo do idioma). */
internal fun joinNames(names: List<String>, and: String): String = when (names.size) {
    0 -> ""
    1 -> names.first()
    else -> names.dropLast(1).joinToString(", ") + " $and " + names.last()
}

// ── 7. Final ─────────────────────────────────────────────────────────────────

/** Células do cartão consolidado; números zerados somem. Usado também pelo pôster. */
@Composable
fun summaryCells(d: RetrospectiveYear): List<Pair<Int, String>> = buildList {
    add(d.trips.total to pluralStringResource(R.plurals.retro_cell_trips, d.trips.total))
    add(d.trips.nightsAway to pluralStringResource(R.plurals.retro_cell_nights, d.trips.nightsAway))
    d.world?.let {
        add(it.countries.size to pluralStringResource(R.plurals.retro_countries, it.countries.size))
        add(it.cities to pluralStringResource(R.plurals.retro_cities, it.cities))
    }
    d.sky?.let { add(it.flights to pluralStringResource(R.plurals.retro_flights, it.flights)) }
    d.lounges?.let { add(it.visits to pluralStringResource(R.plurals.retro_cell_lounges, it.visits)) }
}.filter { it.first > 0 }

@Composable
fun CellGrid(cells: List<Pair<Int, String>>, columns: Int, c: RetroColors, animate: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        cells.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (n, label) ->
                    Column(Modifier.weight(1f)) {
                        CountUpText(n, RetroType.StatSm, c.text, animate = animate)
                        Text(label, style = RetroType.Caption.copy(fontSize = 12.sp), color = c.text2)
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun FinalScreen(d: RetrospectiveYear, c: RetroColors, animate: Boolean, onShare: () -> Unit, onClose: () -> Unit) {
    val locale = currentLocale()
    val toys = d.tripsOfTheYear
    val toyBlock: (@Composable ColumnScope.() -> Unit)? = if (toys.isEmpty()) null else {
        {
            Overline(stringResource(if (toys.size == 1) R.string.retro_toy_overline else R.string.retro_toy_overline_many), c)
            toys.forEach { toy ->
                Text(
                    "${toy.destination.city} ${Country(toy.destination.countryCode).flagEmoji} · " +
                        pluralStringResource(R.plurals.retro_toy_days, toy.days, toy.days, toy.month.fullName(locale).lowercase(locale)),
                    style = RetroType.CardTitle, color = c.text
                )
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        Column(verticalArrangement = Arrangement.spacedBy(RetroDimens.BlockGap)) {
            Headline(stringResource(R.string.retro_final_headline, d.year), c, Modifier.retroEnter(0, animate))
            PassCard(
                c, Modifier.retroEnter(1, animate),
                top = {
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Overline(stringResource(R.string.retro_final_your_year, d.year), c, Modifier.weight(1f))
                        MiniRoute(stringResource(R.string.retro_route_start), stringResource(R.string.retro_route_end), c, Modifier.width(132.dp), planeSize = 12.dp)
                    }
                    CellGrid(summaryCells(d), 3, c, animate)
                },
                bottom = toyBlock
            )
        }
        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(stringResource(R.string.retro_share), c, onShare, icon = AppIcons.Share, modifier = Modifier.retroEnter(2, animate))
            GhostButton(stringResource(R.string.retro_close), c, onClose, Modifier.retroEnter(3, animate))
            CenteredCaption(stringResource(R.string.retro_farewell, d.nextYear), c, Modifier.retroEnter(4, animate))
        }
    }
}
