package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dantweet.loungeflightcontrol.R
import kotlinx.serialization.Serializable

/**
 * A trip expense. [paidByParticipantId] deliberately has NO FK to
 * `trip_participants` — a [TripParticipantEntity] can be removed from a trip
 * (see AJUSTE Viajantes), and an old expense must keep showing who paid even
 * after that ("preservar histórico"). [paidByName] snapshots the full name at
 * save time for the same reason: it survives the participant row's removal
 * without any join/fallback logic.
 *
 * [amountMinor] is the total value in the currency's minor unit (cents) —
 * never a Double, so rounding is always exact.
 */
@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = TravelEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tripId")]
)
@Serializable
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val tripId: String,
    val description: String,
    val amountMinor: Long,
    /** [ExpenseCurrency.code] — "BRL" | "USD" | "PESO" | "EUR". */
    val currency: String,
    /** ISO "yyyy-MM-dd", same format used by [TravelEntity.startDate]/etc. */
    val date: String,
    val paidByParticipantId: String,
    val paidByName: String,
    /** "EQUAL" | "CUSTOM" — see [Companion]. */
    val splitMode: String = EQUAL,
    val createdAt: Long = System.currentTimeMillis(),
    /** AJUSTE 6: [ExpenseCategory] name, or null (nenhuma categoria escolhida —
     *  despesas já existentes antes deste ajuste ficam assim, sem categoria). */
    val category: String? = null
) {
    companion object {
        const val EQUAL = "EQUAL"
        const val CUSTOM = "CUSTOM"
    }
}

/** AJUSTE 6: categorias de despesa — mesmo padrão de [TravelGuideCategory]
 *  (chips selecionáveis em FlowRow via AppChip no formulário).
 *  AJUSTE (reorganização das categorias): ordem de declaração = ordem exibida
 *  na UI ([ExpenseFormScreen] itera `entries` diretamente); persistência é
 *  por `.name`, nunca por ordinal, então reordenar/inserir aqui não afeta
 *  despesas já salvas. FLIGHTS e EVENTS são categorias novas; as demais
 *  preservam seu significado original. */
enum class ExpenseCategory(@StringRes val labelResId: Int) {
    FOOD(R.string.expense_category_food),
    TRANSPORT(R.string.expense_category_transport),
    LODGING(R.string.expense_category_lodging),
    FLIGHTS(R.string.expense_category_flights),
    SHOPPING(R.string.expense_category_shopping),
    LEISURE(R.string.expense_category_leisure),
    EVENTS(R.string.expense_category_events),
    HEALTH(R.string.expense_category_health),
    OTHER(R.string.expense_category_other)
}
