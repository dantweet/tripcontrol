package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon13
import com.dantweet.loungeflightcontrol.ui.theme.ShapeFull
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space5
import com.dantweet.loungeflightcontrol.ui.theme.Space8

/**
 * [Solid] reproduces the former FilterChip/SelectableChip/SelectableTag look
 * (pill shape, filled when selected). [Outlined] reproduces the former
 * SelectableChip (transport form)/CategoryTag look (rounded card, tinted
 * container when selected). Kept as two variants of one component instead of
 * one generic shape so every existing call site's exact appearance is preserved.
 */
enum class AppChipVariant { Solid, Outlined }

@Composable
fun AppChip(
    label: String,
    selected: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    variant: AppChipVariant = AppChipVariant.Solid
) {
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    when (variant) {
        AppChipVariant.Solid -> Row(
            modifier = modifier
                .clip(ShapeFull)
                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    BorderThin,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ShapeFull
                )
                .then(clickModifier)
                .padding(horizontal = Space12, vertical = Space5),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space4)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Icon13)
                )
            }
            Text(
                text = label,
                style = if (selected) AppTextStyles.filterChipActive else AppTextStyles.filterChip,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AppChipVariant.Outlined -> Box(
            modifier = modifier
                .clip(ShapeM)
                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else AppTheme.colors.surface1)
                .border(
                    BorderThin,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ShapeM
                )
                .then(clickModifier)
                .padding(horizontal = Space12, vertical = Space8),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = AppTextStyles.city,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
