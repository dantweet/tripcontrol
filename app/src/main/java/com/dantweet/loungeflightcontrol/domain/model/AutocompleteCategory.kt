package com.dantweet.loungeflightcontrol.domain.model

/**
 * Namespaces the shared autocomplete history (`AutocompleteRepository`) per
 * field type. Each category has its own independent suggestion pool. Add a
 * new entry here to wire up autocomplete on any future free-text field.
 */
enum class AutocompleteCategory {
    CITY,
    COUNTRY,
    LODGING_NAME,
    CAR_RENTAL_AGENCY,
    TRANSPORT_COMPANY,
    // AJUSTE (Despesas): histórico GLOBAL de descrições — considera despesas de
    // qualquer viagem, deduplicado por normalizeForSearch (maiúsculas/minúsculas
    // e acentos não criam sugestões distintas).
    EXPENSE_DESCRIPTION
}
