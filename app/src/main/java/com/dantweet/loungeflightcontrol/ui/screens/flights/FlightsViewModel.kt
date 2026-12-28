package com.dantweet.loungeflightcontrol.ui.screens.flights

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.flight.FlightApiRateLimitException
import com.dantweet.loungeflightcontrol.data.flight.FlightLookupProvider
import com.dantweet.loungeflightcontrol.data.flight.GATE_RETRY_DELAY_MS
import com.dantweet.loungeflightcontrol.data.flight.lookupWithGate
import com.dantweet.loungeflightcontrol.data.flight.FlightLookupResult
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.isActive
import com.dantweet.loungeflightcontrol.data.local.entity.normalizeGate
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.util.MoneyInput
import com.dantweet.loungeflightcontrol.notifications.FlightNotificationManager
import com.dantweet.loungeflightcontrol.notifications.GateFeature
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZoneId
import java.time.LocalTime
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject

/** Re-emits every 30s so [FlightsViewModel.uiState] re-evaluates "Voos Ativos" as
 *  time passes, without waiting for a Room change — a flight that just departed must
 *  drop out of the list on its own, not only after the user edits/adds something.
 *  Same rule and same mechanism as [com.dantweet.loungeflightcontrol.ui.screens.home.HomeViewModel]'s "Próximo Voo". */
private val activeFlightsTicker = flow {
    while (true) {
        emit(Unit)
        delay(30_000L)
    }
}

data class FlightWithAirline(
    val flight: FlightEntity,
    val airline: AirlineEntity?,
    val travel: TravelEntity? = null
)

enum class FlightType(@StringRes val labelResId: Int) {
    IDA(R.string.flight_type_outbound),
    VOLTA(R.string.flight_type_return),
    CONEXAO(R.string.flight_type_connection)
}

/** What "Salvar Voo" should do after persisting the current flight. */
enum class SaveFlightAction {
    EXIT,
    ADD_RETURN,
    ADD_CONNECTION
}

sealed class LookupState {
    object Idle : LookupState()
    object Loading : LookupState()
    object Found : LookupState()
    object NotFound : LookupState()
    data class ApiError(val message: String) : LookupState()
    // AJUSTE (mensagem amigável no limite de requisições): HTTP 429 do provider,
    // exibido com uma mensagem própria em vez do texto técnico da API.
    object RateLimited : LookupState()
}

