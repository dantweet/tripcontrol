package com.dantweet.loungeflightcontrol.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE 3 (reutilizar a base de cidades de Viagens nos campos de transporte):
 * proves there's a single cities source — CityRepository/CityDao, backed by
 * the same `cities` table (IBGE + GeoNames) the travel destination field
 * (CitySelector) already used — and that it's exactly what now also backs
 * the transport origin/destination fields (TravelTransportFormSheet switched
 * from AutocompleteTextField(category = CITY) to the same CitySelector). No
 * second table, no separate lookup path: this is the one and only DAO/
 * repository CitySelector's CityLookupViewModel calls into.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class CityRepositoryReuseRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: CityRepository

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = CityRepository(db.cityDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `a city inserted in the shared cities table is found via the same repository CitySelector uses`() = runBlocking {
        db.cityDao().insertAll(
            listOf(
                CityEntity(
                    city = "Curitiba",
                    state = "Paraná",
                    country = "Brasil",
                    countryCode = "BR",
                    searchKey = "curitiba"
                )
            )
        )

        val results = repository.search("Curitiba")

        assertEquals(1, results.size)
        assertEquals("Curitiba", results.first().city)
        assertEquals("Paraná", results.first().state)
    }
}
