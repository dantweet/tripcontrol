package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dantweet.loungeflightcontrol.data.local.entity.SettlementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SettlementDao {

    @Query("SELECT * FROM settlements WHERE tripId = :tripId ORDER BY currency ASC, createdAt ASC")
    fun getByTrip(tripId: String): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements WHERE tripId = :tripId ORDER BY currency ASC, createdAt ASC")
    suspend fun getByTripList(tripId: String): List<SettlementEntity>

    @Query("SELECT * FROM settlements")
    suspend fun getAllList(): List<SettlementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SettlementEntity>)

    @Query("UPDATE settlements SET isPaid = :isPaid WHERE id = :id")
    suspend fun setPaid(id: String, isPaid: Boolean)

    // AJUSTE 37: qualquer alteração financeira nas despesas de uma viagem já
    // calculada volta TODOS os acertos daquela viagem para Não pago — nunca
    // apenas o acerto afetado.
    @Query("UPDATE settlements SET isPaid = 0 WHERE tripId = :tripId")
    suspend fun resetAllUnpaid(tripId: String)

    @Query("DELETE FROM settlements WHERE tripId = :tripId")
    suspend fun deleteByTrip(tripId: String)

    @Query("DELETE FROM settlements")
    suspend fun clear()
}
