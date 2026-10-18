package com.dantweet.loungeflightcontrol.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity

data class CartaoComBeneficios(
    @Embedded val card: CardEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "cardId"
    )
    val beneficios: List<BeneficioEntity>
)
