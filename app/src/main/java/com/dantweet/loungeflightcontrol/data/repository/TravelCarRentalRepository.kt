package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.TravelCarRentalDao
import com.dantweet.loungeflightcontrol.data.local.entity.TravelCarRentalEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TravelCarRentalRepository @Inject constructor(private val dao: TravelCarRentalDao) {

    fun getByTravel(travelId: String): Flow<List<TravelCarRentalEntity>> = dao.getByTravel(travelId)

    suspend fun getById(id: String): TravelCarRentalEntity? = dao.getById(id)

    suspend fun getAllList(): List<TravelCarRentalEntity> = dao.getAllList()

    suspend fun save(entity: TravelCarRentalEntity) = dao.insert(entity)

    suspend fun update(entity: TravelCarRentalEntity) = dao.update(entity)

    suspend fun delete(id: String) = dao.deleteById(id)
}
