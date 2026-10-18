package com.dantweet.loungeflightcontrol.ui.screens.licenses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.BuildConfig
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.settings.GroupedCard
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space13
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space40

private data class LicenseItem(val nameRes: Int, val licenseRes: Int)

/**
 * AJUSTE (remoção da antiga tela de créditos): substitui `CreditsScreen.kt`
 * (apresentação cinematográfica, paleta fixa, rolagem automática — tudo
 * removido). Esta tela segue o padrão visual comum do resto do app: tema
 * claro/escuro e cor de destaque via `MaterialTheme.colorScheme` (nunca uma
 * paleta fixa própria), `AppTopBar` com botão Voltar, rolagem convencional
 * (`verticalScroll`, nunca automática), e `GroupedCard`/`OverlineLabel` —
 * os mesmos componentes já usados pelo restante de Configurações (ver
 * `LanguageRegionScreen.kt`). Fontes de dados, APIs, aviso legal e copyright
 * preservados da antiga tela; a lista de bibliotecas foi auditada em
 * v3.3.55 contra as dependências reais do `app/build.gradle.kts` (removida
 * "Android Image Cropper", que nunca foi uma dependência do projeto;
 * adicionadas Kotlin Coroutines, Google Play Core e Google libphonenumber,
 * que já eram usadas mas não estavam listadas).
 */
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.licenses_title), onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = Space12, bottom = Space40)
                .navigationBarsPadding()
        ) {
            Text(
                text = stringResource(R.string.licenses_version_label, BuildConfig.VERSION_NAME),
                style = AppTextStyles.settingsSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Space20, end = Space20, bottom = Space8)
            )

            OverlineLabel(
                text = stringResource(R.string.licenses_section_libraries),
                modifier = Modifier.padding(start = Space20, end = Space20, top = Space8, bottom = Space4)
            )
            Text(
                text = stringResource(R.string.licenses_subtitle_libraries),
                style = AppTextStyles.settingsSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Space20, end = Space20, bottom = Space8)
            )
            LicenseGroup(
                listOf(
                    LicenseItem(R.string.licenses_lib_kotlin, R.string.licenses_lib_kotlin_license),
                    LicenseItem(R.string.licenses_lib_androidx, R.string.licenses_lib_androidx_license),
                    LicenseItem(R.string.licenses_lib_compose, R.string.licenses_lib_compose_license),
                    LicenseItem(R.string.licenses_lib_room, R.string.licenses_lib_room_license),
                    LicenseItem(R.string.licenses_lib_hilt, R.string.licenses_lib_hilt_license),
                    LicenseItem(R.string.licenses_lib_lottie, R.string.licenses_lib_lottie_license),
                    LicenseItem(R.string.licenses_lib_kotlinx_serialization, R.string.licenses_lib_kotlinx_serialization_license),
                    LicenseItem(R.string.licenses_lib_coroutines, R.string.licenses_lib_coroutines_license),
                    LicenseItem(R.string.licenses_lib_play_services, R.string.licenses_lib_play_services_license),
                    LicenseItem(R.string.licenses_lib_play_core, R.string.licenses_lib_play_core_license),
                    LicenseItem(R.string.licenses_lib_libphonenumber, R.string.licenses_lib_libphonenumber_license)
                )
            )

            OverlineLabel(
                text = stringResource(R.string.licenses_section_data_sources),
                modifier = Modifier.padding(start = Space20, end = Space20, top = Space16, bottom = Space4)
            )
            LicenseGroup(
                listOf(
                    LicenseItem(R.string.licenses_data_ibge, R.string.licenses_data_ibge_license),
                    LicenseItem(R.string.licenses_data_geonames, R.string.licenses_data_geonames_license),
                    LicenseItem(R.string.licenses_data_openflights, R.string.licenses_data_openflights_license)
                )
            )

            OverlineLabel(
                text = stringResource(R.string.licenses_section_apis),
                modifier = Modifier.padding(start = Space20, end = Space20, top = Space16, bottom = Space4)
            )
            LicenseGroup(
                listOf(LicenseItem(R.string.licenses_api_aerodatabox, R.string.licenses_api_aerodatabox_license))
            )

            Text(
                text = stringResource(R.string.licenses_footer_legal),
                style = AppTextStyles.settingsSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Space20, end = Space20, top = Space20)
            )
            Text(
                text = stringResource(R.string.licenses_copyright),
                style = AppTextStyles.settingsSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Space20, end = Space20, top = Space8)
            )
        }
    }
}

@Composable
private fun LicenseGroup(items: List<LicenseItem>) {
    GroupedCard {
        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space16, vertical = Space13),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(item.nameRes),
                    style = AppTextStyles.settingsLabel,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(item.licenseRes),
                    style = AppTextStyles.settingsSub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (index != items.lastIndex) {
                HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}
