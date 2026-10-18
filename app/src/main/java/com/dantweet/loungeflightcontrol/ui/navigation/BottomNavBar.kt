package com.dantweet.loungeflightcontrol.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.NavBarHeight
import com.dantweet.loungeflightcontrol.ui.theme.NavIndicatorHeight
import com.dantweet.loungeflightcontrol.ui.theme.NavIndicatorWidth
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space4

private data class NavItem(
    val route: String,
    val icon: ImageVector,
    val label: String
)

@Composable
fun BottomNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    onFlightsEasterEgg: () -> Unit = {}
) {
    // AJUSTE 5: 7 consecutive taps on the Voos icon trigger the plane launch
    // easter egg — same tap-counting pattern (2s gap window) already used for
    // the About card's 7-tap credits unlock (SettingsScreen) and the 3-tap
    // app-exit confirmation (AppNavGraph). Doesn't touch normal navigation.
    var flightsTapCount by remember { mutableIntStateOf(0) }
    var lastFlightsTapAt by remember { mutableLongStateOf(0L) }

    val items = listOf(
        NavItem(Screen.Home.route, AppIcons.Home, stringResource(R.string.nav_home)),
        NavItem(Screen.Travels.route, AppIcons.Luggage, stringResource(R.string.nav_travels)),
        NavItem(Screen.Flights.route, AppIcons.Flight, stringResource(R.string.nav_flights)),
        NavItem(Screen.Lounges.route, AppIcons.Lounge, stringResource(R.string.nav_lounges)),
        NavItem(Screen.Cards.route, AppIcons.CreditCard, stringResource(R.string.nav_cards))
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(NavBarHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (!selected) onNavigate(item.route)
                                if (item.route == Screen.Flights.route) {
                                    val now = System.currentTimeMillis()
                                    flightsTapCount = if (now - lastFlightsTapAt <= 2_000L) flightsTapCount + 1 else 1
                                    lastFlightsTapAt = now
                                    if (flightsTapCount == 7) {
                                        flightsTapCount = 0
                                        onFlightsEasterEgg()
                                    }
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Indicator pill sized to just the icon row, stacked above the
                    // label via spacedBy — it can never overlap/clip the text below
                    // (previously an absolute offset made the pill creep into the
                    // label's top edge, cutting it off visually).
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Space4)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = NavIndicatorWidth, height = NavIndicatorHeight)
                                .then(
                                    if (selected) {
                                        Modifier
                                            .clip(ShapeM)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(Icon20)
                            )
                        }
                        Text(
                            text = item.label,
                            style = if (selected) AppTextStyles.navLabelActive else AppTextStyles.navLabel,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsBottomHeight(WindowInsets.navigationBars)
        )
    }
}
