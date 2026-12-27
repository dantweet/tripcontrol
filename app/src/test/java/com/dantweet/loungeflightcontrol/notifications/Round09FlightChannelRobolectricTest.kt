package com.dantweet.loungeflightcontrol.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import androidx.test.core.app.ApplicationProvider
import com.dantweet.loungeflightcontrol.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** AJUSTE (Rodada 09, item 2): canal único das notificações de voo, com o som do avião e vibração. */
@RunWith(RobolectricTestRunner::class)
// "pt" não tem pasta própria: cai em values/ (português), igual ao app em pt-BR.
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "pt")
class Round09FlightChannelRobolectricTest {

    private lateinit var context: Context
    private lateinit var manager: NotificationManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    @Test
    fun `canal novo tem o som do aviao, vibracao e importancia alta`() {
        FlightNotificationManager(context).createChannel()

        val channel = manager.getNotificationChannel(FlightNotificationManager.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals("flight_alerts_v2", channel.id)
        assertEquals("Alertas de Voo", channel.name.toString())
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertEquals("android.resource://${context.packageName}/${R.raw.airplane}", channel.sound.toString())
        assertEquals(AudioAttributes.USAGE_NOTIFICATION, channel.audioAttributes.usage)
        assertTrue("vibração ligada", channel.shouldVibrate())
    }

    @Test
    fun `canal antigo de quem atualiza e apagado`() {
        manager.createNotificationChannel(
            NotificationChannel(FlightNotificationManager.LEGACY_CHANNEL_ID, "Alertas de Voo", NotificationManager.IMPORTANCE_HIGH)
        )
        assertNotNull(manager.getNotificationChannel(FlightNotificationManager.LEGACY_CHANNEL_ID))

        FlightNotificationManager(context).createChannel()

        assertNull("canal antigo apagado", manager.getNotificationChannel(FlightNotificationManager.LEGACY_CHANNEL_ID))
        assertNotNull(manager.getNotificationChannel(FlightNotificationManager.CHANNEL_ID))
        assertEquals("só o canal novo de voo", 1, manager.notificationChannels.count { it.id.startsWith("flight_alerts") })
    }

    @Test
    fun `criar o canal de novo, a cada abertura do app, nao duplica nem falha`() {
        repeat(3) { FlightNotificationManager(context).createChannel() }
        assertEquals(1, manager.notificationChannels.count { it.id.startsWith("flight_alerts") })
    }
}
