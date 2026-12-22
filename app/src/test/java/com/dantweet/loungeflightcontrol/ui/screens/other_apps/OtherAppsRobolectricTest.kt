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

/** AJUSTE (Outros Aplicativos — Rodada 02, item 1; Rodada 03, itens 1–5). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class)
class OtherAppsRobolectricTest {

    @Test
    fun `lista traz os quatro apps com pacote, legenda e icone`() {
        val byName = OtherApps.all.associateBy { it.name }
        assertEquals(setOf("Split2U", "Katuco", "desconecta", "Sossego"), byName.keys)
        fun check(name: String, pkg: String, sub: Int, icon: Int) {
            val app = byName.getValue(name)
            assertEquals(pkg, app.packageName)
            assertEquals(sub, app.subtitleRes)
            assertEquals(icon, app.iconRes)
        }
        check("Split2U", "com.split2u.app", R.string.other_apps_split2u_sub, R.drawable.ic_app_split2u)
        check("Katuco", "app.katuco", R.string.other_apps_katuco_sub, R.drawable.ic_app_katuco)
        check("desconecta", "dantweet.desconecta", R.string.other_apps_desconecta_sub, R.drawable.ic_app_desconecta)
        check("Sossego", "app.sossego.filtro", R.string.other_apps_sossego_sub, R.drawable.ic_app_sossego)
    }

    @Test
    fun `Rodada 03 - legendas nos tres idiomas`() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        fun sub(locale: String, res: Int): String {
            val conf = android.content.res.Configuration(ctx.resources.configuration).apply { setLocale(java.util.Locale.forLanguageTag(locale)) }
            return ctx.createConfigurationContext(conf).getString(res)
        }
        assertEquals("Aprenda de forma divertida com inteligência artificial, jogos interativos e desafios educativos.", sub("pt-BR", R.string.other_apps_katuco_sub))
        assertEquals("Bloqueie a internet só dos apps que você escolher, sem root.", sub("pt-BR", R.string.other_apps_desconecta_sub))
        assertEquals("Bloqueie chamadas indesejadas com regras personalizadas e mantenha sua privacidade.", sub("pt-BR", R.string.other_apps_sossego_sub))
        listOf("en", "es").forEach { l ->
            OtherApps.all.forEach { app ->
                val text = sub(l, app.subtitleRes)
                assertTrue("$l/${app.name}: $text", text.endsWith(".") && text != sub("pt-BR", app.subtitleRes))
            }
        }
    }

    @Test
    fun `Rodada 03 - ordem alfabetica sem diferenciar maiusculas`() {
        assertEquals(
            listOf("desconecta", "Katuco", "Sossego", "Split2U"),
            OtherApps.sortedByName(locale = java.util.Locale.forLanguageTag("pt-BR")).map { it.name }
        )
        assertEquals(
            listOf("desconecta", "Katuco", "Sossego", "Split2U"),
            OtherApps.sortedByName(OtherApps.all.reversed(), java.util.Locale.ENGLISH).map { it.name }
        )
    }

    @Test
    fun `Rodada 03 - links da loja de cada app`() {
        OtherApps.all.forEach { app ->
            assertEquals("market://details?id=${app.packageName}", OtherApps.marketUri(app.packageName).toString())
            assertEquals("https://play.google.com/store/apps/details?id=${app.packageName}", OtherApps.webUri(app.packageName).toString())
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi")
    fun `Rodada 03 - todas as caixinhas tem a mesma altura`() {
        listOf("w360dp-h640dp-xxhdpi", "w600dp-h900dp-xhdpi").forEach { q ->
            org.robolectric.RuntimeEnvironment.setQualifiers(q)
            val heights = linkedMapOf<String, Int>()
            val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
            controller.get().setContent {
                SalasVipTheme(darkTheme = false) {
                    OtherAppsList(OtherApps.sortedByName(), onOpen = {}, onCardPositioned = { app, h -> heights[app.name] = h })
                }
            }
            repeat(10) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100)) }
            assertEquals("$q: $heights", 4, heights.size)
            assertEquals("$q: alturas diferentes $heights", 1, heights.values.toSet().size)
            assertTrue("$q: altura zerada", heights.values.first() > 0)
            controller.pause().stop().destroy()
        }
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
