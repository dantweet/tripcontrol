package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import kotlin.math.abs

/**
 * Despesas module money display — always exact (Long minor units), always
 * comma as decimal separator (mirrors the input rule: "aceitar exclusivamente
 * vírgula", see MoneyInput), dot as thousands separator, two decimal places.
 * Applied uniformly to all four currencies — this app doesn't do locale-aware
 * currency formatting, by design (no conversão cambial, no região-based rules).
 */
object MoneyFormatter {

    fun format(amountMinor: Long, currency: ExpenseCurrency): String =
        "${currency.symbol} ${formatAmount(amountMinor)}"

    /** AJUSTE (mensagem de diferença no rateio personalizado): "+ R$ 1,00" / "- R$ 1,00". */
    fun formatSigned(amountMinor: Long, currency: ExpenseCurrency): String {
        val sign = if (amountMinor < 0) "-" else "+"
        return "$sign ${format(abs(amountMinor), currency)}"
    }

    fun formatAmount(amountMinor: Long): String {
        val negative = amountMinor < 0
        val absValue = abs(amountMinor)
        val cents = (absValue % 100).toString().padStart(2, '0')
        val whole = (absValue / 100).toString()
        val grouped = whole.reversed().chunked(3).joinToString(".").reversed()
        return (if (negative) "-" else "") + "$grouped,$cents"
    }
}
