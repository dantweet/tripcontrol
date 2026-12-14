package com.dantweet.loungeflightcontrol.domain.retrospective

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month

class RetrospectiveCalculatorTest {

    private val bsb = RetroPlace("Brasília", "BR")
    private val gru = RetroPlace("São Paulo", "BR")
    private val scl = RetroPlace("Santiago", "CL")
    private val lis = RetroPlace("Lisboa", "PT")

    private fun trip(id: Int, start: String, end: String, vararg places: RetroPlace, companions: List<Int> = emptyList()) =
        RetroTripRecord(id.toString(), LocalDate.parse(start), LocalDate.parse(end), places.firstOrNull(), places.toList(), companions.map { it.toString() })

    private fun input(trips: List<RetroTripRecord>, flights: List<RetroFlightRecord> = emptyList(), lounges: List<RetroLoungeVisitRecord> = emptyList()) =
        RetroInput("Daniel", "BR", "BSB", trips, flights, lounges, listOf(RetroCompanion("1", "Ana"), RetroCompanion("2", "Bia")))

    @Test fun `ano sem viagem concluida nao tem retrospectiva`() {
        val r = RetrospectiveCalculator.calculate(input(listOf(trip(1, "2027-03-01", "2027-03-05", gru))), 2026, LocalDate.parse("2027-01-01"))
        assertNull(r)
    }

    @Test fun `o mesmo historico gera anos diferentes`() {
        val hist = input(listOf(
            trip(1, "2025-05-01", "2025-05-04", scl),
            trip(2, "2026-07-01", "2026-07-12", lis),
            trip(3, "2027-02-10", "2027-02-12", gru)
        ))
        val asOf = LocalDate.parse("2028-01-01")
        assertEquals(1, RetrospectiveCalculator.calculate(hist, 2025, asOf)!!.trips.total)
        assertEquals(2026, RetrospectiveCalculator.calculate(hist, 2026, asOf)!!.year)
        assertEquals(2028, RetrospectiveCalculator.calculate(hist, 2027, asOf)!!.nextYear)
    }

    @Test fun `viagem que atravessa o ano conta no ano em que termina, com noites recortadas`() {
        val r = RetrospectiveCalculator.calculate(input(listOf(trip(1, "2026-12-28", "2027-01-03", lis))), 2027, LocalDate.parse("2028-01-01"))!!
        assertEquals(1, r.trips.total)
        assertEquals(2, r.trips.nightsAway) // noites de 1 e 2 de janeiro
        assertEquals(listOf(Month.JANUARY), r.trips.topMonths)
        assertNull(RetrospectiveCalculator.calculate(input(listOf(trip(1, "2026-12-28", "2027-01-03", lis))), 2026, LocalDate.parse("2028-01-01")))
    }

    @Test fun `viagem ainda em andamento nao conta`() {
        val r = RetrospectiveCalculator.calculate(input(listOf(trip(1, "2026-12-30", "2026-12-31", gru))), 2026, LocalDate.parse("2026-12-31"))
        assertNull(r)
    }

    @Test fun `pais inedito ignora paises ja visitados em anos anteriores`() {
        val hist = input(listOf(
            trip(1, "2024-05-01", "2024-05-04", scl),
            trip(2, "2026-03-01", "2026-03-05", scl),
            trip(3, "2026-07-01", "2026-07-12", lis)
        ))
        val w = RetrospectiveCalculator.calculate(hist, 2026, LocalDate.parse("2027-01-01"))!!.world!!
        assertEquals("PT", w.firstTimeCountry!!.code)
        assertTrue(w.leftHomeCountry)
        assertEquals("🇵🇹", w.firstTimeCountry!!.flagEmoji)
    }

    @Test fun `ano minimo pula telas sem dado`() {
        val r = RetrospectiveCalculator.calculate(input(listOf(trip(1, "2026-03-10", "2026-03-14", gru))), 2026, LocalDate.parse("2027-01-01"))!!
        assertEquals(listOf(RetroScreen.Opening, RetroScreen.Trips, RetroScreen.Final), r.screens)
        assertTrue(r.isLight)
    }

