package com.dantweet.loungeflightcontrol.ui.retrospective

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.dantweet.loungeflightcontrol.domain.model.AccentOption
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroCompanion
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroFlightRecord
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroInput
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroLoungeVisitRecord
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroPlace
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroTripRecord
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveCalculator
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveYear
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
import java.time.LocalDate

/**
 * AJUSTE (Retrospectiva do ano): renderiza de verdade (Robolectric, gráficos nativos)
 * o pôster de compartilhamento e as telas da retrospectiva em resoluções diferentes
 * (cenários 12, 14 e 15). Os PNGs ficam em app/build/retro-render/ para conferência
 * visual; o teste verifica tamanho exato e que a imagem não saiu em branco.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class)
class RetrospectiveRenderRobolectricTest {

    private val out = File("build/retro-render").apply { mkdirs() }

    private fun sample(): RetrospectiveYear {
        val gru = RetroPlace("São Paulo", "BR"); val ssa = RetroPlace("Salvador", "BR")
        val lis = RetroPlace("Lisboa", "PT"); val scl = RetroPlace("Santiago", "CL")
        fun d(s: String) = LocalDate.parse(s)
        val trips = listOf(
            RetroTripRecord("1", d("2025-11-02"), d("2025-11-06"), scl, listOf(scl), emptyList()),
            RetroTripRecord("2", d("2026-02-10"), d("2026-02-14"), gru, listOf(gru), listOf("a")),
            RetroTripRecord("3", d("2026-07-01"), d("2026-07-12"), lis, listOf(lis, RetroPlace("Porto", "PT")), listOf("a", "b")),
            RetroTripRecord("4", d("2026-07-20"), d("2026-07-24"), ssa, listOf(ssa), listOf("a")),
            RetroTripRecord("5", d("2026-10-03"), d("2026-10-09"), scl, listOf(scl), emptyList())
        )
        fun f(id: String, date: String, o: String, de: String) = RetroFlightRecord(id, d(date), o, de, null, null, "LATAM")
        val flights = listOf(
            f("1", "2026-02-10", "BSB", "GRU"), f("2", "2026-02-14", "GRU", "BSB"), f("3", "2026-07-01", "GRU", "LIS"),
            f("4", "2026-07-12", "LIS", "GRU"), f("5", "2026-07-20", "BSB", "SSA"), f("6", "2026-10-03", "GRU", "SCL")
        )
        fun v(id: String, date: String) = RetroLoungeVisitRecord(id, d(date), "s1", "Sala Teste GRU", "GRU", "Programa X")
        val visits = listOf(v("1", "2026-02-10"), v("2", "2026-07-01"), v("3", "2026-07-12"), v("4", "2026-10-03"))
        val input = RetroInput("Ana", "BR", "BSB", trips, flights, visits, listOf(RetroCompanion("a", "Bia"), RetroCompanion("b", "Caio")))
        return RetrospectiveCalculator.calculate(input, 2026, d("2027-01-01"))!!
    }

    private fun render(name: String, content: @androidx.compose.runtime.Composable () -> Unit): Bitmap {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { Box(Modifier.fillMaxSize()) { content() } }
        repeat(30) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200)) }
        val view: View = activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        // Encerra a Activity: nenhuma corrotina de Compose/lifecycle (Dispatchers.Main) sobra
        // para os testes seguintes da mesma JVM.
        controller.pause().stop().destroy()
        shadowOf(Looper.getMainLooper()).idle()
        return bmp
    }

    private fun assertNotBlank(bmp: Bitmap) {
        val colors = HashSet<Int>()
        for (y in 0 until bmp.height step 7) for (x in 0 until bmp.width step 7) colors += bmp.getPixel(x, y)
        assertTrue("imagem praticamente lisa (${colors.size} cores)", colors.size > 50)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi")
    fun `poster de compartilhamento 1080x1920 com os dados consolidados`() {
        val data = sample()
        val colors = retroColors(AccentOption.PETROLEUM, dark = true)
        val bmp = render("poster_petroleum_dark") {
            CompositionLocalProvider(LocalRetroColors provides colors) { SharePoster(data, colors) }
        }
        assertEquals(1080, bmp.width)
        assertEquals(1920, bmp.height)
        assertNotBlank(bmp)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi")
    fun `poster no tema claro com outra cor de destaque`() {
        val data = sample()
        val colors = retroColors(AccentOption.FIRE, dark = false)
        assertNotBlank(render("poster_fire_light") {
            CompositionLocalProvider(LocalRetroColors provides colors) { SharePoster(data, colors) }
        })
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun `tela final em aparelho pequeno`() {
        assertNotBlank(render("screen_small") {
            RetrospectiveScreen(data = sample(), accent = AccentOption.PETROLEUM, darkTheme = true, onClose = {})
        })
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xxxhdpi")
    fun `tela em aparelho grande`() {
        assertNotBlank(render("screen_large") {
            RetrospectiveScreen(data = sample(), accent = AccentOption.GOLD, darkTheme = false, onClose = {})
        })
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi")
    fun `tela de companhia com empate mostra todos`() {
        val data = sample().let { it.copy(company = it.company!!.copy(topCompanionNames = listOf("Bia", "Caio", "Duda"))) }
        val colors = retroColors(AccentOption.PETROLEUM, dark = true)
        assertNotBlank(render("company_tied") {
            CompositionLocalProvider(LocalRetroColors provides colors) {
                RetroBackground(colors, Modifier.fillMaxSize()) { CompanyScreen(data, colors, animate = false) }
            }
        })
    }

    @Test
    fun `nomes empatados sao unidos pelo conectivo do idioma`() {
        assertEquals("Ana", joinNames(listOf("Ana"), "e"))
        assertEquals("Ana e Bia", joinNames(listOf("Ana", "Bia"), "e"))
        assertEquals("Ana, Bia and Caio", joinNames(listOf("Ana", "Bia", "Caio"), "and"))
    }

    private fun tiedSample(): RetrospectiveYear {
        val base = sample()
        val sky = base.sky!!
        val lounges = base.lounges!!
        val toy = base.tripsOfTheYear.single()
        return base.copy(
            trips = base.trips.copy(topMonths = listOf(java.time.Month.JULY, java.time.Month.OCTOBER)),
            sky = sky.copy(
                favoriteAirports = listOf(sky.favoriteAirports.first(), com.dantweet.loungeflightcontrol.domain.retrospective.AirportCount("SSA", "Salvador", sky.favoriteAirports.first().times)),
                favoriteAirlines = listOf(com.dantweet.loungeflightcontrol.domain.retrospective.AirlineCount("GOL", 3), com.dantweet.loungeflightcontrol.domain.retrospective.AirlineCount("LATAM", 3)),
                topRoutes = listOf(com.dantweet.loungeflightcontrol.domain.retrospective.RouteCount("BSB", "GRU", 2), com.dantweet.loungeflightcontrol.domain.retrospective.RouteCount("GRU", "LIS", 2))
            ),
            lounges = lounges.copy(
                favorites = lounges.favorites + com.dantweet.loungeflightcontrol.domain.retrospective.LoungeCount("Outra Sala", "BSB", lounges.favorites.first().visits),
                topPrograms = listOf("Programa X", "Programa Y")
            ),
            tripsOfTheYear = listOf(toy, toy.copy(destination = RetroPlace("Santiago", "CL")))
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi")
    fun `empates nas telas e no poster`() {
        val data = tiedSample()
        val colors = retroColors(AccentOption.PETROLEUM, dark = true)
        fun screen(name: String, body: @androidx.compose.runtime.Composable () -> Unit) = assertNotBlank(render(name) {
            CompositionLocalProvider(LocalRetroColors provides colors) { RetroBackground(colors, Modifier.fillMaxSize()) { body() } }
        })
        screen("tied_trips") { TripsScreen(data, colors, animate = false) }
        screen("tied_sky") { SkyScreen(data, colors, animate = false) }
        screen("tied_lounges") { LoungesScreen(data, colors, animate = false) }
        screen("tied_toy") { TripOfTheYearScreen(data, colors, animate = false) }
        val poster = render("tied_poster") { CompositionLocalProvider(LocalRetroColors provides colors) { SharePoster(data, colors) } }
        assertEquals(1080, poster.width)
        assertNotBlank(poster)
    }
}
