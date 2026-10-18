package com.dantweet.loungeflightcontrol.data.cloud

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * AJUSTE 2 (backup automático semanal): validates the 7-day cycle math in
 * [AutoBackupScheduler.nextDueDate] against the worked example from the spec —
 * activation 10/08 -> first automatic backup 17/08 -> success -> next 24/08 -> next 31/08.
 */
class AutoBackupSchedulerCycleTest {

    @Test
    fun `first cycle is 7 days after activation when there was never a successful automatic backup`() {
        val due = AutoBackupScheduler.nextDueDate(activatedDate = "2024-08-10", lastSuccessDate = "")
        assertEquals(LocalDate.parse("2024-08-17"), due)
    }

    @Test
    fun `next cycle is 7 days after the last successful automatic backup, not the activation date`() {
        val due = AutoBackupScheduler.nextDueDate(activatedDate = "2024-08-10", lastSuccessDate = "2024-08-17")
        assertEquals(LocalDate.parse("2024-08-24"), due)
    }

    @Test
    fun `cycle keeps advancing 7 days after each successful automatic backup`() {
        val due = AutoBackupScheduler.nextDueDate(activatedDate = "2024-08-10", lastSuccessDate = "2024-08-24")
        assertEquals(LocalDate.parse("2024-08-31"), due)
    }

    @Test
    fun `a manual backup date never enters this calculation`() {
        // Manual backups never call setLastAutoBackupDate, so lastSuccessDate here
        // always reflects only automatic backups — a manual backup on 12/08 simply
        // never appears as an input to this function.
        val due = AutoBackupScheduler.nextDueDate(activatedDate = "2024-08-10", lastSuccessDate = "")
        assertEquals(LocalDate.parse("2024-08-17"), due)
    }
}
