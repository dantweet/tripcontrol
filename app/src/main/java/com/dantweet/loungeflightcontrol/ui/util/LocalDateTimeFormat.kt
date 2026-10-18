package com.dantweet.loungeflightcontrol.ui.util

import androidx.compose.runtime.compositionLocalOf
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.domain.util.formatDisplayDate
import com.dantweet.loungeflightcontrol.domain.util.formatDisplayDateTime
import com.dantweet.loungeflightcontrol.domain.util.formatDisplayShortDate
import com.dantweet.loungeflightcontrol.domain.util.formatDisplayTime

/**
 * AJUSTE (Idioma e Região): current effective idioma/formato de data/formato de
 * hora, provided once at the app root (see MainActivity, sourced from
 * RootViewModel) and read from anywhere in the tree via
 * [LocalDateTimeFormat.current] — screens must not implement their own
 * date/time formatting, they call [date]/[shortDate]/[time] here instead.
 */
data class DateTimeFormatSettings(
    val appLanguage: String = UserPreferences.DEFAULT_LANGUAGE,
    val dateFormat: String = UserPreferences.DEFAULT_DATE_FORMAT,
    val timeFormat: String = UserPreferences.DEFAULT_TIME_FORMAT
) {
    fun date(isoDate: String): String = formatDisplayDate(isoDate, appLanguage, dateFormat)
    fun shortDate(isoDate: String): String = formatDisplayShortDate(isoDate, appLanguage, dateFormat)
    fun time(hhmm: String): String = formatDisplayTime(hhmm, appLanguage, timeFormat)
    fun dateTime(epochMillis: Long): String = formatDisplayDateTime(epochMillis, appLanguage, dateFormat, timeFormat)
}

val LocalDateTimeFormat = compositionLocalOf { DateTimeFormatSettings() }
