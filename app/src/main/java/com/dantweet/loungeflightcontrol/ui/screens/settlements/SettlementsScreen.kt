package com.dantweet.loungeflightcontrol.ui.screens.settlements

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.usecase.ParticipantSummary
import com.dantweet.loungeflightcontrol.domain.util.MoneyFormatter
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.Space8

/**
 * AJUSTE (substituição de "Acertos" por "Resumo"): tela puramente informativa
 * — "quanto de cada despesa da viagem compete a cada participante", um card
 * por participante da viagem (nunca um por despesa), somando TODAS as
 * parcelas (pagas ou não — `isPaid` é ignorado por completo). Sem "marcar
 * como pago", sem saldo devedor, sem cálculo líquido: só o rateio bruto,
 * exatamente como já gravado em `ExpenseShareEntity`. Tocar num card expande,
 * mostrando as despesas que compõem aquele total, moeda a moeda.
 */
@Composable
fun SettlementsScreen(
    onBack: () -> Unit,
    viewModel: SettlementsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.settlements_title), onBack = onBack)

        if (!state.loaded) {
            return@Column
        }

        // AJUSTE (ocultar participantes sem despesas): só apresentação — o
        // cálculo em buildParticipantSummaries continua considerando todos os
        // participantes; aqui só filtramos quem tem total zero em TODAS as
        // moedas antes de renderizar a lista. Não afeta a viagem, o rateio,
        // isPaid nem nenhum outro cálculo.
        val visibleParticipants = state.participants.filter { participant ->
            participant.totalsByCurrency.any { (_, amount) -> amount > 0L }
        }

        if (visibleParticipants.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Space40),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.trip_summary_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Column
        }

        // AJUSTE (rolagem completa / Window Insets): mesmo padrão já usado em
        // "Gerenciar Backups em Nuvem" — soma a altura real da navigation bar
        // do sistema ao padding inferior, para que o último card nunca fique
        // parcialmente encoberto em nenhum aparelho/gesto de navegação.
        val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space40 + navBarPadding),
            verticalArrangement = Arrangement.spacedBy(Space12)
        ) {
            items(visibleParticipants, key = { it.participantId }) { participant ->
                ParticipantSummaryCard(participant = participant)
            }
        }
    }
}

@Composable
private fun ParticipantSummaryCard(participant: ParticipantSummary) {
    var expanded by remember { mutableStateOf(false) }
    val hasDetails = participant.detailsByCurrency.values.any { it.isNotEmpty() }
    val multiCurrency = participant.totalsByCurrency.size > 1

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = hasDetails,
                onClick = { expanded = !expanded }
            )
            .animateContentSize()
            .padding(Space16),
        verticalArrangement = Arrangement.spacedBy(Space12)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space12)) {
            Box(
                modifier = Modifier
                    .size(Icon40)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                // AJUSTE (ícone da tela): AppIcons.Money (cifrão avulso) — associação
                // mais clara com dinheiro/valores do que o ícone anterior. Mesma
                // posição, tamanho, cor de destaque e comportamento.
                Icon(imageVector = AppIcons.Money, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon20))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space2)) {
                if (multiCurrency) {
                    Text(
                        text = stringResource(R.string.trip_summary_participant_spent_header, participant.participantName),
                        style = AppTextStyles.historyName,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    participant.totalsByCurrency.forEach { (code, amount) ->
                        Text(
                            text = MoneyFormatter.format(amount, ExpenseCurrency.fromCode(code)),
                            style = AppTextStyles.sheetTitle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    val (code, amount) = participant.totalsByCurrency.first()
                    Text(
                        text = stringResource(
                            R.string.trip_summary_participant_spent,
                            participant.participantName,
                            MoneyFormatter.format(amount, ExpenseCurrency.fromCode(code))
                        ),
                        style = AppTextStyles.historyName,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (hasDetails) {
                Icon(
                    imageVector = if (expanded) AppIcons.ChevronUp else AppIcons.ChevronDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Icon20)
                )
            }
        }

        if (expanded && hasDetails) {
            HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(Space12)) {
                participant.detailsByCurrency.toSortedMap().forEach { (code, details) ->
                    if (details.isEmpty()) return@forEach
                    val currency = ExpenseCurrency.fromCode(code)
                    Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                        if (multiCurrency) {
                            Text(
                                text = "${stringResource(currency.nameResId)} (${currency.symbol})".uppercase(),
                                style = AppTextStyles.overline,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        details.forEach { detail ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(verticalArrangement = Arrangement.spacedBy(Space2)) {
                                    Text(detail.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(formatDateDisplay(detail.date), style = AppTextStyles.historyMeta, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    MoneyFormatter.format(detail.amountMinor, currency),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.trip_summary_total_label), style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                MoneyFormatter.format(details.sumOf { it.amountMinor }, currency),
                                style = AppTextStyles.settingsLabel,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
