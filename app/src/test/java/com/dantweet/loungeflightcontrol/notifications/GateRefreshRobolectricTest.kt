package com.dantweet.loungeflightcontrol.notifications

import android.app.AlarmManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.flight.FlightLookupProvider
import com.dantweet.loungeflightcontrol.data.flight.FlightLookupResult
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.departureInstantMillis
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.AirlineRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.LocalDate

/** AJUSTE (Portão de embarque, Rodada 07): regras de decisão, textos e as consultas de 1 min antes. */
@RunWith(RobolectricTestRunner::class)
// "pt" não tem pasta própria: cai em values/ (português), igual ao app em pt-BR.
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "pt")
class GateRefreshRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var notificationManager: FlightNotificationManager
    private lateinit var refresher: GateRefresher
    private val airline = AirlineEntity(iata = "LA", name = "LATAM", checkinNacionalHours = 48, checkinInternacionalHours = 48)

    @Before
    fun setup() = runBlocking {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        db.airlineDao().insert(airline)
        notificationManager = FlightNotificationManager(context, gateEnabled = true)
        refresher = GateRefresher(
            FlightRepository(db.flightDao()),
            AirlineRepository(db.airlineDao(), UserPreferences(context)),
            TravelRepository(db.travelDao()),
            FlightApiPreferences(context),
            notificationManager
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun flight(gate: String? = null, international: Boolean = false, departure: String = "10:00") = FlightEntity(
        id = "f1", airlineIata = "LA", flightNumber = "LA3456",
        date = LocalDate.now().plusDays(10).toString(),
        originIata = "GRU", destinationIata = "SDU", departureTimeLocal = departure,
        isInternational = international, flightType = "IDA", createdAt = 0L, gate = gate
    )

    private fun provider(gate: String?) = object : FlightLookupProvider {
        var calls = 0
        override suspend fun lookup(airlineCode: String, flightNumber: String, date: LocalDate, withGate: Boolean, origin: String?): FlightLookupResult {
            calls++
            assertEquals("LA", airlineCode)
            assertEquals("3456", flightNumber)
            assertTrue("a consulta das notificações pede o portão ao servidor", withGate)
            return FlightLookupResult("GRU", "SDU", "10:00", "BR", "BR", gate = gate)
        }
    }

    private val failingProvider = object : FlightLookupProvider {
        override suspend fun lookup(airlineCode: String, flightNumber: String, date: LocalDate, withGate: Boolean, origin: String?): FlightLookupResult? =
            throw java.io.IOException("offline")
    }

    private fun alarms() = shadowOf(context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).scheduledAlarms

    private fun bodyAt(triggerAt: Long): String? = alarms()
        .firstOrNull { it.triggerAtMs == triggerAt && shadowOf(it.operation).savedIntent.hasExtra(FlightAlarmReceiver.EXTRA_BODY) }
        ?.let { shadowOf(it.operation).savedIntent.getStringExtra(FlightAlarmReceiver.EXTRA_BODY) }

    private fun airportAt(f: FlightEntity) = f.departureInstantMillis()!! - 3 * 3_600_000L
    private fun openAt(f: FlightEntity) = f.departureInstantMillis()!! - 50 * 60_000L
    private fun closingAt(f: FlightEntity) = f.departureInstantMillis()!! - 30 * 60_000L

    private val airportSemPortao = "Seu voo para Rio de Janeiro (SDU) sai às 10h."
    private val openSemPortao = "Seu voo para Rio de Janeiro (SDU) sai às 10h."
    private val closingSemPortao = "Seu voo para Rio de Janeiro (SDU) sai às 10h. Corra!"

    // ── Regras puras ───────────────────────────────────────────

    @Test
    fun `aeroporto e embarque aberto usam o portao da API e gravam quando muda`() {
        for (alert in listOf(BoardingAlert.AIRPORT, BoardingAlert.OPEN)) {
            assertEquals(GateDecision("12", "12"), decideGate(alert, "N/A", "12"))
            assertEquals(GateDecision("14", "14"), decideGate(alert, "12", "14"))
            assertEquals(GateDecision(null, "12"), decideGate(alert, "12", "12"))
            assertEquals("sem API mantém o portão já salvo", GateDecision(null, "12"), decideGate(alert, "12", null))
            assertEquals(GateDecision(null, null), decideGate(alert, "N/A", null))
            assertEquals(GateDecision(null, null), decideGate(alert, null, " "))
        }
    }

    @Test
    fun `embarque encerrando nao consulta e usa o portao salvo`() {
        assertNull(BoardingAlert.CLOSING.refreshRequestOffset)
        assertEquals(GateDecision(null, "12"), decideGate(BoardingAlert.CLOSING, "12", "14"))
        assertEquals(GateDecision(null, null), decideGate(BoardingAlert.CLOSING, "N/A", "12"))
    }

    // ── Agendamento ────────────────────────────────────────────

    @Test
    fun `consultas so antes de ir para o aeroporto e do embarque aberto`() {
        assertEquals("o app sai com o portão ligado", true, GateFeature.ENABLED)
        val f = flight()
        notificationManager.scheduleAlertsForFlight(f, airline)
        val times = alarms().map { it.triggerAtMs }.toSet()
        val dep = f.departureInstantMillis()!!
        val expected = setOf(
            dep - 48 * 3_600_000L, airportAt(f), openAt(f), closingAt(f),
            airportAt(f) - 60_000L, openAt(f) - 60_000L
        )
        assertEquals(expected, times)

        notificationManager.cancelAlertsForFlight(f.id)
        assertEquals(0, alarms().size)
    }

    @Test
    fun `voo internacional consulta 4h01 e 81 min antes`() {
        val f = flight(international = true)
        notificationManager.scheduleAlertsForFlight(f, airline)
        val dep = f.departureInstantMillis()!!
        val times = alarms().map { it.triggerAtMs }.toSet()
        assertTrue(dep - 4 * 3_600_000L - 60_000L in times)
        assertTrue(dep - 80 * 60_000L - 60_000L in times)
        assertTrue("sem consulta antes do embarque encerrando", dep - 50 * 60_000L - 60_000L !in times)
    }

    @Test
    fun `textos com o portao salvo, inclusive no embarque encerrando`() {
        val f = flight(gate = "12")
        notificationManager.scheduleAlertsForFlight(f, airline)
        assertEquals("Seu voo para Rio de Janeiro (SDU) sai do Portão 12 às 10h.", bodyAt(airportAt(f)))
        assertEquals("Seu voo para Rio de Janeiro (SDU) sai do Portão 12 às 10h.", bodyAt(openAt(f)))
        assertEquals("Seu voo para Rio de Janeiro (SDU) sai do Portão 12 às 10h. Corra!", bodyAt(closingAt(f)))

        notificationManager.cancelAlertsForFlight(f.id)
        val semPortao = flight(gate = "N/A")
        notificationManager.scheduleAlertsForFlight(semPortao, airline)
        assertEquals(airportSemPortao, bodyAt(airportAt(semPortao)))
        assertEquals(openSemPortao, bodyAt(openAt(semPortao)))
        assertEquals(closingSemPortao, bodyAt(closingAt(semPortao)))
    }

    @Test
    fun `rodada 08 - horario com minutos no texto com portao e sem portao inalterado`() {
        val f = flight(gate = "5", departure = "09:35")
        notificationManager.scheduleAlertsForFlight(f, airline)
        assertEquals("Seu voo para Rio de Janeiro (SDU) sai do Portão 5 às 09h35.", bodyAt(airportAt(f)))

        notificationManager.cancelAlertsForFlight(f.id)
        val semPortao = flight(departure = "09:35")
        notificationManager.scheduleAlertsForFlight(semPortao, airline)
        assertEquals("Seu voo para Rio de Janeiro (SDU) sai às 09h35.", bodyAt(airportAt(semPortao)))
    }

    @Test
    fun `rodada 10 - titulos com o numero do voo e destino fora da tabela so com a sigla`() {
        notificationManager.scheduleAlertsForFlight(flight(gate = "5"), airline)
        val titles = alarms().mapNotNull { shadowOf(it.operation).savedIntent.getStringExtra(FlightAlarmReceiver.EXTRA_TITLE) }.toSet()
        assertTrue(titles.toString(), "Hora de ir para o aeroporto • LA3456" in titles)
        assertTrue(titles.toString(), "Embarque aberto • LA3456" in titles)
        assertTrue(titles.toString(), "Embarque encerrando • LA3456" in titles)

        notificationManager.cancelAlertsForFlight("f1")
        val unknown = flight(gate = "5").copy(destinationIata = "QQZ")
        notificationManager.scheduleAlertsForFlight(unknown, airline)
        assertEquals("Seu voo para QQZ sai do Portão 5 às 10h.", bodyAt(airportAt(unknown)))
    }

    @Test
    @Config(qualifiers = "en")
    fun `rodada 08 - textos com portao em ingles`() {
        val f = flight(gate = "5", departure = "09:00")
        notificationManager.scheduleAlertsForFlight(f, airline)
        assertEquals("Your flight to Rio de Janeiro (SDU) departs from Gate 5 at 9:00.", bodyAt(airportAt(f)))
        assertEquals("Your flight to Rio de Janeiro (SDU) departs from Gate 5 at 9:00.", bodyAt(openAt(f)))
        assertEquals("Your flight to Rio de Janeiro (SDU) departs from Gate 5 at 9:00. Hurry!", bodyAt(closingAt(f)))
    }

    @Test
    @Config(qualifiers = "es")
    fun `rodada 08 - textos com portao em espanhol`() {
        val f = flight(gate = "5", departure = "09:35")
        notificationManager.scheduleAlertsForFlight(f, airline)
        assertEquals("Su vuelo a Rio de Janeiro (SDU) sale de la Puerta 5 a las 09h35.", bodyAt(airportAt(f)))
        assertEquals("Su vuelo a Rio de Janeiro (SDU) sale de la Puerta 5 a las 09h35.", bodyAt(openAt(f)))
        assertEquals("Su vuelo a Rio de Janeiro (SDU) sale de la Puerta 5 a las 09h35. ¡Apúrese!", bodyAt(closingAt(f)))
    }

    @Test
    fun `com o portao desligado nao ha consultas e os textos saem sem numero`() {
        val off = FlightNotificationManager(context, gateEnabled = false)
        val f = flight(gate = "12")
        off.scheduleAlertsForFlight(f, airline)
        assertEquals("só os 4 alertas de sempre", 4, alarms().size)
        assertEquals(airportSemPortao, bodyAt(airportAt(f)))
        assertEquals(openSemPortao, bodyAt(openAt(f)))
        assertEquals(closingSemPortao, bodyAt(closingAt(f)))
    }

    // ── Consultas de 1 min antes ───────────────────────────────

    @Test
    fun `antes de ir para o aeroporto grava o portao e atualiza este e os alertas seguintes`() = runBlocking {
        val f = flight()
        db.flightDao().insert(f)
        notificationManager.scheduleAlertsForFlight(f, airline)
        val api = provider("5")

        refresher.refresh(f.id, BoardingAlert.AIRPORT, api)

        assertEquals(1, api.calls)
        assertEquals("5", db.flightDao().getById(f.id)!!.gate)
        assertEquals("Seu voo para Rio de Janeiro (SDU) sai do Portão 5 às 10h.", bodyAt(airportAt(f)))
        assertEquals("Seu voo para Rio de Janeiro (SDU) sai do Portão 5 às 10h.", bodyAt(openAt(f)))
        assertEquals("Seu voo para Rio de Janeiro (SDU) sai do Portão 5 às 10h. Corra!", bodyAt(closingAt(f)))
        assertEquals("os alertas continuam únicos e nos mesmos horários", 6, alarms().size)
    }

    @Test
    fun `antes do embarque aberto consulta de novo e troca o portao salvo`() = runBlocking {
        val f = flight(gate = "5")
        db.flightDao().insert(f)
        notificationManager.scheduleAlertsForFlight(f, airline)

        refresher.refresh(f.id, BoardingAlert.OPEN, provider("7"))

        assertEquals("7", db.flightDao().getById(f.id)!!.gate)
        assertEquals("Seu voo para Rio de Janeiro (SDU) sai do Portão 7 às 10h.", bodyAt(openAt(f)))
        assertEquals("Seu voo para Rio de Janeiro (SDU) sai do Portão 7 às 10h. Corra!", bodyAt(closingAt(f)))
    }

    @Test
    fun `embarque encerrando nunca consulta a API`() = runBlocking {
        val f = flight(gate = "5")
        db.flightDao().insert(f)
        val api = provider("9")
        refresher.refresh(f.id, BoardingAlert.CLOSING, api)
        assertEquals(0, api.calls)
        assertEquals("5", db.flightDao().getById(f.id)!!.gate)
    }

    @Test
    fun `falha na API mantem o cadastro e os textos sem informacao nova`() = runBlocking {
        val f = flight()
        db.flightDao().insert(f)
        notificationManager.scheduleAlertsForFlight(f, airline)

        refresher.refresh(f.id, BoardingAlert.AIRPORT, failingProvider)
        refresher.refresh(f.id, BoardingAlert.OPEN, provider(null))

        assertNull(db.flightDao().getById(f.id)!!.gate)
        assertEquals(airportSemPortao, bodyAt(airportAt(f)))
        assertEquals(openSemPortao, bodyAt(openAt(f)))
        assertEquals(closingSemPortao, bodyAt(closingAt(f)))
    }

    @Test
    fun `voo oculto nao consulta nem reagenda`() = runBlocking {
        val f = flight().copy(hiddenFromActive = true)
        db.flightDao().insert(f)
        val api = provider("12")
        refresher.refresh(f.id, BoardingAlert.OPEN, api)
        assertEquals(0, api.calls)
        assertEquals(0, alarms().size)
        assertNull(db.flightDao().getById(f.id)!!.gate)
    }
}
