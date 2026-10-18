package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.AirlineDao
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AirlineRepository @Inject constructor(
    private val dao: AirlineDao,
    private val userPreferences: UserPreferences
) {

    // AJUSTE 2: alphabetical by name (accent-insensitive) until the user has
    // manually reordered at least once — from then on, the persisted sortOrder
    // (dao's own ORDER BY) is used as-is. Single source of ordering truth,
    // shared by every screen that reads airlines (cadastro, seleção no voo).
    fun getAll(): Flow<List<AirlineEntity>> =
        combine(dao.getAll(), userPreferences.airlinesOrderCustomized) { airlines, customized ->
            if (customized) airlines else airlines.sortedBy { it.name.normalizeForSearch() }
        }

    suspend fun getAllList(): List<AirlineEntity> {
        val airlines = dao.getAllList()
        val customized = userPreferences.airlinesOrderCustomized.first()
        return if (customized) airlines else airlines.sortedBy { it.name.normalizeForSearch() }
    }

    suspend fun getByIata(iata: String): AirlineEntity? = dao.getByIata(iata)

    suspend fun save(entity: AirlineEntity) = dao.insert(entity)

    suspend fun update(entity: AirlineEntity) = dao.update(entity)

    suspend fun delete(iata: String) = dao.deleteByIata(iata)
}
