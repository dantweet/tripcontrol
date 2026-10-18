package com.dantweet.loungeflightcontrol.data.local.db

import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import kotlinx.serialization.Serializable

@Serializable
data class CitySeedDto(
    val city: String,
    val state: String,
    val country: String,
    val countryCode: String
)

fun CitySeedDto.toEntity(): CityEntity = CityEntity(
    city = city,
    state = state,
    country = country,
    countryCode = countryCode,
    searchKey = city.normalizeForSearch()
)
