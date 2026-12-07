package com.dantweet.loungeflightcontrol.ui.screens.expenses

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.export.Split2UExportFile
import com.dantweet.loungeflightcontrol.data.export.Split2UExporter
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.usecase.PaymentStatus
import com.dantweet.loungeflightcontrol.domain.util.MoneyFormatter
import com.dantweet.loungeflightcontrol.ui.components.AppChip
import com.dantweet.loungeflightcontrol.ui.components.AppChipVariant
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.formatDateDisplay
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.ErrorContainer
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.ShapeS
import com.dantweet.loungeflightcontrol.ui.theme.SuccessContainer
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.Space8

@Composable
fun ExpensesScreen(
    onBack: () -> Unit,
    onAddExpense: () -> Unit,
    onExpenseClick: (String, String) -> Unit,
    onOpenSettlements: () -> Unit,
    onOpenBatchSettle: () -> Unit,
    viewModel: ExpensesViewModel = hiltViewModel(),
    split2UViewModel: Split2UExportViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val split2UBusy by split2UViewModel.busy.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // AJUSTE (Exportar despesas para o Split2U): arquivo aguardando a escolha
    // "Salvar arquivo" / "Compartilhar" quando o Split2U não está instalado.
    var pendingFallback by remember { mutableStateOf<Split2UExportFile?>(null) }
    var pendingSave by remember { mutableStateOf<Split2UExportFile?>(null) }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(Split2UExporter.MIME_TYPE)
    ) { uri ->
        val file = pendingSave
        pendingSave = null
        if (uri == null || file == null) return@rememberLauncherForActivityResult // usuário cancelou o seletor
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(file.json.toByteArray(Charsets.UTF_8)) }
                ?: error("stream nulo")
        }.isSuccess
        Toast.makeText(
            context,
            if (ok) R.string.split2u_saved else R.string.split2u_save_error,
            Toast.LENGTH_LONG
        ).show()
    }

    LaunchedEffect(split2UViewModel) {
        split2UViewModel.events.collect { event ->
            when (event) {
                is Split2UExportEvent.Deliver -> {
                    // Intent explícito: só o Split2U recebe. Se não estiver instalado
                    // (ou não aceitar o arquivo), cai na reserva — nunca em silêncio.
                    try {
                        context.startActivity(Split2UExporter.buildSplit2UIntent(event.file.uri))
                    } catch (_: ActivityNotFoundException) {
                        pendingFallback = event.file
                    }
                }
                is Split2UExportEvent.Message ->
                    Toast.makeText(context, event.resId, Toast.LENGTH_LONG).show()
            }
        }
    }

    pendingFallback?.let { file ->
        AlertDialog(
            onDismissRequest = { pendingFallback = null },
            title = { Text(stringResource(R.string.split2u_not_installed_title)) },
            text = { Text(stringResource(R.string.split2u_not_installed_message)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingFallback = null
                    pendingSave = file
                    saveLauncher.launch(file.fileName)
                }) { Text(stringResource(R.string.split2u_save_file)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingFallback = null }) { Text(stringResource(R.string.action_cancel)) }
                    val chooserTitle = stringResource(R.string.split2u_share_chooser)
                    TextButton(onClick = {
                        pendingFallback = null
                        runCatching {
                            context.startActivity(Split2UExporter.buildShareIntent(file.uri, chooserTitle))
                        }.onFailure {
                            Toast.makeText(context, R.string.split2u_error_generic, Toast.LENGTH_LONG).show()
                        }
                    }) { Text(stringResource(R.string.split2u_share)) }
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.expenses_title), icon = AppIcons.Payments, onBack = onBack) {
            // AJUSTE 5: ocultar/exibir valores — persisted via UserPreferences
            // (see ExpensesViewModel.toggleValuesHidden), purely visual toggle.
            Box(
                modifier = Modifier
                    .size(Icon40)
                    .clip(CircleShape)
                    .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { viewModel.toggleValuesHidden() }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.valuesHidden) AppIcons.VisibilityOff else AppIcons.Visibility,
                    contentDescription = stringResource(R.string.expenses_toggle_values_visibility),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Icon20)
                )
            }
        }

        val listState = rememberLazyListState()

        // AJUSTE (seletor de ordenação das despesas): puramente de apresentação,
        // sempre visível acima da lista — reaproveita AppChip (já usado para o
        // seletor de direção Ida/Volta em TravelTransportFormSheet), sem criar
        // um novo controle visual.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space16, vertical = Space8),
            horizontalArrangement = Arrangement.spacedBy(Space8)
        ) {
            AppChip(
                label = stringResource(R.string.expenses_sort_recent),
                selected = state.sortMode == ExpenseSortMode.REGISTRATION,
                onClick = { viewModel.setSortMode(ExpenseSortMode.REGISTRATION) },
                variant = AppChipVariant.Outlined
            )
            AppChip(
                label = stringResource(R.string.expenses_sort_alphabetical),
                selected = state.sortMode == ExpenseSortMode.ALPHABETICAL,
                onClick = { viewModel.setSortMode(ExpenseSortMode.ALPHABETICAL) },
                variant = AppChipVariant.Outlined
            )
            // AJUSTE (ordenação por Valor): terceira opção do mesmo seletor —
            // tocar quando não selecionado entra em "maior para menor"
            // (VALUE_DESC); tocar de novo, já selecionado, alterna para "menor
            // para maior" (VALUE_ASC) e vice-versa. AppChip (variante Outlined,
            // já usada pelas duas opções acima) só renderiza texto, então a
            // seta no próprio rótulo indica a direção ativa — sem precisar
            // alterar o componente compartilhado para aceitar ícone aqui.
            val valueSortLabel = when (state.sortMode) {
                ExpenseSortMode.VALUE_DESC -> stringResource(R.string.expenses_sort_value_desc)
                ExpenseSortMode.VALUE_ASC -> stringResource(R.string.expenses_sort_value_asc)
                else -> stringResource(R.string.expenses_sort_value)
            }
            AppChip(
                label = valueSortLabel,
                selected = state.sortMode == ExpenseSortMode.VALUE_DESC || state.sortMode == ExpenseSortMode.VALUE_ASC,
                onClick = {
                    viewModel.setSortMode(
                        when (state.sortMode) {
                            ExpenseSortMode.VALUE_DESC -> ExpenseSortMode.VALUE_ASC
                            ExpenseSortMode.VALUE_ASC -> ExpenseSortMode.VALUE_DESC
                            else -> ExpenseSortMode.VALUE_DESC
                        }
                    )
                },
                variant = AppChipVariant.Outlined
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            // AJUSTE (reversão do recolhimento do resumo): sem padding horizontal
            // aqui — o item do resumo abaixo precisa se estender de borda a
            // borda (como antes, quando ficava fora da LazyColumn) para manter
            // o mesmo fundo "surface" de ponta a ponta; cada ExpenseCard aplica
            // seu próprio Space16 horizontal para preservar a margem de sempre.
            contentPadding = PaddingValues(top = Space12, bottom = Space40),
            verticalArrangement = Arrangement.spacedBy(Space8)
        ) {
            // AJUSTE (reversão do recolhimento do resumo): o bloco de resumo
            // (card + botões) e o divisor voltam a ser exatamente o que eram
            // antes do recolhimento — agora como o primeiro item desta mesma
            // LazyColumn, então rolam naturalmente junto com a lista, sem
            // recolher, reduzir de tamanho ou ficar fixos na tela.
            item {
                Column {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = Space16, vertical = Space12)
                    ) {
                        // AJUSTE 4 (estrutura única sem despesas): o painel de resumo agora é
                        // SEMPRE exibido, com ou sem despesas — ExpensesViewModel.buildUiState
                        // já produz totalsByCurrency (e os demais *ByCurrency) com uma única
                        // entrada zerada na moeda padrão quando não há despesas (nunca uma
                        // lista vazia), então nenhuma mudança de cálculo foi necessária aqui.
                        ExpensesSummaryCard(state = state, valuesHidden = state.valuesHidden)
                        Column(modifier = Modifier.padding(top = Space12), verticalArrangement = Arrangement.spacedBy(Space8)) {
                            PrimaryButton(
                                text = stringResource(R.string.expenses_add),
                                onClick = onAddExpense,
                                icon = AppIcons.Add
                            )
                            // AJUSTE 7 (Ver Acertos): os acertos agora são sempre calculados ao
                            // vivo a partir das próprias despesas/rateio (ver SettlementsScreen)
                            // — não existe mais uma etapa de "Fechar e calcular despesas" nem
                            // "Reabrir" antes de poder consultá-los.
                            if (state.items.isNotEmpty()) {
                                // AJUSTE (Quitar Despesas em Lote): botão entre "Adicionar despesa"
                                // e "Ver Resumo" — abre a visão agregada de parcelas pendentes
                                // (ver BatchSettleScreen), sem criar novo mecanismo de pagamento.
                                SecondaryButton(
                                    text = stringResource(R.string.expenses_batch_settle),
                                    onClick = onOpenBatchSettle
                                )
                                SecondaryButton(
                                    text = stringResource(R.string.expenses_view_settlements),
                                    onClick = onOpenSettlements
                                )
                                // AJUSTE (Exportar despesas para o Split2U): gera o arquivo de
                                // intercâmbio v1 desta viagem e tenta abrir o Split2U direto.
                                SecondaryButton(
                                    text = stringResource(R.string.expenses_export_split2u),
                                    onClick = split2UViewModel::export,
                                    enabled = !split2UBusy
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
            items(state.items, key = { it.expense.id }) { item ->
                // AJUSTE 3: a ocultação de valores (olho) afeta somente os 4 valores do
                // resumo acima (Total / Gasto por Você / Devem a você / Você deve) — o
                // valor de cada card individual de despesa permanece sempre visível.
                Box(modifier = Modifier.padding(horizontal = Space16)) {
                    ExpenseCard(item = item, onClick = { onExpenseClick(item.expense.tripId, item.expense.id) })
                }
            }
        }
    }
}

/**
 * AJUSTE (resumo financeiro): um card por moeda presente nas despesas — nunca
 * soma entre moedas diferentes, mesma regra de [ExpensesUiState.totalsByCurrency].
 * Total de Despesas em destaque no topo, seguido de três mini-indicadores
 * (Devem a você / Você deve / Gasto por você) lado a lado, reaproveitando
 * exatamente os valores calculados em [ExpensesViewModel] (independentes do
 * status pago/não pago dos acertos).
 */
// AJUSTE 5: "ocultar valores" — masks a formatted money string in place,
// keeping every other visual detail (icons, labels, status glyphs) untouched.
private const val MASKED_VALUE = "••••"

private fun maskedMoney(amountMinor: Long, currency: ExpenseCurrency, hidden: Boolean): String =
    if (hidden) MASKED_VALUE else MoneyFormatter.format(amountMinor, currency)

@Composable
private fun ExpensesSummaryCard(state: ExpensesUiState, valuesHidden: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .padding(Space16),
        verticalArrangement = Arrangement.spacedBy(Space16)
    ) {
        state.totalsByCurrency.forEachIndexed { index, (currency, total) ->
            if (index > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            val owedToYou = state.owedToYouByCurrency.getOrNull(index)?.second ?: 0L
            val youOwe = state.youOweByCurrency.getOrNull(index)?.second ?: 0L
            val yourSpend = state.userSpendByCurrency.getOrNull(index)?.second ?: 0L
            val othersSpend = state.othersSpendByCurrency.getOrNull(index)?.second ?: 0L
            val yourShare = state.yourShareByCurrency.getOrNull(index)?.second ?: 0L
            // AJUSTE (indicador ✓ quando "Devem a você" for R$ 0,00): mesma lógica
            // já aplicada a "Você deve" — R$ 0,00 é, na prática, já estar quite.
            val owedToYouStatus = if (owedToYou == 0L) PaymentStatus.PAID else state.owedToYouStatusByCurrency.getOrNull(index)?.second
            // AJUSTE (indicador ✓ quando "Você deve" for R$ 0,00): R$ 0,00 a pagar
            // é, na prática, já estar quite — mostra ✓ mesmo que o status derivado
            // dos acertos (paymentStatusFor) fosse "?" por não haver nenhum acerto
            // registrado. Não altera o cálculo de youOwe nem a lógica de status
            // para os demais valores/estados.
            val youOweStatus = if (youOwe == 0L) PaymentStatus.PAID else state.youOweStatusByCurrency.getOrNull(index)?.second

            Column(verticalArrangement = Arrangement.spacedBy(Space12)) {
                // AJUSTE (resumo financeiro — "TOTAL DE DESPESAS" / "VOCÊ
                // GASTOU"): linha superior reorganizada em duas colunas de
                // largura igual (50%/50%), lado a lado — mesma identidade
                // visual (ícone, tipografia, cores) do indicador original.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space12)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space12)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(Icon40)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = AppIcons.Receipt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon20))
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.expenses_total_label),
                                style = AppTextStyles.overline,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = maskedMoney(total, currency, valuesHidden),
                                style = AppTextStyles.sheetTitle,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space12)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(Icon40)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = AppIcons.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon20))
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.expenses_your_share_label),
                                style = AppTextStyles.overline,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = maskedMoney(yourShare, currency, valuesHidden),
                                style = AppTextStyles.sheetTitle,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                // AJUSTE 8 (4 cards em 2 linhas): Linha 1 = GASTOS (quem pagou,
                // valor bruto da despesa) — Gasto por Você | Gasto pelos Outros.
                // Linha 2 = PENDÊNCIAS (só parcelas do rateio ainda isPaid=false)
                // — Devem a você | Você deve. Mesmo componente SummaryStat/estilo
                // de sempre, só reorganizado em duas Rows em vez de uma.
                Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Space8)) {
                        SummaryStat(
                            icon = AppIcons.Payments,
                            label = stringResource(R.string.expenses_user_spend_label),
                            amountMinor = yourSpend,
                            currency = currency,
                            valuesHidden = valuesHidden,
                            tint = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStat(
                            icon = AppIcons.Group,
                            label = stringResource(R.string.expenses_others_spend_label),
                            amountMinor = othersSpend,
                            currency = currency,
                            valuesHidden = valuesHidden,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Space8)) {
                        SummaryStat(
                            icon = AppIcons.TrendingUp,
                            label = stringResource(R.string.expenses_owed_to_you_label),
                            amountMinor = owedToYou,
                            currency = currency,
                            valuesHidden = valuesHidden,
                            tint = AppTheme.colors.success,
                            containerColor = SuccessContainer,
                            status = owedToYouStatus,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStat(
                            icon = AppIcons.TrendingDown,
                            label = stringResource(R.string.expenses_you_owe_label),
                            amountMinor = youOwe,
                            currency = currency,
                            valuesHidden = valuesHidden,
                            tint = MaterialTheme.colorScheme.error,
                            containerColor = ErrorContainer,
                            status = youOweStatus,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.SummaryStat(
    icon: ImageVector,
    label: String,
    amountMinor: Long,
    currency: ExpenseCurrency,
    valuesHidden: Boolean,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    // AJUSTE (indicadores de status): ✓/!/? — null (caixas de Total/Gasto por
    // Você, que não recebem indicador) omite o glifo sem alterar o restante
    // da caixa. Puramente visual, reaproveitando exatamente esta caixa já
    // aprovada — nenhuma caixa/seção nova.
    status: PaymentStatus? = null
) {
    Column(
        modifier = modifier
            .clip(ShapeS)
            .background(containerColor)
            .padding(horizontal = Space8, vertical = Space10),
        verticalArrangement = Arrangement.spacedBy(Space2)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(Icon16))
            if (status != null) {
                Text(
                    text = when (status) {
                        PaymentStatus.PAID -> "✓"
                        PaymentStatus.PARTIAL -> "!"
                        PaymentStatus.PENDING -> "?"
                    },
                    style = AppTextStyles.settingsLabel,
                    color = tint
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = maskedMoney(amountMinor, currency, valuesHidden),
            style = AppTextStyles.settingsLabel,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExpenseCard(item: ExpenseListItem, onClick: () -> Unit) {
    val expense = item.expense
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(Space16),
        verticalArrangement = Arrangement.spacedBy(Space2)
    ) {
        Text(
            text = expense.description,
            style = AppTextStyles.historyName,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = MoneyFormatter.format(expense.amountMinor, ExpenseCurrency.fromCode(expense.currency)),
            style = AppTextStyles.sheetTitle,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.expenses_paid_by, expense.paidByName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (item.participantNames.isNotEmpty()) {
            // AJUSTE (exibição de "Todos"): só o rótulo muda — os nomes concretos
            // continuam armazenados em expense_shares, intocados.
            val names = if (item.isAllParticipants) {
                stringResource(R.string.expense_split_all)
            } else {
                item.participantNames.joinToString(", ")
            }
            Text(
                text = stringResource(R.string.expenses_split_between, names),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = formatDateDisplay(expense.date),
            style = AppTextStyles.historyMeta,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
