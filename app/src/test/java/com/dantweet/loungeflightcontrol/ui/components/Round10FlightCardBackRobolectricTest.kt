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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE (Rodada 10, item 1): verso do card do voo com viagem·local, cidades e "+1".
 * Rodada 11: partida/chegada e início/fim da viagem em lados opostos da linha.
 */
@RunWith(RobolectricTestRunner::class)
// "pt" não tem pasta própria: cai em values/ (português), igual ao app em pt-BR.
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "pt")
class Round10FlightCardBackRobolectricTest {

    @get:Rule
    val compose = createComposeRule()

    private val travel = TravelEntity(
        id = "t1", name = "Férias", destinationCity = "São Paulo", destinationState = "SP", stateCountry = "Brasil",
        startDate = "2026-12-27", endDate = "2027-01-03", createdAt = 0L
    )

    private fun flight(
        origin: String = "BSB", destination: String = "POA",
        departure: String = "06:05", arrival: String? = "08:40"
    ) = FlightEntity(
        id = "f1", airlineIata = "G3", flightNumber = "1405", date = "2026-12-27",
        originIata = origin, destinationIata = destination, departureTimeLocal = departure, arrivalTimeLocal = arrival,
        isInternational = false, flightType = "IDA", createdAt = 0L, seat = "12A"
    )

    private fun hasText(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `com viagem mostra viagem e local numa linha, cidades e partida para chegada`() {
        compose.setContent { FlightCardBack(flight = flight(), travel = travel, onGradient = true) }
        compose.onNodeWithText("Férias · São Paulo, SP, Brasil").assertIsDisplayed()
        compose.onNodeWithText("Brasília → Porto Alegre").assertIsDisplayed()
        compose.onNodeWithText("06:05").assertIsDisplayed()
        compose.onNodeWithText("08:40").assertIsDisplayed()
        compose.onNodeWithText("27/12/2026").assertIsDisplayed()
        compose.onNodeWithText("03/01/2027").assertIsDisplayed()
        assertFalse("sem a seta da Rodada 10", hasText("06:05 → 08:40"))
    }

    @Test
    fun `sem viagem mostra o aviso e a data do voo`() {
        compose.setContent { FlightCardBack(flight = flight(), travel = null, onGradient = false) }
        compose.onNodeWithText("Sem viagem vinculada").assertIsDisplayed()
        compose.onNodeWithText("27/12/2026").assertIsDisplayed()
    }

    @Test
    fun `chegada no dia seguinte ganha +1 e sem chegada fica so a partida`() {
        var f by mutableStateOf(flight(departure = "23:10", arrival = "06:40"))
        compose.setContent { FlightCardBack(flight = f, travel = travel, onGradient = true) }
        compose.onNodeWithText("06:40 +1").assertIsDisplayed()

        f = flight(departure = "06:05", arrival = null)
        compose.waitForIdle()
        compose.onNodeWithText("06:05").assertIsDisplayed()
        assertFalse("sem chegada, nada do lado direito", hasText("08:40"))
    }

    @Test
    fun `cidade fora da tabela vem da base de aeroportos e sem nenhuma fica a sigla`() {
        var f by mutableStateOf(flight(origin = "GRU", destination = "OPO"))
        compose.setContent { FlightCardBack(flight = f, travel = travel, onGradient = true) }
        compose.onNodeWithText("São Paulo (Guarulhos) → Porto").assertIsDisplayed()

        f = flight(origin = "BSB", destination = "QQZ")
        compose.waitForIdle()
        compose.onNodeWithText("Brasília → QQZ").assertIsDisplayed()
    }

    @Test
    fun `altura igual com e sem viagem, com +1 e sem chegada`() {
        var f by mutableStateOf(flight())
        var t by mutableStateOf<TravelEntity?>(travel)
        var height = 0
        compose.setContent {
            Box(Modifier.onSizeChanged { height = it.height }) {
                FlightCardBack(flight = f, travel = t, onGradient = true)
            }
        }
        compose.waitForIdle()
        val reference = height
        assertTrue(reference > 0)
        val cases = listOf<Pair<FlightEntity, TravelEntity?>>(
            flight() to null,
            flight(departure = "23:10", arrival = "06:40") to travel,
            flight(arrival = null) to travel,
            flight(origin = "GRU", destination = "QQZ") to travel.copy(name = "Uma viagem com um nome bem comprido para não caber na linha")
        )
        for ((flightCase, travelCase) in cases) {
            f = flightCase
            t = travelCase
            compose.waitForIdle()
            assertEquals("altura com $flightCase / $travelCase", reference, height)
        }
    }

    @Test
    fun `regra do +1`() {
        assertTrue(arrivesNextDay("23:10", "06:40"))
        assertFalse(arrivesNextDay("06:05", "08:40"))
        assertFalse(arrivesNextDay("10:00", "10:00"))
        assertFalse("horário inválido nunca marca +1", arrivesNextDay("", "06:40"))
    }
}
