package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dantweet.loungeflightcontrol.data.local.entity.AutocompleteEntryEntity

@Dao
interface AutocompleteDao {

    @Query(
        "SELECT value FROM autocomplete_entries " +
            "WHERE category = :category AND normalizedValue LIKE '%' || :normalizedQuery || '%' " +
            "ORDER BY updatedAt DESC LIMIT :limit"
    )
    suspend fun search(category: String, normalizedQuery: String, limit: Int): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AutocompleteEntryEntity)

    @Query("SELECT * FROM autocomplete_entries")
    suspend fun getAllList(): List<AutocompleteEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<AutocompleteEntryEntity>)

    @Query("DELETE FROM autocomplete_entries")
    suspend fun clear()
}
