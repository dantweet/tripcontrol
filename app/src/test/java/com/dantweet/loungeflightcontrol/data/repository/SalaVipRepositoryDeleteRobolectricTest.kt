package com.dantweet.loungeflightcontrol.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE 1 (Salas VIP padrão não podem ser excluídas): proves the persistence
 * layer itself refuses to delete a standard lounge, regardless of what any
 * screen/ViewModel does — and that a user-created lounge is unaffected,
 * deleting exactly as before.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SalaVipRepositoryDeleteRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: SalaVipRepository

    private val standardLounge = SalaVipEntity(
        id = "seed_bsb_vip_club_dom",
        nome = "VIP Club Doméstica",
        codigoIATA = "BSB",
        cidade = "Brasília",
        isCustom = false
    )

    private val customLounge = SalaVipEntity(
        id = "user_created_lounge_1",
        nome = "Minha Sala Particular",
        codigoIATA = "GRU",
        cidade = "São Paulo",
        isCustom = true
    )

    @Before
    fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = SalaVipRepository(db.salaVipDao())

        db.salaVipDao().insertSala(standardLounge)
        db.salaVipDao().insertSala(customLounge)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `standard lounge cannot be deleted`() = runBlocking {
        repository.deleteSala(standardLounge)

        assertNotNull("standard lounge must survive the delete call", db.salaVipDao().getSalaById(standardLounge.id))
    }

    @Test
    fun `user-created lounge can be deleted normally`() = runBlocking {
        repository.deleteSala(customLounge)

        assertNull("custom lounge must actually be removed", db.salaVipDao().getSalaById(customLounge.id))
    }
}
