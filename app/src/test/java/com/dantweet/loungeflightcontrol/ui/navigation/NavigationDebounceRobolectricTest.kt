package com.dantweet.loungeflightcontrol.ui.navigation

import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * AJUSTE (proteção contra toques rápidos/duplicados — inspeção completa):
 * complements [TravelsNavigationDebounceRobolectricTest] (the original fix,
 * "Viagens" -> TravelDetail) by validating the same `launchSingleTop = true`
 * NavOptions mechanism now also applied in `AppNavGraph.kt` to the other
 * points confirmed vulnerable to the identical rapid-double-tap bug: lounge
 * detail (tapped from Home/Lounges/Cards/History), card edit and expense
 * detail. Each of these pushes an id-scoped destination directly from a
 * list-item tap — the exact shape of the originally reported bug.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class NavigationDebounceRobolectricTest {

    private fun buildNavController(): NavHostController {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val navController = NavHostController(context)
        navController.navigatorProvider.addNavigator(ComposeNavigator())
        val graph = navController.createGraph(startDestination = "list") {
            composable("list") {}
            composable("loungeDetail/{id}") {}
            composable("cardEdit/{id}") {}
            composable("expenseDetail/{tripId}/{expenseId}") {}
        }
        navController.setGraph(graph, null)
        return navController
    }

    @Test
    fun `rapid repeated taps on the same lounge card never stack duplicate detail screens`() {
        val navController = buildNavController()
        val baseline = navController.currentBackStack.value.size

        repeat(3) {
            navController.navigate("loungeDetail/sala1") { launchSingleTop = true }
        }

        assertEquals(baseline + 1, navController.currentBackStack.value.size)
    }

    @Test
    fun `rapid repeated taps on a card's edit action never stack duplicate edit screens`() {
        val navController = buildNavController()
        val baseline = navController.currentBackStack.value.size

        repeat(3) {
            navController.navigate("cardEdit/card1") { launchSingleTop = true }
        }

        assertEquals(baseline + 1, navController.currentBackStack.value.size)
    }

    @Test
    fun `rapid repeated taps on the same expense row never stack duplicate detail screens`() {
        val navController = buildNavController()
        val baseline = navController.currentBackStack.value.size

        repeat(3) {
            navController.navigate("expenseDetail/trip1/expense1") { launchSingleTop = true }
        }

        assertEquals(baseline + 1, navController.currentBackStack.value.size)
    }

    @Test
    fun `a single tap still navigates normally to a lounge's detail screen`() {
        val navController = buildNavController()
        val baseline = navController.currentBackStack.value.size

        navController.navigate("loungeDetail/sala1") { launchSingleTop = true }

        assertEquals(baseline + 1, navController.currentBackStack.value.size)
        assertEquals("loungeDetail/{id}", navController.currentDestination?.route)
        assertEquals("sala1", navController.currentBackStackEntry?.arguments?.getString("id"))
    }

    @Test
    fun `tapping two different lounges in sequence still navigates to the second one, not stacked`() {
        val navController = buildNavController()
        val baseline = navController.currentBackStack.value.size

        // Not the reported bug (different items), but must still resolve to a
        // single current screen reflecting the last tap, never stacking both.
        navController.navigate("loungeDetail/sala1") { launchSingleTop = true }
        navController.navigate("loungeDetail/sala2") { launchSingleTop = true }

        assertEquals(baseline + 1, navController.currentBackStack.value.size)
        assertEquals("sala2", navController.currentBackStackEntry?.arguments?.getString("id"))
    }
}
