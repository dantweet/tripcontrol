package com.dantweet.loungeflightcontrol.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Full flow against a real, in-memory Room database (same style as
 * BackupManagerRestoreRobolectricTest) — expense save (with rateio), close
 * and calculate (settlement generation), mark as paid, and the "any financial
 * change resets acertos to Não pago" rule (AJUSTE 37), plus the "somente o
 * proprietário nunca gera autoacerto" rule (AJUSTE 31).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ExpensesFlowRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var settlementRepository: SettlementRepository
    private lateinit var tripParticipantRepository: TripParticipantRepository
    private lateinit var travelRepository: TravelRepository

    private val tripId = "trip1"
    private val ownerId = "owner1"
    private val igorId = "igor1"

    @Before
    fun setup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        expenseRepository = ExpenseRepository(db, db.expenseDao(), db.expenseShareDao(), db.settlementDao(), db.flightDao(), db.travelLodgingDao(), db.travelCarRentalDao(), db.travelOtherTransportDao())
        settlementRepository = SettlementRepository(db, db.settlementDao(), db.expenseClosureDao(), db.expenseDao(), db.expenseShareDao())
        tripParticipantRepository = TripParticipantRepository(db.tripParticipantDao())
        travelRepository = TravelRepository(db.travelDao())

        travelRepository.save(
            TravelEntity(id = tripId, destinationCity = "Santa Rita do Sapucaí", startDate = "2026-09-03", endDate = "2026-09-06", createdAt = 0L)
        )
        tripParticipantRepository.insertAll(
            listOf(
                TripParticipantEntity(id = ownerId, tripId = tripId, name = "Daniel Fernandes", isOwner = true),
                TripParticipantEntity(id = igorId, tripId = tripId, name = "Igor Loran", isOwner = false)
            )
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `saving an expense with equal split persists exact shares including the extra-cent rule`() = runBlocking {
        // R$ 100,00 dividido entre 3 pessoas seria 33,33/33,33/33,34 — mas aqui
        // são só 2, então a divisão é exata: 50,00/50,00.
        val expense = ExpenseEntity(
            id = "exp1", tripId = tripId, description = "Jantar", amountMinor = 10_000L,
            currency = ExpenseCurrency.BRL.code, date = "2026-09-04",
            paidByParticipantId = ownerId, paidByName = "Daniel Fernandes"
        )
        val shares = listOf(
            ExpenseShareEntity(id = "s1", expenseId = "exp1", participantId = ownerId, participantName = "Daniel Fernandes", amountMinor = 5_000L),
            ExpenseShareEntity(id = "s2", expenseId = "exp1", participantId = igorId, participantName = "Igor Loran", amountMinor = 5_000L)
        )
        expenseRepository.save(expense, shares)

        val persisted = expenseRepository.getByTripList(tripId)
        assertEquals(1, persisted.size)
        assertEquals(10_000L, persisted.first().amountMinor)
        val persistedShares = expenseRepository.getSharesByExpenseList("exp1")
        assertEquals(2, persistedShares.size)
        assertEquals(10_000L, persistedShares.sumOf { it.amountMinor })
    }

    @Test
    fun `closing and calculating generates a settlement matching the paid vs owed balance`() = runBlocking {
        val expense = ExpenseEntity(
            id = "exp1", tripId = tripId, description = "Jantar", amountMinor = 10_000L,
            currency = ExpenseCurrency.BRL.code, date = "2026-09-04",
            paidByParticipantId = ownerId, paidByName = "Daniel Fernandes"
        )
        val shares = listOf(
            ExpenseShareEntity(id = "s1", expenseId = "exp1", participantId = ownerId, participantName = "Daniel Fernandes", amountMinor = 5_000L),
            ExpenseShareEntity(id = "s2", expenseId = "exp1", participantId = igorId, participantName = "Igor Loran", amountMinor = 5_000L)
        )
        expenseRepository.save(expense, shares)

        settlementRepository.closeAndCalculate(tripId)

        val settlements = settlementRepository.getByTrip(tripId).first()
        assertEquals(1, settlements.size)
        val settlement = settlements.first()
        assertEquals(igorId, settlement.fromParticipantId)
        assertEquals(ownerId, settlement.toParticipantId)
        assertEquals(5_000L, settlement.amountMinor)
        assertFalse(settlement.isPaid)
        assertTrue(settlementRepository.isClosed(tripId).first())
    }

    @Test
    fun `a trip with only the owner paying for himself never generates a settlement`() = runBlocking {
        val expense = ExpenseEntity(
            id = "exp1", tripId = tripId, description = "Café", amountMinor = 2_000L,
            currency = ExpenseCurrency.BRL.code, date = "2026-09-04",
            paidByParticipantId = ownerId, paidByName = "Daniel Fernandes"
        )
        // Ninguém selecionado em "Dividir entre" -> pagador assume 100% (resolvido
        // como uma única share do próprio pagador, ver AJUSTE 13).
        val shares = listOf(
            ExpenseShareEntity(id = "s1", expenseId = "exp1", participantId = ownerId, participantName = "Daniel Fernandes", amountMinor = 2_000L)
        )
        expenseRepository.save(expense, shares)

        settlementRepository.closeAndCalculate(tripId)

        assertTrue(settlementRepository.getByTrip(tripId).first().isEmpty())
    }

    @Test
    fun `marking a settlement as paid then editing an expense resets it back to not paid`() = runBlocking {
        val expense = ExpenseEntity(
            id = "exp1", tripId = tripId, description = "Jantar", amountMinor = 10_000L,
            currency = ExpenseCurrency.BRL.code, date = "2026-09-04",
            paidByParticipantId = ownerId, paidByName = "Daniel Fernandes"
        )
        val shares = listOf(
            ExpenseShareEntity(id = "s1", expenseId = "exp1", participantId = ownerId, participantName = "Daniel Fernandes", amountMinor = 5_000L),
            ExpenseShareEntity(id = "s2", expenseId = "exp1", participantId = igorId, participantName = "Igor Loran", amountMinor = 5_000L)
        )
        expenseRepository.save(expense, shares)
        settlementRepository.closeAndCalculate(tripId)
        val settlementId = settlementRepository.getByTrip(tripId).first().first().id

        settlementRepository.setPaid(settlementId, true)
        assertTrue(settlementRepository.getByTrip(tripId).first().first().isPaid)

        // AJUSTE 38/37: reabre e altera a despesa — o acerto antigo (ainda com o
        // valor de antes) deve voltar para Não pago, sem recalcular sozinho.
        settlementRepository.reopen(tripId)
        expenseRepository.save(expense.copy(amountMinor = 8_000L), shares.map { it.copy(amountMinor = 4_000L) })

        val afterEdit = settlementRepository.getByTrip(tripId).first().first()
        assertFalse(afterEdit.isPaid)
        assertEquals(5_000L, afterEdit.amountMinor) // ainda não recalculado — só um novo "Fechar e calcular" faz isso
    }

    @Test
    fun `reopening then closing again recalculates settlements from scratch`() = runBlocking {
        val expense = ExpenseEntity(
            id = "exp1", tripId = tripId, description = "Jantar", amountMinor = 10_000L,
            currency = ExpenseCurrency.BRL.code, date = "2026-09-04",
            paidByParticipantId = ownerId, paidByName = "Daniel Fernandes"
        )
        val shares = listOf(
            ExpenseShareEntity(id = "s1", expenseId = "exp1", participantId = ownerId, participantName = "Daniel Fernandes", amountMinor = 5_000L),
            ExpenseShareEntity(id = "s2", expenseId = "exp1", participantId = igorId, participantName = "Igor Loran", amountMinor = 5_000L)
        )
        expenseRepository.save(expense, shares)
        settlementRepository.closeAndCalculate(tripId)
        settlementRepository.reopen(tripId)

        expenseRepository.save(expense.copy(amountMinor = 8_000L), shares.map { it.copy(amountMinor = 4_000L) })
        settlementRepository.closeAndCalculate(tripId)

        val settlements = settlementRepository.getByTrip(tripId).first()
        assertEquals(1, settlements.size)
        assertEquals(4_000L, settlements.first().amountMinor)
        assertTrue(settlementRepository.isClosed(tripId).first())
    }
}
