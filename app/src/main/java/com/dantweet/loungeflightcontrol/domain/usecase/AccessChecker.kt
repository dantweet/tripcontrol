package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import com.dantweet.loungeflightcontrol.data.local.relation.SalaComProgramas
import com.dantweet.loungeflightcontrol.domain.model.AccessOption

object AccessChecker {

    /**
     * True when at least one active card holds a benefit for a program the lounge accepts,
     * regardless of remaining balance (mirrors "the card covers this lounge").
     */
    fun isCoberta(
        sala: SalaComProgramas,
        cards: List<CardEntity>,
        beneficios: List<BeneficioEntity>
    ): Boolean {
        val loungeProgIds = sala.programas.map { it.id }.toSet()
        val activeCardIds = cards.map { it.id }.toSet()
        return beneficios.any { it.cardId in activeCardIds && it.programId in loungeProgIds }
    }

    /**
     * Returns the available access options (compatible program + active + not expired + balance).
     */
    fun getAccessOptions(
        sala: SalaComProgramas,
        cards: List<CardEntity>,
        programs: List<ProgramEntity>,
        beneficios: List<BeneficioEntity>,
        utilizacoes: List<UtilizacaoEntity>,
        now: Long = System.currentTimeMillis()
    ): List<AccessOption> {
        val loungeProgIds = sala.programas.map { it.id }.toSet()
        val cardById = cards.associateBy { it.id }
        val programById = programs.associateBy { it.id }

        return beneficios
            .filter { it.cardId in cardById && it.programId in loungeProgIds }
            .filter { SaldoCalculator.isDisponivel(it, utilizacoes, now) }
            .mapNotNull { beneficio ->
                val card = cardById[beneficio.cardId] ?: return@mapNotNull null
                val program = programById[beneficio.programId] ?: return@mapNotNull null
                AccessOption(
                    card = card,
                    program = program,
                    beneficio = beneficio,
                    remaining = SaldoCalculator.saldo(beneficio, utilizacoes, now)
                )
            }
    }
}
