package com.dantweet.loungeflightcontrol.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.dantweet.loungeflightcontrol.BuildConfig
import com.dantweet.loungeflightcontrol.R
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.domain.model.AccentOption
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTextField
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.ShapeL
import com.dantweet.loungeflightcontrol.ui.theme.SquareIcon36
import com.dantweet.loungeflightcontrol.ui.theme.AvatarSettings
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space13
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.TopBarHeight

@Composable
fun SettingsScreen(
    onManagePrograms: () -> Unit,
    onFlightSettings: () -> Unit,
    onOpenPeople: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenNerdStats: () -> Unit,
    onOpenOtherApps: () -> Unit,
    onOpenLanguageRegion: () -> Unit,
    onOpenBackupLocal: () -> Unit,
    onOpenBackupCloud: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.recreateEvent.collect { (context as? Activity)?.recreate() }
    }

    var showNameDialog by remember { mutableStateOf(false) }
    var showAccentDialog by remember { mutableStateOf(false) }

    // ── Layout ───────────────────────────────────────────────────
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .screenEnter()
        ) {
            AppTopBar(title = stringResource(R.string.settings_title), icon = AppIcons.Settings)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = Space40)
            ) {
                ProfileCard(
                    initial = state.nome.firstOrNull()?.uppercase() ?: "?",
                    nome = state.nome.ifBlank { stringResource(R.string.settings_tap_to_set_name) },
                    onClick = { showNameDialog = true }
                )

                OverlineLabel(
                    text = stringResource(R.string.settings_section_appearance),
                    modifier = Modifier.padding(start = Space20, end = Space20, top = Space8, bottom = Space4)
                )
                GroupedCard {
                    listOf(
                        Triple(AppIcons.LightMode, stringResource(R.string.theme_light), false),
                        Triple(AppIcons.DarkMode, stringResource(R.string.theme_dark), true),
                        Triple(AppIcons.ThemeAuto, stringResource(R.string.theme_system), null)
                    ).forEach { (icon, label, value) ->
                        RowItem(
                            icon = icon,
                            label = label,
                            onClick = { if (state.darkTheme != value) viewModel.setDarkTheme(value) },
                            trailing = {
                                if (state.darkTheme == value) {
                                    Icon(
                                        imageVector = AppIcons.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(Icon16)
                                    )
                                }
                            }
                        )
                    }
                }
                GroupedCard {
                    RowItem(
                        icon = AppIcons.Palette,
                        label = stringResource(R.string.settings_accent_color),
                        sub = stringResource(state.accent.labelResId),
                        onClick = { showAccentDialog = true },
                        trailing = { Chevron() }
                    )
                }

                OverlineLabel(
                    text = stringResource(R.string.settings_section_registrations),
                    modifier = Modifier.padding(start = Space20, end = Space20, top = Space8, bottom = Space4)
                )
                GroupedCard {
                    RowItem(
                        icon = AppIcons.ConfirmationNumber,
                        label = stringResource(R.string.settings_programs_label),
                        sub = stringResource(R.string.settings_programs_sub),
                        onClick = onManagePrograms,
                        trailing = { Chevron() }
                    )
                    HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                    RowItem(
                        icon = AppIcons.Flight,
                        label = stringResource(R.string.settings_section_flights),
                        sub = stringResource(R.string.settings_flights_sub),
                        onClick = onFlightSettings,
                        trailing = { Chevron() }
                    )
                    HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                    RowItem(
                        icon = AppIcons.Group,
                        label = stringResource(R.string.settings_people_label),
                        sub = stringResource(R.string.settings_people_sub),
                        onClick = onOpenPeople,
                        trailing = { Chevron() }
                    )
                }

                // AJUSTE (Idioma e Região — tela própria): a tela principal de
                // Configurações apresenta somente a entrada navegável, mesmo padrão
                // de "Backup" (OverlineLabel + GroupedCard de um RowItem com Chevron);
                // as opções em si (Idioma/Formato de data/Formato de hora) vivem em
                // LanguageRegionScreen — ver AppNavGraph.kt.
                OverlineLabel(
                    text = stringResource(R.string.settings_section_language),
                    modifier = Modifier.padding(start = Space20, end = Space20, top = Space8, bottom = Space4)
                )
                GroupedCard {
                    RowItem(
                        icon = AppIcons.Language,
                        // AJUSTE (evitar duplicidade "Idioma e Região" / "Idioma e
                        // Região"): nome do bloco diferente do nome da seção acima.
                        label = stringResource(R.string.settings_language_region_block),
                        onClick = onOpenLanguageRegion,
                        trailing = { Chevron() }
                    )
                }

                OverlineLabel(
                    text = stringResource(R.string.settings_section_backup),
                    modifier = Modifier.padding(start = Space20, end = Space20, top = Space8, bottom = Space4)
                )
                GroupedCard {
                    RowItem(
                        // AJUSTE (ícones de Backup Local/Backup em Nuvem): antes
                        // usava CloudUpload (nuvem) para o backup LOCAL — trocado
                        // para um ícone de armazenamento local/offline.
                        icon = AppIcons.Storage,
                        label = stringResource(R.string.settings_section_backup_local),
                        onClick = onOpenBackupLocal,
                        trailing = { Chevron() }
                    )
                    HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                    RowItem(
                        // AJUSTE (ícones de Backup Local/Backup em Nuvem): antes
                        // usava Group (pessoas), sem relação com nuvem nenhuma —
                        // trocado para o mesmo ícone de nuvem já usado no app.
                        icon = AppIcons.CloudUpload,
                        label = stringResource(R.string.settings_section_backup_cloud),
                        onClick = onOpenBackupCloud,
                        trailing = { Chevron() }
                    )
                }

                OverlineLabel(
                    text = stringResource(R.string.settings_section_about),
                    modifier = Modifier.padding(start = Space20, end = Space20, top = Space8, bottom = Space4)
                )
                // AJUSTE (remoção da tela de créditos): a seção Sobre passou a ter
                // 3 blocos fixos, nesta ordem — os 2 primeiros navegáveis
                // diretamente (sem gesto escondido), o terceiro só informativo,
                // exatamente como antes (nome/versão/desenvolvedor), menos o
                // gesto de 7 toques que abria a antiga tela de créditos.
                GroupedCard {
                    RowItem(
                        icon = AppIcons.Notes,
                        label = stringResource(R.string.settings_licenses_label),
                        onClick = onOpenLicenses,
                        trailing = { Chevron() }
                    )
                    HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
                    RowItem(
                        icon = AppIcons.Storage,
                        label = stringResource(R.string.settings_nerd_stats_label),
                        onClick = onOpenNerdStats,
                        trailing = { Chevron() }
                    )
                }
                // AJUSTE (Outros Aplicativos): caixinha própria entre o grupo
                // Licenças/Estatísticas e o cartão da versão (que segue por último).
                GroupedCard {
                    RowItem(
                        icon = AppIcons.OtherApps,
                        label = stringResource(R.string.settings_other_apps_label),
                        onClick = onOpenOtherApps,
                        trailing = { Chevron() }
                    )
                }
                GroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = TopBarHeight)
                            .padding(horizontal = Space14, vertical = Space13),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space14)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(SquareIcon36)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(Icon18)
                            )
                        }
                        Column {
                            Text(
                                text = "Trip Control",
                                style = AppTextStyles.settingsLabel,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = AppTextStyles.settingsTier,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = Space2)
                            )
                            Text(
                                text = "© 2026 Daniel Poiares",
                                style = AppTextStyles.settingsSub,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = Space2)
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(Space16)
        )
    }

    // ── Name dialog ──────────────────────────────────────────────
    if (showNameDialog) {
        NameDialog(
            initial = state.nome,
            onDismiss = { showNameDialog = false },
            onSave = {
                viewModel.setNome(it)
                showNameDialog = false
            }
        )
    }

    // ── Accent dialog ────────────────────────────────────────────
    if (showAccentDialog) {
        AccentDialog(
            current = state.accent,
            onDismiss = { showAccentDialog = false },
            onSelect = {
                viewModel.setAccent(it)
                showAccentDialog = false
            }
        )
    }

}

