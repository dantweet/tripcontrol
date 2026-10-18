package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.SalaVipDao
import com.dantweet.loungeflightcontrol.data.local.entity.AmenityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.local.relation.SalaComProgramas
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SalaVipRepository @Inject constructor(
    private val salaVipDao: SalaVipDao
) {
    fun getAllWithDetails(): Flow<List<SalaComProgramas>> = salaVipDao.getAllWithDetails()

    fun getByIdWithDetails(id: String): Flow<SalaComProgramas?> = salaVipDao.getByIdWithDetails(id)

    suspend fun getByIdWithDetailsOnce(id: String): SalaComProgramas? =
        salaVipDao.getByIdWithDetailsOnce(id)

    // AJUSTE (Estatísticas para nerds): usado só para exibir o tamanho do
    // catálogo embarcado de Salas VIP — nunca dados pessoais do usuário.
    suspend fun countStandard(): Int = salaVipDao.countStandard()

    suspend fun setFavorita(id: String, fav: Boolean) = salaVipDao.setFavorita(id, fav)

    suspend fun setAvaliacao(id: String, avaliacao: Float) = salaVipDao.setAvaliacao(id, avaliacao)

    suspend fun insertSala(sala: SalaVipEntity) = salaVipDao.insertSala(sala)

    suspend fun updateSala(sala: SalaVipEntity) = salaVipDao.updateSala(sala)

    // Only the fields a user may personalize on a standard lounge — never
    // touches nome/codigoIATA/cidade/terminal/programas/amenidades/etc.
    suspend fun updatePersonalizacoes(
        id: String,
        regrasAcesso: String,
        isFavorita: Boolean,
        localizacao: String,
        avaliacao: Float,
        observacoes: String,
        politicaAcompanhantes: String,
        proximoPortao: String
    ) = salaVipDao.updatePersonalizacoes(id, regrasAcesso, isFavorita, localizacao, avaliacao, observacoes, politicaAcompanhantes, proximoPortao)

    // Standard (isCustom = false) lounges belong to the base padrão and can
    // never be deleted by the user — this is the ultimate backstop regardless
    // of which screen/ViewModel calls it; a no-op here is intentional, not an
    // error, since callers already guard against reaching this for a standard
    // lounge.
    suspend fun deleteSala(sala: SalaVipEntity) {
        if (!sala.isCustom) return
        salaVipDao.deleteSala(sala)
    }

    suspend fun replaceProgramas(salaId: String, programaIds: List<String>) {
        salaVipDao.deleteCrossRefsBySala(salaId)
        if (programaIds.isNotEmpty()) {
            salaVipDao.insertCrossRefs(programaIds.map { SalaVipProgramaCrossRef(salaId, it) })
        }
    }

    suspend fun replaceAmenities(salaId: String, tipos: List<String>) {
        salaVipDao.deleteAmenitiesBySala(salaId)
        if (tipos.isNotEmpty()) {
            salaVipDao.insertAmenities(tipos.map { AmenityEntity(salaVipId = salaId, tipo = it) })
        }
    }

    suspend fun deleteCrossRefsBySala(salaId: String) = salaVipDao.deleteCrossRefsBySala(salaId)

    suspend fun deleteCrossRefsByPrograma(programaId: String) =
        salaVipDao.deleteCrossRefsByPrograma(programaId)
}
