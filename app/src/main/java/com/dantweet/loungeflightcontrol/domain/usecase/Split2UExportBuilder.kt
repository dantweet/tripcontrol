package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * AJUSTE (Exportar despesas para o Split2U): formato de intercâmbio v1
 * ("split2u-trip-import") — um arquivo = uma viagem. Valores em centavos,
 * datas yyyy-MM-dd, moeda ISO 4217. Os acertos (settlements) NUNCA são
 * enviados: o Split2U recalcula os acertos sozinho. Puro (sem Android),
 * para ser testado em JVM.
 */

@Serializable
data class Split2UExport(
    val format: String,
    val version: Int,
    val source: String,
    val exportedAt: Long,
    val trip: Split2UTrip,
    val people: List<Split2UPerson>,
    val expenses: List<Split2UExpense>
)

@Serializable
data class Split2UTrip(
    val id: String,
    val name: String,
    val currency: String,
    val startDate: String,
    val endDate: String
)

@Serializable
data class Split2UPerson(val id: String, val name: String, val isOwner: Boolean)

@Serializable
data class Split2UExpense(
    val id: String,
    val description: String,
    val amountMinor: Long,
    val currency: String,
    val date: String,
    val paidById: String,
    val category: String?,
    val shares: List<Split2UShare>
)

@Serializable
data class Split2UShare(val personId: String, val amountMinor: Long, val isPaid: Boolean)

/** Por que a viagem não pode ser exportada — cada caso vira uma mensagem na tela. */
enum class Split2UExportError {
    /** Viagem sem nenhuma despesa. */
    NO_EXPENSES,
    /** Despesas em mais de uma moeda (a v1 do formato só aceita uma moeda por viagem). */
    MIXED_CURRENCIES,
    /** Moeda sem código ISO 4217 inequívoco no Trip Control ("Peso" genérico). */
    CURRENCY_WITHOUT_ISO_CODE,
    /** Despesa com valor ≤ 0. */
    INVALID_AMOUNT,
    /** Despesa sem partes ou com soma das partes diferente do valor. */
    SHARES_MISMATCH
}

sealed interface Split2UExportResult {
    data class Success(val export: Split2UExport, val json: String, val fileName: String) : Split2UExportResult
    data class Failure(val error: Split2UExportError) : Split2UExportResult
}

