package com.dantweet.loungeflightcontrol.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.dantweet.loungeflightcontrol.BuildConfig
import com.dantweet.loungeflightcontrol.MainActivity
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveRepository
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveSchedule
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AJUSTE (Retrospectiva do ano): notificação anual em 1º de janeiro às 15h (hora local)
 * sobre o ano que acabou, no MESMO mecanismo dos demais alertas do app — AlarmManager
 * (exato quando permitido, senão `setAndAllowWhileIdle`), reafirmado pelo
 * [AlarmReconciler] na abertura do app, a cada 12h e após reinício/atualização
 * ([BootReceiver]). Regras de data em [RetrospectiveSchedule] (testadas).
 *
 * Sem duplicatas: um único PendingIntent de requestCode fixo (re-agendar substitui) e o
 * último ano avisado fica salvo em [UserPreferences.retroNotifiedYear].
 */
@Singleton
class RetrospectiveAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferences: UserPreferences,
    private val repository: RetrospectiveRepository
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val mutex = Mutex()

    /** Agenda o próximo 1º/jan e, se for o caso, entrega o aviso perdido por reinício. Idempotente. */
    suspend fun reconcile(now: LocalDateTime = LocalDateTime.now()) = mutex.withLock {
        val plan = RetrospectiveSchedule.plan(
            now = now,
            scheduledYear = userPreferences.retroScheduledYear.first(),
            notifiedYear = userPreferences.retroNotifiedYear.first()
        )
        plan.catchUpYear?.let { notifyIfHasData(it) }
        schedule(plan.nextYear, plan.nextAt)
    }

    /** Alarme disparou para [year]. */
    suspend fun onAlarm(year: Int, now: LocalDateTime = LocalDateTime.now()) {
        mutex.withLock {
            if (RetrospectiveSchedule.shouldNotifyOnFire(year, now, userPreferences.retroNotifiedYear.first())) {
                notifyIfHasData(year)
            }
        }
        reconcile(now)
    }

    private suspend fun notifyIfHasData(year: Int) {
        // Marca antes de mostrar: um segundo disparo (reconciliação concorrente) nunca repete o aviso.
        userPreferences.setRetroNotifiedYear(year)
        // Só avisa se houve ao menos uma viagem concluída no ano (senão não há o que mostrar).
        if (repository.forYear(year) != null) show(year)
    }

    private suspend fun schedule(year: Int, at: LocalDateTime) {
        val triggerAt = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = alarmPendingIntent(context, year)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
        userPreferences.setRetroScheduledYear(year)
        if (BuildConfig.DEBUG) Log.d(TAG, "schedule: year=$year at=$at exact=$canExact")
    }

    private fun show(year: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.retro_notif_channel), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink(year)), context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context, REQUEST_CODE, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = context.getString(R.string.retro_notif_text, year)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_flight_notif)
            .setContentTitle(context.getString(R.string.retro_notif_title, year))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "retrospective"
        /** Mesmo requestCode fixo da retrospectiva antiga (v3.3.52–62): um alarme por vez. */
        const val REQUEST_CODE = 743_219_001
        private const val NOTIFICATION_ID = REQUEST_CODE
        const val EXTRA_YEAR = "retro_year"
        private const val TAG = "RetroAlarmScheduler"

        fun deepLink(year: Int) = "loungeflightcontrol://retrospective/$year"

        private fun alarmPendingIntent(context: Context, year: Int): PendingIntent =
            PendingIntent.getBroadcast(
                context, REQUEST_CODE,
                Intent(context, RetrospectiveAlarmReceiver::class.java).putExtra(EXTRA_YEAR, year),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}

/** Dispara em 1º/jan às 15h; delega ao [RetrospectiveAlarmScheduler] (que já agenda o próximo ano). */
class RetrospectiveAlarmReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface RetroEntryPoint {
        fun retrospectiveAlarmScheduler(): RetrospectiveAlarmScheduler
    }

    override fun onReceive(context: Context, intent: Intent) {
        val year = intent.getIntExtra(RetrospectiveAlarmScheduler.EXTRA_YEAR, -1).takeIf { it > 0 } ?: return
        val scheduler = EntryPointAccessors
            .fromApplication(context.applicationContext, RetroEntryPoint::class.java)
            .retrospectiveAlarmScheduler()
        val pending = goAsync()
        scope.launch {
            try {
                scheduler.onAlarm(year)
            } catch (e: Exception) {
                Log.w("RetroAlarmReceiver", "retrospective alarm failed for $year", e)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
