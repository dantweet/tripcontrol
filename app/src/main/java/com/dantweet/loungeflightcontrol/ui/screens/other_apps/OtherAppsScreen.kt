package com.dantweet.loungeflightcontrol.ui.screens.other_apps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.settings.Chevron
import com.dantweet.loungeflightcontrol.ui.screens.settings.GroupedCard
import com.dantweet.loungeflightcontrol.ui.screens.settings.RowItem
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space40

/**
 * AJUSTE (Outros Aplicativos): mesmo padrão de [com.dantweet.loungeflightcontrol.ui.screens.licenses.LicensesScreen]
 * — `AppTopBar` com Voltar e uma caixinha (`GroupedCard` + `RowItem`) por app.
 * O toque abre a página do app na Play Store ([OtherApps.openStore]).
 */
@Composable
fun OtherAppsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.other_apps_title), onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = Space12, bottom = Space40)
                .navigationBarsPadding()
        ) {
            OtherAppsList(
                apps = OtherApps.sortedByName(),
                onOpen = { app -> OtherApps.openStore(context, app.packageName) }
            )
        }
    }
}

/**
 * Rodada 03 (visual uniforme): uma caixinha por app, todas com a mesma altura
 * — a da caixinha mais alta (legenda com mais linhas). Ícone, textos e chevron
 * ficam centralizados verticalmente em cada caixinha.
 */
@Composable
internal fun OtherAppsList(
    apps: List<OtherApp>,
    onOpen: (OtherApp) -> Unit,
    onCardPositioned: ((OtherApp, Int) -> Unit)? = null
) {
    EqualHeightColumn {
        apps.forEach { app ->
            GroupedCard(
                modifier = if (onCardPositioned != null) {
                    Modifier.onGloballyPositioned { onCardPositioned(app, it.size.height) }
                } else Modifier
            ) {
                RowItem(
                    icon = ImageVector.vectorResource(app.iconRes),
                    label = app.name,
                    sub = stringResource(app.subtitleRes),
                    onClick = { onOpen(app) },
                    modifier = Modifier.fillMaxHeight(),
                    trailing = { Chevron() }
                )
            }
        }
    }
}

/** Empilha os filhos na vertical, cada um com a altura do filho mais alto. */
@Composable
private fun EqualHeightColumn(content: @Composable () -> Unit) {
    Layout(content = content) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = measurables.maxOfOrNull { it.maxIntrinsicHeight(width) } ?: 0
        val placeables = measurables.map {
            it.measure(Constraints(minWidth = width, maxWidth = width, minHeight = height, maxHeight = height))
        }
        layout(width, placeables.sumOf { it.height }) {
            var y = 0
            placeables.forEach { p -> p.place(0, y); y += p.height }
        }
    }
}
