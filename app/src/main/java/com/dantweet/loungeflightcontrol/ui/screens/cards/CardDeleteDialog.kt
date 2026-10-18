package com.dantweet.loungeflightcontrol.ui.screens.cards

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppDeleteDialog

/**
 * Shared by CardsScreen and CardEditScreen (AJUSTE 5.2) — shows exactly what
 * will be permanently lost (benefits + usage history) before a card is
 * deleted, since that cascade is otherwise silent. This is the reference
 * shape reused app-wide via AppDeleteDialog (see Melhoria 6).
 */
@Composable
fun CardDeleteDialog(
    cardName: String,
    benefitCount: Int,
    utilizacaoCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AppDeleteDialog(
        title = stringResource(R.string.cards_delete_detailed_title),
        subtitle = cardName,
        intro = stringResource(R.string.cards_delete_detailed_intro),
        items = listOf(
            stringResource(R.string.cards_delete_detailed_benefits, benefitCount),
            stringResource(R.string.cards_delete_detailed_utilizacoes, utilizacaoCount)
        ),
        consequenceIntro = stringResource(R.string.cards_delete_detailed_consequence_title),
        consequences = listOf(
            stringResource(R.string.cards_delete_detailed_consequence_benefits),
            stringResource(R.string.cards_delete_detailed_consequence_utilizacoes)
        ),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}
