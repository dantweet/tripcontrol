package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.AutocompleteDao
import com.dantweet.loungeflightcontrol.data.local.entity.AutocompleteEntryEntity
import com.dantweet.loungeflightcontrol.domain.model.AutocompleteCategory
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Shared suggestion history behind every autocomplete field in the app (see
 * `AutocompleteCategory` for the list of namespaces and `AutocompleteTextField`
 * for the UI side). Matching and dedupe are both case- and accent-insensitive.
 *
 * Suggestions combine two sources: the explicit history table ([dao]) and
 * values already present in the user's own data (trip destination cities,
 * transport origins/destinations, lodging names, car rental agencies,
 * transport companies) — so a value typed once anywhere in the app is
 * suggested everywhere else immediately, including right after a backup
 * restore/import, without needing a separate "record" step.
 */
@Singleton
class AutocompleteRepository @Inject constructor(
    private val dao: AutocompleteDao,
    private val travelRepository: TravelRepository,
    private val travelDestinationRepository: TravelDestinationRepository,
    private val travelLodgingRepository: TravelLodgingRepository,
    private val travelCarRentalRepository: TravelCarRentalRepository,
    private val travelOtherTransportRepository: TravelOtherTransportRepository
) {

    suspend fun search(category: AutocompleteCategory, query: String, limit: Int = 8): List<String> {
        val normalized = query.normalizeForSearch()
        if (normalized.isEmpty()) return emptyList()

        val historyMatches = dao.search(category.name, normalized, limit)
        val liveMatches = liveValues(category)
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.normalizeForSearch().contains(normalized) }

        // History first (already ordered by most recently used), then live data —
        // deduped case/accent-insensitively, keeping whichever casing was seen first.
        val merged = LinkedHashMap<String, String>()
        (historyMatches.asSequence() + liveMatches).forEach { value ->
            merged.putIfAbsent(value.normalizeForSearch(), value)
        }
        return merged.values.take(limit)
    }

    private suspend fun liveValues(category: AutocompleteCategory): List<String> = when (category) {
        AutocompleteCategory.CITY ->
            travelRepository.getAllList().map { it.destinationCity } +
                travelOtherTransportRepository.getAllList().flatMap { listOf(it.origin, it.destination) }
        AutocompleteCategory.COUNTRY ->
            travelRepository.getAllList().mapNotNull { it.stateCountry } +
                travelDestinationRepository.getAllList().mapNotNull { it.stateCountry }
        AutocompleteCategory.LODGING_NAME ->
            travelLodgingRepository.getAllList().map { it.name }
        AutocompleteCategory.CAR_RENTAL_AGENCY ->
            travelCarRentalRepository.getAllList().map { it.agency }
        AutocompleteCategory.TRANSPORT_COMPANY ->
            travelOtherTransportRepository.getAllList().map { it.company }
        // AJUSTE (Despesas): sem fonte "ao vivo" equivalente às demais categorias —
        // a sugestão vem só do histórico explícito (dao.search), povoado por record()
        // a cada despesa salva.
        AutocompleteCategory.EXPENSE_DESCRIPTION -> emptyList()
    }

    suspend fun record(category: AutocompleteCategory, value: String) {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return
        dao.upsert(
            AutocompleteEntryEntity(
                category = category.name,
                normalizedValue = trimmed.normalizeForSearch(),
                value = trimmed,
                updatedAt = System.currentTimeMillis()
            )
        )
    }
}
