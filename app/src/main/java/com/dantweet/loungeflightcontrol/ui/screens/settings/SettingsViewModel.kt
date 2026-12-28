package com.dantweet.loungeflightcontrol.ui.screens.settings

import com.dantweet.loungeflightcontrol.data.backup.BackupPartiallyRestoredException
import com.dantweet.loungeflightcontrol.data.backup.TripRemovedByRestore
import android.app.PendingIntent
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.backup.BackupManager
import com.dantweet.loungeflightcontrol.data.backup.BackupSection
import com.dantweet.loungeflightcontrol.data.cloud.BackupOrigin
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupListResult
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupManager
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupPreferences
import com.dantweet.loungeflightcontrol.data.cloud.CloudSyncResult
import com.dantweet.loungeflightcontrol.data.cloud.GoogleAuthManager
import com.dantweet.loungeflightcontrol.data.cloud.SignInResult
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.PersonRepository
import com.dantweet.loungeflightcontrol.domain.model.AccentOption
import com.dantweet.loungeflightcontrol.notifications.AlarmReconciler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val nome: String = "",
    // null = segue o tema do sistema.
    val darkTheme: Boolean? = null,
    val accent: AccentOption = AccentOption.PETROLEUM,
    val appLanguage: String = "system",
    // AJUSTE (Idioma e Região): "AUTOMATIC" | "DMY" | "MDY" / "AUTOMATIC" | "H24" | "H12".
    val dateFormat: String = UserPreferences.DEFAULT_DATE_FORMAT,
    val timeFormat: String = UserPreferences.DEFAULT_TIME_FORMAT
)

data class CloudBackupUiState(
    val email: String = "",
    val lastBackupAt: Long = 0L,
    val pendingBackup: Boolean = false,
    val lastError: String = "",
    /** Each button drives its own flag — never both at once from a single action,
     *  but each one only reflects *its own* operation, not the other's. */
    val backupBusy: Boolean = false,
    // AJUSTE (indicador de restauração por card): identifica QUAL backup está
    // sendo restaurado — antes era um Boolean global, que acendia o loading em
    // todos os cards de "Gerenciar Backups em Nuvem" ao mesmo tempo.
    val restoringFileId: String? = null,
    val autoBackupEnabled: Boolean = true,
    // AJUSTE 2 (Backup automático no Modo Viagem)
    val travelModeBackupEnabled: Boolean = true
) {
    val isSignedIn: Boolean get() = email.isNotBlank()
    val restoreBusy: Boolean get() = restoringFileId != null
    val busy: Boolean get() = backupBusy || restoreBusy
}

private enum class CloudAction { BACKUP, RESTORE }

/** AJUSTE (Rodada 12, auditoria B03): restauração da nuvem aguardando confirmação das viagens a apagar. */
data class PendingTripRemoval(
    val trips: List<TripRemovedByRestore>,
    val fileId: String,
    val sections: Set<BackupSection>
)

