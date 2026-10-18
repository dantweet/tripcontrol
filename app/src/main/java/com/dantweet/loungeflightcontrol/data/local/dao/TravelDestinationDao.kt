package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TravelDestinationDao {

    @Query("SELECT * FROM travel_destination WHERE travelId = :travelId ORDER BY `order` ASC")
    fun getByTravel(travelId: String): Flow<List<TravelDestinationEntity>>

    @Query("SELECT * FROM travel_destination")
    fun getAll(): Flow<List<TravelDestinationEntity>>

    @Query("SELECT * FROM travel_destination")
    suspend fun getAllList(): List<TravelDestinationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TravelDestinationEntity>)

    @Query("DELETE FROM travel_destination WHERE travelId = :travelId")
    suspend fun deleteByTravel(travelId: String)

    @Transaction
    suspend fun replaceForTravel(travelId: String, entities: List<TravelDestinationEntity>) {
        deleteByTravel(travelId)
        insertAll(entities)
    }

    @Query("DELETE FROM travel_destination")
    suspend fun clear()
}
