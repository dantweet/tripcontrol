package com.dantweet.loungeflightcontrol.ui.screens.people

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.repository.PersonSaveResult
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.PersonAvatar
import com.dantweet.loungeflightcontrol.ui.components.personDisplayName
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.settings.GroupedCard
import com.dantweet.loungeflightcontrol.ui.screens.settings.RowItem
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.SquareIcon36

/** Alvo do formulário de nome: nova pessoa (id nulo) ou edição de uma existente. */
private data class PersonFormTarget(val id: String?, val initialName: String)

@Composable
fun PeopleScreen(
    onBack: () -> Unit,
    viewModel: PeopleViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var formTarget by remember { mutableStateOf<PersonFormTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<PersonEntity?>(null) }
    var inactivateTarget by remember { mutableStateOf<PersonEntity?>(null) }
    var inactiveExpanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.people_title), onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = Space40)
        ) {
            OverlineLabel(
                text = stringResource(R.string.people_section_active),
                modifier = Modifier.padding(start = Space20, end = Space20, top = Space8, bottom = Space4)
            )
            GroupedCard {
                state.owner?.let { owner ->
                    OwnerRow(owner)
                    HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                }
                state.active.forEach { item ->
                    PersonRow(
                        item = item,
                        onEdit = { formTarget = PersonFormTarget(item.person.id, item.person.name) },
                        onToggleActive = { inactivateTarget = item.person },
                        onDelete = { deleteTarget = item.person }
                    )
                    HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                }
                RowItem(
                    icon = AppIcons.Add,
                    label = stringResource(R.string.people_add),
                    onClick = { formTarget = PersonFormTarget(null, "") }
                )
            }

            if (state.inactive.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { inactiveExpanded = !inactiveExpanded }
                        )
                        .padding(start = Space20, end = Space20, top = Space12, bottom = Space4),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OverlineLabel(
                        text = stringResource(R.string.people_section_inactive, state.inactive.size),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (inactiveExpanded) AppIcons.ChevronUp else AppIcons.ChevronDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(Icon18)
                    )
                }
                if (inactiveExpanded) {
                    GroupedCard {
                        state.inactive.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                            PersonRow(
                                item = item,
                                onEdit = { formTarget = PersonFormTarget(item.person.id, item.person.name) },
                                onToggleActive = { viewModel.setActive(item.person.id, true) },
                                onDelete = { deleteTarget = item.person }
                            )
                        }
                    }
                }
            }
        }
    }

    formTarget?.let { target ->
        PersonFormDialog(
            target = target,
            onDismiss = { formTarget = null },
            onSave = { name, onResult -> viewModel.save(target.id, name, onResult) },
            onSaved = { formTarget = null }
        )
    }

    inactivateTarget?.let { person ->
        AlertDialog(
            onDismissRequest = { inactivateTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.people_inactivate_title), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    stringResource(R.string.people_inactivate_message, person.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setActive(person.id, false)
                    inactivateTarget = null
                }) { Text(stringResource(R.string.people_inactivate_confirm), color = MaterialTheme.colorScheme.primary) }
            },
            dismissButton = {
                TextButton(onClick = { inactivateTarget = null }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    deleteTarget?.let { person ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.people_delete_title), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    stringResource(R.string.people_delete_message, person.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(person.id)
                    deleteTarget = null
                }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun OwnerRow(owner: PersonEntity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space14, vertical = Space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space12)
    ) {
        PersonAvatar(owner)
        Column(modifier = Modifier.weight(1f)) {
            Text(personDisplayName(owner), style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
            Text(
                stringResource(R.string.people_owner_hint),
                style = AppTextStyles.settingsSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space2)
            )
        }
    }
}

@Composable
private fun PersonRow(
    item: PersonWithTrips,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    val person = item.person
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space14, vertical = Space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space12)
    ) {
        PersonAvatar(person)
        Column(modifier = Modifier.weight(1f)) {
            Text(person.name, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = when {
                    item.counts.linkedTrips == 0 -> stringResource(R.string.people_trips_none)
                    item.counts.completedTrips == item.counts.linkedTrips ->
                        pluralStringResource(R.plurals.profile_plural_trips, item.counts.linkedTrips, item.counts.linkedTrips)
                    // Há viagens ainda não concluídas: mostra o total vinculado e, ao lado, as concluídas
                    // — esse segundo número é exatamente o que o Perfil do Viajante conta.
                    else -> stringResource(
                        R.string.people_trips_with_completed,
                        pluralStringResource(R.plurals.profile_plural_trips, item.counts.linkedTrips, item.counts.linkedTrips),
                        pluralStringResource(R.plurals.people_plural_trips_completed, item.counts.completedTrips, item.counts.completedTrips)
                    )
                },
                style = AppTextStyles.settingsSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space2)
            )
        }
        RowIconButton(AppIcons.Edit, stringResource(R.string.people_action_edit), MaterialTheme.colorScheme.primary, onEdit)
        if (person.isActive) {
            RowIconButton(AppIcons.VisibilityOff, stringResource(R.string.people_action_inactivate), MaterialTheme.colorScheme.onSurfaceVariant, onToggleActive)
        } else {
            RowIconButton(AppIcons.Restore, stringResource(R.string.people_action_reactivate), MaterialTheme.colorScheme.primary, onToggleActive)
        }
        // Exclusão definitiva só existe para quem nunca participou de uma viagem — com
        // histórico a pessoa só pode ser inativada (a guarda também está no DAO).
        if (item.counts.linkedTrips == 0) {
            RowIconButton(AppIcons.Delete, stringResource(R.string.people_action_delete), MaterialTheme.colorScheme.error, onDelete)
        }
    }
}

@Composable
private fun RowIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(SquareIcon36)
            .clip(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(Icon18))
    }
}

@Composable
private fun PersonFormDialog(
    target: PersonFormTarget,
    onDismiss: () -> Unit,
    onSave: (String, (PersonSaveResult) -> Unit) -> Unit,
    onSaved: () -> Unit
) {
    var name by remember { mutableStateOf(target.initialName) }
    var error by remember { mutableStateOf<PersonSaveResult?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                stringResource(if (target.id == null) R.string.people_form_title_add else R.string.people_form_title_edit),
                style = AppTextStyles.sheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                AppTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = stringResource(R.string.label_name),
                    placeholder = stringResource(R.string.people_form_name_placeholder),
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                )
                PersonErrorText(error)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(name) { result ->
                        if (result is PersonSaveResult.Success) onSaved() else error = result
                    }
                },
                enabled = name.isNotBlank()
            ) { Text(stringResource(R.string.action_save), color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
internal fun PersonErrorText(error: PersonSaveResult?) {
    val messageRes = when (error) {
        PersonSaveResult.BlankName -> R.string.people_error_blank
        PersonSaveResult.DuplicateName -> R.string.people_error_duplicate
        PersonSaveResult.OwnerName -> R.string.people_error_owner
        else -> null
    } ?: return
    Text(
        text = stringResource(messageRes),
        style = AppTextStyles.city,
        color = MaterialTheme.colorScheme.error
    )
}
