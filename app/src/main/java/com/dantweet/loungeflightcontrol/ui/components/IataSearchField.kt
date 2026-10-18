package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.dantweet.loungeflightcontrol.domain.util.Airport
import com.dantweet.loungeflightcontrol.domain.util.searchAirports
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8

@Composable
fun IataSearchField(
    text: String,
    onTextChange: (String) -> Unit,
    onSelect: (Airport) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasFocus by remember { mutableStateOf(false) }
    val suggestions = remember(text) { searchAirports(context, text) }
    // Exact IATA match for the current text — independent of ranking position,
    // used only to decide what (if anything) to show once the field loses focus.
    val exactMatch = remember(text, suggestions) {
        suggestions.firstOrNull { it.iata.equals(text.trim(), ignoreCase = true) }
    }

    Column(modifier = modifier) {
        AppTextField(
            value = text,
            onValueChange = onTextChange,
            label = label,
            placeholder = placeholder,
            capitalization = KeyboardCapitalization.Characters,
            modifier = Modifier.onFocusChanged { hasFocus = it.hasFocus }
        )
        if (hasFocus) {
            // Search state: unchanged from before — same ranking, same list.
            if (suggestions.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(top = Space4),
                    verticalArrangement = Arrangement.spacedBy(Space4)
                ) {
                    suggestions.forEach { airport ->
                        AirportSuggestionRow(airport, onClick = { onSelect(airport) })
                    }
                }
            }
        } else if (exactMatch != null) {
            // Selected state: field lost focus and the typed text is a valid
            // IATA — show only that one airport, no suggestion list.
            Column(modifier = Modifier.padding(top = Space4)) {
                AirportSuggestionRow(exactMatch, onClick = null)
            }
        }
    }
}

@Composable
private fun AirportSuggestionRow(airport: Airport, onClick: (() -> Unit)?) {
    Box(
        modifier = Modifier
            .clip(ShapeM)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .let {
                if (onClick != null) {
                    it.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    it
                }
            }
            .padding(horizontal = Space8, vertical = Space4)
    ) {
        val display = if (airport.name.isNotBlank())
            "${airport.iata} - ${airport.city} - ${airport.name}"
        else
            "${airport.iata} - ${airport.city}"
        Text(
            text = display,
            style = AppTextStyles.city,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
