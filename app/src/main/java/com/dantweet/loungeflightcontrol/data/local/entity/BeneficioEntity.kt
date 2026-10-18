package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

const val TIPO_LIMITADO = "LIMITADO"
const val TIPO_ILIMITADO = "ILIMITADO"

@Serializable
@Entity(
    tableName = "beneficios",
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"]
        )
    ],
    indices = [Index("cardId"), Index("programId")]
)
data class BeneficioEntity(
    @PrimaryKey val id: String,
    val cardId: String,
    val programId: String,
    val tipoBeneficio: String,
    val quantidadeAcessos: Int?,
    val dataVencimento: Long?,
    val observacoes: String = "",
    val quantidadeAcessosVisitantes: Int? = null
)
