package com.dantweet.loungeflightcontrol.notifications

import android.app.AlarmManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroInput
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroInputSource
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.LocalDate

/**
 * Agendamento real dos alertas de voo contra o AlarmManager do Robolectric:
 * alarme exato também abaixo do Android 12 (onde não depende de permissão) e
 * voos ocultos de "Voos Ativos" fora da reconciliação.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class FlightAlarmSchedulingRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var notificationManager: FlightNotificationManager
    private val airline = AirlineEntity(iata = "LA", name = "LATAM", checkinNacionalHours = 48, checkinInternacionalHours = 48)

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        notificationManager = FlightNotificationManager(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun futureFlight(id: String, hidden: Boolean = false) = FlightEntity(
        id = id,
        airlineIata = "LA",
        flightNumber = "LA1234",
        date = LocalDate.now().plusDays(10).toString(),
        originIata = "GRU",
        destinationIata = "BSB",
        departureTimeLocal = "10:00",
        isInternational = false,
        flightType = "IDA",
        createdAt = 0L,
        hiddenFromActive = hidden
    )

    private companion object {
        /** 4 alertas + 2 consultas de portão (antes de "ir para o aeroporto" e de "Embarque aberto"). */
        const val ALERTS_PER_FLIGHT = 6
    }

    // AJUSTE (Retrospectiva do ano): o alarme anual da retrospectiva, que a reconciliação
    // também reafirma, fica fora da contagem dos alertas de voo.
    private fun scheduledAlarms() =
        shadowOf(context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).scheduledAlarms
            .filter { shadowOf(it.operation).savedIntent.component?.className != RetrospectiveAlarmReceiver::class.java.name }

    @Test
    @Config(sdk = [30])
    fun `below Android 12 flight alerts are exact alarms`() {
        notificationManager.scheduleAlertsForFlight(futureFlight("f1"), airline)

        val alarms = scheduledAlarms()
        assertEquals(ALERTS_PER_FLIGHT, alarms.size)
        assertTrue("every alert must be exact (window 0)", alarms.all { it.windowLengthMs == 0L })
    }

    @Test
    fun `on Android 12+ with exact alarms allowed flight alerts are exact`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        notificationManager.scheduleAlertsForFlight(futureFlight("f1"), airline)

        val alarms = scheduledAlarms()
        assertEquals(ALERTS_PER_FLIGHT, alarms.size)
        assertTrue(alarms.all { it.windowLengthMs == 0L })
    }

    @Test
    fun `on Android 12+ without exact alarm permission alerts fall back to inexact`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        notificationManager.scheduleAlertsForFlight(futureFlight("f1"), airline)

        val alarms = scheduledAlarms()
        assertEquals(ALERTS_PER_FLIGHT, alarms.size)
        assertTrue(alarms.none { it.windowLengthMs == 0L })
    }

    @Test
    fun `reconciliation skips hidden flights and cancels alerts they still had`() = runBlocking {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        db.airlineDao().insert(airline)
        val visible = futureFlight("visible")
        val hidden = futureFlight("hidden", hidden = true)
        db.flightDao().insert(visible)
        db.flightDao().insert(hidden)
        // Left over from a version that still rescheduled hidden flights.
        notificationManager.scheduleAlertsForFlight(hidden, airline)
        assertEquals(ALERTS_PER_FLIGHT, scheduledAlarms().size)

        AlarmReconciler(
            flightRepository = FlightRepository(db.flightDao()),
            airlineRepository = AirlineRepository(db.airlineDao(), UserPreferences(context)),
            travelRepository = TravelRepository(db.travelDao()),
            notificationManager = notificationManager,
            retrospectiveAlarmScheduler = RetrospectiveAlarmScheduler(
                context, UserPreferences(context),
                RetrospectiveRepository(object : RetroInputSource {
                    override suspend fun load() = RetroInput("", trips = emptyList(), flights = emptyList(), loungeVisits = emptyList(), companions = emptyList())
                })
            )
        ).rescheduleAll()

        assertEquals("only the visible flight's alerts remain", ALERTS_PER_FLIGHT, scheduledAlarms().size)
        notificationManager.cancelAlertsForFlight(visible.id)
        assertEquals("the remaining alerts belonged to the visible flight", 0, scheduledAlarms().size)
    }
}
