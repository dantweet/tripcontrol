package com.dantweet.loungeflightcontrol.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.dantweet.loungeflightcontrol.BuildConfig
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.departureInstantMillis
import com.dantweet.loungeflightcontrol.data.local.entity.normalizeGate
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AJUSTE (Portão de embarque): os 2 alertas de embarque de um voo. [alertRequestOffset]
 * é o mesmo deslocamento de requestCode de sempre (+2/+3); [refreshRequestOffset]
 * identifica a consulta de portão de 1 min antes (+4/+5).
 */
enum class BoardingAlert(val alertRequestOffset: Int, val refreshRequestOffset: Int) {
    OPEN(2, 4),
    CLOSING(3, 5)
}

@Singleton
class FlightNotificationManager internal constructor(
    private val context: Context,
    /** AJUSTE (Portão de embarque): ver [GateFeature]; parâmetro só para os testes ligarem. */
    private val gateEnabled: Boolean
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context, GateFeature.ENABLED)

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_desc)
        }
        notificationManager.createNotificationChannel(channel)
    }

    /**
     * [linkedTravelId] — the trip this flight is linked to, if any — controls where the
     * 4 alerts below deep-link to (see [scheduleAlert]'s deepLinkUri): the trip's Timeline
     * when linked, or Home when not. Null preserves the pre-v2.4.1 "no trip" destination.
     */
    fun scheduleAlertsForFlight(flight: FlightEntity, airline: AirlineEntity, linkedTravelId: String? = null) {
        val departureMillis = flight.departureInstantMillis() ?: return

        val checkinHours = if (flight.isInternational)
            airline.checkinInternacionalHours else airline.checkinNacionalHours
        val airportHours = if (flight.isInternational) 4 else 3

        val baseCode = (flight.id.hashCode() and 0x7FFFFFFF)
        val airlineName = airline.name
        val dep = flight.departureTimeLocal
        val deepLinkUri = deepLinkFor(linkedTravelId)

        scheduleAlert(
            requestCode = baseCode,
            triggerAtMillis = departureMillis - checkinHours * 3_600_000L,
            title = context.getString(R.string.notif_checkin_open_title, flight.flightNumber),
            body = context.getString(R.string.notif_checkin_open_body, airlineName, flight.flightNumber, flight.originIata, flight.destinationIata),
            // AJUSTE (notificação "Check-in aberto" abre a Home): diferente dos outros 3
            // alertas deste voo, este sempre abre a Home, independente de linkedTravelId —
            // não a Timeline da viagem.
            deepLinkUri = "loungeflightcontrol://home",
            expiresAtMillis = departureMillis,
        )
        scheduleAlert(
            requestCode = baseCode + 1,
            triggerAtMillis = departureMillis - airportHours * 3_600_000L,
            title = context.getString(R.string.notif_airport_title),
            body = context.getString(R.string.notif_airport_body, airlineName, flight.flightNumber, flight.destinationIata, dep),
            deepLinkUri = deepLinkUri,
            expiresAtMillis = departureMillis,
        )
        // AJUSTE (Portão de embarque): "Embarque aberto" já sai com o portão do
        // cadastro, se houver; "Embarque encerrando" só mostra portão quando a
        // consulta de 1 min antes detecta mudança (ver GateRefresher).
        scheduleBoardingAlert(flight, airlineName, deepLinkUri, BoardingAlert.OPEN, if (gateEnabled) normalizeGate(flight.gate) else null)
        scheduleBoardingAlert(flight, airlineName, deepLinkUri, BoardingAlert.CLOSING, gate = null)

        // Portão inativado (GateFeature): sem consultas de 1 min antes.
        if (!gateEnabled) return

        // AJUSTE (Portão de embarque): consulta à API 1 minuto antes de cada alerta
        // de embarque. Os 4 alertas acima continuam nos mesmos horários de sempre.
        BoardingAlert.entries.forEach { alert ->
            val displayAt = boardingTriggerMillis(flight, departureMillis, alert)
            scheduleGateRefresh(
                requestCode = baseCode + alert.refreshRequestOffset,
                triggerAtMillis = displayAt - GATE_REFRESH_LEAD_MS,
                flightId = flight.id,
                alert = alert,
                displayAtMillis = displayAt
            )
        }
    }

    /**
     * AJUSTE (Portão de embarque): regrava o alerta de embarque [alert] com o texto
     * do [gate] informado. Mesmo requestCode e mesmo horário de
     * [scheduleAlertsForFlight] — só o texto muda; se o horário já passou, nada é feito.
     */
    fun rescheduleBoardingAlert(flight: FlightEntity, airline: AirlineEntity, linkedTravelId: String?, alert: BoardingAlert, gate: String?) {
        scheduleBoardingAlert(flight, airline.name, deepLinkFor(linkedTravelId), alert, gate)
    }

    fun boardingAlertBody(flight: FlightEntity, airlineName: String, alert: BoardingAlert, gate: String?): String {
        val realGate = normalizeGate(gate)
        return when (alert) {
            BoardingAlert.OPEN -> if (realGate != null) {
                context.getString(R.string.notif_boarding_open_body_gate, airlineName, flight.flightNumber, flight.originIata, flight.destinationIata, realGate)
            } else {
                context.getString(R.string.notif_boarding_open_body, airlineName, flight.flightNumber, flight.originIata, flight.destinationIata)
            }
            BoardingAlert.CLOSING -> if (realGate != null) {
                context.getString(R.string.notif_boarding_closing_body_gate, airlineName, flight.flightNumber, flight.destinationIata, realGate)
            } else {
                context.getString(R.string.notif_boarding_closing_body, airlineName, flight.flightNumber, flight.destinationIata)
            }
        }
    }

    private fun scheduleBoardingAlert(flight: FlightEntity, airlineName: String, deepLinkUri: String, alert: BoardingAlert, gate: String?) {
        val departureMillis = flight.departureInstantMillis() ?: return
        val title = when (alert) {
            BoardingAlert.OPEN -> context.getString(R.string.notif_boarding_open_title, flight.flightNumber)
            BoardingAlert.CLOSING -> context.getString(R.string.notif_boarding_closing_title, flight.flightNumber)
        }
        scheduleAlert(
            requestCode = (flight.id.hashCode() and 0x7FFFFFFF) + alert.alertRequestOffset,
            triggerAtMillis = boardingTriggerMillis(flight, departureMillis, alert),
            title = title,
            body = boardingAlertBody(flight, airlineName, alert, gate),
            deepLinkUri = deepLinkUri,
            expiresAtMillis = departureMillis,
        )
    }

    /** Embarque aberto: 80 min (internacional) / 50 min (nacional) antes; encerrando: 50 / 30 min. */
    private fun boardingTriggerMillis(flight: FlightEntity, departureMillis: Long, alert: BoardingAlert): Long {
        val minutes = when (alert) {
            BoardingAlert.OPEN -> if (flight.isInternational) 80 else 50
            BoardingAlert.CLOSING -> if (flight.isInternational) 50 else 30
        }
        return departureMillis - minutes * 60_000L
    }

    private fun deepLinkFor(linkedTravelId: String?): String =
        if (linkedTravelId != null) "loungeflightcontrol://travel/$linkedTravelId" else "loungeflightcontrol://home"

    private fun scheduleGateRefresh(requestCode: Int, triggerAtMillis: Long, flightId: String, alert: BoardingAlert, displayAtMillis: Long) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        val intent = Intent(context, GateRefreshReceiver::class.java).apply {
            putExtra(GateRefreshReceiver.EXTRA_FLIGHT_ID, flightId)
            putExtra(GateRefreshReceiver.EXTRA_ALERT, alert.name)
            putExtra(GateRefreshReceiver.EXTRA_DISPLAY_AT_MILLIS, displayAtMillis)
        }
        val pi = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarm(triggerAtMillis, pi)
        if (BuildConfig.DEBUG) Log.d(TAG, "scheduleGateRefresh: requestCode=$requestCode alert=$alert triggerAtMillis=$triggerAtMillis")
    }

    fun cancelAlertsForFlight(flightId: String) {
        if (BuildConfig.DEBUG) Log.d(TAG, "cancelAlertsForFlight: flightId=$flightId")
        val baseCode = (flightId.hashCode() and 0x7FFFFFFF)
        for (i in 0..3) {
            val intent = Intent(context, FlightAlarmReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context, baseCode + i, intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            pi?.let { alarmManager.cancel(it) }
        }
        // AJUSTE (Portão de embarque): consultas de 1 min antes dos alertas de embarque.
        BoardingAlert.entries.forEach { alert ->
            val pi = PendingIntent.getBroadcast(
                context, baseCode + alert.refreshRequestOffset, Intent(context, GateRefreshReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            pi?.let { alarmManager.cancel(it) }
        }
    }

    /**
     * "Prepare as malas" — one alert per trip, fired 7 days before [TravelEntity.startDate]
     * at 13:09 local device time. Reuses the same AlarmManager/BroadcastReceiver/channel
     * as flight alerts — no parallel notification system. If the trigger time already
     * passed (trip starts in under 7 days, or already started), [scheduleAlert]'s
     * past-trigger guard silently skips it, same as a flight alert scheduled in the past.
     */
    fun scheduleBagsAlertForTravel(travel: TravelEntity, mainDestination: String) {
        val startDate = runCatching { LocalDate.parse(travel.startDate) }.getOrNull()
        if (startDate == null) {
            Log.w(TAG, "scheduleBagsAlertForTravel: could not parse startDate='${travel.startDate}' for travel ${travel.id}, skipping")
            return
        }
        val triggerDateTime = LocalDateTime.of(startDate.minusDays(7), LocalTime.of(13, 9))
        val triggerAtMillis = triggerDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        scheduleAlert(
            requestCode = bagsRequestCode(travel.id),
            triggerAtMillis = triggerAtMillis,
            title = context.getString(R.string.notif_bags_title),
            body = context.getString(R.string.notif_bags_body, mainDestination),
            deepLinkUri = "loungeflightcontrol://travel/${travel.id}"
        )
    }

    fun cancelBagsAlertForTravel(travelId: String) {
        if (BuildConfig.DEBUG) Log.d(TAG, "cancelBagsAlertForTravel: travelId=$travelId")
        val intent = Intent(context, FlightAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context, bagsRequestCode(travelId), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pi?.let { alarmManager.cancel(it) }
    }

    private fun bagsRequestCode(travelId: String): Int = ("bags_$travelId".hashCode() and 0x7FFFFFFF)

    private fun scheduleAlert(
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String,
        deepLinkUri: String = "loungeflightcontrol://flights",
        /** When set, [FlightAlarmReceiver] discards the notification instead of showing
         *  it if it ends up firing after this instant (e.g. Doze/battery-optimization
         *  delay pushed a boarding alert past the flight's own departure time). */
        expiresAtMillis: Long? = null
    ) {
        val now = System.currentTimeMillis()
        if (triggerAtMillis <= now) {
            if (BuildConfig.DEBUG) Log.d(TAG, "scheduleAlert: requestCode=$requestCode skipped, trigger already in the past")
            return
        }

        val intent = Intent(context, FlightAlarmReceiver::class.java).apply {
            putExtra(FlightAlarmReceiver.EXTRA_TITLE, title)
            putExtra(FlightAlarmReceiver.EXTRA_BODY, body)
            putExtra(FlightAlarmReceiver.EXTRA_NOTIF_ID, requestCode)
            putExtra(FlightAlarmReceiver.EXTRA_DEEP_LINK_URI, deepLinkUri)
            if (expiresAtMillis != null) putExtra(FlightAlarmReceiver.EXTRA_EXPIRES_AT_MILLIS, expiresAtMillis)
        }
        val pi = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = setAlarm(triggerAtMillis, pi)
        if (BuildConfig.DEBUG) Log.d(TAG, "scheduleAlert: requestCode=$requestCode triggerAtMillis=$triggerAtMillis exact=$canExact")
    }

    /** Returns whether the alarm was registered as exact. */
    private fun setAlarm(triggerAtMillis: Long, pi: PendingIntent): Boolean {
        // Abaixo do Android 12 alarme exato não depende de permissão — canScheduleExactAlarms()
        // nem existe lá. Exigir SDK >= S aqui deixava Android 8–11 sempre em alarme inexato.
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
        return canExact
    }

    companion object {
        const val CHANNEL_ID = "flight_alerts"
        /** AJUSTE (Portão de embarque): a consulta acontece 1 minuto antes do alerta. */
        const val GATE_REFRESH_LEAD_MS = 60_000L
        private const val TAG = "FlightNotificationManager"
    }
}
