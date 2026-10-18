package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.TravelLodgingDao
import com.dantweet.loungeflightcontrol.data.local.entity.TravelLodgingEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TravelLodgingRepository @Inject constructor(private val dao: TravelLodgingDao) {

    fun getByTravel(travelId: String): Flow<List<TravelLodgingEntity>> = dao.getByTravel(travelId)

    fun getAll(): Flow<List<TravelLodgingEntity>> = dao.getAll()

    suspend fun getById(id: String): TravelLodgingEntity? = dao.getById(id)

    suspend fun getAllList(): List<TravelLodgingEntity> = dao.getAllList()

    suspend fun save(entity: TravelLodgingEntity) = dao.insert(entity)

    suspend fun update(entity: TravelLodgingEntity) = dao.update(entity)

    suspend fun delete(id: String) = dao.deleteById(id)
}
