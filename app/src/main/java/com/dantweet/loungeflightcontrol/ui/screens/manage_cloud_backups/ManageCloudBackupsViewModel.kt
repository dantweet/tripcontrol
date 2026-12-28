package com.dantweet.loungeflightcontrol.ui.screens.manage_cloud_backups

import android.app.PendingIntent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupEntry
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupListResult
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupManager
import com.dantweet.loungeflightcontrol.data.cloud.CloudSyncResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ManageCloudBackupsUiState(
    val backups: List<CloudBackupEntry> = emptyList(),
    val loading: Boolean = true,
    // AJUSTE (animação durante exclusão em lote): null quando nenhuma exclusão
    // em lote está em andamento; enquanto em andamento, a fração (0f..1f) já
    // processada do total desta operação — usada só para animar o anel de
    // progresso, nunca a lógica de exclusão em si.
    val deletingAllProgress: Float? = null
)

private sealed interface PendingConsentAction {
    data object List : PendingConsentAction
    data class Delete(val fileId: String) : PendingConsentAction
    data class Lock(val fileId: String, val locked: Boolean) : PendingConsentAction
    // AJUSTE (Excluir todos os backups): guarda os fileIds ainda não excluídos
    // e o total original da operação (para a % do anel de progresso continuar
    // correta ao retomar) — se o consentimento do Drive for pedido no meio do
    // laço, retomamos exatamente de onde parou em vez de recomeçar do zero.
    data class DeleteAll(val remainingFileIds: kotlin.collections.List<String>, val total: Int) : PendingConsentAction
}

/**
 * Lists, locks/unlocks and deletes cloud backup files — reuses
 * [CloudBackupManager] exactly as the existing backup/restore flow does (same
 * [CloudBackupEntry] model, same `listAvailableBackups()`), so this screen
 * always reflects the same set of files the automatic retention limit in
 * DriveBackupService applies to. A locked backup is excluded from that
 * automatic limit (see DriveBackupService.pruneOldBackups) but can still be
 * deleted manually here at any time.
 */
