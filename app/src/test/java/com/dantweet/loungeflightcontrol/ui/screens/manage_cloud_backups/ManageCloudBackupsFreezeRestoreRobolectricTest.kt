package com.dantweet.loungeflightcontrol.ui.screens.manage_cloud_backups

import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE (Lock de backup, antes chamado "Freeze" / unificar restauração):
 * companion to [ManageCloudBackupsSizeRobolectricTest] — same scope boundary
 * (real Google Drive network calls, OAuth and CloudBackupManager/
 * DriveBackupService's pruneOldBackups retention sweep are not exercised
 * here, same limitation already documented on that test). What IS covered
 * without any network mocking:
 * - [CloudBackupEntry.locked] defaults to false (pre-ajuste/pre-existing
 *   entries never come back "accidentally locked") and round-trips true when
 *   explicitly set — this is exactly the field ManageCloudBackupsScreen reads
 *   to decide the icon tint and to keep a backup out of automatic retention.
 * - The new/renamed string resources the "Restaurar | Lock | Excluir" row
 *   actually resolves at runtime, in every shipped language — same pattern as
 *   every other *Ex-RobolectricTest in this module (SalaEditLabel,
 *   TripDaysEasterEggLabel, etc.), catching a missing/typo'd string key that a
 *   compile-time check alone would not.
 */
@RunWith(RobolectricTestRunner::class)
class ManageCloudBackupsFreezeRestoreRobolectricTest {

    @Test
    @Config(sdk = [34], application = android.app.Application::class)
    fun `a fresh CloudBackupEntry defaults to not locked`() {
        val entry = CloudBackupEntry(fileId = "f1", timestampMillis = 0L)
        assertFalse(entry.locked)
    }

    @Test
    @Config(sdk = [34], application = android.app.Application::class)
    fun `locked is preserved when explicitly set`() {
        val entry = CloudBackupEntry(fileId = "f2", timestampMillis = 0L, locked = true)
        assertTrue(entry.locked)
    }

    @Test
    @Config(sdk = [34], application = android.app.Application::class, qualifiers = "pt-rBR")
    fun `lock and restore labels resolve in Portuguese`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals("Travar backup", context.getString(R.string.cloud_lock_backup))
        assertEquals("Destravar backup", context.getString(R.string.cloud_unlock_backup))
        assertEquals("Backup na Nuvem", context.getString(R.string.cloud_backup_now))
    }

    @Test
    @Config(sdk = [34], application = android.app.Application::class, qualifiers = "en-rUS")
    fun `lock labels resolve in English`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals("Lock backup", context.getString(R.string.cloud_lock_backup))
        assertEquals("Unlock backup", context.getString(R.string.cloud_unlock_backup))
    }

    @Test
    @Config(sdk = [34], application = android.app.Application::class, qualifiers = "es")
    fun `lock labels resolve in Spanish`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals("Bloquear backup", context.getString(R.string.cloud_lock_backup))
        assertEquals("Desbloquear backup", context.getString(R.string.cloud_unlock_backup))
    }
}
