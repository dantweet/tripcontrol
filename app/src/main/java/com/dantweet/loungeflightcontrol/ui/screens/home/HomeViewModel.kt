package com.dantweet.loungeflightcontrol.ui.screens.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.hasDeparted
import com.dantweet.loungeflightcontrol.data.local.entity.isActive
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelCarRentalRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelLodgingRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelOtherTransportRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.data.repository.UtilizacaoRepository
import com.dantweet.loungeflightcontrol.domain.model.ProfileStatLine
import com.dantweet.loungeflightcontrol.domain.model.RetrospectiveUiState
import com.dantweet.loungeflightcontrol.domain.usecase.AccessChecker
import com.dantweet.loungeflightcontrol.domain.usecase.NextTripResolver
import com.dantweet.loungeflightcontrol.domain.util.airportByIata
import com.dantweet.loungeflightcontrol.domain.util.buildRetrospectiveCards
import com.dantweet.loungeflightcontrol.domain.util.buildRetrospectiveData
import com.dantweet.loungeflightcontrol.domain.util.buildTravelerProfile
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.domain.util.haversineDistanceKm
import com.dantweet.loungeflightcontrol.ui.components.NextFlightInfo
import com.dantweet.loungeflightcontrol.ui.model.LoungeUiItem
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightType
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightWithAirline
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** Re-emits every 30s so [HomeViewModel.uiState] re-evaluates "Próximo Voo" as time
 *  passes, without waiting for a Room change — a flight that just departed must stop
 *  being "next" on its own, not only after the user edits/adds something. */
private val nextFlightTicker = flow {
    while (true) {
        emit(Unit)
        delay(30_000L)
    }
}

/**
 * Progressive onboarding — only one suggestion shown at a time, always the
 * next logical action given what the user already has. `NONE` once every
 * step has at least one record (the card disappears entirely).
 */
enum class HomeOnboardingState {
    NO_CARD, NO_FLIGHT, NO_TRAVEL, NO_LODGING, NONE
}

/** AJUSTE (mensagem de próxima viagem): which wording the "próxima viagem" info
 *  row should use. [ONGOING] takes priority over any future trip — today falls
 *  strictly after the travel's start and up to (inclusive) its end. AJUSTE
 *  (mensagem no último dia da viagem): [LAST_DAY] is the special case of
 *  [ONGOING] where today is exactly the travel's end date. */
enum class NextTripPhase { ONGOING, LAST_DAY, TODAY, TOMORROW, UPCOMING }

/** AJUSTE 5: "próxima viagem" info card — [daysUntil] is always >= 0 (today counts
 *  as 0 days away), computed from [TravelEntity.startDate]; only meaningful for
 *  [NextTripPhase.UPCOMING] (0/1 already become [NextTripPhase.TODAY]/[TOMORROW]).
 *  [city] already includes the state/UF ("Cidade, UF") via [formatCityStateCountry],
 *  same as everywhere else in the app that shows a travel's destination.
 *  [travelId] (AJUSTE 2) is the exact travel this card was built from — used to
 *  navigate straight to it. */
data class NextTripInfo(val travelId: String, val city: String, val daysUntil: Long, val phase: NextTripPhase)

/** AJUSTE 5: "déjà vu de data" info card — a past-year travel whose date range
 *  covers today's month/day. [isLastYear] picks which message wording applies
 *  ("Ano passado" vs "Em <year>"). [travelId] (AJUSTE 2) is the exact travel this
 *  card was built from — used to navigate straight to it. */
data class DejaVuInfo(val travelId: String, val city: String, val year: Int, val isLastYear: Boolean)

