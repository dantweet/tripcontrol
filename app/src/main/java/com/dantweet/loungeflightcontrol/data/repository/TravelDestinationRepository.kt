package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.TravelDestinationDao
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TravelDestinationRepository @Inject constructor(private val dao: TravelDestinationDao) {

    fun getByTravel(travelId: String): Flow<List<TravelDestinationEntity>> = dao.getByTravel(travelId)

    fun getAll(): Flow<List<TravelDestinationEntity>> = dao.getAll()

    suspend fun getAllList(): List<TravelDestinationEntity> = dao.getAllList()

    suspend fun insertAll(entities: List<TravelDestinationEntity>) = dao.insertAll(entities)

    suspend fun replaceForTravel(travelId: String, entities: List<TravelDestinationEntity>) =
        dao.replaceForTravel(travelId, entities)
}
