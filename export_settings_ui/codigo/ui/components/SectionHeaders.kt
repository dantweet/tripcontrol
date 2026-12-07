package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles

@Composable
fun OverlineLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Text(
        text = text.uppercase(),
        style = AppTextStyles.overline,
        color = color,
        modifier = modifier
    )
}
