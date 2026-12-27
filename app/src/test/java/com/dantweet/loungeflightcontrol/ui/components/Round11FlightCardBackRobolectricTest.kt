package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** AJUSTE (Rodada 11, item 1): chegada e fim da viagem do lado direito, na mesma linha da partida e do início. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "pt")
class Round11FlightCardBackRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    private val travel = TravelEntity(
        id = "t1", name = "Feriadim", destinationCity = "Vitória", destinationState = "ES", stateCountry = "Brasil",
        startDate = "2026-12-27", endDate = "2026-12-29", createdAt = 0L
    )
    private val flight = FlightEntity(
        id = "f1", airlineIata = "LA", flightNumber = "LA3335", date = "2026-12-27",
        originIata = "VIX", destinationIata = "GRU", departureTimeLocal = "19:40", arrivalTimeLocal = "21:20",
        isInternational = false, flightType = "IDA", createdAt = 0L
    )

    private fun bounds(text: String) = compose.onNodeWithText(text).getBoundsInRoot()

    private fun assertSameLineLeftRight(left: String, right: String) {
        val l = bounds(left)
        val r = bounds(right)
        assertTrue("$left e $right na mesma linha", kotlin.math.abs((l.top - r.top).value) < 2f)
        assertTrue("$right à direita de $left", r.left > l.right + 40.dp)
    }

    @Test
    fun `partida a esquerda e chegada a direita, inicio a esquerda e fim a direita`() {
        compose.setContent { FlightCardBack(flight = flight, travel = travel, onGradient = true) }
        assertSameLineLeftRight("19:40", "21:20")
        assertSameLineLeftRight("27/12/2026", "29/12/2026")
    }
}
