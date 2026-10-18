package com.dantweet.loungeflightcontrol.data.cloud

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
    private val cloudBackupManager: CloudBackupManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            cloudBackupManager.backupNow(BackupOrigin.TRAVEL_MODE)
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Travel-mode debounced backup failed", e)
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "travel_mode_backup_debounce"
        private const val TAG = "CloudBackup"
    }
}
