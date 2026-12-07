package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8

/**
 * Standard delete-confirmation dialog for the whole app (originally CardDeleteDialog's
 * shape) — spells out what will be removed, any cascading impact, and that the action
 * is irreversible, instead of a bare "are you sure?". [items]/[consequences] are skipped
 * when empty so modules with nothing to itemize still read cleanly.
 */
@Composable
fun AppDeleteDialog(
    title: String,
    subtitle: String? = null,
    intro: String? = null,
    items: List<String> = emptyList(),
    consequenceIntro: String? = null,
    consequences: List<String> = emptyList(),
    warning: String = stringResource(R.string.delete_dialog_irreversible),
    confirmLabel: String = stringResource(R.string.action_delete),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    extraContent: (@Composable () -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            if (subtitle != null) {
                Column(verticalArrangement = Arrangement.spacedBy(Space4)) {
                    Text(title, style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Text(title, style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                if (intro != null) {
                    Text(intro, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (items.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Space4)) {
                        items.forEach { item ->
                            Text("• $item", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                if (consequenceIntro != null) {
                    Text(consequenceIntro, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (consequences.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Space4)) {
                        consequences.forEach { consequence ->
                            Text("• $consequence", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                Text(warning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                extraContent?.invoke()
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
