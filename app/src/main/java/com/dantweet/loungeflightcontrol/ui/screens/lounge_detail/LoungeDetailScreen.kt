package com.dantweet.loungeflightcontrol.ui.screens.lounge_detail

import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import kotlin.math.cos
import kotlin.math.sin
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.relation.SalaComProgramas
import com.dantweet.loungeflightcontrol.domain.util.formatCityStateCountry
import com.dantweet.loungeflightcontrol.ui.components.AccessDots
import com.dantweet.loungeflightcontrol.ui.components.AmenityTag
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.ProgramChip
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BackTouchTarget
import com.dantweet.loungeflightcontrol.ui.theme.BorderThick
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.ErrorContainer
import com.dantweet.loungeflightcontrol.ui.theme.Icon16
import com.dantweet.loungeflightcontrol.ui.theme.Icon18
import com.dantweet.loungeflightcontrol.ui.theme.Icon22
import com.dantweet.loungeflightcontrol.ui.theme.Icon24
import com.dantweet.loungeflightcontrol.ui.theme.IconButton40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeFull
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.SheetIconCircle
import com.dantweet.loungeflightcontrol.ui.theme.Space4
import com.dantweet.loungeflightcontrol.ui.theme.Space6
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space20
import com.dantweet.loungeflightcontrol.ui.theme.Space5
import com.dantweet.loungeflightcontrol.ui.theme.SuccessContainer
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoungeDetailScreen(
    onBack: () -> Unit,
    onRegister: (String) -> Unit,
    onEdit: (String) -> Unit,
    onEditRules: (String) -> Unit,
    onEditLocalizacao: (String) -> Unit,
    onDeleted: () -> Unit,
    viewModel: LoungeDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSheet by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sala = state.sala
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        DetailTopBar(
            iata = sala?.sala?.codigoIATA.orEmpty(),
            isFavorite = sala?.sala?.isFavorita == true,
            showDelete = sala?.sala?.isCustom == true,
            // AJUSTE (Rodada 13, item 2): só nas salas padrão.
            showReport = sala != null && !sala.sala.isCustom,
            onReport = { sala?.let { LoungeErrorReport.open(context, it.sala.nome, it.sala.id) } },
            onBack = onBack,
            onBookmark = viewModel::toggleFavorite,
            onEdit = { sala?.let { onEdit(it.sala.id) } },
            onDelete = { if (sala != null) showDelete = true }
        )

        if (sala != null) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space16, vertical = Space16),
                verticalArrangement = Arrangement.spacedBy(Space16)
            ) {
                NameAndCity(sala)
                ProgramsRow(sala)
                Amenities(sala)
                InfoRows(sala)
                // AJUSTE 1 (reordenação): Como Chegar aparece antes de Anotações
                // do Usuário. Ambos permanecem o mesmo EditableInfoCard
                // compartilhado — só a ordem de chamada mudou.
                EditableInfoCard(
                    icon = AppIcons.Route,
                    label = stringResource(R.string.label_howToGetThere),
                    value = sala.sala.localizacao,
                    onClick = { onEditLocalizacao(sala.sala.id) }
                )
                EditableInfoCard(
                    icon = AppIcons.Info,
                    label = stringResource(R.string.label_access_rules),
                    value = sala.sala.regrasAcesso,
                    onClick = { onEditRules(sala.sala.id) }
                )
                RatingFooter(value = sala.sala.avaliacao, onRate = viewModel::setAvaliacao)
                Spacer(Modifier.height(Space8))
            }

            CtaBar(onClick = { showSheet = true })
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth())
        }
    }

    if (showSheet && sala != null) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AccessSheetContent(
                hasAccess = state.hasAccess,
                options = state.accessOptions,
                onDismiss = { showSheet = false },
                onRegister = {
                    showSheet = false
                    onRegister(sala.sala.id)
                }
            )
        }
    }

    if (showDelete && sala != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.detail_delete_title), style = AppTextStyles.sheetTitle, color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    stringResource(R.string.detail_delete_body, sala.sala.nome),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    viewModel.deleteSala(onDeleted)
                }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun DetailTopBar(
    iata: String,
    isFavorite: Boolean,
    showDelete: Boolean,
    showReport: Boolean,
    onReport: () -> Unit,
    onBack: () -> Unit,
    onBookmark: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space8, vertical = Space4),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(BackTouchTarget)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onBack
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(Icon22)
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(ShapeFull)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(BorderThin, MaterialTheme.colorScheme.outline, ShapeFull)
                    .padding(horizontal = Space10, vertical = Space4)
            ) {
                Text(
                    text = iata,
                    style = AppTextStyles.iataBadge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (showReport) {
                Spacer(Modifier.width(Space6))
                Box(
                    modifier = Modifier
                        .size(IconButton40)
                        .clip(CircleShape)
                        .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onReport
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Flag,
                        contentDescription = stringResource(R.string.lounge_report_error),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(Icon18)
                    )
                }
            }
            Spacer(Modifier.width(Space6))
            Box(
                modifier = Modifier
                    .size(IconButton40)
                    .clip(CircleShape)
                    .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onEdit
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Edit,
                    contentDescription = stringResource(R.string.detail_edit_lounge),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(Icon18)
                )
            }
            if (showDelete) {
                Spacer(Modifier.width(Space6))
                Box(
                    modifier = Modifier
                        .size(IconButton40)
                        .clip(CircleShape)
                        .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDelete
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = stringResource(R.string.detail_delete_lounge),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(Icon18)
                    )
                }
            }
            Spacer(Modifier.width(Space6))
            FavoriteIconButton(isFavorite = isFavorite, onClick = onBookmark)
        }
        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Easing equivalente a cubic-bezier(0.34, 1.56, 0.64, 1) do pop do coração/estrela. */
