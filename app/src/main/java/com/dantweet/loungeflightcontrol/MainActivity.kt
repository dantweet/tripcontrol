package com.dantweet.loungeflightcontrol

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.data.preferences.AppLocaleManager
import com.dantweet.loungeflightcontrol.ui.RootViewModel
import com.dantweet.loungeflightcontrol.ui.navigation.AppNavGraph
import com.dantweet.loungeflightcontrol.ui.theme.SalasVipTheme
import com.dantweet.loungeflightcontrol.ui.update.InAppUpdatePrompt
import com.dantweet.loungeflightcontrol.ui.util.DateTimeFormatSettings
import com.dantweet.loungeflightcontrol.ui.util.LocalDateTimeFormat
import com.dantweet.loungeflightcontrol.ui.util.hexToColor
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val language = AppLocaleManager.readLanguage(newBase)
        super.attachBaseContext(AppLocaleManager.wrap(newBase, language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val rootViewModel: RootViewModel = hiltViewModel()
            val state by rootViewModel.uiState.collectAsStateWithLifecycle()
            val accent = remember(state.accentHex) { hexToColor(state.accentHex) }
            val darkTheme = state.darkTheme ?: isSystemInDarkTheme()

            SalasVipTheme(darkTheme = darkTheme, accentColor = accent) {
                CompositionLocalProvider(
                    LocalDateTimeFormat provides DateTimeFormatSettings(state.appLanguage, state.dateFormat, state.timeFormat)
                ) {
                    AppNavGraph()
                    // Overlay only — never gates or delays the splash/navigation flow above.
                    InAppUpdatePrompt()
                }
            }
        }
    }
}
