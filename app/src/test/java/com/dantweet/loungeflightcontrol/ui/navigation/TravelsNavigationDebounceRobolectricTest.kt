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
 * AJUSTE (toques rápidos repetidos na tela Viagens): validates the actual
 * NavController mechanism behind the fix in AppNavGraph.kt — `onTravelClick`
 * now navigates with `launchSingleTop = true`. This exercises the exact same
 * NavController/NavOptions API used there (no Compose UI rendering involved,
 * so no `createComposeRule` is needed — the backstack-stacking bug and its
 * fix live entirely in NavController's own destination bookkeeping, which is
 * a plain Robolectric-testable Android class).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class TravelsNavigationDebounceRobolectricTest {

    private fun buildNavController(): NavHostController {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val navController = NavHostController(context)
        navController.navigatorProvider.addNavigator(ComposeNavigator())
        val graph = navController.createGraph(startDestination = "travels") {
            composable("travels") {}
            composable("travelDetail/{id}") {}
        }
        navController.setGraph(graph, null)
        return navController
    }

    @Test
    fun `a single tap navigates normally to the travel's detail screen`() {
        val navController = buildNavController()
        val baseline = navController.currentBackStack.value.size

        navController.navigate("travelDetail/trip1") { launchSingleTop = true }

        assertEquals(baseline + 1, navController.currentBackStack.value.size)
        assertEquals("travelDetail/{id}", navController.currentDestination?.route)
    }

    @Test
    fun `rapid repeated taps on the same travel never stack duplicate detail screens`() {
        val navController = buildNavController()
        val baseline = navController.currentBackStack.value.size

        // Simulates 3 fast consecutive taps on the same card before the first
        // navigation has visually settled — exactly the reported bug scenario.
        navController.navigate("travelDetail/trip1") { launchSingleTop = true }
        navController.navigate("travelDetail/trip1") { launchSingleTop = true }
        navController.navigate("travelDetail/trip1") { launchSingleTop = true }

        // Only "travels" (start) + a single "travelDetail" instance — never +3.
        assertEquals(baseline + 1, navController.currentBackStack.value.size)
    }

    @Test
    fun `without the fix, rapid repeated taps do stack a duplicate screen per tap`() {
        // Demonstrates the exact bug this Ajuste corrects: the same navigate()
        // call, but without launchSingleTop, pushes one new entry per tap.
        val navController = buildNavController()
        val baseline = navController.currentBackStack.value.size

        navController.navigate("travelDetail/trip1")
        navController.navigate("travelDetail/trip1")
        navController.navigate("travelDetail/trip1")

        assertEquals(baseline + 3, navController.currentBackStack.value.size)
    }

    @Test
    fun `normal navigation still works after returning to the Travels list`() {
        val navController = buildNavController()
        val baseline = navController.currentBackStack.value.size

        navController.navigate("travelDetail/trip1") { launchSingleTop = true }
        navController.popBackStack()
        navController.navigate("travelDetail/trip2") { launchSingleTop = true }

        assertEquals(baseline + 1, navController.currentBackStack.value.size)
        assertEquals("trip2", navController.currentBackStackEntry?.arguments?.getString("id"))
    }
}
