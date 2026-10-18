package com.dantweet.loungeflightcontrol.ui.screens.travel_guide

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideCategory
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.domain.util.formatPhoneForDisplay
import com.dantweet.loungeflightcontrol.domain.util.phoneAsYouType
import com.dantweet.loungeflightcontrol.ui.components.AppChip
import com.dantweet.loungeflightcontrol.ui.components.AppChipVariant
import com.dantweet.loungeflightcontrol.ui.components.AppDeleteDialog
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.FormLabel
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.ShapeL
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.SquareIcon36

/**
 * Cria/edita/exclui um registro do Guia de viagem — mesmo esqueleto de tela
 * completa (AppTopBar + conteúdo rolável + rodapé fixo) já usado em
 * ExpenseFormScreen/CardEditScreen.
 *
 * AJUSTE (visualização/edição): um registro já existente abre em modo
 * somente leitura ([TravelGuideEntryFormMode.VIEW]) — só entra em edição ao
 * tocar "Editar". Um registro novo continua indo direto para o formulário de
 * edição, como sempre foi.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TravelGuideEntryFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: TravelGuideEntryFormViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(
            title = if (state.isEditing) {
                stringResource(R.string.travel_guide_title)
            } else {
                stringResource(R.string.travel_guide_add)
            },
            onBack = onBack
        )

        if (state.mode == TravelGuideEntryFormMode.VIEW) {
            TravelGuideEntryViewContent(state = state, modifier = Modifier.weight(1f))
        } else {
            TravelGuideEntryEditContent(state = state, viewModel = viewModel, modifier = Modifier.weight(1f))
        }

        Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space16, vertical = Space12)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(Space8)
            ) {
                if (state.mode == TravelGuideEntryFormMode.VIEW) {
                    PrimaryButton(
                        text = stringResource(R.string.action_edit),
                        onClick = viewModel::enterEditMode
                    )
                    SecondaryButton(
                        text = stringResource(R.string.action_delete),
                        onClick = { showDeleteConfirm = true }
                    )
                } else {
                    PrimaryButton(
                        text = stringResource(R.string.action_save),
                        onClick = {
                            if (state.canSave) viewModel.save(onSaved) else viewModel.markSaveAttempted()
                        },
                        enabled = state.canSave
                    )
                    if (state.isEditing) {
                        SecondaryButton(
                            text = stringResource(R.string.action_delete),
                            onClick = { showDeleteConfirm = true }
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AppDeleteDialog(
            title = stringResource(R.string.travel_guide_delete_confirm_title),
            intro = stringResource(R.string.travel_guide_delete_confirm_body),
            onConfirm = {
                showDeleteConfirm = false
                viewModel.delete(onDeleted)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TravelGuideEntryEditContent(
    state: TravelGuideEntryFormUiState,
    viewModel: TravelGuideEntryFormViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = Space16, vertical = Space16),
        verticalArrangement = Arrangement.spacedBy(Space16)
    ) {
        AppTextField(
            value = state.name,
            onValueChange = viewModel::setName,
            label = stringResource(R.string.travel_guide_field_name),
            capitalization = KeyboardCapitalization.Words
        )
        if (state.saveAttempted && !state.canSave) {
            ErrorText(stringResource(R.string.travel_guide_error_name_required))
        }

        Column {
            FormLabel(stringResource(R.string.travel_guide_field_category))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space8), verticalArrangement = Arrangement.spacedBy(Space8)) {
                TravelGuideCategory.entries.forEach { option ->
                    AppChip(
                        label = stringResource(option.labelResId),
                        selected = state.category == option.name,
                        onClick = { viewModel.setCategory(if (state.category == option.name) null else option.name) },
                        variant = AppChipVariant.Outlined
                    )
                }
            }
        }

        AppTextField(
            value = state.address,
            onValueChange = viewModel::setAddress,
            label = stringResource(R.string.travel_guide_field_address),
            placeholder = stringResource(R.string.label_optional),
            capitalization = KeyboardCapitalization.Sentences
        )

        // AJUSTE (Guia de Viagem por cidade / Guia contextual à viagem): a
        // cidade é a identidade do Guia inteiro. Quando já chega fixada
        // (Guia global de uma cidade, ou edição de um registro existente),
        // mostra somente leitura como antes. Quando o registro é novo e foi
        // aberto a partir da tela contextual de uma viagem (cityCandidates
        // não vazio), apresenta as cidades cadastradas naquela viagem para
        // escolha — mesmo padrão visual de Categoria (FlowRow de AppChip).
        if (state.cityCandidates.isNotEmpty()) {
            Column {
                FormLabel(stringResource(R.string.travel_guide_field_city))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space8), verticalArrangement = Arrangement.spacedBy(Space8)) {
                    state.cityCandidates.forEach { candidate ->
                        AppChip(
                            label = candidate.display,
                            selected = state.cityName == candidate.city && state.cityState == candidate.state,
                            onClick = { viewModel.selectCity(candidate) },
                            variant = AppChipVariant.Outlined
                        )
                    }
                }
                if (state.saveAttempted && state.cityName.isBlank()) {
                    ErrorText(stringResource(R.string.travel_guide_error_city_required))
                }
            }
        } else {
            Column {
                FormLabel(stringResource(R.string.travel_guide_field_city))
                Text(
                    text = formatCityStateCountry(state.cityName, state.cityState, state.cityCountryName),
                    style = AppTextStyles.settingsLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AppTextField(
            value = state.contact,
            onValueChange = viewModel::setContact,
            label = stringResource(R.string.travel_guide_field_contact),
            placeholder = stringResource(R.string.label_optional),
            capitalization = KeyboardCapitalization.Sentences
        )

        // AJUSTE (DDI só ao focar o campo Telefone): o campo começa vazio — o
        // DDI só é preenchido quando o campo ganha foco pela primeira vez (ver
        // ViewModel.onPhoneFieldFocused()), nunca ao simplesmente abrir a tela.
        // initialCursorAtEnd então posiciona o cursor logo após o DDI recém
        // preenchido; visualTransformation aplica a máscara em tempo real via
        // libphonenumber, adaptando-se ao DDI conforme o usuário digita.
        AppTextField(
            value = state.phone,
            onValueChange = viewModel::setPhone,
            label = stringResource(R.string.travel_guide_field_phone),
            placeholder = stringResource(R.string.label_optional),
            keyboardType = KeyboardType.Phone,
            initialCursorAtEnd = true,
            visualTransformation = PhoneAsYouTypeVisualTransformation,
            textFieldModifier = Modifier.onFocusChanged { focusState ->
                if (focusState.isFocused) viewModel.onPhoneFieldFocused()
            }
        )

        AppTextField(
            value = state.notes,
            onValueChange = viewModel::setNotes,
            label = stringResource(R.string.travel_guide_field_notes),
            placeholder = stringResource(R.string.label_optional),
            imeAction = ImeAction.Done,
            singleLine = false
        )
    }
}

/**
 * AJUSTE (copiar informações): Nome, Telefone e Endereço copiam o valor para
 * a área de transferência ao serem tocados — mesmo mecanismo já usado para
 * copiar o localizador de voo (LocalClipboardManager + Toast). Contato
 * nunca recebe essa ação, por especificação.
 */
