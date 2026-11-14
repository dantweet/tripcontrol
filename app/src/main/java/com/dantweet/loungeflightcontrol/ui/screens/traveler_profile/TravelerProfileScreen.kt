package com.dantweet.loungeflightcontrol.ui.screens.traveler_profile

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.model.CompanionRank
import com.dantweet.loungeflightcontrol.domain.model.ProfileStatLine
import com.dantweet.loungeflightcontrol.domain.model.TravelerCompanionStats
import com.dantweet.loungeflightcontrol.domain.model.TravelerProfileCategory
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.AppTopBar
import com.dantweet.loungeflightcontrol.ui.components.OverlineLabel
import com.dantweet.loungeflightcontrol.ui.components.PersonAvatar
import com.dantweet.loungeflightcontrol.ui.components.screenEnter
import com.dantweet.loungeflightcontrol.ui.util.resolveStatLine
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.AppTheme
import com.dantweet.loungeflightcontrol.ui.theme.BorderThin
import com.dantweet.loungeflightcontrol.ui.theme.Icon20
import com.dantweet.loungeflightcontrol.ui.theme.Icon40
import com.dantweet.loungeflightcontrol.ui.theme.ShapeM
import com.dantweet.loungeflightcontrol.ui.theme.Space10
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space14
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space18
import com.dantweet.loungeflightcontrol.ui.theme.Space2
import com.dantweet.loungeflightcontrol.ui.theme.Space24
import com.dantweet.loungeflightcontrol.ui.theme.Space32
import com.dantweet.loungeflightcontrol.ui.theme.Space40
import com.dantweet.loungeflightcontrol.ui.theme.Space5
import com.dantweet.loungeflightcontrol.ui.theme.Space6
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import com.dantweet.loungeflightcontrol.ui.theme.StatIconSize

private val SummaryChipWidth = 90.dp
private val FadeEdgeWidth = 24.dp

// Signals horizontal scroll discreetly by softening whichever edge still has
// hidden content, instead of arrows/text/page indicators.
private fun Modifier.horizontalFadingEdge(scrollState: ScrollState) = this.drawWithContent {
    drawContent()
    val edgePx = FadeEdgeWidth.toPx()
    if (scrollState.value > 0) {
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = edgePx),
            blendMode = BlendMode.DstIn
        )
    }
    if (scrollState.value < scrollState.maxValue) {
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - edgePx, endX = size.width),
            blendMode = BlendMode.DstIn
        )
    }
}

@Composable
fun TravelerProfileScreen(
    onBack: () -> Unit,
    viewModel: TravelerProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .screenEnter()
    ) {
        AppTopBar(title = stringResource(R.string.profile_title), onBack = onBack)

        if (state.loaded && !state.hasAnyData) {
            EmptyProfile(modifier = Modifier.weight(1f))
        } else if (state.loaded) {
            val summary = state.summary
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                // A tela fica fora da barra inferior do app e o NavHost não consome os insets de navegação:
                // soma a barra do sistema ao respiro final para o último card poder rolar até aparecer inteiro.
                contentPadding = PaddingValues(
                    start = Space16,
                    end = Space16,
                    top = Space18,
                    bottom = Space32 + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                )
            ) {
                item {
                    OverlineLabel(stringResource(R.string.profile_summary_header), modifier = Modifier.padding(bottom = Space10))
                }
                item {
                    val summaryScroll = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalFadingEdge(summaryScroll)
                            .horizontalScroll(summaryScroll)
                            .padding(bottom = Space24),
                        horizontalArrangement = Arrangement.spacedBy(Space8)
                    ) {
                        SummaryChip(AppIcons.Luggage, summary.tripsCompleted, R.plurals.profile_plural_summary_trips)
                        SummaryChip(AppIcons.Language, summary.countriesVisited, R.plurals.profile_plural_summary_countries)
                        SummaryChip(AppIcons.LocationOn, summary.citiesVisited, R.plurals.profile_plural_summary_cities)
                        SummaryChip(AppIcons.Flight, summary.flightsCompleted, R.plurals.profile_plural_summary_flights)
                        SummaryChip(AppIcons.DirectionsCar, summary.carRentalsCount, R.plurals.profile_plural_summary_car_rentals)
                    }
                }
                item {
                    OverlineLabel(stringResource(R.string.profile_history_header), modifier = Modifier.padding(bottom = Space10))
                }
                itemsIndexed(state.categories, key = { _, category -> category.id }) { index, category ->
                    ProfileCategoryCard(
                        category = category,
                        expanded = expandedId == category.id,
                        onToggle = { expandedId = if (expandedId == category.id) null else category.id }
                    )
                    if (index != state.categories.lastIndex) Spacer(Modifier.height(Space10))
                }
                item(key = COMPANIONS_ID) {
                    Spacer(Modifier.height(Space10))
                    CompanionsCard(
                        stats = state.companions,
                        expanded = expandedId == COMPANIONS_ID,
                        onToggle = { expandedId = if (expandedId == COMPANIONS_ID) null else COMPANIONS_ID }
                    )
                }
            }
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun SummaryChip(icon: ImageVector, value: Int, pluralsResId: Int) {
    Column(
        modifier = Modifier
            .width(SummaryChipWidth)
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .padding(horizontal = Space10, vertical = Space12),
        verticalArrangement = Arrangement.spacedBy(Space5)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(StatIconSize))
        Text(text = value.toString(), style = AppTextStyles.counterValue, color = MaterialTheme.colorScheme.onSurface)
        Text(text = pluralStringResource(pluralsResId, value), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileCategoryCard(category: TravelerProfileCategory, expanded: Boolean, onToggle: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggle
                )
                .padding(horizontal = Space16, vertical = Space14),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space12)
        ) {
            Box(
                modifier = Modifier
                    .size(Icon40)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = category.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon20))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(category.nameResId), style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = category.countLabel?.let { resolveStatLine(it) } ?: stringResource(R.string.profile_category_no_records),
                    style = AppTextStyles.settingsSub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Space2)
                )
            }
            Icon(
                imageVector = if (expanded) AppIcons.ChevronUp else AppIcons.ChevronDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Icon20)
            )
        }
        if (expanded) {
            Column(modifier = Modifier.fillMaxWidth().padding(start = Space16, end = Space16, bottom = Space18)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(Space14))
                if (category.isEmpty) {
                    Text(
                        text = stringResource(R.string.profile_category_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    StatSection(title = stringResource(R.string.profile_section_stats), lines = category.stats)
                    StatSection(title = stringResource(R.string.profile_section_records), lines = category.records)
                    StatSection(title = stringResource(R.string.profile_section_facts), lines = category.facts, italic = true)
                }
            }
        }
    }
}

