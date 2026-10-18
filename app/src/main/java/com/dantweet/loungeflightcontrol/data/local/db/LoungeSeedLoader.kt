package com.dantweet.loungeflightcontrol.data.local.db

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LoungeSeedLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    fun loadLounges(): List<LoungeSeedDto> = load("lounges_seed.json")

    fun loadLoungePrograms(): List<LoungeProgramSeedDto> = load("lounge_programs_seed.json")

    fun loadLoungeAmenities(): List<LoungeAmenitySeedDto> = load("lounge_amenities_seed.json")

    fun loadCities(): List<CitySeedDto> = load("cities.json")

    private inline fun <reified T> load(fileName: String): List<T> =
        try {
            val text = context.assets.open(fileName).bufferedReader().use { it.readText() }
            json.decodeFromString(text)
        } catch (_: Exception) {
            emptyList()
        }
}
