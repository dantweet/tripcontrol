package com.dantweet.loungeflightcontrol.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class RootUiState(
    // null = segue o tema do sistema.
    val darkTheme: Boolean? = true,
    val accentHex: String = UserPreferences.DEFAULT_ACCENT,
    // AJUSTE (Idioma e Região): sourced here so MainActivity can provide
    // LocalDateTimeFormat once at the app root — see ui/util/LocalDateTimeFormat.kt.
    val appLanguage: String = UserPreferences.DEFAULT_LANGUAGE,
    val dateFormat: String = UserPreferences.DEFAULT_DATE_FORMAT,
    val timeFormat: String = UserPreferences.DEFAULT_TIME_FORMAT
)

@HiltViewModel
class RootViewModel @Inject constructor(
    prefs: UserPreferences
) : ViewModel() {

    // Pre-combined so the top-level combine() below stays within the 5-flow typed overload.
    private val dateTimeFormatFlow = combine(prefs.appLanguage, prefs.dateFormat, prefs.timeFormat) { lang, df, tf -> Triple(lang, df, tf) }

    val uiState: StateFlow<RootUiState> =
        combine(prefs.themeDark, prefs.themePreferenceSet, prefs.accentColor, dateTimeFormatFlow) { dark, preferenceSet, accent, (lang, dateFormat, timeFormat) ->
            // 1ª execução (nenhuma preferência salva ainda) força Escuro, mesmo que o
            // sistema esteja em claro — depois disso, respeita a escolha do usuário
            // (incluindo "Seguir o sistema", que também guarda `dark == null`).
            val resolvedDark = if (preferenceSet) dark else true
            RootUiState(darkTheme = resolvedDark, accentHex = accent, appLanguage = lang, dateFormat = dateFormat, timeFormat = timeFormat)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RootUiState()
        )
}
