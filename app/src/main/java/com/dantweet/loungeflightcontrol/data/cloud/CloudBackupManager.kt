package com.dantweet.loungeflightcontrol.data.cloud

import com.dantweet.loungeflightcontrol.data.backup.BackupPartiallyRestoredException
import com.dantweet.loungeflightcontrol.data.backup.TripRemovalNotConfirmedException
import com.dantweet.loungeflightcontrol.data.backup.TripRemovedByRestore
import android.app.PendingIntent
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.dantweet.loungeflightcontrol.data.backup.BackupManager
import com.dantweet.loungeflightcontrol.data.backup.BackupSection
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AJUSTE (Identificação da origem dos backups): which flow triggered a given
 * cloud backup — determined at the exact moment the backup is dispatched
 * (never inferred afterward from timing/filename/content) and persisted as a
 * Google Drive custom file property, same mechanism already used for
 * [DriveBackupFile.deviceModel]/[DriveBackupFile.locked]. Stored by [name], so
 * never rename an existing entry.
 */
enum class BackupOrigin { AUTOMATIC, MANUAL, TRAVEL_MODE }

/**
 * AJUSTE (Rodada 12, auditoria S09): categorias fechadas de erro — o que vai para o log e para
 * `lastError`. Nunca a mensagem da exceção, que pode conter trecho do arquivo ou da resposta.
 */
object CloudErrorCategory {
    const val OFFLINE = "sem rede"
    const val AUTH = "sem permissão"
    const val INVALID_FILE = "arquivo inválido"
    const val SERVER = "falha no servidor"
    const val UNKNOWN = "falha"

    fun of(e: Throwable): String = when (e) {
        is java.net.UnknownHostException, is java.net.SocketTimeoutException,
        is java.net.ConnectException, is java.net.NoRouteToHostException -> OFFLINE
        is com.dantweet.loungeflightcontrol.data.backup.InvalidBackupException,
        is com.dantweet.loungeflightcontrol.data.backup.NewerBackupVersionException,
        is com.dantweet.loungeflightcontrol.data.backup.BackupFileIo.BackupTooLargeException,
        is kotlinx.serialization.SerializationException, is org.json.JSONException -> INVALID_FILE
        is IllegalStateException -> if (e.message.orEmpty().contains("HTTP 401") || e.message.orEmpty().contains("HTTP 403")) AUTH else SERVER
        is java.io.IOException -> OFFLINE
        else -> UNKNOWN
    }
}

sealed interface CloudSyncResult {
    data object Success : CloudSyncResult
    data object NotSignedIn : CloudSyncResult
    data object Offline : CloudSyncResult
    data object NoBackupFound : CloudSyncResult
    data class NeedsConsent(val pendingIntent: PendingIntent) : CloudSyncResult
    data class Error(val message: String) : CloudSyncResult
    // AJUSTE (Rodada 12, auditoria B03): restaurar apagaria estas viagens locais — nada foi gravado.
    data class TripRemovalNeeded(val trips: List<TripRemovedByRestore>) : CloudSyncResult
    // AJUSTE (Rodada 12, auditoria B06): banco restaurado, mas parte das etapas finais falhou.
    data class PartiallyRestored(val failedSteps: List<String>) : CloudSyncResult
}

/** One entry in the cloud backup history, ready for display. */
data class CloudBackupEntry(
    val fileId: String,
    val timestampMillis: Long,
    // AJUSTE (tamanho do backup): real size Drive reports for this file, in
    // bytes; null when Drive didn't provide one — never estimated/guessed.
    val sizeBytes: Long? = null,
    // AJUSTE 12: which device created this backup ("Manufacturer Model"),
    // read from the Drive file's custom properties (see DriveBackupService) —
    // null for backups created before this ajuste, simply not shown then.
    val deviceModel: String? = null,
    // AJUSTE (Lock de backup): true = protegido contra exclusão automática
    // pelo ciclo de retenção (ver DriveBackupService.pruneOldBackups).
    val locked: Boolean = false,
    // AJUSTE (Identificação da origem dos backups): null = backup criado antes
    // desta ajuste (ou cuja property não pôde ser lida) — exibido na UI como
    // "Não identificada", nunca inferido por outro meio.
    val origin: BackupOrigin? = null
)