private const val COMPANIONS_ID = "companheiros"

/** Seção "Companheiros de viagem" — mesmo cartão expansível das demais categorias. */
@Composable
private fun CompanionsCard(stats: TravelerCompanionStats, expanded: Boolean, onToggle: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(AppTheme.colors.surface1)
            .border(BorderThin, MaterialTheme.colorScheme.outlineVariant, ShapeM)
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggle
                )
                .padding(horizontal = Space16, vertical = Space14),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space12)
        ) {
            Box(
                modifier = Modifier
                    .size(Icon40)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = AppIcons.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Icon20))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.profile_companions_title), style = AppTextStyles.settingsLabel, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = if (stats.totalCompanions > 0) {
                        pluralStringResource(R.plurals.profile_plural_companions, stats.totalCompanions, stats.totalCompanions)
                    } else {
                        stringResource(R.string.profile_category_no_records)
                    },
                    style = AppTextStyles.settingsSub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Space2)
                )
            }
            Icon(
                imageVector = if (expanded) AppIcons.ChevronUp else AppIcons.ChevronDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Icon20)
            )
        }
        if (expanded) {
            Column(modifier = Modifier.fillMaxWidth().padding(start = Space16, end = Space16, bottom = Space18)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(Space14))
                if (stats.totalCompanions == 0) {
                    Text(
                        text = stringResource(R.string.profile_category_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    StatSection(title = stringResource(R.string.profile_section_stats), lines = stats.stats)
                    CompanionSection(title = stringResource(R.string.profile_companions_section_top), ranks = stats.mostFrequent, showPosition = false)
                    CompanionSection(title = stringResource(R.string.profile_companions_section_ranking), ranks = stats.ranking, showPosition = true)
                }
            }
        }
    }
}

@Composable
private fun CompanionSection(title: String, ranks: List<CompanionRank>, showPosition: Boolean) {
    if (ranks.isEmpty()) return
    OverlineLabel(text = title, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = Space8))
    ranks.forEach { rank ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = Space8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space10)
        ) {
            if (showPosition) {
                Text(
                    text = stringResource(R.string.profile_companions_position, rank.position),
                    style = AppTextStyles.settingsLabel,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(28.dp)
                )
            }
            PersonAvatar(name = rank.name)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rank.name,
                    style = AppTextStyles.settingsLabel,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = pluralStringResource(R.plurals.profile_plural_trips, rank.tripsTogether, rank.tripsTogether),
                    style = AppTextStyles.settingsSub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    Spacer(Modifier.height(Space6))
}

@Composable
private fun StatSection(title: String, lines: List<ProfileStatLine>, italic: Boolean = false) {
    if (lines.isEmpty()) return
    OverlineLabel(text = title, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = Space8))
    lines.forEach { line ->
        Text(
            text = resolveStatLine(line),
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            color = if (italic) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = Space6)
        )
    }
    Spacer(Modifier.height(Space6))
}

@Composable
private fun EmptyProfile(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Space40),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = AppIcons.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(Icon40)
        )
        Text(
            text = stringResource(R.string.profile_empty_title),
            style = AppTextStyles.sheetTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = Space12)
        )
        Text(
            text = stringResource(R.string.profile_empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space8)
        )
    }
}
