package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Composable
fun Modifier.screenEnter(): Modifier {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current
    val offsetPx = remember(density) { with(density) { 6.dp.toPx() } }
    LaunchedEffect(Unit) {
        progress.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = 200))
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offsetPx
    }
}
