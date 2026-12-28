package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.TravelCarRentalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TravelCarRentalDao {

    @Query("SELECT * FROM travel_car_rental WHERE travelId = :travelId ORDER BY pickupDate ASC, pickupTime ASC")
    fun getByTravel(travelId: String): Flow<List<TravelCarRentalEntity>>

    @Query("SELECT * FROM travel_car_rental WHERE id = :id")
    suspend fun getById(id: String): TravelCarRentalEntity?

    @Query("SELECT * FROM travel_car_rental")
    suspend fun getAllList(): List<TravelCarRentalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TravelCarRentalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TravelCarRentalEntity>)

    @Update
    suspend fun update(entity: TravelCarRentalEntity)

    @Query("DELETE FROM travel_car_rental WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM travel_car_rental")
    suspend fun clear()

    /** AJUSTE (Rodada 12, auditoria B18): grava só o vínculo, sem reescrever a linha inteira. */
    @Query("UPDATE travel_car_rental SET linkedExpenseId = :expenseId WHERE id IN (:ids)")
    suspend fun setLinkedExpense(ids: List<String>, expenseId: String)
}
