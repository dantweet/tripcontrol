package com.dantweet.loungeflightcontrol.domain.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.theme.AccentAmethystPurple
import com.dantweet.loungeflightcontrol.ui.theme.AccentDiamond
import com.dantweet.loungeflightcontrol.ui.theme.AccentEmeraldGreen
import com.dantweet.loungeflightcontrol.ui.theme.AccentFire
import com.dantweet.loungeflightcontrol.ui.theme.AccentGold
import com.dantweet.loungeflightcontrol.ui.theme.AccentJasper
import com.dantweet.loungeflightcontrol.ui.theme.AccentPetroleumBlue
import com.dantweet.loungeflightcontrol.ui.theme.AccentSilver

// AJUSTE (reformulação da paleta de cores): ordem definida pela especificação —
// entries é iterada diretamente pelo picker de cor de destaque em SettingsScreen.kt.
// PETROLEUM continua o esquema padrão do app (ver UserPreferences.DEFAULT_ACCENT).
enum class AccentOption(@StringRes val labelResId: Int, val hex: String, val color: Color) {
    FIRE(R.string.accent_fire, "#FD7A22", AccentFire),
    JASPER(R.string.accent_jasper, "#DE0000", AccentJasper),
    PETROLEUM(R.string.accent_petroleum, "#4A94D0", AccentPetroleumBlue),
    GREEN(R.string.accent_green, "#046A38", AccentEmeraldGreen),
    PURPLE(R.string.accent_purple, "#820AD1", AccentAmethystPurple),
    SILVER(R.string.accent_silver, "#C0C0C0", AccentSilver),
    GOLD(R.string.accent_gold, "#C4974A", AccentGold),
    DIAMOND(R.string.accent_diamond, "#B9F2FF", AccentDiamond);

    companion object {
        fun fromHex(hex: String): AccentOption =
            entries.firstOrNull { it.hex.equals(hex, ignoreCase = true) } ?: PETROLEUM
    }
}
