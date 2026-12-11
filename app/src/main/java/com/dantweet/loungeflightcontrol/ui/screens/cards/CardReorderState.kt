package com.dantweet.loungeflightcontrol.ui.screens.cards

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * AJUSTE (ordenar cartões arrastando): estado do arraste de um item da [LazyListState]
 * pela chave. O item arrastado acompanha o dedo; quando passa da metade do vizinho na
 * direção do movimento, [onMove] troca os dois de lugar na lista exibida. Perto das
 * bordas a lista rola sozinha. A gravação da ordem fica com quem usa (ao soltar).
 */
@Stable
internal class CardReorderState(
    val listState: LazyListState,
    private val scope: CoroutineScope,
    private val onMove: (fromIndex: Int, toIndex: Int) -> Unit
) {
    var draggingKey by mutableStateOf<Any?>(null)
        private set

    /** Distância percorrida pelo dedo desde o início do arraste. */
    private var draggedDistance by mutableFloatStateOf(0f)

    /** Posição do item (em relação à lista visível) quando o arraste começou. */
    private var initialOffset by mutableIntStateOf(0)

    private var autoScrollJob: Job? = null

    private fun itemInfo(key: Any?): LazyListItemInfo? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    /** Deslocamento a aplicar no item arrastado para ele ficar sob o dedo. */
    val draggingOffset: Float
        get() = itemInfo(draggingKey)?.let { initialOffset + draggedDistance - it.offset } ?: 0f

    fun onDragStart(key: Any) {
        val info = itemInfo(key) ?: return
        draggingKey = key
        initialOffset = info.offset
        draggedDistance = 0f
    }

    fun onDrag(deltaY: Float) {
        if (draggingKey == null) return
        draggedDistance += deltaY
        val current = itemInfo(draggingKey) ?: return
        val top = initialOffset + draggedDistance
        val bottom = top + current.size
        val visible = listState.layoutInfo.visibleItemsInfo

        // Só o vizinho na direção do movimento, e só depois de passar da metade dele:
        // evita trocas de ida e volta entre cartões de alturas diferentes.
        val target = if (deltaY > 0) {
            visible.firstOrNull { it.index == current.index + 1 }
                ?.takeIf { bottom > it.offset + it.size / 2f }
        } else {
            visible.firstOrNull { it.index == current.index - 1 }
                ?.takeIf { top < it.offset + it.size / 2f }
        }
        if (target != null) move(current.index, target.index)

        autoScroll(top, bottom)
    }

    fun onDragEnd() {
        draggingKey = null
        draggedDistance = 0f
        initialOffset = 0
        autoScrollJob?.cancel()
        autoScrollJob = null
    }

    private fun move(from: Int, to: Int) {
        // A LazyColumn ancora a rolagem no primeiro item visível; se ele for um dos que
        // trocam de lugar, a lista "seguiria" o item. Reposiciona para manter a tela parada.
        val first = listState.firstVisibleItemIndex
        val firstOffset = listState.firstVisibleItemScrollOffset
        onMove(from, to)
        if (from == first || to == first) {
            scope.launch { listState.scrollToItem(first, firstOffset) }
        }
    }

    private fun autoScroll(top: Float, bottom: Float) {
        val layout = listState.layoutInfo
        val overscroll = when {
            bottom > layout.viewportEndOffset -> bottom - layout.viewportEndOffset
            top < layout.viewportStartOffset -> top - layout.viewportStartOffset
            else -> 0f
        }
        if (overscroll != 0f && autoScrollJob?.isActive != true) {
            autoScrollJob = scope.launch { listState.scrollBy(overscroll * AUTO_SCROLL_FACTOR) }
        }
    }

    private companion object {
        /** Fração do excesso rolada por evento de arraste (rolagem suave, sem saltos). */
        const val AUTO_SCROLL_FACTOR = 0.5f
    }
}

@Composable
internal fun rememberCardReorderState(
    listState: LazyListState,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit
): CardReorderState {
    val scope = rememberCoroutineScope()
    val currentOnMove by rememberUpdatedState(onMove)
    return remember(listState, scope) {
        CardReorderState(listState, scope) { from, to -> currentOnMove(from, to) }
    }
}
