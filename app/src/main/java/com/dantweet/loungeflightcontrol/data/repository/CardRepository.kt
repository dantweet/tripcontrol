package com.dantweet.loungeflightcontrol.data.repository

import com.dantweet.loungeflightcontrol.data.local.dao.CardDao
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CardRepository @Inject constructor(
    private val cardDao: CardDao
) {
    fun getActiveCards(): Flow<List<CardEntity>> = cardDao.getActiveCards()

    suspend fun getById(id: String): CardEntity? = cardDao.getById(id)

    suspend fun insert(card: CardEntity) = cardDao.insert(card)

    suspend fun update(card: CardEntity) = cardDao.update(card)

    /** Posição de um cartão novo: acima de todos, como a tela já mostrava (mais recente primeiro). */
    suspend fun nextTopSortOrder(): Int = cardDao.minSortOrder()?.minus(1) ?: 0

    /** Grava a ordem escolhida na tela de Cartões ([orderedIds] de cima para baixo). */
    suspend fun updateOrder(orderedIds: List<String>) = cardDao.updateSortOrders(orderedIds)

    /** Remove o cartão e seus benefícios; o histórico de utilizações é preservado. */
    suspend fun delete(card: CardEntity) = cardDao.deletePreservingHistory(card)
}
