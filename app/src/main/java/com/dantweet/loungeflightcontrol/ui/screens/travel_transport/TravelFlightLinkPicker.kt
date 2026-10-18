package com.dantweet.loungeflightcontrol.ui.screens.travel_transport

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.util.toTitleCasePt
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightWithAirline
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.DragHandleHeight
import com.dantweet.loungeflightcontrol.ui.theme.DragHandleWidth
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.ShapeXS
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.util.LocalDateTimeFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelFlightLinkPicker(
    flights: List<FlightWithAirline>,
    travelStartDate: String,
    travelEndDate: String,
    onSelect: (String) -> Unit,
    onNewFlight: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        BackHandler { onDismiss() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Space16)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .size(width = DragHandleWidth, height = DragHandleHeight)
                    .clip(ShapeXS)
                    .background(MaterialTheme.colorScheme.outlineVariant)
                    .align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(Space16))
            Text(
                text = stringResource(R.string.travel_link_flight_title),
                style = AppTextStyles.sheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(Space20))

            if (flights.isEmpty()) {
                Text(
                    text = stringResource(R.string.travel_link_flight_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = Space16)
                )
                SecondaryButton(
                    text = stringResource(R.string.travel_transport_option_new_flight),
                    icon = AppIcons.Add,
                    onClick = onNewFlight,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Space40))
            } else {
                val ctx = LocalContext.current
                val outOfRangeMessage = stringResource(R.string.travel_link_flight_out_of_range)
                flights.forEach { item ->
                    val inRange = item.flight.date >= travelStartDate && item.flight.date <= travelEndDate
                    FlightRow(
                        item = item,
                        enabled = inRange,
                        onClick = {
                            if (inRange) {
                                onSelect(item.flight.id)
                            } else {
                                Toast.makeText(ctx, outOfRangeMessage, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    Spacer(Modifier.height(Space12))
                }
                Spacer(Modifier.height(Space20))
            }
        }
    }
}

@Composable
private fun FlightRow(item: FlightWithAirline, enabled: Boolean, onClick: () -> Unit) {
    // Out-of-range flights stay in the list (so the user sees they already have
    // it registered) but are visually dimmed and can't be linked — tapping them
    // shows the "out of range" message instead of the picker's onSelect.
    val contentAlpha = if (enabled) 1f else 0.4f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .alpha(contentAlpha)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = Space16, vertical = Space12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val airlineName = (item.airline?.name ?: item.flight.airlineIata).toTitleCasePt()
            Text(
                text = stringResource(R.string.travel_timeline_flight_title, airlineName, item.flight.flightNumber),
                style = AppTextStyles.settingsLabel,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${item.flight.originIata} → ${item.flight.destinationIata} · ${LocalDateTimeFormat.current.date(item.flight.date)}",
                style = AppTextStyles.settingsSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
