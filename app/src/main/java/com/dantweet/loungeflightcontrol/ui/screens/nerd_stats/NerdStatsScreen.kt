package com.dantweet.loungeflightcontrol.ui.screens.nerd_stats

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.settings.GroupedCard
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space13
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.util.LocalDateTimeFormat
import kotlin.math.ln
import kotlin.math.pow

/**
 * AJUSTE (Estatísticas para nerds): tela puramente técnica — version
 * name/code, schema do Room, tamanho do banco/armazenamento, migrações
 * definidas no código, catálogos embarcados, backup e ambiente de execução.
 * Deliberadamente NUNCA mostra viagens/voos/despesas/salas VIP do usuário
 * (ver domínio em [com.dantweet.loungeflightcontrol.data.repository.AppDiagnosticsRepository])
 * — essas estatísticas pessoais já têm seu lugar no Perfil do Viajante.
 * Mesmo padrão visual de [com.dantweet.loungeflightcontrol.ui.screens.licenses.LicensesScreen]:
 * tema/cor de destaque via MaterialTheme, AppTopBar com Voltar, rolagem
 * convencional, GroupedCard/OverlineLabel — nunca a identidade cinematográfica
 * da antiga tela de créditos. Somente números, rótulos e texto — sem gráficos.
 */
@Composable
fun NerdStatsScreen(
    onBack: () -> Unit,
    viewModel: NerdStatsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.nerd_stats_title), onBack = onBack)

        if (!state.loaded) return@Column

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = Space12, bottom = Space40)
                .navigationBarsPadding()
        ) {
            Text(
                text = stringResource(R.string.nerd_stats_intro),
                style = AppTextStyles.settingsSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Space20, end = Space20, bottom = Space8)
            )

            StatSection(R.string.nerd_stats_section_app) {
                StatRow(stringResource(R.string.nerd_stats_version_name), state.versionName)
                StatRow(stringResource(R.string.nerd_stats_version_code), state.versionCode.toString())
                StatRow(stringResource(R.string.nerd_stats_min_sdk), state.minSdk.toString())
                StatRow(stringResource(R.string.nerd_stats_target_sdk), state.targetSdk.toString(), isLast = true)
            }

            StatSection(R.string.nerd_stats_section_database) {
                StatRow(stringResource(R.string.nerd_stats_schema_version), state.schemaVersion.toString())
                StatRow(stringResource(R.string.nerd_stats_db_size), formatBytes(state.databaseSizeBytes))
                StatRow(stringResource(R.string.nerd_stats_entities_declared), state.declaredEntityCount.toString())
                StatRow(
                    label = stringResource(R.string.nerd_stats_tables_real),
                    value = state.realTableCount.toString(),
                    sub = stringResource(R.string.nerd_stats_tables_real_sub),
                    isLast = true
                )
            }

            StatSection(R.string.nerd_stats_section_migrations) {
                StatRow(
                    label = stringResource(R.string.nerd_stats_migrations_count),
                    value = state.definedMigrationsCount.toString(),
                    sub = stringResource(R.string.nerd_stats_migrations_sub),
                    isLast = true
                )
            }

            StatSection(R.string.nerd_stats_section_storage) {
                StatRow(
                    label = stringResource(R.string.nerd_stats_app_storage),
                    value = formatBytes(state.appStorageBytes),
                    sub = stringResource(R.string.nerd_stats_app_storage_sub),
                    isLast = true
                )
            }

            StatSection(R.string.nerd_stats_section_embedded) {
                StatRow(stringResource(R.string.nerd_stats_embedded_airports), state.airportsCount.toString())
                StatRow(stringResource(R.string.nerd_stats_embedded_cities), state.citiesCount.toString())
                StatRow(stringResource(R.string.nerd_stats_embedded_lounges), state.standardLoungesCount.toString(), isLast = true)
            }

            StatSection(R.string.nerd_stats_section_backup) {
                StatRow(stringResource(R.string.nerd_stats_backup_format_version), state.backupFormatVersion.toString())
                StatRow(
                    label = stringResource(R.string.nerd_stats_last_cloud_backup),
                    value = if (state.lastCloudBackupAtMillis > 0L) {
                        LocalDateTimeFormat.current.dateTime(state.lastCloudBackupAtMillis)
                    } else {
                        stringResource(R.string.nerd_stats_last_cloud_backup_never)
                    },
                    isLast = true
                )
            }

            StatSection(R.string.nerd_stats_section_environment) {
                StatRow(stringResource(R.string.nerd_stats_android_version), state.androidRelease)
                StatRow(stringResource(R.string.nerd_stats_api_level), state.androidApiLevel.toString())
                StatRow(
                    stringResource(R.string.nerd_stats_device),
                    "${state.deviceManufacturer} ${state.deviceModel}".trim(),
                    isLast = true
                )
            }

            // AJUSTE 2 (curiosidade histórica): marco fixo da primeira versão
            // publicada do app — nunca derivado de BuildConfig/versionCode, não
            // depende da versão instalada neste aparelho.
            StatSection(R.string.nerd_stats_section_history) {
                StatRow(
                    label = stringResource(R.string.nerd_stats_first_version_label),
                    value = "v1.0.0",
                    sub = stringResource(R.string.nerd_stats_first_version_sub),
                    isLast = true
                )
            }
        }
    }
}

@Composable
private fun StatSection(@androidx.annotation.StringRes titleRes: Int, content: @Composable () -> Unit) {
    OverlineLabel(
        text = stringResource(titleRes),
        modifier = Modifier.padding(start = Space20, end = Space20, top = Space16, bottom = Space4)
    )
    GroupedCard { content() }
}

@Composable
private fun StatRow(label: String, value: String, sub: String? = null, isLast: Boolean = false) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Space16, vertical = Space13)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = AppTextStyles.settingsLabel,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                style = AppTextStyles.settingsLabel,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End
            )
        }
        if (sub != null) {
            Text(
                text = sub,
                style = AppTextStyles.settingsSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space2)
            )
        }
    }
    if (!isLast) {
        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** 1024-based (KiB/MiB), shown with the familiar KB/MB labels. */
private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val exp = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceIn(1, 4)
    val unit = "KMGT"[exp - 1]
    val value = bytes / 1024.0.pow(exp)
    return "%.1f %cB".format(value, unit)
}
