package com.dantweet.loungeflightcontrol.ui.screens.backup_local

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.pluralStringResource
import com.dantweet.loungeflightcontrol.data.backup.TripRemovedByRestore
import com.dantweet.loungeflightcontrol.data.backup.TripRemovalNotConfirmedException
import com.dantweet.loungeflightcontrol.data.backup.NewerBackupVersionException
import com.dantweet.loungeflightcontrol.data.backup.BackupPartiallyRestoredException
import com.dantweet.loungeflightcontrol.data.backup.BackupFileIo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.backup.BackupDependencyException
import com.dantweet.loungeflightcontrol.data.backup.BackupSection
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.settings.Chevron
import com.dantweet.loungeflightcontrol.ui.screens.settings.GroupedCard
import com.dantweet.loungeflightcontrol.ui.screens.settings.RowItem
import com.dantweet.loungeflightcontrol.ui.screens.settings.SettingsViewModel
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon12
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.ShapeXS
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import kotlinx.coroutines.launch

/**
 * AJUSTE 3: dedicated screen for local backup, split out of the old single
 * "Backup" section in Configurações. Contains exclusively Realizar Backup
 * Local / Importar Backup Local — no cloud operation. Reuses [SettingsViewModel]
 * (same source as before) and the shared GroupedCard/RowItem/Chevron building
 * blocks from SettingsScreen.kt instead of duplicating them.
 */
