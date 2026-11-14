package com.dantweet.loungeflightcontrol.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.domain.util.personInitials
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.SquareIcon36

/**
 * Nome exibido de uma pessoa do Cadastro Global: o proprietário aparece como
 * "Nome (Você)" ou, sem nome em Configurações, apenas "Você".
 */
@Composable
fun personDisplayName(isOwner: Boolean, name: String): String = when {
    !isOwner -> name
    name.isBlank() -> stringResource(R.string.person_owner_only)
    else -> stringResource(R.string.person_owner_format, name)
}

@Composable
fun personDisplayName(person: PersonEntity): String = personDisplayName(person.isOwner, person.name)

/** Avatar circular com as iniciais do nome — nunca foto (o cadastro só guarda o nome). */
@Composable
fun PersonAvatar(name: String, modifier: Modifier = Modifier, size: Dp = SquareIcon36) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = personInitials(name),
            style = AppTextStyles.settingsLabel.copy(fontWeight = FontWeight.W700),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun PersonAvatar(isOwner: Boolean, name: String, modifier: Modifier = Modifier, size: Dp = SquareIcon36) {
    val avatarName = if (isOwner && name.isBlank()) stringResource(R.string.person_owner_only) else name
    PersonAvatar(name = avatarName, modifier = modifier, size = size)
}

@Composable
fun PersonAvatar(person: PersonEntity, modifier: Modifier = Modifier, size: Dp = SquareIcon36) =
    PersonAvatar(isOwner = person.isOwner, name = person.name, modifier = modifier, size = size)
