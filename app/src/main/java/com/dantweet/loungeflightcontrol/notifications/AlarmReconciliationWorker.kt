package com.dantweet.loungeflightcontrol.notifications

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dantweet.loungeflightcontrol.BuildConfig
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Periodic safety net on top of the on-launch/on-boot reconciliation: catches alarms
 * silently dropped by the OS while the app sits unopened for days between flights.
 * WorkManager persists this schedule in its own store and re-registers it after reboot
 * without any app-level boot handling, so it keeps running even if BootReceiver's
 * BOOT_COMPLETED broadcast is delayed or missed by the OEM.
 */
@HiltWorker
class AlarmReconciliationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val alarmReconciler: AlarmReconciler
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (BuildConfig.DEBUG) Log.d(TAG, "Periodic reconciliation started")
        return try {
            alarmReconciler.rescheduleAll()
            if (BuildConfig.DEBUG) Log.d(TAG, "Periodic reconciliation finished successfully")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Periodic reconciliation failed", e)
            Result.retry()
        }
    }

    companion object {
        const val PERIODIC_WORK_NAME = "alarm_reconciliation_periodic"
        const val BOOT_WORK_NAME = "alarm_reconciliation_boot"
        private const val TAG = "AlarmReconciliationWorker"
    }
}
