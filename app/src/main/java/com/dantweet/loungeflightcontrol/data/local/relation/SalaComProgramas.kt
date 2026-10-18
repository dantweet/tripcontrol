package com.dantweet.loungeflightcontrol.data.local.relation

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import com.dantweet.loungeflightcontrol.data.local.entity.AmenityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef

data class SalaComProgramas(
    @Embedded val sala: SalaVipEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "salaVipId"
    )
    val amenities: List<AmenityEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = SalaVipProgramaCrossRef::class,
            parentColumn = "salaVipId",
            entityColumn = "programaId"
        )
    )
    val programas: List<ProgramEntity>
)
