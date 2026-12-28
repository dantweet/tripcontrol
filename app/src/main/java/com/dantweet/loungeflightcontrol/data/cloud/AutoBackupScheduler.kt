package com.dantweet.loungeflightcontrol.data.cloud

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.room.invalidationTrackerFlow
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.launch

/**
 * Automatic cloud backup driver. Started once from the Application class.
 *
 * The automatic backup is a **weekly schedule, never real-time sync**:
 *
 * - Every persisted change (any Room table via InvalidationTracker, or the
 *   user settings DataStore) only marks [CloudBackupPreferences.pendingBackup]
 *   — it NEVER uploads by itself, at any moment.
 * - The schedule can be turned on/off via [CloudBackupPreferences.autoBackupEnabled]
 *   (on by default). While on, the first automatic backup is due 7 days after
 *   activation ([CloudBackupPreferences.autoBackupActivatedDate]); every
 *   subsequent one is due 7 days after the last *successful* automatic backup
 *   ([CloudBackupPreferences.lastAutoBackupDate]) — always at
 *   [SCHEDULED_HOUR]:[SCHEDULED_MINUTE] (13:09) or later, and only if there are
 *   pending changes.
 * - On success, [CloudBackupManager.backupNow] clears the pending flag and
 *   records [CloudBackupPreferences.lastBackupAt]; this class additionally
 *   stamps [CloudBackupPreferences.lastAutoBackupDate], which both prevents a
 *   second run before the next 7-day due date and anchors that next due date.
 *   On failure (offline, expired auth, transient error) the date is NOT
 *   stamped, so the same due date is retried at the next opportunity —
 *   existing remote backups are never touched by a failure.
 * - Manual backups ("Fazer Backup Agora") keep calling
 *   [CloudBackupManager.backupNow] directly, never touch
 *   [CloudBackupPreferences.lastAutoBackupDate]/[CloudBackupPreferences.autoBackupActivatedDate],
 *   and are completely independent of this schedule.
 *
 * Since v2.3.11, [runScheduledBackupIfDue] is the single check both an
 * in-process app-open call and the periodic [CloudBackupWorker] (WorkManager)
 * invoke — the WorkManager job is what makes the weekly backup independent of
 * the app process staying alive; this class no longer runs its own foreground
 * timer loop for that purpose (see [CloudBackupWorker] for the persisted,
 * reboot-surviving schedule).
 */
