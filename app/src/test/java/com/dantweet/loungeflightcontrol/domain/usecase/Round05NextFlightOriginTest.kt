package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Rodada 05, item 1: "Salas VIP para o próximo voo" e o filtro "Próximo voo" usam só o
 * aeroporto de PARTIDA do próximo voo, mantendo Nacional/Internacional.
 */
class Round05NextFlightOriginTest {

    private fun flight(origin: String, destination: String, international: Boolean) = FlightEntity(
        id = "f", airlineIata = "LA", flightNumber = "LA1", date = "2099-01-01",
        originIata = origin, destinationIata = destination, departureTimeLocal = "10:00",
        isInternational = international, flightType = "IDA", createdAt = 0L
    )

    @Test
    fun `voo nacional - so a origem, categoria nacional`() {
        assertEquals(setOf("GRU" to SalaVipEntity.NACIONAL),
            NextTripResolver.airportCategoryPairsForFlight(flight("GRU", "REC", international = false)))
    }

    @Test
    fun `voo internacional - so a origem, categoria internacional`() {
        assertEquals(setOf("GRU" to SalaVipEntity.INTERNACIONAL),
            NextTripResolver.airportCategoryPairsForFlight(flight("GRU", "LIS", international = true)))
    }

    @Test
    fun `ticker do proximo voo emite a cada 30s`() = runTest {
        val start = testScheduler.currentTime
        NextTripResolver.nextFlightTicker.take(3).toList()
        assertEquals(60_000L, testScheduler.currentTime - start)
        NextTripResolver.nextFlightTicker.first()
    }
}
