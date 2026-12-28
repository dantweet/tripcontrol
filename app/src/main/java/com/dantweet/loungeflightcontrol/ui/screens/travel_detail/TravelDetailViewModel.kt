package com.dantweet.loungeflightcontrol.ui.screens.travel_detail

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseCategory
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelCarRentalEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelLodgingEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelOtherTransportEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.local.entity.isActive
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.AutocompleteRepository
import com.dantweet.loungeflightcontrol.data.repository.ExpenseLinkTarget
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelCarRentalRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelLodgingRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelOtherTransportRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.domain.model.AutocompleteCategory
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.model.TravelTimelineDay
import com.dantweet.loungeflightcontrol.domain.model.buildTravelTimeline
import com.dantweet.loungeflightcontrol.notifications.FlightNotificationManager
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import com.dantweet.loungeflightcontrol.ui.screens.expense_form.ExpensePrefill
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightWithAirline
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * AJUSTE (vínculo Voo → Despesas): movido de estado local (`remember`) em
 * `TravelDetailScreen.kt` para aqui — a tela de voo é aberta por uma rota de
 * navegação independente (`Screen.FlightForm`, ver `AppNavGraph.kt`), não por
 * um bottom sheet desta tela como Hospedagem/Aluguel de Carro/Outro
 * Transporte, então o estado da confirmação precisa sobreviver a essa
 * navegação (o `TravelDetailViewModel` continua vivo, ligado ao mesmo
 * `NavBackStackEntry` da viagem, enquanto `FlightFormScreen` está no topo da
 * pilha). Desde a Rodada 12, o novo `linkedExpenseId` do registro de origem
 * só é gravado quando a despesa é salva (ExpensePrefill.linkTarget).
 */
sealed class PendingExpenseAction {
    // AJUSTE (Rodada 12, auditoria B18): o vínculo com o registro de origem vai
    // em prefill.linkTarget e só é gravado quando a despesa é salva.
    data class Create(val prefill: ExpensePrefill) : PendingExpenseAction()
    data class Update(val prefill: ExpensePrefill, val expenseId: String) : PendingExpenseAction()
}

data class TravelDetailUiState(
    val travel: TravelEntity? = null,
    val timeline: List<TravelTimelineDay> = emptyList(),
    val flightCount: Int = 0,
    val busCount: Int = 0,
    val trainCount: Int = 0,
    val boatCount: Int = 0,
    val helicopterCount: Int = 0,
    val walkCount: Int = 0,
    val horseCount: Int = 0,
    val otherTransportCount: Int = 0,
    val ownTransportCount: Int = 0,
    val lodgingCount: Int = 0,
    val carRentalCount: Int = 0,
    val destinations: List<TravelDestinationEntity> = emptyList(),
    // AJUSTE (Viajantes): sempre tem ao menos o proprietário — ver TripParticipantRepository.
    val participants: List<TripParticipantEntity> = emptyList(),
    val isEmpty: Boolean = true,
    val loaded: Boolean = false,
    val linkedFlightIds: Set<String> = emptySet(),
    val linkableFlights: List<FlightWithAirline> = emptyList()
)

private data class FlightSplit(
    val linked: List<FlightWithAirline>,
    val linkedIds: Set<String>,
    val linkable: List<FlightWithAirline>
)

