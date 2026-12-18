package com.dantweet.loungeflightcontrol.ui.screens.other_apps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
            OtherApps.all.forEach { app ->
                GroupedCard {
                    RowItem(
                        icon = ImageVector.vectorResource(app.iconRes),
                        label = app.name,
                        sub = stringResource(app.subtitleRes),
                        onClick = { OtherApps.openStore(context, app.packageName) },
                        trailing = { Chevron() }
                    )
                }
            }
        }
    }
}