private sealed interface PendingConsentAction {
    data object Backup : PendingConsentAction
    data class Restore(val fileId: String, val sections: Set<BackupSection>) : PendingConsentAction
    // AJUSTE (verificação de backup em todos os pontos de primeiro login):
    // consent needed for the post-first-login listing itself (see
    // checkForBackupAfterFirstLogin), distinct from Backup/Restore above.
    data object ListBackups : PendingConsentAction
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val backupManager: BackupManager,
    private val authManager: GoogleAuthManager,
    private val cloudBackupManager: CloudBackupManager,
    private val alarmReconciler: AlarmReconciler,
    private val cloudPrefs: CloudBackupPreferences,
    private val personRepository: PersonRepository
) : ViewModel() {

    private val _recreateEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val recreateEvent: SharedFlow<Unit> = _recreateEvent.asSharedFlow()

    // ── Cloud backup ─────────────────────────────────────────────

    private val _backupBusy = MutableStateFlow(false)
    private val _restoringFileId = MutableStateFlow<String?>(null)
    private var pendingConsentAction: PendingConsentAction? = null

    private val _consentEvent = MutableSharedFlow<PendingIntent>(extraBufferCapacity = 1)
    val consentEvent: SharedFlow<PendingIntent> = _consentEvent.asSharedFlow()

    // AJUSTE (verificação de backup em todos os pontos de primeiro login):
    // non-null = a backup was found right after the FIRST successful Google
    // sign-in from this screen, and the "Sim"/"Não" question (same message
    // already used by the onboarding flow) should be shown — same mechanism
    // as OnboardingViewModel.BackupCheckState.Found, just scoped to this
    // ViewModel since BackupCloudScreen isn't part of the onboarding flow.
    private val _backupRestorePrompt = MutableStateFlow<String?>(null)
    val backupRestorePrompt: StateFlow<String?> = _backupRestorePrompt.asStateFlow()

    // AJUSTE (Rodada 12, auditoria B03): não nulo = a restauração da nuvem apagaria viagens locais.
    private val _tripRemovalPrompt = MutableStateFlow<PendingTripRemoval?>(null)
    val tripRemovalPrompt: StateFlow<PendingTripRemoval?> = _tripRemovalPrompt.asStateFlow()

    // Ids com alarme antes da restauração em curso (AJUSTE Rodada 12, auditoria B16).
    private var alarmIdsBeforeRestore: AlarmReconciler.ScheduledIds? = null

    fun confirmTripRemoval() {
        val pending = _tripRemovalPrompt.value ?: return
        _tripRemovalPrompt.value = null
        restoreSelectedBackup(pending.fileId, pending.sections, confirmedTripRemoval = true)
    }

    fun declineTripRemoval() {
        _tripRemovalPrompt.value = null
        viewModelScope.launch { _cloudMessage.emit(R.string.restore_trip_removal_cancelled) }
    }

    private val _cloudMessage = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val cloudMessage: SharedFlow<Int> = _cloudMessage.asSharedFlow()

    // Pre-combined so the top-level combine() below stays within the 5-flow typed overload.
    private val cloudBusyFlow = combine(_backupBusy, _restoringFileId) { backupBusy, restoringFileId -> backupBusy to restoringFileId }
    private val cloudExtraFlow = combine(
        cloudBusyFlow,
        cloudPrefs.autoBackupEnabled,
        cloudPrefs.travelModeBackupEnabled
    ) { busy, enabled, travelModeEnabled -> Triple(busy.first, busy.second, enabled to travelModeEnabled) }

    val cloudState: StateFlow<CloudBackupUiState> = combine(
        cloudPrefs.signedInEmail,
        cloudPrefs.lastBackupAt,
        cloudPrefs.pendingBackup,
        cloudPrefs.lastError,
        cloudExtraFlow
    ) { email, lastAt, pending, error, (backupBusy, restoringFileId, enabledPair) ->
        val (autoBackupEnabled, travelModeBackupEnabled) = enabledPair
        CloudBackupUiState(email, lastAt, pending, error, backupBusy, restoringFileId, autoBackupEnabled, travelModeBackupEnabled)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CloudBackupUiState()
    )

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch { cloudPrefs.setAutoBackupEnabled(enabled) }
    }

    fun setTravelModeBackupEnabled(enabled: Boolean) {
        viewModelScope.launch { cloudPrefs.setTravelModeBackupEnabled(enabled) }
    }

    fun signIn(activityContext: Context) {
        viewModelScope.launch {
            // AJUSTE (verificação de backup em todos os pontos de primeiro login):
            // captured BEFORE signing in — "primeiro login" é a transição de
            // não-conectado para conectado; reconectar depois de um Sair da
            // Conta Google conta como um novo primeiro login (mesma regra do
            // onboarding), mas só abrir esta tela já conectado nunca repete a
            // verificação, pois signIn() não é chamado nesse caso.
            val wasSignedIn = cloudPrefs.signedInEmail.first().isNotBlank()
            when (val result = authManager.signIn(activityContext)) {
                is SignInResult.Success -> {
                    _cloudMessage.emit(R.string.cloud_login_success)
                    if (!wasSignedIn) checkForBackupAfterFirstLogin()
                }
                is SignInResult.Cancelled -> _cloudMessage.emit(R.string.cloud_login_cancelled)
                is SignInResult.NoAccount -> _cloudMessage.emit(R.string.google_no_account)
                is SignInResult.Error -> _cloudMessage.emit(R.string.cloud_login_error)
            }
        }
    }

    /**
     * AJUSTE (verificação de backup em todos os pontos de primeiro login):
     * same listing CloudBackupManager/ManageCloudBackupsViewModel already use
     * — never a parallel Drive query. No backup, offline or a listing error
     * simply leaves [_backupRestorePrompt] unset — no message, no error, the
     * Configurações flow just continues normally (section 4/7 do prompt).
     */
    private suspend fun checkForBackupAfterFirstLogin() {
        when (val result = cloudBackupManager.listAvailableBackups()) {
            is CloudBackupListResult.Success -> {
                result.backups.firstOrNull()?.let { _backupRestorePrompt.value = it.fileId }
            }
            is CloudBackupListResult.NeedsConsent -> {
                pendingConsentAction = PendingConsentAction.ListBackups
                _consentEvent.emit(result.pendingIntent)
            }
            is CloudBackupListResult.NotSignedIn,
            is CloudBackupListResult.Offline,
            is CloudBackupListResult.Error -> Unit
        }
    }

    /** "Sim" on the backup-found prompt — restores the most recent backup via
     *  the exact same [restoreSelectedBackup] any other restore already uses. */
    fun confirmBackupRestore() {
        val fileId = _backupRestorePrompt.value ?: return
        _backupRestorePrompt.value = null
        restoreSelectedBackup(fileId)
    }

    /** "Não" on the backup-found prompt — no restoration, no data change. */
    fun declineBackupRestore() {
        _backupRestorePrompt.value = null
    }

    fun signOut() {
        viewModelScope.launch {
            authManager.signOut()
            _cloudMessage.emit(R.string.cloud_logout_success)
        }
    }

    /** True while either a backup or a restore is running — the two are still
     *  mutually exclusive (same as before this fix), only the *displayed*
     *  busy state is now tracked per-button via [_backupBusy]/[_restoringFileId]. */
    private fun anyCloudOpBusy() = _backupBusy.value || _restoringFileId.value != null

    fun backupToCloud() {
        if (anyCloudOpBusy()) return
        viewModelScope.launch {
            _backupBusy.update { true }
            try {
                handleSyncResult(cloudBackupManager.backupNow(BackupOrigin.MANUAL), CloudAction.BACKUP)
            } finally {
                _backupBusy.update { false }
            }
        }
    }

    /**
     * AJUSTE (unificar restauração): restaura um backup específico — o fileId
     * já vem escolhido pelo usuário na tela "Gerenciar backups em nuvem"
     * (cada backup tem sua própria ação Restaurar), então não há mais picker
     * nem listagem prévia aqui; o mecanismo de restauração em si
     * (cloudBackupManager.restoreBackup) é exatamente o mesmo de antes.
     *
     * AJUSTE (restauração granular em nuvem): [sections] chega da mesma tela
     * de seleção de categorias já usada pelo Backup Local — o parâmetro já
     * existia em CloudBackupManager.restoreBackup (default = todas), só não
     * era exposto por aqui ainda.
     */
    fun restoreSelectedBackup(
        fileId: String,
        sections: Set<BackupSection> = BackupSection.entries.toSet(),
        confirmedTripRemoval: Boolean = false
    ) {
        if (anyCloudOpBusy()) return
        viewModelScope.launch {
            _restoringFileId.update { fileId }
            try {
                alarmIdsBeforeRestore = alarmReconciler.snapshotIds()
                handleSyncResult(
                    cloudBackupManager.restoreBackup(fileId, sections, confirmedTripRemoval),
                    CloudAction.RESTORE, fileId, sections
                )
            } finally {
                _restoringFileId.update { null }
            }
        }
    }

    /** Called by the UI after the Drive consent screen returns RESULT_OK. */
    fun onConsentGranted() {
        when (val action = pendingConsentAction) {
            PendingConsentAction.Backup -> backupToCloud()
            is PendingConsentAction.Restore -> restoreSelectedBackup(action.fileId, action.sections)
            PendingConsentAction.ListBackups -> viewModelScope.launch { checkForBackupAfterFirstLogin() }
            null -> Unit
        }
        pendingConsentAction = null
    }

    private suspend fun handleSyncResult(
        result: CloudSyncResult,
        action: CloudAction,
        restoreFileId: String? = null,
        restoreSections: Set<BackupSection> = BackupSection.entries.toSet()
    ) {
        when (result) {
            is CloudSyncResult.Success -> {
                // A restore inserts flights/trips straight into Room, bypassing the
                // save/edit flow where alarms are normally (re)scheduled — without this,
                // restored items would have no alarms until the next app open/boot/periodic run.
                if (action == CloudAction.RESTORE) reconcileAlarmsAfterRestore()
                _cloudMessage.emit(
                    if (action == CloudAction.BACKUP) R.string.cloud_backup_success
                    else R.string.cloud_restore_success
                )
            }
            is CloudSyncResult.NeedsConsent -> {
                pendingConsentAction = if (action == CloudAction.BACKUP) {
                    PendingConsentAction.Backup
                } else {
                    PendingConsentAction.Restore(restoreFileId ?: "", restoreSections)
                }
                _consentEvent.emit(result.pendingIntent)
            }
            is CloudSyncResult.NotSignedIn -> _cloudMessage.emit(R.string.cloud_not_signed_in)
            is CloudSyncResult.Offline -> _cloudMessage.emit(R.string.cloud_offline)
            is CloudSyncResult.NoBackupFound -> _cloudMessage.emit(R.string.cloud_no_backup)
            is CloudSyncResult.Error -> _cloudMessage.emit(
                if (action == CloudAction.BACKUP) R.string.cloud_backup_error
                else R.string.cloud_restore_error
            )
            is CloudSyncResult.TripRemovalNeeded -> _tripRemovalPrompt.value =
                PendingTripRemoval(result.trips, restoreFileId.orEmpty(), restoreSections)
            is CloudSyncResult.PartiallyRestored -> {
                reconcileAlarmsAfterRestore()
                _cloudMessage.emit(R.string.backup_restore_partial)
            }
        }
    }

    private suspend fun reconcileAlarmsAfterRestore() {
        val before = alarmIdsBeforeRestore
        alarmIdsBeforeRestore = null
        if (before != null) alarmReconciler.reconcileAfterRestore(before) else alarmReconciler.rescheduleAll()
    }

    // Pre-combined so the top-level combine() below stays within the 5-flow typed overload.
    private val dateTimeFormatFlow = combine(userPreferences.dateFormat, userPreferences.timeFormat) { df, tf -> df to tf }

    val uiState: StateFlow<SettingsUiState> = combine(
        userPreferences.nomeUsuario,
        userPreferences.themeDark,
        userPreferences.accentColor,
        userPreferences.appLanguage,
        combine(userPreferences.themePreferenceSet, dateTimeFormatFlow) { preferenceSet, dateTime -> preferenceSet to dateTime }
    ) { nome, dark, accentHex, language, (preferenceSet, dateTime) ->
        val (dateFormat, timeFormat) = dateTime
        SettingsUiState(
            nome = nome,
            // Mesma resolução do RootViewModel: 1ª execução (preferência nunca
            // escolhida) exibe "Escuro" selecionado, refletindo o tema que o app
            // de fato aplica, em vez de sugerir falsamente "Seguir o sistema".
            darkTheme = if (preferenceSet) dark else true,
            accent = AccentOption.fromHex(accentHex),
            appLanguage = language,
            dateFormat = dateFormat,
            timeFormat = timeFormat
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setNome(value: String) {
        val nome = value.trim()
        viewModelScope.launch {
            userPreferences.setNomeUsuario(nome)
            // AJUSTE (Viajantes + Cadastro Global de Pessoas): propaga para a pessoa-proprietário
            // (id fixo, nome padronizado) e para o viajante-proprietário de TODAS as viagens
            // de uma vez, via isOwner (nunca por nome) — as demais pessoas e viajantes nunca
            // são tocados por esta chamada.
            personRepository.syncOwnerName(nome)
        }
    }

    fun setDarkTheme(value: Boolean?) {
        viewModelScope.launch { userPreferences.setThemeDark(value) }
    }

    fun setAccent(option: AccentOption) {
        viewModelScope.launch { userPreferences.setAccentColor(option.hex) }
    }

    fun setAppLanguage(language: String) {
        viewModelScope.launch {
            userPreferences.setAppLanguage(language)
            _recreateEvent.emit(Unit)
        }
    }

    fun setDateFormat(value: String) {
        viewModelScope.launch { userPreferences.setDateFormat(value) }
    }

    fun setTimeFormat(value: String) {
        viewModelScope.launch { userPreferences.setTimeFormat(value) }
    }

    suspend fun exportJson(sections: Set<BackupSection> = BackupSection.entries.toSet()): String =
        backupManager.exportToJson(sections)

    /** Categorias que o arquivo contém (a importação só oferece essas) — não altera nada. */
    suspend fun inspectBackup(content: String): Result<Set<BackupSection>> = backupManager.inspect(content)

    /** Idem para um backup da nuvem; nulo = não foi possível ler (offline, sem consentimento...). */
    suspend fun inspectCloudBackup(fileId: String): Set<BackupSection>? = cloudBackupManager.inspectBackup(fileId)

    suspend fun importBackup(
        content: String,
        sections: Set<BackupSection> = BackupSection.entries.toSet(),
        confirmedTripRemoval: Boolean = false
    ): Result<Unit> {
        // Mesmo mecanismo da restauração em nuvem: enquanto a importação grava no banco, as mudanças
        // não disparam o gatilho do backup automático (nunca um backup de dados parcialmente restaurados).
        cloudBackupManager.suppressAutoBackup.set(true)
        return try {
            val before = alarmReconciler.snapshotIds()
            backupManager.importFromJson(content, sections, confirmedTripRemoval).also { result ->
                // Same reasoning as the cloud restore path: imported flights/trips bypass the
                // save/edit flow, so alarms must be reconciled explicitly after the import.
                // AJUSTE (Rodada 12, auditorias B06/B16): também na restauração parcial (o banco já
                // foi trocado), cancelando os alarmes de voos/viagens que deixaram de existir.
                if (result.isSuccess || result.exceptionOrNull() is BackupPartiallyRestoredException) {
                    alarmReconciler.reconcileAfterRestore(before)
                }
            }
        } finally {
            cloudBackupManager.suppressAutoBackup.set(false)
        }
    }
}
