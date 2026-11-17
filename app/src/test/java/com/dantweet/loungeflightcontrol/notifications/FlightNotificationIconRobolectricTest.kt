package com.dantweet.loungeflightcontrol.notifications

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pequeno ícone das notificações de voo: a notificação continua sendo montada como antes
 * (canal, prioridade, textos, auto-cancelamento, ícone) e o avião do ícone aponta para a
 * direita — conferido pixel a pixel no vetor renderizado.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FlightNotificationIconRobolectricTest {

    private lateinit var context: Context
    private lateinit var manager: NotificationManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        FlightNotificationManager(context).createChannel()
    }

    private fun fire(notifId: Int, title: String, body: String): Notification {
        val intent = Intent(context, FlightAlarmReceiver::class.java).apply {
            putExtra(FlightAlarmReceiver.EXTRA_NOTIF_ID, notifId)
            putExtra(FlightAlarmReceiver.EXTRA_TITLE, title)
            putExtra(FlightAlarmReceiver.EXTRA_BODY, body)
            putExtra(FlightAlarmReceiver.EXTRA_DEEP_LINK_URI, "loungeflightcontrol://flights")
        }
        FlightAlarmReceiver().onReceive(context, intent)
        val notification = shadowOf(manager).getNotification(notifId)
        assertNotNull("notification $notifId was posted", notification)
        return notification!!
    }

    @Test
    fun `every flight notification is still built the same way and uses the flight small icon`() {
        // Os quatro tipos de alerta passam pelo mesmo receiver; só título/corpo/id mudam.
        val cases = listOf(
            Triple(101, "Check-in aberto", "LA3000 GRU → SDU"),
            Triple(102, "Embarque em breve", "LA3000 sai às 10:00"),
            Triple(103, "Embarque aberto", "Dirija-se ao portão"),
            Triple(104, "Seu voo é amanhã", "LA3000 às 10:00")
        )
        cases.forEach { (id, title, body) ->
            val n = fire(id, title, body)
            assertEquals(R.drawable.ic_flight_notif, n.smallIcon.resId)
            assertEquals(FlightNotificationManager.CHANNEL_ID, n.channelId)
            assertEquals(title, n.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
            assertEquals(body, n.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
            assertEquals(body, n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString())
            assertTrue("auto-cancel preserved", n.flags and Notification.FLAG_AUTO_CANCEL != 0)
            @Suppress("DEPRECATION")
            assertEquals(Notification.PRIORITY_HIGH, n.priority)
            assertNotNull(n.contentIntent)
        }
        assertEquals(cases.size, shadowOf(manager).allNotifications.size)
    }

    @Test
    fun `expired alarm is still discarded without a notification`() {
        val intent = Intent(context, FlightAlarmReceiver::class.java).apply {
            putExtra(FlightAlarmReceiver.EXTRA_NOTIF_ID, 200)
            putExtra(FlightAlarmReceiver.EXTRA_TITLE, "t")
            putExtra(FlightAlarmReceiver.EXTRA_BODY, "b")
            putExtra(FlightAlarmReceiver.EXTRA_EXPIRES_AT_MILLIS, System.currentTimeMillis() - 60_000L)
        }
        FlightAlarmReceiver().onReceive(context, intent)
        assertEquals(0, shadowOf(manager).allNotifications.size)
    }

    @Test
    fun `small icon is a monochrome plane pointing to the right`() {
        val size = 240 // 10 px por unidade do viewport 24x24
        val drawable = ContextCompat.getDrawable(context, R.drawable.ic_flight_notif)
        assertNotNull(drawable)
        drawable!!
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))

        fun alpha(x: Double, y: Double) = (bitmap.getPixel((x * 10).toInt(), (y * 10).toInt()) ushr 24)
        fun opaque(x: Double, y: Double) = alpha(x, y) > 200
        fun clear(x: Double, y: Double) = alpha(x, y) < 50

        // Nariz à direita, no eixo horizontal central; nada no topo (onde ficava o nariz antes).
        assertTrue("nose on the right", opaque(21.0, 12.0))
        assertTrue("no nose on top", clear(12.0, 3.0))
        // Cauda (estabilizadores largos) à esquerda; ao lado do nariz, só fuselagem estreita.
        assertTrue("tail fin on the left", opaque(3.0, 9.0))
        assertTrue("narrow fuselage next to the nose", clear(21.0, 9.0))
        // Asas abertas para cima e para baixo, mais perto da cauda.
        assertTrue("upper wing tip", opaque(8.7, 3.5))
        assertTrue("lower wing tip", opaque(8.7, 20.5))

        // Monocromático: todo pixel visível é branco (o sistema usa só o alfa e aplica a cor).
        var visible = 0
        for (x in 0 until size) for (y in 0 until size) {
            val p = bitmap.getPixel(x, y)
            if (p ushr 24 > 0) {
                visible++
                assertEquals("white only", 0xFFFFFF, p and 0xFFFFFF)
            }
        }
        assertTrue(visible > 0)
    }
}
