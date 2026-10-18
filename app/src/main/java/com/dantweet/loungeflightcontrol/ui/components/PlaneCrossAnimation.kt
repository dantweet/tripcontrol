package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.dantweet.loungeflightcontrol.R

/**
 * [reversed] mirrors the canvas horizontally so the plane travels the opposite
 * screen direction while still playing forward in time — nose leading the way
 * it moves, never "backing up" — used by the "Sobre" easter egg to show the
 * plane coming back. Reversing playback time instead (negative speed) was tried
 * and rejected: it kept the nose pointing the original way while the plane
 * moved backwards, which read as flying in reverse instead of flying back.
 */
@Composable
fun PlaneCrossAnimation(modifier: Modifier = Modifier, reversed: Boolean = false, onFinished: () -> Unit = {}) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.splash_plane_animation))
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = 1,
        speed = 1.5f
    )

    LaunchedEffect(progress == 1f) {
        if (progress == 1f) onFinished()
    }

    LottieAnimation(
        composition = composition,
        progress = { progress },
        modifier = modifier.graphicsLayer(scaleX = if (reversed) -1f else 1f)
    )
}
