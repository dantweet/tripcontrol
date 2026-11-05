package com.dantweet.loungeflightcontrol.ui.screens.home

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.model.RetrospectiveUiState
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space24
import com.dantweet.loungeflightcontrol.ui.util.resolveStatLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * AJUSTE (Retrospectiva Anual): pop-up em tela cheia, sequência de cartões
 * animados (padrão "Stories" — toque nas laterais para avançar/voltar,
 * deslize horizontal, barra de progresso segmentada no topo, botão de
 * fechar). Primeiro uso de [HorizontalPager] no projeto — sem precedente
 * direto a reaproveitar, construído do zero, mas usando só o tema/cor Accent
 * já existentes ([MaterialTheme.colorScheme]) e [resolveStatLine] (mesmo
 * mecanismo de frases do Perfil do Viajante) para o conteúdo de cada cartão.
 */
@Composable
fun RetrospectiveDialog(retrospective: RetrospectiveUiState, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Página 0 = abertura, últimas N = cartões de dados, última = encerramento.
    val totalPages = retrospective.cards.size + 2
    val closingPageIndex = totalPages - 1
    val pagerState = rememberPagerState(initialPage = 0) { totalPages }

    val heading = stringResource(R.string.retrospective_home_title, retrospective.year)
    val closingMessage = stringResource(R.string.retrospective_closing_message)
    // Resolvido aqui (contexto @Composable) e só usado depois dentro do
    // LaunchedEffect — a geração da imagem em si não deriva nem recalcula
    // nenhuma estatística, só desenha o que a UI já está mostrando.
    val summaryLines = retrospective.cards.map { card ->
        stringResource(card.titleResId) to resolveStatLine(card.lines.first())
    }

    val backgroundColor = MaterialTheme.colorScheme.background.toArgb()
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.toArgb()
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val onBackgroundColor = MaterialTheme.colorScheme.onBackground.toArgb()
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    var generatedImageUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var generationAttempted by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        // AJUSTE 3.9: a geração começa sozinha ao alcançar o último cartão —
        // nunca exige um botão específico para INICIAR a geração em si (o
        // botão Compartilhar só abre o mecanismo nativo de compartilhamento
        // com a imagem já pronta).
        if (pagerState.currentPage == closingPageIndex && !generationAttempted) {
            generationAttempted = true
            val uri = withContext(Dispatchers.Default) {
                RetrospectiveImageGenerator.generate(
                    context = context,
                    appName = "Trip Control",
                    heading = heading,
                    summaryLines = summaryLines,
                    closingMessage = closingMessage,
                    backgroundColor = backgroundColor,
                    surfaceColor = surfaceColor,
                    primaryColor = primaryColor,
                    onBackgroundColor = onBackgroundColor,
                    onSurfaceVariantColor = onSurfaceVariantColor,
                    fileSuffix = retrospective.year.toString()
                )
            }
            generatedImageUri = uri
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                // AJUSTE: as zonas de toque (avançar/voltar) ficam DENTRO do
                // conteúdo de cada página, nunca como uma camada separada por
                // cima do HorizontalPager inteiro — assim o gesto de arrastar
                // nativo do próprio Pager (reconhecido numa camada acima do
                // conteúdo de cada página) nunca é bloqueado pelos detectores
                // de toque, que só reagem quando não há arrasto.
                Box(modifier = Modifier.fillMaxSize()) {
                    when (page) {
                        0 -> RetrospectiveOpeningPage(year = retrospective.year)
                        closingPageIndex -> RetrospectiveClosingPage(
                            imageReady = generatedImageUri != null,
                            onShare = {
                                val uri = generatedImageUri ?: return@RetrospectiveClosingPage
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(sendIntent, context.getString(R.string.retrospective_share_button))
                                    )
                                }
                            }
                        )
                        else -> RetrospectiveDataPage(card = retrospective.cards[page - 1])
                    }
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .pointerInput(pagerState) {
                                    detectTapGestures(onTap = {
                                        if (pagerState.currentPage > 0) {
                                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                        }
                                    })
                                }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .pointerInput(pagerState) {
                                    detectTapGestures(onTap = {
                                        if (pagerState.currentPage < totalPages - 1) {
                                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                        } else {
                                            onDismiss()
                                        }
                                    })
                                }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = Space16, vertical = Space12)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Space8), modifier = Modifier.fillMaxWidth()) {
                    repeat(totalPages) { index ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (index <= pagerState.currentPage) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Space12),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = stringResource(R.string.retrospective_close_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(Icon20)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RetrospectiveOpeningPage(year: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Space24),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.retrospective_opening_title),
            style = AppTextStyles.appTitle,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(Space20))
        Text(
            text = year.toString(),
            style = AppTextStyles.appTitle,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(Space20))
        Text(
            text = stringResource(R.string.retrospective_opening_hint),
            style = AppTextStyles.city,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RetrospectiveDataPage(card: com.dantweet.loungeflightcontrol.domain.model.RetrospectiveCard) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Space24),
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = card.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(Space16))
        Text(
            text = stringResource(card.titleResId),
            style = AppTextStyles.appTitle,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(Space24))
        Column(verticalArrangement = Arrangement.spacedBy(Space16)) {
            card.lines.forEach { line ->
                Text(
                    text = resolveStatLine(line),
                    style = AppTextStyles.settingsLabel,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
private fun RetrospectiveClosingPage(imageReady: Boolean, onShare: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(Space24)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.retrospective_closing_title),
            style = AppTextStyles.appTitle,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(Space16))
        Text(
            text = stringResource(R.string.retrospective_closing_message),
            style = AppTextStyles.settingsLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(Space24))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (imageReady) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                .pointerInput(imageReady) { if (imageReady) detectTapGestures(onTap = { onShare() }) }
                .padding(horizontal = Space20, vertical = Space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space8)
        ) {
            Icon(
                imageVector = AppIcons.Share,
                contentDescription = null,
                tint = if (imageReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Icon20)
            )
            Text(
                text = stringResource(R.string.retrospective_share_button),
                style = AppTextStyles.settingsLabel,
                color = if (imageReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(Space20))
        Text(
            text = stringResource(R.string.retrospective_closing_hint),
            style = AppTextStyles.city,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
