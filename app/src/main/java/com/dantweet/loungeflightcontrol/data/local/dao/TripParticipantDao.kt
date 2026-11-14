package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TripParticipantDao {

    @Query("SELECT * FROM trip_participants WHERE tripId = :tripId ORDER BY isOwner DESC, createdAt ASC")
    fun getByTrip(tripId: String): Flow<List<TripParticipantEntity>>

    @Query("SELECT * FROM trip_participants WHERE tripId = :tripId ORDER BY isOwner DESC, createdAt ASC")
    suspend fun getByTripList(tripId: String): List<TripParticipantEntity>

    @Query("SELECT * FROM trip_participants")
    suspend fun getAllList(): List<TripParticipantEntity>

    @Query("SELECT * FROM trip_participants")
    fun observeAll(): Flow<List<TripParticipantEntity>>

    @Query("SELECT COUNT(*) FROM trip_participants WHERE tripId = :tripId")
    fun getCountForTrip(tripId: String): Flow<Int>

    @Query("SELECT * FROM trip_participants WHERE tripId = :tripId AND isOwner = 1 LIMIT 1")
    suspend fun getOwner(tripId: String): TripParticipantEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<TripParticipantEntity>)

    // Regra absoluta (proprietário nunca removível) protegida também na camada de
    // dados: esta query nunca remove uma linha com isOwner = 1, não importa quem
    // a chame (tela, ViewModel, Repository, importação, restauração).
    @Query("DELETE FROM trip_participants WHERE id = :id AND isOwner = 0")
    suspend fun deleteById(id: String)

    // Mesma guarda de isOwner = 0 do deleteById acima — usada por replaceForTravel
    // para nunca apagar o proprietário mesmo que ele não esteja em [keepIds].
    @Query("DELETE FROM trip_participants WHERE tripId = :tripId AND isOwner = 0 AND id NOT IN (:keepIds)")
    suspend fun deleteRemoved(tripId: String, keepIds: List<String>)

    // Propagação de nomeUsuario: atualiza SOMENTE as linhas do proprietário, em
    // todas as viagens de uma vez — nunca os demais viajantes, mesmo que
    // coincidentemente tenham o mesmo nome.
    @Query("UPDATE trip_participants SET name = :name WHERE isOwner = 1")
    suspend fun renameAllOwners(name: String)

    // Nome exibido do vínculo acompanha a pessoa global (renomeação) — snapshots de
    // Despesas não são tocados.
    @Query("UPDATE trip_participants SET name = :name WHERE personId = :personId")
    suspend fun renameLinksOfPerson(personId: String, name: String)

    // OR IGNORE: nunca viola o índice único (tripId, personId) se algo já ocupar a vaga.
    @Query("UPDATE OR IGNORE trip_participants SET personId = :ownerPersonId WHERE isOwner = 1 AND personId IS NULL")
    suspend fun linkOwnerRows(ownerPersonId: String)

    @Query("DELETE FROM trip_participants")
    suspend fun clear()

    @Transaction
    suspend fun replaceForTravel(tripId: String, entities: List<TripParticipantEntity>) {
        insertAll(entities)
        deleteRemoved(tripId, entities.map { it.id })
    }
}
