package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgramDao {

    @Query("SELECT * FROM programs ORDER BY name ASC")
    fun getAll(): Flow<List<ProgramEntity>>

    @Query("SELECT * FROM programs ORDER BY name ASC")
    suspend fun getAllList(): List<ProgramEntity>

    @Query("SELECT COUNT(*) FROM programs")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(program: ProgramEntity)

    // Real UPDATE, unlike insert()'s REPLACE (DELETE+INSERT under SQLite, which
    // would fire ON DELETE CASCADE on sala_programa.programaId and wipe every
    // lounge association for this program — see DatabaseSeeder's default-program
    // rename sync, the one caller that must edit an EXISTING program in place).
    @Update
    suspend fun update(program: ProgramEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(programs: List<ProgramEntity>)

    @Query("SELECT * FROM programs WHERE id = :id")
    suspend fun getById(id: String): ProgramEntity?

    @Query("DELETE FROM programs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM programs")
    suspend fun clear()
}
