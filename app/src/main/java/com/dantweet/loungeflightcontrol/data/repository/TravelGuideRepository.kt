package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.TravelGuideDao
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideCitySummary
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideEntryEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TravelGuideRepository @Inject constructor(private val dao: TravelGuideDao) {

    fun getByCityKey(cityKey: String): Flow<List<TravelGuideEntryEntity>> = dao.getByCityKey(cityKey)

    suspend fun getById(id: String): TravelGuideEntryEntity? = dao.getById(id)

    fun getCityGuides(): Flow<List<TravelGuideCitySummary>> = dao.getCityGuides()

    suspend fun save(entity: TravelGuideEntryEntity) = dao.insert(entity)

    suspend fun update(entity: TravelGuideEntryEntity) = dao.update(entity)

    suspend fun delete(id: String) = dao.deleteById(id)
}
