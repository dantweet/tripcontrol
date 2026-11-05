package com.dantweet.loungeflightcontrol.domain.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * AJUSTE (Retrospectiva Anual): um cartão pronto para exibição, já composto
 * em [ProfileStatLine]/[StatArg] — mesmo modelo de apresentação já usado pelo
 * Perfil do Viajante (resolvido via [com.dantweet.loungeflightcontrol.ui.util.resolveStatLine]),
 * em vez de uma formatação nova. [lines] nunca é vazio — um cartão sem
 * nenhuma linha simplesmente não é incluído na lista final.
 */
data class RetrospectiveCard(
    val icon: ImageVector,
    @StringRes val titleResId: Int,
    val lines: List<ProfileStatLine>
)

/** O que a Home exibe/consome — já a lista final de cartões com conteúdo, montada por [com.dantweet.loungeflightcontrol.domain.util.buildRetrospectiveCards]. */
data class RetrospectiveUiState(
    val year: Int,
    val cards: List<RetrospectiveCard>
)

/**
 * AJUSTE (Retrospectiva Anual): dados agregados de um único ano civil
 * ([year], ex.: 2026 — mostrada entre 1º e 15 de janeiro de [year]+1),
 * calculados uma única vez em [com.dantweet.loungeflightcontrol.domain.util.buildRetrospectiveData].
 * Todo campo nullable/coleção vazia significa "sem dados suficientes" — a UI
 * deve omitir a linha/cartão correspondente, nunca inventar um valor.
 */
data class RetrospectiveData(
    val year: Int,

    // Cartão 2 — Suas aventuras
    val tripCount: Int,
    val totalDays: Int,
    val totalNights: Int,
    /** Mês (1-12) com mais viagens iniciadas, e a contagem — null se não houver vencedor único. */
    val busiestMonth: Pair<Int, Int>?,

    // Cartão 3 — Mundo visitado
    val citiesCount: Int,
    val countriesCount: Int,
    /** Nome de exibição da cidade mais visitada + número de viagens — null se não houver vencedor único. */
    val topDestination: Pair<String, Int>?,
    /** Só conta viagens com `destinationCountryCode` estruturado preenchido — nunca heurística de texto. */
    val domesticTripCount: Int,
    val internationalTripCount: Int,

    // Cartão 4 — Voos
    val flightCount: Int,
    val airlineCount: Int,
    val topAirline: Pair<String, Int>?,

    // Cartão 5 — Rotas
    val distinctAirportsCount: Int,
    val topAirport: Pair<String, Int>?,
    /** Origem IATA, destino IATA, número de vezes — null se não houver vencedor único. */
    val topRoute: Triple<String, String, Int>?,
    /** Soma da distância estimada (Haversine) só dos voos cujos dois aeroportos foram identificados com coordenadas — null se nenhum voo pôde ser estimado. */
    val estimatedDistanceKm: Double?,

    // Cartão 6 — Salas VIP
    val loungeAccessCount: Int,
    /** Só entre acessos com `salaVipId` não nulo — null se não houver nenhum acesso com sala identificada. */
    val distinctLoungesCount: Int?,
    val topProgram: Pair<String, Int>?,

    // Cartão 7 — Além dos aviões
    /** Chave = tipo (`"BUS"`, `"TRAIN"`, etc., mesmos valores de `TravelOtherTransportEntity.type`), valor = contagem. Vazio = cartão omitido. */
    val otherTransportCounts: Map<String, Int>,

    // Cartão 8 — Seus gastos
    val expensesByCurrency: List<RetrospectiveCurrencyTotal>,
    val topExpenseCategory: RetrospectiveTopCategory?,

    // Cartão 9 — Recordes e curiosidades
    /** Cidade de exibição + duração em dias — null se não houver viagens. */
    val longestTrip: Pair<String, Int>?,
    val shortestTrip: Pair<String, Int>?,
    /** Cidade de exibição + data ISO de início — a viagem com o `startDate` mais antigo do ano. */
    val firstDestination: Pair<String, String>?,
    val lastDestination: Pair<String, String>?
) {
    /** Se tudo estiver vazio/zero, não há retrospectiva nenhuma a mostrar para este ano. */
    val hasAnyData: Boolean
        get() = tripCount > 0 || flightCount > 0 || loungeAccessCount > 0 ||
            otherTransportCounts.isNotEmpty() || expensesByCurrency.isNotEmpty()
}

data class RetrospectiveCurrencyTotal(
    val currencyCode: String,
    val totalMinor: Long,
    /** Número de viagens distintas com despesa nesta moeda, para a média por viagem. */
    val tripsWithExpense: Int
)

/** [categoryName] é `null` quando o vencedor foi o grupo "sem categoria" — nunca uma categoria inventada. */
data class RetrospectiveTopCategory(
    val categoryName: String?,
    val count: Int
)
