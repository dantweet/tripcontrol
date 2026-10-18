package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.R
import androidx.compose.ui.draw.clip
import com.dantweet.loungeflightcontrol.domain.model.CardSaldo
import com.dantweet.loungeflightcontrol.ui.theme.AccessDotSize
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.Icon15
import com.dantweet.loungeflightcontrol.ui.theme.Space3
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space5

@Composable
fun AccessDots(
    saldo: CardSaldo,
    modifier: Modifier = Modifier
) {
    when (saldo) {
        is CardSaldo.Unlimited -> Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space5)
        ) {
            Icon(
                imageVector = AppIcons.AllInclusive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Icon15)
            )
            Text(
                text = stringResource(R.string.label_unlimited),
                style = AppTextStyles.unlimitedLabel,
                color = MaterialTheme.colorScheme.primary
            )
        }

        is CardSaldo.Finite -> Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space4)
        ) {
            repeat(saldo.total) { index ->
                Box(
                    modifier = Modifier
                        .size(AccessDotSize)
                        .clip(CircleShape)
                        .background(
                            if (index < saldo.remaining) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
            Text(
                text = stringResource(R.string.access_dots_count, saldo.remaining, saldo.total),
                style = AppTextStyles.accessDotsLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Space3)
            )
        }

        CardSaldo.None -> Text(
            text = stringResource(R.string.access_no_benefit),
            style = AppTextStyles.accessDotsLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
    }
}