@Composable
fun BackupLocalScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // ── Export state ─────────────────────────────────────────────
    var showExportSectionDialog by remember { mutableStateOf(false) }
    var pendingExportSections by remember { mutableStateOf(BackupSection.entries.toSet()) }

    // ── Import state ─────────────────────────────────────────────
    var pendingImportContent by remember { mutableStateOf<String?>(null) }
    var showImportSectionDialog by remember { mutableStateOf(false) }
    var pendingImportSections by remember { mutableStateOf(BackupSection.entries.toSet()) }
    // Categorias que o arquivo escolhido realmente contém — só elas são oferecidas na importação.
    var pendingImportAvailable by remember { mutableStateOf(BackupSection.entries.toSet()) }
    var showImportConfirmDialog by remember { mutableStateOf(false) }
    // AJUSTE (Rodada 12, auditoria B03): viagens locais que a restauração apagaria — pede confirmação.
    var pendingTripRemoval by remember { mutableStateOf<List<TripRemovedByRestore>?>(null) }

    // AJUSTE (Rodada 12, auditorias B03/B06): mensagem do resultado da importação.
    fun importMessage(result: Result<Unit>): String? {
        val failure = result.exceptionOrNull()
        return when {
            result.isSuccess -> context.getString(R.string.settings_import_success)
            failure is TripRemovalNotConfirmedException -> null
            failure is BackupPartiallyRestoredException -> context.getString(R.string.backup_restore_partial)
            failure is NewerBackupVersionException -> context.getString(R.string.settings_import_newer_version)
            failure is BackupDependencyException -> context.getString(
                R.string.settings_import_dependency_error,
                failure.required.joinToString(", ") { context.getString(it.labelResId) }
            )
            else -> context.getString(R.string.settings_import_error)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                // AJUSTE (Rodada 12, auditoria B07): geração e gravação no mesmo tratamento de falha,
                // fora da thread principal; provedor que não abre o arquivo é falha, nunca sucesso.
                val ok = try {
                    val json = viewModel.exportJson(pendingExportSections)
                    BackupFileIo.writeTo(context.contentResolver, uri, json)
                    true
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    false
                }
                snackbarHostState.showSnackbar(
                    if (ok) context.getString(R.string.settings_export_success) else context.getString(R.string.settings_export_error)
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                // AJUSTE (Rodada 12, auditoria B07): leitura fora da thread principal, com limite de 50 MB.
                val read = try {
                    Result.success(BackupFileIo.readFrom(context.contentResolver, uri))
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(e)
                }
                val content = read.getOrNull()
                if (content.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(
                        context.getString(
                            if (read.exceptionOrNull() is BackupFileIo.BackupTooLargeException) R.string.settings_import_too_large
                            else R.string.settings_import_file_error
                        )
                    )
                } else {
                    val inspected = viewModel.inspectBackup(content)
                    val available = inspected.getOrNull().orEmpty()
                    if (available.isEmpty()) {
                        snackbarHostState.showSnackbar(
                            context.getString(
                                if (inspected.exceptionOrNull() is NewerBackupVersionException) R.string.settings_import_newer_version
                                else R.string.settings_import_error
                            )
                        )
                    } else {
                        pendingImportContent = content
                        pendingImportAvailable = available
                        pendingImportSections = available
                        showImportSectionDialog = true
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .screenEnter()
        ) {
            AppTopBar(title = stringResource(R.string.settings_section_backup_local), onBack = onBack)

            Column(modifier = Modifier.fillMaxWidth().padding(top = Space12)) {
                GroupedCard {
                    RowItem(
                        icon = AppIcons.CloudUpload,
                        label = stringResource(R.string.settings_export_backup),
                        sub = stringResource(R.string.settings_export_sub),
                        onClick = {
                            pendingExportSections = BackupSection.entries.toSet()
                            showExportSectionDialog = true
                        },
                        trailing = { Chevron() }
                    )
                    HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                    RowItem(
                        icon = AppIcons.Download,
                        label = stringResource(R.string.settings_import_backup),
                        sub = stringResource(R.string.settings_import_sub),
                        onClick = { importLauncher.launch(arrayOf("application/json")) },
                        trailing = { Chevron() }
                    )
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

    if (showExportSectionDialog) {
        BackupSectionDialog(
            title = stringResource(R.string.settings_export_dialog_title),
            subtitle = stringResource(R.string.settings_export_dialog_subtitle),
            // AJUSTE (Rodada 12, auditoria S05): aviso do conteúdo do arquivo, antes de escolher onde salvar.
            warning = stringResource(R.string.settings_export_privacy_warning),
            confirmLabel = stringResource(R.string.settings_export_dialog_confirm),
            selected = pendingExportSections,
            onToggle = { section ->
                pendingExportSections = if (section in pendingExportSections)
                    pendingExportSections - section
                else
                    pendingExportSections + section
            },
            onSelectAll = { pendingExportSections = BackupSection.entries.toSet() },
            onClearAll = { pendingExportSections = emptySet() },
            onDismiss = { showExportSectionDialog = false },
            onConfirm = {
                showExportSectionDialog = false
                val date = java.time.LocalDate.now().toString()
                val suffix = when {
                    pendingExportSections == BackupSection.entries.toSet() -> "ALL"
                    pendingExportSections.size == 1 -> pendingExportSections.first().key.uppercase()
                    else -> "PARTIAL"
                }
                exportLauncher.launch("tripcontrol-backup-$date-$suffix.json")
            }
        )
    }

    if (showImportSectionDialog) {
        BackupSectionDialog(
            title = stringResource(R.string.settings_import_dialog_title),
            subtitle = stringResource(R.string.settings_import_dialog_subtitle),
            confirmLabel = stringResource(R.string.settings_next),
            selected = pendingImportSections,
            available = pendingImportAvailable,
            showRequirements = true,
            onToggle = { section ->
                pendingImportSections = BackupSection.toggled(pendingImportSections, section, pendingImportAvailable)
            },
            onSelectAll = { pendingImportSections = pendingImportAvailable },
            onClearAll = { pendingImportSections = emptySet() },
            onDismiss = {
                showImportSectionDialog = false
                pendingImportContent = null
            },
            onConfirm = {
                showImportSectionDialog = false
                showImportConfirmDialog = true
            }
        )
    }

    if (showImportConfirmDialog) {
        val content = pendingImportContent
        DestructiveRestoreConfirmDialog(
            categoryLabels = pendingImportSections.map { stringResource(it.labelResId) },
            onConfirm = {
                showImportConfirmDialog = false
                val sections = pendingImportSections
                pendingImportContent = null
                if (content != null) {
                    scope.launch {
                        val result = viewModel.importBackup(content, sections)
                        val failure = result.exceptionOrNull()
                        if (failure is TripRemovalNotConfirmedException) {
                            // Nada foi gravado: mostra as viagens e só segue com a confirmação.
                            pendingImportContent = content
                            pendingImportSections = sections
                            pendingTripRemoval = failure.trips
                        } else {
                            importMessage(result)?.let { snackbarHostState.showSnackbar(it) }
                        }
                    }
                }
            },
            onDismiss = {
                showImportConfirmDialog = false
                pendingImportContent = null
            }
        )
    }

    pendingTripRemoval?.let { trips ->
        TripRemovalConfirmDialog(
            trips = trips,
            onConfirm = {
                pendingTripRemoval = null
                val content = pendingImportContent
                val sections = pendingImportSections
                pendingImportContent = null
                if (content != null) {
                    scope.launch {
                        val result = viewModel.importBackup(content, sections, confirmedTripRemoval = true)
                        importMessage(result)?.let { snackbarHostState.showSnackbar(it) }
                    }
                }
            },
            onDismiss = {
                pendingTripRemoval = null
                pendingImportContent = null
                scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.restore_trip_removal_cancelled)) }
            }
        )
    }
}

/**
 * Destructive restore confirmation — shared by local import and cloud restore
 * so both flows warn identically: current data will be replaced, the
 * operation is destructive and irreversible, and which categories are
 * affected. Reused by BackupCloudScreen.
 */
@Composable
fun DestructiveRestoreConfirmDialog(
    categoryLabels: List<String>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                stringResource(R.string.settings_confirm_import_title),
                style = AppTextStyles.sheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                stringResource(R.string.settings_confirm_import_body_categories, categoryLabels.joinToString(", ")),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.settings_replace), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

/**
 * AJUSTE (Rodada 12, auditoria B03): lista as viagens do aparelho que não estão no backup e
 * seriam apagadas (com as despesas). Usado pela restauração local e pela da nuvem.
 */
@Composable
fun TripRemovalConfirmDialog(
    trips: List<TripRemovedByRestore>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                stringResource(R.string.restore_trip_removal_title),
                style = AppTextStyles.sheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space4)
            ) {
                Text(
                    stringResource(R.string.restore_trip_removal_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                trips.forEach { trip ->
                    Text(
                        "• " + pluralStringResource(R.plurals.restore_trip_removal_item, trip.expenseCount, trip.label, trip.expenseCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.restore_trip_removal_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

// AJUSTE (restauração granular em nuvem): visibilidade ampliada de private
// para internal — mesmo diálogo de seleção de categorias já usado pelo
// Backup Local, agora também reaproveitado por ManageCloudBackupsScreen.
@Composable
internal fun BackupSectionDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    selected: Set<BackupSection>,
    onToggle: (BackupSection) -> Unit,
    onSelectAll: () -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    // Importação: só as categorias que o arquivo contém, com o aviso de dependência entre elas.
    available: Set<BackupSection> = BackupSection.entries.toSet(),
    showRequirements: Boolean = false,
    warning: String? = null
) {
    val noneSelected = selected.isEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(Space4)) {
                Text(title, style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (warning != null) {
                    Text(
                        warning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = Space8)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = Space8),
                    horizontalArrangement = Arrangement.spacedBy(Space16)
                ) {
                    TextButton(onClick = onSelectAll) {
                        Text(
                            stringResource(R.string.action_select_all),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(onClick = onClearAll) {
                        Text(
                            stringResource(R.string.action_clear_selection),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)

                BackupSection.entries.filter { it in available }.forEach { section ->
                    val requirementNames = if (showRequirements) section.requires.map { stringResource(it.labelResId) } else emptyList()
                    SectionCheckRow(
                        label = stringResource(section.labelResId),
                        hint = if (requirementNames.isEmpty()) null
                        else stringResource(R.string.backup_section_requires, requirementNames.joinToString(", ")),
                        checked = section in selected,
                        onToggle = { onToggle(section) }
                    )
                }

                if (noneSelected) {
                    Text(
                        stringResource(R.string.settings_backup_select_min),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = Space8, start = Space4)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !noneSelected
            ) {
                Text(
                    confirmLabel,
                    color = if (noneSelected) MaterialTheme.colorScheme.outline
                            else MaterialTheme.colorScheme.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun SectionCheckRow(label: String, checked: Boolean, onToggle: () -> Unit, hint: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
            .padding(vertical = Space12, horizontal = Space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space12)
    ) {
        Box(
            modifier = Modifier
                .size(Icon20)
                .clip(ShapeXS)
                .background(
                    if (checked) MaterialTheme.colorScheme.primary else Color.Transparent
                )
                .border(
                    BorderThin,
                    if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ShapeXS
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(Icon12)
                )
            }
        }
        Column {
            Text(
                text = label,
                style = AppTextStyles.settingsLabel,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (hint != null) {
                Text(
                    text = hint,
                    style = AppTextStyles.settingsSub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
