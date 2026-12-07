package com.dantweet.loungeflightcontrol.notifications

import android.util.Log
import com.dantweet.loungeflightcontrol.BuildConfig
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.flight.FlightLookupProvider
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.normalizeGate
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resultado da consulta de portão feita 1 minuto antes de um alerta de embarque.
 * [newStoredGate] não nulo = gravar no cadastro do voo; [gateForText] = portão que
 * entra no texto da notificação (null = texto sem número).
 */
data class GateDecision(val newStoredGate: String?, val gateForText: String?)

/**
 * Regras (AJUSTE Portão de embarque):
 * - Embarque aberto: se a API informar um portão diferente do cadastro, ele é gravado.
 *   A notificação usa o portão do cadastro já atualizado; sem portão, sai sem número.
 * - Embarque encerrando: só mostra o portão quando a API informar um portão diferente
 *   do cadastro (que também é gravado). Igual ou sem informação → texto sem número.
 * "N/A" e vazio contam como "sem portão" (ver [normalizeGate]).
 */
fun decideGate(alert: BoardingAlert, storedGate: String?, apiGate: String?): GateDecision {
    val stored = normalizeGate(storedGate)
    val api = normalizeGate(apiGate)
    val changed = api != null && api != stored
    val newStoredGate = if (changed) api else null
    return when (alert) {
        BoardingAlert.OPEN -> GateDecision(newStoredGate, gateForText = api ?: stored)
        BoardingAlert.CLOSING -> GateDecision(newStoredGate, gateForText = newStoredGate)
    }
}

/**
 * AJUSTE (Portão de embarque): executado por [GateRefreshReceiver] 1 minuto antes de
 * "Embarque aberto" e de "Embarque encerrando". Consulta a mesma API do cadastro de voo,
 * atualiza o portão no cadastro e regrava o texto do alerta, que continua no mesmo
 * horário. Qualquer falha (sem internet, API sem dados, limite de requisições) só
 * significa "sem informação nova": o alerta sai com o que já se sabe.
 */
@Singleton
class GateRefresher @Inject constructor(
    private val flightRepository: FlightRepository,
    private val airlineRepository: AirlineRepository,
    private val travelRepository: TravelRepository,
    private val flightApiPreferences: FlightApiPreferences,
    private val notificationManager: FlightNotificationManager
) {
    suspend fun refresh(flightId: String, alert: BoardingAlert) =
        refresh(flightId, alert, flightApiPreferences.resolveProvider())

    /** [provider] null = consulta desligada nas configurações (só reaproveita o cadastro). */
    internal suspend fun refresh(flightId: String, alert: BoardingAlert, provider: FlightLookupProvider?) {
        val flight = flightRepository.getById(flightId) ?: return
        // Mesma regra do agendamento: voo oculto de "Voos Ativos" não recebe alertas.
        if (flight.hiddenFromActive) return
        val airline = airlineRepository.getByIata(flight.airlineIata) ?: return

        val apiGate = provider?.let { fetchGate(it, flight) }
        val decision = decideGate(alert, flight.gate, apiGate)
        decision.newStoredGate?.let { flightRepository.updateGate(flight.id, it) }

        val linkedTravelId = travelRepository.getAllCrossRefs().firstOrNull { it.flightId == flight.id }?.travelId
        notificationManager.rescheduleBoardingAlert(flight, airline, linkedTravelId, alert, decision.gateForText)
        if (BuildConfig.DEBUG) Log.d(TAG, "refresh: flight=$flightId alert=$alert api=$apiGate decision=$decision")
    }

    private suspend fun fetchGate(provider: FlightLookupProvider, flight: FlightEntity): String? {
        val date = runCatching { LocalDate.parse(flight.date) }.getOrNull() ?: return null
        val result = runCatching {
            provider.lookup(flight.airlineIata, flight.flightNumber.removePrefix(flight.airlineIata), date)
        }.getOrNull()
        return normalizeGate(result?.gate)
    }

    private companion object {
        const val TAG = "GateRefresher"
    }
}
