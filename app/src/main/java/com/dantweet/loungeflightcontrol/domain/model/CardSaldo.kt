package com.dantweet.loungeflightcontrol.domain.model

sealed interface CardSaldo {
    data class Finite(val total: Int, val used: Int) : CardSaldo {
        val remaining: Int get() = (total - used).coerceAtLeast(0)
    }

    data object Unlimited : CardSaldo

    data object None : CardSaldo
}
