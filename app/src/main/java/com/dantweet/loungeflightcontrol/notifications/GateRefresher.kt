package com.dantweet.loungeflightcontrol.notifications

import android.util.Log
import com.dantweet.loungeflightcontrol.BuildConfig
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.flight.FlightLookupProvider
import com.dantweet.loungeflightcontrol.data.flight.lookupWithGate
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.normalizeGate
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resultado da consulta de portão feita 1 minuto antes de um alerta.
 * [newStoredGate] não nulo = gravar no cadastro do voo; [gateForText] = portão que
 * entra no texto da notificação (null = texto sem número).
 */
data class GateDecision(val newStoredGate: String?, val gateForText: String?)

/**
 * Regras (AJUSTE Rodada 07):
 * - Hora de ir para o aeroporto e Embarque aberto (os dois que consultam): se a API
 *   informar um portão diferente do cadastro, ele é gravado. A notificação usa o
 *   portão informado, ou o do cadastro; sem nenhum, sai sem número.
 * - Embarque encerrando não consulta: usa o portão do cadastro.
 * "N/A" e vazio contam como "sem portão" (ver [normalizeGate]).
 */
fun decideGate(alert: BoardingAlert, storedGate: String?, apiGate: String?): GateDecision {
    val stored = normalizeGate(storedGate)
    if (alert.refreshRequestOffset == null) return GateDecision(newStoredGate = null, gateForText = stored)
    val api = normalizeGate(apiGate)
    val newStoredGate = if (api != null && api != stored) api else null
    return GateDecision(newStoredGate, gateForText = api ?: stored)
}

/**
 * AJUSTE (Rodada 07): executado por [GateRefreshReceiver] 1 minuto antes de "Hora de ir
 * para o aeroporto" e de "Embarque aberto". Consulta o servidor pedindo o portão
 * (FlightAware), atualiza o portão no cadastro e regrava o texto do alerta, que continua
 * no mesmo horário. Quando o portão muda, os alertas seguintes do voo também são
 * regravados com ele ("Embarque encerrando" usa sempre o portão salvo). Qualquer falha (sem internet, API sem dados, limite de requisições) só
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
        if (alert.refreshRequestOffset == null) return
        val flight = flightRepository.getById(flightId) ?: return
        // Mesma regra do agendamento: voo oculto de "Voos Ativos" não recebe alertas.
        if (flight.hiddenFromActive) return
        // Voo sem companhia cadastrada não tem alertas (mesma regra do agendamento).
        if (airlineRepository.getByIata(flight.airlineIata) == null) return

        val apiGate = provider?.let { fetchGate(it, flight) }
        // AJUSTE (Rodada 12, auditoria B17): relê o voo depois da consulta — se ele foi apagado
        // ou mudou de data, número ou origem enquanto a resposta chegava, nada é gravado.
        val current = flightRepository.getById(flightId) ?: return
        if (current.date != flight.date || current.flightNumber != flight.flightNumber ||
            current.originIata != flight.originIata || current.hiddenFromActive
        ) return
        val decision = decideGate(alert, current.gate, apiGate)
        decision.newStoredGate?.let { flightRepository.updateGate(current.id, it) }

        val linkedTravelId = travelRepository.getAllCrossRefs().firstOrNull { it.flightId == flight.id }?.travelId
        notificationManager.rescheduleBoardingAlert(current, linkedTravelId, alert, decision.gateForText)
        decision.newStoredGate?.let { newGate ->
            BoardingAlert.entries.filter { it.ordinal > alert.ordinal }.forEach { later ->
                notificationManager.rescheduleBoardingAlert(current, linkedTravelId, later, newGate)
            }
        }
        if (BuildConfig.DEBUG) Log.d(TAG, "refresh: flight=$flightId alert=$alert api=$apiGate decision=$decision")
    }

    private suspend fun fetchGate(provider: FlightLookupProvider, flight: FlightEntity): String? {
        val date = runCatching { LocalDate.parse(flight.date) }.getOrNull() ?: return null
        val result = runCatching {
            // AJUSTE (Rodada 11): um 429 ganha mais uma tentativa depois de 1,5 s.
            provider.lookupWithGate(
                flight.airlineIata, flight.flightNumber.removePrefix(flight.airlineIata), date,
                origin = flight.originIata
            )
        }.getOrNull()
        return normalizeGate(result?.gate)
    }

    private companion object {
        const val TAG = "GateRefresher"
    }
}
