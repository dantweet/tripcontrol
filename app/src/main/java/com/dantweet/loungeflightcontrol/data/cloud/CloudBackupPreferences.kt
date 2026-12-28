package com.dantweet.loungeflightcontrol.data.cloud

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.cloudBackupDataStore: DataStore<Preferences> by preferencesDataStore(name = "cloud_backup")

/**
 * State of the Google Drive cloud backup. Never stores tokens — only the
 * signed-in account email and sync bookkeeping.
 */
@Singleton
class CloudBackupPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val SIGNED_IN_EMAIL = stringPreferencesKey("signed_in_email")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val PENDING_BACKUP = booleanPreferencesKey("pending_backup")
        val LAST_ERROR = stringPreferencesKey("last_error")
        val LAST_AUTO_BACKUP_DATE = stringPreferencesKey("last_auto_backup_date")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_ACTIVATED_DATE = stringPreferencesKey("auto_backup_activated_date")
        val TRAVEL_MODE_BACKUP_ENABLED = booleanPreferencesKey("travel_mode_backup_enabled")
        val CHANGE_REVISION = longPreferencesKey("change_revision")
        val UPLOADED_REVISION = longPreferencesKey("uploaded_revision")
    }

    /**
     * AJUSTE (Rodada 12, auditoria B05): contador de alterações. Sobe a cada mudança que entra no
     * backup; o envio guarda a revisão que capturou e só limpa a pendência se nada mudou depois.
     */
    val changeRevision: Flow<Long> =
        context.cloudBackupDataStore.data.map { it[Keys.CHANGE_REVISION] ?: 0L }

    /** Marca uma alteração: revisão + 1 e backup pendente, numa única gravação. */
    suspend fun markChanged() {
        context.cloudBackupDataStore.edit {
            it[Keys.CHANGE_REVISION] = (it[Keys.CHANGE_REVISION] ?: 0L) + 1
            it[Keys.PENDING_BACKUP] = true
        }
    }

    /**
     * Registra o envio da cópia capturada na revisão [revision]. A pendência só é limpa se
     * nenhuma alteração aconteceu depois da captura (atualização atômica).
     */
    suspend fun markUploaded(revision: Long) {
        context.cloudBackupDataStore.edit {
            val uploaded = maxOf(it[Keys.UPLOADED_REVISION] ?: 0L, revision)
            it[Keys.UPLOADED_REVISION] = uploaded
            it[Keys.PENDING_BACKUP] = (it[Keys.CHANGE_REVISION] ?: 0L) > uploaded
        }
    }

    val signedInEmail: Flow<String> =
        context.cloudBackupDataStore.data.map { it[Keys.SIGNED_IN_EMAIL] ?: "" }

    val lastBackupAt: Flow<Long> =
        context.cloudBackupDataStore.data.map { it[Keys.LAST_BACKUP_AT] ?: 0L }

    val pendingBackup: Flow<Boolean> =
        context.cloudBackupDataStore.data.map { it[Keys.PENDING_BACKUP] ?: false }

    val lastError: Flow<String> =
        context.cloudBackupDataStore.data.map { it[Keys.LAST_ERROR] ?: "" }

    /** "yyyy-MM-dd" of the last successful automatic backup (13:09 or later) — empty if never. */
    val lastAutoBackupDate: Flow<String> =
        context.cloudBackupDataStore.data.map { it[Keys.LAST_AUTO_BACKUP_DATE] ?: "" }

    /** Whether the weekly automatic backup schedule is active. Defaults to true so
     *  existing users keep getting automatic backups after updating. */
    val autoBackupEnabled: Flow<Boolean> =
        context.cloudBackupDataStore.data.map { it[Keys.AUTO_BACKUP_ENABLED] ?: true }

    /** "yyyy-MM-dd" the automatic backup schedule was (re)activated — the anchor
     *  for the first 7-day cycle, before any automatic backup has ever succeeded. */
    val autoBackupActivatedDate: Flow<String> =
        context.cloudBackupDataStore.data.map { it[Keys.AUTO_BACKUP_ACTIVATED_DATE] ?: "" }

    /** AJUSTE 2 (Backup automático no Modo Viagem): whether a complete cloud
     *  backup is triggered automatically whenever an expense is saved during
     *  the date range of a registered trip. Defaults to true (ATIVADA por
     *  padrão). Independent from [autoBackupEnabled] (weekly schedule) — this
     *  never alters that preference or its worker. */
    val travelModeBackupEnabled: Flow<Boolean> =
        context.cloudBackupDataStore.data.map { it[Keys.TRAVEL_MODE_BACKUP_ENABLED] ?: true }

    suspend fun setSignedInEmail(email: String) {
        context.cloudBackupDataStore.edit { it[Keys.SIGNED_IN_EMAIL] = email }
    }

    suspend fun setLastBackupAt(millis: Long) {
        context.cloudBackupDataStore.edit { it[Keys.LAST_BACKUP_AT] = millis }
    }

    suspend fun setPendingBackup(pending: Boolean) {
        context.cloudBackupDataStore.edit { it[Keys.PENDING_BACKUP] = pending }
    }

    suspend fun setLastError(message: String) {
        context.cloudBackupDataStore.edit { it[Keys.LAST_ERROR] = message }
    }

    suspend fun setLastAutoBackupDate(date: String) {
        context.cloudBackupDataStore.edit { it[Keys.LAST_AUTO_BACKUP_DATE] = date }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.cloudBackupDataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setAutoBackupActivatedDate(date: String) {
        context.cloudBackupDataStore.edit { it[Keys.AUTO_BACKUP_ACTIVATED_DATE] = date }
    }

    suspend fun setTravelModeBackupEnabled(enabled: Boolean) {
        context.cloudBackupDataStore.edit { it[Keys.TRAVEL_MODE_BACKUP_ENABLED] = enabled }
        // AJUSTE (Rodada 12, auditoria S06): desligar cancela o envio já agendado.
        if (!enabled) TravelModeBackupWorker.cancelPending(context)
    }

    suspend fun clearAll() {
        context.cloudBackupDataStore.edit { it.clear() }
    }
}
