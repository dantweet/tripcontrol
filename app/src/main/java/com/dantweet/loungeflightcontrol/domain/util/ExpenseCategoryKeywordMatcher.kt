package com.dantweet.loungeflightcontrol.domain.util

import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseCategory

/**
 * Sugestão de categoria de despesa a partir de palavras-chave na descrição —
 * 100% local e determinístico (sem IA/API externa). A descrição é comparada
 * palavra por palavra (após [normalizeForSearch]) para nunca confundir, por
 * exemplo, "aguardente" com "agua".
 */
object ExpenseCategoryKeywordMatcher {
    // AJUSTE (ampliação das referências de categorização automática): lista
    // revisada para cobrir sinônimos/variações comuns de cada categoria já
    // existente em ExpenseCategory — nenhuma categoria nova foi criada.
    // OTHER não entra aqui de propósito: sem correspondência de palavra-chave,
    // o comportamento já existente (categoria preservada/sem sugestão) é o
    // comportamento correto para "Outros".
    private val keywordToCategory: Map<String, ExpenseCategory> = buildMap {
        listOf(
            "agua", "comida", "comidas", "almoco", "almocos", "janta", "jantar", "jantas",
            "lanche", "lanches", "refeicao", "refeicoes", "restaurante", "restaurantes",
            "lanchonete", "lanchonetes", "alimentacao", "cafe", "cafes", "padaria", "padarias",
            "mercado", "mercados", "supermercado", "supermercados"
        ).forEach { put(it, ExpenseCategory.FOOD) }
        listOf(
            "uber", "taxi", "onibus", "metro", "trem", "gasolina", "combustivel",
            "estacionamento", "pedagio", "locadora", "transporte"
        ).forEach { put(it, ExpenseCategory.TRANSPORT) }
        listOf(
            "voo", "voos", "aeroporto", "embarque", "bagagem", "milhas", "passagem", "passagens"
        ).forEach { put(it, ExpenseCategory.FLIGHTS) }
        listOf(
            "hotel", "hoteis", "pousada", "pousadas", "hostel", "hostels", "motel", "moteis",
            "airbnb", "booking", "hospedagem", "diaria", "diarias", "resort", "resorts"
        ).forEach { put(it, ExpenseCategory.LODGING) }
        listOf(
            "compra", "compras", "loja", "lojas", "shopping", "roupa", "roupas", "sapato",
            "sapatos", "presente", "presentes", "souvenir", "souvenirs", "lembranca", "lembrancas"
        ).forEach { put(it, ExpenseCategory.SHOPPING) }
        listOf(
            "parque", "passeio", "passeios", "cinema", "museu", "museus", "praia", "trilha",
            "trilhas", "zoologico", "aquario", "tour", "excursao", "excursoes"
        ).forEach { put(it, ExpenseCategory.LEISURE) }
        listOf(
            "show", "shows", "ingresso", "ingressos", "entrada", "festa", "festas", "balada",
            "festival", "festivais", "teatro"
        ).forEach { put(it, ExpenseCategory.EVENTS) }
        listOf(
            "remedio", "remedios", "medicamento", "medicamentos", "farmacia", "farmacias",
            "drogaria", "drogarias", "consulta", "consultas", "exame", "exames", "medico",
            "hospital", "clinica"
        ).forEach { put(it, ExpenseCategory.HEALTH) }
    }

    fun suggestCategory(description: String): ExpenseCategory? {
        val words = description.normalizeForSearch().split(Regex("[^a-z0-9]+"))
        return words.firstNotNullOfOrNull { keywordToCategory[it] }
    }
}
