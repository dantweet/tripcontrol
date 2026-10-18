package com.dantweet.loungeflightcontrol.notifications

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
        private const val TAG = "FlightAlarmReceiver"
    }
}
