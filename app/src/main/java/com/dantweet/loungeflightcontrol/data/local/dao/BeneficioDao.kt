package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BeneficioDao {

    @Query("SELECT * FROM beneficios")
    fun getAll(): Flow<List<BeneficioEntity>>

    @Query("SELECT * FROM beneficios")
    suspend fun getAllList(): List<BeneficioEntity>

    @Query("SELECT * FROM beneficios WHERE cardId = :cardId")
    fun getByCard(cardId: String): Flow<List<BeneficioEntity>>

    @Query("SELECT * FROM beneficios WHERE id = :id")
    suspend fun getById(id: String): BeneficioEntity?

    @Query("SELECT COUNT(*) FROM beneficios WHERE programId = :programId")
    suspend fun countByPrograma(programId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(beneficio: BeneficioEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(beneficios: List<BeneficioEntity>)

    @Update
    suspend fun update(beneficio: BeneficioEntity)

    @Delete
    suspend fun delete(beneficio: BeneficioEntity)

    @Query("DELETE FROM beneficios WHERE cardId = :cardId")
    suspend fun deleteByCard(cardId: String)

    @Query("DELETE FROM beneficios")
    suspend fun clear()
}