private val FavoritePopEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

/** Easing equivalente a cubic-bezier(0.16, 1, 0.3, 1) das partículas. */
private val FavoriteParticleEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

private val FavoriteParticleMaxDistance = 18.dp
private val FavoriteParticleSize = 4.dp

/**
 * AJUSTE (animação ao favoritar Sala VIP): mesmo ícone/botão de sempre (estrela,
 * sem trocar cor nem formato) — só adiciona, ao FAVORITAR, um "pop" (~1,35x,
 * ~0,3s, easing [FavoritePopEasing]) e 8 partículas radiais que se afastam,
 * encolhem e desaparecem por transparência (~0,6s, easing
 * [FavoriteParticleEasing]). Desfavoritar continua sem nenhum efeito, só troca
 * de ícone como antes — o efeito só dispara na transição false -> true.
 */
@Composable
private fun FavoriteIconButton(isFavorite: Boolean, onClick: () -> Unit) {
    var wasFavorite by remember { mutableStateOf(isFavorite) }
    var burstId by remember { mutableStateOf(0) }
    LaunchedEffect(isFavorite) {
        if (isFavorite && !wasFavorite) burstId++
        wasFavorite = isFavorite
    }

    val scale = remember { Animatable(1f) }
    LaunchedEffect(burstId) {
        if (burstId > 0) {
            scale.snapTo(1f)
            scale.animateTo(1.35f, animationSpec = tween(150, easing = FavoritePopEasing))
            scale.animateTo(1f, animationSpec = tween(150, easing = FavoritePopEasing))
        }
    }

    val particleProgress = remember { Animatable(0f) }
    var showParticles by remember { mutableStateOf(false) }
    LaunchedEffect(burstId) {
        if (burstId > 0) {
            showParticles = true
            particleProgress.snapTo(0f)
            particleProgress.animateTo(1f, animationSpec = tween(600, easing = FavoriteParticleEasing))
            showParticles = false
        }
    }

    Box(
        modifier = Modifier
            .size(IconButton40)
            .clip(CircleShape)
            .border(BorderThin, MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (showParticles) {
            val particleColor = MaterialTheme.colorScheme.primary
            val remaining = 1f - particleProgress.value
            val distance = FavoriteParticleMaxDistance.value * particleProgress.value
            repeat(8) { index ->
                val angle = Math.toRadians((index * 45).toDouble())
                Box(
                    modifier = Modifier
                        .offset(
                            x = (distance * cos(angle)).toFloat().dp,
                            y = (distance * sin(angle)).toFloat().dp
                        )
                        .size(FavoriteParticleSize)
                        .graphicsLayer {
                            alpha = remaining
                            scaleX = remaining
                            scaleY = remaining
                        }
                        .background(particleColor, CircleShape)
                )
            }
        }
        Icon(
            imageVector = if (isFavorite) AppIcons.Star else AppIcons.StarBorder,
            contentDescription = stringResource(R.string.detail_favorite),
            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(Icon18)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
        )
    }
}

@Composable
private fun NameAndCity(sala: SalaComProgramas) {
    // AJUSTE 2.3: avaliação moved to the page footer (RatingFooter) — only the
    // location appears here now, no more avaliação in this region.
    // AJUSTE 4: shows the full "Cidade, Estado, País" — the exact same value
    // the Sala VIP registration (CitySelector) already resolves and stores,
    // via the same formatCityStateCountry helper, not a second lookup/logic.
    Column(verticalArrangement = Arrangement.spacedBy(Space4)) {
        Text(
            text = sala.sala.nome,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = formatCityStateCountry(sala.sala.cidade, sala.sala.estado, sala.sala.pais),
            style = AppTextStyles.airportFull,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * AJUSTE 2.1/2.3: the 5 stars are directly tappable — each tap persists
 * [LoungeDetailViewModel.setAvaliacao] immediately (no edit screen, no Save),
 * and the UI updates in real time via the same [SalaComProgramas] flow every
 * other row on this screen already observes. Centered footer block: stars on
 * the first line, numeric value on the second.
 *
 * AJUSTE (desfazer avaliação): tapping the star that already represents the
 * current rating clears it back to "sem avaliação" (0f — the value a lounge
 * already has before ever being rated; no new field/representation) instead
 * of re-applying the same value. Tapping any other star still just changes
 * the rating as before — no new button, the interaction stays on the stars.
 */
@Composable
private fun RatingFooter(value: Float, onRate: (Int) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space4)
    ) {
        val rounded = value.roundToInt()
        Row(horizontalArrangement = Arrangement.spacedBy(Space5)) {
            for (i in 1..5) {
                val filled = i <= rounded
                Icon(
                    imageVector = if (filled) AppIcons.Star else AppIcons.StarBorder,
                    contentDescription = stringResource(R.string.sala_edit_rating_desc, i),
                    tint = if (filled) AppTheme.colors.warning else MaterialTheme.colorScheme.outline,
                    modifier = Modifier
                        .size(Icon24)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onRate(if (i == rounded) 0 else i) }
                        )
                )
            }
        }
        Text(
            text = if (rounded <= 0) stringResource(R.string.detail_rating_none) else value.toString(),
            style = AppTextStyles.ratingValue,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramsRow(sala: SalaComProgramas) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space6), verticalArrangement = Arrangement.spacedBy(Space6)) {
        sala.programas.forEach { ProgramChip(program = it) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Amenities(sala: SalaComProgramas) {
    Column(verticalArrangement = Arrangement.spacedBy(Space8)) {
        Text(
            text = stringResource(R.string.detail_amenities),
            style = AppTextStyles.overline,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space8),
            verticalArrangement = Arrangement.spacedBy(Space8)
        ) {
            sala.amenities.forEach { AmenityTag(tipo = it.tipo) }
        }
    }
}

@Composable
private fun InfoRows(sala: SalaComProgramas) {
    // AJUSTE 2/3: "Como Chegar" (localizacao) moved out of this plain,
    // non-interactive list into its own EditableInfoCard below — it's now
    // directly editable, so it can't stay duplicated here too.
    val rows = listOf(
        Triple(AppIcons.Schedule, stringResource(R.string.label_opening_hours), sala.sala.horarios),
        Triple(AppIcons.LocationOn, stringResource(R.string.label_localizacao), sala.sala.localizacaoFisica)
    )
    Column {
        rows.forEach { (icon, label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Space10),
                horizontalArrangement = Arrangement.spacedBy(Space12)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Icon18)
                )
                Column {
                    Text(text = label, style = AppTextStyles.infoLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = value.ifBlank { "-" },
                        style = AppTextStyles.infoValue,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/**
 * AJUSTE 3: shared visual/interaction pattern for both "Anotações do Usuário"
 * (regrasAcesso) and "Como Chegar" (localizacao) — same background, border,
 * spacing, and typography for both; only icon/label/value/destination differ.
 * Tapping opens SalaEditScreen already focused on the matching field — reuses
 * the existing edit screen, no parallel editor.
 */
@Composable
private fun EditableInfoCard(icon: ImageVector, label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = Space14, vertical = Space12),
        horizontalArrangement = Arrangement.spacedBy(Space8)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(Icon16)
        )
        Column(verticalArrangement = Arrangement.spacedBy(Space4)) {
            Text(text = label, style = AppTextStyles.rulesTitle, color = MaterialTheme.colorScheme.primary)
            Text(
                text = value,
                style = AppTextStyles.rulesText,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CtaBar(onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider(thickness = BorderThin, color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Space16, end = Space16, top = Space12, bottom = Space20)
                .navigationBarsPadding()
        ) {
            PrimaryButton(
                text = stringResource(R.string.detail_check_access),
                onClick = onClick,
                icon = AppIcons.CheckCircle
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccessSheetContent(
    hasAccess: Boolean,
    options: List<AccessOptionUi>,
    onDismiss: () -> Unit,
    onRegister: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = Space20, vertical = Space8),
        verticalArrangement = Arrangement.spacedBy(Space16)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space14)
        ) {
            Box(
                modifier = Modifier
                    .size(SheetIconCircle)
                    .clip(CircleShape)
                    .background(if (hasAccess) SuccessContainer else ErrorContainer)
                    .border(
                        BorderThick,
                        if (hasAccess) AppTheme.colors.success else MaterialTheme.colorScheme.error,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (hasAccess) AppIcons.Check else AppIcons.Close,
                    contentDescription = null,
                    tint = if (hasAccess) AppTheme.colors.success else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(Icon24)
                )
            }
            Column {
                Text(
                    text = if (hasAccess) stringResource(R.string.detail_access_confirmed) else stringResource(R.string.detail_no_access),
                    style = AppTextStyles.sheetTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (hasAccess) stringResource(R.string.detail_balance_by_card)
                    else stringResource(R.string.detail_no_card_covers),
                    style = AppTextStyles.sheetSubtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (hasAccess) {
            options.forEach { option ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ShapeM)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = Space14, vertical = Space12),
                    verticalArrangement = Arrangement.spacedBy(Space8)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // "Nome Banco**1234": nome e banco quebram linha quando longos; os quatro
                        // últimos dígitos nunca quebram nem encolhem, ficando sempre visíveis ao fim.
                        Row(
                            modifier = Modifier.weight(1f).padding(end = Space8),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = option.cardName,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = "**${option.cardLast4}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        ProgramChip(program = option.program, showFullName = true)
                    }
                    AccessDots(saldo = option.saldo)
                }
            }
            PrimaryButton(text = stringResource(R.string.action_understood), onClick = onDismiss)
            SecondaryButton(text = stringResource(R.string.detail_register_use), onClick = onRegister, icon = AppIcons.Add)
        } else {
            SecondaryButton(text = stringResource(R.string.action_close), onClick = onDismiss)
        }
    }
}