@HiltViewModel
class ManageCloudBackupsViewModel @Inject constructor(
    private val cloudBackupManager: CloudBackupManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ManageCloudBackupsUiState())
    val uiState: StateFlow<ManageCloudBackupsUiState> = _uiState.asStateFlow()

    private val _message = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val message: SharedFlow<Int> = _message.asSharedFlow()

    private val _consentEvent = MutableSharedFlow<PendingIntent>(extraBufferCapacity = 1)
    val consentEvent: SharedFlow<PendingIntent> = _consentEvent.asSharedFlow()

    private var pendingConsentAction: PendingConsentAction? = null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            when (val result = cloudBackupManager.listAvailableBackups()) {
                is CloudBackupListResult.Success -> _uiState.update { it.copy(backups = result.backups, loading = false) }
                is CloudBackupListResult.NeedsConsent -> {
                    pendingConsentAction = PendingConsentAction.List
                    _uiState.update { it.copy(loading = false) }
                    _consentEvent.emit(result.pendingIntent)
                }
                is CloudBackupListResult.NotSignedIn -> {
                    _uiState.update { it.copy(loading = false) }
                    _message.emit(R.string.cloud_not_signed_in)
                }
                is CloudBackupListResult.Offline -> {
                    _uiState.update { it.copy(loading = false) }
                    _message.emit(R.string.cloud_offline)
                }
                is CloudBackupListResult.Error -> {
                    _uiState.update { it.copy(loading = false) }
                    _message.emit(R.string.cloud_restore_error)
                }
            }
        }
    }

    /** AJUSTE (bloqueio de exclusão individual de backup travado): chamado pela
     *  tela quando o usuário toca em excluir um backup que está travado — a
     *  exclusão nunca chega a ser oferecida; só informa como desbloquear. */
    fun notifyDeleteBlockedByLock() {
        viewModelScope.launch { _message.emit(R.string.cloud_delete_blocked_locked) }
    }

    /** Deletes immediately — no confirmation dialog, the tap itself is the confirmation. */
    fun delete(fileId: String) {
        viewModelScope.launch {
            when (val result = cloudBackupManager.deleteBackup(fileId)) {
                is CloudSyncResult.Success -> load()
                is CloudSyncResult.NeedsConsent -> {
                    pendingConsentAction = PendingConsentAction.Delete(fileId)
                    _consentEvent.emit(result.pendingIntent)
                }
                is CloudSyncResult.NotSignedIn -> _message.emit(R.string.cloud_not_signed_in)
                is CloudSyncResult.Offline -> _message.emit(R.string.cloud_offline)
                is CloudSyncResult.Error -> _message.emit(R.string.cloud_manage_delete_error)
                is CloudSyncResult.NoBackupFound, is CloudSyncResult.TripRemovalNeeded, is CloudSyncResult.PartiallyRestored -> Unit
            }
        }
    }

    /** AJUSTE (Lock de backup): protege/desprotege contra exclusão automática —
     *  não exige confirmação, mesmo padrão imediato de [delete]. */
    fun setLocked(fileId: String, locked: Boolean) {
        viewModelScope.launch {
            when (val result = cloudBackupManager.setLocked(fileId, locked)) {
                is CloudSyncResult.Success -> load()
                is CloudSyncResult.NeedsConsent -> {
                    pendingConsentAction = PendingConsentAction.Lock(fileId, locked)
                    _consentEvent.emit(result.pendingIntent)
                }
                is CloudSyncResult.NotSignedIn -> _message.emit(R.string.cloud_not_signed_in)
                is CloudSyncResult.Offline -> _message.emit(R.string.cloud_offline)
                is CloudSyncResult.Error -> _message.emit(R.string.cloud_manage_lock_error)
                is CloudSyncResult.NoBackupFound, is CloudSyncResult.TripRemovalNeeded, is CloudSyncResult.PartiallyRestored -> Unit
            }
        }
    }

    /** Called by the screen after the Drive consent screen returns RESULT_OK. */
    fun onConsentGranted() {
        when (val action = pendingConsentAction) {
            PendingConsentAction.List -> load()
            is PendingConsentAction.Delete -> delete(action.fileId)
            is PendingConsentAction.Lock -> setLocked(action.fileId, action.locked)
            is PendingConsentAction.DeleteAll -> viewModelScope.launch { deleteAllFrom(action.remainingFileIds, action.total) }
            null -> Unit
        }
        pendingConsentAction = null
    }

    /** AJUSTE (Excluir todos os backups): quantos backups NÃO travados existem
     *  hoje — usado pela tela para montar a mensagem de confirmação e para
     *  desabilitar o botão quando não há nada elegível para excluir. */
    fun unlockedBackupCount(): Int = _uiState.value.backups.count { !it.locked }

    /** Exclui, em sequência, todos os backups não travados da lista atual.
     *  Backups travados nunca entram em [ids] — permanecem intactos no Drive,
     *  sem qualquer alteração de metadados ou destravamento temporário. */
    fun deleteAllUnlocked() {
        val ids = _uiState.value.backups.filter { !it.locked }.map { it.fileId }
        if (ids.isEmpty()) return
        viewModelScope.launch { deleteAllFrom(ids, ids.size) }
    }

    /** Reaproveita [CloudBackupManager.deleteBackup] — a mesma chamada usada
     *  por [delete] — um fileId por vez. Erros pontuais de um item não
     *  interrompem o restante do lote; só NeedsConsent/Offline/NotSignedIn
     *  pausam a operação (retomável via [onConsentGranted] para o caso de
     *  consentimento). Ao final, recarrega a lista uma única vez, garantindo
     *  que a UI sempre reflita o estado real do Google Drive.
     *
     *  AJUSTE (animação durante exclusão em lote): [ManageCloudBackupsUiState.deletingAllProgress]
     *  é atualizado a cada item processado (excluído ou pulado por erro
     *  pontual) — puramente visual, não influencia esta lógica de exclusão.
     *  Volta a `null` sempre que a operação termina ou pausa (sucesso, erro
     *  fatal ou aguardando consentimento), nunca deixando o anel "preso". */
    private suspend fun deleteAllFrom(fileIds: List<String>, total: Int) {
        var remaining = fileIds
        _uiState.update { it.copy(deletingAllProgress = (total - remaining.size).toFloat() / total) }
        while (remaining.isNotEmpty()) {
            val fileId = remaining.first()
            when (val result = cloudBackupManager.deleteBackup(fileId)) {
                is CloudSyncResult.Success, is CloudSyncResult.NoBackupFound, is CloudSyncResult.Error,
                is CloudSyncResult.TripRemovalNeeded, is CloudSyncResult.PartiallyRestored -> {
                    remaining = remaining.drop(1)
                    _uiState.update { it.copy(deletingAllProgress = (total - remaining.size).toFloat() / total) }
                }
                is CloudSyncResult.NeedsConsent -> {
                    pendingConsentAction = PendingConsentAction.DeleteAll(remaining, total)
                    _uiState.update { it.copy(deletingAllProgress = null) }
                    _consentEvent.emit(result.pendingIntent)
                    return
                }
                is CloudSyncResult.NotSignedIn -> {
                    _uiState.update { it.copy(deletingAllProgress = null) }
                    _message.emit(R.string.cloud_not_signed_in)
                    return
                }
                is CloudSyncResult.Offline -> {
                    _uiState.update { it.copy(deletingAllProgress = null) }
                    _message.emit(R.string.cloud_offline)
                    return
                }
            }
        }
        _uiState.update { it.copy(deletingAllProgress = null) }
        load()
        _message.emit(R.string.cloud_delete_all_backups_success)
    }
}