object Split2UExportBuilder {
    const val FORMAT = "split2u-trip-import"
    const val VERSION = 1
    const val SOURCE = "tripcontrol"

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        explicitNulls = true // "category": null precisa aparecer no arquivo
    }

    /**
     * Monta o arquivo de intercâmbio de UMA viagem.
     *
     * - Pessoas: os viajantes da viagem (nome do cadastro global de Pessoas quando
     *   vinculado, senão o nome gravado no viajante), mais qualquer participante que
     *   ainda apareça em despesas/partes mas já tenha sido removido da viagem (com o
     *   nome gravado na própria despesa/parte) — assim todo paidById/personId existe
     *   em `people`. Só um proprietário (`isOwner`).
     * - [categoryLabel] traduz a categoria gravada (nome do enum) para o texto exibido.
     * - [ownerFallbackName] é usado quando o proprietário ainda não definiu o nome.
     */
    fun build(
        travel: TravelEntity,
        participants: List<TripParticipantEntity>,
        peopleById: Map<String, PersonEntity>,
        expenses: List<ExpenseEntity>,
        shares: List<ExpenseShareEntity>,
        exportedAt: Long,
        ownerFallbackName: String,
        categoryLabel: (String) -> String?
    ): Split2UExportResult {
        if (expenses.isEmpty()) return Split2UExportResult.Failure(Split2UExportError.NO_EXPENSES)

        val currencies = expenses.map { it.currency }.distinct()
        if (currencies.size > 1) return Split2UExportResult.Failure(Split2UExportError.MIXED_CURRENCIES)
        val isoCurrency = isoCode(currencies.single())
            ?: return Split2UExportResult.Failure(Split2UExportError.CURRENCY_WITHOUT_ISO_CODE)

        val sharesByExpense = shares.groupBy { it.expenseId }
        expenses.forEach { expense ->
            if (expense.amountMinor <= 0) return Split2UExportResult.Failure(Split2UExportError.INVALID_AMOUNT)
            val expenseShares = sharesByExpense[expense.id].orEmpty()
            if (expenseShares.isEmpty() || expenseShares.sumOf { it.amountMinor } != expense.amountMinor) {
                return Split2UExportResult.Failure(Split2UExportError.SHARES_MISMATCH)
            }
        }

        val people = buildPeople(participants, peopleById, expenses, shares, ownerFallbackName)

        val exportExpenses = expenses
            .sortedWith(compareBy<ExpenseEntity> { it.date }.thenBy { it.createdAt })
            .map { expense ->
                Split2UExpense(
                    id = expense.id,
                    description = expense.description,
                    amountMinor = expense.amountMinor,
                    currency = isoCurrency,
                    date = expense.date,
                    paidById = expense.paidByParticipantId,
                    category = expense.category?.let { categoryLabel(it) ?: it },
                    shares = sharesByExpense[expense.id].orEmpty().map {
                        Split2UShare(personId = it.participantId, amountMinor = it.amountMinor, isPaid = it.isPaid)
                    }
                )
            }

        val tripName = travel.name?.takeIf { it.isNotBlank() } ?: travel.destinationCity
        val export = Split2UExport(
            format = FORMAT,
            version = VERSION,
            source = SOURCE,
            exportedAt = exportedAt,
            trip = Split2UTrip(
                id = travel.id,
                name = tripName,
                currency = isoCurrency,
                startDate = travel.startDate,
                endDate = travel.endDate
            ),
            people = people,
            expenses = exportExpenses
        )
        return Split2UExportResult.Success(
            export = export,
            json = json.encodeToString(Split2UExport.serializer(), export),
            fileName = fileName(tripName, exportedAt)
        )
    }

    /** Código ISO 4217 da moeda gravada; null quando não há código inequívoco ("PESO"). */
    fun isoCode(storedCode: String): String? = when (storedCode) {
        ExpenseCurrency.BRL.code -> "BRL"
        ExpenseCurrency.USD.code -> "USD"
        ExpenseCurrency.EUR.code -> "EUR"
        else -> null
    }

    /** `tripcontrol-split2u-<nome-da-viagem>-YYYYMMDD-HHmmss.json`, nome sem acentos/espaços. */
    fun fileName(tripName: String, exportedAt: Long): String {
        val slug = tripName.normalizeForSearch()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "viagem" }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(exportedAt))
        return "tripcontrol-split2u-$slug-$stamp.json"
    }

    private fun buildPeople(
        participants: List<TripParticipantEntity>,
        peopleById: Map<String, PersonEntity>,
        expenses: List<ExpenseEntity>,
        shares: List<ExpenseShareEntity>,
        ownerFallbackName: String
    ): List<Split2UPerson> {
        val result = LinkedHashMap<String, Split2UPerson>()
        var ownerAssigned = false
        participants
            .sortedWith(compareByDescending<TripParticipantEntity> { it.isOwner }.thenBy { it.createdAt })
            .forEach { participant ->
                val globalName = participant.personId?.let { peopleById[it]?.name }?.takeIf { it.isNotBlank() }
                val isOwner = participant.isOwner && !ownerAssigned
                if (isOwner) ownerAssigned = true
                val name = (globalName ?: participant.name.takeIf { it.isNotBlank() })
                    ?: if (participant.isOwner) ownerFallbackName else participant.id
                result[participant.id] = Split2UPerson(participant.id, name.trim(), isOwner)
            }
        // Participantes já removidos da viagem, mas ainda presentes em despesas antigas.
        expenses.forEach { expense ->
            result.getOrPut(expense.paidByParticipantId) {
                Split2UPerson(expense.paidByParticipantId, expense.paidByName.trim().ifBlank { expense.paidByParticipantId }, false)
            }
        }
        shares.forEach { share ->
            result.getOrPut(share.participantId) {
                Split2UPerson(share.participantId, share.participantName.trim().ifBlank { share.participantId }, false)
            }
        }
        return result.values.toList()
    }
}
