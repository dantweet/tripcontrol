package com.dantweet.loungeflightcontrol

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.dantweet.loungeflightcontrol.data.cloud.AutoBackupScheduler
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupWorker
import com.dantweet.loungeflightcontrol.data.local.db.DatabaseSeeder
import com.dantweet.loungeflightcontrol.notifications.AlarmReconciler
import com.dantweet.loungeflightcontrol.notifications.AlarmReconciliationWorker
import com.dantweet.loungeflightcontrol.notifications.FlightNotificationManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class LoungeFlightControlApp : Application(), Configuration.Provider {

    @Inject
    lateinit var seeder: DatabaseSeeder

    @Inject
    lateinit var flightNotificationManager: FlightNotificationManager

    @Inject
    lateinit var alarmReconciler: AlarmReconciler

    @Inject
    lateinit var autoBackupScheduler: AutoBackupScheduler

    @Inject
    lateinit var hiltWorkerFactory: HiltWorkerFactory

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(hiltWorkerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        flightNotificationManager.createChannel()
        // AJUSTE (Onboarding Inicial): fired on its own, ahead of the heavier
        // (version-gated) seedIfNeeded() pipeline below, so an upgrading
        // install's "never show the new onboarding" decision lands well
        // before AppNavGraph reads it to pick its start destination —
        // seedIfNeeded() also calls this same idempotent check as its first
        // step, so neither ordering nor calling it twice changes anything.
        appScope.launch { seeder.migrateInitialOnboardingIfNeeded() }
        appScope.launch {
            seeder.seedIfNeeded()
            // Self-heals alarms silently dropped by the OS (revoked exact-alarm
            // permission, battery optimizer, etc.) on every app launch, not just
            // after boot/update — see AlarmReconciler.
            if (BuildConfig.DEBUG) Log.d(TAG, "onCreate: running cold-start alarm reconciliation")
            alarmReconciler.rescheduleAll()
        }
        autoBackupScheduler.start()
        scheduleAlarmReconciliationWork()
        scheduleCloudBackupWork()
    }

    /**
     * Additional safety net beyond on-launch/on-boot reconciliation: WorkManager persists
     * this schedule in its own store and re-registers it after reboot on its own, so alarms
     * are still recovered even if the app is never reopened and BOOT_COMPLETED is delayed or
     * missed by the OEM. KEEP avoids resetting the schedule's timing on every app start.
     */
    private fun scheduleAlarmReconciliationWork() {
        if (BuildConfig.DEBUG) Log.d(TAG, "Enqueuing periodic alarm reconciliation work")
        val request = PeriodicWorkRequestBuilder<AlarmReconciliationWorker>(12, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            AlarmReconciliationWorker.PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /**
     * Makes the daily automatic cloud backup independent of the app process staying
     * alive: without this, a change made and then the app not being reopened for days
     * meant no backup at all until the user came back. Checking every 6h (rather than
     * once) only costs two cheap DataStore reads per run — it does NOT increase upload
     * frequency, since AutoBackupScheduler.runScheduledBackupIfDue() still only uploads
     * when there's a pending change, it hasn't run today, and it's past 13:09; the
     * lastAutoBackupDate guard plus CloudBackupManager's upload mutex make repeated
     * checks on the same day a no-op. KEEP avoids resetting the schedule's timing on
     * every app start.
     */
    private fun scheduleCloudBackupWork() {
        if (BuildConfig.DEBUG) Log.d(TAG, "Enqueuing periodic cloud backup work")
        val request = PeriodicWorkRequestBuilder<CloudBackupWorker>(6, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            CloudBackupWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private companion object {
        const val TAG = "LoungeFlightControlApp"
    }
}
