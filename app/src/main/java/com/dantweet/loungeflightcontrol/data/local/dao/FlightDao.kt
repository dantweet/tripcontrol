package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FlightDao {

    @Query("SELECT * FROM flights ORDER BY date ASC, departureTimeLocal ASC")
    fun getAll(): Flow<List<FlightEntity>>

    @Query("SELECT * FROM flights ORDER BY date ASC, departureTimeLocal ASC")
    suspend fun getAllList(): List<FlightEntity>

    @Query("SELECT * FROM flights WHERE id = :id")
    suspend fun getById(id: String): FlightEntity?

    @Query("SELECT COUNT(*) FROM flights WHERE airlineIata = :iata")
    suspend fun countByAirline(iata: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FlightEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<FlightEntity>)

    @Update
    suspend fun update(entity: FlightEntity)

    // AJUSTE (Portão de embarque): UPDATE direto da coluna — nunca INSERT OR
    // REPLACE, que apagaria em cascata o vínculo do voo com a viagem.
    @Query("UPDATE flights SET gate = :gate WHERE id = :id")
    suspend fun updateGate(id: String, gate: String?)

    @Query("DELETE FROM flights WHERE id = :id")
    suspend fun deleteById(id: String)

    // Not called anywhere today (automatic cleanup was removed — see FlightsViewModel).
    // Kept defensive regardless: never hard-delete a flight linked to a travel, so a
    // future cleanup routine can't silently break a trip's history.
    @Query("DELETE FROM flights WHERE date < :today AND id NOT IN (SELECT flightId FROM travel_flight)")
    suspend fun deleteExpired(today: String)

    @Query("DELETE FROM flights")
    suspend fun clear()

    /** AJUSTE (Rodada 12, auditoria B18): grava só o vínculo, sem reescrever a linha inteira. */
    @Query("UPDATE flights SET linkedExpenseId = :expenseId WHERE id IN (:ids)")
    suspend fun setLinkedExpense(ids: List<String>, expenseId: String)
}
