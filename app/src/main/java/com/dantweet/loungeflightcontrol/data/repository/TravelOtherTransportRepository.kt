package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.TravelOtherTransportDao
import com.dantweet.loungeflightcontrol.data.local.entity.TravelOtherTransportEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TravelOtherTransportRepository @Inject constructor(private val dao: TravelOtherTransportDao) {

    fun getByTravel(travelId: String): Flow<List<TravelOtherTransportEntity>> = dao.getByTravel(travelId)

    fun getAll(): Flow<List<TravelOtherTransportEntity>> = dao.getAll()

    suspend fun getById(id: String): TravelOtherTransportEntity? = dao.getById(id)

    suspend fun getAllList(): List<TravelOtherTransportEntity> = dao.getAllList()

    suspend fun save(entity: TravelOtherTransportEntity) = dao.insert(entity)

    suspend fun update(entity: TravelOtherTransportEntity) = dao.update(entity)

    suspend fun delete(id: String) = dao.deleteById(id)
}