/**
 * AJUSTE (visual da tela de visualização): reaproveita o padrão de card
 * premium/dark já usado no app (surface1 + ShapeL + BorderThin, como em
 * LoungeCard/TravelGuideEntryCard) e o badge circular de ícone do
 * RowItem de SettingsScreen, em vez da lista simples de texto anterior.
 */
@Composable
private fun TravelGuideEntryViewContent(state: TravelGuideEntryFormUiState, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val copiedMessage = stringResource(R.string.travel_guide_field_copied)

    // AJUSTE (confirmação de cópia duplicada): a partir do Android 13 (API 33)
    // o próprio sistema já mostra sua própria confirmação visual sempre que
    // um app grava na área de transferência — não existe API pública para
    // suprimir essa confirmação nativa (por design, ver documentação do
    // Android sobre acesso à área de transferência). A recomendação oficial
    // do próprio Android nesse cenário é a app não duplicar com a sua
    // própria: por isso o Toast "Copiado." deste app só aparece em versões
    // anteriores (API < 33), onde o sistema não mostra nada por conta própria.
    fun copy(value: String) {
        clipboard.setText(AnnotatedString(value))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    // AJUSTE (Endereço abre mapas): mecanismo padrão do Android (Intent
    // implícito ACTION_VIEW com URI geo:) — o próprio Android decide qual
    // app de mapas abrir, sem seletor próprio do Trip Control e sem forçar
    // o Google Maps. Mesmo padrão de Intent implícito já usado no check-in
    // de companhia aérea (FlightCards.kt).
    fun openAddressInMaps(address: String) {
        val query = listOfNotNull(address, state.cityName.takeIf { it.isNotBlank() }, state.cityState)
            .joinToString(", ")
        val uri = Uri.parse("geo:0,0?q=" + Uri.encode(query))
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
    }

    val categoryLabel = state.category
        ?.let { raw -> TravelGuideCategory.entries.firstOrNull { it.name == raw } }
        ?.let { stringResource(it.labelResId) }

    val fields = buildList {
        if (state.address.isNotBlank()) {
            add(ViewFieldData(AppIcons.LocationOn, stringResource(R.string.travel_guide_field_address), state.address) { openAddressInMaps(state.address) })
        }
        // AJUSTE (Guia de Viagem por cidade): a cidade agora é a identidade do
        // Guia inteiro (herdada, nunca escolhida por registro) — mostrada aqui
        // somente leitura, sem ação de cópia/edição própria.
        add(ViewFieldData(AppIcons.Explore, stringResource(R.string.travel_guide_field_city), formatCityStateCountry(state.cityName, state.cityState, state.cityCountryName), null))
        if (state.contact.isNotBlank()) {
            add(ViewFieldData(AppIcons.Person, stringResource(R.string.travel_guide_field_contact), state.contact, null))
        }
        if (state.phone.isNotBlank()) {
            // AJUSTE (Telefone): exibido formatado para leitura — o valor persistido
            // continua sem máscara (ver TravelGuideEntryFormViewModel.save()).
            val phoneDisplay = formatPhoneForDisplay(state.phone)
            add(ViewFieldData(AppIcons.Phone, stringResource(R.string.travel_guide_field_phone), phoneDisplay) { copy(phoneDisplay) })
        }
        if (state.notes.isNotBlank()) {
            add(ViewFieldData(AppIcons.Notes, stringResource(R.string.travel_guide_field_notes), state.notes, null))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space16, vertical = Space16),
        verticalArrangement = Arrangement.spacedBy(Space16)
    ) {
        // Card de cabeçalho — nome (copiável) + categoria.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ShapeL)
                .background(AppTheme.colors.surface1)
                .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeL)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { copy(state.name) }
                )
                .padding(Space16),
            verticalArrangement = Arrangement.spacedBy(Space4)
        ) {
            Text(
                text = state.name,
                style = AppTextStyles.historyName,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (categoryLabel != null) {
                Text(categoryLabel, style = AppTextStyles.historyMeta, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Card de detalhes — uma linha por campo preenchido, com ícone e divisórias.
        if (fields.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeL)
                    .background(AppTheme.colors.surface1)
                    .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeL)
            ) {
                fields.forEachIndexed { index, field ->
                    ViewFieldRow(field)
                    if (index != fields.lastIndex) {
                        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

private data class ViewFieldData(
    val icon: ImageVector,
    val label: String,
    val value: String,
    val onClick: (() -> Unit)? = null
)

@Composable
private fun ViewFieldRow(field: ViewFieldData) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (field.onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = field.onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = Space16, vertical = Space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space12)
    ) {
        Box(
            modifier = Modifier
                .size(SquareIcon36)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = field.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space4)) {
            FormLabel(field.label)
            Text(field.value, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

/** AJUSTE (máscara durante a digitação): aplica [phoneAsYouType] como
 *  VisualTransformation — o cursor sempre vai para o fim do texto formatado
 *  (simplificação comum para máscaras "as you type", já que a formatação só
 *  adiciona separadores, nunca reordena dígitos). */
private object PhoneAsYouTypeVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val formatted = phoneAsYouType(text.text)
        return TransformedText(
            AnnotatedString(formatted),
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int) = formatted.length
                override fun transformedToOriginal(offset: Int) = text.text.length
            }
        )
    }
}