data class FlightFormState(
    val editingFlightId: String? = null,
    val selectedAirlineIata: String = "",
    val date: String = "",
    val flightNumberSuffix: String = "",
    val locator: String = "",
    // AJUSTE (Valor pago em dinheiro/milhas): ambos opcionais e independentes —
    // sem integração com Despesas (ver AJUSTE 4.5). cashAmountRawText usa o
    // mesmo componente/moeda do resto do app; milesRawText é sempre inteiro.
    val cashAmountRawText: String = "",
    val cashCurrency: ExpenseCurrency = ExpenseCurrency.BRL,
    val milesRawText: String = "",
    val seat: String = "",
    // AJUSTE (Portão de embarque): opcional; a busca na API preenche com o
    // portão ou "N/A"; ao salvar, vazio vira "N/A".
    val gate: String = "",
    val originIata: String = "",
    val destinationIata: String = "",
    val departureTime: String = "",
    val arrivalTime: String = "",
    val isInternational: Boolean = false,
    val flightType: FlightType = FlightType.IDA,
    val departureUtcOffsetMinutes: Int? = null,
    val lookupState: LookupState = LookupState.Idle,
    val isSaving: Boolean = false,
    // AJUSTE (Rodada 12, auditoria B20): foto dos campos gravados no momento em que o formulário
    // abriu (já com o que veio preenchido, como na volta e na conexão). Null = formulário vazio.
    val initialSnapshot: List<Any?>? = null,
    // Set only when the form was opened from within a trip — constrains the
    // flight's date to the trip's period. Null outside that context (e.g.
    // "Voos Ativos"), where past/future dates remain freely selectable.
    val travelStartDate: String? = null,
    val travelEndDate: String? = null
) {
    val fullFlightNumber: String
        get() = if (flightNumberSuffix.isBlank()) "" else selectedAirlineIata + flightNumberSuffix

    val canLookup: Boolean
        get() = selectedAirlineIata.isNotBlank() && date.isNotBlank() && flightNumberSuffix.isNotBlank()

    val dateInTravelRange: Boolean
        get() = (travelStartDate == null || date >= travelStartDate) && (travelEndDate == null || date <= travelEndDate)

    val canSave: Boolean
        get() = selectedAirlineIata.isNotBlank() && date.isNotBlank() &&
            originIata.isNotBlank() &&
            destinationIata.isNotBlank() && isValidTime(departureTime) &&
            (arrivalTime.isBlank() || isValidTime(arrivalTime.trim())) && !isSaving && dateInTravelRange

    // AJUSTE (Rodada 12, auditoria B20): qualquer campo gravado diferente da foto inicial —
    // inclusive assento, valor, moeda, milhas, portão, tipo e internacional.
    val hasUnsavedChanges: Boolean
        get() = persistedFields() != (initialSnapshot ?: EMPTY_SNAPSHOT)

    /** Todos os campos que o salvamento grava no voo, na mesma ordem sempre. */
    fun persistedFields(): List<Any?> = listOf(
        selectedAirlineIata, date, flightNumberSuffix, locator, cashAmountRawText, cashCurrency,
        milesRawText, seat, gate, originIata, destinationIata, departureTime, arrivalTime,
        isInternational, flightType, departureUtcOffsetMinutes
    )

    /** Mesmo estado, com a foto inicial tirada agora. */
    fun withSnapshot(): FlightFormState = copy(initialSnapshot = persistedFields())

    private companion object {
        val EMPTY_SNAPSHOT: List<Any?> = FlightFormState().persistedFields()
    }

    // AJUSTE (Rodada 12, auditoria B15): "25:90" tinha o formato certo e passava; agora o horário
    // precisa existir de verdade.
    private fun isValidTime(t: String): Boolean =
        t.matches(Regex("\\d{2}:\\d{2}")) && runCatching { LocalTime.parse(t) }.isSuccess
}

data class FlightsUiState(
    val flights: List<FlightWithAirline> = emptyList(),
    val airlines: List<AirlineEntity> = emptyList(),
    val form: FlightFormState = FlightFormState()
)

