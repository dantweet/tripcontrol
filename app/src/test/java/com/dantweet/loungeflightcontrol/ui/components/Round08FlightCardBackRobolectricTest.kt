package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** AJUSTE (Rodada 08, item 2): portão no verso do card do voo, na linha do assento. */
@RunWith(RobolectricTestRunner::class)
// "pt" não tem pasta própria: cai em values/ (português), igual ao app em pt-BR.
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "pt")
class Round08FlightCardBackRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    private val travel = TravelEntity(
        id = "t1", name = "Férias", destinationCity = "São Paulo",
        startDate = "2026-12-27", endDate = "2027-01-03", createdAt = 0L
    )

    private fun flight(gate: String?) = FlightEntity(
        id = "f1", airlineIata = "G3", flightNumber = "1405", date = "2026-12-27",
        originIata = "BSB", destinationIata = "CGH", departureTimeLocal = "09:00",
        isInternational = false, flightType = "IDA", createdAt = 0L, seat = "12A", gate = gate
    )

    @Test
    fun `com portao mostra assento e Portao na mesma linha, em lados opostos`() {
        compose.setContent { FlightCardBack(flight = flight(gate = "5"), travel = travel, onGradient = true) }
        compose.onNodeWithText("12A").assertIsDisplayed()
        compose.onNodeWithText("Portão 5").assertIsDisplayed()

        val seat = compose.onNodeWithText("12A").fetchSemanticsNode().boundsInRoot
        val gate = compose.onNodeWithText("Portão 5").fetchSemanticsNode().boundsInRoot
        assertEquals("mesma linha", seat.center.y, gate.center.y, 1f)
        assertTrue("portão do lado oposto ao assento", gate.left > seat.right)
    }

    @Test
    fun `sem portao ou com N A antigo o lado direito fica vazio`() {
        var gate by mutableStateOf<String?>(null)
        compose.setContent { FlightCardBack(flight = flight(gate = gate), travel = travel, onGradient = false) }
        for (value in listOf(null, "", "N/A")) {
            gate = value
            compose.waitForIdle()
            compose.onNodeWithText("12A").assertIsDisplayed()
            assertEquals("sem portão para \"$value\"", 0, compose.onAllNodesWithText("Portão", substring = true).fetchSemanticsNodes().size)
        }
    }

    @Test
    fun `a altura do verso nao muda com ou sem portao`() {
        // Um card por vez: a tela do Robolectric (470 px) cortaria dois cards empilhados.
        var gate by mutableStateOf<String?>("5")
        var height = 0
        compose.setContent {
            Box(Modifier.onSizeChanged { height = it.height }) {
                FlightCardBack(flight = flight(gate = gate), travel = travel, onGradient = true)
            }
        }
        compose.waitForIdle()
        val withGate = height
        gate = null
        compose.waitForIdle()
        assertTrue(withGate > 0)
        assertEquals(withGate, height)
    }
}