    @Test fun `ceu exclui o aeroporto de casa e so mostra rota repetida`() {
        fun f(id: Int, d: String, o: String, de: String) = RetroFlightRecord(id.toString(), LocalDate.parse(d), o, de, null, null, "LATAM")
        val flights = listOf(f(1, "2026-02-01", "BSB", "GRU"), f(2, "2026-02-05", "GRU", "BSB"), f(3, "2026-04-01", "BSB", "GRU"), f(4, "2026-06-01", "GRU", "SDU"))
        val sky = RetrospectiveCalculator.calculate(input(listOf(trip(1, "2026-02-01", "2026-02-05", gru)), flights), 2026, LocalDate.parse("2027-01-01"))!!.sky!!
        assertEquals(listOf("GRU"), sky.favoriteAirports.map { it.iata })
        assertEquals(listOf(RouteCount("BSB", "GRU", 2)), sky.topRoutes)
        assertEquals(4, sky.favoriteAirlines.single().flights)
    }

    @Test fun `companhia e viagem do ano`() {
        val hist = input(listOf(
            trip(1, "2026-03-01", "2026-03-05", gru, companions = listOf(1)),
            trip(2, "2026-07-01", "2026-07-12", lis, companions = listOf(1, 2))
        ))
        val r = RetrospectiveCalculator.calculate(hist, 2026, LocalDate.parse("2027-01-01"))!!
        val c = r.company!!
        assertEquals(listOf("Ana"), c.topCompanionNames)
        assertEquals(2, c.tripsTogether)
        assertEquals(17, c.daysTogether)
        assertEquals(2, c.totalPeople)
        val t = r.tripsOfTheYear.single()
        assertEquals("Lisboa", t.destination.city)
        assertEquals(12, t.days)
        assertEquals(Month.JULY, t.month)
    }

    @Test fun `politica de liberacao em 1 de janeiro as 15h`() {
        assertEquals(LocalDateTime.parse("2027-01-01T15:00"), RetrospectivePolicy.releaseAt(2026))
        assertEquals(2025, RetrospectivePolicy.latestReleasedYear(LocalDateTime.parse("2027-01-01T14:59")))
        assertEquals(2026, RetrospectivePolicy.latestReleasedYear(LocalDateTime.parse("2027-01-01T15:00")))
        assertEquals(2026 to LocalDateTime.parse("2027-01-01T15:00"), RetrospectivePolicy.nextRelease(LocalDateTime.parse("2026-12-13T10:00")))
        assertEquals(2027 to LocalDateTime.parse("2028-01-01T15:00"), RetrospectivePolicy.nextRelease(LocalDateTime.parse("2027-01-01T15:00")))
        assertTrue(RetrospectivePolicy.isHighlighted(2026, LocalDateTime.parse("2027-01-20T09:00")))
        assertNotNull(RetrospectivePolicy.isHighlighted(2026, LocalDateTime.parse("2027-03-01T09:00")).takeIf { !it })
    }

    @Test fun `card da Home vai de 1 de janeiro as 15h ate 31 de janeiro as 23h59`() {
        assertFalse(RetrospectivePolicy.isHighlighted(2026, LocalDateTime.parse("2027-01-01T14:59")))
        assertTrue(RetrospectivePolicy.isHighlighted(2026, LocalDateTime.parse("2027-01-01T15:00")))
        assertTrue(RetrospectivePolicy.isHighlighted(2026, LocalDateTime.parse("2027-01-31T23:59:59")))
        assertFalse(RetrospectivePolicy.isHighlighted(2026, LocalDateTime.parse("2027-02-01T00:00")))
        // Ano seguinte: mesma regra, sem nada fixo.
        assertTrue(RetrospectivePolicy.isHighlighted(2027, LocalDateTime.parse("2028-01-15T10:00")))
        assertFalse(RetrospectivePolicy.isHighlighted(2026, LocalDateTime.parse("2028-01-15T10:00")))
    }

    @Test fun `ano de referencia na virada do ano`() {
        // 31/12 e 1º/jan antes das 15h: a última liberada ainda é a de dois anos atrás.
        assertEquals(2025, RetrospectivePolicy.latestReleasedYear(LocalDateTime.parse("2026-12-31T23:59")))
        assertEquals(2025, RetrospectivePolicy.latestReleasedYear(LocalDateTime.parse("2027-01-01T00:00")))
        assertEquals(2026, RetrospectivePolicy.latestReleasedYear(LocalDateTime.parse("2027-06-01T08:00")))
        // Instalado depois das 15h do 1º/jan: a próxima notificação é só no ano seguinte (sem retroativa).
        assertEquals(2027 to LocalDateTime.parse("2028-01-01T15:00"), RetrospectivePolicy.nextRelease(LocalDateTime.parse("2027-01-01T18:00")))
    }

