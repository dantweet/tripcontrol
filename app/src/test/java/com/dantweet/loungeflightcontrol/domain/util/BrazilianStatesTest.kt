package com.dantweet.loungeflightcontrol.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

class BrazilianStatesTest {

    @Test
    fun `strips UF suffix when it matches the given state`() {
        assertEquals("Curitiba", stripRedundantCityUfSuffix("Curitiba, PR", "Paraná"))
    }

    @Test
    fun `leaves city already in the correct format unchanged`() {
        assertEquals("Curitiba", stripRedundantCityUfSuffix("Curitiba", "Paraná"))
    }

    @Test
    fun `works for any UF, not just PR`() {
        assertEquals("Salvador", stripRedundantCityUfSuffix("Salvador, BA", "Bahia"))
    }

    @Test
    fun `works for Distrito Federal`() {
        assertEquals("Brasília", stripRedundantCityUfSuffix("Brasília, DF", "Distrito Federal"))
    }

    @Test
    fun `leaves city unchanged when there is no separator`() {
        assertEquals("Curitiba", stripRedundantCityUfSuffix("Curitiba", null))
    }

    @Test
    fun `does not strip a suffix that does not match the given state`() {
        assertEquals("Curitiba, PR", stripRedundantCityUfSuffix("Curitiba, PR", "Bahia"))
    }

    @Test
    fun `does not strip when state is blank`() {
        assertEquals("Curitiba, PR", stripRedundantCityUfSuffix("Curitiba, PR", ""))
    }

    @Test
    fun `does not strip a suffix that is not a real UF`() {
        assertEquals("Curitiba, Centro", stripRedundantCityUfSuffix("Curitiba, Centro", "Paraná"))
    }

    @Test
    fun `handles a city name that itself contains multiple words before the UF`() {
        assertEquals("São Paulo", stripRedundantCityUfSuffix("São Paulo, SP", "São Paulo"))
    }

    // AJUSTE 4 (Sala VIP detail screen shows Cidade, Estado, País): exercises the
    // exact function LoungeDetailScreen's NameAndCity now calls with
    // sala.cidade/estado/pais — the same helper CitySelector already uses in the
    // Sala VIP registration, so this also documents/locks the format both share.
    @Test
    fun `formats city, state and country exactly as shown in the Sala VIP detail screen`() {
        assertEquals("Rio de Janeiro, RJ, Brasil", formatCityStateCountry("Rio de Janeiro", "Rio de Janeiro", "Brasil"))
        assertEquals("Brasília, DF, Brasil", formatCityStateCountry("Brasília", "Distrito Federal", "Brasil"))
    }

    @Test
    fun `formats without state when estado is blank, still including city and country`() {
        assertEquals("Miami, Estados Unidos", formatCityStateCountry("Miami", "", "Estados Unidos"))
    }

    // AJUSTE (Cidade/Estado/País na Hospedagem): TravelLodgingFormSheet's prefill
    // now feeds TravelEntity.destinationState (already-existing structured UF,
    // from the cities table) into this exact function — same helper/format used
    // everywhere else in the app, locking the task's own worked example.
    @Test
    fun `formats the lodging default location exactly as the task example — Cidade, UF, Pais`() {
        assertEquals("Caldas Novas, GO, Brasil", formatCityStateCountry("Caldas Novas", "Goiás", "Brasil"))
    }
}
