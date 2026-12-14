package com.dantweet.loungeflightcontrol.notifications

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroInput
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroInputSource
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroPlace
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroTripRecord
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveRepository
import com.dantweet.loungeflightcontrol.ui.retrospective.buildRetrospectiveShareIntent
import com.dantweet.loungeflightcontrol.ui.retrospective.clearRetrospectiveShareCache
import com.dantweet.loungeflightcontrol.ui.retrospective.shareRetrospectiveImage
import com.dantweet.loungeflightcontrol.ui.retrospective.writeRetrospectiveShareImage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * AJUSTE (Retrospectiva do ano): agendamento real no AlarmManager do Robolectric,
 * notificação com deep link, ausência de duplicatas, reinício/atualização e o
 * compartilhamento via FileProvider (cenários 2, 3, 7, 8, 9, 11, 13 e 16).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class RetrospectiveAlarmRobolectricTest {

    private lateinit var context: Context
    private lateinit var prefs: UserPreferences
    private var trips: List<RetroTripRecord> = emptyList()

    private val source = object : RetroInputSource {
        override suspend fun load() = RetroInput("Ana", trips = trips, flights = emptyList(), loungeVisits = emptyList(), companions = emptyList())
    }

    private fun scheduler() = RetrospectiveAlarmScheduler(context, prefs, RetrospectiveRepository(source))

    private fun tripIn(year: Int) = RetroTripRecord(
        "t$year", LocalDate.of(year, 5, 1), LocalDate.of(year, 5, 6), RetroPlace("Lisboa", "PT"), listOf(RetroPlace("Lisboa", "PT")), emptyList()
    )

    private fun retroAlarms() = shadowOf(context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).scheduledAlarms
        .filter { shadowOf(it.operation).savedIntent.component?.className == RetrospectiveAlarmReceiver::class.java.name }

    private fun notifications() = shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).allNotifications

    private fun millis(s: String) = LocalDateTime.parse(s).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        prefs = UserPreferences(context)
        prefs.setRetroScheduledYear(0)
        prefs.setRetroNotifiedYear(0)
    }

    @Test
    fun `agenda um unico alarme em 1 de janeiro as 15h e reagendar nao duplica`() = runBlocking {
        val s = scheduler()
        s.reconcile(LocalDateTime.parse("2026-12-13T10:00"))
        s.reconcile(LocalDateTime.parse("2026-12-20T10:00"))
        val alarms = retroAlarms()
        assertEquals(1, alarms.size)
        assertEquals(millis("2027-01-01T15:00"), alarms.single().triggerAtTime)
        assertEquals(2026, shadowOf(alarms.single().operation).savedIntent.getIntExtra(RetrospectiveAlarmScheduler.EXTRA_YEAR, -1))
    }

    @Test
    fun `disparo notifica uma vez com deep link e ja agenda o ano seguinte`() = runBlocking {
        trips = listOf(tripIn(2026))
        val s = scheduler()
        s.reconcile(LocalDateTime.parse("2026-12-13T10:00"))
        s.onAlarm(2026, LocalDateTime.parse("2027-01-01T15:00"))
        s.onAlarm(2026, LocalDateTime.parse("2027-01-01T15:00"))      // disparo repetido
        s.reconcile(LocalDateTime.parse("2027-01-01T15:05"))          // abertura do app logo depois
        val n = notifications()
        assertEquals(1, n.size)
        val extras = n.single().extras
        assertTrue(extras.getString("android.title")!!.contains("2026"))
        val content = shadowOf(n.single().contentIntent).savedIntent
        assertEquals(Intent.ACTION_VIEW, content.action)
        assertEquals(Uri.parse("loungeflightcontrol://retrospective/2026"), content.data)
        assertEquals(millis("2028-01-01T15:00"), retroAlarms().single().triggerAtTime)
    }

    @Test
    fun `ano sem viagem concluida nao notifica`() = runBlocking {
        trips = listOf(tripIn(2025))
        scheduler().onAlarm(2026, LocalDateTime.parse("2027-01-01T15:00"))
        assertTrue(notifications().isEmpty())
    }

    @Test
    fun `reinicio no dia 1 depois das 15h entrega o aviso perdido uma unica vez`() = runBlocking {
        trips = listOf(tripIn(2026))
        val s = scheduler()
        s.reconcile(LocalDateTime.parse("2026-12-30T10:00"))          // alarme de 2026 agendado
        s.reconcile(LocalDateTime.parse("2027-01-01T18:00"))          // BOOT_COMPLETED / MY_PACKAGE_REPLACED
        s.reconcile(LocalDateTime.parse("2027-01-01T18:30"))
        assertEquals(1, notifications().size)
        assertEquals(millis("2028-01-01T15:00"), retroAlarms().single().triggerAtTime)
    }

    @Test
    fun `instalacao depois das 15h do dia 1 nao recebe notificacao retroativa`() = runBlocking {
        trips = listOf(tripIn(2026))
        scheduler().reconcile(LocalDateTime.parse("2027-01-01T16:00"))
        assertTrue(notifications().isEmpty())
        assertEquals(millis("2028-01-01T15:00"), retroAlarms().single().triggerAtTime)
    }

    private fun bitmap() = android.graphics.Bitmap.createBitmap(108, 192, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()

    @Test
    fun `imagem e gravada no cache exposto e as anteriores sao apagadas`() = runBlocking {
        val dir = File(context.cacheDir, "retrospective").apply { mkdirs() }
        val old = File(dir, "antiga.png").apply { writeText("x") }
        val png = writeRetrospectiveShareImage(context, bitmap(), 2026)
        assertFalse(old.exists())
        assertEquals(dir.canonicalPath, png.parentFile!!.canonicalPath)
        assertEquals("trip-control-retrospectiva-2026.png", png.name)
        assertTrue(png.length() > 0)
        clearRetrospectiveShareCache(context)
        assertFalse(png.exists())
    }

    @Test
    fun `intent abre o seletor nativo com a imagem e permissao de leitura`() {
        val uri = Uri.parse("content://${context.packageName}.fileprovider/retrospective/x.png")
        val chooser = buildRetrospectiveShareIntent(uri, "Compartilhar")
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("image/png", send.type)
        @Suppress("DEPRECATION")
        assertEquals(uri, send.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        assertEquals(uri, send.clipData!!.getItemAt(0).uri)
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }

    // O FileProvider do androidx compara caminhos com '/': no Robolectric em Windows ele
    // nunca reconhece a pasta (mesma limitação já documentada no teste do Split2U).
    @Test
    fun `ponta a ponta pelo FileProvider`() = runBlocking {
        assumeFalse(File.separatorChar == '\\')
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        shareRetrospectiveImage(activity, bitmap(), 2026)
        val chooser = shadowOf(activity).nextStartedActivity
        @Suppress("DEPRECATION")
        val uri = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)!!
        assertEquals("${context.packageName}.fileprovider", uri.authority)
    }

    @Test
    fun `som de abertura e o mesmo recurso do EasterGG`() {
        assertEquals(com.dantweet.minigameflight.R.raw.airplane, com.dantweet.loungeflightcontrol.R.raw.airplane)
    }
}