// ── Private composables ──────────────────────────────────────────────────────

@Composable
private fun ProfileCard(initial: String, nome: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space16, vertical = Space12)
            .clip(ShapeL)
            .background(MaterialTheme.colorScheme.surface)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeL)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(Space16)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space14)) {
            Box(
                modifier = Modifier
                    .size(AvatarSettings)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(text = initial, style = AppTextStyles.avatarInitialLarge, color = MaterialTheme.colorScheme.onPrimary)
            }
            Column {
                Text(text = nome, style = AppTextStyles.settingsName, color = MaterialTheme.colorScheme.onSurface)
                Text(text = stringResource(R.string.settings_tap_to_edit), style = AppTextStyles.settingsTier, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun GroupedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space16, end = Space16, bottom = Space12)
            .clip(ShapeL)
            .background(MaterialTheme.colorScheme.surface)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeL)
    ) {
        content()
    }
}

@Composable
fun RowItem(
    icon: ImageVector,
    label: String,
    sub: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = TopBarHeight)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                ) else Modifier
            )
            .padding(horizontal = Space14, vertical = Space13),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space14)
    ) {
        Box(
            modifier = Modifier
                .size(SquareIcon36)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon18))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
            if (sub != null) {
                Text(text = sub, style = AppTextStyles.settingsSub, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Space2))
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun Chevron() {
    Icon(
        imageVector = AppIcons.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.outline,
        modifier = Modifier.size(Icon18)
    )
}

@Composable
private fun NameDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.settings_your_name), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
        text = {
            AppTextField(value = value, onValueChange = { value = it }, label = stringResource(R.string.label_name), placeholder = stringResource(R.string.settings_how_to_call))
        },
        confirmButton = {
            TextButton(onClick = { onSave(value) }) {
                Text(stringResource(R.string.action_save), color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun AccentDialog(
    current: AccentOption,
    onDismiss: () -> Unit,
    onSelect: (AccentOption) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.settings_accent_color), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
                AccentOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ShapeL)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(option) }
                            )
                            .padding(vertical = Space12, horizontal = Space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space14)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(SquareIcon36)
                                .clip(CircleShape)
                                .background(option.color)
                        )
                        Text(
                            text = stringResource(option.labelResId),
                            style = AppTextStyles.settingsLabel,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (option == current) {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(Icon16)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

