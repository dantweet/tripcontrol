package com.dantweet.loungeflightcontrol.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.dantweet.loungeflightcontrol.BuildConfig

/**
 * Delegates alarm recovery to WorkManager instead of running it inline: a BroadcastReceiver's
 * goAsync() gives the process only ~10s before the OS can kill it, which a user with many
 * flights/trips (each needing several AlarmManager calls) could exceed, causing a silent
 * partial reschedule. Enqueuing work has no such deadline — WorkManager guarantees the job
 * eventually runs even if the process is killed right after onReceive() returns. No Hilt
 * injection is needed here anymore; AlarmReconciliationWorker gets AlarmReconciler itself.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // AJUSTE (Rodada 05): mudança de hora/fuso também reagenda — os alertas de voo e
        // "Prepare as malas" são calculados na hora local do aparelho.
        if (intent.action !in HANDLED_ACTIONS) return

        if (BuildConfig.DEBUG) Log.d(TAG, "onReceive: action=${intent.action}, enqueuing alarm recovery work")
        val request = OneTimeWorkRequestBuilder<AlarmReconciliationWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            AlarmReconciliationWorker.BOOT_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    companion object {
        private const val TAG = "BootReceiver"
        private val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.MY_PACKAGE_REPLACED",
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}
