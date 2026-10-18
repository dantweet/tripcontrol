package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "utilizacoes",
    foreignKeys = [
        ForeignKey(
            entity = SalaVipEntity::class,
            parentColumns = ["id"],
            childColumns = ["salaVipId"],
            // SET_NULL: deleting a lounge orphans its history instead of blocking
            // (NO_ACTION) or erasing it (CASCADE). UI shows fallback_lounge_removed.
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = BeneficioEntity::class,
            parentColumns = ["id"],
            childColumns = ["beneficioId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("salaVipId"), Index("beneficioId"), Index("cardId")]
)
data class UtilizacaoEntity(
    @PrimaryKey val id: String,
    val salaVipId: String?,
    val beneficioId: String,
    val cardId: String,
    val programaId: String,
    val dataHora: Long,
    val acompanhantes: Int = 0,
    val consumoTotal: Int,
    val numeroVoo: String = "",
    val observacoes: String = ""
)
