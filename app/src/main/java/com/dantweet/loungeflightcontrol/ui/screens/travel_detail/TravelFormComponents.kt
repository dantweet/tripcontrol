package com.dantweet.loungeflightcontrol.ui.screens.travel_detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.util.LocalDateTimeFormat

/**
 * Shared building blocks for the "Minhas Viagens" add/edit sheets — same shape
 * reused by FlightFormScreen.kt, so the travel edit/transport/lodging/
 * car-rental sheets and the flight form can all reuse the same tap-to-pick field pattern.
 */
@Composable
fun FormLabel(text: String) {
    Text(
        text = text,
        style = AppTextStyles.city,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = Space4)
    )
}

@Composable
fun SelectorButton(
    text: String,
    isPlaceholder: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    // AJUSTE (redesign Novo Voo/Editar Voo): opt-in only — todo outro call-site
    // mantém a borda outlineVariant/ícone chevron de sempre (defaults
    // inalterados). Só FlightFormScreen.kt passa borderColor = outline (mesma
    // borda dos demais campos do design system) e o ícone específico de cada
    // campo (calendar_today/schedule), ver "Flight Form - Handoff para Claude
    // Code.md" seções 1-2.
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    trailingIcon: ImageVector = AppIcons.ChevronRight
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(BorderThin, borderColor, ShapeM)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = Space14, vertical = Space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = AppTextStyles.settingsLabel,
            color = if (isPlaceholder) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(trailingIcon, null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(Icon18))
    }
}

// AJUSTE (Idioma e Região): single shared date-display formatter, reused by
// every add/edit sheet and list in the app (see LocalDateTimeFormat) — no
// screen implements its own DD/MM vs MM/DD rule.
@Composable
fun formatDateDisplay(date: String): String = LocalDateTimeFormat.current.date(date)
