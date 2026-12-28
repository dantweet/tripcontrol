package com.dantweet.loungeflightcontrol.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.util.Log
import com.dantweet.loungeflightcontrol.BuildConfig
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.departureInstantMillis
import com.dantweet.loungeflightcontrol.data.local.entity.normalizeGate
import com.dantweet.loungeflightcontrol.domain.util.cityNameForIata
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AJUSTE (Portão de embarque): os 3 alertas de um voo que mostram o portão.
 * [alertRequestOffset] é o mesmo deslocamento de requestCode de sempre (+1/+2/+3);
 * [refreshRequestOffset] identifica a consulta de portão de 1 min antes, ou null
 * quando o alerta não consulta.
 *
 * AJUSTE (Rodada 07): consulta só antes de "Hora de ir para o aeroporto" (+5, o
 * código que era da consulta de "Embarque encerrando", que assim é substituída) e
 * antes de "Embarque aberto" (+4). "Embarque encerrando" usa o portão já salvo.
 */
enum class BoardingAlert(val alertRequestOffset: Int, val refreshRequestOffset: Int?) {
    AIRPORT(1, 5),
    OPEN(2, 4),
    CLOSING(3, null)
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

    /**
     * AJUSTE (Rodada 09): canal único das 4 notificações de voo (check-in, ir para
     * o aeroporto, embarque aberto e encerrando) com o som do avião e vibração.
     * O Android não deixa mudar o som de um canal já criado, por isso o ID novo
     * ([CHANNEL_ID]) e a remoção do antigo ([LEGACY_CHANNEL_ID]). Se toca ou vibra
     * é o sistema que decide, pelo modo do celular (normal, vibrar, silencioso/Não perturbe).
     */
    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_desc)
            setSound(
                airplaneSoundUri(context),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(true)
        }
        notificationManager.createNotificationChannel(channel)
        notificationManager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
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

        val baseCode = (flight.id.hashCode() and 0x7FFFFFFF)
        val airlineName = airline.name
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
            ownerFlightId = flight.id,
        )
        // AJUSTE (Rodada 07): "Hora de ir para o aeroporto", "Embarque aberto" e
        // "Embarque encerrando" saem com o portão salvo no voo, se houver; as
        // consultas de 1 min antes (ver GateRefresher) atualizam o texto.
        val storedGate = if (gateEnabled) normalizeGate(flight.gate) else null
        BoardingAlert.entries.forEach { alert ->
            scheduleBoardingAlert(flight, deepLinkUri, alert, storedGate)
        }

        // Portão inativado (GateFeature): sem consultas de 1 min antes.
        if (!gateEnabled) return

        // AJUSTE (Rodada 07): consulta à API 1 minuto antes de "Hora de ir para o
        // aeroporto" e de "Embarque aberto". Os 4 alertas acima continuam nos
        // mesmos horários de sempre.
        BoardingAlert.entries.forEach { alert ->
            val refreshOffset = alert.refreshRequestOffset ?: return@forEach
            val displayAt = boardingTriggerMillis(flight, departureMillis, alert)
            scheduleGateRefresh(
                requestCode = baseCode + refreshOffset,
                triggerAtMillis = displayAt - GATE_REFRESH_LEAD_MS,
                flightId = flight.id,
                alert = alert,
                displayAtMillis = displayAt
            )
        }
    }

    /**
     * AJUSTE (Portão de embarque): regrava o alerta [alert] com o texto
     * do [gate] informado. Mesmo requestCode e mesmo horário de
     * [scheduleAlertsForFlight] — só o texto muda; se o horário já passou, nada é feito.
     */
    fun rescheduleBoardingAlert(flight: FlightEntity, linkedTravelId: String?, alert: BoardingAlert, gate: String?) {
        scheduleBoardingAlert(flight, deepLinkFor(linkedTravelId), alert, gate)
    }

    /**
     * AJUSTE (Rodada 10): corpo curto das 3 notificações de embarque — destino
     * "Cidade (SIGLA)", portão quando conhecido e horário "09h"/"09h35" (EN "9:00").
     * Companhia e número do voo ficam no título.
     */
    fun boardingAlertBody(flight: FlightEntity, alert: BoardingAlert, gate: String?): String {
        val realGate = normalizeGate(gate)
        val destination = destinationLabel(flight.destinationIata)
        val time = notificationTime(flight.departureTimeLocal)
        val (withGate, withoutGate) = when (alert) {
            BoardingAlert.AIRPORT -> R.string.notif_airport_body_gate to R.string.notif_airport_body
            BoardingAlert.OPEN -> R.string.notif_boarding_open_body_gate to R.string.notif_boarding_open_body
            BoardingAlert.CLOSING -> R.string.notif_boarding_closing_body_gate to R.string.notif_boarding_closing_body
        }
        return if (realGate != null) context.getString(withGate, destination, realGate, time)
        else context.getString(withoutGate, destination, time)
    }

    /** "São Paulo (CGH)"; sem cidade conhecida, só a sigla. */
    private fun destinationLabel(iata: String): String {
        val code = iata.trim().uppercase()
        return cityNameForIata(context, code, keepAirportDetail = false)?.let { "$it ($code)" } ?: code
    }

    /**
     * Horário das notificações de embarque — "09h" / "09h35" (PT/ES) e
     * "9:00" / "9:35" (EN), pelos recursos do idioma (desde a Rodada 08 no texto
     * com portão; na Rodada 10 em todos). Valor fora de HH:mm sai como está gravado.
     */
    private fun notificationTime(hhmm: String): String {
        val parts = hhmm.trim().split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()
        val minute = parts.getOrNull(1)?.toIntOrNull()
        if (parts.size != 2 || hour == null || minute == null || hour !in 0..23 || minute !in 0..59) return hhmm
        return if (minute == 0) context.getString(R.string.notif_gate_time_hour, hour)
        else context.getString(R.string.notif_gate_time_hour_minute, hour, minute)
    }

    private fun scheduleBoardingAlert(flight: FlightEntity, deepLinkUri: String, alert: BoardingAlert, gate: String?) {
        val departureMillis = flight.departureInstantMillis() ?: return
        val title = when (alert) {
            BoardingAlert.AIRPORT -> context.getString(R.string.notif_airport_title, flight.flightNumber)
            BoardingAlert.OPEN -> context.getString(R.string.notif_boarding_open_title, flight.flightNumber)
            BoardingAlert.CLOSING -> context.getString(R.string.notif_boarding_closing_title, flight.flightNumber)
        }
        scheduleAlert(
            requestCode = (flight.id.hashCode() and 0x7FFFFFFF) + alert.alertRequestOffset,
            triggerAtMillis = boardingTriggerMillis(flight, departureMillis, alert),
            title = title,
            body = boardingAlertBody(flight, alert, gate),
            deepLinkUri = deepLinkUri,
            expiresAtMillis = departureMillis,
            ownerFlightId = flight.id,
        )
    }

    /**
     * Ir para o aeroporto: 4 h (internacional) / 3 h (nacional) antes; embarque aberto:
     * 80 / 50 min; encerrando: 50 / 30 min.
     */
    private fun boardingTriggerMillis(flight: FlightEntity, departureMillis: Long, alert: BoardingAlert): Long {
        val minutes = when (alert) {
            BoardingAlert.AIRPORT -> airportAlertLeadMinutes(flight.isInternational)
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
        // AJUSTE (Portão de embarque): consultas de 1 min antes (+4/+5).
        BoardingAlert.entries.mapNotNull { it.refreshRequestOffset }.forEach { offset ->
            val pi = PendingIntent.getBroadcast(
                context, baseCode + offset, Intent(context, GateRefreshReceiver::class.java),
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
            deepLinkUri = "loungeflightcontrol://travel/${travel.id}",
            ownerTravelId = travel.id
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
        expiresAtMillis: Long? = null,
        // AJUSTE (Rodada 12, auditoria B16): de quem é o alarme — o receptor confere se ainda existe.
        ownerFlightId: String? = null,
        ownerTravelId: String? = null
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
            if (ownerFlightId != null) putExtra(FlightAlarmReceiver.EXTRA_FLIGHT_ID, ownerFlightId)
            if (ownerTravelId != null) putExtra(FlightAlarmReceiver.EXTRA_TRAVEL_ID, ownerTravelId)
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
        /** AJUSTE (Rodada 09): canal com o som do avião; substitui [LEGACY_CHANNEL_ID]. */
        const val CHANNEL_ID = "flight_alerts_v2"
        /** Canal até a v4.0.1 (som padrão do sistema), apagado em [createChannel]. */
        const val LEGACY_CHANNEL_ID = "flight_alerts"

        /** "Hora de ir para o aeroporto": 3 h antes no nacional, 4 h no internacional. */
        fun airportAlertLeadMinutes(isInternational: Boolean): Int = if (isInternational) 4 * 60 else 3 * 60

        /**
         * AJUSTE (Rodada 10): no cadastro ("Buscar voo"), o portão é pedido só quando
         * a consulta de "ir para o aeroporto" já passou e o voo ainda não decolou.
         */
        fun isWithinCadastroGateWindow(departureMillis: Long, isInternational: Boolean, nowMillis: Long): Boolean =
            nowMillis >= departureMillis - airportAlertLeadMinutes(isInternational) * 60_000L && nowMillis < departureMillis

        fun airplaneSoundUri(context: Context): Uri =
            Uri.parse("android.resource://${context.packageName}/${R.raw.airplane}")
        /** AJUSTE (Portão de embarque): a consulta acontece 1 minuto antes do alerta. */
        const val GATE_REFRESH_LEAD_MS = 60_000L
        private const val TAG = "FlightNotificationManager"
    }
}
