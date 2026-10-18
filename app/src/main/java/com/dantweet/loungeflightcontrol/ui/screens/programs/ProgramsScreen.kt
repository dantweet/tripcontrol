package com.dantweet.loungeflightcontrol.ui.screens.programs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.db.SeedData
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.ui.components.AppDeleteDialog
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ProgramDotSize
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.ShapeSM
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space6
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space40

@Composable
fun ProgramsScreen(
    onBack: () -> Unit,
    viewModel: ProgramsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ProgramEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<ProgramEntity?>(null) }
    var blockedTarget by remember { mutableStateOf<ProgramEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(title = stringResource(R.string.programs_title), onBack = onBack) {
            Box(
                modifier = Modifier
                    .size(Icon40)
                    .clip(CircleShape)
                    .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            editing = null
                            showForm = true
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = stringResource(R.string.programs_new),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Icon20)
                )
            }
        }

        if (state.programs.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(Space40),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = AppIcons.ConfirmationNumber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(Icon40)
                )
                Text(
                    text = stringResource(R.string.programs_none),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Space12)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space40),
                verticalArrangement = Arrangement.spacedBy(Space10)
            ) {
                items(state.programs, key = { it.id }) { program ->
                    ProgramRow(
                        program = program,
                        isDefault = program.id in SeedData.DEFAULT_PROGRAM_IDS,
                        onEdit = {
                            editing = program
                            showForm = true
                        },
                        onDelete = { deleteTarget = program }
                    )
                }
            }
        }
    }

    if (showForm) {
        ProgramFormDialog(
            existing = editing,
            isDefault = editing?.id?.let { it in SeedData.DEFAULT_PROGRAM_IDS } ?: false,
            onDismiss = { showForm = false },
            onSave = { name, shortName, obs ->
                viewModel.save(editing, name, shortName, obs)
                showForm = false
            }
        )
    }

    deleteTarget?.let { target ->
        AppDeleteDialog(
            title = stringResource(R.string.programs_delete_title),
            subtitle = target.name,
            consequences = listOf(stringResource(R.string.programs_delete_consequence_no_lounges)),
            onConfirm = {
                val program = target
                deleteTarget = null
                viewModel.delete(program) { deleted ->
                    if (!deleted) blockedTarget = program
                }
            },
            onDismiss = { deleteTarget = null }
        )
    }

    blockedTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { blockedTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.programs_cannot_delete_title), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    stringResource(R.string.programs_cannot_delete_body, target.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { blockedTarget = null }) {
                    Text(stringResource(R.string.action_understood), color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
}

@Composable
private fun ProgramRow(
    program: ProgramEntity,
    isDefault: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onEdit
            )
            .padding(horizontal = Space14, vertical = Space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space12)
    ) {
        Box(
            modifier = Modifier
                .size(ProgramDotSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = program.name, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
            Text(text = program.shortName, style = AppTextStyles.settingsSub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Space2))
        }
        Box(
            modifier = Modifier
                .clip(ShapeSM)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onEdit
                )
                .padding(Space6),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = AppIcons.Edit, contentDescription = stringResource(R.string.action_edit), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
        }
        if (!isDefault) {
            Box(
                modifier = Modifier
                    .clip(ShapeSM)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDelete
                    )
                    .padding(Space6),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = AppIcons.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(Icon18))
            }
        }
    }
}

private fun initials(value: String): String =
    value.trim().split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(3)
        .joinToString("") { it.first().uppercaseChar().toString() }

@Composable
private fun ProgramFormDialog(
    existing: ProgramEntity?,
    isDefault: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var shortName by remember { mutableStateOf(existing?.shortName ?: "") }
    var obs by remember { mutableStateOf(existing?.observacoes ?: "") }
    var siglaEdited by remember { mutableStateOf(existing != null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (existing == null) stringResource(R.string.programs_form_new_title) else stringResource(R.string.programs_form_edit_title),
                style = AppTextStyles.sheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space12)) {
                AppTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (!siglaEdited) shortName = initials(it)
                    },
                    label = stringResource(R.string.label_name),
                    placeholder = "Ex.: Priority Pass",
                    enabled = !isDefault
                )
                AppTextField(
                    value = shortName,
                    onValueChange = {
                        shortName = it
                        siglaEdited = true
                    },
                    label = stringResource(R.string.programs_acronym_label),
                    placeholder = "PP",
                    enabled = !isDefault
                )
                AppTextField(
                    value = obs,
                    onValueChange = { obs = it },
                    label = stringResource(R.string.label_notes),
                    placeholder = stringResource(R.string.label_optional),
                    imeAction = ImeAction.Done,
                    singleLine = false
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && shortName.isNotBlank(),
                onClick = { onSave(name, shortName, obs) }
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    color = if (name.isNotBlank() && shortName.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
