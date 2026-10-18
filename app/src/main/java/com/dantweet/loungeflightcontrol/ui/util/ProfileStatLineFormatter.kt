package com.dantweet.loungeflightcontrol.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.domain.model.ProfileStatLine
import com.dantweet.loungeflightcontrol.domain.model.StatArg

/**
 * AJUSTE (Card de curiosidades do Perfil do Viajante na Home): pulled out of
 * TravelerProfileScreen.kt (where it was private) so the Home curiosity card
 * can resolve the exact same [ProfileStatLine]/[StatArg] sentences the Perfil
 * do Viajante screen already produces, without a second formatting
 * implementation. Behavior is unchanged — same resolution TravelerProfileScreen
 * always did for its own stat/record/fact lines.
 */
@Composable
fun resolveStatLine(line: ProfileStatLine): String {
    val args = line.args.map { arg ->
        when (arg) {
            is StatArg.Text -> arg.value
            is StatArg.Number -> arg.value
            is StatArg.Res -> stringResource(arg.resId)
            is StatArg.Plural -> pluralStringResource(arg.pluralsResId, arg.quantity, arg.quantity)
        }
    }
    return stringResource(line.resId, *args.toTypedArray())
}
