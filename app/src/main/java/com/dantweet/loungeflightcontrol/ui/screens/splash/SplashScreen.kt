package com.dantweet.loungeflightcontrol.ui.screens.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.dantweet.loungeflightcontrol.ui.components.PlaneCrossAnimation

/**
 * [reversed] reuses this exact same screen (background + animation) for the app's
 * exit animation — see [com.dantweet.loungeflightcontrol.ui.navigation.AppNavGraph],
 * which plays it with `reversed = true` when the user backs out of the app.
 */
@Composable
fun SplashScreen(reversed: Boolean = false, onFinished: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        PlaneCrossAnimation(modifier = Modifier.fillMaxSize(), reversed = reversed, onFinished = onFinished)
    }
}
