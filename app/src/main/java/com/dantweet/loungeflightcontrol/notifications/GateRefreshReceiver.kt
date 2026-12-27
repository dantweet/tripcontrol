package com.dantweet.loungeflightcontrol.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AJUSTE (Portão de embarque): alarme disparado 1 minuto antes de "Hora de ir para o
 * aeroporto" e de "Embarque aberto" (Rodada 07). Delega a [GateRefresher] (consulta à API + atualização do
 * cadastro + novo texto do alerta). O broadcast é liberado em no máximo
 * [FINISH_DEADLINE_MS] para não estourar o limite do Android; se a API demorar mais
 * que isso, a consulta segue em segundo plano e o alerta sai com o que já se sabe
 * caso ela não termine antes do horário.
 */
class GateRefreshReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface GateRefreshEntryPoint {
        fun gateRefresher(): GateRefresher
    }

    override fun onReceive(context: Context, intent: Intent) {
        // Portão inativado (GateFeature): consulta agendada pela v3.3.75 não faz nada.
        if (!GateFeature.ENABLED) return
        val flightId = intent.getStringExtra(EXTRA_FLIGHT_ID) ?: return
        val alert = intent.getStringExtra(EXTRA_ALERT)?.let { name -> BoardingAlert.entries.firstOrNull { it.name == name } } ?: return
        // Consulta de "Embarque encerrando" agendada antes da Rodada 07: não consulta mais.
        if (alert.refreshRequestOffset == null) return
        // Disparou atrasado (Doze/economia de bateria) depois do próprio alerta: nada a fazer.
        val displayAt = intent.getLongExtra(EXTRA_DISPLAY_AT_MILLIS, -1L)
        if (displayAt in 1 until System.currentTimeMillis()) return

        val refresher = EntryPointAccessors
            .fromApplication(context.applicationContext, GateRefreshEntryPoint::class.java)
            .gateRefresher()
        val pending = goAsync()
        val finished = AtomicBoolean(false)
        val finish = { if (finished.compareAndSet(false, true)) pending.finish() }

        scope.launch {
            try {
                refresher.refresh(flightId, alert)
            } catch (e: Exception) {
                Log.w(TAG, "gate refresh failed for $flightId/$alert", e)
            } finally {
                finish()
            }
        }
        scope.launch {
            delay(FINISH_DEADLINE_MS)
            finish()
        }
    }

    companion object {
        const val EXTRA_FLIGHT_ID = "gate_refresh_flight_id"
        const val EXTRA_ALERT = "gate_refresh_alert"
        const val EXTRA_DISPLAY_AT_MILLIS = "gate_refresh_display_at_millis"
        private const val FINISH_DEADLINE_MS = 9_000L
        private const val TAG = "GateRefreshReceiver"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
