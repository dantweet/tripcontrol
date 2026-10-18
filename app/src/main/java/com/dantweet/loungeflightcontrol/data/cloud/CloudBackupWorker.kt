package com.dantweet.loungeflightcontrol.data.cloud

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Makes the daily automatic cloud backup independent of the app process staying alive:
 * before this, the once-a-day check only ran on app start and via a foreground timer
 * loop inside [AutoBackupScheduler], so a user who made changes and then didn't reopen
 * the app for several days simply got no backup until they did. WorkManager persists
 * this schedule in its own store and re-registers it after reboot on its own — same
 * pattern already used by AlarmReconciliationWorker for notification reconciliation.
 *
 * Delegates entirely to [AutoBackupScheduler.runScheduledBackupIfDue] — the exact same
 * check the in-process app-open call uses, so there is only one place that decides
 * whether today's backup should run (pending change + not already run today + past
 * 13:09). No separate backup logic is introduced here.
 */
@HiltWorker
class CloudBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val autoBackupScheduler: AutoBackupScheduler
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            autoBackupScheduler.runScheduledBackupIfDue()
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Periodic cloud backup check failed", e)
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "cloud_backup_periodic"
        private const val TAG = "CloudBackupWorker"
    }
}
