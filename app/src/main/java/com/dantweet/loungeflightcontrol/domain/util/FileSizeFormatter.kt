package com.dantweet.loungeflightcontrol.domain.util

import java.util.Locale
import kotlin.math.round

/**
 * Human-readable file size (bytes/KB/MB/GB), matching the examples from the
 * cloud backup size ajuste: "850 KB", "1,24 MB", "3,8 MB" — up to 2 decimals
 * for MB/GB, trailing zeros trimmed so a round value isn't shown with
 * unnecessary precision (5 MB, not 5,00 MB). Locale-aware decimal separator,
 * same [Locale.getDefault] convention already used for dates in this screen.
 */
fun formatFileSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    bytes < 1024L * 1024 * 1024 -> "${formatDecimal(bytes / (1024.0 * 1024.0))} MB"
    else -> "${formatDecimal(bytes / (1024.0 * 1024.0 * 1024.0))} GB"
}

private fun formatDecimal(value: Double): String {
    val rounded = round(value * 100) / 100.0
    if (rounded == rounded.toLong().toDouble()) return rounded.toLong().toString()
    return String.format(Locale.getDefault(), "%.2f", rounded).trimEnd('0').trimEnd(',', '.')
}
