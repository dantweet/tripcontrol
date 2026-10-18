package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.data.preferences.AppLocaleManager
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * AJUSTE (Idioma e Região): single source of truth for how a stored date
 * ("yyyy-MM-dd") or time ("HH:mm", 24h) is presented on screen — every
 * screen/component that displays a date or time to the user must go through
 * these functions instead of formatting independently. Never changes the
 * stored/internal value, only its on-screen representation.
 */

/** True when the effective app language is English — the only one whose
 *  Automático convention (MM/DD/YYYY, 12h AM/PM) differs from pt-BR/es
 *  (DD/MM/YYYY, 24h). "system" resolves via the device's current locale,
 *  the same signal [AppLocaleManager] already uses to decide whether to
 *  leave the base Context unwrapped. */
private fun isEffectivelyEnglish(appLanguage: String): Boolean = when (appLanguage) {
    AppLocaleManager.EN_US -> true
    AppLocaleManager.PT_BR, AppLocaleManager.ES -> false
    else -> Locale.getDefault().language == "en"
}

private fun useMonthDayYear(appLanguage: String, dateFormatPreference: String): Boolean =
    when (dateFormatPreference) {
        "DMY" -> false
        "MDY" -> true
        else -> isEffectivelyEnglish(appLanguage)
    }

private fun use12Hour(appLanguage: String, timeFormatPreference: String): Boolean =
    when (timeFormatPreference) {
        "H24" -> false
        "H12" -> true
        else -> isEffectivelyEnglish(appLanguage)
    }

/** "yyyy-MM-dd" → the user's preferred on-screen date, e.g. "26/08/2026" or
 *  "08/26/2026". Falls back to returning [isoDate] unchanged if it isn't a
 *  parseable ISO date (never crashes on a malformed/legacy value). */
fun formatDisplayDate(
    isoDate: String,
    appLanguage: String = UserPreferences.DEFAULT_LANGUAGE,
    dateFormatPreference: String = UserPreferences.DEFAULT_DATE_FORMAT
): String {
    val date = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return isoDate
    val pattern = if (useMonthDayYear(appLanguage, dateFormatPreference)) "MM/dd/yyyy" else "dd/MM/yyyy"
    return date.format(DateTimeFormatter.ofPattern(pattern, Locale.US))
}

/** Same as [formatDisplayDate] but without the year (e.g. flight/trip card fronts). */
fun formatDisplayShortDate(
    isoDate: String,
    appLanguage: String = UserPreferences.DEFAULT_LANGUAGE,
    dateFormatPreference: String = UserPreferences.DEFAULT_DATE_FORMAT
): String {
    val date = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return isoDate
    val pattern = if (useMonthDayYear(appLanguage, dateFormatPreference)) "MM/dd" else "dd/MM"
    return date.format(DateTimeFormatter.ofPattern(pattern, Locale.US))
}

/** "HH:mm" (24h) → the user's preferred on-screen time, e.g. "22:00" or
 *  "10:00 PM". The AM/PM marker always renders in English, matching the
 *  product spec's examples regardless of app language. Falls back to
 *  returning [hhmm] unchanged if it isn't parseable. */
fun formatDisplayTime(
    hhmm: String,
    appLanguage: String = UserPreferences.DEFAULT_LANGUAGE,
    timeFormatPreference: String = UserPreferences.DEFAULT_TIME_FORMAT
): String {
    val time = runCatching { LocalTime.parse(hhmm) }.getOrNull() ?: return hhmm
    val pattern = if (use12Hour(appLanguage, timeFormatPreference)) "hh:mm a" else "HH:mm"
    return time.format(DateTimeFormatter.ofPattern(pattern, Locale.US))
}

/** An epoch-millis timestamp (e.g. a backup's `lastBackupAt`) → "date time" in
 *  the user's preferred representation, e.g. "26/08/2026 22:00" or "08/26/2026
 *  10:00 PM". Interpreted in the device's default time zone — same as the
 *  `SimpleDateFormat(..., Locale.getDefault())` calls this replaces. */
fun formatDisplayDateTime(
    epochMillis: Long,
    appLanguage: String = UserPreferences.DEFAULT_LANGUAGE,
    dateFormatPreference: String = UserPreferences.DEFAULT_DATE_FORMAT,
    timeFormatPreference: String = UserPreferences.DEFAULT_TIME_FORMAT
): String {
    val instant = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())
    val isoDate = instant.toLocalDate().toString()
    val hhmm = instant.toLocalTime().withSecond(0).withNano(0).toString().take(5)
    return "${formatDisplayDate(isoDate, appLanguage, dateFormatPreference)} ${formatDisplayTime(hhmm, appLanguage, timeFormatPreference)}"
}
