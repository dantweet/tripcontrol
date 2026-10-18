package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.SettlementEntity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * AJUSTE 4 (indicadores de status no resumo financeiro): [paymentStatusFor] é
 * puramente visual (✓/!/?) e nunca deve influenciar os valores de "Devem a
 * você"/"Você deve" — testado isoladamente aqui, sem nenhuma dependência do
 * cálculo desses valores (ver ExpenseSummaryAmountsTest/expenseSummaryAmounts).
 */
class PaymentStatusTest {

    private fun settlement(isPaid: Boolean) = SettlementEntity(
        id = "s", tripId = "t", currency = "BRL",
        fromParticipantId = "a", fromName = "A", toParticipantId = "b", toName = "B",
        amountMinor = 1000L, isPaid = isPaid
    )

    @Test
    fun `no settlements yet (despesas abertas) is PENDING`() {
        assertEquals(PaymentStatus.PENDING, paymentStatusFor(emptyList()))
    }

    @Test
    fun `all settlements paid is PAID`() {
        assertEquals(PaymentStatus.PAID, paymentStatusFor(listOf(settlement(true), settlement(true))))
    }

    @Test
    fun `no settlements paid is PENDING`() {
        assertEquals(PaymentStatus.PENDING, paymentStatusFor(listOf(settlement(false), settlement(false))))
    }

    @Test
    fun `some but not all settlements paid is PARTIAL`() {
        assertEquals(PaymentStatus.PARTIAL, paymentStatusFor(listOf(settlement(true), settlement(false))))
    }

    @Test
    fun `a single paid settlement is PAID`() {
        assertEquals(PaymentStatus.PAID, paymentStatusFor(listOf(settlement(true))))
    }
}
