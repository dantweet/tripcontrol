package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.TravelOtherTransportEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TravelOtherTransportDao {

    @Query("SELECT * FROM travel_other_transport WHERE travelId = :travelId ORDER BY date ASC, time ASC")
    fun getByTravel(travelId: String): Flow<List<TravelOtherTransportEntity>>

    @Query("SELECT * FROM travel_other_transport")
    fun getAll(): Flow<List<TravelOtherTransportEntity>>

    @Query("SELECT * FROM travel_other_transport WHERE id = :id")
    suspend fun getById(id: String): TravelOtherTransportEntity?

    @Query("SELECT * FROM travel_other_transport")
    suspend fun getAllList(): List<TravelOtherTransportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TravelOtherTransportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TravelOtherTransportEntity>)

    @Update
    suspend fun update(entity: TravelOtherTransportEntity)

    @Query("DELETE FROM travel_other_transport WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM travel_other_transport")
    suspend fun clear()

    /** AJUSTE (Rodada 12, auditoria B18): grava só o vínculo, sem reescrever a linha inteira. */
    @Query("UPDATE travel_other_transport SET linkedExpenseId = :expenseId WHERE id IN (:ids)")
    suspend fun setLinkedExpense(ids: List<String>, expenseId: String)
}
