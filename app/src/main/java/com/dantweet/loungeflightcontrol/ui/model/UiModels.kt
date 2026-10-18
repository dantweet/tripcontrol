package com.dantweet.loungeflightcontrol.ui.model

import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.relation.SalaComProgramas
import com.dantweet.loungeflightcontrol.domain.model.CardSaldo

data class LoungeUiItem(
    val sala: SalaComProgramas,
    val hasAccess: Boolean
)

// One row per program the card has a benefício for, each with its own,
// independently-computed saldo — a card with an Ilimitado Bradesco Lounge
// benefit AND a 4-of-4 Priority Pass benefit must show both, never collapse
// them into a single card-wide status.
data class CardBenefitUi(
    val program: ProgramEntity,
    val saldo: CardSaldo
)

data class CardUiItem(
    val card: CardEntity,
    val programas: List<ProgramEntity>,
    val benefits: List<CardBenefitUi>,
    val salasAcessiveis: List<SalaComProgramas>,
    val benefitCount: Int = 0,
    val utilizacaoCount: Int = 0
)
