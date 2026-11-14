package com.dantweet.loungeflightcontrol.data.cloud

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

sealed interface CloudSyncResult {
    data object Success : CloudSyncResult
    data object NotSignedIn : CloudSyncResult
    data object Offline : CloudSyncResult
    data object NoBackupFound : CloudSyncResult
    data class NeedsConsent(val pendingIntent: PendingIntent) : CloudSyncResult
    data class Error(val message: String) : CloudSyncResult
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
                Log.w(TAG, "backupNow failed: auth error — ${auth.message}")
                prefs.setPendingBackup(true)
                prefs.setLastError(auth.message)
                CloudSyncResult.Error(auth.message)
            }
            is AuthTokenResult.Token -> {
                // Guard: never let an empty local snapshot (e.g. right after a fresh
                // install re-seeds default lounges/programs/airlines, before the user
                // re-enters anything) overwrite a remote backup that already holds
                // real user data.
                if (!backupManager.hasUserData()) {
                    val remoteHasBackup = runCatching { drive.listBackups(auth.accessToken) }.getOrNull()?.isNotEmpty() == true
                    if (remoteHasBackup) {
                        Log.i(TAG, "backupNow skipped: local data is empty and a remote backup already exists — not overwriting")
                        return CloudSyncResult.Success
                    }
                }
                runCatching {
                    val json = backupManager.exportToJson()
                    drive.uploadNewBackup(auth.accessToken, json, origin)
                }.fold(
                    onSuccess = {
                        prefs.setLastBackupAt(System.currentTimeMillis())
                        prefs.setPendingBackup(false)
                        prefs.setLastError("")
                        Log.i(TAG, "backupNow: upload complete")
                        CloudSyncResult.Success
                    },
                    onFailure = { e ->
                        val msg = e.message ?: "upload failed"
                        Log.w(TAG, "backupNow failed: $msg", e)
                        prefs.setPendingBackup(true)
                        prefs.setLastError(msg)
                        CloudSyncResult.Error(msg)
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
            is AuthTokenResult.Error -> CloudBackupListResult.Error(auth.message)
            is AuthTokenResult.Token -> runCatching { drive.listBackups(auth.accessToken) }.fold(
                onSuccess = { files ->
                    val entries = files.mapNotNull { it.toEntry() }.sortedByDescending { it.timestampMillis }
                    CloudBackupListResult.Success(entries)
                },
                onFailure = { e ->
                    Log.w(TAG, "listAvailableBackups failed", e)
                    CloudBackupListResult.Error(e.message ?: "list failed")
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
        sections: Set<BackupSection> = BackupSection.entries.toSet()
    ): CloudSyncResult {
        if (prefs.signedInEmail.first().isBlank()) return CloudSyncResult.NotSignedIn
        if (!isOnline()) return CloudSyncResult.Offline
        return when (val auth = authManager.getAccessToken()) {
            is AuthTokenResult.NeedsConsent -> CloudSyncResult.NeedsConsent(auth.pendingIntent)
            is AuthTokenResult.Error -> CloudSyncResult.Error(auth.message)
            is AuthTokenResult.Token -> {
                val content = runCatching { drive.downloadBackup(auth.accessToken, fileId) }
                    .getOrElse { e ->
                        Log.w(TAG, "restore download failed", e)
                        return CloudSyncResult.Error(e.message ?: "download failed")
                    }
                suppressAutoBackup.set(true)
                try {
                    backupManager.importFromJson(content, sections).fold(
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
                            Log.w(TAG, "restoreBackup: import failed", e)
                            CloudSyncResult.Error(e.message ?: "import failed")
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
            is AuthTokenResult.Error -> CloudSyncResult.Error(auth.message)
            is AuthTokenResult.Token -> runCatching { drive.deleteBackup(auth.accessToken, fileId) }.fold(
                onSuccess = { CloudSyncResult.Success },
                onFailure = { e ->
                    Log.w(TAG, "deleteBackup failed", e)
                    CloudSyncResult.Error(e.message ?: "delete failed")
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
            is AuthTokenResult.Error -> CloudSyncResult.Error(auth.message)
            is AuthTokenResult.Token -> runCatching { drive.setLocked(auth.accessToken, fileId, locked) }.fold(
                onSuccess = { CloudSyncResult.Success },
                onFailure = { e ->
                    Log.w(TAG, "setLocked failed", e)
                    CloudSyncResult.Error(e.message ?: "update failed")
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