data class HomeUiState(
    val nomeUsuario: String = "",
    val cardsCount: Int = 0,
    val salasCount: Int = 0,
    val flightsCount: Int = 0,
    val travelsCount: Int = 0,
    val nextFlight: NextFlightInfo? = null,
    val nextFlightTravel: TravelEntity? = null,
    // AJUSTE (Salas para sua próxima viagem): lounges reachable via the next
    // trip's flights (origin/connection/destination airports), filtered to
    // ones the user has access to — no longer sourced from favorites.
    val nextTripLounges: List<LoungeUiItem> = emptyList(),
    val onboardingState: HomeOnboardingState = HomeOnboardingState.NONE,
    val nextTripInfo: NextTripInfo? = null,
    val dejaVuInfo: DejaVuInfo? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    salaRepository: SalaVipRepository,
    cardRepository: CardRepository,
    beneficioRepository: BeneficioRepository,
    flightRepository: FlightRepository,
    airlineRepository: AirlineRepository,
    travelRepository: TravelRepository,
    travelLodgingRepository: TravelLodgingRepository,
    private val travelDestinationRepository: TravelDestinationRepository,
    private val travelCarRentalRepository: TravelCarRentalRepository,
    private val travelOtherTransportRepository: TravelOtherTransportRepository,
    private val userPreferences: UserPreferences,
    // AJUSTE (Retrospectiva Anual): usados só dentro do cálculo único em
    // init{} abaixo — mesmo padrão "snapshot, não dashboard ao vivo" já
    // usado para travelerCuriosity.
    private val utilizacaoRepository: UtilizacaoRepository,
    private val programRepository: ProgramRepository,
    private val expenseRepository: ExpenseRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    // null while DataStore's first value hasn't loaded yet — the battery-optimization
    // request must not fire on that transient null, only once the real persisted value
    // (already asked, or not) is known, otherwise a user who already answered would see
    // the dialog again for a frame on every cold start.
    val batteryOptRequested: StateFlow<Boolean?> = userPreferences.batteryOptRequested
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = null)

    fun markBatteryOptRequested() {
        viewModelScope.launch { userPreferences.setBatteryOptRequested(true) }
    }

    // AJUSTE (Card de curiosidades do Perfil do Viajante na Home): a single
    // valid curiosity, picked at random among every ProfileStatLine the exact
    // same calculator (buildTravelerProfile — reused verbatim, same rules for
    // "mais frequente"/empate/dados insuficientes as the Perfil do Viajante
    // screen) already produced as stats/records/facts across all categories.
    // Loaded ONCE in init{} (same "snapshot, not a live dashboard" shape as
    // TravelerProfileViewModel) — never recomputed on every Room change/
    // recomposition, so the same sentence stays on screen for as long as this
    // ViewModel instance lives, exactly the stability the ajuste asks for.
    // Deliberately a separate StateFlow, not part of [uiState]'s reactive
    // combine() above — keeps that existing chain completely untouched.
    private val _travelerCuriosity = MutableStateFlow<ProfileStatLine?>(null)
    val travelerCuriosity: StateFlow<ProfileStatLine?> = _travelerCuriosity.asStateFlow()

    // AJUSTE (Retrospectiva Anual): snapshot único, calculado em init{} junto
    // com travelerCuriosity (mesmos dados já carregados ali, sem nova leitura
    // redundante do Room) — null fora da janela de 1-15/jan OU quando o ano
    // de referência não tem nenhum dado (nada a mostrar). O card na Home só
    // aparece quando este valor não é null.
    private val _retrospective = MutableStateFlow<RetrospectiveUiState?>(null)
    val retrospective: StateFlow<RetrospectiveUiState?> = _retrospective.asStateFlow()

    init {
        viewModelScope.launch {
            val travels = travelRepository.getAllList()
            val destinations = travelDestinationRepository.getAllList()
            val flights = flightRepository.getAllList()
            val airlines = airlineRepository.getAllList()
            val airlineMap = airlines.associateBy { it.iata }
            val flightsWithAirline = flights.map { FlightWithAirline(it, airlineMap[it.airlineIata]) }
            val lodgings = travelLodgingRepository.getAllList()
            val carRentals = travelCarRentalRepository.getAllList()
            // Same "Meios Próprios" exclusion the Perfil do Viajante screen already
            // applies, so this reuses the identical pool of "Outros Transportes".
            val otherTransports = travelOtherTransportRepository.getAllList().filter { it.category != "OWN" }
            val crossRefs = travelRepository.getAllCrossRefs()

            val profile = buildTravelerProfile(
                travels = travels,
                destinations = destinations,
                flights = flightsWithAirline,
                lodgings = lodgings,
                carRentals = carRentals,
                otherTransports = otherTransports,
                crossRefs = crossRefs
            )
            // Every stat/record/fact line already only exists in buildTravelerProfile's
            // output when its own "mais comum" rule was satisfied (>= 2 comparable
            // items, no tie) — so any line reaching this pool is already a valid,
            // factual curiosity; nothing here re-derives or re-validates a statistic.
            val pool = profile.categories.flatMap { it.stats + it.records + it.facts }
            _travelerCuriosity.value = pool.randomOrNull()

            // AJUSTE (Retrospectiva Anual): janela de exibição — só de 1 a 15 de
            // janeiro (inclusive), sempre do ano anterior ao atual. Fora disso,
            // nem o resto do cálculo é feito (evita trabalho desnecessário).
            val today = LocalDate.now()
            if (today.monthValue == 1 && today.dayOfMonth in 1..15) {
                val referenceYear = today.year - 1
                val utilizacoes = utilizacaoRepository.getAllList()
                val programs = programRepository.getAllList()
                val programsById = programs.associateBy { it.id }
                val expenses = expenseRepository.getAllList()
                // AJUSTE (distância aérea estimada): só pré-calculada para voos do
                // ano de referência (nunca o histórico inteiro) — ausência de
                // coordenadas conhecidas de um ou dos dois aeroportos significa
                // "não estimado para este voo", nunca 0.
                val yearFlights = flights.filter { runCatching { LocalDate.parse(it.date).year }.getOrNull() == referenceYear }
                val distanceByFlightId = yearFlights.mapNotNull { flight ->
                    val origin = airportByIata(appContext, flight.originIata)
                    val destination = airportByIata(appContext, flight.destinationIata)
                    val lat1 = origin?.latitude
                    val lon1 = origin?.longitude
                    val lat2 = destination?.latitude
                    val lon2 = destination?.longitude
                    if (lat1 != null && lon1 != null && lat2 != null && lon2 != null) {
                        flight.id to haversineDistanceKm(lat1, lon1, lat2, lon2)
                    } else null
                }.toMap()

                val data = buildRetrospectiveData(
                    year = referenceYear,
                    travels = travels,
                    destinations = destinations,
                    flights = flights,
                    airlinesByIata = airlineMap,
                    otherTransports = otherTransports,
                    utilizacoes = utilizacoes,
                    programsById = programsById,
                    expenses = expenses,
                    distanceKmByFlightId = distanceByFlightId
                )
                // AJUSTE (nome do mês localizado): resolvido aqui, não dentro do
                // cálculo puro — appContext já reflete o idioma do app (o mesmo
                // Context usado pelo resto do app, "wrapped" por AppLocaleManager),
                // então o nome do mês sai no idioma certo mesmo sem acesso a
                // Compose/LocalConfiguration a partir de um ViewModel.
                val busiestMonthName = data.busiestMonth?.let { (month, _) ->
                    val locale = appContext.resources.configuration.locales[0]
                    java.time.Month.of(month)
                        .getDisplayName(java.time.format.TextStyle.FULL, locale)
                        .replaceFirstChar { c -> c.titlecase(locale) }
                }
                val cards = buildRetrospectiveCards(data, busiestMonthName)
                _retrospective.value = if (cards.isNotEmpty()) RetrospectiveUiState(referenceYear, cards) else null
            }
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            salaRepository.getAllWithDetails(),
            cardRepository.getActiveCards(),
            beneficioRepository.getAll()
        ) { salas, cards, beneficios ->
            Triple(salas, cards, beneficios)
        },
        combine(
            flightRepository.getAll(),
            airlineRepository.getAll()
        ) { flights, airlines ->
            Pair(flights, airlines)
        },
        userPreferences.nomeUsuario,
        travelRepository.getAll(),
        combine(
            travelLodgingRepository.getAll(),
            travelRepository.getAllCrossRefsFlow(),
            nextFlightTicker
        ) { lodgings, crossRefs, _ ->
            Pair(lodgings, crossRefs)
        }
    ) { (salas, cards, beneficios), (flights, airlines), nome, travels, (lodgings, crossRefs) ->
        val cardIds = cards.map { it.id }.toSet()
        val activeBeneficios = beneficios.filter { it.cardId in cardIds }
        // Same source of truth as "Meus Voos Ativos" (FlightEntity.isActive()) — a flight
        // removed from there (hiddenFromActive, departed, or date rolled over) must also
        // disappear from the Home card. isActive() already excludes departed flights, so
        // the first active one is always the correct "Próximo Voo" candidate.
        val activeFlights = flights.filter { it.isActive() }
        val airlineMap = airlines.associateBy { it.iata }
        val nextFlight = activeFlights.firstOrNull()?.let {
            NextFlightInfo(it, airlineMap[it.airlineIata])
        }
        val nextFlightTravel = nextFlight?.let { info ->
            val travelId = crossRefs.firstOrNull { it.flightId == info.flight.id }?.travelId
            travels.firstOrNull { it.id == travelId }
        }
        val onboardingState = when {
            cards.isEmpty() -> HomeOnboardingState.NO_CARD
            activeFlights.isEmpty() -> HomeOnboardingState.NO_FLIGHT
            travels.isEmpty() -> HomeOnboardingState.NO_TRAVEL
            lodgings.isEmpty() -> HomeOnboardingState.NO_LODGING
            else -> HomeOnboardingState.NONE
        }

        // AJUSTE 5: "Informações" section — próxima viagem + déjà vu de data.
        val today = LocalDate.now()
        // AJUSTE (padronização "Cidade, Estado, País"): stateCountry já guarda o
        // nome completo do país (mesmo campo usado por TravelsScreen/AlarmReconciler)
        // — antes passava null aqui e a mensagem da Home saía sem o país.
        fun tripCityLabel(travel: TravelEntity) = formatCityStateCountry(travel.destinationCity, travel.destinationState, travel.stateCountry)
        // AJUSTE (filtro "Próxima viagem" nas Salas VIP): trip selection now lives in
        // NextTripResolver — single source of truth shared with LoungesViewModel — but
        // the wording (ongoing/today/tomorrow/N dias) stays exactly as before.
        val initialResolvedTrip = NextTripResolver.resolve(travels, today)
        // AJUSTE (desaparecimento com voo de volta): once the linked VOLTA
        // flight has departed on the last day, this trip must stop being a
        // candidate for "ongoing" entirely — same effect as the calendar day
        // rolling over past endDate — never just swap the message/phase in
        // place (that incorrectly kept showing the generic "Você está em
        // viagem para..." message for a trip that's effectively over). The
        // earliest linked VOLTA flight (by date+time) is "the" return leg —
        // the one that actually leaves the destination. No linked VOLTA
        // flight keeps the old rule: shown for the whole last day.
        val departedLastDayTravelId = initialResolvedTrip
            ?.takeIf { it.isOngoing }
            ?.let { result ->
                val endDate = runCatching { LocalDate.parse(result.travel.endDate) }.getOrNull()
                val isLastDay = endDate != null && today == endDate
                if (!isLastDay) return@let null
                val linkedReturnFlight = crossRefs.asSequence()
                    .filter { it.travelId == result.travel.id }
                    .mapNotNull { ref -> flights.firstOrNull { it.id == ref.flightId } }
                    .filter { it.flightType == FlightType.VOLTA.name }
                    .minWithOrNull(compareBy({ it.date }, { it.departureTimeLocal }))
                if (linkedReturnFlight != null && linkedReturnFlight.hasDeparted()) result.travel.id else null
            }
        // Re-resolve without the departed trip — falls through to the next
        // upcoming travel, or null, exactly like NextTripResolver already
        // does once the day itself rolls over. NextTripResolver itself is
        // never touched (shared with LoungesViewModel's own filter).
        val nextTrip = if (departedLastDayTravelId != null) {
            NextTripResolver.resolve(travels.filterNot { it.id == departedLastDayTravelId }, today)
        } else {
            initialResolvedTrip
        }
        val nextTripInfo = nextTrip?.let { result ->
            if (result.isOngoing) {
                // AJUSTE (mensagem no último dia da viagem): today == endDate is
                // the only new condition checked here — everything else about
                // "ongoing" (priority, city label) stays exactly as before.
                val endDate = runCatching { LocalDate.parse(result.travel.endDate) }.getOrNull()
                val isLastDay = endDate != null && today == endDate
                val phase = if (isLastDay) NextTripPhase.LAST_DAY else NextTripPhase.ONGOING
                NextTripInfo(travelId = result.travel.id, city = tripCityLabel(result.travel), daysUntil = 0L, phase = phase)
            } else {
                val daysUntil = ChronoUnit.DAYS.between(today, result.startDate)
                // AJUSTE (mensagem viagem ativa no dia da chegada): mirror of the
                // LAST_DAY rule above but for the first day of the trip — once the
                // linked IDA flight's scheduled arrival time has passed, the trip
                // has effectively already started, so it uses the same "ongoing"
                // wording (ONGOING phase, home_info_ongoing_trip) instead of the
                // "hoje!" one, which would otherwise show all day long.
                val phase = if (daysUntil == 0L) {
                    val linkedArrivalFlight = crossRefs.asSequence()
                        .filter { it.travelId == result.travel.id }
                        .mapNotNull { ref -> flights.firstOrNull { it.id == ref.flightId } }
                        .filter { it.flightType == FlightType.IDA.name }
                        .minWithOrNull(compareBy({ it.date }, { it.departureTimeLocal }))
                    val arrivalTime = linkedArrivalFlight?.arrivalTimeLocal
                        ?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
                    val hasArrived = arrivalTime != null &&
                        !java.time.LocalDateTime.of(today, arrivalTime).isAfter(java.time.LocalDateTime.now())
                    if (hasArrived) NextTripPhase.ONGOING else NextTripPhase.TODAY
                } else if (daysUntil == 1L) {
                    NextTripPhase.TOMORROW
                } else {
                    NextTripPhase.UPCOMING
                }
                NextTripInfo(travelId = result.travel.id, city = tripCityLabel(result.travel), daysUntil = daysUntil, phase = phase)
            }
        }

        // AJUSTE (Salas VIP para o próximo voo): source switched from "next
        // trip's linked flights" to "the next flight itself" — reuses the
        // exact same FlightEntity already resolved above for the "Próximo
        // Voo" card, so the lounges row always agrees with it. A National
        // flight only matches National lounges at its airports, an
        // International flight only matches International ones. Accessible
        // lounges at the matching (airport, categoria) pair(s) are shown,
        // same access check as before (AccessChecker.isCoberta), de-duplicated
        // by lounge id. No active flight yields an empty pair set, same as before —
        // independent of whether a next trip exists or whether it has any flight linked.
        val nextTripAirportCategoryPairs = nextFlight?.flight?.let { flight ->
            NextTripResolver.airportCategoryPairsForFlight(flight)
        }.orEmpty()
        val nextTripLounges = salas
            .filter { (it.sala.codigoIATA to it.sala.classificacao) in nextTripAirportCategoryPairs }
            .distinctBy { it.sala.id }
            .map { sala -> LoungeUiItem(sala = sala, hasAccess = AccessChecker.isCoberta(sala, cards, activeBeneficios)) }
            .filter { it.hasAccess }

        val todayMonthDay = MonthDay.from(today)
        val dejaVuInfo = travels
            .mapNotNull { travel ->
                val start = runCatching { LocalDate.parse(travel.startDate) }.getOrNull() ?: return@mapNotNull null
                val end = runCatching { LocalDate.parse(travel.endDate) }.getOrNull() ?: return@mapNotNull null
                if (start.year >= today.year) return@mapNotNull null
                val startMd = MonthDay.from(start)
                val endMd = MonthDay.from(end)
                val matches = if (startMd <= endMd) {
                    todayMonthDay in startMd..endMd
                } else {
                    // Range wraps around New Year's Eve (e.g. Dec 28 -> Jan 3).
                    todayMonthDay >= startMd || todayMonthDay <= endMd
                }
                if (matches) travel to start.year else null
            }
            .maxByOrNull { (_, year) -> year }
            ?.let { (travel, year) ->
                // AJUSTE (padronização "Cidade, Estado, País"): reaproveita o mesmo
                // tripCityLabel() já usado pela mensagem de "próxima viagem" logo
                // acima — antes este card usava travel.destinationCity puro, sem
                // UF/país, sendo o único lugar na Home que ainda escapava do padrão.
                DejaVuInfo(travelId = travel.id, city = tripCityLabel(travel), year = year, isLastYear = today.year - year == 1)
            }

        HomeUiState(
            nomeUsuario = nome,
            cardsCount = cards.size,
            salasCount = salas.size,
            flightsCount = activeFlights.size,
            travelsCount = travels.size,
            nextFlight = nextFlight,
            nextFlightTravel = nextFlightTravel,
            nextTripInfo = nextTripInfo,
            dejaVuInfo = dejaVuInfo,
            nextTripLounges = nextTripLounges,
            onboardingState = onboardingState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )
}
