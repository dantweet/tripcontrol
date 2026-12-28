package com.dantweet.loungeflightcontrol.domain.util

/**
 * Free-text money entry for the Despesas module (AJUSTE 10) — digits and a
 * single comma as decimal separator, at most 2 digits after it. A lone dot
 * followed by at most 2 digits is read as the decimal separator (Rodada 12);
 * any other dot (thousands grouping) and any other non-digit/comma character
 * is dropped by [sanitize].
 */
object MoneyInput {

    /**
     * AJUSTE (Rodada 12, auditoria B09): maior parte inteira aceita — até
     * 999.999.999.999,99. Acima disso [sanitize] para de aceitar dígitos e
     * [parseToMinor] devolve null, então a conta nunca estoura um Long.
     */
    const val MAX_WHOLE_DIGITS = 12

    /** Filters raw typed text down to a valid in-progress amount string. */
    fun sanitize(raw: String): String {
        val text = normalizeDecimalDot(raw)
        var seenComma = false
        val builder = StringBuilder()
        var decimals = 0
        var wholeDigits = 0
        for (c in text) {
            when {
                c.isDigit() && !seenComma && wholeDigits < MAX_WHOLE_DIGITS -> { builder.append(c); wholeDigits++ }
                c.isDigit() && seenComma && decimals < 2 -> { builder.append(c); decimals++ }
                c == ',' && !seenComma -> { seenComma = true; builder.append(c) }
                // '.', letters, extra commas, anything else: dropped.
            }
        }
        return builder.toString()
    }

    /**
     * AJUSTE (Rodada 12, auditoria B09): "12.34" colado ou digitado com ponto era
     * lido como 1234. Um único ponto, sem vírgula no texto e com no máximo 2
     * dígitos depois dele ("12.", "12.3", "12.34"), é decimal e vira vírgula. Com
     * 3 dígitos depois ("1.234") continua sendo separador de milhar e é descartado.
     */
    private fun normalizeDecimalDot(raw: String): String {
        if (',' in raw || raw.count { it == '.' } != 1) return raw
        val after = raw.substringAfter('.')
        return if (after.length <= 2 && after.all { it.isDigit() }) raw.replace('.', ',') else raw
    }

    /**
     * "320" -> 32000; "320,5" -> 32050; "320,50" -> 32050; "0,50" -> 50.
     * Null when [raw] is blank or not a valid amount (e.g. just a comma).
     */
    fun parseToMinor(raw: String): Long? {
        if (raw.isBlank()) return null
        val parts = raw.split(",")
        if (parts.size > 2) return null
        val wholeText = parts[0]
        val centsText = parts.getOrNull(1).orEmpty()
        if (wholeText.isEmpty() && centsText.isEmpty()) return null
        if (wholeText.any { !it.isDigit() } || centsText.any { !it.isDigit() }) return null
        if (wholeText.length > MAX_WHOLE_DIGITS) return null
        val whole = wholeText.ifEmpty { "0" }.toLongOrNull() ?: return null
        val cents = when (centsText.length) {
            0 -> 0
            1 -> centsText.toInt() * 10
            else -> centsText.substring(0, 2).toInt()
        }
        // AJUSTE (Rodada 12, auditoria B09): conta verificada — estouro vira inválido.
        return try {
            Math.addExact(Math.multiplyExact(whole, 100L), cents.toLong())
        } catch (e: ArithmeticException) {
            null
        }
    }

    /**
     * AJUSTE (bug do botão Salvar ao vincular despesa): inverso de [parseToMinor] —
     * "32000" -> "320,00". Deliberadamente SEM separador de milhar, ao
     * contrário de [com.dantweet.loungeflightcontrol.domain.util.MoneyFormatter.formatAmount]
     * (que é só para exibição). Usar `formatAmount` para preencher um campo
     * EDITÁVEL é a causa raiz do bug: para valores ≥ 1.000, ele produz um "."
     * que [parseToMinor] trata como caractere inválido e devolve `null` —
     * fazendo o formulário parecer preenchido mas ser considerado inválido
     * (valor "ausente") para fins de validação/Salvar.
     */
    fun fromMinor(amountMinor: Long): String {
        val negative = amountMinor < 0
        val absValue = if (negative) -amountMinor else amountMinor
        val cents = (absValue % 100).toString().padStart(2, '0')
        val whole = (absValue / 100).toString()
        return (if (negative) "-" else "") + "$whole,$cents"
    }
}
