package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.data.local.dao.CityDao
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity

/**
 * Resolves free-text city/country data (from before the structured cities
 * table existed, or from an old backup) against the current `cities` table —
 * shared by DatabaseSeeder's one-time legacy-location migrations and
 * BackupManager's Sala VIP cidade/estado/país restore (AJUSTE 3), so both
 * follow the exact same "never guess" rule.
 *
 * Returns null (leave the legacy data exactly as is) whenever the match
 * isn't unambiguous — zero or multiple candidates — rather than picking a
 * similar city, inventing a state/country, or discarding the old data.
 */
suspend fun findUniqueCityMatch(cityDao: CityDao, rawCity: String, rawCountry: String?): CityEntity? {
    // Old free text often carried a "/UF" or ", State" suffix the user typed
    // manually — take the text before the first separator as the best-effort
    // city name candidate; anything after it is ignored, never guessed at.
    val candidate = rawCity.substringBefore("/").substringBefore(",").trim()
    if (candidate.isBlank()) return null

    val matches = cityDao.findExactBySearchKey(candidate.normalizeForSearch())
    val filtered = if (!rawCountry.isNullOrBlank()) {
        val countryKey = rawCountry.normalizeForSearch()
        matches.filter { it.country.normalizeForSearch() == countryKey }
    } else {
        matches
    }
    // Ambiguous (0 or 2+ candidates) => leave the legacy data exactly as is.
    return filtered.singleOrNull()
}
