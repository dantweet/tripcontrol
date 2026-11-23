package com.dantweet.loungeflightcontrol.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecurringParticipantGroupTest {

    private val trip = setOf("d", "a", "c", "i", "j", "z")
    private val g = setOf("d", "a", "c", "i", "j")

    @Test
    fun `three identical newest groups are recurring`() =
        assertEquals(g, RecurringParticipantGroup.find(listOf(g, g, g), trip))

    @Test
    fun `order inside the group does not matter`() =
        assertEquals(g, RecurringParticipantGroup.find(listOf(g, linkedSetOf("j", "i", "c", "a", "d"), g), trip))

    @Test
    fun `fewer than three expenses never suggest`() {
        assertNull(RecurringParticipantGroup.find(emptyList(), trip))
        assertNull(RecurringParticipantGroup.find(listOf(g, g), trip))
    }

    @Test
    fun `only the newest three count and any difference among them breaks the pattern`() {
        val other = setOf("d", "c")
        assertNull(RecurringParticipantGroup.find(listOf(other, g, g, g), trip))
        assertNull(RecurringParticipantGroup.find(listOf(g, other, g), trip))
        assertNull(RecurringParticipantGroup.find(listOf(g, g, g - "j"), trip))
        assertEquals(g, RecurringParticipantGroup.find(listOf(g, g, g, other, other), trip))
    }

    @Test
    fun `single-person and empty groups are not patterns`() {
        val one = setOf("c")
        assertNull(RecurringParticipantGroup.find(listOf(one, one, one), trip))
        assertNull(RecurringParticipantGroup.find(listOf(emptySet(), emptySet(), emptySet()), trip))
    }

    @Test
    fun `a group with someone no longer in the trip is not suggested`() =
        assertNull(RecurringParticipantGroup.find(listOf(g, g, g), trip - "j"))
}
