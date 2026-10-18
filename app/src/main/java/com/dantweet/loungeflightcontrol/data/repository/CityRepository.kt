package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.CityDao
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import javax.inject.Inject
import javax.inject.Singleton

private const val MAX_RESULTS = 20
private const val MIN_QUERY_LENGTH = 2

@Singleton
class CityRepository @Inject constructor(private val cityDao: CityDao) {

    suspend fun search(query: String): List<CityEntity> {
        val normalized = query.normalizeForSearch()
        if (normalized.length < MIN_QUERY_LENGTH) return emptyList()
        return cityDao.search(query = normalized, prefix = normalized, limit = MAX_RESULTS)
    }

    // AJUSTE (padronização "Cidade, Estado, País"): usado onde só o countryCode
    // (2 letras) está disponível para exibição — Guia de Viagem, ver
    // CityDao.findCountryNameByCode.
    suspend fun getCountryName(countryCode: String?): String? =
        countryCode?.takeIf { it.isNotBlank() }?.let { cityDao.findCountryNameByCode(it) }

    // AJUSTE (Estatísticas para nerds): a tabela `cities` é um catálogo de
    // referência fechado (IBGE + GeoNames) — nunca contém cidades criadas pelo
    // usuário, então esta contagem é sempre o tamanho do catálogo embarcado.
    suspend fun count(): Int = cityDao.count()
}
