package com.dantweet.loungeflightcontrol.ui.screens.batch_settle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.usecase.PendingSettlementGroup
import com.dantweet.loungeflightcontrol.domain.util.MoneyFormatter
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space40

/**
 * AJUSTE (Quitar Despesas em Lote): mesma identidade visual premium/dark da
 * tela "Resumo das Despesas" — um card por agrupamento devedor+credor+moeda,
 * com um botão "Marcar como pago" que quita SOMENTE aquele agrupamento.
 * Totalmente rolável, com padding de navigationBars para nenhum conteúdo
 * ficar escondido atrás da barra de navegação do Android.
 */
@Composable
fun BatchSettleScreen(
    onBack: () -> Unit,
    viewModel: BatchSettleViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.batch_settle_title), onBack = onBack)

        if (!state.loaded) {
            return@Column
        }

        if (state.groups.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(Space40),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.batch_settle_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Column
        }

        val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space40 + navBarPadding),
            verticalArrangement = Arrangement.spacedBy(Space12)
        ) {
            items(
                state.groups,
                key = { "${it.debtorId}-${it.creditorId}-${it.currencyCode}" }
            ) { group ->
                PendingSettlementCard(group = group, onMarkPaid = { viewModel.markGroupPaid(group) })
            }
        }
    }
}

@Composable
private fun PendingSettlementCard(group: PendingSettlementGroup, onMarkPaid: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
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
                Icon(imageVector = AppIcons.Money, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon20))
            }
            Text(
                text = stringResource(
                    R.string.batch_settle_owes,
                    group.debtorName,
                    MoneyFormatter.format(group.totalMinor, ExpenseCurrency.fromCode(group.currencyCode)),
                    group.creditorName
                ),
                style = AppTextStyles.historyName,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
        SecondaryButton(
            text = stringResource(R.string.settlement_mark_paid),
            onClick = onMarkPaid,
            compact = true
        )
    }
}
