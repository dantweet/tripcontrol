package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.TripParticipantDao
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TripParticipantRepository @Inject constructor(private val dao: TripParticipantDao) {

    fun getByTrip(tripId: String): Flow<List<TripParticipantEntity>> = dao.getByTrip(tripId)

    suspend fun getByTripList(tripId: String): List<TripParticipantEntity> = dao.getByTripList(tripId)

    suspend fun getAllList(): List<TripParticipantEntity> = dao.getAllList()

    fun observeAll(): Flow<List<TripParticipantEntity>> = dao.observeAll()

    suspend fun getOwner(tripId: String): TripParticipantEntity? = dao.getOwner(tripId)

    suspend fun insertAll(entities: List<TripParticipantEntity>) = dao.insertAll(entities)

    /** Nunca remove o proprietário — ver guarda em [TripParticipantDao.deleteById]. */
    suspend fun remove(id: String) = dao.deleteById(id)

    suspend fun replaceForTravel(tripId: String, entities: List<TripParticipantEntity>) =
        dao.replaceForTravel(tripId, entities)

    suspend fun renameAllOwners(name: String) = dao.renameAllOwners(name)
}
