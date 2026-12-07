package com.dantweet.loungeflightcontrol.ui.theme

import androidx.compose.ui.graphics.Color

// ── Dark theme (default) ─────────────────────────────────────
val Background = Color(0xFF080B0F)
val SurfaceDark = Color(0xFF0D1218)
val Surface1Dark = Color(0xFF131C27)
val Surface2Dark = Color(0xFF192330)
val Surface3Dark = Color(0xFF1F2B3A)
val OnSurfaceDark = Color(0xFFDFE8F2)
val OnSurfaceVariantDark = Color(0xFF8B9BAD)
val OutlineDark = Color(0xFF2B3A4B)
val OutlineVariantDark = Color(0xFF1B2B3B)

// ── Light theme ──────────────────────────────────────────────
val BackgroundLight = Color(0xFFEFF4FA)
val SurfaceLight = Color(0xFFFFFFFF)
val Surface1Light = Color(0xFFF5F8FD)
val Surface2Light = Color(0xFFECF2FA)
val Surface3Light = Color(0xFFE2EBF5)
val OnSurfaceLight = Color(0xFF1A2232)
val OnSurfaceVariantLight = Color(0xFF4A5870)
val OutlineLight = Color(0xFFC5D2E0)
val OutlineVariantLight = Color(0xFFD8E3EE)

// ── Accent variants (user-selectable) ────────────────────────
// AJUSTE (reformulação da paleta): AccentSkyBlue/AccentOrangeGol/AccentCherryLatam
// removidos — ver AccentOption.kt para a paleta vigente e UserPreferences.accentColor
// para a validação que corrige automaticamente preferências salvas com esses hexes.
val AccentFire = Color(0xFFFD7A22)
val AccentJasper = Color(0xFFDE0000)
val AccentPetroleumBlue = Color(0xFF4A94D0)
val AccentEmeraldGreen = Color(0xFF046A38)
val AccentAmethystPurple = Color(0xFF820AD1)
val AccentSilver = Color(0xFFC0C0C0)
val AccentGold = Color(0xFFC4974A)
val AccentDiamond = Color(0xFFB9F2FF)

// ── Semantic ─────────────────────────────────────────────────
val SuccessColor = Color(0xFF4CAE84)
val WarningColor = Color(0xFFE8A54A)
val ErrorColor = Color(0xFFE06060)
val SuccessContainer = Color(0x264CAE84)
val ErrorContainer = Color(0x26E06060)

val White = Color(0xFFFFFFFF)
val CardOnLight = Color(0xFF1A2232)

// ── White alpha overlays (credit/trip cards are always dark) ──
val White88 = Color(0xE0FFFFFF)
val White65 = Color(0xA6FFFFFF)
val White60 = Color(0x99FFFFFF)
val White35 = Color(0x59FFFFFF)

// ── Credit card palette ────────────────────────────────────────
val CardHairlineOnDark = Color(0x0EFFFFFF)
val CardHairlineOnLight = Color(0x14000000)
val CardChipHighlight = Color(0xFFE4E9F0)
val CardChipMid = Color(0xFFB9C1CD)
val CardChipShade = Color(0xFF838D9B)

// ── Trip card palette (hardcoded navy) ───────────────────────
// TripGradient1/2/3 removed — AJUSTE 1 derives "Próximo Voo"'s gradient from
// the user's Accent Color instead (see FlightCards.kt#accentTripGradientStops).
val TripGlow = Color(0x384A94D0)
val TripDivider = Color(0x384A94D0)
val TripBadgeBg = Color(0x2E4A94D0)
val TripBadgeText = Color(0xE68CBEE6)
val TripRouteLine = Color(0x594A94D0)
val TripFlightIcon = Color(0xD94A94D0)
val TripDetailIcon = White35
val TripDetailText = White60

object AppAlpha {
    const val PressedOpacity = 0.75f
    const val LoungeColumnTop = 0.12f
    const val LoungeColumnBottom = 0.03f
    const val Disabled = 0.4f
}
