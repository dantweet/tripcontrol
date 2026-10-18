package com.dantweet.loungeflightcontrol.domain.model

import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity

data class AccessOption(
    val card: CardEntity,
    val program: ProgramEntity,
    val beneficio: BeneficioEntity,
    val remaining: Int?
)
