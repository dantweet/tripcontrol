package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity

@Dao
interface CityDao {

    @Query("SELECT COUNT(*) FROM cities")
    suspend fun count(): Int

    // IGNORE (not REPLACE): a future cities.json update should only append new
    // rows, never touch/renumber already-inserted ones — their autoGenerate id
    // must stay stable for as long as anything could reference it.
    //
    // AJUSTE (cidades do Paraguai): IGNORE only ever triggers on a primary-key
    // conflict, but `id` is autoGenerate and every seeded row arrives with
    // id=0 (Room/SQLite then always assigns a fresh, never-colliding rowid) —
    // so IGNORE alone can NEVER actually detect an already-seeded city. Re-
    // running this with the full catalog on an install that already has it
    // would silently duplicate the entire table. DatabaseSeeder.seedCitiesIfNeeded()
    // now filters out already-present (city, state, countryCode) tuples via
    // [getAllIdentityKeys] BEFORE calling this — insertAll itself is unchanged,
    // and IGNORE stays as a harmless extra safety net, not the real guard.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(cities: List<CityEntity>)

    // See the AJUSTE note on [insertAll] above — one cheap query, loaded once
    // per seed-version bump, to compute which of the loaded JSON rows are
    // genuinely new before inserting.
    @Query("SELECT city || '|' || state || '|' || countryCode FROM cities")
    suspend fun getAllIdentityKeys(): List<String>

    // Prefix match (start of the name, or start of a word within it — e.g. "jan"
    // finds "Rio de Janeiro") ranked above plain substring matches, so typing
    // "bras" surfaces Brasília before an unrelated city that merely contains it.
    @Query(
        """
        SELECT * FROM cities
        WHERE searchKey LIKE :prefix || '%'
           OR searchKey LIKE '% ' || :query || '%'
        ORDER BY
            CASE WHEN searchKey LIKE :prefix || '%' THEN 0 ELSE 1 END,
            length(city),
            city
        LIMIT :limit
        """
    )
    suspend fun search(query: String, prefix: String, limit: Int): List<CityEntity>

    // Exact match only — used by the one-time legacy-data migration, which must
    // never guess: a single unambiguous exact hit or nothing at all.
    @Query("SELECT * FROM cities WHERE searchKey = :key")
    suspend fun findExactBySearchKey(key: String): List<CityEntity>

    // AJUSTE (padronização "Cidade, Estado, País"): resolve o nome completo do
    // país a partir do countryCode de 2 letras persistido pelo Guia de Viagem
    // (TravelGuideEntryEntity/TravelGuideCitySummary/TripGuideCityGroup só
    // guardam o código, nunca o nome) — reaproveita o mesmo texto já usado em
    // Viagem/Hospedagem/Sala VIP/Transporte para o mesmo país, em vez de uma
    // segunda fonte (ex. java.util.Locale) que poderia divergir na grafia.
    @Query("SELECT country FROM cities WHERE countryCode = :countryCode LIMIT 1")
    suspend fun findCountryNameByCode(countryCode: String): String?
}
