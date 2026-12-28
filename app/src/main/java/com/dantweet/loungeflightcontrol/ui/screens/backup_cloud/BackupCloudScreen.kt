package com.dantweet.loungeflightcontrol.ui.screens.backup_cloud

import com.dantweet.loungeflightcontrol.ui.screens.backup_local.TripRemovalConfirmDialog
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.settings.Chevron
import com.dantweet.loungeflightcontrol.ui.screens.settings.GroupedCard
import com.dantweet.loungeflightcontrol.ui.screens.settings.RowItem
import com.dantweet.loungeflightcontrol.ui.screens.settings.SettingsViewModel
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.util.LocalDateTimeFormat

// AJUSTE (persistência do status/data do último backup): 7 dias, mesma janela
// já usada pelo agendamento semanal do backup automático (AutoBackupScheduler).
private const val BACKUP_STALE_AFTER_MILLIS = 7L * 24 * 60 * 60 * 1000

/**
 * AJUSTE 3: dedicated screen for cloud backup, split out of the old single
 * "Backup" section in Configurações. Contains Conectado como / Realizar
 * Backup na Nuvem / Backup Automático Semanal / Backup no Modo Viagem /
 * Gerenciar backups em nuvem / Sair da Conta Google — same [SettingsViewModel]
 * and mechanisms as before, only the screen/navigation changed.
 *
 * AJUSTE (unificar restauração): a antiga opção "Restaurar Backup da Nuvem"
 * (com seu próprio picker/diálogo de confirmação) foi removida desta tela —
 * restaurar um backup específico agora é feito diretamente na tela "Gerenciar
 * backups em nuvem" (ManageCloudBackupsScreen), reutilizando o mesmo
 * SettingsViewModel.restoreSelectedBackup() e o mesmo
 * DestructiveRestoreConfirmDialog, só que já sabendo de antemão qual backup
 * (a linha em que o usuário tocou "Restaurar"), sem precisar de um picker.
 */
