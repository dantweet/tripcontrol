package com.dantweet.loungeflightcontrol.domain.util

/**
 * Cadastro Global de Pessoas — única fonte das regras de nome (cadastro,
 * edição, migração dos viajantes antigos, restauração de backup e sincronização
 * do nome do proprietário vindo de Configurações). Nenhum outro ponto do app
 * deve reimplementar capitalização, comparação ou iniciais.
 */

/** Partículas que ficam em minúsculas quando estão no meio do nome. */
private val NAME_PARTICLES = setOf("em", "de", "do", "da", "dos", "das", "e", "von", "van", "del")

private val WHITESPACE = Regex("\\s+")

private fun nameWords(raw: String): List<String> =
    raw.trim().split(WHITESPACE).filter { it.isNotEmpty() }

/**
 * Primeira letra de cada palavra em maiúscula e as demais em minúscula; as
 * partículas de [NAME_PARTICLES] ficam em minúscula quando não são a primeira
 * nem a última palavra. Espaços repetidos/das pontas são removidos. Acentos são
 * sempre preservados. Depois de hífen ou apóstrofo a letra seguinte também é
 * maiúscula ("jean-pierre" -> "Jean-Pierre", "d'ávila" -> "D'Ávila"); o mesmo vale depois de
 * um parêntese de abertura ("christian (gedes)" -> "Christian (Gedes)").
 */
fun formatPersonName(raw: String): String {
    val words = nameWords(raw)
    if (words.isEmpty()) return ""
    val lastIndex = words.lastIndex
    return words.mapIndexed { index, word ->
        val lower = word.lowercase()
        if (index != 0 && index != lastIndex && lower in NAME_PARTICLES) lower else capitalizeNameWord(lower)
    }.joinToString(" ")
}

private fun capitalizeNameWord(lowerWord: String): String {
    val result = StringBuilder(lowerWord.length)
    var upperNext = true
    for (ch in lowerWord) {
        result.append(if (upperNext) ch.uppercaseChar() else ch)
        upperNext = ch == '-' || ch == '\'' || ch == '’' || ch == '('
    }
    return result.toString()
}

/**
 * Chave de comparação de nomes — ignora maiúsculas/minúsculas e espaços
 * excedentes/das pontas; NUNCA remove acentos e nunca aproxima nomes parecidos.
 */
fun personNameKey(raw: String): String = nameWords(raw).joinToString(" ").lowercase()

private val TRAILING_PARENTHETICAL = Regex("^(.*)\\(([^()]*)\\)\\s*$")

private fun firstLetterOf(text: String): Char? = text.firstOrNull { it.isLetterOrDigit() }

/**
 * Iniciais do avatar: 1ª letra do primeiro nome + 1ª letra do último nome (partículas como
 * "de/da/von" nunca contam como nome). Quando o último elemento está entre parênteses, vale a
 * 1ª letra do conteúdo do parêntese — nunca o "(" ("Christian (Gedes)" -> "CG"). Uma palavra só
 * gera uma inicial; sem nome, "?".
 */
fun personInitials(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return "?"

    TRAILING_PARENTHETICAL.matchEntire(trimmed)?.let { match ->
        val before = nameWords(match.groupValues[1]).filter { it.lowercase() !in NAME_PARTICLES }
        val first = before.firstOrNull()?.let(::firstLetterOf)
        val last = firstLetterOf(match.groupValues[2])
        if (first != null && last != null) return "$first$last".uppercase()
    }

    val words = nameWords(trimmed)
    val significant = words.filter { it.lowercase() !in NAME_PARTICLES }.ifEmpty { words }
    val first = firstLetterOf(significant.first()) ?: significant.first().first()
    val last = if (significant.size >= 2) firstLetterOf(significant.last()) else null
    return (if (last != null) "$first$last" else "$first").uppercase()
}