@HiltViewModel
class TravelDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val travelRepository: TravelRepository,
    private val flightRepository: FlightRepository,
    private val airlineRepository: AirlineRepository,
    private val otherTransportRepository: TravelOtherTransportRepository,
    private val lodgingRepository: TravelLodgingRepository,
    private val carRentalRepository: TravelCarRentalRepository,
    private val travelDestinationRepository: TravelDestinationRepository,
    private val tripParticipantRepository: TripParticipantRepository,
    private val autocompleteRepository: AutocompleteRepository,
    private val notificationManager: FlightNotificationManager,
    private val expenseRepository: ExpenseRepository
) : ViewModel() {

    val travelId: String = requireNotNull(savedStateHandle.get<String>(Screen.TravelDetail.ARG))

    // AJUSTE (vínculo Voo → Despesas): ver documentação de [PendingExpenseAction]
    // acima — exposto como StateFlow (em vez do `remember` local de antes) para
    // sobreviver à navegação até FlightFormScreen e de volta.
    private val _pendingExpenseAction = MutableStateFlow<PendingExpenseAction?>(null)
    val pendingExpenseAction: StateFlow<PendingExpenseAction?> = _pendingExpenseAction.asStateFlow()
    // AJUSTE (Rodada 12, auditoria B11): voos em mais de uma moeda geram uma
    // pergunta por moeda; as seguintes esperam aqui até a atual ser respondida.
    private val queuedExpenseActions = ArrayDeque<PendingExpenseAction>()

    private val allFlightsWithAirlineFlow = combine(flightRepository.getAll(), airlineRepository.getAll()) { flights, airlines ->
        val airlineMap = airlines.associateBy { it.iata }
        flights.map { FlightWithAirline(it, airlineMap[it.airlineIata]) }
    }

    // Pre-combined so the top-level combine() below stays within the 5-flow typed overload.
    private val flightSplitFlow = combine(
        travelRepository.getFlightIdsForTravel(travelId),
        travelRepository.getAllLinkedFlightIds(),
        allFlightsWithAirlineFlow
    ) { linkedIds, allLinkedIds, allFlights ->
        val linkedIdSet = linkedIds.toSet()
        val allLinkedIdSet = allLinkedIds.toSet()
        FlightSplit(
            linked = allFlights.filter { it.flight.id in linkedIdSet },
            linkedIds = linkedIdSet,
            // A flight can only belong to one trip — exclude flights already
            // linked to ANY trip (not just this one), plus the same "active"
            // rule as "Meus Voos Ativos" (FlightsViewModel): never offer
            // concluded/expired flights to link into a trip.
            linkable = allFlights.filter { it.flight.id !in allLinkedIdSet && it.flight.isActive() }
        )
    }

    // Pre-combined so the top-level combine() below stays within the 5-flow typed overload.
    private val lodgingsAndDestinationsFlow = combine(
        lodgingRepository.getByTravel(travelId),
        travelDestinationRepository.getByTravel(travelId),
        tripParticipantRepository.getByTrip(travelId)
    ) { lodgings, destinations, participants -> Triple(lodgings, destinations, participants) }

    val uiState: StateFlow<TravelDetailUiState> = combine(
        travelRepository.getByIdFlow(travelId),
        flightSplitFlow,
        otherTransportRepository.getByTravel(travelId),
        lodgingsAndDestinationsFlow,
        carRentalRepository.getByTravel(travelId)
    ) { travel, flightSplit, transports, lodgingsAndDestinations, carRentals ->
        val flights = flightSplit.linked
        val (lodgings, destinations, participants) = lodgingsAndDestinations
        TravelDetailUiState(
            travel = travel,
            timeline = buildTravelTimeline(flights, transports, lodgings, carRentals),
            flightCount = flights.size,
            busCount = transports.count { it.type == "BUS" && it.category != "OWN" },
            trainCount = transports.count { it.type == "TRAIN" && it.category != "OWN" },
            boatCount = transports.count { it.type == "BOAT" && it.category != "OWN" },
            helicopterCount = transports.count { it.type == "HELICOPTER" && it.category != "OWN" },
            walkCount = transports.count { it.type == "WALK" && it.category != "OWN" },
            horseCount = transports.count { it.type == "HORSE" && it.category != "OWN" },
            otherTransportCount = transports.count { it.type == "OTHER" && it.category != "OWN" },
            ownTransportCount = transports.count { it.category == "OWN" },
            lodgingCount = lodgings.size,
            carRentalCount = carRentals.size,
            destinations = destinations,
            participants = participants,
            isEmpty = flights.isEmpty() && transports.isEmpty() && lodgings.isEmpty() && carRentals.isEmpty(),
            loaded = true,
            linkedFlightIds = flightSplit.linkedIds,
            linkableFlights = flightSplit.linkable
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TravelDetailUiState()
    )

    fun linkFlight(flightId: String) {
        viewModelScope.launch { travelRepository.linkFlight(travelId, flightId) }
    }

    /** Removes the flight from **this trip's** history only — the flight itself
     *  (and its presence in any other trip or in "Meus Voos Ativos") is untouched. */
    fun unlinkFlight(flightId: String) {
        viewModelScope.launch { travelRepository.unlinkFlight(travelId, flightId) }
    }

    fun saveTransport(entity: TravelOtherTransportEntity) {
        viewModelScope.launch {
            if (otherTransportRepository.getById(entity.id) != null) {
                otherTransportRepository.update(entity)
            } else {
                otherTransportRepository.save(entity)
            }
            // origin/destination no longer feed AutocompleteCategory.CITY: the
            // form field itself switched to CitySelector (the curated cities
            // table), so recording free text into the old autocomplete category
            // here would just accumulate entries nothing reads anymore.
            autocompleteRepository.record(AutocompleteCategory.TRANSPORT_COMPANY, entity.company)
        }
    }

    fun saveLodging(entity: TravelLodgingEntity) {
        viewModelScope.launch {
            if (lodgingRepository.getById(entity.id) != null) {
                lodgingRepository.update(entity)
            } else {
                lodgingRepository.save(entity)
            }
            autocompleteRepository.record(AutocompleteCategory.LODGING_NAME, entity.name)
        }
    }

    fun saveCarRental(entity: TravelCarRentalEntity) {
        viewModelScope.launch {
            if (carRentalRepository.getById(entity.id) != null) {
                carRentalRepository.update(entity)
            } else {
                carRentalRepository.save(entity)
            }
            autocompleteRepository.record(AutocompleteCategory.CAR_RENTAL_AGENCY, entity.agency)
        }
    }

    fun deleteTransport(id: String) {
        viewModelScope.launch { otherTransportRepository.delete(id) }
    }

    fun deleteLodging(id: String) {
        viewModelScope.launch { lodgingRepository.delete(id) }
    }

    fun deleteCarRental(id: String) {
        viewModelScope.launch { carRentalRepository.delete(id) }
    }

    /** Trip has no linked flights → safe to delete directly, no cascade choice needed. */
    suspend fun hasLinkedFlights(): Boolean = travelRepository.countFlightsForTravel(travelId) > 0

    /**
     * AJUSTE (vínculo Valor Pago → Despesas): confirma se a despesa apontada
     * por `linkedExpenseId` ainda existe antes de oferecer "atualizar" — se o
     * usuário excluiu essa despesa manualmente em Despesas, o vínculo fica
     * órfão e a tela volta a oferecer "criar uma nova", como se nunca tivesse
     * havido vínculo.
     */
    suspend fun linkedExpenseExists(expenseId: String?): Boolean =
        expenseId != null && expenseRepository.getById(expenseId) != null

    private suspend fun decideExpenseAction(
        prefill: ExpensePrefill,
        linkedExpenseId: String?
    ): PendingExpenseAction =
        if (linkedExpenseExists(linkedExpenseId)) {
            PendingExpenseAction.Update(prefill, linkedExpenseId!!)
        } else {
            PendingExpenseAction.Create(prefill)
        }

    /**
     * AJUSTE (vínculo Valor Pago → Despesas): decide Create vs. Update de forma
     * assíncrona (precisa checar se a despesa vinculada ainda existe) — chamado
     * pelos 6 onSave de Hospedagem/Aluguel de Carro/Outro Transporte em
     * TravelDetailScreen.kt. [prefill] nulo (Valor Pago vazio/zero) não faz
     * nada, nenhuma pergunta.
     */
    fun resolveExpenseAction(prefill: ExpensePrefill?, linkedExpenseId: String?, linkTarget: ExpenseLinkTarget) {
        if (prefill == null) return
        viewModelScope.launch {
            queuedExpenseActions.clear()
            _pendingExpenseAction.value = decideExpenseAction(prefill.copy(linkTarget = linkTarget), linkedExpenseId)
        }
    }

    /** Fecha a pergunta atual e, se houver, mostra a próxima da fila (voos em outra moeda). */
    fun clearPendingExpenseAction() {
        _pendingExpenseAction.value = queuedExpenseActions.removeFirstOrNull()
    }

    /**
     * AJUSTE (despesa única de voos): equivalente a [resolveExpenseAction] para
     * os voos vinculados a esta viagem — chamado só quando uma operação de
     * voo é efetivamente CONCLUÍDA (`FlightsViewModel.flightOperationFinishedEvents`,
     * emitido exclusivamente em "Salvar e sair", nunca em "Adicionar
     * Volta"/"Adicionar Conexão" — ver `AppNavGraph.kt`). [flights] é a
     * operação inteira (1 voo ao editar um já existente; 1 ou mais ao
     * cadastrar ida/volta/conexões). Representa TODOS esses voos com, no
     * máximo, UMA despesa global — nunca uma por trecho. Só é chamado quando
     * o(s) voo(s) estão efetivamente vinculados a esta viagem (ver
     * `AppNavGraph.kt`, que só invoca isto quando `travelDetailViewModel` não
     * é nulo); voos sem vínculo nunca chegam aqui. [context] é usado só para
     * `R.string` (`getString` funciona normalmente fora de um Composable).
     */
    fun resolveFlightExpenseAction(context: Context, flights: List<FlightEntity>) {
        if (flights.isEmpty()) return
        viewModelScope.launch {
            // AJUSTE (Rodada 12, auditoria B11): uma despesa por moeda — nunca soma
            // USD com BRL. Cada grupo vincula só os seus trechos.
            val actions = flightExpenseGroups(flights).mapNotNull { group ->
                val prefill = flightsExpensePrefill(context, group) ?: return@mapNotNull null
                // AJUSTE (prevenção de duplicidade): se algum voo do grupo já carrega
                // um linkedExpenseId (reedição de um trecho depois que a despesa já foi
                // criada), reaproveita esse mesmo id — nunca cria uma segunda despesa
                // para a mesma compra.
                val existingLinkedExpenseId = group.firstNotNullOfOrNull { it.linkedExpenseId }
                decideExpenseAction(
                    prefill.copy(linkTarget = ExpenseLinkTarget(ExpenseLinkTarget.Kind.FLIGHT, group.map { it.id })),
                    existingLinkedExpenseId
                )
            }
            queuedExpenseActions.clear()
            queuedExpenseActions.addAll(actions.drop(1))
            _pendingExpenseAction.value = actions.firstOrNull()
        }
    }

    /**
     * AJUSTE (despesa única de voos): retorna null (nenhuma pergunta) quando
     * NENHUM voo da operação tem valor em dinheiro válido (> 0) — campo
     * vazio, nulo, zero ou negativo nunca contam, e um único voo com valor
     * positivo já é suficiente, mesmo que os demais estejam zerados/vazios.
     * Nunca usa milesAmount como se fosse monetário.
     *
     * [amountMinor] da despesa retornada é a SOMA de `cashAmountMinor` de
     * TODOS os voos da operação (tratando ausente como zero) — nunca um
     * valor individual, nunca inventado. Essa soma é sempre calculada
     * mesmo quando a verificação acima (pelo menos um valor positivo) já
     * passou: as duas responsabilidades são distintas — a condição acima só
     * decide SE a pergunta aparece; o total abaixo é o valor que, se o
     * usuário confirmar, preenche o formulário de despesas.
     */
    private suspend fun flightsExpensePrefill(context: Context, flights: List<FlightEntity>): ExpensePrefill? {
        // Chamado sempre com voos de uma só moeda (ver flightExpenseGroups).
        if (flights.none { (it.cashAmountMinor ?: 0L) > 0L }) return null
        val travel = travelRepository.getById(travelId) ?: return null
        val travelName = travel.name?.takeIf { it.isNotBlank() } ?: travel.destinationCity
        val description = context.getString(R.string.expense_desc_flights_trip_prefix, travelName)
        val currencyCode = flights.firstOrNull { (it.cashAmountMinor ?: 0L) > 0L }?.cashCurrency
            ?: ExpenseCurrency.BRL.code
        return ExpensePrefill(
            description = description,
            amountMinor = flights.sumOf { it.cashAmountMinor ?: 0L },
            currencyCode = currencyCode,
            // Data mais antiga entre os voos da operação (string ISO "yyyy-MM-dd",
            // ordenação lexicográfica já é cronológica).
            date = flights.minOf { it.date },
            // AJUSTE (categoria automática ao gerar despesa a partir de item da
            // viagem): reaproveita a categoria "Passagens" já existente — mesma
            // convenção de LODGING/TRANSPORT nos outros três prefills.
            category = ExpenseCategory.FLIGHTS.name
        )
    }

    /** AJUSTE (exclusão com despesa vinculada): remove a despesa vinculada quando o usuário escolhe excluí-la junto com o registro de origem. */
    fun deleteLinkedExpense(expenseId: String) {
        viewModelScope.launch { expenseRepository.delete(expenseId) }
    }

    fun deleteKeepingFlights(onDone: () -> Unit) {
        viewModelScope.launch {
            travelRepository.deleteCrossRefsByTravel(travelId)
            travelRepository.delete(travelId)
            notificationManager.cancelBagsAlertForTravel(travelId)
            onDone()
        }
    }

    fun deleteAll(onDone: () -> Unit) {
        viewModelScope.launch {
            val flightIds = travelRepository.getAllCrossRefs()
                .filter { it.travelId == travelId }
                .map { it.flightId }
            flightIds.forEach {
                // Each deleted flight's own alerts (check-in, airport, boarding) must be
                // cancelled too — otherwise they'd fire later as orphaned notifications
                // for a flight that no longer exists.
                notificationManager.cancelAlertsForFlight(it)
                flightRepository.delete(it)
            }
            travelRepository.delete(travelId)
            notificationManager.cancelBagsAlertForTravel(travelId)
            onDone()
        }
    }
}

/**
 * AJUSTE (Rodada 12, auditoria B11): separa os voos da operação por moeda,
 * na ordem em que cada moeda aparece. Só voos com valor positivo definem um
 * grupo; os sem valor acompanham o primeiro grupo (como antes, quando toda a
 * operação ficava ligada à mesma despesa).
 */
internal fun flightExpenseGroups(flights: List<FlightEntity>): List<List<FlightEntity>> {
    val paid = flights.filter { (it.cashAmountMinor ?: 0L) > 0L }
    if (paid.isEmpty()) return emptyList()
    val byCurrency = paid.groupBy { it.cashCurrency ?: ExpenseCurrency.BRL.code }.values.toMutableList()
    val unpaid = flights.filter { (it.cashAmountMinor ?: 0L) <= 0L }
    byCurrency[0] = byCurrency[0] + unpaid
    return byCurrency
}
