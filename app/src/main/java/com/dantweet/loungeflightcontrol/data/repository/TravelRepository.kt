package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.TravelDao
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelFlightCrossRef
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TravelRepository @Inject constructor(private val dao: TravelDao) {

    fun getAll(): Flow<List<TravelEntity>> = dao.getAll()

    suspend fun getAllList(): List<TravelEntity> = dao.getAllList()

    fun getByIdFlow(id: String): Flow<TravelEntity?> = dao.getByIdFlow(id)

    suspend fun getById(id: String): TravelEntity? = dao.getById(id)

    suspend fun save(entity: TravelEntity) = dao.insert(entity)

    suspend fun update(entity: TravelEntity) = dao.update(entity)

    suspend fun delete(id: String) = dao.deleteById(id)

    // ── Flight links ─────────────────────────────────────────────

    suspend fun linkFlight(travelId: String, flightId: String) =
        dao.insertCrossRef(TravelFlightCrossRef(travelId, flightId))

    suspend fun unlinkFlight(travelId: String, flightId: String) =
        dao.deleteCrossRef(travelId, flightId)

    fun getFlightIdsForTravel(travelId: String): Flow<List<String>> = dao.getFlightIdsForTravel(travelId)

    fun getAllLinkedFlightIds(): Flow<List<String>> = dao.getAllLinkedFlightIds()

    suspend fun getAllCrossRefs(): List<TravelFlightCrossRef> = dao.getAllCrossRefs()

    fun getAllCrossRefsFlow(): Flow<List<TravelFlightCrossRef>> = dao.getAllCrossRefsFlow()

    suspend fun insertCrossRefs(refs: List<TravelFlightCrossRef>) = dao.insertCrossRefs(refs)

    suspend fun clearCrossRefs() = dao.clearCrossRefs()

    suspend fun deleteCrossRefsByTravel(travelId: String) = dao.deleteCrossRefsByTravel(travelId)

    suspend fun countFlightsForTravel(travelId: String): Int = dao.countFlightsForTravel(travelId)

    suspend fun isFlightLinked(flightId: String): Boolean = dao.isFlightLinked(flightId)
}
