package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UtilizacaoDao {

    @Query("SELECT * FROM utilizacoes ORDER BY dataHora DESC")
    fun getAll(): Flow<List<UtilizacaoEntity>>

    @Query("SELECT * FROM utilizacoes ORDER BY dataHora DESC")
    suspend fun getAllList(): List<UtilizacaoEntity>

    @Query("SELECT * FROM utilizacoes WHERE id = :id")
    suspend fun getById(id: String): UtilizacaoEntity?

    @Query("SELECT COALESCE(SUM(consumoTotal), 0) FROM utilizacoes WHERE beneficioId = :beneficioId")
    suspend fun consumoByBeneficio(beneficioId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(utilizacao: UtilizacaoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(utilizacoes: List<UtilizacaoEntity>)

    @Update
    suspend fun update(utilizacao: UtilizacaoEntity)

    @Query("DELETE FROM utilizacoes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM utilizacoes WHERE beneficioId = :beneficioId")
    suspend fun deleteByBeneficio(beneficioId: String)

    @Query("DELETE FROM utilizacoes")
    suspend fun clear()
}
