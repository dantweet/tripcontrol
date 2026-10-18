package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.dantweet.loungeflightcontrol.domain.model.AutocompleteCategory
import kotlinx.coroutines.delay

private const val SuggestionDebounceMillis = 200L

/**
 * Drop-in replacement for [AppTextField] on any free-text field that should
 * offer suggestions from previously entered values (city, lodging name, car
 * rental agency, transport company, ...). Suggestions come from the shared
 * `AutocompleteRepository`, namespaced by [category] so unrelated fields never
 * mix histories. To wire up a new field: pick/add an [AutocompleteCategory]
 * and swap `AppTextField` for this composable — no other setup needed.
 *
 * This composable only reads suggestions; recording a new value into the
 * shared history happens where the entity is actually saved (via
 * `AutocompleteRepository.record`), so a value is only remembered once the
 * user commits it, not on every keystroke.
 */
@Composable
fun AutocompleteTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    category: AutocompleteCategory,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Words,
    imeAction: ImeAction = ImeAction.Next,
    viewModel: AutocompleteViewModel = hiltViewModel()
) {
    var suggestions by remember { mutableStateOf(emptyList<String>()) }
    var fieldWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    Box(modifier = modifier.onSizeChanged { fieldWidthPx = it.width }) {
        AppTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                suggestions = emptyList()
            },
            label = label,
            placeholder = placeholder,
            capitalization = capitalization,
            imeAction = imeAction
        )
        DropdownMenu(
            expanded = suggestions.isNotEmpty(),
            onDismissRequest = { suggestions = emptyList() },
            properties = PopupProperties(focusable = false),
            // Cap the visible list to 3 rows (3 × Material3's default 48dp
            // DropdownMenuItem height) — DropdownMenu already scrolls
            // internally when content exceeds this height.
            modifier = Modifier
                .width(with(density) { fieldWidthPx.toDp() })
                .heightIn(max = 144.dp)
        ) {
            suggestions.forEach { suggestion ->
                DropdownMenuItem(
                    text = { Text(suggestion, color = MaterialTheme.colorScheme.onSurface) },
                    onClick = {
                        onValueChange(suggestion)
                        suggestions = emptyList()
                    }
                )
            }
        }
    }

    LaunchedEffect(value, category) {
        if (value.isBlank()) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(SuggestionDebounceMillis)
        val results = viewModel.search(category, value)
        // A suggestion identical to the current value isn't useful to show.
        suggestions = results.filterNot { it.equals(value, ignoreCase = true) }
    }
}
