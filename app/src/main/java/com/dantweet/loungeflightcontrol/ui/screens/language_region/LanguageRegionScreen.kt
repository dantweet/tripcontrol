package com.dantweet.loungeflightcontrol.ui.screens.language_region

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.settings.GroupedCard
import com.dantweet.loungeflightcontrol.ui.screens.settings.RowItem
import com.dantweet.loungeflightcontrol.ui.screens.settings.SettingsViewModel
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20

/**
 * AJUSTE (Idioma e Região — tela própria): dedicated screen for Idioma/Formato
 * de data/Formato de hora, split out of Configurações — same [SettingsViewModel]
 * and mechanisms as before (see AppNavGraph's BackupLocalScreen/BackupCloudScreen,
 * which reuse SettingsViewModel the same way), only the screen/navigation changed.
 * Three independent blocks, same visual pattern as any other navigable
 * Configurações section (OverlineLabel + GroupedCard).
 *
 * AJUSTE (botão Salvar): idioma/formato de data/formato de hora já são
 * persistidos assim que tocados (mesmos métodos de sempre em
 * [SettingsViewModel]); o que faltava era aplicar o idioma imediatamente na UI
 * sem fechar/reabrir o app. O botão Salvar reaproveita o mesmo mecanismo já
 * usado em [com.dantweet.loungeflightcontrol.ui.screens.settings.SettingsScreen]
 * (`Activity.recreate()`) — formato de data/hora já são reativos (via
 * `RootViewModel`/`LocalDateTimeFormat`) e não precisam de recreate, mas o
 * recreate os reflete de qualquer forma, sem efeito colateral.
 */
@Composable
fun LanguageRegionScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.settings_section_language), onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = Space12)
        ) {
            OverlineLabel(
                text = stringResource(R.string.settings_language_subsection),
                modifier = Modifier.padding(start = Space20, end = Space20, top = Space8, bottom = Space4)
            )
            GroupedCard {
                listOf(
                    "system" to stringResource(R.string.language_system),
                    "pt-BR" to stringResource(R.string.language_pt_br),
                    "en-US" to stringResource(R.string.language_en_us),
                    "es" to stringResource(R.string.language_es)
                ).forEach { (code, label) ->
                    RowItem(
                        icon = AppIcons.Language,
                        label = label,
                        onClick = { if (state.appLanguage != code) viewModel.setAppLanguage(code) },
                        trailing = {
                            if (state.appLanguage == code) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(Icon16)
                                )
                            }
                        }
                    )
                }
            }

            OverlineLabel(
                text = stringResource(R.string.settings_date_format_label),
                modifier = Modifier.padding(start = Space20, end = Space20, top = Space8, bottom = Space4)
            )
            GroupedCard {
                listOf(
                    "AUTOMATIC" to stringResource(R.string.settings_date_format_automatic),
                    "DMY" to stringResource(R.string.settings_date_format_dmy),
                    "MDY" to stringResource(R.string.settings_date_format_mdy)
                ).forEach { (value, label) ->
                    RowItem(
                        icon = AppIcons.Language,
                        label = label,
                        onClick = { if (state.dateFormat != value) viewModel.setDateFormat(value) },
                        trailing = {
                            if (state.dateFormat == value) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(Icon16)
                                )
                            }
                        }
                    )
                }
            }

            OverlineLabel(
                text = stringResource(R.string.settings_time_format_label),
                modifier = Modifier.padding(start = Space20, end = Space20, top = Space8, bottom = Space4)
            )
            GroupedCard {
                listOf(
                    "AUTOMATIC" to stringResource(R.string.settings_time_format_automatic),
                    "H24" to stringResource(R.string.settings_time_format_24h),
                    "H12" to stringResource(R.string.settings_time_format_12h)
                ).forEach { (value, label) ->
                    RowItem(
                        icon = AppIcons.Language,
                        label = label,
                        onClick = { if (state.timeFormat != value) viewModel.setTimeFormat(value) },
                        trailing = {
                            if (state.timeFormat == value) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(Icon16)
                                )
                            }
                        }
                    )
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
                    text = stringResource(R.string.action_save),
                    onClick = { (context as? Activity)?.recreate() }
                )
            }
        }
    }
}
