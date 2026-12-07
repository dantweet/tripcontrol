package com.dantweet.loungeflightcontrol.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val AppFont = FontFamily.Default
private val AppMono = FontFamily.Monospace

val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W800, fontSize = 36.sp, letterSpacing = 2.0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 28.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 24.sp
    ),
    titleLarge = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 20.sp
    ),
    titleMedium = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 18.sp
    ),
    titleSmall = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 16.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 14.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 13.sp
    ),
    bodySmall = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 12.sp
    ),
    labelLarge = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W500, fontSize = 11.sp, letterSpacing = 0.5.sp
    ),
    labelMedium = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 10.sp, letterSpacing = 1.0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 9.sp, letterSpacing = 1.0.sp
    )
)

object AppTextStyles {
    val overline = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 10.sp, letterSpacing = 1.2.sp
    )
    val appTitle = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 18.sp
    )
    val sectionTitle = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 14.sp
    )
    val linkAction = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W500, fontSize = 12.sp
    )
    val avatarInitialLarge = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 18.sp
    )

    val iataCode = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W800, fontSize = 15.sp, letterSpacing = 1.0.sp
    )
    val iataBadge = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W800, fontSize = 13.sp, letterSpacing = 1.0.sp
    )
    val iataSquare = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W800, fontSize = 10.sp, letterSpacing = 0.5.sp
    )
    val terminal = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 9.sp
    )
    val city = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 10.sp
    )
    val loungeName = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 13.sp, lineHeight = 17.sp
    )
    val airportFull = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 11.sp
    )

    val statValue = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 22.sp
    )

    val tripCode = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W800, fontSize = 28.sp, letterSpacing = 2.0.sp
    )
    /** Same weight/letterSpacing as [tripCode] — trip name on the Viagens list card.
     *  fontSize only, ~75% of the previous 24sp. */
    val travelName = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W800, fontSize = 18.sp, letterSpacing = 2.0.sp
    )
    val tripCity = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 10.sp
    )
    val tripBadge = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 11.sp
    )
    val tripDetail = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 11.sp
    )

    val programChip = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W500, fontSize = 11.sp
    )
    val programChipSmall = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W500, fontSize = 10.sp
    )
    val accessDotsLabel = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 11.sp
    )
    val unlimitedLabel = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 12.sp
    )
    val ratingValue = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 12.sp
    )
    val amenityLabel = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 10.sp
    )

    val infoLabel = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 11.sp
    )
    val infoValue = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 13.sp
    )
    val rulesTitle = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 11.sp
    )
    val rulesText = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 12.sp, lineHeight = 19.sp
    )

    val cardBank = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 12.sp
    )
    val cardNetwork = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 10.sp, letterSpacing = 1.5.sp
    )
    val cardNumber = TextStyle(
        fontFamily = AppMono, fontWeight = FontWeight.W400, fontSize = 13.sp, letterSpacing = 3.0.sp
    )
    val cardLabel = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 9.sp, letterSpacing = 1.2.sp
    )
    val cardName = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 13.sp
    )

    val sheetTitle = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 16.sp
    )
    val sheetSubtitle = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 12.sp
    )
    val buttonText = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 14.sp
    )

    val historyName = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 13.sp
    )
    val historyBadge = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 10.sp
    )
    val historyMeta = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 11.sp
    )
    val historyTag = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 10.sp
    )

    val settingsLabel = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W500, fontSize = 13.sp
    )
    val settingsSub = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 11.sp
    )
    val settingsName = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 15.sp
    )
    val settingsTier = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W500, fontSize = 11.sp
    )

    val stepLabel = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W500, fontSize = 11.sp
    )
    val stepNumber = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 13.sp
    )
    val fieldLabel = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W500, fontSize = 12.sp
    )
    val counterValue = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W700, fontSize = 20.sp
    )
    val searchText = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 13.sp
    )
    val filterChip = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 12.sp
    )
    val filterChipActive = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 12.sp
    )
    val navLabel = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W400, fontSize = 10.sp
    )
    val navLabelActive = TextStyle(
        fontFamily = AppFont, fontWeight = FontWeight.W600, fontSize = 10.sp
    )
}
