package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dantweet.loungeflightcontrol.R
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

/**
 * Shared "select a date range" dialog: first tap picks the start date, second
 * tap picks the end date (same day twice = start == end), replacing the 3
 * near-identical single-date DatePickerDialog copies previously used for
 * Viagem/Hospedagem/Aluguel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDateRangePickerDialog(
    initialStartDate: String,
    initialEndDate: String,
    minDate: String? = null,
    maxDate: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (start: String, end: String) -> Unit
) {
    fun toMillis(date: String): Long? =
        runCatching { java.time.LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull()

    val minMillis = minDate?.let { toMillis(it) }
    val maxMillis = maxDate?.let { toMillis(it) }

    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = toMillis(initialStartDate),
        initialSelectedEndDateMillis = toMillis(initialEndDate),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                (minMillis == null || utcTimeMillis >= minMillis) && (maxMillis == null || utcTimeMillis <= maxMillis)
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val start = state.selectedStartDateMillis
                val end = state.selectedEndDateMillis ?: start
                if (start != null && end != null) {
                    onConfirm(
                        Instant.ofEpochMilli(start).atZone(ZoneOffset.UTC).toLocalDate().toString(),
                        Instant.ofEpochMilli(end).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    )
                } else {
                    onDismiss()
                }
            }) { Text("OK", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    ) {
        val dateFormatter = remember { DatePickerDefaults.dateFormatter() }
        DateRangePicker(
            state = state,
            modifier = Modifier.fillMaxWidth().height(500.dp),
            dateFormatter = dateFormatter,
            headline = {
                // Default headline renders both dates in a single large-type line,
                // which wraps mid-word for longer localized formats (pt-BR). Stack
                // start/end on their own compact lines instead — same formatter,
                // same selection state, just a smaller/narrower layout.
                Column(modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)) {
                    Text(
                        text = dateFormatter.formatDate(state.selectedStartDateMillis, Locale.getDefault()).orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = dateFormatter.formatDate(state.selectedEndDateMillis, Locale.getDefault()).orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        )
    }
}
