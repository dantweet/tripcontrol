package com.dantweet.loungeflightcontrol.ui.screens.lounges

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.domain.usecase.AccessChecker
import com.dantweet.loungeflightcontrol.domain.usecase.NextTripResolver
import com.dantweet.loungeflightcontrol.ui.model.LoungeUiItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Independent of the other filters below — both apply together (AND), same as query + filter already do. */
sealed interface LoungeClassificationFilter {
    data object All : LoungeClassificationFilter
    data object National : LoungeClassificationFilter
    data object International : LoungeClassificationFilter
}

// AJUSTE (filtros combináveis): "Todos"/"Favoritos"/programas (linha 1) e
// "Próxima viagem"/"Nacional"/"Internacional"/"Minhas Salas" (linha 2) deixam
// de ser seleções únicas mutuamente exclusivas e passam a ser um conjunto de
// filtros combináveis: múltiplos programas combinam via OR entre si; os
// demais grupos combinam via AND entre si (e com o resultado OR dos
// programas). "Todos" continua representando ausência de restrição naquele
// grupo (nenhum programa/favorito selecionado na linha 1; nenhuma
// classificação/próxima viagem/minhas salas selecionada na linha 2).

private fun serializeFilterSelection(favoritesSelected: Boolean, selectedProgramIds: Set<String>): String {
    val tokens = buildList {
        if (favoritesSelected) add("FAVORITES")
        selectedProgramIds.forEach { add("PROGRAM:$it") }
    }
    return if (tokens.isEmpty()) "ALL" else tokens.joinToString(",")
}

/** Also correctly parses the pre-multi-select single-token values ("ALL", "FAVORITES", "PROGRAM:<id>"). */
private fun deserializeFilterSelection(raw: String): Pair<Boolean, Set<String>> {
    if (raw.isBlank() || raw == "ALL") return false to emptySet()
    val tokens = raw.split(",")
    val favorites = tokens.any { it == "FAVORITES" }
    val programIds = tokens.filter { it.startsWith("PROGRAM:") }.map { it.removePrefix("PROGRAM:") }.toSet()
    return favorites to programIds
}

private fun LoungeClassificationFilter.serialize(): String = when (this) {
    LoungeClassificationFilter.All -> "ALL"
    LoungeClassificationFilter.National -> "NACIONAL"
    LoungeClassificationFilter.International -> "INTERNACIONAL"
}

private fun deserializeClassificationFilter(raw: String): LoungeClassificationFilter = when (raw) {
    "NACIONAL" -> LoungeClassificationFilter.National
    "INTERNACIONAL" -> LoungeClassificationFilter.International
    else -> LoungeClassificationFilter.All
}

private fun serializeOriginSelection(nextTripSelected: Boolean, mineSelected: Boolean): String {
    val tokens = buildList {
        if (nextTripSelected) add("NEXT_TRIP")
        if (mineSelected) add("MINE")
    }
    return if (tokens.isEmpty()) "ALL" else tokens.joinToString(",")
}

/** Also correctly parses the pre-multi-select single-token values ("ALL", "MINE", "NEXT_TRIP"). */
private fun deserializeOriginSelection(raw: String): Pair<Boolean, Boolean> {
    if (raw.isBlank() || raw == "ALL") return false to false
    val tokens = raw.split(",")
    val nextTrip = tokens.any { it == "NEXT_TRIP" }
    val mine = tokens.any { it == "MINE" }
    return nextTrip to mine
}

data class LoungesUiState(
    val query: String = "",
    val favoritesSelected: Boolean = false,
    val selectedProgramIds: Set<String> = emptySet(),
    val classificationFilter: LoungeClassificationFilter = LoungeClassificationFilter.All,
    val nextTripSelected: Boolean = false,
    val mineSelected: Boolean = false,
    val visible: List<LoungeUiItem> = emptyList(),
    // Drives the program filter chips — always the user's actual registered
    // programs, sorted alphabetically; "Todos"/"Favoritos" are not part of
    // this list, they're fixed chips rendered before it in the UI.
    val programs: List<ProgramEntity> = emptyList()
)

private data class FilterSelection(
    val favoritesSelected: Boolean,
    val selectedProgramIds: Set<String>,
    val classificationFilter: LoungeClassificationFilter,
    val nextTripSelected: Boolean,
    val mineSelected: Boolean
)

