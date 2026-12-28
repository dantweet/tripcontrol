package com.dantweet.loungeflightcontrol.notifications

import com.dantweet.loungeflightcontrol.data.local.dao.TravelDao
import com.dantweet.loungeflightcontrol.data.local.dao.FlightDao
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.InstallIn
import dagger.hilt.EntryPoint
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.app.NotificationCompat
import com.dantweet.loungeflightcontrol.BuildConfig
import com.dantweet.loungeflightcontrol.MainActivity
import com.dantweet.loungeflightcontrol.R

class FlightAlarmReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface AlarmOwnerEntryPoint {
        fun flightDao(): FlightDao
        fun travelDao(): TravelDao
    }

    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(EXTRA_BODY) ?: return

        // Final validity check right before display: if the OS delayed this alarm
        // (Doze, battery optimization, AlarmManager/WorkManager scheduling slack) past
        // the notification's useful window (e.g. "Embarque aberto" firing after the
        // flight already departed), discard it silently instead of showing a stale alert.
        val expiresAtMillis = intent.getLongExtra(EXTRA_EXPIRES_AT_MILLIS, -1L)
        if (expiresAtMillis in 1 until System.currentTimeMillis()) {
            if (BuildConfig.DEBUG) Log.d(TAG, "onReceive: notifId=$notifId discarded, past validity window (expiresAt=$expiresAtMillis)")
            return
        }

        // AJUSTE (Rodada 12, auditoria B16): alarme de um voo/viagem que não existe mais (ex.:
        // removido por uma restauração) é descartado. Alarmes antigos, sem esses extras, seguem
        // como antes.
        val flightId = intent.getStringExtra(EXTRA_FLIGHT_ID)
        val travelId = intent.getStringExtra(EXTRA_TRAVEL_ID)
        if (flightId == null && travelId == null) {
            show(context, intent, notifId, title, body)
            return
        }
        val owners = EntryPointAccessors.fromApplication(context.applicationContext, AlarmOwnerEntryPoint::class.java)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val stillExists = withTimeoutOrNull(OWNER_CHECK_TIMEOUT_MS) {
                    (flightId == null || owners.flightDao().getById(flightId) != null) &&
                        (travelId == null || owners.travelDao().getById(travelId) != null)
                }
                // Sem resposta do banco a tempo: mostra (o alerta é o que importa); removido: descarta.
                if (stillExists != false) {
                    show(context, intent, notifId, title, body)
                } else if (BuildConfig.DEBUG) {
                    Log.d(TAG, "onReceive: notifId=$notifId discarded, owner no longer exists")
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun show(context: Context, intent: Intent, notifId: Int, title: String, body: String) {
        val deepLinkUri = intent.getStringExtra(EXTRA_DEEP_LINK_URI) ?: "loungeflightcontrol://flights"
        val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLinkUri), context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notifId,
            deepLinkIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(context, FlightNotificationManager.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_flight_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentPi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(notifId, notification)
        if (BuildConfig.DEBUG) Log.d(TAG, "onReceive: fired notifId=$notifId title=\"$title\"")
    }

    companion object {
        const val EXTRA_TITLE = "flight_notif_title"
        const val EXTRA_BODY = "flight_notif_body"
        const val EXTRA_NOTIF_ID = "flight_notif_id"
        const val EXTRA_DEEP_LINK_URI = "flight_notif_deep_link_uri"
        const val EXTRA_EXPIRES_AT_MILLIS = "flight_notif_expires_at_millis"
        const val EXTRA_FLIGHT_ID = "flight_notif_flight_id"
        const val EXTRA_TRAVEL_ID = "flight_notif_travel_id"
        private const val OWNER_CHECK_TIMEOUT_MS = 5_000L
        private const val TAG = "FlightAlarmReceiver"
    }
}
