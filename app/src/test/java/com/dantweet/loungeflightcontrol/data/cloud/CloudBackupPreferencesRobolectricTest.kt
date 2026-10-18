package com.dantweet.loungeflightcontrol.data.cloud

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE 2 (backup automático semanal): validates the new
 * [CloudBackupPreferences] keys added to support the toggle and the 7-day
 * cycle, and that the pre-existing [CloudBackupPreferences.pendingBackup] /
 * [CloudBackupPreferences.lastBackupAt] bookkeeping used by manual backups is
 * untouched by them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CloudBackupPreferencesRobolectricTest {

    private fun prefs(): CloudBackupPreferences =
        CloudBackupPreferences(ApplicationProvider.getApplicationContext())

    // DataStore in this Robolectric setup persists across test methods (same
    // app data dir) — clear it before each test so defaults are observed fresh,
    // same pattern used by other preference-backed tests in this codebase.
    @Before
    fun clearPreferences() = runBlocking {
        prefs().clearAll()
    }

    @Test
    fun `auto backup is enabled by default so existing users keep getting automatic backups`() = runBlocking {
        assertTrue(prefs().autoBackupEnabled.first())
    }

    @Test
    fun `activation date is empty until explicitly set`() = runBlocking {
        assertEquals("", prefs().autoBackupActivatedDate.first())
    }

    @Test
    fun `toggling auto backup off then on persists each value`() = runBlocking {
        val p = prefs()
        p.setAutoBackupEnabled(false)
        assertEquals(false, p.autoBackupEnabled.first())
        p.setAutoBackupEnabled(true)
        assertEquals(true, p.autoBackupEnabled.first())
    }

    @Test
    fun `setting activation date and last successful automatic backup date persists independently`() = runBlocking {
        val p = prefs()
        p.setAutoBackupActivatedDate("2024-08-10")
        p.setLastAutoBackupDate("2024-08-17")
        assertEquals("2024-08-10", p.autoBackupActivatedDate.first())
        assertEquals("2024-08-17", p.lastAutoBackupDate.first())
    }

    @Test
    fun `a manual backup path (pendingBackup and lastBackupAt) is independent of the auto backup keys`() = runBlocking {
        val p = prefs()
        p.setAutoBackupActivatedDate("2024-08-10")
        p.setPendingBackup(true)
        p.setLastBackupAt(123456L)
        // Manual bookkeeping changed, auto-backup cycle anchors did not.
        assertEquals("2024-08-10", p.autoBackupActivatedDate.first())
        assertEquals("", p.lastAutoBackupDate.first())
        assertEquals(true, p.pendingBackup.first())
        assertEquals(123456L, p.lastBackupAt.first())
    }
}
