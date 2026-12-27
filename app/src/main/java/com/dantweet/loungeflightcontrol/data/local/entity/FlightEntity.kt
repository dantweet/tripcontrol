package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@Entity(tableName = "flights")
@Serializable
data class FlightEntity(
    @PrimaryKey val id: String,
    val airlineIata: String,
    val flightNumber: String,
    val date: String,
    val originIata: String,
    val destinationIata: String,
    val departureTimeLocal: String,
    val isInternational: Boolean,
    val flightType: String,
    val locator: String? = null,
    val createdAt: Long,
    /** UTC offset (minutes) of the origin airport at departure. Null = unknown;
     *  scheduling falls back to the device timezone. Populated by API lookup. */
    val departureUtcOffsetMinutes: Int? = null,
    /** Removed from "Meus Voos Ativos" (manually or by a future cleanup routine)
     *  without deleting the row — a trip's history is the source of truth for a
     *  flight once it's linked to one, so the record must survive independently
     *  of the operational active-flights view. See `isActive()` below. */
    val hiddenFromActive: Boolean = false,
    /** "HH:mm" local to the destination airport. Null for flights saved before
     *  this field existed, or when neither the API nor the user filled it in. */
    val arrivalTimeLocal: String? = null,
    /** Optional, up to 6 chars, e.g. "12A", "14ABC", "EXIT". */
    val seat: String? = null,
    // AJUSTE (Valor pago em dinheiro/milhas): ambos opcionais e independentes —
    // a própria combinação preenchida indica como a passagem foi paga. Sem
    // integração com o módulo de Despesas (ver AJUSTE 4.5). cashAmountMinor
    // usa o mesmo componente/moeda (ExpenseCurrency.code) do resto do app;
    // milesAmount é sempre um inteiro de milhas, nunca monetário.
    val cashAmountMinor: Long? = null,
    val cashCurrency: String? = null,
    val milesAmount: Int? = null,
    // AJUSTE (vínculo Voo → Despesas): id da despesa criada a partir deste
    // voo, se houver — mesma convenção de linkedExpenseId em
    // TravelLodgingEntity/TravelCarRentalEntity/TravelOtherTransportEntity.
    // Sem FK: se a despesa for excluída depois, o vínculo fica só órfão.
    val linkedExpenseId: String? = null,
    // AJUSTE (Portão de embarque, Rodada 07): só automático. Preenchido 1 minuto
    // antes de "Hora de ir para o aeroporto" e de "Embarque aberto" (ver
    // notifications/GateRefresher); null = portão ainda não conhecido. Voos
    // gravados até a v3.3.85 podem ter "N/A", tratado como vazio (normalizeGate).
    val gate: String? = null
)

/** Texto que versões até a 3.3.85 gravavam quando o portão não era conhecido. */
const val GATE_NOT_AVAILABLE = "N/A"

/**
 * Portão "de verdade" ou null — vazio e [GATE_NOT_AVAILABLE] contam como
 * "sem informação" (nunca entram no texto de uma notificação).
 */
fun normalizeGate(raw: String?): String? =
    raw?.trim()?.uppercase()?.takeUnless { it.isEmpty() || it == GATE_NOT_AVAILABLE }

/**
 * Single source of truth for "active" — reused by `FlightsViewModel` ("Meus Voos
 * Ativos"), by the Home "Próximo Voo" card, and by the "Vincular voo existente"
 * picker inside a trip. A flight stops being active on whichever of these two
 * conditions is reached first: the calendar date rolls over, or its scheduled
 * departure instant passes — so a same-day flight disappears the moment it departs,
 * not only at midnight.
 */
fun FlightEntity.isActive(): Boolean = date >= LocalDate.now().toString() && !hiddenFromActive && !hasDeparted()

/**
 * Exact departure instant, same offset-aware calculation used when scheduling
 * notification alarms ([com.dantweet.loungeflightcontrol.notifications.FlightNotificationManager]) —
 * uses the origin airport's UTC offset when known, falling back to the device
 * timezone for legacy/manual flights. Null when the date/time can't be parsed.
 */
fun FlightEntity.departureInstantMillis(): Long? {
    val date = runCatching { LocalDate.parse(this.date) }.getOrNull() ?: return null
    val time = runCatching { LocalTime.parse(departureTimeLocal) }.getOrNull() ?: return null
    val localDateTime = LocalDateTime.of(date, time)
    return departureUtcOffsetMinutes?.let { offsetMin ->
        localDateTime.toInstant(java.time.ZoneOffset.ofTotalSeconds(offsetMin * 60)).toEpochMilli()
    } ?: localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

/** True once the flight's scheduled departure instant has been reached or passed. */
fun FlightEntity.hasDeparted(): Boolean {
    val departureMillis = departureInstantMillis() ?: return false
    return System.currentTimeMillis() >= departureMillis
}
