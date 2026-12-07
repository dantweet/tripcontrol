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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.LocalDate

/** AJUSTE (Portão de embarque): regras de decisão, textos e a consulta de 1 min antes. */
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
        // Portão inativado no app (GateFeature); aqui ligado para testar a lógica pronta.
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

    private fun flight(gate: String? = null, international: Boolean = false) = FlightEntity(
        id = "f1", airlineIata = "LA", flightNumber = "LA3456",
        date = LocalDate.now().plusDays(10).toString(),
        originIata = "GRU", destinationIata = "SDU", departureTimeLocal = "10:00",
        isInternational = international, flightType = "IDA", createdAt = 0L, gate = gate
    )

    private fun provider(gate: String?) = object : FlightLookupProvider {
        var calls = 0
        override suspend fun lookup(airlineCode: String, flightNumber: String, date: LocalDate): FlightLookupResult {
            calls++
            assertEquals("LA", airlineCode)
            assertEquals("3456", flightNumber)
            return FlightLookupResult("GRU", "SDU", "10:00", "BR", "BR", gate = gate)
        }
    }

    private val failingProvider = object : FlightLookupProvider {
        override suspend fun lookup(airlineCode: String, flightNumber: String, date: LocalDate): FlightLookupResult? =
            throw java.io.IOException("offline")
    }

    private fun alarms() = shadowOf(context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).scheduledAlarms

    private fun bodyAt(triggerAt: Long): String? = alarms()
        .firstOrNull { it.triggerAtMs == triggerAt && shadowOf(it.operation).savedIntent.hasExtra(FlightAlarmReceiver.EXTRA_BODY) }
        ?.let { shadowOf(it.operation).savedIntent.getStringExtra(FlightAlarmReceiver.EXTRA_BODY) }

    private fun openAt(f: FlightEntity) = f.departureInstantMillis()!! - 50 * 60_000L
    private fun closingAt(f: FlightEntity) = f.departureInstantMillis()!! - 30 * 60_000L

    // ── Regras puras ───────────────────────────────────────────

    @Test
    fun `embarque aberto usa o portao da API e grava quando muda`() {
        assertEquals(GateDecision("12", "12"), decideGate(BoardingAlert.OPEN, "N/A", "12"))
        assertEquals(GateDecision("14", "14"), decideGate(BoardingAlert.OPEN, "12", "14"))
        assertEquals(GateDecision(null, "12"), decideGate(BoardingAlert.OPEN, "12", "12"))
        assertEquals("sem API mantém o portão já cadastrado", GateDecision(null, "12"), decideGate(BoardingAlert.OPEN, "12", null))
        assertEquals(GateDecision(null, null), decideGate(BoardingAlert.OPEN, "N/A", null))
        assertEquals(GateDecision(null, null), decideGate(BoardingAlert.OPEN, null, " "))
    }

    @Test
    fun `embarque encerrando so mostra o portao quando ele mudou`() {
        assertEquals(GateDecision("14", "14"), decideGate(BoardingAlert.CLOSING, "12", "14"))
        assertEquals(GateDecision("12", "12"), decideGate(BoardingAlert.CLOSING, "N/A", "12"))
        assertEquals(GateDecision(null, null), decideGate(BoardingAlert.CLOSING, "12", "12"))
        assertEquals(GateDecision(null, null), decideGate(BoardingAlert.CLOSING, "12", null))
        assertEquals(GateDecision(null, null), decideGate(BoardingAlert.CLOSING, null, "N/A"))
    }

    // ── Agendamento ────────────────────────────────────────────

    @Test
    fun `consultas de portao 1 minuto antes, sem mudar os horarios dos alertas`() {
        val f = flight()
        notificationManager.scheduleAlertsForFlight(f, airline)
        val times = alarms().map { it.triggerAtMs }.toSet()
        val dep = f.departureInstantMillis()!!
        val expected = setOf(
            dep - 48 * 3_600_000L, dep - 3 * 3_600_000L, openAt(f), closingAt(f),
            openAt(f) - 60_000L, closingAt(f) - 60_000L
        )
        assertEquals(expected, times)

        notificationManager.cancelAlertsForFlight(f.id)
        assertEquals(0, alarms().size)
    }

    @Test
    fun `textos de embarque com e sem portao`() {
        val f = flight(gate = "12")
        notificationManager.scheduleAlertsForFlight(f, airline)
        assertEquals("LATAM LA3456 (GRU→SDU) - Embarque aberto. Dirija-se ao portão 12.", bodyAt(openAt(f)))
        assertEquals("Última chamada! Voo LATAM LA3456 para SDU. Embarque encerrando. Corra!", bodyAt(closingAt(f)))

        notificationManager.cancelAlertsForFlight(f.id)
        val semPortao = flight(gate = "N/A")
        notificationManager.scheduleAlertsForFlight(semPortao, airline)
        assertEquals("LATAM LA3456 (GRU→SDU) - Embarque aberto. Dirija-se ao portão.", bodyAt(openAt(semPortao)))
    }

    @Test
    fun `com o portao inativo nao ha consultas e os textos saem sem numero`() {
        assertEquals("o app sai com o portão desligado", false, GateFeature.ENABLED)
        val off = FlightNotificationManager(context)
        val f = flight(gate = "12")
        off.scheduleAlertsForFlight(f, airline)
        assertEquals("só os 4 alertas de sempre", 4, alarms().size)
        assertEquals("LATAM LA3456 (GRU→SDU) - Embarque aberto. Dirija-se ao portão.", bodyAt(openAt(f)))
        assertEquals("Última chamada! Voo LATAM LA3456 para SDU. Embarque encerrando. Corra!", bodyAt(closingAt(f)))

        // Consulta que a v3.3.75 já tinha agendado é cancelada junto com os alertas.
        notificationManager.scheduleAlertsForFlight(f, airline)
        off.cancelAlertsForFlight(f.id)
        assertEquals(0, alarms().size)
    }

    // ── Consulta de 1 min antes ────────────────────────────────

    @Test
    fun `antes do embarque aberto atualiza o cadastro e o texto do alerta`() = runBlocking {
        val f = flight(gate = "N/A")
        db.flightDao().insert(f)
        notificationManager.scheduleAlertsForFlight(f, airline)
        val api = provider("12")

        refresher.refresh(f.id, BoardingAlert.OPEN, api)

        assertEquals(1, api.calls)
        assertEquals("12", db.flightDao().getById(f.id)!!.gate)
        assertEquals("LATAM LA3456 (GRU→SDU) - Embarque aberto. Dirija-se ao portão 12.", bodyAt(openAt(f)))
        assertEquals("o alerta continua único e no mesmo horário", 6, alarms().size)
    }

    @Test
    fun `antes do embarque encerrando mostra o portao so se mudou`() = runBlocking {
        val f = flight(gate = "12")
        db.flightDao().insert(f)
        notificationManager.scheduleAlertsForFlight(f, airline)

        refresher.refresh(f.id, BoardingAlert.CLOSING, provider("12"))
        assertEquals("Última chamada! Voo LATAM LA3456 para SDU. Embarque encerrando. Corra!", bodyAt(closingAt(f)))

        refresher.refresh(f.id, BoardingAlert.CLOSING, provider("15"))
        assertEquals("15", db.flightDao().getById(f.id)!!.gate)
        assertEquals("Última chamada! Voo LATAM LA3456 para SDU. Embarque encerrando no portão 15. Corra!", bodyAt(closingAt(f)))
    }

    @Test
    fun `falha na API mantem o cadastro e o texto sem informacao nova`() = runBlocking {
        val f = flight(gate = "N/A")
        db.flightDao().insert(f)
        notificationManager.scheduleAlertsForFlight(f, airline)

        refresher.refresh(f.id, BoardingAlert.OPEN, failingProvider)
        refresher.refresh(f.id, BoardingAlert.CLOSING, provider(null))

        assertEquals("N/A", db.flightDao().getById(f.id)!!.gate)
        assertEquals("LATAM LA3456 (GRU→SDU) - Embarque aberto. Dirija-se ao portão.", bodyAt(openAt(f)))
        assertEquals("Última chamada! Voo LATAM LA3456 para SDU. Embarque encerrando. Corra!", bodyAt(closingAt(f)))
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
