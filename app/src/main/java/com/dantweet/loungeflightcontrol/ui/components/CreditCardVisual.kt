package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.CardChipHighlight
import com.dantweet.loungeflightcontrol.ui.theme.CardChipMid
import com.dantweet.loungeflightcontrol.ui.theme.CardChipShade
import com.dantweet.loungeflightcontrol.ui.theme.CardHairlineOnDark
import com.dantweet.loungeflightcontrol.ui.theme.CardHairlineOnLight
import com.dantweet.loungeflightcontrol.ui.theme.CardOnLight
import com.dantweet.loungeflightcontrol.ui.theme.CreditCardAspectRatio
import com.dantweet.loungeflightcontrol.ui.theme.CreditCardElevation
import com.dantweet.loungeflightcontrol.ui.theme.CreditCardGlowLarge
import com.dantweet.loungeflightcontrol.ui.theme.CreditCardGlowSmall
import com.dantweet.loungeflightcontrol.ui.theme.GlowBottomOffsetX
import com.dantweet.loungeflightcontrol.ui.theme.GlowBottomOffsetY
import com.dantweet.loungeflightcontrol.ui.theme.GlowTopOffsetX
import com.dantweet.loungeflightcontrol.ui.theme.GlowTopOffsetY
import com.dantweet.loungeflightcontrol.ui.theme.EmvChipHeight
import com.dantweet.loungeflightcontrol.ui.theme.EmvChipWidth
import com.dantweet.loungeflightcontrol.ui.theme.ShapeXL
import com.dantweet.loungeflightcontrol.ui.theme.ShapeXS
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space18
import com.dantweet.loungeflightcontrol.ui.theme.Space22
import com.dantweet.loungeflightcontrol.ui.theme.White
import com.dantweet.loungeflightcontrol.ui.util.hexToColor

/**
 * The card's dominant color is always [CardEntity.gradientStart]/[gradientEnd] — the
 * "estilo do cartão" the user picked in the editor — never a fixed dark tone.
 * [CardEntity.accentColor] only drives the finer highlights (network label, top hairline,
 * corner glow) that sit on top of that base, per-card, same as before this redesign.
 */
@Composable
fun CreditCardVisual(
    card: CardEntity,
    modifier: Modifier = Modifier
) {
    val start = hexToColor(card.gradientStart)
    val end = hexToColor(card.gradientEnd)
    val accent = hexToColor(card.accentColor)

    val isLight = (start.luminance() + end.luminance()) / 2f > 0.5f
    val onBase = if (isLight) CardOnLight else White
    val onStrong = onBase.copy(alpha = if (isLight) 0.94f else 0.90f)
    val onMedium = onBase.copy(alpha = if (isLight) 0.72f else 0.65f)
    val onFaint = onBase.copy(alpha = if (isLight) 0.42f else 0.35f)
    val hairline = if (isLight) CardHairlineOnLight else CardHairlineOnDark

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(CreditCardAspectRatio)
            .shadow(CreditCardElevation, ShapeXL)
            .clip(ShapeXL)
            .background(Brush.linearGradient(listOf(start, end)))
            .border(BorderThin, hairline, ShapeXL)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = GlowTopOffsetX, y = GlowTopOffsetY)
                .size(CreditCardGlowLarge)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(accent.copy(alpha = 0.20f), Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = GlowBottomOffsetX, y = GlowBottomOffsetY)
                .size(CreditCardGlowSmall)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(accent.copy(alpha = 0.10f), Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.5f to accent.copy(alpha = 0.6f),
                        1f to Color.Transparent
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space22, vertical = Space18),
            verticalArrangement = Arrangement.spacedBy(Space18)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(text = card.bank, style = AppTextStyles.cardBank, color = onMedium)
                Text(
                    text = card.network.uppercase(),
                    style = AppTextStyles.cardNetwork,
                    color = accent
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space14)) {
                EmvChip()
                ContactlessGlyph(color = onFaint)
            }

            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space10)) {
                repeat(3) {
                    Text(text = "••••", style = AppTextStyles.cardNumber, color = onFaint)
                }
                Text(text = card.last4, style = AppTextStyles.cardNumber, color = onStrong)
            }

            Column {
                Text(text = "CARTÃO", style = AppTextStyles.cardLabel, color = onFaint)
                Spacer(Modifier.height(Space2))
                Text(text = card.name, style = AppTextStyles.cardName, color = onStrong)
            }
        }
    }
}

/** Metallic EMV chip — fixed silvery finish (not tinted by base or accent), same on every card. */
@Composable
private fun EmvChip() {
    Box(
        modifier = Modifier
            .size(width = EmvChipWidth, height = EmvChipHeight)
            .clip(ShapeXS)
            .background(
                Brush.linearGradient(
                    listOf(CardChipHighlight, CardChipMid, CardChipShade, CardChipMid, CardChipHighlight)
                )
            )
    ) {
        Box(
            modifier = Modifier
                .padding(Space8 / 2)
                .fillMaxWidth()
                .height(BorderThin)
                .align(Alignment.Center)
                .background(Color.Black.copy(alpha = 0.16f))
        )
    }
}

/** Purely decorative contactless indicator — no functionality attached. */
@Composable
private fun ContactlessGlyph(color: Color) {
    Canvas(modifier = Modifier.size(Space18)) {
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        val center = Offset(size.width * 0.32f, size.height * 0.62f)
        drawArc(
            color = color,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            style = stroke,
            topLeft = Offset(center.x - size.width * 0.62f, center.y - size.width * 0.62f),
            size = Size(size.width * 1.24f, size.width * 1.24f)
        )
        drawArc(
            color = color,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            style = stroke,
            topLeft = Offset(center.x - size.width * 0.34f, center.y - size.width * 0.34f),
            size = Size(size.width * 0.68f, size.width * 0.68f)
        )
        drawCircle(color = color, radius = size.width * 0.05f, center = center)
    }
}