sealed interface CloudBackupListResult {
    data class Success(val backups: List<CloudBackupEntry>) : CloudBackupListResult
    data object NotSignedIn : CloudBackupListResult
    data object Offline : CloudBackupListResult
    data class NeedsConsent(val pendingIntent: PendingIntent) : CloudBackupListResult
    data class Error(val message: String) : CloudBackupListResult
}

/**
 * Orchestrates cloud backup/restore. Reuses the local backup pipeline verbatim:
 * exportToJson()/importFromJson() from [BackupManager] — no separate format.
 */
@Singleton
class CloudBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupManager: BackupManager,
    private val authManager: GoogleAuthManager,
    private val drive: DriveBackupService,
    private val prefs: CloudBackupPreferences
) {
    private val uploadMutex = Mutex()

    /** Set while a cloud restore is importing, so auto-backup skips its own echo. */
    val suppressAutoBackup = AtomicBoolean(false)

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Exports the full backup JSON (same flow as local backup) and uploads it to
     * the Drive App Data Folder, replacing any existing file. Serialized by a
     * mutex — concurrent calls coalesce into sequential uploads.
     */
    suspend fun backupNow(origin: BackupOrigin): CloudSyncResult = uploadMutex.withLock {
        if (prefs.signedInEmail.first().isBlank()) {
            Log.d(TAG, "backupNow skipped: not signed in")
            return CloudSyncResult.NotSignedIn
        }
        if (!isOnline()) {
            Log.i(TAG, "backupNow deferred: offline — marking pending")
            prefs.setPendingBackup(true)
            return CloudSyncResult.Offline
        }
        when (val auth = authManager.getAccessToken()) {
            is AuthTokenResult.NeedsConsent -> {
                Log.i(TAG, "backupNow deferred: Drive consent required")
                prefs.setPendingBackup(true)
                CloudSyncResult.NeedsConsent(auth.pendingIntent)
            }
            is AuthTokenResult.Error -> {
                Log.w(TAG, "backupNow failed: ${CloudErrorCategory.AUTH}")
                prefs.setPendingBackup(true)
                prefs.setLastError(CloudErrorCategory.AUTH)
                CloudSyncResult.Error(CloudErrorCategory.AUTH)
            }
            is AuthTokenResult.Token -> {
                // Guard: never let an empty local snapshot (e.g. right after a fresh
                // install re-seeds default lounges/programs/airlines, before the user
                // re-enters anything) overwrite a remote backup that already holds
                // real user data.
                if (!backupManager.hasUserData()) {
                    // AJUSTE (Rodada 12, auditoria B19): falha ao listar é erro — nunca "não há
                    // backup remoto" (o que deixaria um retrato vazio sobrescrever a nuvem).
                    val remoteBackups = runCatching { drive.listBackups(auth.accessToken) }.getOrElse { e ->
                        Log.w(TAG, "backupNow: listagem falhou (${e.javaClass.simpleName})")
                        prefs.setPendingBackup(true)
                        return CloudSyncResult.Error("list failed")
                    }
                    if (remoteBackups.isNotEmpty()) {
                        Log.i(TAG, "backupNow skipped: local data is empty and a remote backup already exists — not overwriting")
                        return CloudSyncResult.Success
                    }
                }
                // AJUSTE (Rodada 12, auditoria B05): revisão lida ANTES da captura; uma alteração
                // feita durante o envio sobe a revisão e mantém o backup pendente.
                val capturedRevision = prefs.changeRevision.first()
                runCatching {
                    val json = backupManager.exportToJson()
                    drive.uploadNewBackup(auth.accessToken, json, origin)
                }.fold(
                    onSuccess = {
                        prefs.setLastBackupAt(System.currentTimeMillis())
                        prefs.markUploaded(capturedRevision)
                        prefs.setLastError("")
                        Log.i(TAG, "backupNow: upload complete")
                        CloudSyncResult.Success
                    },
                    onFailure = { e ->
                        // AJUSTE (Rodada 12, auditoria S09): só a categoria e a classe do erro, nunca a
                        // mensagem (pode carregar trecho do conteúdo).
                        val category = CloudErrorCategory.of(e)
                        Log.w(TAG, "backupNow failed: $category (${e.javaClass.simpleName})")
                        prefs.setPendingBackup(true)
                        prefs.setLastError(category)
                        CloudSyncResult.Error(category)
                    }
                )
            }
        }
    }

    /**
     * Lists the available cloud backups (most recent first) so the UI can let the
     * user pick which one to restore, instead of always applying the latest.
     */
    suspend fun listAvailableBackups(): CloudBackupListResult {
        if (prefs.signedInEmail.first().isBlank()) return CloudBackupListResult.NotSignedIn
        if (!isOnline()) return CloudBackupListResult.Offline
        return when (val auth = authManager.getAccessToken()) {
            is AuthTokenResult.NeedsConsent -> CloudBackupListResult.NeedsConsent(auth.pendingIntent)
            is AuthTokenResult.Error -> CloudBackupListResult.Error(CloudErrorCategory.AUTH)
            is AuthTokenResult.Token -> runCatching { drive.listBackups(auth.accessToken) }.fold(
                onSuccess = { files ->
                    val entries = files.mapNotNull { it.toEntry() }.sortedByDescending { it.timestampMillis }
                    CloudBackupListResult.Success(entries)
                },
                onFailure = { e ->
                    Log.w(TAG, "listAvailableBackups failed: ${CloudErrorCategory.of(e)} (${e.javaClass.simpleName})")
                    CloudBackupListResult.Error(CloudErrorCategory.of(e))
                }
            )
        }
    }

    /**
     * Downloads the chosen backup file and applies it through the existing local
     * restore pipeline (importFromJson, atomic transaction). [sections] defaults
     * to every section (today's behavior, unchanged) — the parameter exists so a
     * future UI can offer partial cloud restore through the same call, without
     * needing a second code path.
     */
    suspend fun restoreBackup(
        fileId: String,
        sections: Set<BackupSection> = BackupSection.entries.toSet(),
        confirmedTripRemoval: Boolean = false
    ): CloudSyncResult {
        if (prefs.signedInEmail.first().isBlank()) return CloudSyncResult.NotSignedIn
        if (!isOnline()) return CloudSyncResult.Offline
        return when (val auth = authManager.getAccessToken()) {
            is AuthTokenResult.NeedsConsent -> CloudSyncResult.NeedsConsent(auth.pendingIntent)
            is AuthTokenResult.Error -> CloudSyncResult.Error(CloudErrorCategory.AUTH)
            is AuthTokenResult.Token -> {
                val content = runCatching { drive.downloadBackup(auth.accessToken, fileId) }
                    .getOrElse { e ->
                        Log.w(TAG, "restore download failed: ${CloudErrorCategory.of(e)} (${e.javaClass.simpleName})")
                        return CloudSyncResult.Error(CloudErrorCategory.of(e))
                    }
                suppressAutoBackup.set(true)
                try {
                    val imported = backupManager.importFromJson(content, sections, confirmedTripRemoval)
                    val failure = imported.exceptionOrNull()
                    if (failure is TripRemovalNotConfirmedException) return CloudSyncResult.TripRemovalNeeded(failure.trips)
                    if (failure is BackupPartiallyRestoredException) return CloudSyncResult.PartiallyRestored(failure.failedSteps)
                    imported.fold(
                        onSuccess = {
                            // AJUSTE (persistência do status/data do último backup):
                            // a restored backup IS the account's last known backup —
                            // "Último backup" must show ITS own timestamp (parsed from
                            // its file name, same as the list screen already does),
                            // never "now" and never left at whatever it was before
                            // (e.g. 0/"Nunca" on a fresh install). Best-effort: a
                            // failure to re-list/parse here never fails the restore
                            // itself, which already succeeded.
                            runCatching { drive.listBackups(auth.accessToken) }.getOrNull()
                                ?.firstOrNull { it.id == fileId }
                                ?.let { file -> parseBackupTimestamp(file.name) }
                                ?.let { prefs.setLastBackupAt(it) }
                            Log.i(TAG, "restoreBackup: import complete")
                            CloudSyncResult.Success
                        },
                        onFailure = { e ->
                            Log.w(TAG, "restoreBackup: import failed: ${CloudErrorCategory.of(e)} (${e.javaClass.simpleName})")
                            CloudSyncResult.Error(CloudErrorCategory.of(e))
                        }
                    )
                } finally {
                    suppressAutoBackup.set(false)
                }
            }
        }
    }

    /**
     * Baixa o backup e informa as categorias que ele contém (sem alterar nada), para a tela de
     * restauração só oferecer o que existe no arquivo. Nulo = não foi possível ler agora (offline,
     * conta/consentimento pendente...) — quem chama então oferece todas e a restauração ignora as ausentes.
     */
    suspend fun inspectBackup(fileId: String): Set<BackupSection>? {
        if (prefs.signedInEmail.first().isBlank() || !isOnline()) return null
        val auth = authManager.getAccessToken() as? AuthTokenResult.Token ?: return null
        val content = runCatching { drive.downloadBackup(auth.accessToken, fileId) }.getOrNull() ?: return null
        return backupManager.inspect(content).getOrNull()
    }

    /**
     * Deletes one cloud backup by file id, for the manual "Gerenciar backups em
     * nuvem" screen. No extra confirmation here — the screen itself is the
     * confirmation surface, same as the rest of this manager's operations.
     */
    suspend fun deleteBackup(fileId: String): CloudSyncResult {
        if (prefs.signedInEmail.first().isBlank()) return CloudSyncResult.NotSignedIn
        if (!isOnline()) return CloudSyncResult.Offline
        return when (val auth = authManager.getAccessToken()) {
            is AuthTokenResult.NeedsConsent -> CloudSyncResult.NeedsConsent(auth.pendingIntent)
            is AuthTokenResult.Error -> CloudSyncResult.Error(CloudErrorCategory.AUTH)
            is AuthTokenResult.Token -> runCatching { drive.deleteBackup(auth.accessToken, fileId) }.fold(
                onSuccess = { CloudSyncResult.Success },
                onFailure = { e ->
                    Log.w(TAG, "deleteBackup failed: ${CloudErrorCategory.of(e)} (${e.javaClass.simpleName})")
                    CloudSyncResult.Error(CloudErrorCategory.of(e))
                }
            )
        }
    }

    /**
     * AJUSTE (Lock de backup): marks/unmarks a backup as locked, protecting it
     * from the automatic retention sweep (never from manual deletion — [deleteBackup]
     * still works on a locked backup exactly as before).
     */
    suspend fun setLocked(fileId: String, locked: Boolean): CloudSyncResult {
        if (prefs.signedInEmail.first().isBlank()) return CloudSyncResult.NotSignedIn
        if (!isOnline()) return CloudSyncResult.Offline
        return when (val auth = authManager.getAccessToken()) {
            is AuthTokenResult.NeedsConsent -> CloudSyncResult.NeedsConsent(auth.pendingIntent)
            is AuthTokenResult.Error -> CloudSyncResult.Error(CloudErrorCategory.AUTH)
            is AuthTokenResult.Token -> runCatching { drive.setLocked(auth.accessToken, fileId, locked) }.fold(
                onSuccess = { CloudSyncResult.Success },
                onFailure = { e ->
                    Log.w(TAG, "setLocked failed: ${CloudErrorCategory.of(e)} (${e.javaClass.simpleName})")
                    CloudSyncResult.Error(CloudErrorCategory.of(e))
                }
            )
        }
    }

    private fun DriveBackupFile.toEntry(): CloudBackupEntry? {
        val millis = parseBackupTimestamp(name) ?: return null
        return CloudBackupEntry(fileId = id, timestampMillis = millis, sizeBytes = sizeBytes, deviceModel = deviceModel, locked = locked, origin = origin)
    }

    /**
     * File name is "tripcontrol-backup-yyyy-MM-dd-HHmm.json" (or the legacy
     * "lfc-backup-yyyy-MM-dd-HHmm.json") — parse the timestamp for display.
     * Returns null (dropped by the caller) instead of defaulting to epoch 0 when a name
     * doesn't parse — a bad/legacy file must never show up as "31/12/1969 21:00".
     */
    private fun parseBackupTimestamp(fileName: String): Long? {
        val raw = fileName.removePrefix("tripcontrol-backup-").removePrefix("lfc-backup-").removeSuffix(".json")
        return runCatching {
            java.text.SimpleDateFormat("yyyy-MM-dd-HHmm", java.util.Locale.US)
                .apply { isLenient = false }
                .parse(raw)?.time
        }.getOrNull()
    }

    companion object {
        private const val TAG = "CloudBackup"
    }
}
