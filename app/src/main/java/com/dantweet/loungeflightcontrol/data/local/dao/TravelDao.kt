package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelFlightCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface TravelDao {

    @Query("SELECT * FROM travels ORDER BY startDate DESC")
    fun getAll(): Flow<List<TravelEntity>>

    @Query("SELECT * FROM travels ORDER BY startDate DESC")
    suspend fun getAllList(): List<TravelEntity>

    @Query("SELECT * FROM travels WHERE id = :id")
    fun getByIdFlow(id: String): Flow<TravelEntity?>

    @Query("SELECT * FROM travels WHERE id = :id")
    suspend fun getById(id: String): TravelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TravelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TravelEntity>)

    @Update
    suspend fun update(entity: TravelEntity)

    @Query("DELETE FROM travels WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM travels")
    suspend fun clear()

    // ── Flight cross-ref ─────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRef(ref: TravelFlightCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRefs(refs: List<TravelFlightCrossRef>)

    @Query("SELECT * FROM travel_flight")
    suspend fun getAllCrossRefs(): List<TravelFlightCrossRef>

    @Query("SELECT * FROM travel_flight")
    fun getAllCrossRefsFlow(): Flow<List<TravelFlightCrossRef>>

    @Query("SELECT flightId FROM travel_flight WHERE travelId = :travelId")
    fun getFlightIdsForTravel(travelId: String): Flow<List<String>>

    @Query("SELECT DISTINCT flightId FROM travel_flight")
    fun getAllLinkedFlightIds(): Flow<List<String>>

    @Query("DELETE FROM travel_flight WHERE travelId = :travelId AND flightId = :flightId")
    suspend fun deleteCrossRef(travelId: String, flightId: String)

    @Query("DELETE FROM travel_flight WHERE travelId = :travelId")
    suspend fun deleteCrossRefsByTravel(travelId: String)

    @Query("DELETE FROM travel_flight")
    suspend fun clearCrossRefs()

    @Query("SELECT COUNT(*) FROM travel_flight WHERE travelId = :travelId")
    suspend fun countFlightsForTravel(travelId: String): Int

    @Query("SELECT EXISTS(SELECT 1 FROM travel_flight WHERE flightId = :flightId)")
    suspend fun isFlightLinked(flightId: String): Boolean
}
