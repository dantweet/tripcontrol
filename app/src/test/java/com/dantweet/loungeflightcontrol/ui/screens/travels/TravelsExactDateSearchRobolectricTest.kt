package com.dantweet.loungeflightcontrol.ui.screens.travels

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.repository.TravelDestinationRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE (busca de viagens por data exata): DD/MM/AAAA typed in the existing
 * search field matches every travel whose [start, end] range contains that
 * date (inclusive on both ends) — see [TravelsViewModel].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class TravelsExactDateSearchRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var viewModel: TravelsViewModel

    private fun travel(id: String, start: String, end: String) = TravelEntity(
        id = id,
        destinationCity = "City $id",
        startDate = start,
        endDate = end,
        createdAt = 0L
    )

    @Before
    fun setup() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val travelRepository = TravelRepository(db.travelDao())
        travelRepository.save(travel("range_containing", "2024-08-25", "2024-08-29"))
        travelRepository.save(travel("range_start_match", "2024-08-22", "2024-08-25"))
        travelRepository.save(travel("range_end_match", "2024-08-20", "2024-08-25"))
        travelRepository.save(travel("single_day_match", "2024-08-25", "2024-08-25"))
        travelRepository.save(travel("wide_range_match", "2024-08-20", "2024-08-30"))
        travelRepository.save(travel("before_range_no_match", "2024-08-20", "2024-08-24"))
        travelRepository.save(travel("after_range_no_match", "2024-08-26", "2024-08-30"))
        travelRepository.save(travel("named_paris_trip", "2025-01-01", "2025-01-10").copy(name = "Paris"))

        viewModel = TravelsViewModel(travelRepository, TravelDestinationRepository(db.travelDestinationDao()))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        db.close()
    }

    private fun search(query: String) = runBlocking {
        viewModel.setQuery(query)
        // hasAnyTravels distinguishes the real (DB-loaded) emission from the
        // StateFlow's placeholder initialValue, which also has query == "".
        val state = viewModel.uiState.first { it.query == query && it.hasAnyTravels }
        (state.upcomingTravels + state.pastTravels).map { it.id }.toSet()
    }

    @Test
    fun `exact date search matches every travel whose range contains that date, inclusive on both ends`() {
        val ids = search("25/08/2024")
        assertEquals(
            setOf("range_containing", "range_start_match", "range_end_match", "single_day_match", "wide_range_match"),
            ids
        )
    }

    @Test
    fun `exact date search excludes travels entirely before the searched date`() {
        assertTrue("before_range_no_match" !in search("25/08/2024"))
    }

    @Test
    fun `exact date search excludes travels entirely after the searched date`() {
        assertTrue("after_range_no_match" !in search("25/08/2024"))
    }

    @Test
    fun `existing free-text search by name still works unchanged`() {
        assertEquals(setOf("named_paris_trip"), search("Paris"))
    }

    @Test
    fun `empty query still returns every travel, unchanged`() {
        assertEquals(8, search("").size)
    }

    // AJUSTE (contador de viagens): "xx viagens registradas" é o total cadastrado,
    // não muda com a busca.
    @Test
    fun `total registered count ignores the search filter`() = runBlocking {
        viewModel.setQuery("Paris")
        val state = viewModel.uiState.first { it.query == "Paris" && it.hasAnyTravels }
        assertEquals(1, state.upcomingTravels.size + state.pastTravels.size)
        assertEquals(8, state.totalCount)
    }
}
