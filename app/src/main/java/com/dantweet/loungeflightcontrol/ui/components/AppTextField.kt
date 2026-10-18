package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space6
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space14

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    prefix: @Composable (() -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    // AJUSTE 1: opt-in only — every existing call site keeps its current
    // behavior untouched (default false/empty). Additive params so the
    // "Anotações do Usuário"/"Como Chegar" direct-edit flow can place the
    // cursor at the end of existing text and attach a FocusRequester to the
    // real text input node, without touching any other field in the app.
    initialCursorAtEnd: Boolean = false,
    textFieldModifier: Modifier = Modifier,
    // AJUSTE (Telefone — máscara durante a digitação): opt-in, default
    // VisualTransformation.None preserva o comportamento de todo outro
    // campo do app — só o Telefone do Guia de Viagem passa uma real.
    visualTransformation: VisualTransformation = VisualTransformation.None,
    // AJUSTE (nivelamento de altura — Novo Voo/Editar Voo): opt-in, default
    // false preserva o comportamento de todo outro call-site do app. Quando
    // true, a caixa (borda/fundo) interna ganha `Modifier.weight(1f)` para
    // crescer e preencher a altura do `Column` externo — só funciona (e só é
    // passado) quando o caller também aplica `.fillMaxHeight()` no `modifier`
    // deste componente dentro de um `Row` com `.height(IntrinsicSize.Max)`.
    fillHeight: Boolean = false
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Space6)) {
        Text(
            text = label,
            style = AppTextStyles.fieldLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (fillHeight) it.weight(1f) else it }
                .clip(ShapeM)
                .background(if (enabled) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                .border(BorderThin, if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant, ShapeM)
                .padding(horizontal = Space14, vertical = Space12),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (prefix != null) {
                prefix()
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (initialCursorAtEnd) {
                    // TextFieldValue overload: lets us seed the cursor at the end of
                    // the existing text on first composition instead of Compose's
                    // default TextRange.Zero (start) for the plain-String overload
                    // below — this is the entire fix for AJUSTE 1's "cursor no
                    // início" bug. Kept as a separate branch so the default (value:
                    // String) path other callers use is never touched.
                    var textFieldValue by remember {
                        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
                    }
                    if (textFieldValue.text != value) {
                        textFieldValue = textFieldValue.copy(text = value, selection = TextRange(value.length))
                    }
                    BasicTextField(
                        value = textFieldValue,
                        onValueChange = { newValue ->
                            textFieldValue = newValue
                            if (newValue.text != value) onValueChange(newValue.text)
                        },
                        enabled = enabled,
                        singleLine = singleLine,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, capitalization = capitalization, imeAction = imeAction),
                        visualTransformation = visualTransformation,
                        modifier = Modifier.fillMaxWidth().then(textFieldModifier)
                    )
                } else {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        singleLine = singleLine,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, capitalization = capitalization, imeAction = imeAction),
                        visualTransformation = visualTransformation,
                        modifier = Modifier.fillMaxWidth().then(textFieldModifier)
                    )
                }
            }
        }
    }
}
