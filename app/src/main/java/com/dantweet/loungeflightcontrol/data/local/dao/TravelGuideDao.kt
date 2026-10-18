package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideCitySummary
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TravelGuideDao {

    @Query("SELECT * FROM travel_guide_entries WHERE cityKey = :cityKey ORDER BY createdAt ASC")
    fun getByCityKey(cityKey: String): Flow<List<TravelGuideEntryEntity>>

    @Query("SELECT * FROM travel_guide_entries WHERE cityKey = :cityKey ORDER BY createdAt ASC")
    suspend fun getByCityKeyList(cityKey: String): List<TravelGuideEntryEntity>

    @Query("SELECT * FROM travel_guide_entries WHERE id = :id")
    suspend fun getById(id: String): TravelGuideEntryEntity?

    @Query("SELECT * FROM travel_guide_entries")
    suspend fun getAllList(): List<TravelGuideEntryEntity>

    // AJUSTE (tela geral de Guias de Viagem): uma linha por cidade que já tem
    // ao menos um registro — a ordenação alfabética (acento-insensível) é
    // aplicada em Kotlin, mesmo padrão já usado em TravelGuideViewModel.
    @Query(
        "SELECT cityKey, cityName, cityState, cityCountryCode, COUNT(*) as entryCount " +
            "FROM travel_guide_entries GROUP BY cityKey"
    )
    fun getCityGuides(): Flow<List<TravelGuideCitySummary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TravelGuideEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TravelGuideEntryEntity>)

    @Update
    suspend fun update(entity: TravelGuideEntryEntity)

    @Query("DELETE FROM travel_guide_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM travel_guide_entries")
    suspend fun clear()
}
