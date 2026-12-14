package com.dantweet.loungeflightcontrol.ui.retrospective

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dantweet.loungeflightcontrol.domain.model.AccentOption

/*
 * Tokens da Retrospectiva do Ano (fonte: Design System "Trip Control · Retrospectiva").
 * Tudo em dp/sp; 1px nas prévias do Design System = 1dp aqui.
 */

object RetroType {
    private val F = FontFamily.Default
    val Year = TextStyle(fontFamily = F, fontSize = 120.sp, lineHeight = 108.sp, fontWeight = FontWeight.W800, letterSpacing = (-4).sp, fontFeatureSettings = "tnum")
    val Hero = TextStyle(fontFamily = F, fontSize = 112.sp, lineHeight = 104.sp, fontWeight = FontWeight.W800, letterSpacing = (-3).sp, fontFeatureSettings = "tnum")
    /** Herói com 3+ dígitos. */
    val HeroLong = Hero.copy(fontSize = 88.sp, lineHeight = 84.sp)
    val PosterHero = Hero.copy(fontSize = 104.sp, lineHeight = 96.sp)
    val Stat = TextStyle(fontFamily = F, fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.W800, letterSpacing = (-1).sp, fontFeatureSettings = "tnum")
    val StatSm = TextStyle(fontFamily = F, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.W800, letterSpacing = (-0.5).sp, fontFeatureSettings = "tnum")
    val Headline = TextStyle(fontFamily = F, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.W700, letterSpacing = (-0.2).sp, lineBreak = LineBreak.Heading)
    /** Usado quando a chamada passa de 4 linhas (en/es). */
    val HeadlineLong = Headline.copy(fontSize = 24.sp, lineHeight = 30.sp)
    val Title = TextStyle(fontFamily = F, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.W700)
    val Body = TextStyle(fontFamily = F, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.W400)
    val CardTitle = TextStyle(fontFamily = F, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.W600)
    val Caption = TextStyle(fontFamily = F, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.W400)
    val Overline = TextStyle(fontFamily = F, fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.W600, letterSpacing = 1.2.sp)
    val RouteLabel = TextStyle(fontFamily = F, fontSize = 9.sp, lineHeight = 12.sp, fontWeight = FontWeight.W600, letterSpacing = 1.sp)
    val Button = TextStyle(fontFamily = F, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.W600)
    val Iata = TextStyle(fontFamily = F, fontSize = 15.sp, fontWeight = FontWeight.W800, letterSpacing = 1.sp)
}

object RetroDimens {
    val TopBarTop = 28.dp          // abaixo da status bar (use WindowInsets.statusBars no lugar se preferir)
    val TopBarHeight = 44.dp
    val RouteTop = 76.dp
    val RouteHeight = 56.dp
    val RouteSide = 20.dp
    val ContentTop = 144.dp
    val ContentSide = 24.dp
    val ContentBottom = 28.dp
    val BlockGap = 14.dp
    val CloseButton = 44.dp
    val ButtonHeight = 52.dp
    val IconDisc = 40.dp
    val CardRadius = 14.dp
    val PassRadius = 16.dp
    val Notch = 9.dp
    val Plane = 20.dp
    val PlaneHalo = 17.dp
    val PosterWidth = 360.dp       // 1080px a 3×
    val PosterHeight = 640.dp      // 1920px a 3×
}

object RetroMotion {
    const val FLIGHT_MS = 900
    const val LANDING_MS = 1100
    const val BACK_MS = 500
    const val PULSE_MS = 600
    const val ENTER_MS = 420
    const val ENTER_STAGGER_MS = 70
    const val ENTER_BASE_DELAY_MS = 120
    const val COUNT_UP_MS = 800
    const val COUNT_UP_DELAY_MS = 300
    const val STAMP_MS = 420
    const val STAMP_DELAY_MS = 520
    const val AUTO_ADVANCE_MS = 6000L
    const val SWIPE_THRESHOLD_DP = 40
    const val TAP_MAX_MS = 300L
}

/** Todas as cores que uma tela da retrospectiva usa, já resolvidas para accent + tema. */
@Immutable
data class RetroColors(
    val dark: Boolean,
    val ground: Color,
    val groundTop: Color,
    val glow: Color,
    val text: Color,
    val text2: Color,
    val surface: Color,
    val surfaceStrong: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val routeDash: Color,
    val cloud: Color,
    val shadow: Color,
    /** Accent para texto/traço (≥ 4,5:1 sobre o fundo). */
    val ink: Color,
    val inkSoft: Color,
    /** Preenchimento sólido (botão primário, mês destacado, pontos). */
    val fill: Color,
    val onFill: Color,
    /** Fundo translúcido dos discos de ícone e chips. */
    val tint: Color
)

