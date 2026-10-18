package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextOverflow
import com.dantweet.loungeflightcontrol.data.local.relation.SalaComProgramas
import com.dantweet.loungeflightcontrol.ui.theme.AppAlpha
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon11
import com.dantweet.loungeflightcontrol.ui.theme.LoungeColumnWidth
import com.dantweet.loungeflightcontrol.ui.theme.ShapeL
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space7
import com.dantweet.loungeflightcontrol.ui.theme.Space11
import com.dantweet.loungeflightcontrol.ui.theme.Space13

@Composable
fun LoungeCard(
    sala: SalaComProgramas,
    hasAccess: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val outlineColor = MaterialTheme.colorScheme.outline
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(ShapeL)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeL)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .width(LoungeColumnWidth)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = AppAlpha.LoungeColumnTop),
                            MaterialTheme.colorScheme.primary.copy(alpha = AppAlpha.LoungeColumnBottom)
                        )
                    )
                )
                .drawBehind {
                    val x = size.width - BorderThin.toPx() / 2f
                    drawLine(
                        color = outlineColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = BorderThin.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )
                }
                .padding(vertical = Space11, horizontal = Space4),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = sala.sala.codigoIATA,
                style = AppTextStyles.iataCode,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "T${sala.sala.terminal}",
                style = AppTextStyles.terminal,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space2)
            )
            if (sala.sala.isFavorita) {
                Icon(
                    imageVector = AppIcons.Star,
                    contentDescription = null,
                    tint = AppTheme.colors.warning,
                    modifier = Modifier
                        .padding(top = Space2)
                        .size(Icon11)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .wrapContentHeight()
                .padding(horizontal = Space13, vertical = Space11)
        ) {
            Text(
                text = sala.sala.nome,
                style = AppTextStyles.loungeName,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${sala.sala.cidade} · ${sala.sala.horarios}",
                style = AppTextStyles.city,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = Space2)
            )
            if (sala.programas.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Space7),
                    horizontalArrangement = Arrangement.spacedBy(Space4)
                ) {
                    sala.programas.take(4).forEach { program ->
                        ProgramChip(program = program, small = true)
                    }
                }
            }
        }
    }
}
