package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SettlementEntity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * AJUSTE ("Gasto por você"): pure calculation logic, plain JUnit — same
 * precedent as SettlementCalculatorTest/SettlementExpenseDetailBuilderTest,
 * no Android dependency to justify Robolectric here.
 */
class UserExpenseSpendCalculatorTest {

    private fun expense(id: String, amountMinor: Long, paidBy: String, currency: String = "BRL") = ExpenseEntity(
        id = id, tripId = "trip1", description = id, amountMinor = amountMinor,
        currency = currency, date = "2026-09-13", paidByParticipantId = paidBy, paidByName = paidBy
    )

    private fun settlement(id: String, from: String, to: String, amountMinor: Long, isPaid: Boolean, currency: String = "BRL") =
        SettlementEntity(
            id = id, tripId = "trip1", currency = currency,
            fromParticipantId = from, fromName = from, toParticipantId = to, toName = to,
            amountMinor = amountMinor, isPaid = isPaid
        )

    @Test
    fun `user who paid for an expense and has no settlements yet shows the full amount they paid`() {
        val expenses = listOf(expense("e1", 30000, paidBy = "owner"))
        val result = userSpendMinor("owner", "BRL", expenses, emptyList())
        assertEquals(30000L, result)
    }

    @Test
    fun `an unpaid settlement never affects the value — only paid ones count`() {
        val expenses = listOf(expense("e1", 30000, paidBy = "owner"))
        // owner is owed 20000 by "b", but it hasn't been paid yet.
        val settlements = listOf(settlement("s1", from = "b", to = "owner", amountMinor = 20000, isPaid = false))

        val result = userSpendMinor("owner", "BRL", expenses, settlements)
        assertEquals(30000L, result)
    }

    @Test
    fun `once the group pays the owner back, their effective spend drops by the reimbursed amount`() {
        val expenses = listOf(expense("e1", 30000, paidBy = "owner"))
        // Same scenario as above, now marked paid — owner got reimbursed 20000.
        val settlements = listOf(settlement("s1", from = "b", to = "owner", amountMinor = 20000, isPaid = true))

        val result = userSpendMinor("owner", "BRL", expenses, settlements)
        assertEquals(10000L, result)
    }

    @Test
    fun `paying off a debt the owner owed increases their effective spend`() {
        // Owner paid nothing directly, but owes 5000 to "b" and has already paid it.
        val settlements = listOf(settlement("s1", from = "owner", to = "b", amountMinor = 5000, isPaid = true))

        val result = userSpendMinor("owner", "BRL", emptyList(), settlements)
        assertEquals(5000L, result)
    }

    @Test
    fun `fully settled trip converges exactly to the owner's fair share of the expenses`() {
        // Classic 3-way split: owner pays 30000 for a dinner shared equally
        // between owner, b and c (10000 each). Once both debts are paid back
        // to the owner, their effective spend must equal exactly their own
        // share (10000) — never the full amount they fronted.
        val expenses = listOf(expense("e1", 30000, paidBy = "owner"))
        val settlements = listOf(
            settlement("s1", from = "b", to = "owner", amountMinor = 10000, isPaid = true),
            settlement("s2", from = "c", to = "owner", amountMinor = 10000, isPaid = true)
        )

        val result = userSpendMinor("owner", "BRL", expenses, settlements)
        assertEquals(10000L, result)
    }

    @Test
    fun `expenses and settlements in a different currency never leak into the total`() {
        val expenses = listOf(
            expense("e1", 10000, paidBy = "owner", currency = "BRL"),
            expense("e2", 5000, paidBy = "owner", currency = "USD")
        )
        val settlements = listOf(settlement("s1", from = "b", to = "owner", amountMinor = 2000, isPaid = true, currency = "USD"))

        assertEquals(10000L, userSpendMinor("owner", "BRL", expenses, settlements))
        assertEquals(3000L, userSpendMinor("owner", "USD", expenses, settlements))
    }

    @Test
    fun `a participant who is not the owner never affects the owner's value`() {
        val expenses = listOf(expense("e1", 30000, paidBy = "b"))
        val settlements = listOf(settlement("s1", from = "c", to = "b", amountMinor = 10000, isPaid = true))

        val result = userSpendMinor("owner", "BRL", expenses, settlements)
        assertEquals(0L, result)
    }
}
