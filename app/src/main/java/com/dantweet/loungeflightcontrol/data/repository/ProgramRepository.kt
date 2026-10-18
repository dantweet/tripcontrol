package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.ProgramDao
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProgramRepository @Inject constructor(
    private val programDao: ProgramDao
) {
    fun getAll(): Flow<List<ProgramEntity>> = programDao.getAll()

    suspend fun getAllList(): List<ProgramEntity> = programDao.getAllList()

    suspend fun getById(id: String): ProgramEntity? = programDao.getById(id)

    suspend fun insert(program: ProgramEntity) = programDao.insert(program)

    suspend fun deleteById(id: String) = programDao.deleteById(id)
}
