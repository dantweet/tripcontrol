package com.dantweet.loungeflightcontrol.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/**
 * AJUSTE 2 (tamanho do backup em nuvem): pure formatting logic, plain JUnit —
 * same precedent as SaldoCalculatorTest/BrazilianStatesTest, no Android
 * dependency to justify Robolectric here.
 */
class FileSizeFormatterTest {

    private val originalDefault: Locale = Locale.getDefault()

    private fun withLocale(locale: Locale, block: () -> Unit) {
        Locale.setDefault(locale)
        try {
            block()
        } finally {
            Locale.setDefault(originalDefault)
        }
    }

    @Test
    fun `bytes under 1 KB are shown as plain bytes`() {
        assertEquals("0 B", formatFileSize(0))
        assertEquals("512 B", formatFileSize(512))
        assertEquals("1023 B", formatFileSize(1023))
    }

    @Test
    fun `KB tier has no decimals, matching the 850 KB example`() = withLocale(Locale.forLanguageTag("pt-BR")) {
        assertEquals("1 KB", formatFileSize(1024))
        assertEquals("850 KB", formatFileSize(850 * 1024L))
        assertEquals("1023 KB", formatFileSize(1023 * 1024L + 1000))
    }

    @Test
    fun `MB tier matches the 1,24 MB and 3,8 MB examples exactly`() = withLocale(Locale.forLanguageTag("pt-BR")) {
        val bytesFor124Mb = (1.24 * 1024 * 1024).toLong()
        assertEquals("1,24 MB", formatFileSize(bytesFor124Mb))

        val bytesFor38Mb = (3.8 * 1024 * 1024).toLong()
        assertEquals("3,8 MB", formatFileSize(bytesFor38Mb))
    }

    @Test
    fun `a round MB value is not shown with unnecessary precision`() = withLocale(Locale.forLanguageTag("pt-BR")) {
        assertEquals("5 MB", formatFileSize(5L * 1024 * 1024))
    }

    @Test
    fun `GB tier follows the same trimming rule as MB`() = withLocale(Locale.forLanguageTag("pt-BR")) {
        assertEquals("2 GB", formatFileSize(2L * 1024 * 1024 * 1024))
        val bytesFor150Gb = (1.5 * 1024 * 1024 * 1024).toLong()
        assertEquals("1,5 GB", formatFileSize(bytesFor150Gb))
    }

    @Test
    fun `decimal separator follows the device locale`() = withLocale(Locale.US) {
        val bytesFor124Mb = (1.24 * 1024 * 1024).toLong()
        assertEquals("1.24 MB", formatFileSize(bytesFor124Mb))
    }
}
