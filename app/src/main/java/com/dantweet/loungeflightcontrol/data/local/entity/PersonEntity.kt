package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Pessoa do Cadastro Global — cadastrada uma única vez e reutilizada em várias
 * viagens. O vínculo pessoa↔viagem continua sendo [TripParticipantEntity]
 * (`personId`), que preserva o id histórico usado por Despesas.
 *
 * [isOwner]: a pessoa-proprietário (o usuário do app) — exatamente uma, sempre
 * com o id [OWNER_ID], nunca removível nem inativável. Seu [name] espelha o nome
 * de Configurações (já padronizado por `formatPersonName`).
 *
 * [isActive]: false = a pessoa não aparece na seleção de novas viagens, mas
 * continua vinculada ao histórico e nas estatísticas, e pode ser reativada.
 */
@Entity(tableName = "people")
@Serializable
data class PersonEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isActive: Boolean = true,
    val isOwner: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val OWNER_ID = "owner_person"
    }
}
