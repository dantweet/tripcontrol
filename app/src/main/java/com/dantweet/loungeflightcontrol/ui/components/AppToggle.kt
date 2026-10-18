package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import com.dantweet.loungeflightcontrol.ui.theme.ShapeFull
import com.dantweet.loungeflightcontrol.ui.theme.ToggleThumbOffset
import com.dantweet.loungeflightcontrol.ui.theme.ToggleThumbSize
import com.dantweet.loungeflightcontrol.ui.theme.ToggleTrackHeight
import com.dantweet.loungeflightcontrol.ui.theme.ToggleTrackWidth
import com.dantweet.loungeflightcontrol.ui.theme.White
import com.dantweet.loungeflightcontrol.ui.theme.RadiusXS

@Composable
fun AppToggle(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(200),
        label = "track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) ToggleTrackWidth - ToggleThumbSize - ToggleThumbOffset else ToggleThumbOffset,
        animationSpec = tween(200),
        label = "thumb"
    )
    Box(
        modifier = modifier
            .size(width = ToggleTrackWidth, height = ToggleTrackHeight)
            .clip(ShapeFull)
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(ToggleThumbSize)
                .shadow(RadiusXS, CircleShape)
                .clip(CircleShape)
                .background(White)
        )
    }
}
