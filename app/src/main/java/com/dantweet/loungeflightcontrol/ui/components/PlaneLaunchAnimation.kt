package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

private const val LAUNCH_DURATION_MS = 1400
private const val SMOKE_PUFF_COUNT = 6

/**
 * Easter egg (AJUSTE 4/5): the same [AppIcons.Flight] icon used everywhere else
 * in the app "takes off" — rises straight up from the bottom of the screen past
 * the top, like a rocket, then disappears. Purely vertical: only translationY
 * changes, X and rotation stay constant (no tilt — the icon keeps the exact
 * orientation it already has in the bottom nav bar). A trailing puff-of-smoke
 * effect (plain Compose circles, no new asset/library — the project's Lottie
 * asset only plays a fixed horizontal crossing, not something a vertical trail
 * could reuse) follows below the plane and fades out with it.
 */
@Composable
fun PlaneLaunchAnimation(modifier: Modifier = Modifier, onFinished: () -> Unit = {}) {
    BoxWithConstraints(modifier = modifier) {
        val travelPx = with(LocalDensity.current) { (maxHeight + 120.dp).toPx() }
        val puffDriftPx = with(LocalDensity.current) { 48.dp.toPx() }
        val progress = remember { Animatable(0f) }

        LaunchedEffect(Unit) {
            progress.animateTo(1f, animationSpec = tween(LAUNCH_DURATION_MS, easing = FastOutLinearInEasing))
            onFinished()
        }

        val p = progress.value
        repeat(SMOKE_PUFF_COUNT) { i ->
            val spawnAt = i / SMOKE_PUFF_COUNT.toFloat()
            if (p > spawnAt) {
                val age = (p - spawnAt).coerceIn(0f, 1f)
                val scale = 0.5f + age * 1.3f
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(20.dp)
                        .graphicsLayer {
                            translationY = -travelPx * spawnAt + age * puffDriftPx
                            scaleX = scale
                            scaleY = scale
                            alpha = (1f - age) * 0.5f
                        }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }

        Icon(
            imageVector = AppIcons.Flight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(48.dp)
                .graphicsLayer {
                    translationY = -travelPx * p
                    val scale = 1f - 0.4f * p
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - p * 0.3f
                }
        )
    }
}
