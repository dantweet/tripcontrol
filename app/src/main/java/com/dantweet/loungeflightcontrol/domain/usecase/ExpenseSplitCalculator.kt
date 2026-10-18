package com.dantweet.loungeflightcontrol.domain.usecase

/**
 * Splitting math for one expense — always exact (Long minor units, never
 * Double). Kept as a pure, dependency-free object so it can be unit tested
 * directly without Room/Compose.
 */
object ExpenseSplitCalculator {

    /**
     * Divides [totalMinor] equally across [participantIds]. When it doesn't
     * divide exactly, the WHOLE remainder (never just "1 cent" in the general
     * case — see kdoc below) goes to [ownerParticipantId] in one lump sum, so
     * the sum of the returned shares is always exactly [totalMinor].
     *
     * If [ownerParticipantId] isn't present in [participantIds] (edge case —
     * the owner is normally always a candidate), the remainder falls back to
     * the first id in [participantIds] instead, keeping the same exact-sum
     * guarantee.
     */
    fun equalSplit(totalMinor: Long, participantIds: List<String>, ownerParticipantId: String): Map<String, Long> {
        require(participantIds.isNotEmpty()) { "equalSplit requires at least one participant" }
        val distinctIds = participantIds.distinct()
        val n = distinctIds.size
        val base = totalMinor / n
        val remainder = totalMinor - base * n
        val shares = distinctIds.associateWith { base }.toMutableMap()
        if (remainder != 0L) {
            val target = if (ownerParticipantId in shares) ownerParticipantId else distinctIds.first()
            shares[target] = (shares[target] ?: 0L) + remainder
        }
        return shares
    }

    /** Sum of a custom-split map — used both to display "total distribuído" and to validate. */
    fun customSplitTotal(shares: Map<String, Long>): Long = shares.values.sum()

    /**
     * A custom split is valid only when every selected participant has a
     * positive amount and the sum matches [totalMinor] exactly — no cent of
     * tolerance either way.
     */
    fun isValidCustomSplit(totalMinor: Long, shares: Map<String, Long>): Boolean =
        shares.isNotEmpty() && shares.values.all { it > 0L } && customSplitTotal(shares) == totalMinor
}