@HiltViewModel
class FlightsViewModel @Inject constructor(
    private val flightRepository: FlightRepository,
    private val airlineRepository: AirlineRepository,
    private val travelRepository: TravelRepository,
    private val notificationManager: FlightNotificationManager,
    private val flightApiPreferences: FlightApiPreferences
) : ViewModel() {

    private val _form = MutableStateFlow(FlightFormState())

    // Emitted after a flight is persisted, carrying its id — lets callers outside
    // this screen (e.g. the "Minhas Viagens" new-flight flow, which embeds this
    // same form) know which flight to link, without changing saveFlight()'s signature.
    private val _savedFlightIdEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val savedFlightIdEvents: SharedFlow<String> = _savedFlightIdEvents

    // AJUSTE (despesa única de voos — momento da pergunta): acumula os voos
    // salvos desde a última vez que o formulário foi aberto do zero
    // (openAddForm/openEditForm) até "Salvar e sair" (SaveFlightAction.EXIT)
    // — cobre ida + volta + conexões de uma mesma operação de cadastro.
    // openNextForm() (Adicionar Volta/Conexão) NUNCA limpa esta lista.
    private val operationFlights = mutableListOf<FlightEntity>()

    // Emitido só quando a operação é encerrada via "Salvar e sair" — nunca ao
    // salvar para "Adicionar Volta"/"Adicionar Conexão" — com todos os voos
    // salvos nessa operação (1 ou mais). Quem decide se/como perguntar sobre
    // a despesa (TravelDetailViewModel.resolveFlightExpenseAction) é quem
    // consome este evento, não esta tela.
    private val _flightOperationFinishedEvents = MutableSharedFlow<List<FlightEntity>>(extraBufferCapacity = 1)
    val flightOperationFinishedEvents: SharedFlow<List<FlightEntity>> = _flightOperationFinishedEvents

    val uiState: StateFlow<FlightsUiState> = combine(
        flightRepository.getAll(),
        airlineRepository.getAll(),
        combine(_form, activeFlightsTicker) { form, _ -> form },
        travelRepository.getAll(),
        travelRepository.getAllCrossRefsFlow()
    ) { flights, airlines, form, travels, crossRefs ->
        val airlineMap = airlines.associateBy { it.iata }
        val travelMap = travels.associateBy { it.id }
        val active = flights.filter { it.isActive() }
        FlightsUiState(
            flights = active.map { flight ->
                val travelId = crossRefs.firstOrNull { it.flightId == flight.id }?.travelId
                FlightWithAirline(flight, airlineMap[flight.airlineIata], travelId?.let { travelMap[it] })
            },
            airlines = airlines,
            form = form
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FlightsUiState()
    )


    // ── Form open/close ──────────────────────────────────────────

    fun openAddForm(initialDate: String? = null, travelStartDate: String? = null, travelEndDate: String? = null) {
        // AJUSTE (despesa única de voos): nova operação de cadastro começando
        // do zero — qualquer resíduo de uma operação anterior não finalizada
        // (ex.: usuário saiu sem "Salvar e sair") é descartado aqui.
        operationFlights.clear()
        cancelLookup()
        _form.update { FlightFormState(date = initialDate.orEmpty(), travelStartDate = travelStartDate, travelEndDate = travelEndDate).withSnapshot() }
    }

    fun openEditForm(flight: FlightEntity, travelStartDate: String? = null, travelEndDate: String? = null) {
        operationFlights.clear()
        cancelLookup()
        _form.update {
            FlightFormState(
                editingFlightId = flight.id,
                selectedAirlineIata = flight.airlineIata,
                date = flight.date,
                flightNumberSuffix = flight.flightNumber.removePrefix(flight.airlineIata),
                locator = flight.locator ?: "",
                cashAmountRawText = flight.cashAmountMinor?.let { MoneyInput.fromMinor(it) } ?: "",
                cashCurrency = flight.cashCurrency?.let { ExpenseCurrency.fromCode(it) } ?: ExpenseCurrency.BRL,
                milesRawText = flight.milesAmount?.toString() ?: "",
                seat = flight.seat ?: "",
                gate = normalizeGate(flight.gate).orEmpty(),
                originIata = flight.originIata,
                destinationIata = flight.destinationIata,
                departureTime = flight.departureTimeLocal,
                arrivalTime = flight.arrivalTimeLocal.orEmpty(),
                isInternational = flight.isInternational,
                flightType = FlightType.entries.firstOrNull { it.name == flight.flightType } ?: FlightType.IDA,
                departureUtcOffsetMinutes = flight.departureUtcOffsetMinutes,
                travelStartDate = travelStartDate,
                travelEndDate = travelEndDate
            ).withSnapshot()
        }
    }

    fun dismissForm() {
        cancelLookup()
        _form.update { FlightFormState() }
    }

    // ── AJUSTE (Rodada 12, auditoria B13): só a busca mais recente pode preencher o formulário ──
    private var lookupJob: Job? = null
    private var lookupGeneration = 0L

    /** Cancela a busca em andamento; uma resposta atrasada dela não é mais aplicada. */
    private fun cancelLookup() {
        lookupGeneration++
        lookupJob?.cancel()
        lookupJob = null
    }

    // ── Form field updates ───────────────────────────────────────

    fun setAirline(iata: String) {
        cancelLookup()
        _form.update { it.copy(selectedAirlineIata = iata, lookupState = LookupState.Idle) }
    }

    fun setDate(date: String) {
        cancelLookup()
        // Changing the date invalidates a lookup-derived offset (DST boundaries)
        _form.update { it.copy(date = date, departureUtcOffsetMinutes = null, lookupState = LookupState.Idle) }
    }

    fun setFlightNumberSuffix(suffix: String) {
        cancelLookup()
        _form.update { it.copy(flightNumberSuffix = suffix, lookupState = LookupState.Idle) }
    }

    fun setLocator(value: String) {
        _form.update { it.copy(locator = value.uppercase().take(16)) }
    }

    fun setCashAmountRawText(value: String) {
        _form.update { it.copy(cashAmountRawText = MoneyInput.sanitize(value)) }
    }

    fun setCashCurrency(value: ExpenseCurrency) {
        _form.update { it.copy(cashCurrency = value) }
    }

    /** AJUSTE (Valor pago em milhas): somente dígitos, sempre inteiro — nunca decimal, nunca moeda. */
    fun setMilesRawText(value: String) {
        _form.update { it.copy(milesRawText = value.filter { c -> c.isDigit() }.take(9)) }
    }

    fun setSeat(value: String) {
        val filtered = value.uppercase().filter { it.isLetterOrDigit() }.take(6)
        _form.update { it.copy(seat = filtered) }
    }

    fun triggerManualLookup() {
        val state = _form.value
        if (!state.canLookup) return
        // Nova busca substitui a anterior (que é cancelada).
        cancelLookup()
        val generation = lookupGeneration
        lookupJob = viewModelScope.launch { performLookup(generation) }
    }

    fun setOrigin(iata: String) {
        // Changing the origin airport invalidates a lookup-derived offset
        _form.update { it.copy(originIata = iata.uppercase().take(4), departureUtcOffsetMinutes = null) }
    }

    fun setDestination(iata: String) {
        _form.update { it.copy(destinationIata = iata.uppercase().take(4)) }
    }

    fun setDepartureTime(time: String) {
        _form.update { it.copy(departureTime = time) }
    }

    fun setArrivalTime(time: String) {
        _form.update { it.copy(arrivalTime = time) }
    }

    fun setInternational(value: Boolean) {
        _form.update { it.copy(isInternational = value) }
    }

    fun setFlightType(type: FlightType) {
        _form.update { it.copy(flightType = type) }
    }

    // ── API Lookup (manual-only) ─────────────────────────────────

    private suspend fun performLookup(generation: Long) {
        val state = _form.value
        // Só aplica se esta ainda é a busca atual (nada mudou em companhia, número ou data).
        fun isCurrent() = generation == lookupGeneration
        if (isCurrent()) _form.update { it.copy(lookupState = LookupState.Loading) }
        val provider = flightApiPreferences.resolveProvider()
        if (provider == null) {
            if (isCurrent()) _form.update { it.copy(lookupState = LookupState.NotFound) }
            return
        }
        val date = runCatching { LocalDate.parse(state.date) }.getOrNull()
        if (date == null) {
            if (isCurrent()) _form.update { it.copy(lookupState = LookupState.NotFound) }
            return
        }
        // AJUSTE (mensagem amigável no limite de requisições): 429 tratado à
        // parte, antes do catch-all genérico — todo o resto continua caindo
        // em NotFound exatamente como antes.
        val result: FlightLookupResult? = try {
            provider.lookup(state.selectedAirlineIata, state.flightNumberSuffix, date)
        } catch (e: FlightApiRateLimitException) {
            if (isCurrent()) _form.update { it.copy(lookupState = LookupState.RateLimited) }
            return
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

        if (result != null) {
            val international = result.originCountryCode != result.destinationCountryCode
            val apiGate = fetchGateIfNearDeparture(provider, state, date, result, international)
            if (isCurrent()) _form.update {
                it.copy(
                    lookupState = LookupState.Found,
                    originIata = result.originIata,
                    destinationIata = result.destinationIata,
                    departureTime = result.departureTimeLocal,
                    arrivalTime = result.arrivalTimeLocal ?: it.arrivalTime,
                    isInternational = international,
                    departureUtcOffsetMinutes = result.departureUtcOffsetMinutes,
                    // AJUSTE (Rodada 10): perto da partida o portão já vem na busca;
                    // fora disso o campo fica como estava (só as notificações preenchem).
                    gate = apiGate ?: it.gate
                )
            }
        } else {
            if (isCurrent()) _form.update { it.copy(lookupState = LookupState.NotFound) }
        }
    }

    /**
     * AJUSTE (Rodada 10): se a consulta de "Hora de ir para o aeroporto" (3 h antes
     * no nacional, 4 h no internacional) já passou e o voo ainda não decolou, faz
     * uma segunda consulta pedindo o portão. Sem portão na resposta ou com erro,
     * devolve `null` e o campo segue vazio — a busca do voo nunca falha por causa disso.
     */
    private suspend fun fetchGateIfNearDeparture(
        provider: FlightLookupProvider,
        state: FlightFormState,
        date: LocalDate,
        result: FlightLookupResult,
        international: Boolean
    ): String? {
        if (!GateFeature.ENABLED) return null
        val time = runCatching { LocalTime.parse(result.departureTimeLocal) }.getOrNull() ?: return null
        val local = LocalDateTime.of(date, time)
        val departureMillis = result.departureUtcOffsetMinutes?.let {
            local.toInstant(ZoneOffset.ofTotalSeconds(it * 60)).toEpochMilli()
        } ?: local.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (!FlightNotificationManager.isWithinCadastroGateWindow(departureMillis, international, System.currentTimeMillis())) return null
        // AJUSTE (Rodada 11): espera 1,5 s depois da busca normal (a AeroDataBox recusa
        // duas consultas no mesmo segundo) e tenta de novo uma vez se vier 429.
        val withGate = try {
            provider.lookupWithGate(
                state.selectedAirlineIata, state.flightNumberSuffix, date,
                initialDelayMs = GATE_RETRY_DELAY_MS,
                origin = result.originIata
            )
        } catch (e: FlightApiRateLimitException) {
            // O provedor só lança o limite de requisições; outros erros já voltam como null.
            null
        }
        return normalizeGate(withGate?.gate)
    }

    // ── Save / Delete ────────────────────────────────────────────

    fun saveFlight(action: SaveFlightAction = SaveFlightAction.EXIT) {
        val state = _form.value
        if (!state.canSave) return
        _form.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val id = state.editingFlightId ?: UUID.randomUUID().toString()
            // Campos que o formulário não edita precisam sobreviver à edição: sem
            // isto, salvar um voo já existente apagava o vínculo com a despesa
            // (linkedExpenseId) — fazendo o app oferecer "criar despesa" de novo —
            // e fazia um voo oculto reaparecer em "Voos Ativos".
            val existing = state.editingFlightId?.let { flightRepository.getById(it) }
            val entity = FlightEntity(
                id = id,
                airlineIata = state.selectedAirlineIata,
                flightNumber = state.fullFlightNumber,
                date = state.date,
                originIata = state.originIata.uppercase(),
                destinationIata = state.destinationIata.uppercase(),
                departureTimeLocal = state.departureTime,
                isInternational = state.isInternational,
                flightType = state.flightType.name,
                locator = state.locator.trim().ifBlank { null },
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                // AJUSTE (Rodada 12, auditoria B15): fuso fora de −12 h…+14 h é descartado.
                departureUtcOffsetMinutes = state.departureUtcOffsetMinutes?.takeIf { it in -720..840 },
                hiddenFromActive = existing?.hiddenFromActive ?: false,
                linkedExpenseId = existing?.linkedExpenseId,
                arrivalTimeLocal = state.arrivalTime.trim().ifBlank { null },
                seat = state.seat.trim().ifBlank { null },
                cashAmountMinor = MoneyInput.parseToMinor(state.cashAmountRawText),
                cashCurrency = if (MoneyInput.parseToMinor(state.cashAmountRawText) != null) state.cashCurrency.code else null,
                milesAmount = state.milesRawText.trim().toIntOrNull(),
                // AJUSTE (Rodada 07/10): campo só leitura — vem das consultas das
                // notificações ou da busca perto da partida; senão mantém o gravado.
                gate = normalizeGate(state.gate) ?: normalizeGate(existing?.gate)
            )
            notificationManager.cancelAlertsForFlight(id)
            // `save()` compiles to INSERT OR REPLACE, which SQLite executes as a
            // DELETE of the conflicting row followed by an INSERT — for an existing
            // flight, that delete cascades (ON DELETE CASCADE) and silently drops
            // its travel_flight link before the row is reinserted. Editing must go
            // through a real UPDATE so the linked travel's cross-reference survives.
            if (state.editingFlightId != null) {
                flightRepository.update(entity)
            } else {
                flightRepository.save(entity)
            }
            val airline = airlineRepository.getByIata(entity.airlineIata)
            // Voo oculto de "Voos Ativos" não recebe alertas (mesma regra de AlarmReconciler).
            if (airline != null && !entity.hiddenFromActive) {
                // Deep-links the 4 flight alerts to the linked trip's Timeline when this
                // flight belongs to one, or Home otherwise (see FlightAlarmReceiver).
                val linkedTravelId = travelRepository.getAllCrossRefs().firstOrNull { it.flightId == id }?.travelId
                notificationManager.scheduleAlertsForFlight(entity, airline, linkedTravelId)
            }
            _savedFlightIdEvents.emit(id)
            // AJUSTE (despesa única de voos — momento da pergunta): o voo
            // recém-salvo sempre entra na operação em andamento; só ao
            // "Salvar e sair" a operação é considerada concluída e o
            // snapshot completo (ida + volta + conexões) é emitido.
            operationFlights.add(entity)
            when (action) {
                SaveFlightAction.EXIT -> {
                    val finishedOperation = operationFlights.toList()
                    operationFlights.clear()
                    dismissForm()
                    _flightOperationFinishedEvents.emit(finishedOperation)
                }
                SaveFlightAction.ADD_RETURN -> openNextForm(entity, state, FlightType.VOLTA, swapOriginDestination = true)
                SaveFlightAction.ADD_CONNECTION -> openNextForm(entity, state, FlightType.CONEXAO, swapOriginDestination = false, copyDate = true)
            }
        }
    }

    /**
     * Pre-fills a new flight form right after saving [previous], to speed up
     * sequential entry of a return or connection — a pure screen-flow
     * convenience: [previous] is already persisted independently, and
     * abandoning this new form leaves it untouched. Same airline/locator as
     * [previous]; origin is always [previous]'s destination; destination is
     * [previous]'s origin for a return (swapped) or blank for a connection
     * (filled in by the user). [copyDate] additionally pre-fills the same date
     * as [previous] — only for connections, never for a return — and remains a
     * plain initial value the user can still change freely afterwards. Never
     * creates any grouping/parent record.
     *
     * AJUSTE (data do voo de volta): quando não é [copyDate] (ou seja, o caso
     * "Adicionar Volta") e o voo está associado a uma viagem, pré-preenche com
     * [FlightFormState.travelEndDate] — a data final já usada para limitar
     * `dateInTravelRange` — em vez de deixar em branco. Fora de uma viagem
     * (`travelEndDate == null`), continua em branco como antes.
     */
    private fun openNextForm(
        previous: FlightEntity,
        previousState: FlightFormState,
        type: FlightType,
        swapOriginDestination: Boolean,
        copyDate: Boolean = false
    ) {
        cancelLookup()
        _form.update {
            FlightFormState(
                selectedAirlineIata = previous.airlineIata,
                locator = previous.locator.orEmpty(),
                date = if (copyDate) previous.date else previousState.travelEndDate.orEmpty(),
                originIata = previous.destinationIata,
                destinationIata = if (swapOriginDestination) previous.originIata else "",
                flightType = type,
                travelStartDate = previousState.travelStartDate,
                travelEndDate = previousState.travelEndDate
            ).withSnapshot()
        }
    }

    /**
     * "Meus Voos Ativos" is only an operational view — the trip is the source of
     * truth for a flight's history once it's linked to one. Deleting from here
     * never removes a linked flight's data or its association with any trip:
     * it's hidden from the active list instead of being deleted from `flights`.
     * A flight not linked to any trip is deleted normally.
     */
    fun deleteFlight(flightId: String) {
        viewModelScope.launch {
            notificationManager.cancelAlertsForFlight(flightId)
            if (travelRepository.isFlightLinked(flightId)) {
                flightRepository.getById(flightId)?.let { flight ->
                    flightRepository.update(flight.copy(hiddenFromActive = true))
                }
            } else {
                flightRepository.delete(flightId)
            }
        }
    }
}
