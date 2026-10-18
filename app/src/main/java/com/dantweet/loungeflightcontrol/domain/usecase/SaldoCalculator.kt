package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TIPO_ILIMITADO
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import com.dantweet.loungeflightcontrol.domain.model.CardSaldo
import java.time.Instant
import java.time.ZoneId

object SaldoCalculator {

    fun consumoFor(beneficioId: String, utilizacoes: List<UtilizacaoEntity>): Int =
        utilizacoes.filter { it.beneficioId == beneficioId }.sumOf { it.consumoTotal }

    /**
     * AJUSTE 1: dataVencimento is stored as local midnight of the chosen day (see
     * CardEditViewModel.parseValidade), so comparing raw millis with `now > venc`
     * renewed as soon as the vencimento day itself began — any time from 00:00:01
     * on the due date already satisfied it. The due date must be valid for its
     * entire day; renewal can only start the FOLLOWING calendar day. Converting
     * both sides to the device's local LocalDate makes the comparison day-based
     * rather than instant-based, immune to time-of-day on the due date itself.
     */
    private fun renewalBoundaryMillis(venc: Long): Long {
        val vencDate = Instant.ofEpochMilli(venc).atZone(ZoneId.systemDefault()).toLocalDate()
        return vencDate.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    /**
     * Consumption counted toward the benefit's current cycle. Once a finite (limited)
     * benefit's validity date has passed, only usage recorded *after* that date counts
     * — this is what implements the automatic renewal (quantidadeAcessos is untouched,
     * and no utilizacao row is ever deleted or modified; the pre-expiration visits
     * simply stop counting against the fresh balance once the date is behind us).
     * Unlimited benefits and benefits without a validade have nothing to renew, so
     * this is equivalent to the full lifetime sum for them, same as before.
     */
    private fun currentCycleConsumo(beneficio: BeneficioEntity, utilizacoes: List<UtilizacaoEntity>, now: Long): Int {
        val venc = beneficio.dataVencimento
        val relevant = if (venc != null) {
            val boundary = renewalBoundaryMillis(venc)
            if (now >= boundary) {
                utilizacoes.filter { it.beneficioId == beneficio.id && it.dataHora >= boundary }
            } else {
                utilizacoes.filter { it.beneficioId == beneficio.id }
            }
        } else {
            utilizacoes.filter { it.beneficioId == beneficio.id }
        }
        return relevant.sumOf { it.consumoTotal }
    }

    fun isIlimitado(beneficio: BeneficioEntity): Boolean =
        beneficio.tipoBeneficio == TIPO_ILIMITADO || beneficio.quantidadeAcessos == null

    fun isVencido(beneficio: BeneficioEntity, now: Long = System.currentTimeMillis()): Boolean {
        val venc = beneficio.dataVencimento ?: return false
        return now >= renewalBoundaryMillis(venc)
    }

    /** Returns remaining accesses, or null when the benefit is unlimited. Automatically
     *  renewed back to the originally configured [BeneficioEntity.quantidadeAcessos]
     *  once [BeneficioEntity.dataVencimento] has passed — see [currentCycleConsumo]. */
    fun saldo(beneficio: BeneficioEntity, utilizacoes: List<UtilizacaoEntity>, now: Long = System.currentTimeMillis()): Int? {
        if (isIlimitado(beneficio)) return null
        val total = beneficio.quantidadeAcessos ?: return null
        return (total - currentCycleConsumo(beneficio, utilizacoes, now)).coerceAtLeast(0)
    }

    /**
     * A finite benefit past its validity date is no longer blocked — it renews to
     * full balance instead (AJUSTE 5), so availability now follows its (renewed)
     * saldo rather than a hard "vencido" cutoff. Unlimited benefits are unaffected:
     * they have no quantity to renew to, so they keep expiring exactly as before.
     */
    fun isDisponivel(
        beneficio: BeneficioEntity,
        utilizacoes: List<UtilizacaoEntity>,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        if (isIlimitado(beneficio)) return !isVencido(beneficio, now)
        return (saldo(beneficio, utilizacoes, now) ?: 0) > 0
    }

    fun cardSaldo(
        beneficiosDoCard: List<BeneficioEntity>,
        utilizacoes: List<UtilizacaoEntity>,
        now: Long = System.currentTimeMillis()
    ): CardSaldo {
        val anyUnlimited = beneficiosDoCard.any { isIlimitado(it) && !isVencido(it, now) }
        if (anyUnlimited) return CardSaldo.Unlimited
        // Finite benefits past their validity date still count here — renewed, not excluded.
        val finite = beneficiosDoCard.filter { !isIlimitado(it) }
        if (finite.isNotEmpty()) {
            val total = finite.sumOf { it.quantidadeAcessos ?: 0 }
            val used = finite.sumOf { currentCycleConsumo(it, utilizacoes, now) }
            return CardSaldo.Finite(total = total, used = used.coerceAtMost(total))
        }
        return CardSaldo.None
    }
}
