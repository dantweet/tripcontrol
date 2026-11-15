package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.UtilizacaoDao
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UtilizacaoRepository @Inject constructor(
    private val utilizacaoDao: UtilizacaoDao
) {
    fun getAll(): Flow<List<UtilizacaoEntity>> = utilizacaoDao.getAll()

    suspend fun getAllList(): List<UtilizacaoEntity> = utilizacaoDao.getAllList()

    suspend fun getById(id: String): UtilizacaoEntity? = utilizacaoDao.getById(id)

    suspend fun insert(utilizacao: UtilizacaoEntity) = utilizacaoDao.insert(utilizacao)

    suspend fun update(utilizacao: UtilizacaoEntity) = utilizacaoDao.update(utilizacao)

    suspend fun deleteById(id: String) = utilizacaoDao.deleteById(id)

    suspend fun deleteByBeneficio(beneficioId: String) = utilizacaoDao.deleteByBeneficio(beneficioId)
}
