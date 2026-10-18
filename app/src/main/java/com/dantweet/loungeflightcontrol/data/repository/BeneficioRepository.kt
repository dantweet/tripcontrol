package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.BeneficioDao
import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BeneficioRepository @Inject constructor(
    private val beneficioDao: BeneficioDao
) {
    fun getAll(): Flow<List<BeneficioEntity>> = beneficioDao.getAll()

    fun getByCard(cardId: String): Flow<List<BeneficioEntity>> = beneficioDao.getByCard(cardId)

    suspend fun countByPrograma(programId: String): Int = beneficioDao.countByPrograma(programId)

    suspend fun getAllList(): List<BeneficioEntity> = beneficioDao.getAllList()

    suspend fun insert(beneficio: BeneficioEntity) = beneficioDao.insert(beneficio)

    suspend fun insertAll(beneficios: List<BeneficioEntity>) = beneficioDao.insertAll(beneficios)

    suspend fun update(beneficio: BeneficioEntity) = beneficioDao.update(beneficio)

    suspend fun delete(beneficio: BeneficioEntity) = beneficioDao.delete(beneficio)
}
