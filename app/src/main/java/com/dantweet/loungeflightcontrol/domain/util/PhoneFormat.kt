package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.data.preferences.AppLocaleManager
import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.util.Locale

/**
 * AJUSTE (Telefone do Guia de Viagem): armazenamento sem máscara (E.164,
 * ex. "+5511987654321") + apresentação legível ("+55 (11) 98765-4321"),
 * usando os metadados reais de cada país via Google libphonenumber — nunca
 * assume que todo número é brasileiro, só usa "BR" como região padrão ao
 * interpretar um número digitado sem "+"/código de país.
 */
private val phoneUtil: PhoneNumberUtil get() = PhoneNumberUtil.getInstance()
private const val DEFAULT_REGION = "BR"

/**
 * Normaliza um telefone digitado pelo usuário (com ou sem máscara, com ou
 * sem "+código do país") para o valor persistido, sem formatação — E.164
 * quando reconhecível; caso contrário, os dígitos (e "+" inicial, se houver)
 * tal como digitados, para nunca bloquear o salvamento de um número que a
 * biblioteca não reconheça.
 */
fun normalizePhoneForStorage(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isBlank()) return ""
    return runCatching {
        val parsed = phoneUtil.parse(trimmed, DEFAULT_REGION)
        phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164)
    }.getOrElse { error ->
        // AJUSTE (DDI isolado não é telefone): TOO_SHORT_NSN é o erro da própria
        // libphonenumber quando não sobra nenhum dígito de número nacional
        // depois do código do país — ou seja, o usuário deixou só o DDI
        // pré-preenchido (ex.: "+55") sem digitar nada além dele. Nesse caso
        // específico o telefone é tratado como não informado; qualquer outro
        // erro de parse mantém o comportamento já existente (dígitos crus).
        if (error is NumberParseException && error.errorType == NumberParseException.ErrorType.TOO_SHORT_NSN) {
            ""
        } else {
            trimmed.filter { c -> c.isDigit() || c == '+' }
        }
    }
}

/**
 * Formata um telefone armazenado para leitura — "+<código do país> " seguido
 * do formato nacional do próprio país (parênteses/traços variam conforme o
 * país, mesma convenção usada nos exemplos "+55 (11) 98765-4321"/
 * "+1 (212) 555-1234"). Quando o valor não é um número reconhecível (dado
 * legado em texto livre, ou incompleto), devolve o valor original sem
 * alteração.
 */
fun formatPhoneForDisplay(stored: String): String {
    if (stored.isBlank()) return stored
    return runCatching {
        val parsed = phoneUtil.parse(stored, DEFAULT_REGION)
        val national = phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.NATIONAL)
        "+${parsed.countryCode} $national"
    }.getOrElse { stored }
}

/**
 * AJUSTE (DDI inicial conforme idioma): DDI usado para pré-preencher o campo
 * Telefone de um registro NOVO do Guia de Viagem — só o preenchimento
 * inicial, o usuário pode trocar livremente. "system" resolve pelo idioma
 * atual do dispositivo, mesmo sinal já usado por
 * [com.dantweet.loungeflightcontrol.domain.util.DateTimeDisplay].
 */
fun defaultDialCodeForLanguage(appLanguage: String): String = when (appLanguage) {
    AppLocaleManager.EN_US -> "+1"
    AppLocaleManager.ES -> "+52"
    AppLocaleManager.PT_BR -> "+55"
    else -> when (Locale.getDefault().language) {
        "en" -> "+1"
        "es" -> "+52"
        else -> "+55"
    }
}

/**
 * AJUSTE (máscara durante a digitação): formata em tempo real usando o
 * `AsYouTypeFormatter` do próprio libphonenumber — o mesmo motor de
 * [formatPhoneForDisplay]/[normalizePhoneForStorage], então a formatação
 * muda automaticamente conforme o DDI digitado, sem lógica própria por país.
 * Sempre reconstruído a partir do texto bruto (sem estado entre chamadas),
 * então funciona tanto digitando quanto apagando.
 */
fun phoneAsYouType(rawDigitsAndPlus: String): String {
    if (rawDigitsAndPlus.isBlank()) return rawDigitsAndPlus
    val formatter = phoneUtil.getAsYouTypeFormatter(DEFAULT_REGION)
    var formatted = ""
    for (c in rawDigitsAndPlus) {
        if (c.isDigit() || c == '+') formatted = formatter.inputDigit(c)
    }
    return formatted.ifEmpty { rawDigitsAndPlus }
}
