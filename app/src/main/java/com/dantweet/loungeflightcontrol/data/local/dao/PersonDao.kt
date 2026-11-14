package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {

    @Query("SELECT * FROM people")
    fun observeAll(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people")
    suspend fun getAllList(): List<PersonEntity>

    @Query("SELECT * FROM people WHERE isOwner = 1 LIMIT 1")
    suspend fun getOwner(): PersonEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(person: PersonEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(people: List<PersonEntity>)

    // O proprietário só muda de nome por Configurações (updateOwnerName).
    @Query("UPDATE people SET name = :name WHERE id = :id AND isOwner = 0")
    suspend fun rename(id: String, name: String)

    @Query("UPDATE people SET name = :name WHERE isOwner = 1")
    suspend fun updateOwnerName(name: String)

    // Proprietário nunca inativável, também protegido na camada de dados.
    @Query("UPDATE people SET isActive = :active WHERE id = :id AND isOwner = 0")
    suspend fun setActive(id: String, active: Boolean)

    // Exclusão definitiva só para quem nunca participou de nenhuma viagem e nunca o proprietário.
    // Retorna quantas linhas foram removidas (0 = bloqueada pela guarda).
    @Query(
        "DELETE FROM people WHERE id = :id AND isOwner = 0 " +
            "AND NOT EXISTS (SELECT 1 FROM trip_participants WHERE personId = :id)"
    )
    suspend fun deleteIfUnused(id: String): Int

    // Restauração só de "Pessoas" (sem Viagens): quem ainda está vinculado a alguma viagem local
    // nunca é removido — o vínculo (`personId`) não tem FK e não pode ficar apontando para o vazio.
    @Query(
        "DELETE FROM people WHERE isOwner = 0 " +
            "AND NOT EXISTS (SELECT 1 FROM trip_participants WHERE personId = people.id)"
    )
    suspend fun deleteUnreferencedNonOwner()

    @Query("DELETE FROM people")
    suspend fun clear()
}
