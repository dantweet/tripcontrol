package com.dantweet.loungeflightcontrol.data.cloud

import kotlinx.coroutines.flow.first
import androidx.work.WorkManager
import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * AJUSTE (Backup no Modo Viagem — debounce de 30s): executa o backup completo
 * já existente ([CloudBackupManager.backupNow]) depois que o WorkManager libera
 * este trabalho único e atrasado — nunca chamado diretamente pelo salvamento
 * da despesa (ver [ExpenseFormViewModel][com.dantweet.loungeflightcontrol.ui.screens.expense_form.ExpenseFormViewModel]).
 *
 * O debounce em si é feito pelo próprio WorkManager: cada despesa elegível
 * reagenda este trabalho único ([WORK_NAME]) com `ExistingWorkPolicy.REPLACE`
 * e 30s de atraso inicial — reagendar cancela o atraso anterior e recomeça a
 * contagem, então só a última despesa dentro da janela efetivamente dispara
 * este worker, 30s depois de o usuário parar de lançar despesas. Como o
 * agendamento fica persistido pelo próprio WorkManager (mesmo mecanismo já
 * usado por [CloudBackupWorker]/[AlarmReconciliationWorker][com.dantweet.loungeflightcontrol.notifications.AlarmReconciliationWorker]),
 * ele sobrevive ao app ser fechado/processo morto antes dos 30s — não depende
 * de um `delay()` em memória. [CloudBackupManager.backupNow] já gerencia
 * `pendingBackup` internamente (marca em falha, limpa em sucesso) exatamente
 * como qualquer outro disparo de backup — nenhum mecanismo novo de segurança
 * foi criado aqui.
 */
@HiltWorker
class TravelModeBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val cloudBackupManager: CloudBackupManager,
    private val prefs: CloudBackupPreferences
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // AJUSTE (Rodada 12, auditoria S06): a opção e a conta são conferidas de novo na hora do
        // envio — desligar o modo viagem ou sair da conta depois do agendamento não envia nada.
        if (!prefs.travelModeBackupEnabled.first() || prefs.signedInEmail.first().isBlank()) {
            Log.i(TAG, "Travel-mode backup skipped: option off or signed out")
            return Result.success()
        }
        return try {
            when (cloudBackupManager.backupNow(BackupOrigin.TRAVEL_MODE)) {
                // Sem rede ou falha passageira: tenta de novo (o WorkManager espaça as tentativas).
                is CloudSyncResult.Offline, is CloudSyncResult.Error ->
                    if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
                else -> Result.success()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Travel-mode debounced backup failed (${e.javaClass.simpleName})")
            if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "travel_mode_backup_debounce"
        private const val TAG = "CloudBackup"
        private const val MAX_ATTEMPTS = 5

        /**
         * AJUSTE (Rodada 12, auditoria S06): cancela o envio agendado do modo viagem (opção
         * desligada ou saída da conta). Sem WorkManager inicializado (só em testes sem
         * WorkManagerTestInitHelper) não há trabalho a cancelar.
         */
        fun cancelPending(context: Context) {
            try {
                WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            } catch (e: IllegalStateException) {
                Log.d(TAG, "cancelPending: WorkManager não inicializado")
            }
        }
    }
}
