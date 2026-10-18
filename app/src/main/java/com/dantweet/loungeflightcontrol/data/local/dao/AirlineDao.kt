package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AirlineDao {

    @Query("SELECT * FROM airlines ORDER BY sortOrder ASC, name ASC")
    fun getAll(): Flow<List<AirlineEntity>>

    @Query("SELECT * FROM airlines ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllList(): List<AirlineEntity>

    @Query("SELECT * FROM airlines WHERE iata = :iata")
    suspend fun getByIata(iata: String): AirlineEntity?

    @Query("SELECT COUNT(*) FROM airlines")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AirlineEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefaults(entities: List<AirlineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<AirlineEntity>)

    @Update
    suspend fun update(entity: AirlineEntity)

    @Query("DELETE FROM airlines WHERE iata = :iata")
    suspend fun deleteByIata(iata: String)

    @Query("DELETE FROM airlines")
    suspend fun clear()
}