@Composable
fun BackupCloudScreen(
    onBack: () -> Unit,
    onManageCloudBackups: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val cloudState by viewModel.cloudState.collectAsStateWithLifecycle()
    // AJUSTE (verificação de backup em todos os pontos de primeiro login):
    // non-null right after a successful FIRST Google sign-in from this screen
    // when the account has at least one cloud backup — see
    // SettingsViewModel.checkForBackupAfterFirstLogin.
    val backupRestorePrompt by viewModel.backupRestorePrompt.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) viewModel.onConsentGranted()
    }

    LaunchedEffect(viewModel) {
        viewModel.consentEvent.collect { pendingIntent ->
            consentLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.cloudMessage.collect { resId ->
            snackbarHostState.showSnackbar(context.getString(resId))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .screenEnter()
        ) {
            AppTopBar(title = stringResource(R.string.settings_section_backup_cloud), onBack = onBack)

            Column(modifier = Modifier.fillMaxWidth().padding(top = Space12)) {
                GroupedCard {
                    if (!cloudState.isSignedIn) {
                        RowItem(
                            icon = AppIcons.Group,
                            label = stringResource(R.string.cloud_sign_in),
                            sub = stringResource(R.string.cloud_sign_in_sub),
                            onClick = { viewModel.signIn(context) },
                            trailing = { Chevron() }
                        )
                    } else {
                        // AJUSTE (persistência do status/data do último backup):
                        // "Sincronizado"/"Backup pendente" passaram a depender
                        // exclusivamente de quanto tempo realmente passou desde
                        // cloudState.lastBackupAt (persistido, sobrevive a
                        // fechar/reabrir o app) — nunca mais do dirty-flag
                        // cloudPrefs.pendingBackup (que só indica "há alteração
                        // local ainda não enviada", sem relação com os 7 dias).
                        // Sem nenhum backup ainda (lastBackupAt <= 0) também conta
                        // como pendente, nunca "Sincronizado".
                        val backupStale = cloudState.lastBackupAt <= 0L ||
                            System.currentTimeMillis() - cloudState.lastBackupAt > BACKUP_STALE_AFTER_MILLIS
                        RowItem(
                            icon = AppIcons.Group,
                            label = stringResource(R.string.cloud_connected_as),
                            sub = cloudState.email,
                            trailing = {
                                Text(
                                    text = when {
                                        cloudState.lastError.isNotBlank() -> stringResource(R.string.cloud_status_error)
                                        backupStale -> stringResource(R.string.cloud_status_pending)
                                        else -> stringResource(R.string.cloud_status_synced)
                                    },
                                    style = AppTextStyles.settingsSub,
                                    color = when {
                                        cloudState.lastError.isNotBlank() -> MaterialTheme.colorScheme.error
                                        backupStale -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                        )
                        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                        RowItem(
                            icon = AppIcons.CloudUpload,
                            label = stringResource(R.string.cloud_backup_now),
                            sub = if (cloudState.backupBusy) {
                                stringResource(R.string.cloud_backup_in_progress)
                            } else if (cloudState.lastBackupAt > 0L) {
                                stringResource(
                                    R.string.cloud_last_backup,
                                    LocalDateTimeFormat.current.dateTime(cloudState.lastBackupAt)
                                )
                            } else {
                                stringResource(R.string.cloud_last_backup, stringResource(R.string.cloud_never))
                            },
                            onClick = if (cloudState.busy) null else viewModel::backupToCloud,
                            trailing = {
                                if (cloudState.backupBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(Icon18),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Chevron()
                                }
                            }
                        )
                        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                        RowItem(
                            icon = AppIcons.Schedule,
                            label = stringResource(R.string.cloud_auto_backup_title),
                            sub = stringResource(R.string.cloud_auto_backup_sub),
                            trailing = {
                                Switch(
                                    checked = cloudState.autoBackupEnabled,
                                    onCheckedChange = { viewModel.setAutoBackupEnabled(it) }
                                )
                            }
                        )
                        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                        RowItem(
                            icon = AppIcons.Flight,
                            label = stringResource(R.string.cloud_travel_mode_backup_title),
                            sub = stringResource(R.string.cloud_travel_mode_backup_sub),
                            trailing = {
                                Switch(
                                    checked = cloudState.travelModeBackupEnabled,
                                    onCheckedChange = { viewModel.setTravelModeBackupEnabled(it) }
                                )
                            }
                        )
                        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                        RowItem(
                            icon = AppIcons.History,
                            label = stringResource(R.string.cloud_manage_backups),
                            onClick = onManageCloudBackups,
                            trailing = { Chevron() }
                        )
                        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                        RowItem(
                            icon = AppIcons.Close,
                            label = stringResource(R.string.cloud_sign_out),
                            onClick = { viewModel.signOut() },
                            trailing = { Chevron() }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(Space16)
        )
    }

    // AJUSTE (verificação de backup em todos os pontos de primeiro login):
    // mesma mensagem/experiência já usada no onboarding (ver
    // OnboardingScreen.kt's BackupCheckState.Found) — "Sim" restaura o backup
    // mais recente pelo mecanismo já existente (restoreSelectedBackup);
    // "Não" só fecha o diálogo, sem alterar nada.
    // AJUSTE (Rodada 12, auditoria B03): restaurar apagaria viagens do aparelho — pede confirmação.
    val tripRemovalPrompt by viewModel.tripRemovalPrompt.collectAsStateWithLifecycle()
    tripRemovalPrompt?.let { pending ->
        TripRemovalConfirmDialog(
            trips = pending.trips,
            onConfirm = viewModel::confirmTripRemoval,
            onDismiss = viewModel::declineTripRemoval
        )
    }

    backupRestorePrompt?.let {
        AlertDialog(
            onDismissRequest = viewModel::declineBackupRestore,
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.onboarding_backup_found_title),
                    style = AppTextStyles.sheetTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.onboarding_backup_found_message),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmBackupRestore) {
                    Text(stringResource(R.string.action_yes), color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::declineBackupRestore) {
                    Text(stringResource(R.string.action_no))
                }
            }
        )
    }
}