@Singleton
class AutoBackupScheduler @Inject constructor(
    private val db: AppDatabase,
    private val cloudBackupManager: CloudBackupManager,
    private val prefs: CloudBackupPreferences,
    private val userPreferences: UserPreferences,
    private val flightApiPreferences: FlightApiPreferences,
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    fun start() {
        if (started) return
        started = true

        val dbChanges = db.invalidationTrackerFlow(
            *TRACKED_TABLES.toTypedArray(),
            emitInitialState = false
        ).map { }

        val settingsChanges = combine(
            listOf(
                userPreferences.nomeUsuario,
                userPreferences.accentColor,
                userPreferences.appLanguage,
                userPreferences.themeDark.map { it.toString() },
                userPreferences.dateFormat,
                userPreferences.timeFormat,
                // Preferências que passaram a integrar o backup (categoria Configurações e Preferências,
                // Voos e Companhias Aéreas): qualquer mudança nelas também marca "alterações pendentes".
                userPreferences.themePreferenceSet.map { it.toString() },
                userPreferences.loungesFilter,
                userPreferences.loungesClassificationFilter,
                userPreferences.loungesOriginFilter,
                userPreferences.expenseValuesHidden.map { it.toString() },
                userPreferences.airlinesOrderCustomized.map { it.toString() },
                prefs.autoBackupEnabled.map { it.toString() },
                prefs.travelModeBackupEnabled.map { it.toString() },
                flightApiPreferences.provider,
                gameHighScoreFlow().map { it.toString() }
            )
        ) { }.drop(1)

        val changes = merge(dbChanges, settingsChanges)
            .filter { !cloudBackupManager.suppressAutoBackup.get() }

        // Any change only marks "alterações pendentes" — never uploads.
        scope.launch {
            changes.collect {
                if (prefs.signedInEmail.first().isNotBlank()) {
                    // AJUSTE (Rodada 12, auditoria B05): revisão + pendência juntas.
                    prefs.markChanged()
                }
            }
        }

        // Catch-up check on app start, in case the WorkManager job hasn't run yet today
        // (e.g. the app is being opened before its next periodic execution).
        scope.launch { runScheduledBackupIfDue() }
    }

    /** Recorde do minigame (SharedPreferences "game"/"hi"), que também entra no backup. */
    private fun gameHighScoreFlow(): Flow<Int> = callbackFlow {
        val gamePrefs = context.getSharedPreferences("game", Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "hi") trySend(gamePrefs.getInt("hi", 0))
        }
        gamePrefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(gamePrefs.getInt("hi", 0))
        awaitClose { gamePrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    /**
     * Runs the scheduled weekly backup if: signed in, the schedule is enabled,
     * there are pending changes, and today is at/after the next due date (7
     * days after activation, or after the last successful automatic backup)
     * at [SCHEDULED_HOUR]:[SCHEDULED_MINUTE] or later — otherwise does nothing.
     * Idempotent and safe to call from multiple triggers (app open, periodic
     * WorkManager job) — the due-date check and [CloudBackupManager.backupNow]'s
     * upload mutex prevent a double upload.
     */
    suspend fun runScheduledBackupIfDue() {
        if (prefs.signedInEmail.first().isBlank()) return
        if (!prefs.autoBackupEnabled.first()) return
        if (!prefs.pendingBackup.first()) return

        var activatedDate = prefs.autoBackupActivatedDate.first()
        if (activatedDate.isBlank()) {
            activatedDate = LocalDate.now().toString()
            prefs.setAutoBackupActivatedDate(activatedDate)
        }

        val lastSuccessDate = prefs.lastAutoBackupDate.first()
        val nextDueDate = nextDueDate(activatedDate, lastSuccessDate)
        val today = LocalDate.now()
        if (today.isBefore(nextDueDate)) return
        if (LocalTime.now().isBefore(LocalTime.of(SCHEDULED_HOUR, SCHEDULED_MINUTE))) return

        Log.i(TAG, "Scheduled weekly backup (13:09 or later, due $nextDueDate): running")
        if (cloudBackupManager.backupNow(BackupOrigin.AUTOMATIC) is CloudSyncResult.Success) {
            prefs.setLastAutoBackupDate(today.toString())
        }
    }

    companion object {
        private const val TAG = "CloudBackup"
        private const val SCHEDULED_HOUR = 13
        private const val SCHEDULED_MINUTE = 9

        /**
         * Toda tabela cujo conteúdo entra no backup (ver BackupManager.exportToJson)
         * precisa estar aqui — uma tabela ausente faz alterações só nela nunca
         * marcarem "alterações pendentes", e o backup automático é pulado. De
         * fora, de propósito, só o que não faz parte do backup: `cities`
         * (catálogo embutido) e `autocomplete_entries` (LIM-011).
         */
        internal val TRACKED_TABLES = listOf(
            "cards", "programs", "beneficios", "salas_vip", "sala_programa",
            "amenities", "utilizacoes", "airlines", "flights",
            "travels", "travel_flight", "travel_other_transport", "travel_lodging", "travel_car_rental",
            "travel_destination", "trip_participants", "people",
            "expenses", "expense_shares", "settlements", "expense_closures",
            "travel_guide_entries"
        )

        /**
         * The next date an automatic backup is due: 7 days after [lastSuccessDate]
         * (the last successful automatic backup), or 7 days after [activatedDate]
         * if there has never been a successful one yet. Both are "yyyy-MM-dd".
         */
        internal fun nextDueDate(activatedDate: String, lastSuccessDate: String): LocalDate =
            LocalDate.parse(lastSuccessDate.ifBlank { activatedDate }).plusDays(7)
    }
}
