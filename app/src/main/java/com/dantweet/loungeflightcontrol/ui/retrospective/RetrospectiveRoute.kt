package com.dantweet.loungeflightcontrol.ui.retrospective

import android.media.MediaPlayer
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R

/**
 * AJUSTE (Retrospectiva do ano): ponto de entrada da rota `retrospective/{year}`
 * (card da Home e notificação de 1º/jan). Liga o ViewModel à tela imersiva do pacote
 * de design, toca o som de abertura e limpa as imagens temporárias de compartilhamento.
 */
@Composable
fun RetrospectiveRoute(onClose: () -> Unit, viewModel: RetrospectiveViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val accent by viewModel.accent.collectAsStateWithLifecycle()
    val themeDark by viewModel.themeDark.collectAsStateWithLifecycle()
    val darkTheme = themeDark ?: isSystemInDarkTheme()
    val context = LocalContext.current

    LaunchedEffect(Unit) { clearRetrospectiveShareCache(context) }

    when (val s = state) {
        RetrospectiveUiState.Loading -> {
            val colors = remember(accent, darkTheme) { retroColors(accent, darkTheme) }
            RetroBackground(colors, Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) }
        }
        RetrospectiveUiState.Unavailable -> LaunchedEffect(Unit) { onClose() }
        is RetrospectiveUiState.Ready -> {
            RetroOpeningSound()
            RetrospectiveScreen(data = s.data, accent = accent, darkTheme = darkTheme, onClose = onClose)
        }
    }
}

/**
 * Som de abertura: o MESMO áudio de início do EasterGG (minigame FlightRunner —
 * `R.raw.airplane`, tocado em GameScreen.playOnce via MediaPlayer, volume 0,7). Nenhum
 * arquivo duplicado. Toca uma única vez por abertura (sobrevive a rotação) e respeita o
 * ciclo de vida: para e libera o player ao sair da tela ou ao ir para segundo plano.
 */
@Composable
private fun RetroOpeningSound() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var played by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner) {
        var player: MediaPlayer? = null
        fun release() {
            player?.let { p -> runCatching { if (p.isPlaying) p.stop() }; p.release() }
            player = null
        }
        // addObserver já entrega ON_START se a tela estiver visível; senão toca quando ficar.
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (!played) {
                    played = true
                    player = MediaPlayer.create(context, R.raw.airplane)?.apply {
                        setVolume(0.7f, 0.7f)
                        setOnCompletionListener { release() }
                        start()
                    }
                }
                Lifecycle.Event.ON_STOP -> release()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            release()
        }
    }
}
