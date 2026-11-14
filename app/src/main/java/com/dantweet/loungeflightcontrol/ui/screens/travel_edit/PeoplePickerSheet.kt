package com.dantweet.loungeflightcontrol.ui.screens.travel_edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.repository.PersonSaveResult
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppSearchBar
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.PersonAvatar
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.components.personDisplayName
import com.dantweet.loungeflightcontrol.ui.screens.people.PersonErrorText
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.DragHandleHeight
import com.dantweet.loungeflightcontrol.ui.theme.DragHandleWidth
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.ShapeXS
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20

/**
 * "Selecionar pessoas" da edição de viagem — folha modal no mesmo padrão de
 * [com.dantweet.loungeflightcontrol.ui.screens.travel_transport.TravelFlightLinkPicker].
 *
 * [people] já vem filtrada pela tela: pessoas ativas + inativas que já estão no
 * rascunho (essas continuam visíveis e marcadas). O proprietário vem marcado e
 * bloqueado. Nada é gravado aqui — [onConfirm] só aplica a seleção ao rascunho.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeoplePickerSheet(
    people: List<PersonEntity>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    onCreate: (String, (PersonSaveResult) -> Unit) -> Unit,
    onManagePeople: (() -> Unit)?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var createError by remember { mutableStateOf<PersonSaveResult?>(null) }

    val visible = remember(people, query) {
        val needle = query.normalizeForSearch()
        people.filter { needle.isBlank() || it.name.normalizeForSearch().contains(needle) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        BackHandler { onDismiss() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Teclado: a folha fica numa janela própria, então o conteúdo precisa abrir espaço para o
                // IME (imePadding antes de navigationBarsPadding, para não somar a barra de navegação duas
                // vezes) e rolar quando a altura restante não comporta o formulário de nova pessoa.
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space16)
        ) {
            Box(
                modifier = Modifier
                    .size(width = DragHandleWidth, height = DragHandleHeight)
                    .clip(ShapeXS)
                    .background(MaterialTheme.colorScheme.outlineVariant)
                    .align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(Space16))
            Text(
                text = stringResource(R.string.people_picker_title),
                style = AppTextStyles.sheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(Space12))
            AppSearchBar(
                query = query,
                onQueryChange = { query = it },
                onClear = { query = "" },
                placeholder = stringResource(R.string.people_picker_search)
            )
            Spacer(Modifier.height(Space8))
            Text(
                text = pluralStringResource(R.plurals.people_picker_selected_count, selectedIds.size, selectedIds.size),
                style = AppTextStyles.settingsSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Space8))

            if (visible.isEmpty()) {
                Text(
                    text = stringResource(R.string.people_picker_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = Space12)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(Space8)
                ) {
                    items(visible, key = { it.id }) { person ->
                        PersonPickRow(
                            person = person,
                            selected = person.id in selectedIds,
                            onClick = { onToggle(person.id) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(Space12))
            if (creating) {
                AppTextField(
                    value = newName,
                    onValueChange = { newName = it; createError = null },
                    label = stringResource(R.string.label_name),
                    placeholder = stringResource(R.string.people_form_name_placeholder),
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                )
                PersonErrorText(createError)
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { creating = false; newName = ""; createError = null }) {
                        Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(
                        enabled = newName.isNotBlank(),
                        onClick = {
                            onCreate(newName) { result ->
                                if (result is PersonSaveResult.Success) {
                                    creating = false
                                    newName = ""
                                    createError = null
                                } else {
                                    createError = result
                                }
                            }
                        }
                    ) { Text(stringResource(R.string.action_save), color = MaterialTheme.colorScheme.primary) }
                }
            } else {
                SecondaryButton(
                    text = stringResource(R.string.people_picker_create),
                    icon = AppIcons.Add,
                    onClick = { creating = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (onManagePeople != null) {
                TextButton(onClick = onManagePeople, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(
                        text = stringResource(R.string.people_picker_manage),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(Space8))
            PrimaryButton(
                text = stringResource(R.string.people_picker_confirm),
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(Space20))
        }
    }
}

@Composable
private fun PersonPickRow(person: PersonEntity, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .clickable(
                enabled = !person.isOwner,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = Space12, vertical = Space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space12)
    ) {
        PersonAvatar(person)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = personDisplayName(person),
                style = AppTextStyles.settingsLabel,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!person.isActive) {
                Text(
                    text = stringResource(R.string.people_picker_inactive_tag),
                    style = AppTextStyles.settingsSub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // Só indicador: o toque na linha inteira é quem alterna; o proprietário fica sempre marcado.
        Checkbox(checked = selected, onCheckedChange = null, enabled = !person.isOwner)
    }
}