@HiltViewModel
class LoungesViewModel @Inject constructor(
    private val salaRepository: SalaVipRepository,
    cardRepository: CardRepository,
    beneficioRepository: BeneficioRepository,
    programRepository: ProgramRepository,
    private val flightRepository: FlightRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _favoritesSelected = MutableStateFlow(false)
    private val _selectedProgramIds = MutableStateFlow<Set<String>>(emptySet())
    private val _classificationFilter = MutableStateFlow<LoungeClassificationFilter>(LoungeClassificationFilter.All)
    private val _nextTripSelected = MutableStateFlow(false)
    private val _mineSelected = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            // AJUSTE (filtro "Próxima viagem"): a normal visit restores the persisted
            // filters exactly as before; "Ver mais" on the Home lounges card sets
            // pendingNextTripFilter just before navigating here, overriding them for
            // that one entry only (same reset every "Ver mais" click applied before
            // this filters became combinable: only "Próxima viagem" selected, so the
            // list shown matches exactly the Home section) — consumed and cleared
            // immediately.
            if (pendingNextTripFilter) {
                pendingNextTripFilter = false
                _favoritesSelected.value = false
                _selectedProgramIds.value = emptySet()
                _classificationFilter.value = LoungeClassificationFilter.All
                _nextTripSelected.value = true
                _mineSelected.value = false
            } else {
                val (favorites, programIds) = deserializeFilterSelection(userPreferences.loungesFilter.first())
                _favoritesSelected.value = favorites
                _selectedProgramIds.value = programIds
                _classificationFilter.value = deserializeClassificationFilter(userPreferences.loungesClassificationFilter.first())
                val (nextTrip, mine) = deserializeOriginSelection(userPreferences.loungesOriginFilter.first())
                _nextTripSelected.value = nextTrip
                _mineSelected.value = mine
            }
        }
    }

    private val allItems = combine(
        salaRepository.getAllWithDetails(),
        cardRepository.getActiveCards(),
        beneficioRepository.getAll()
    ) { salas, cards, beneficios ->
        val cardIds = cards.map { it.id }.toSet()
        val activeBeneficios = beneficios.filter { it.cardId in cardIds }
        salas.map { sala ->
            LoungeUiItem(
                sala = sala,
                hasAccess = AccessChecker.isCoberta(sala, cards, activeBeneficios)
            )
        }
    }

    private val filterSelection = combine(
        _favoritesSelected,
        _selectedProgramIds,
        _classificationFilter,
        _nextTripSelected,
        _mineSelected
    ) { favorites, programIds, classification, nextTrip, mine ->
        FilterSelection(favorites, programIds, classification, nextTrip, mine)
    }

    // AJUSTE 2: which programs appear as filter chips — the user's actual
    // coverage via some card's benefício, never the full catalog. Saldo is
    // deliberately not read here: a benefício with 0 acessos restantes (or an
    // Ilimitado one) still counts, since coverage is "the program is linked
    // to a card", not "there's balance left". getActiveCards() matches the
    // same active-card restriction allItems/AccessChecker.isCoberta already
    // use above, kept consistent rather than introducing a second notion of
    // "the user's cards". Only feeds the filter CHIP list — never used to
    // decide which Salas VIP are shown, that logic (matchesFilter below) is
    // untouched.
    private val coveredProgramIds = combine(
        cardRepository.getActiveCards(),
        beneficioRepository.getAll()
    ) { cards, beneficios ->
        val cardIds = cards.map { it.id }.toSet()
        beneficios.filter { it.cardId in cardIds }.map { it.programId }.toSet()
    }

    // AJUSTE (Salas VIP para o próximo voo): same (airport, categoria)
    // selection as Home's "Salas VIP para o próximo voo" — see NextTripResolver
    // kdoc. "A lógica utilizada pelo filtro 'Próximo voo' deve ser a mesma
    // utilizada para determinar as salas exibidas na seção da tela inicial" —
    // never duplicate this selection. Source switched from the next trip's
    // linked flights to the next flight itself, independent of any travel link.
    // AJUSTE (Rodada 05): re-evaluated every 30s (same ticker as Home), so the
    // filter moves on to the following flight right after departure.
    private val nextTripAirportCategoryPairs = combine(flightRepository.getAll(), NextTripResolver.nextFlightTicker) { flights, _ ->
        NextTripResolver.nextFlight(flights)?.let { NextTripResolver.airportCategoryPairsForFlight(it) }.orEmpty()
    }.distinctUntilChanged()

    private val filtersAndCoverage = combine(filterSelection, coveredProgramIds, nextTripAirportCategoryPairs) { f, coverage, nextTripPairs -> Triple(f, coverage, nextTripPairs) }

    val uiState: StateFlow<LoungesUiState> = combine(
        allItems,
        _query,
        filtersAndCoverage,
        programRepository.getAll()
    ) { items, query, filtersWithCoverage, programs ->
        val normalizedQuery = query.normalizeForSearch()
        val (f, coveredProgramIds, nextTripPairs) = filtersWithCoverage
        val visible = items.filter { item ->
            val sala = item.sala.sala
            // AJUSTE (Rodada 10): sem depender de acento nem de maiúsculas
            // ("belem" acha "Belém"), e também por estado e país.
            val matchesQuery = normalizedQuery.isEmpty() ||
                sala.matchesSearch(normalizedQuery)
            // AJUSTE (filtros combináveis): "Todos" (nem favoritos nem programa
            // selecionado) = sem restrição; múltiplos programas combinam via OR
            // entre si; favoritos combina via AND com o resultado dos programas.
            val matchesFilter = if (!f.favoritesSelected && f.selectedProgramIds.isEmpty()) {
                true
            } else {
                (!f.favoritesSelected || sala.isFavorita) &&
                    (f.selectedProgramIds.isEmpty() || item.sala.programas.any { it.id in f.selectedProgramIds })
            }
            val matchesClassification = when (f.classificationFilter) {
                LoungeClassificationFilter.All -> true
                LoungeClassificationFilter.National -> sala.classificacao == SalaVipEntity.NACIONAL
                LoungeClassificationFilter.International -> sala.classificacao == SalaVipEntity.INTERNACIONAL
            }
            // Only accessible salas — unlike the other filters here, which show
            // every match regardless of access.
            val matchesNextTrip = !f.nextTripSelected ||
                ((sala.codigoIATA to sala.classificacao) in nextTripPairs && item.hasAccess)
            val matchesMine = !f.mineSelected || sala.isCustom
            matchesQuery && matchesFilter && matchesClassification && matchesNextTrip && matchesMine
        }

        LoungesUiState(
            query = query,
            favoritesSelected = f.favoritesSelected,
            selectedProgramIds = f.selectedProgramIds,
            classificationFilter = f.classificationFilter,
            nextTripSelected = f.nextTripSelected,
            mineSelected = f.mineSelected,
            visible = visible,
            programs = programs.filter { it.id in coveredProgramIds }.distinctBy { it.id }.sortedBy { it.name.lowercase() }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LoungesUiState()
    )

    fun setQuery(value: String) {
        _query.value = value
    }

    fun toggleFavorites() {
        _favoritesSelected.value = !_favoritesSelected.value
        persistFilterSelection()
    }

    fun toggleProgram(programId: String) {
        _selectedProgramIds.value = _selectedProgramIds.value.let { current ->
            if (programId in current) current - programId else current + programId
        }
        persistFilterSelection()
    }

    /** "Todos" chip of the programs row — clears favorites + all selected programs. */
    fun clearProgramsFilter() {
        _favoritesSelected.value = false
        _selectedProgramIds.value = emptySet()
        persistFilterSelection()
    }

    private fun persistFilterSelection() {
        viewModelScope.launch {
            userPreferences.setLoungesFilter(serializeFilterSelection(_favoritesSelected.value, _selectedProgramIds.value))
        }
    }

    fun setClassificationFilter(filter: LoungeClassificationFilter) {
        _classificationFilter.value = if (_classificationFilter.value == filter) LoungeClassificationFilter.All else filter
        viewModelScope.launch { userPreferences.setLoungesClassificationFilter(_classificationFilter.value.serialize()) }
    }

    fun toggleNextTrip() {
        _nextTripSelected.value = !_nextTripSelected.value
        persistOriginSelection()
    }

    fun toggleMine() {
        _mineSelected.value = !_mineSelected.value
        persistOriginSelection()
    }

    /** "Todos" chip of the context row — clears classification + próxima viagem + minhas salas. */
    fun clearContextFilters() {
        _classificationFilter.value = LoungeClassificationFilter.All
        _nextTripSelected.value = false
        _mineSelected.value = false
        viewModelScope.launch {
            userPreferences.setLoungesClassificationFilter(LoungeClassificationFilter.All.serialize())
            userPreferences.setLoungesOriginFilter(serializeOriginSelection(false, false))
        }
    }

    private fun persistOriginSelection() {
        viewModelScope.launch {
            userPreferences.setLoungesOriginFilter(serializeOriginSelection(_nextTripSelected.value, _mineSelected.value))
        }
    }

    companion object {
        // AJUSTE (filtro "Próxima viagem"): one-shot flag set by the Home "Ver
        // mais" click on the "Salas para sua próxima viagem" row just before
        // navigating here, consumed in init{} above. Every other way of opening
        // Salas VIP (bottom tab, onboarding card, etc.) never touches this and
        // keeps today's exact behavior (persisted filters, or "Todos").
        var pendingNextTripFilter: Boolean = false
    }
}

/** AJUSTE (Rodada 10): [normalizedQuery] já passou por [normalizeForSearch]. */
internal fun SalaVipEntity.matchesSearch(normalizedQuery: String): Boolean =
    listOf(nome, codigoIATA, cidade, estado, pais).any { it.normalizeForSearch().contains(normalizedQuery) }
