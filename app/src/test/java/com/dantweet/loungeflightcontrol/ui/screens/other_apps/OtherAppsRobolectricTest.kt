package com.dantweet.loungeflightcontrol.ui.screens.other_apps

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.theme.SalasVipTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** AJUSTE (Outros Aplicativos — Rodada 02, item 1). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class)
class OtherAppsRobolectricTest {

    @Test
    fun `lista traz o Split2U com pacote, legenda e icone`() {
        val app = OtherApps.all.single()
        assertEquals("Split2U", app.name)
        assertEquals("com.split2u.app", app.packageName)
        assertEquals(R.string.other_apps_split2u_sub, app.subtitleRes)
        assertEquals(R.drawable.ic_app_split2u, app.iconRes)
    }

    @Test
    fun `links da loja usam o pacote`() {
        assertEquals("market://details?id=com.split2u.app", OtherApps.marketUri("com.split2u.app").toString())
        assertEquals("https://play.google.com/store/apps/details?id=com.split2u.app", OtherApps.webUri("com.split2u.app").toString())
    }

    @Test
    fun `toque abre a pagina do app no app da Play Store`() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        OtherApps.openStore(activity, "com.split2u.app")
        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals(Uri.parse("market://details?id=com.split2u.app"), started.data)
    }

    @Test
    fun `sem Play Store abre a pagina no navegador`() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        // Só o navegador responde: o market:// lança ActivityNotFoundException.
        shadowOf(activity.application).checkActivities(true)
        val web = Intent(Intent.ACTION_VIEW, OtherApps.webUri("com.split2u.app"))
        val info = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply { packageName = "com.example.browser"; name = "Browser" }
        }
        shadowOf(activity.packageManager).addResolveInfoForIntent(web, info)
        OtherApps.openStore(activity, "com.split2u.app")
        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Uri.parse("https://play.google.com/store/apps/details?id=com.split2u.app"), started.data)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi")
    fun `tela Outros Aplicativos renderiza no tema escuro e claro`() {
        listOf(true, false).forEach { dark ->
            val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
            val activity = controller.get()
            activity.setContent { SalasVipTheme(darkTheme = dark) { OtherAppsScreen(onBack = {}) } }
            repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200)) }
            val view = activity.window.decorView
            val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bmp))
            val out = File("build/other-apps-render").apply { mkdirs() }
            File(out, if (dark) "other_apps_dark.png" else "other_apps_light.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val colors = HashSet<Int>()
            for (y in 0 until bmp.height step 5) for (x in 0 until bmp.width step 5) colors += bmp.getPixel(x, y)
            assertTrue("tela praticamente lisa (${colors.size} cores)", colors.size > 20)
            controller.pause().stop().destroy()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }
}
