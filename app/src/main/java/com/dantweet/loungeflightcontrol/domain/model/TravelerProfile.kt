package com.dantweet.loungeflightcontrol.domain.model

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector

/** A single positional format argument for [ProfileStatLine]. [Res] wraps another
 *  string resource (e.g. a category/type label) so it can be resolved via
 *  `stringResource` before being spliced into the outer sentence — kept distinct
 *  from [Number] so a plain count is never confused with a nested resource id.
 *  [Plural] wraps an Android `<plurals>` resource so a countable noun is resolved
 *  (via `pluralStringResource`) with correct singular/plural agreement before
 *  being spliced in — the calculator only ever passes a resource id + raw
 *  quantity, never a pre-formatted string. */
sealed class StatArg {
    data class Text(val value: String) : StatArg()
    data class Number(val value: Int) : StatArg()
    data class Res(@StringRes val resId: Int) : StatArg()
    data class Plural(@PluralsRes val pluralsResId: Int, val quantity: Int) : StatArg()
}

/** One formattable sentence — the resource carries the natural-language template
 *  (e.g. "Você já realizou %1$d voos."), [args] are the positional format values. */
data class ProfileStatLine(@StringRes val resId: Int, val args: List<StatArg> = emptyList())

data class TravelerProfileCategory(
    val id: String,
    val icon: ImageVector,
    @StringRes val nameResId: Int,
    /** Subtitle shown on the collapsed card, e.g. "27 viagens concluídas". Null when the category has no records. */
    val countLabel: ProfileStatLine?,
    val stats: List<ProfileStatLine>,
    val records: List<ProfileStatLine>,
    val facts: List<ProfileStatLine>,
    val isEmpty: Boolean
)

data class TravelerProfileSummary(
    val tripsCompleted: Int,
    val countriesVisited: Int,
    val citiesVisited: Int,
    val flightsCompleted: Int,
    val carRentalsCount: Int
)

/** Uma pessoa do Cadastro Global no ranking de companheiros; [position] repete em empates. */
data class CompanionRank(
    val position: Int,
    val personId: String,
    val name: String,
    val tripsTogether: Int
)

/**
 * Seção "Companheiros de viagem": a participação na MESMA viagem é o único critério
 * (nada de voos compartilhados). O proprietário nunca entra. [totalCompanions] == 0
 * significa que nenhuma viagem concluída teve outra pessoa.
 */
data class TravelerCompanionStats(
    val totalCompanions: Int = 0,
    val sharedTrips: Int = 0,
    val daysTogether: Int = 0,
    val stats: List<ProfileStatLine> = emptyList(),
    /** Todos os empatados na 1ª posição. */
    val mostFrequent: List<CompanionRank> = emptyList(),
    /** Top 5 — passa de cinco só para preservar um empate na 5ª posição. */
    val ranking: List<CompanionRank> = emptyList()
)

data class TravelerProfileUiState(
    val loaded: Boolean = false,
    val hasAnyData: Boolean = false,
    val summary: TravelerProfileSummary = TravelerProfileSummary(0, 0, 0, 0, 0),
    val categories: List<TravelerProfileCategory> = emptyList(),
    val companions: TravelerCompanionStats = TravelerCompanionStats()
)
