package com.dantweet.loungeflightcontrol.ui.util

import androidx.compose.ui.graphics.Color
import com.dantweet.loungeflightcontrol.ui.theme.AccentPetroleumBlue

fun hexToColor(hex: String, fallback: Color = AccentPetroleumBlue): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
