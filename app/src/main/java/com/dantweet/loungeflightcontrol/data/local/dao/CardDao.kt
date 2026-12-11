package com.dantweet.loungeflightcontrol.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {

    @Query("SELECT * FROM cards WHERE isActive = 1 ORDER BY createdAt ASC")
    fun getActiveCards(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards ORDER BY createdAt ASC")
    fun getAllCards(): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards ORDER BY createdAt ASC")
    suspend fun getAllList(): List<CardEntity>

    /** Menor posição em uso na tela de Cartões (null = nenhum cartão). */
    @Query("SELECT MIN(sortOrder) FROM cards")
    suspend fun minSortOrder(): Int?

    @Query("UPDATE cards SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: String, sortOrder: Int)

    /** Grava a ordem da tela de Cartões: [orderedIds] de cima para baixo, numerados a partir de 0. */
    @Transaction
    suspend fun updateSortOrders(orderedIds: List<String>) {
        orderedIds.forEachIndexed { index, id -> updateSortOrder(id, index) }
    }

    @Query("SELECT * FROM cards WHERE id = :id")
    suspend fun getById(id: String): CardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: CardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cards: List<CardEntity>)

    @Update
    suspend fun update(card: CardEntity)

    @Delete
    suspend fun delete(card: CardEntity)

    @Query(
        "UPDATE utilizacoes SET cardNome = :name, cardBanco = :bank, cardLast4 = :last4, " +
            "programaNome = COALESCE((SELECT name FROM programs WHERE programs.id = utilizacoes.programaId), programaNome) " +
            "WHERE cardId = :cardId"
    )
    suspend fun snapshotCardOnUsages(cardId: String, name: String, bank: String, last4: String)

    /**
     * Exclui o cartão preservando o histórico: grava no histórico a identificação do cartão e o nome
     * do benefício (programa) e só então apaga o cartão. Os benefícios saem por CASCADE e a
     * utilização perde apenas o vínculo com o benefício (FK SET_NULL) — tudo na mesma transação.
     */
    @Transaction
    suspend fun deletePreservingHistory(card: CardEntity) {
        snapshotCardOnUsages(card.id, card.name, card.bank, card.last4)
        delete(card)
    }

    @Query("DELETE FROM cards")
    suspend fun clear()
}
