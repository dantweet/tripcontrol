package com.dantweet.loungeflightcontrol.ui.screens.cards

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AccessDots
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.CreditCardVisual
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.ProgramChip
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.model.CardUiItem
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.ShapeS
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.SquareIcon36

@Composable
fun CardsScreen(
    onAddCard: () -> Unit,
    onEditCard: (String) -> Unit,
    onLoungeClick: (String) -> Unit,
    viewModel: CardsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<CardUiItem?>(null) }

    // AJUSTE (ordenar cartões arrastando): enquanto o usuário arrasta (e até o banco
    // devolver a ordem gravada) a tela mostra [dragOrder]; fora disso, a ordem do banco.
    var dragOrder by remember { mutableStateOf<List<CardUiItem>?>(null) }
    val displayedCards = dragOrder ?: state.cards
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val reorder = rememberCardReorderState(listState) { from, to ->
        dragOrder = (dragOrder ?: state.cards).toMutableList().apply { add(to, removeAt(from)) }
    }
    val finishDrag: () -> Unit = {
        if (reorder.draggingKey != null) {
            reorder.onDragEnd()
            val moved = dragOrder
            if (moved == null || moved.map { it.card.id } == state.cards.map { it.card.id }) {
                dragOrder = null
            } else {
                viewModel.reorderCards(moved.map { it.card.id })
            }
        }
    }
    // Banco já devolveu a ordem gravada (ou a lista mudou por outro motivo): volta a seguir o banco.
    LaunchedEffect(state.cards) {
        val pending = dragOrder ?: return@LaunchedEffect
        if (reorder.draggingKey != null) return@LaunchedEffect
        val pendingIds = pending.map { it.card.id }
        val dbIds = state.cards.map { it.card.id }
        if (pendingIds == dbIds || pendingIds.toSet() != dbIds.toSet()) dragOrder = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.cards_title), icon = AppIcons.CreditCard) {
            Box(
                modifier = Modifier
                    .size(Icon40)
                    .clip(CircleShape)
                    .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onAddCard
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = stringResource(R.string.cards_new_card),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Icon20)
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = Space16, end = Space16, top = Space16, bottom = Space20),
            verticalArrangement = Arrangement.spacedBy(Space20)
        ) {
            items(displayedCards, key = { it.card.id }) { item ->
                val dragging = reorder.draggingKey == item.card.id
                CardBlock(
                    item = item,
                    modifier = if (dragging) {
                        Modifier
                            .zIndex(1f)
                            .graphicsLayer {
                                translationY = reorder.draggingOffset
                                scaleX = DRAGGING_SCALE
                                scaleY = DRAGGING_SCALE
                            }
                    } else {
                        // Só a troca de posição é animada; incluir/excluir cartão fica como antes.
                        Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
                    },
                    // Pressionar e segurar o cartão inicia o arraste; soltar grava a ordem.
                    cardModifier = Modifier.pointerInput(item.card.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                expandedId = null
                                reorder.onDragStart(item.card.id)
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                reorder.onDrag(amount.y)
                            },
                            onDragEnd = { finishDrag() },
                            onDragCancel = { finishDrag() }
                        )
                    },
                    expanded = expandedId == item.card.id,
                    onToggle = { expandedId = if (expandedId == item.card.id) null else item.card.id },
                    onEdit = { onEditCard(item.card.id) },
                    onDelete = { deleteTarget = item },
                    onLoungeClick = onLoungeClick
                )
            }
        }
    }

    deleteTarget?.let { item ->
        CardDeleteDialog(
            cardName = item.card.name,
            benefitCount = item.benefitCount,
            utilizacaoCount = item.utilizacaoCount,
            onConfirm = {
                deleteTarget = null
                viewModel.deleteCard(item.card)
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

/** Leve ampliação do cartão enquanto é arrastado. */
private const val DRAGGING_SCALE = 1.03f

@Composable
private fun CardBlock(
    item: CardUiItem,
    modifier: Modifier = Modifier,
    cardModifier: Modifier = Modifier,
    expanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onLoungeClick: (String) -> Unit
) {
    var showAllLounges by rememberSaveable(item.card.id) { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(Space8)
    ) {
        CreditCardVisual(
            card = item.card,
            modifier = cardModifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
        )
        // The first benefit shares the same row as the Editar/Excluir icons —
        // that's the "same line" the icons already occupy, so there's no extra
        // vertical gap reserved above the benefits list. Remaining benefits (if
        // any) stack right below with the same Space4 rhythm as before.
        Column(verticalArrangement = Arrangement.spacedBy(Space4)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space4),
                horizontalArrangement = Arrangement.spacedBy(Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    item.benefits.firstOrNull()?.let { benefit ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space8)
                        ) {
                            ProgramChip(program = benefit.program, small = true)
                            AccessDots(saldo = benefit.saldo)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space12)) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = stringResource(R.string.cards_edit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(Icon18)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onEdit
                            )
                    )
                    Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = stringResource(R.string.cards_delete),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .size(Icon18)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDelete
                            )
                    )
                }
            }
            if (item.benefits.size > 1) {
                Column(
                    modifier = Modifier.padding(horizontal = Space4),
                    verticalArrangement = Arrangement.spacedBy(Space4)
                ) {
                    item.benefits.drop(1).forEach { benefit ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space8)
                        ) {
                            ProgramChip(program = benefit.program, small = true)
                            AccessDots(saldo = benefit.saldo)
                        }
                    }
                }
            }
        }

        if (expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeM)
                    .background(AppTheme.colors.surface1)
                    .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
                    .padding(horizontal = Space14, vertical = Space12),
                verticalArrangement = Arrangement.spacedBy(Space8)
            ) {
                OverlineLabel(stringResource(R.string.cards_accessible_lounges))
                if (item.salasAcessiveis.isEmpty()) {
                    Text(
                        text = stringResource(R.string.cards_no_lounges),
                        style = AppTextStyles.settingsSub,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val loungeLimit = 5
                    val displayed = if (showAllLounges) item.salasAcessiveis else item.salasAcessiveis.take(loungeLimit)
                    displayed.forEachIndexed { index, sala ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onLoungeClick(sala.sala.id) }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space10)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(SquareIcon36)
                                    .clip(ShapeS)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = sala.sala.codigoIATA,
                                    style = AppTextStyles.iataSquare,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sala.sala.nome,
                                    style = AppTextStyles.settingsLabel,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = sala.sala.cidade,
                                    style = AppTextStyles.city,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(Icon16)
                            )
                        }
                        if (index < displayed.lastIndex || (!showAllLounges && item.salasAcessiveis.size > loungeLimit)) {
                            HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                    if (!showAllLounges && item.salasAcessiveis.size > loungeLimit) {
                        TextButton(
                            onClick = { showAllLounges = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.cards_see_all_lounges),
                                style = AppTextStyles.settingsSub,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
