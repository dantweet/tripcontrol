package com.dantweet.loungeflightcontrol.data.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseCategory
import com.dantweet.loungeflightcontrol.data.preferences.AppLocaleManager
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.data.repository.PersonRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.domain.usecase.Split2UExportBuilder
import com.dantweet.loungeflightcontrol.domain.usecase.Split2UExportError
import com.dantweet.loungeflightcontrol.domain.usecase.Split2UExportResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Arquivo pronto para entrega: [uri] é `content://` do FileProvider, [json] serve para "Salvar arquivo". */
data class Split2UExportFile(val uri: Uri, val fileName: String, val json: String)

sealed interface Split2UExportOutcome {
    data class Ready(val file: Split2UExportFile) : Split2UExportOutcome
    data class Invalid(val error: Split2UExportError) : Split2UExportOutcome
    data object TripNotFound : Split2UExportOutcome
}

/**
 * AJUSTE (Exportar despesas para o Split2U): lê a viagem, gera o JSON do formato
 * de intercâmbio v1 (ver [Split2UExportBuilder]) e grava em `cache/split2u/`,
 * exposto por FileProvider (nunca `file://`). Cada exportação apaga os arquivos
 * anteriores dessa pasta — o cache só guarda o último arquivo gerado.
 */
@Singleton
class Split2UExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val travelRepository: TravelRepository,
    private val participantRepository: TripParticipantRepository,
    private val personRepository: PersonRepository,
    private val expenseRepository: ExpenseRepository
) {

    suspend fun export(tripId: String, now: Long = System.currentTimeMillis()): Split2UExportOutcome =
        withContext(Dispatchers.IO) {
            val travel = travelRepository.getById(tripId) ?: return@withContext Split2UExportOutcome.TripNotFound
            // AJUSTE (Rodada 12, auditoria Q02): rateios da viagem de uma vez, agrupados por
            // despesa e na mesma ordem das despesas (resultado idêntico ao de antes).
            val (expenses, tripShares) = expenseRepository.getTripExpensesWithShares(tripId)
            val sharesByExpense = tripShares.groupBy { it.expenseId }
            val shares = expenses.flatMap { sharesByExpense[it.id].orEmpty() }
            // Textos (categoria, "Você") no idioma escolhido no app, não no do aparelho.
            val localized = AppLocaleManager.wrap(context, AppLocaleManager.readLanguage(context))
            val result = Split2UExportBuilder.build(
                travel = travel,
                participants = participantRepository.getByTripList(tripId),
                peopleById = personRepository.getAllList().associateBy { it.id },
                expenses = expenses,
                shares = shares,
                exportedAt = now,
                ownerFallbackName = localized.getString(R.string.person_owner_only),
                categoryLabel = { stored ->
                    runCatching { ExpenseCategory.valueOf(stored) }.getOrNull()
                        ?.let { localized.getString(it.labelResId) }
                }
            )
            when (result) {
                is Split2UExportResult.Failure -> Split2UExportOutcome.Invalid(result.error)
                is Split2UExportResult.Success -> {
                    val file = writeToCache(context, result.fileName, result.json)
                    val uri = FileProvider.getUriForFile(context, authority(context), file)
                    Split2UExportOutcome.Ready(Split2UExportFile(uri, result.fileName, result.json))
                }
            }
        }

    companion object {
        const val SPLIT2U_PACKAGE = "com.split2u.app"
        const val MIME_TYPE = "application/json"
        const val CACHE_DIR = "split2u"

        fun authority(context: Context): String = "${context.packageName}.fileprovider"

        /** Grava em `cache/split2u/`, apagando antes os arquivos de exportações anteriores. */
        fun writeToCache(context: Context, fileName: String, json: String): File {
            val dir = File(context.cacheDir, CACHE_DIR).apply {
                mkdirs()
                listFiles()?.forEach { it.delete() }
            }
            return File(dir, fileName).apply { writeText(json, Charsets.UTF_8) }
        }

        /** Intent explícito para o Split2U (só ele recebe), com permissão de leitura da URI. */
        fun buildSplit2UIntent(uri: Uri): Intent = Intent(Intent.ACTION_SEND).apply {
            type = MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            setPackage(SPLIT2U_PACKAGE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        /** Reserva "Compartilhar": seletor do Android com qualquer app que aceite o arquivo. */
        fun buildShareIntent(uri: Uri, chooserTitle: String): Intent = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = MIME_TYPE
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            chooserTitle
        )
    }
}
