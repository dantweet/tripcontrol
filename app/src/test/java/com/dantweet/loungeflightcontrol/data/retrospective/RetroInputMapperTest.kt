package com.dantweet.loungeflightcontrol.data.retrospective

import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroPlace
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

/** AJUSTE (Retrospectiva do ano): mapeamento Room → retrospectiva, sem dado fictício. */
class RetroInputMapperTest {

    private fun travel(id: String, city: String, start: String, end: String, code: String? = null, country: String? = null) =
        TravelEntity(id = id, destinationCity = city, stateCountry = country, destinationCountryCode = code, startDate = start, endDate = end, createdAt = 0)

    private val utc = ZoneOffset.UTC

    @Test fun `pais vem do codigo, do nome salvo ou e nacional quando vazio`() {
        assertEquals(RetroPlace("Lisboa", "PT"), RetroInputMapper.place("Lisboa", "pt", null))
        assertEquals(RetroPlace("Santiago", "CL"), RetroInputMapper.place("Santiago", null, "Chile"))
        assertEquals(RetroPlace("Nova York", "US"), RetroInputMapper.place("Nova York", null, "Estados Unidos"))
        assertEquals(RetroPlace("Londres", "GB"), RetroInputMapper.place("Londres", null, "Reino Unido"))
        assertEquals(RetroPlace("Recife", "BR"), RetroInputMapper.place("Recife", null, null))
        assertEquals(RetroPlace("Recife", "BR"), RetroInputMapper.place("Recife", null, "Brasil"))
        // Nome que não se resolve fica de fora (nunca inventa país).
        assertNull(RetroInputMapper.place("Xyz", null, "Terra Média"))
        assertNull(RetroInputMapper.place(" ", "BR", null))
    }

    @Test fun `mapeia viagens, voos, salas e companhia sem o proprietario`() {
        val people = listOf(
            PersonEntity(id = PersonEntity.OWNER_ID, name = "Daniel Teste", isOwner = true),
            PersonEntity(id = "p1", name = "Ana Souza"),
            PersonEntity(id = "p2", name = "Bia Lima")
        )
        val input = RetroInputMapper.map(
            userName = "Daniel Teste",
            travels = listOf(
                travel("t1", "Lisboa", "2026-07-01", "2026-07-12", code = "PT"),
                travel("t2", "Recife", "2026-03-01", "2026-03-05"),
                travel("bad", "X", "sem-data", "2026-03-05")
            ),
            destinations = listOf(TravelDestinationEntity(id = "d1", travelId = "t1", city = "Porto", countryCode = "PT", order = 1)),
            flights = listOf(
                FlightEntity(id = "f1", airlineIata = "TP", flightNumber = "TP1", date = "2026-07-01", originIata = "gru", destinationIata = "LIS",
                    departureTimeLocal = "22:00", isInternational = true, flightType = "IDA", createdAt = 0)
            ),
            airlines = listOf(AirlineEntity(iata = "TP", name = "TAP", checkinNacionalHours = 24, checkinInternacionalHours = 24)),
            visits = listOf(
                UtilizacaoEntity(id = "u1", salaVipId = "s1", beneficioId = null, cardId = "c", programaId = "pp",
                    dataHora = LocalDateTime.parse("2026-07-01T20:00").toInstant(utc).toEpochMilli(), consumoTotal = 1)
            ),
            lounges = listOf(SalaVipEntity(id = "s1", nome = "Sala Teste", codigoIATA = "GRU", cidade = "Guarulhos")),
            programs = listOf(ProgramEntity(id = "pp", name = "Programa X", shortName = "PX", colorHex = "#000000")),
            participants = listOf(
                TripParticipantEntity(id = "a", tripId = "t1", name = "Daniel", isOwner = true, personId = PersonEntity.OWNER_ID),
                TripParticipantEntity(id = "b", tripId = "t1", name = "Ana", personId = "p1"),
                TripParticipantEntity(id = "c", tripId = "t2", name = "Ana", personId = "p1"),
                TripParticipantEntity(id = "d", tripId = "t2", name = "Legado", personId = null)
            ),
            people = people,
            airportCity = { if (it.equals("GRU", true)) "São Paulo" else if (it == "LIS") "Lisboa" else null },
            zone = utc
        )
        assertEquals("Daniel", input.userFirstName)
        assertEquals(2, input.trips.size)
        val lisboa = input.trips.first { it.id == "t1" }
        assertEquals(listOf(RetroPlace("Lisboa", "PT"), RetroPlace("Porto", "PT")), lisboa.places)
        assertEquals(listOf("p1"), lisboa.companionIds)
        assertEquals(listOf("Ana"), input.companions.map { it.name })
        val f = input.flights.single()
        assertEquals("GRU", f.originIata); assertEquals("São Paulo", f.originCity); assertEquals("TAP", f.airlineName)
        val v = input.loungeVisits.single()
        assertEquals(LocalDate.parse("2026-07-01"), v.date); assertEquals("Programa X", v.programName); assertEquals("GRU", v.airportIata)

        // Ponta a ponta com a calculadora do pacote de design.
        val year = RetrospectiveCalculator.calculate(input, 2026, LocalDate.parse("2027-01-01"))
        assertNotNull(year)
        assertEquals(2, year!!.trips.total)
        assertEquals("Ana", year.company!!.topCompanionNames.single())
    }
}
