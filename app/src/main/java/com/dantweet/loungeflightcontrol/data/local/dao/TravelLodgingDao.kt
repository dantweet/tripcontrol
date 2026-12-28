package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.TravelLodgingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TravelLodgingDao {

    @Query("SELECT * FROM travel_lodging WHERE travelId = :travelId ORDER BY checkInDate ASC")
    fun getByTravel(travelId: String): Flow<List<TravelLodgingEntity>>

    @Query("SELECT * FROM travel_lodging")
    fun getAll(): Flow<List<TravelLodgingEntity>>

    @Query("SELECT * FROM travel_lodging WHERE id = :id")
    suspend fun getById(id: String): TravelLodgingEntity?

    @Query("SELECT * FROM travel_lodging")
    suspend fun getAllList(): List<TravelLodgingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TravelLodgingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TravelLodgingEntity>)

    @Update
    suspend fun update(entity: TravelLodgingEntity)

    @Query("DELETE FROM travel_lodging WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM travel_lodging")
    suspend fun clear()

    /** AJUSTE (Rodada 12, auditoria B18): grava só o vínculo, sem reescrever a linha inteira. */
    @Query("UPDATE travel_lodging SET linkedExpenseId = :expenseId WHERE id IN (:ids)")
    suspend fun setLinkedExpense(ids: List<String>, expenseId: String)
}
