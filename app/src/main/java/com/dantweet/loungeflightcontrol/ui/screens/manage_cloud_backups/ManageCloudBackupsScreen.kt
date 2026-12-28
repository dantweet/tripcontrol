package com.dantweet.loungeflightcontrol.ui.screens.manage_cloud_backups

import com.dantweet.loungeflightcontrol.ui.screens.backup_local.TripRemovalConfirmDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.dantweet.loungeflightcontrol.data.backup.BackupSection
import com.dantweet.loungeflightcontrol.data.cloud.BackupOrigin
import com.dantweet.loungeflightcontrol.ui.components.AppDeleteDialog
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.screens.backup_local.BackupSectionDialog
import com.dantweet.loungeflightcontrol.ui.screens.backup_local.DestructiveRestoreConfirmDialog
import com.dantweet.loungeflightcontrol.ui.screens.settings.SettingsViewModel
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderMedium
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon14
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.ShapeSM
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.Space6
import com.dantweet.loungeflightcontrol.domain.util.formatFileSize
import com.dantweet.loungeflightcontrol.ui.util.LocalDateTimeFormat

@Composable
fun ManageCloudBackupsScreen(
    onBack: () -> Unit,
    viewModel: ManageCloudBackupsViewModel = hiltViewModel(),
    // AJUSTE (unificar restauração): mesmo SettingsViewModel/restoreSelectedBackup()
    // já usado pela antiga opção "Restaurar Backup da Nuvem" — nenhum mecanismo
    // novo de restauração, só chamado a partir daqui agora, já com o fileId da
    // linha em que o usuário tocou "Restaurar".
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cloudState by settingsViewModel.cloudState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var deleteTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    // AJUSTE (restauração granular em nuvem): fluxo em duas etapas — primeiro a
    // seleção de categorias (mesmo BackupSectionDialog do Backup Local), depois
    // a confirmação destrutiva já existente, só então chamando restoreSelectedBackup
    // com as categorias escolhidas.
    var restoreSectionsTarget by remember { mutableStateOf<String?>(null) }
    var pendingRestoreSections by remember { mutableStateOf(BackupSection.entries.toSet()) }
    // Categorias que o backup escolhido contém (lidas antes de abrir o diálogo; se não for possível
    // ler, cai para todas e a restauração ignora as ausentes).
    var pendingRestoreAvailable by remember { mutableStateOf(BackupSection.entries.toSet()) }
    var inspectingBackup by remember { mutableStateOf(false) }
    val inspectScope = rememberCoroutineScope()
    var restoreConfirmTarget by remember { mutableStateOf<Pair<String, Set<BackupSection>>?>(null) }
    // AJUSTE (Excluir todos os backups): confirmação obrigatória antes da
    // exclusão em massa — mesmo padrão de diálogo destrutivo já usado acima.
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.onConsentGranted()
            settingsViewModel.onConsentGranted()
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.consentEvent.collect { pendingIntent ->
            consentLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }
    }
    LaunchedEffect(settingsViewModel) {
        settingsViewModel.consentEvent.collect { pendingIntent ->
            consentLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.message.collect { resId -> snackbarHostState.showSnackbar(context.getString(resId)) }
    }
    LaunchedEffect(settingsViewModel) {
        settingsViewModel.cloudMessage.collect { resId ->
            snackbarHostState.showSnackbar(context.getString(resId))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            AppTopBar(title = stringResource(R.string.cloud_manage_backups_title), onBack = onBack)

            when {
                state.loading -> Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                state.backups.isEmpty() -> Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(Space40),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = AppIcons.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(Icon40).padding(bottom = Space12)
                    )
                    Text(
                        text = stringResource(R.string.cloud_no_backup),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    val dateTimeFormat = LocalDateTimeFormat.current
                    // AJUSTE (insets — Gerenciar backups em nuvem): esta tela não tem
                    // barra inferior própria reservando espaço, então o padding
                    // precisa somar a altura real da navigation bar do sistema —
                    // sem isso, o último card da lista fica parcialmente encoberto
                    // em qualquer dispositivo/gesto de navegação. Espaçamento (Space40)
                    // preservado, só somado ao inset em vez de substituí-lo.
                    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space40 + navBarPadding),
                        verticalArrangement = Arrangement.spacedBy(Space12)
                    ) {
                        items(state.backups, key = { it.fileId }) { backup ->
                            val label = dateTimeFormat.dateTime(backup.timestampMillis)
                            val sizeLabel = backup.sizeBytes?.let { formatFileSize(it) }
                                ?: stringResource(R.string.cloud_backup_size_unavailable)
                            BackupRow(
                                label = label,
                                sizeLabel = sizeLabel,
                                deviceModel = backup.deviceModel,
                                origin = backup.origin,
                                locked = backup.locked,
                                isRestoringThis = cloudState.restoringFileId == backup.fileId,
                                restoreEnabled = cloudState.restoringFileId == null && !inspectingBackup,
                                onRestore = {
                                    inspectScope.launch {
                                        inspectingBackup = true
                                        val available = settingsViewModel.inspectCloudBackup(backup.fileId)
                                            ?: BackupSection.entries.toSet()
                                        pendingRestoreAvailable = available
                                        pendingRestoreSections = available
                                        restoreSectionsTarget = backup.fileId
                                        inspectingBackup = false
                                    }
                                },
                                onToggleLocked = { viewModel.setLocked(backup.fileId, !backup.locked) },
                                // AJUSTE (bloqueio de exclusão individual de backup travado):
                                // verifica o estado de lock ANTES de abrir a confirmação —
                                // um backup travado nunca chega a ver o AppDeleteDialog,
                                // só a mensagem explicando como desbloqueá-lo primeiro.
                                onDelete = {
                                    if (backup.locked) {
                                        viewModel.notifyDeleteBlockedByLock()
                                    } else {
                                        deleteTarget = backup.fileId to label
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // AJUSTE (Excluir todos os backups): rodapé fixo abaixo da lista —
            // nunca dentro do LazyColumn, para não rolar com o conteúdo e nunca
            // ficar encoberto pela barra de navegação do sistema
            // (navigationBarsPadding, mesmo padrão já usado nesta tela).
            // Desabilitado quando não há nenhum backup não travado a excluir.
            if (!state.loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = Space16, vertical = Space12)
                ) {
                    SecondaryButton(
                        text = stringResource(R.string.cloud_delete_all_backups_button),
                        icon = AppIcons.Delete,
                        // AJUSTE (animação durante exclusão em lote): além de
                        // exigir pelo menos um backup não travado, fica
                        // desabilitado enquanto uma exclusão em lote já está
                        // em andamento — evita disparar uma segunda operação
                        // sobre os backups ao mesmo tempo.
                        enabled = state.backups.any { !it.locked } && state.deletingAllProgress == null,
                        onClick = { showDeleteAllConfirm = true }
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // AJUSTE (animação durante exclusão em lote): overlay de tela inteira
        // com scrim — mesmo padrão visual já usado para o menu "Duplicar" em
        // TravelsScreen.kt — centralizando o anel de progresso. O `clickable`
        // sem ação (em vez de ausente) absorve todo toque na tela enquanto a
        // operação está em andamento, impedindo qualquer ação conflitante
        // (restaurar/travar/excluir individual/excluir todos de novo) sem
        // precisar desabilitar cada botão da lista um a um.
        state.deletingAllProgress?.let { progress ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                contentAlignment = Alignment.Center
            ) {
                DeleteAllProgressRing(progress = progress)
            }
        }
    }

    // AJUSTE (Excluir todos os backups): confirmação obrigatória — informa
    // quantos backups serão excluídos e que backups travados são preservados;
    // o aviso de "não pode ser desfeita" vem do `warning` padrão do
    // AppDeleteDialog (mesmo texto usado em todo o app).
    if (showDeleteAllConfirm) {
        AppDeleteDialog(
            title = stringResource(R.string.cloud_delete_all_backups_title),
            intro = stringResource(R.string.cloud_delete_all_backups_intro, viewModel.unlockedBackupCount()),
            onConfirm = {
                showDeleteAllConfirm = false
                viewModel.deleteAllUnlocked()
            },
            onDismiss = { showDeleteAllConfirm = false }
        )
    }

    deleteTarget?.let { (fileId, label) ->
        AppDeleteDialog(
            title = stringResource(R.string.cloud_delete_backup_title),
            subtitle = label,
            onConfirm = {
                deleteTarget = null
                viewModel.delete(fileId)
            },
            onDismiss = { deleteTarget = null }
        )
    }

    // AJUSTE (restauração granular em nuvem): mesmo BackupSectionDialog do
    // Backup Local — "Selecionar tudo"/"Limpar seleção"/seleção individual das
    // 8 categorias, "Cancelar"/"Próximo" — antes de decidir o que restaurar.
    restoreSectionsTarget?.let { fileId ->
        BackupSectionDialog(
            title = stringResource(R.string.settings_import_dialog_title),
            subtitle = stringResource(R.string.settings_import_dialog_subtitle),
            confirmLabel = stringResource(R.string.settings_next),
            selected = pendingRestoreSections,
            available = pendingRestoreAvailable,
            showRequirements = true,
            onToggle = { section ->
                pendingRestoreSections = BackupSection.toggled(pendingRestoreSections, section, pendingRestoreAvailable)
            },
            onSelectAll = { pendingRestoreSections = pendingRestoreAvailable },
            onClearAll = { pendingRestoreSections = emptySet() },
            onDismiss = { restoreSectionsTarget = null },
            onConfirm = {
                restoreConfirmTarget = fileId to pendingRestoreSections
                restoreSectionsTarget = null
            }
        )
    }

    // AJUSTE (unificar restauração): mesma confirmação destrutiva que a antiga
    // "Restaurar Backup da Nuvem" já exibia antes de sobrescrever os dados —
    // preservada tal como estava, agora informando somente as categorias
    // selecionadas na etapa anterior.
    restoreConfirmTarget?.let { (fileId, sections) ->
        DestructiveRestoreConfirmDialog(
            categoryLabels = sections.map { stringResource(it.labelResId) },
            onConfirm = {
                restoreConfirmTarget = null
                settingsViewModel.restoreSelectedBackup(fileId, sections)
            },
            onDismiss = { restoreConfirmTarget = null }
        )
    }

    // AJUSTE (Rodada 12, auditoria B03): restaurar apagaria viagens do aparelho — pede confirmação.
    val tripRemovalPrompt by settingsViewModel.tripRemovalPrompt.collectAsStateWithLifecycle()
    tripRemovalPrompt?.let { pending ->
        TripRemovalConfirmDialog(
            trips = pending.trips,
            onConfirm = settingsViewModel::confirmTripRemoval,
            onDismiss = settingsViewModel::declineTripRemoval
        )
    }
}

@Composable
private fun BackupRow(
    label: String,
    sizeLabel: String,
    deviceModel: String?,
    origin: BackupOrigin?,
    locked: Boolean,
    // AJUSTE (indicador de restauração por card): antes um único Boolean global
    // acendia o loading em TODOS os cards — agora cada card só mostra o
    // indicador quando ELE é o backup sendo restaurado (comparação de fileId
    // feita no chamador). restoreEnabled desabilita a ação nos demais cards
    // enquanto qualquer restauração estiver em andamento, sem exibir spinner neles.
    isRestoringThis: Boolean,
    restoreEnabled: Boolean,
    onRestore: () -> Unit,
    onToggleLocked: () -> Unit,
    onDelete: () -> Unit
) {
    // AJUSTE (identificação visual de backup trancado): contorno adicional no
    // card inteiro, na mesma accent color (colorScheme.primary) já usada pelo
    // ícone de cadeado — nada hardcoded, background/shape/padding preservados.
    val borderColor = if (locked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (locked) BorderMedium else BorderThin
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(borderWidth, borderColor, ShapeM)
            .padding(horizontal = Space16, vertical = Space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space12)
    ) {
        Icon(
            imageVector = AppIcons.CloudUpload,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(Icon18)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = AppTextStyles.settingsLabel,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                // AJUSTE 12: appended to the same secondary line as the size — an
                // old backup with no stored device (deviceModel == null) simply
                // doesn't show one, exactly like an unavailable size above.
                text = if (deviceModel.isNullOrBlank()) sizeLabel else "$sizeLabel · $deviceModel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // AJUSTE (Identificação da origem dos backups): terceira linha,
            // "[ícone] Automático"/"Manual"/"Modo Viagem"/"Não identificada" —
            // nunca o texto "Origem: ...". Backups antigos (origin == null)
            // mostram "Não identificada", sem qualquer tentativa de inferência.
            Row(
                modifier = Modifier.padding(top = Space4),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space4)
            ) {
                Icon(
                    imageVector = origin.icon(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Icon14)
                )
                Text(
                    text = stringResource(origin.labelResId()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(ShapeSM)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = restoreEnabled,
                    onClick = onRestore
                )
                .padding(Space6),
            contentAlignment = Alignment.Center
        ) {
            if (isRestoringThis) {
                CircularProgressIndicator(
                    modifier = Modifier.size(Icon18),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    imageVector = AppIcons.Restore,
                    contentDescription = stringResource(R.string.cloud_restore),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Icon18)
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(ShapeSM)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleLocked
                )
                .padding(Space6),
            contentAlignment = Alignment.Center
        ) {
            // AJUSTE 2 (ícone do Lock): trocado de ❄️ (AcUnit) para 🔒 (Lock) — só o
            // símbolo visual; lógica, persistência e comportamento de retenção
            // do Lock não foram alterados.
            Icon(
                imageVector = AppIcons.Lock,
                contentDescription = stringResource(
                    if (locked) R.string.cloud_unlock_backup else R.string.cloud_lock_backup
                ),
                tint = if (locked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Icon18)
            )
        }
        Box(
            modifier = Modifier
                .clip(ShapeSM)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDelete
                )
                .padding(Space6),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Delete,
                contentDescription = stringResource(R.string.action_delete),
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(Icon18)
            )
        }
    }
}

// AJUSTE (Identificação da origem dos backups): ícones Material coerentes com
// o padrão já existente no app — null (backup antigo/property ausente) usa
// AppIcons.Info, nunca uma tentativa de inferir a origem real.
private fun BackupOrigin?.icon() = when (this) {
    BackupOrigin.AUTOMATIC -> AppIcons.Schedule
    BackupOrigin.MANUAL -> AppIcons.Person
    BackupOrigin.TRAVEL_MODE -> AppIcons.Luggage
    null -> AppIcons.Info
}

private fun BackupOrigin?.labelResId() = when (this) {
    BackupOrigin.AUTOMATIC -> R.string.cloud_backup_origin_automatic
    BackupOrigin.MANUAL -> R.string.cloud_backup_origin_manual
    BackupOrigin.TRAVEL_MODE -> R.string.cloud_backup_origin_travel_mode
    null -> R.string.cloud_backup_origin_unknown
}

/**
 * AJUSTE (animação durante exclusão em lote): anel de progresso circular
 * determinado — trilha de fundo sutil (`outlineVariant`) + arco de progresso
 * na cor de destaque atual do usuário (`colorScheme.primary`, nunca uma cor
 * fixa), ponta arredondada (`StrokeCap.Round`), começando às 12h
 * (`startAngle = -90f`) e avançando em sentido horário conforme [progress]
 * (0f..1f). A transição entre valores de [progress] é suavizada com a mesma
 * curva da referência do usuário (`cubic-bezier(0.16, 1, 0.3, 1)`), em vez de
 * um salto instantâneo a cada item processado do lote.
 */
@Composable
private fun DeleteAllProgressRing(progress: Float) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 900, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)),
        label = "deleteAllProgress"
    )
    Box(contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(72.dp)) {
            val strokeWidth = 6.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset(
                (size.width - diameter) / 2f,
                (size.height - diameter) / 2f
            )
            val arcSize = Size(diameter, diameter)
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}
