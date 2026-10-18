package com.dantweet.loungeflightcontrol.ui.screens.expense_detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.util.MoneyFormatter
import com.dantweet.loungeflightcontrol.ui.components.AppChip
import com.dantweet.loungeflightcontrol.ui.components.AppChipVariant
import com.dantweet.loungeflightcontrol.ui.components.AppDeleteDialog
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.FormLabel
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.Space8

/**
 * AJUSTE (redesign da tela de detalhe da despesa): identidade visual
 * premium consistente com o resto do app (cards em `AppTheme.colors.surface1`,
 * bordas discretas, cantos arredondados) — Editar/Excluir migraram para o
 * cabeçalho (não competem mais com o conteúdo principal), e o conteúdo é
 * totalmente rolável (`verticalScroll` + `navigationBarsPadding`), então
 * nenhum participante fica escondido atrás da barra de navegação do Android
 * mesmo com muitos participantes.
 */
@Composable
fun ExpenseDetailScreen(
    onBack: () -> Unit,
    onEdit: (String, String) -> Unit,
    onDeleted: () -> Unit,
    viewModel: ExpenseDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val expense = state.expense

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(title = stringResource(R.string.expense_detail_title), onBack = onBack) {
            if (expense != null) {
                HeaderIcon(icon = AppIcons.Edit, contentDescription = stringResource(R.string.expense_edit)) {
                    onEdit(viewModel.travelId, expense.id)
                }
                HeaderIcon(
                    icon = AppIcons.Delete,
                    contentDescription = stringResource(R.string.expense_delete),
                    tint = MaterialTheme.colorScheme.error
                ) {
                    showDeleteConfirm = true
                }
            }
        }

        if (expense != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Space16)
                    .navigationBarsPadding()
                    .padding(bottom = Space40),
                verticalArrangement = Arrangement.spacedBy(Space16)
            ) {
                // CARD PRINCIPAL — descrição, valor total, data.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ShapeM)
                        .background(AppTheme.colors.surface1)
                        .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
                        .padding(Space16),
                    verticalArrangement = Arrangement.spacedBy(Space4)
                ) {
                    Text(expense.description, style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        MoneyFormatter.format(expense.amountMinor, ExpenseCurrency.fromCode(expense.currency)),
                        style = AppTextStyles.sheetTitle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(formatDateDisplay(expense.date), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // SEÇÃO DO PAGADOR
                Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                    FormLabel(stringResource(R.string.expense_detail_paid_by))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space8)) {
                        Icon(imageVector = AppIcons.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
                        Text(expense.paidByName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                // SEÇÃO DO RATEIO
                Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                    FormLabel(stringResource(R.string.expense_detail_split_between))
                    Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                        state.shares.forEach { share ->
                            // AJUSTE (regra do pagador): a parcela do próprio pagador é
                            // sempre exibida como Paga (mesmo em despesas antigas salvas
                            // antes desta regra existir) e nunca oferece "Marcar como
                            // pago" — ele já pagou a despesa inteira.
                            val isPayerShare = share.participantId == expense.paidByParticipantId
                            ParticipantShareRow(
                                share = share,
                                currency = ExpenseCurrency.fromCode(expense.currency),
                                isPayerShare = isPayerShare,
                                onToggle = { viewModel.toggleSharePaid(share) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AppDeleteDialog(
            title = stringResource(R.string.expense_delete_confirm_title),
            intro = stringResource(R.string.expense_delete_confirm_body),
            onConfirm = {
                showDeleteConfirm = false
                viewModel.delete(onDeleted)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun HeaderIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(Icon40)
            .clip(CircleShape)
            .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(Icon20))
    }
}

/**
 * AJUSTE (layout único Pago/Pendente): pagador, participante pago e
 * participante pendente usam exatamente a mesma estrutura de 2 linhas —
 * [ícone + nome] + [controle de status] na primeira linha, valor na segunda.
 * O controle de status ocupa sempre o mesmo lugar: texto estático "Pago" para
 * o pagador (nunca reversível), ou o AppChip "Pago"/"Marcar como pago" para os
 * demais (sempre reversível) — nunca as duas indicações ao mesmo tempo, e
 * nunca uma terceira linha só para o botão.
 */
@Composable
private fun ParticipantShareRow(
    share: ExpenseShareEntity,
    currency: ExpenseCurrency,
    isPayerShare: Boolean,
    onToggle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .padding(Space16),
        verticalArrangement = Arrangement.spacedBy(Space2)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space8)
            ) {
                Icon(imageVector = AppIcons.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Icon18))
                Text(
                    share.participantName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            if (isPayerShare) {
                Text(stringResource(R.string.settlement_paid), style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.primary)
            } else {
                AppChip(
                    label = stringResource(if (share.isPaid) R.string.settlement_paid else R.string.settlement_mark_paid),
                    selected = share.isPaid,
                    onClick = onToggle,
                    variant = AppChipVariant.Outlined
                )
            }
        }
        Text(
            MoneyFormatter.format(share.amountMinor, currency),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = Space16 + Icon18)
        )
    }
}
