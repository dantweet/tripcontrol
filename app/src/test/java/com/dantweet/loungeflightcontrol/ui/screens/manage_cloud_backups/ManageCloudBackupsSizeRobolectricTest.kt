package com.dantweet.loungeflightcontrol.ui.screens.manage_cloud_backups

import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupEntry
import com.dantweet.loungeflightcontrol.domain.util.formatFileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.runner.RunWith

/**
 * AJUSTE 2 (tamanho do backup em nuvem): verifies the same size-or-unavailable
 * resolution ManageCloudBackupsScreen performs per row (`backup.sizeBytes
 * ?.let { formatFileSize(it) } ?: stringResource(R.string.cloud_backup_size_unavailable)`),
 * and that the fallback string resource actually resolves via the real
 * Android resource system in every shipped language — same pattern as
 * SalaEditLabelRobolectricTest. Network-level Drive integration (real API
 * calls, auth) is out of scope here — see final report limitations.
 */
@RunWith(RobolectricTestRunner::class)
class ManageCloudBackupsSizeRobolectricTest {

    private fun sizeLabel(entry: CloudBackupEntry, context: android.content.Context): String =
        entry.sizeBytes?.let { formatFileSize(it) } ?: context.getString(R.string.cloud_backup_size_unavailable)

    @Test
    @Config(sdk = [34], application = android.app.Application::class, qualifiers = "pt-rBR")
    fun `a backup with a known size shows the formatted size`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val entry = CloudBackupEntry(fileId = "f1", timestampMillis = 0L, sizeBytes = 850 * 1024L)
        assertEquals("850 KB", sizeLabel(entry, context))
    }

    @Test
    @Config(sdk = [34], application = android.app.Application::class, qualifiers = "pt-rBR")
    fun `a backup without a known size falls back to the unavailable label, in pt-BR`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val entry = CloudBackupEntry(fileId = "f2", timestampMillis = 0L, sizeBytes = null)
        assertEquals("Tamanho indisponível", sizeLabel(entry, context))
    }

    @Test
    @Config(sdk = [34], application = android.app.Application::class, qualifiers = "en-rUS")
    fun `the unavailable label resolves in English`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals("Size unavailable", context.getString(R.string.cloud_backup_size_unavailable))
    }

    @Test
    @Config(sdk = [34], application = android.app.Application::class, qualifiers = "es")
    fun `the unavailable label resolves in Spanish`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals("Tamaño no disponible", context.getString(R.string.cloud_backup_size_unavailable))
    }

    @Test
    @Config(sdk = [34], application = android.app.Application::class)
    fun `an entry missing sizeBytes never throws and the CloudBackupEntry keeps listing fine`() {
        val entry = CloudBackupEntry(fileId = "f3", timestampMillis = 123456789L)
        assertNotNull(entry) // constructs fine with default sizeBytes = null, same as any pre-ajuste entry
        assertEquals(null, entry.sizeBytes)
        assertEquals("f3", entry.fileId)
        assertEquals(123456789L, entry.timestampMillis)
    }
}
