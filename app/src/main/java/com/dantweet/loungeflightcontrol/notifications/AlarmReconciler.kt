package com.dantweet.loungeflightcontrol.notifications

import android.util.Log
import com.dantweet.loungeflightcontrol.BuildConfig
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Re-establishes every alarm that should currently be scheduled (flight
 * alerts + "Prepare as malas"). Alarms are only ever *created* when a
 * flight/trip is saved, or recovered by [BootReceiver] after a reboot or
 * app update — nothing previously re-asserted them at any other point, so
 * an alarm silently dropped by the OS (a revoked exact-alarm permission, an
 * OEM battery optimizer clearing pending alarms, etc.) stayed lost until the
 * user happened to edit that exact flight/trip again. Cancelling and
 * re-scheduling each one is the same idempotent pattern [BootReceiver]
 * already used, so calling this repeatedly is always safe and never
 * duplicates a notification.
 */
@Singleton
class AlarmReconciler @Inject constructor(
    private val flightRepository: FlightRepository,
    private val airlineRepository: AirlineRepository,
    private val travelRepository: TravelRepository,
    private val notificationManager: FlightNotificationManager,
    // AJUSTE (Retrospectiva do ano): o alarme anual é reafirmado junto com os demais.
    private val retrospectiveAlarmScheduler: RetrospectiveAlarmScheduler
) {
    suspend fun rescheduleAll() {
        val today = LocalDate.now().toString()

        // flightId -> travelId, so each flight's alerts deep-link to its trip's Timeline
        // when linked (or Home otherwise) — see FlightNotificationManager.scheduleAlertsForFlight.
        val travelIdByFlightId = travelRepository.getAllCrossRefs().associate { it.flightId to it.travelId }

        val flights = flightRepository.getAllList().filter { it.date >= today }
        flights.forEach { flight ->
            // Voo removido de "Voos Ativos" (oculto) não recebe alertas: sem isto, os
            // alertas cancelados na exclusão voltavam na próxima abertura do app.
            if (flight.hiddenFromActive) {
                notificationManager.cancelAlertsForFlight(flight.id)
                return@forEach
            }
            val airline = airlineRepository.getByIata(flight.airlineIata) ?: return@forEach
            notificationManager.cancelAlertsForFlight(flight.id)
            notificationManager.scheduleAlertsForFlight(flight, airline, travelIdByFlightId[flight.id])
        }

        val travels = travelRepository.getAllList().filter { it.startDate >= today }
        travels.forEach { travel ->
            // AJUSTE ("Prepare as malas" com estado/UF): mesmo formatador de
            // localização já usado em todo o app (Cidade, UF, País).
            val mainDestination = formatCityStateCountry(travel.destinationCity, travel.destinationState, travel.stateCountry)
            notificationManager.cancelBagsAlertForTravel(travel.id)
            notificationManager.scheduleBagsAlertForTravel(travel, mainDestination)
        }

        runCatching { retrospectiveAlarmScheduler.reconcile() }
            .onFailure { Log.w(TAG, "rescheduleAll: retrospective alarm failed", it) }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "rescheduleAll: reconciled ${flights.size} flight(s) and ${travels.size} trip(s)")
        }
    }

    /** AJUSTE (Rodada 12, auditoria B16): ids de voos e viagens que podem ter alarme agendado. */
    data class ScheduledIds(val flightIds: Set<String>, val travelIds: Set<String>)

    suspend fun snapshotIds(): ScheduledIds = ScheduledIds(
        flightIds = flightRepository.getAllList().map { it.id }.toSet(),
        travelIds = travelRepository.getAllList().map { it.id }.toSet()
    )

    /**
     * AJUSTE (Rodada 12, auditoria B16): depois de uma restauração, cancela os alarmes dos voos e
     * viagens que existiam antes ([before]) e deixaram de existir; em seguida reafirma os atuais.
     */
    suspend fun reconcileAfterRestore(before: ScheduledIds) {
        val now = snapshotIds()
        (before.flightIds - now.flightIds).forEach { notificationManager.cancelAlertsForFlight(it) }
        (before.travelIds - now.travelIds).forEach { notificationManager.cancelBagsAlertForTravel(it) }
        rescheduleAll()
    }

    private companion object {
        const val TAG = "AlarmReconciler"
    }
}
