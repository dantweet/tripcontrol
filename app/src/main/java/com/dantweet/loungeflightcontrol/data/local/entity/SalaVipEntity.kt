package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "salas_vip")
data class SalaVipEntity(
    @PrimaryKey val id: String,
    val nome: String,
    val codigoIATA: String,
    val cidade: String,
    // AJUSTE 3: structured state, resolved from the same cities table used
    // elsewhere in the app (see CitySelector) — cidade/pais stay as their own
    // columns (compatibility with existing data/backups), estado is additive.
    val estado: String = "",
    val pais: String = "",
    val terminal: String = "",
    val proximoPortao: String = "",
    val horarios: String = "",
    val localizacaoFisica: String = "",
    val localizacao: String = "",
    val politicaAcompanhantes: String = "",
    val regrasAcesso: String = "",
    val avaliacao: Float = 0f,
    val isFavorita: Boolean = false,
    val observacoes: String = "",
    val classificacao: String = SalaVipEntity.NACIONAL,
    // Origin of the record, not of any edit made to it — a STANDARD (seed) lounge
    // stays STANDARD even after the user personalizes it (favorito, regras de
    // acesso, etc.). Only lounges created from scratch via SalaEditScreen are USER.
    val isCustom: Boolean = false
) {
    companion object {
        const val NACIONAL = "NACIONAL"
        const val INTERNACIONAL = "INTERNACIONAL"
    }
}
