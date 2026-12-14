package com.dantweet.loungeflightcontrol.ui.retrospective

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.retrospective.Country
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveYear
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/*
 * Imagem de compartilhamento 9:16 (360×640dp desenhados a 3× = 1080×1920px).
 * REGRA: nenhum nome de acompanhante. Só números, destinos e a marca discreta no rodapé.
 */

@Composable
fun SharePoster(data: RetrospectiveYear, colors: RetroColors) {
    val locale = currentLocale()
    val cells = summaryCells(data)
    val hero = cells.first()                     // viagens
    val nights = data.trips.nightsAway
    val rest = cells.drop(2)                     // países, cidades, voos, salas VIP
    RetroBackground(colors, Modifier.size(RetroDimens.PosterWidth, RetroDimens.PosterHeight)) {
        RetroRoute(
            stops = data.screens.size, index = data.screens.lastIndex, colors = colors, reduceMotion = true,
            modifier = Modifier.padding(top = 32.dp, start = 20.dp, end = 20.dp)
        )
        Column(Modifier.padding(top = 104.dp, start = 28.dp, end = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Overline(stringResource(R.string.retro_poster_overline, data.year), colors)
            Column {
                Text(hero.first.toString(), style = RetroType.PosterHero, color = colors.ink)
                Text(hero.second, style = RetroType.Body.copy(fontSize = 16.sp, fontWeight = FontWeight.W600), color = colors.text2, modifier = Modifier.padding(start = 3.dp, top = 6.dp))
            }
            if (nights > 0) Text(
                pluralStringResource(R.plurals.retro_cell_nights, nights).let { "$nights $it" } +
                    " · " + joinNames(data.trips.topMonths.map { it.fullName(locale).lowercase(locale) }, stringResource(R.string.retro_list_and)).let {
                        stringResource(if (data.trips.topMonths.size == 1) R.string.retro_poster_month else R.string.retro_poster_months, it)
                    },
                style = RetroType.Body, color = colors.text2
            )
            if (rest.isNotEmpty()) CellGrid(rest, 2, colors, animate = false)
            data.world?.let { w ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { w.countries.take(6).forEach { FlagDisc(it.flagEmoji, colors, 40.dp) } }
            }
            val toys = data.tripsOfTheYear
            if (toys.size == 1) {
                val t = toys.single()
                val country = countryName(t.destination.countryCode, locale)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PassportStamp(t.destination.city, country, t.days, t.month.shortUpper(locale), data.year, colors.ink, size = 96.dp)
                    Column {
                        Overline(stringResource(R.string.retro_toy_overline), colors)
                        // destino e dias; SEM companionNames
                        Text("${t.destination.city} ${Country(t.destination.countryCode).flagEmoji}", style = RetroType.Title, color = colors.text)
                        Text(pluralStringResource(R.plurals.retro_toy_days, t.days, t.days, t.month.fullName(locale).lowercase(locale)), style = RetroType.Caption, color = colors.text2)
                    }
                }
            } else if (toys.size > 1) {
                // Empate: carimbos menores sobrepostos (até 3) ao lado de todos os destinos — mesma
                // altura do caso de uma viagem, para caber no 9:16; SEM companionNames.
                val shown = toys.take(3)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box {
                        shown.forEachIndexed { index, t ->
                            PassportStamp(
                                t.destination.city, countryName(t.destination.countryCode, locale), t.days, t.month.shortUpper(locale), data.year, colors.ink,
                                size = 72.dp, modifier = Modifier.padding(start = (40 * index).dp)
                            )
                        }
                    }
                    Column {
                        Overline(stringResource(R.string.retro_toy_overline_many), colors)
                        Text(
                            joinNames(toys.map { "${it.destination.city} ${Country(it.destination.countryCode).flagEmoji}" }, stringResource(R.string.retro_list_and)),
                            style = RetroType.Body.copy(fontWeight = FontWeight.W700), color = colors.text
                        )
                        Text(pluralStringResource(R.plurals.retro_toy_days_each, toys.first().days, toys.first().days), style = RetroType.Caption, color = colors.text2)
                    }
                }
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.Flight, null, tint = colors.ink, modifier = Modifier.size(14.dp).rotate(45f))
            val foot = RetroType.Overline.copy(fontSize = 11.sp, letterSpacing = 0.4.sp)
            Text("Trip Control", style = foot, color = colors.text2)
            Text("·", style = foot, color = colors.text2)
            Text(stringResource(R.string.retro_poster_footer, data.year), style = foot, color = colors.text2)
        }
    }
}

/**
 * Compõe o pôster fora da tela, em densidade 3 (1080×1920px exatos), grava num GraphicsLayer
 * sem desenhá-lo na tela, e devolve o bitmap. Requer Compose UI 1.7+.
 */
@Composable
fun PosterCaptureHost(data: RetrospectiveYear, colors: RetroColors, onReady: (ImageBitmap) -> Unit) {
    val layer = rememberGraphicsLayer()
    Box(
        Modifier.layout { measurable, _ ->
            val p = measurable.measure(Constraints.fixed(1080, 1920))
            layout(0, 0) { p.place(0, 0) }      // ocupa 0×0 na tela
        }
    ) {
        CompositionLocalProvider(LocalDensity provides Density(3f, 1f)) {
            Box(Modifier.drawWithContent { layer.record { this@drawWithContent.drawContent() } }) {
                SharePoster(data, colors)
            }
        }
    }
    LaunchedEffect(Unit) {
        withFrameNanos { }; withFrameNanos { }   // garante que o layer foi gravado
        onReady(layer.toImageBitmap())
    }
}

/** Pasta de cache exposta pelo FileProvider (res/xml/file_paths.xml). */
const val SHARE_CACHE_DIR = "retrospective"

/** Apaga as imagens temporárias de compartilhamento (chamado ao abrir a retrospectiva). */
fun clearRetrospectiveShareCache(context: Context) {
    File(context.cacheDir, SHARE_CACHE_DIR).listFiles()?.forEach { it.delete() }
}

/**
 * Grava o pôster em `cache/retrospective/` (PNG 1080×1920), apagando antes as imagens
 * de compartilhamentos anteriores — só essa pasta é exposta pelo FileProvider.
 */
suspend fun writeRetrospectiveShareImage(context: Context, bitmap: ImageBitmap, year: Int): File =
    withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, SHARE_CACHE_DIR).apply {
            mkdirs()
            listFiles()?.forEach { it.delete() }
        }
        File(dir, "trip-control-retrospectiva-$year.png").also { f ->
            FileOutputStream(f).use { bitmap.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

/** Seletor nativo do Android (WhatsApp, Instagram, e-mail…) com a imagem e permissão de leitura. */
fun buildRetrospectiveShareIntent(uri: Uri, chooserTitle: String): Intent {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        // ClipData: o seletor mostra a miniatura e repassa a permissão de leitura.
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(send, chooserTitle)
}

/** Salva em cache e abre o seletor de compartilhamento via FileProvider (`${'$'}{applicationId}.fileprovider`). */
suspend fun shareRetrospectiveImage(context: Context, bitmap: ImageBitmap, year: Int) {
    val file = writeRetrospectiveShareImage(context, bitmap, year)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    context.startActivity(buildRetrospectiveShareIntent(uri, context.getString(R.string.retro_share_chooser)))
}