val LocalRetroColors = staticCompositionLocalOf { retroColors(AccentOption.PETROLEUM, dark = true) }

private data class AccentDerived(
    val inkDark: Long, val inkLight: Long,
    val fillDark: Long, val onFillDark: Long,
    val fillLight: Long, val onFillLight: Long,
    val topDark: Long, val topLight: Long,
    val glowDark: Float, val glowLight: Float
)

/* Valores verificados para WCAG AA no pior ponto do fundo (topo + glow), nos dois temas. */
private val DERIVED: Map<AccentOption, AccentDerived> = mapOf(
    AccentOption.FIRE to AccentDerived(0xFFFD7A22, 0xFF9B4E1A, 0xFFFD7A22, 0xFF080B0F, 0xFF9B4E1A, 0xFFFFFFFF, 0xFF2F1D12, 0xFFF1E5E0, 0.14f, 0.10f),
    AccentOption.JASPER to AccentDerived(0xFFEA5959, 0xFFA80304, 0xFFDE0000, 0xFFFFFFFF, 0xFFDE0000, 0xFFFFFFFF, 0xFF2A090D, 0xFFEDD7DC, 0.14f, 0.10f),
    AccentOption.PETROLEUM to AccentDerived(0xFF5C9FD5, 0xFF33648C, 0xFF4A94D0, 0xFF080B0F, 0xFF33648C, 0xFFFFFFFF, 0xFF13212E, 0xFFDBE8F5, 0.14f, 0.10f),
    AccentOption.GREEN to AccentDerived(0xFF4F9774, 0xFF046536, 0xFF4F9774, 0xFF080B0F, 0xFF046A38, 0xFFFFFFFF, 0xFF071A16, 0xFFD3E3E3, 0.14f, 0.10f),
    AccentOption.PURPLE to AccentDerived(0xFFAE60E1, 0xFF7C0AC7, 0xFFAE60E1, 0xFF080B0F, 0xFF820AD1, 0xFFFFFFFF, 0xFF1C0B2E, 0xFFE2D8F5, 0.14f, 0.10f),
    AccentOption.SILVER to AccentDerived(0xFFC0C0C0, 0xFF646668, 0xFFC0C0C0, 0xFF080B0F, 0xFF646668, 0xFFFFFFFF, 0xFF25282B, 0xFFE9EEF3, 0.08f, 0.06f),
    AccentOption.GOLD to AccentDerived(0xFFC4974A, 0xFF795F32, 0xFFC4974A, 0xFF080B0F, 0xFF795F32, 0xFFFFFFFF, 0xFF262118, 0xFFEAE9E5, 0.14f, 0.10f),
    AccentOption.DIAMOND to AccentDerived(0xFFB9F2FF, 0xFF58737B, 0xFFB9F2FF, 0xFF080B0F, 0xFF58737B, 0xFFFFFFFF, 0xFF243035, 0xFFE9F4FB, 0.08f, 0.06f)
)

fun retroColors(accent: AccentOption, dark: Boolean): RetroColors {
    val d = DERIVED.getValue(accent)
    val base = accent.color
    return if (dark) {
        val ink = Color(d.inkDark)
        RetroColors(
            dark = true,
            ground = Color(0xFF080B0F), groundTop = Color(d.topDark), glow = base.copy(alpha = d.glowDark),
            text = Color(0xFFDFE8F2), text2 = Color(0xFFA3B2C2),
            surface = Color(0xB80D1218), surfaceStrong = Color(0xF0131C27),
            hairline = Color(0x1FDFE8F2), hairlineStrong = Color(0x38DFE8F2),
            routeDash = Color(0x99A3B2C2), cloud = Color(0x0DDFE8F2), shadow = Color.Black,
            ink = ink, inkSoft = ink.copy(alpha = 0.35f),
            fill = Color(d.fillDark), onFill = Color(d.onFillDark), tint = base.copy(alpha = 0.16f)
        )
    } else {
        val ink = Color(d.inkLight)
        RetroColors(
            dark = false,
            ground = Color(0xFFEFF4FA), groundTop = Color(d.topLight), glow = base.copy(alpha = d.glowLight),
            text = Color(0xFF1A2232), text2 = Color(0xFF3F4C62),
            surface = Color(0xB8FFFFFF), surfaceStrong = Color(0xF0FFFFFF),
            hairline = Color(0x1F1A2232), hairlineStrong = Color(0x381A2232),
            routeDash = Color(0x8C3F4C62), cloud = Color(0x0D1A2232), shadow = Color(0xFF1A2232),
            ink = ink, inkSoft = ink.copy(alpha = 0.35f),
            fill = Color(d.fillLight), onFill = Color(d.onFillLight), tint = base.copy(alpha = 0.12f)
        )
    }
}
