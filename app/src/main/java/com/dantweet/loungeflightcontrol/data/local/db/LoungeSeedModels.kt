package com.dantweet.loungeflightcontrol.data.local.db

import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import kotlinx.serialization.Serializable

@Serializable
data class LoungeSeedDto(
    val id: String,
    val name: String,
    val airportCode: String,
    val city: String,
    val country: String,
    val terminal: String = "",
    val horarios: String = "",
    val localizacaoFisica: String = "",
    val classification: String = SalaVipEntity.NACIONAL
)

@Serializable
data class LoungeProgramSeedDto(
    val loungeId: String,
    val programId: String
)

@Serializable
data class LoungeAmenitySeedDto(
    val loungeId: String,
    val amenityType: String
)

fun LoungeSeedDto.toEntity(): SalaVipEntity = SalaVipEntity(
    id = id,
    nome = name,
    codigoIATA = airportCode,
    cidade = city,
    pais = country,
    terminal = terminal,
    horarios = horarios,
    localizacaoFisica = localizacaoFisica,
    classificacao = classification,
    isCustom = false
)
