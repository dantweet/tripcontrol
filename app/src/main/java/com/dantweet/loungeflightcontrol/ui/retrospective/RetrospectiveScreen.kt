package com.dantweet.loungeflightcontrol.ui.retrospective

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.model.AccentOption
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroScreen
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveYear
import kotlinx.coroutines.launch

/**
 * Retrospectiva do Ano em tela cheia, estilo stories.
 *
 * Navegação: toque na metade direita avança, na esquerda volta; deslizar para os lados; segurar pausa
 * o avanço automático; X e "voltar" do sistema fecham. A Abertura e a Final não avançam sozinhas.
 *
 * @param data resultado de RetrospectiveCalculator.calculate(…, year) — o ano vem daqui, nunca fixo
 * @param autoAdvance avanço automático opcional (6s por tela)
 */
@Composable
fun RetrospectiveScreen(
    data: RetrospectiveYear,
    accent: AccentOption,
    darkTheme: Boolean,
    onClose: () -> Unit,
    autoAdvance: Boolean = false
) {
    val colors = remember(accent, darkTheme) { retroColors(accent, darkTheme) }
    val screens = remember(data) { data.screens }
    var index by rememberSaveable(data.year) { mutableStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    var autoFraction by remember { mutableFloatStateOf(0f) }
    var sharing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduceMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val screen = screens[index]

    fun go(to: Int) {
        val target = to.coerceIn(0, screens.lastIndex)
        if (target != index) { index = target; autoFraction = 0f }
    }

    BackHandler(onBack = onClose)

    // avanço automático: pinta a pré-rota e avança ao completar 6s
    LaunchedEffect(index, autoAdvance, paused) {
        val eligible = autoAdvance && !paused && screen != RetroScreen.Opening && index < screens.lastIndex
        if (!eligible) { if (!autoAdvance) autoFraction = 0f; return@LaunchedEffect }
        val start = withFrameMillis { it } - (autoFraction * RetroMotion.AUTO_ADVANCE_MS).toLong()
        while (true) {
            val now = withFrameMillis { it }
            autoFraction = ((now - start).toFloat() / RetroMotion.AUTO_ADVANCE_MS).coerceAtMost(1f)
            if (autoFraction >= 1f) { go(index + 1); break }
        }
    }

    val nextLabel = stringResource(R.string.retro_next)
    val prevLabel = stringResource(R.string.retro_previous)
    val swipePx = with(LocalDensity.current) { RetroMotion.SWIPE_THRESHOLD_DP.dp.toPx() }

    CompositionLocalProvider(LocalRetroColors provides colors) {
        RetroBackground(
            colors,
            Modifier
                .fillMaxSize()
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(nextLabel) { go(index + 1); true },
                        CustomAccessibilityAction(prevLabel) { go(index - 1); true }
                    )
                }
        ) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                // barra superior
                Row(Modifier.fillMaxWidth().height(RetroDimens.TopBarHeight).padding(start = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Overline(stringResource(R.string.retro_topbar, data.year), colors, Modifier.weight(1f))
                    IconButton(onClick = onClose, modifier = Modifier.padding(end = 8.dp).size(RetroDimens.CloseButton)) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.retro_close), tint = colors.text)
                    }
                }
                // rota
                RetroRoute(
                    stops = screens.size, index = index, colors = colors, autoFraction = autoFraction,
                    reduceMotion = reduceMotion, screenName = screenTitle(screen),
                    modifier = Modifier.padding(top = 4.dp, start = RetroDimens.RouteSide, end = RetroDimens.RouteSide)
                )
                Spacer(Modifier.height(12.dp))
                // conteúdo + áreas de toque
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(screens.size) {
                            var dx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { dx = 0f; paused = true },
                                onDragEnd = { paused = false; if (dx <= -swipePx) go(index + 1) else if (dx >= swipePx) go(index - 1) },
                                onDragCancel = { paused = false },
                                onHorizontalDrag = { change, amount -> change.consume(); dx += amount }
                            )
                        }
                        .pointerInput(screens.size) {
                            detectTapGestures(
                                onPress = { paused = true; tryAwaitRelease(); paused = false },
                                onTap = { o -> if (o.x > size.width / 2f) go(index + 1) else go(index - 1) }
                            )
                        }
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .padding(start = RetroDimens.ContentSide, end = RetroDimens.ContentSide, bottom = RetroDimens.ContentBottom)
                ) {
                    key(index) {
                        RetroScreenContent(
                            screen = screen, data = data, colors = colors, animate = !reduceMotion,
                            onStart = { go(index + 1) },
                            onShare = { sharing = true },
                            onClose = onClose
                        )
                    }
                }
            }
            if (sharing) {
                PosterCaptureHost(data, colors) { bitmap ->
                    scope.launch {
                        shareRetrospectiveImage(context, bitmap, data.year)
                        sharing = false
                    }
                }
            }
        }
    }
}