    @Test fun `empate na companhia mostra todos os empatados`() {
        val hist = input(listOf(
            trip(1, "2026-03-01", "2026-03-05", gru, companions = listOf(2)),
            trip(2, "2026-07-01", "2026-07-12", lis, companions = listOf(1, 2)),
            trip(3, "2026-09-01", "2026-09-03", scl, companions = listOf(1))
        ))
        val c = RetrospectiveCalculator.calculate(hist, 2026, LocalDate.parse("2027-01-01"))!!.company!!
        assertEquals(listOf("Ana", "Bia"), c.topCompanionNames)
        assertEquals(2, c.tripsTogether)
        // Dias das viagens com qualquer um deles, cada viagem uma vez: 5 + 12 + 3.
        assertEquals(20, c.daysTogether)
        assertEquals(2, c.totalPeople)
    }

    @Test fun `empates mostram todos - mes, aeroporto, cia aerea, rota, sala, programa e viagem do ano`() {
        val trips = listOf(
            trip(1, "2026-03-01", "2026-03-05", gru),   // 4 noites em março, 5 dias
            trip(2, "2026-07-01", "2026-07-05", lis),   // 4 noites em julho, 5 dias
            trip(3, "2026-09-01", "2026-09-02", scl)
        )
        fun f(id: Int, d: String, o: String, de: String, cia: String) = RetroFlightRecord(id.toString(), LocalDate.parse(d), o, de, null, null, cia)
        val flights = listOf(
            f(1, "2026-03-01", "BSB", "GRU", "LATAM"), f(2, "2026-03-05", "GRU", "BSB", "GOL"),
            f(3, "2026-07-01", "BSB", "GRU", "LATAM"), f(4, "2026-07-05", "GRU", "BSB", "GOL"),
            // BSB é o aeroporto de casa (fica de fora); SSA empata com GRU em 4 passagens.
            f(5, "2026-09-01", "BSB", "SSA", "AZUL"), f(6, "2026-09-02", "SSA", "BSB", "AZUL"),
            f(7, "2026-09-03", "BSB", "SSA", "AZUL"), f(8, "2026-09-04", "SSA", "BSB", "AZUL")
        )
        fun v(id: Int, sala: String, prog: String) = RetroLoungeVisitRecord(id.toString(), LocalDate.parse("2026-03-01"), sala, "Sala $sala", "GRU", prog)
        val visits = listOf(v(1, "A", "PP"), v(2, "B", "DG"), v(3, "A", "DG"), v(4, "B", "PP"))
        val r = RetrospectiveCalculator.calculate(input(trips, flights, visits), 2026, LocalDate.parse("2027-01-01"))!!
        assertEquals(listOf(Month.MARCH, Month.JULY), r.trips.topMonths)
        assertEquals(listOf("GRU", "SSA"), r.sky!!.favoriteAirports.map { it.iata })
        assertEquals(listOf("AZUL"), r.sky!!.favoriteAirlines.map { it.name })
        assertEquals(listOf(RouteCount("BSB", "SSA", 2), RouteCount("SSA", "BSB", 2), RouteCount("BSB", "GRU", 2), RouteCount("GRU", "BSB", 2)).sortedBy { it.originIata + it.destinationIata }, r.sky!!.topRoutes)
        val cias = RetrospectiveCalculator.calculate(input(trips, flights.take(4), visits), 2026, LocalDate.parse("2027-01-01"))!!.sky!!
        assertEquals(listOf("GOL", "LATAM"), cias.favoriteAirlines.map { it.name })
        assertEquals(listOf("Sala A", "Sala B"), r.lounges!!.favorites.map { it.name })
        assertEquals(listOf("DG", "PP"), r.lounges!!.topPrograms)
        assertEquals(listOf("São Paulo", "Lisboa"), r.tripsOfTheYear.map { it.destination.city })
    }
}
