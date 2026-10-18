package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.AmenityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.local.relation.SalaComProgramas
import kotlinx.coroutines.flow.Flow

@Dao
interface SalaVipDao {

    @Transaction
    @Query("SELECT * FROM salas_vip ORDER BY isFavorita DESC, nome ASC")
    fun getAllWithDetails(): Flow<List<SalaComProgramas>>

    @Transaction
    @Query("SELECT * FROM salas_vip ORDER BY isFavorita DESC, nome ASC")
    suspend fun getAllWithDetailsList(): List<SalaComProgramas>

    @Transaction
    @Query("SELECT * FROM salas_vip WHERE id = :id")
    fun getByIdWithDetails(id: String): Flow<SalaComProgramas?>

    @Transaction
    @Query("SELECT * FROM salas_vip WHERE id = :id")
    suspend fun getByIdWithDetailsOnce(id: String): SalaComProgramas?

    @Query("SELECT * FROM salas_vip")
    suspend fun getAllList(): List<SalaVipEntity>

    // AJUSTE (Estatísticas para nerds): conta só o catálogo embarcado
    // (isCustom = 0) — nunca inclui salas que o próprio usuário cadastrou.
    @Query("SELECT COUNT(*) FROM salas_vip WHERE isCustom = 0")
    suspend fun countStandard(): Int

    @Query("SELECT * FROM salas_vip WHERE id = :id LIMIT 1")
    suspend fun getSalaById(id: String): SalaVipEntity?

    @Query("UPDATE salas_vip SET isFavorita = :fav WHERE id = :id")
    suspend fun setFavorita(id: String, fav: Boolean)

    // AJUSTE 2: direct star-tap rating from LoungeDetailScreen's footer — same
    // narrow single-column UPDATE shape as setFavorita, works for both a
    // standard and a custom lounge without needing the other 3 personalizable
    // fields (unlike updatePersonalizacoes, which is specifically SalaEditScreen's
    // full-form save for standard lounges).
    @Query("UPDATE salas_vip SET avaliacao = :avaliacao WHERE id = :id")
    suspend fun setAvaliacao(id: String, avaliacao: Float)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSala(sala: SalaVipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalas(salas: List<SalaVipEntity>)

    // IGNORE variants: used by seed import to avoid overwriting user edits on existing lounges.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSalaIfMissing(sala: SalaVipEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSalasIfMissing(salas: List<SalaVipEntity>)

    @Update
    suspend fun updateSala(sala: SalaVipEntity)

    // Surgical UPDATE of only the fields a user may ever personalize on a
    // standard (isCustom = false) lounge. Touches only these columns — never
    // nome/codigoIATA/cidade/terminal/programas/amenidades/etc. — so it can be
    // used by both the edit screen and backup restore without any risk of a
    // structural field (or, via REPLACE+CASCADE, sala_programa/amenities)
    // being overwritten or destroyed.
    //
    // AJUSTE (auditoria de backup — Problema 1): observacoes/politicaAcompanhantes/
    // proximoPortao adicionados aos 4 campos originais — eram colunas legadas sem
    // representação em LoungeOverride, então nunca sobreviviam a um backup/restore
    // de uma sala padrão (ver DatabaseSeeder.kt, que já os tratava como
    // personalização, nunca como estrutural). Nenhuma tela atual expõe edição
    // desses 3 campos — o valor é sempre repassado (nunca alterado pela UI), só
    // agora também sobrevive à restauração de backup.
    @Query(
        "UPDATE salas_vip SET regrasAcesso = :regrasAcesso, isFavorita = :isFavorita, " +
            "localizacao = :localizacao, avaliacao = :avaliacao, observacoes = :observacoes, " +
            "politicaAcompanhantes = :politicaAcompanhantes, proximoPortao = :proximoPortao WHERE id = :id"
    )
    suspend fun updatePersonalizacoes(
        id: String,
        regrasAcesso: String,
        isFavorita: Boolean,
        localizacao: String,
        avaliacao: Float,
        observacoes: String,
        politicaAcompanhantes: String,
        proximoPortao: String
    )

    @Delete
    suspend fun deleteSala(sala: SalaVipEntity)

    @Delete
    suspend fun deleteSalas(salas: List<SalaVipEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRef(ref: SalaVipProgramaCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRefs(refs: List<SalaVipProgramaCrossRef>)

    // IGNORE variant: used by seed import to avoid duplicating existing crossRefs.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefsIfMissing(refs: List<SalaVipProgramaCrossRef>)

    @Query("SELECT * FROM sala_programa")
    suspend fun getAllCrossRefs(): List<SalaVipProgramaCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAmenity(amenity: AmenityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAmenities(amenities: List<AmenityEntity>)

    // IGNORE variant: used by seed to avoid overwriting user-added amenities on existing lounges.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAmenitiesIfMissing(amenities: List<AmenityEntity>)

    @Query("SELECT * FROM amenities")
    suspend fun getAllAmenities(): List<AmenityEntity>

    @Query("DELETE FROM sala_programa WHERE salaVipId = :salaId")
    suspend fun deleteCrossRefsBySala(salaId: String)

    @Query("DELETE FROM sala_programa WHERE programaId = :programaId")
    suspend fun deleteCrossRefsByPrograma(programaId: String)

    @Query("DELETE FROM amenities WHERE salaVipId = :salaId")
    suspend fun deleteAmenitiesBySala(salaId: String)

    @Query("DELETE FROM salas_vip")
    suspend fun clearSalas()

    @Query("DELETE FROM sala_programa")
    suspend fun clearCrossRefs()

    @Query("DELETE FROM amenities")
    suspend fun clearAmenities()
}
