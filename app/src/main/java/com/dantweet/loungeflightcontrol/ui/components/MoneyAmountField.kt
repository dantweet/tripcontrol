package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.ShapeS
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8

/**
 * AJUSTE (Valor Pago em Hospedagem/Aluguel de Carro/Outro Transporte + Valor
 * pago em dinheiro do Voo): mesmo componente financeiro já usado em
 * "Adicionar despesa" (antigo `AmountField` privado de ExpenseFormScreen),
 * apenas movido para cá e com o rótulo parametrizável — formatação, símbolo
 * de moeda, seleção de moeda e comportamento de entrada idênticos em todo o
 * app; nenhuma lógica nova.
 */
@Composable
fun MoneyAmountField(
    rawText: String,
    currency: ExpenseCurrency,
    onAmountChange: (String) -> Unit,
    onCurrencySelected: (ExpenseCurrency) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "0,00",
    // AJUSTE (nivelamento de altura — Novo Voo/Editar Voo): opt-in, default
    // false preserva o comportamento de todo outro call-site (Hospedagem,
    // Aluguel de Carro, Transporte) — só repassa para AppTextField.fillHeight.
    fillHeight: Boolean = false
) {
    var showCurrencyMenu by remember { mutableStateOf(false) }
    AppTextField(
        value = rawText,
        onValueChange = onAmountChange,
        label = label,
        placeholder = placeholder,
        keyboardType = KeyboardType.Decimal,
        modifier = modifier,
        fillHeight = fillHeight,
        prefix = {
            Box(modifier = Modifier.padding(end = Space4)) {
                // AJUSTE (redesign Novo Voo/Editar Voo — badge de moeda): mesmo
                // texto/clique/seleção de sempre, só com o pequeno "chip" de
                // fundo (Surface3 + radius 8dp) do protótipo em vez de texto
                // solto — ver "Flight Form - Handoff para Claude Code.md" seção 2,
                // item Valor Pago. Reaproveitado por todo call-site de
                // MoneyAmountField (Voo, Hospedagem, Aluguel de Carro, Transporte).
                Text(
                    text = currency.symbol,
                    style = AppTextStyles.tripBadge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(ShapeS)
                        .background(AppTheme.colors.surface3)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showCurrencyMenu = true }
                        )
                        .padding(horizontal = Space8, vertical = Space4)
                )
                DropdownMenu(expanded = showCurrencyMenu, onDismissRequest = { showCurrencyMenu = false }) {
                    ExpenseCurrency.entries.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    option.symbol,
                                    color = if (option == currency) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                onCurrencySelected(option)
                                showCurrencyMenu = false
                            }
                        )
                    }
                }
            }
        }
    )
}
