package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.FlightDao
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FlightRepository @Inject constructor(private val dao: FlightDao) {

    fun getAll(): Flow<List<FlightEntity>> = dao.getAll()

    suspend fun getAllList(): List<FlightEntity> = dao.getAllList()

    suspend fun getById(id: String): FlightEntity? = dao.getById(id)

    suspend fun countByAirline(iata: String): Int = dao.countByAirline(iata)

    suspend fun save(entity: FlightEntity) = dao.insert(entity)

    suspend fun update(entity: FlightEntity) = dao.update(entity)

    suspend fun delete(id: String) = dao.deleteById(id)

    suspend fun updateGate(id: String, gate: String?) = dao.updateGate(id, gate)
}
