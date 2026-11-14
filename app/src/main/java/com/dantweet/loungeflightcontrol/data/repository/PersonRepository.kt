package com.dantweet.loungeflightcontrol.data.repository

import androidx.room.withTransaction
import com.dantweet.loungeflightcontrol.data.local.dao.PersonDao
import com.dantweet.loungeflightcontrol.data.local.dao.TripParticipantDao
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.domain.util.formatPersonName
import com.dantweet.loungeflightcontrol.domain.util.personNameKey
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed interface PersonSaveResult {
    data class Success(val person: PersonEntity) : PersonSaveResult
    data object BlankName : PersonSaveResult
    data object DuplicateName : PersonSaveResult
    /** O nome coincide com o do proprietário — ele é gerenciado só em Configurações. */
    data object OwnerName : PersonSaveResult
}

/**
 * Cadastro Global de Pessoas. Toda regra de nome (capitalização, duplicidade) e
 * as guardas do proprietário passam por aqui; as mesmas guardas existem também
 * nas próprias queries de [PersonDao].
 */
@Singleton
class PersonRepository @Inject constructor(
    private val db: AppDatabase,
    private val personDao: PersonDao,
    private val tripParticipantDao: TripParticipantDao
) {

    fun observeAll(): Flow<List<PersonEntity>> = personDao.observeAll()

    suspend fun getAllList(): List<PersonEntity> = personDao.getAllList()

    suspend fun getOwner(): PersonEntity? = personDao.getOwner()

    /**
     * Garante que a pessoa-proprietário existe e que seu nome (e o nome dos seus
     * vínculos em todas as viagens) acompanha o nome de Configurações. Idempotente,
     * nunca cria uma segunda pessoa nem altera o id do proprietário.
     */
    suspend fun syncOwnerName(ownerName: String): PersonEntity = db.withTransaction {
        val formatted = formatPersonName(ownerName)
        val existing = personDao.getOwner()
        if (existing == null) {
            val created = PersonEntity(PersonEntity.OWNER_ID, formatted, isActive = true, isOwner = true)
            personDao.insertIfAbsent(created)
            tripParticipantDao.linkOwnerRows(created.id)
            tripParticipantDao.renameAllOwners(formatted)
            created
        } else {
            if (existing.name != formatted) {
                personDao.updateOwnerName(formatted)
            }
            tripParticipantDao.linkOwnerRows(existing.id)
            tripParticipantDao.renameAllOwners(formatted)
            existing.copy(name = formatted)
        }
    }

    /**
     * Idempotente: leva nomes JÁ gravados à regra de capitalização atual (ex.: "Christian
     * (gedes)" -> "Christian (Gedes)"). Só o nome da pessoa e o nome exibido dos vínculos mudam;
     * snapshots de Despesas nunca são tocados. O proprietário é tratado por [syncOwnerName].
     */
    suspend fun normalizeStoredNames() = db.withTransaction {
        personDao.getAllList().filter { !it.isOwner }.forEach { person ->
            val formatted = formatPersonName(person.name)
            if (formatted.isNotEmpty() && formatted != person.name) {
                personDao.rename(person.id, formatted)
                tripParticipantDao.renameLinksOfPerson(person.id, formatted)
            }
        }
    }

    suspend fun create(rawName: String): PersonSaveResult = db.withTransaction {
        val validation = validate(rawName, editingId = null)
        if (validation !is Validated.Ok) return@withTransaction validation.toResult()
        val person = PersonEntity(id = UUID.randomUUID().toString(), name = validation.name)
        personDao.insertIfAbsent(person)
        PersonSaveResult.Success(person)
    }

    suspend fun rename(id: String, rawName: String): PersonSaveResult = db.withTransaction {
        val current = personDao.getAllList().firstOrNull { it.id == id }
            ?: return@withTransaction PersonSaveResult.BlankName
        if (current.isOwner) return@withTransaction PersonSaveResult.OwnerName
        val validation = validate(rawName, editingId = id)
        if (validation !is Validated.Ok) return@withTransaction validation.toResult()
        personDao.rename(id, validation.name)
        // O nome exibido nas viagens acompanha; snapshots de Despesas permanecem como estavam.
        tripParticipantDao.renameLinksOfPerson(id, validation.name)
        PersonSaveResult.Success(current.copy(name = validation.name))
    }

    suspend fun setActive(id: String, active: Boolean) = personDao.setActive(id, active)

    /** true = excluída; false = bloqueada (proprietário ou pessoa com histórico de viagens). */
    suspend fun deleteIfUnused(id: String): Boolean = personDao.deleteIfUnused(id) > 0

    private sealed interface Validated {
        data class Ok(val name: String) : Validated
        data object Blank : Validated
        data object Duplicate : Validated
        data object Owner : Validated

        fun toResult(): PersonSaveResult = when (this) {
            is Ok -> error("not a failure")
            Blank -> PersonSaveResult.BlankName
            Duplicate -> PersonSaveResult.DuplicateName
            Owner -> PersonSaveResult.OwnerName
        }
    }

    private suspend fun validate(rawName: String, editingId: String?): Validated {
        val formatted = formatPersonName(rawName)
        if (formatted.isEmpty()) return Validated.Blank
        val key = personNameKey(formatted)
        val everyone = personDao.getAllList()
        val ownerKey = everyone.firstOrNull { it.isOwner }?.name?.let(::personNameKey).orEmpty()
        if (ownerKey.isNotEmpty() && key == ownerKey) return Validated.Owner
        if (everyone.any { !it.isOwner && it.id != editingId && personNameKey(it.name) == key }) return Validated.Duplicate
        return Validated.Ok(formatted)
    }
}
