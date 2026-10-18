package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseClosureEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseClosureDao {

    @Query("SELECT * FROM expense_closures WHERE tripId = :tripId")
    fun getByTrip(tripId: String): Flow<ExpenseClosureEntity?>

    @Query("SELECT * FROM expense_closures WHERE tripId = :tripId")
    suspend fun getByTripOnce(tripId: String): ExpenseClosureEntity?

    @Query("SELECT * FROM expense_closures")
    suspend fun getAllList(): List<ExpenseClosureEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ExpenseClosureEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ExpenseClosureEntity>)

    @Query("DELETE FROM expense_closures")
    suspend fun clear()
}
