package io.pulsefit.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.common.LoadState
import io.pulsefit.designsystem.components.EmptyState
import io.pulsefit.designsystem.components.ListRow
import io.pulsefit.designsystem.components.ProgressRing
import io.pulsefit.designsystem.components.SectionHeader
import io.pulsefit.designsystem.components.SkeletonLoader
import io.pulsefit.designsystem.components.StatTile
import io.pulsefit.designsystem.components.pfClickable
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType
import io.pulsefit.domain.model.TrendDirection

/**
 * Écran 2 — Résumé.
 * A single progress ring for the day's steps (value in the centre, goal under it,
 * no decorative tick marks, no floating action button), a 2×2 grid of metrics and
 * the two access cards to Objectifs and Succès.
 */
@Composable
fun SummaryScreen(
    onOpenDetails: () -> Unit,
    onOpenHeartRate: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenAchievements: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: SummaryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        LoadState.Loading -> SkeletonLoader(lines = 7)
        is LoadState.Empty -> EmptyState(
            title = stringResource(R.string.summary_empty_title),
            message = stringResource(R.string.summary_empty_message),
            icon = PfIcons.Steps,
            actionLabel = stringResource(R.string.summary_empty_action),
            onAction = onOpenGoals,
            modifier = modifier,
        )
        is LoadState.Error -> EmptyState(
            title = stringResource(R.string.summary_error_title),
            message = stringResource(R.string.summary_error_message),
            icon = PfIcons.Alert,
            actionLabel = stringResource(R.string.action_retry),
            onAction = { },
            modifier = modifier,
        )
        is LoadState.Ready -> SummaryContent(
            state = current.data,
            onOpenDetails = onOpenDetails,
            onOpenHeartRate = onOpenHeartRate,
            onOpenSleep = onOpenSleep,
            onOpenGoals = onOpenGoals,
            onOpenAchievements = onOpenAchievements,
            contentPadding = contentPadding,
            modifier = modifier,
        )
    }
}

@Composable
private fun SummaryContent(
    state: SummaryUiState,
    onOpenDetails: () -> Unit,
    onOpenHeartRate: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenAchievements: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.background(PfColors.Background),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.m),
    ) {
        item("title") {
            Text(
                text = stringResource(R.string.summary_title).uppercase(),
                style = PfType.overline,
                color = PfColors.TextSecondary,
                modifier = Modifier.padding(horizontal = PfThemeTokens.spacing.l),
            )
        }
        item("ring") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ProgressRing(
                    progress = state.ringProgress,
                    ringSize = 232.dp,
                    strokeWidth = 12.dp,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.steps,
                            style = PfType.display.copy(fontSize = PfType.display.fontSize),
                            color = PfColors.TextPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = stringResource(R.string.metric_steps),
                            style = PfType.caption,
                            color = PfColors.TextSecondary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.summary_step_goal, state.stepGoal),
                            style = PfType.label,
                            color = PfColors.TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                // stringResource est @Composable : la description est calculee hors du bloc
                val ringPercentLabel = "${state.ringPercent} %"
                val ringDescription = stringResource(R.string.summary_ring_description, ringPercentLabel)
                Text(
                    text = stringResource(R.string.summary_percent_done, ringPercentLabel),
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                    modifier = Modifier.semantics { contentDescription = ringDescription },
                )
            }
        }
        item("tiles") {
            Column(
                Modifier.padding(horizontal = PfThemeTokens.spacing.l),
                verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s)) {
                    StatTile(
                        label = stringResource(state.tiles[0].kind.labelRes()),
                        value = state.tiles[0].value,
                        unit = state.tiles[0].unit,
                        caption = comparisonCaption(state.tiles[0].comparison),
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = stringResource(state.tiles[1].kind.labelRes()),
                        value = state.tiles[1].value,
                        unit = state.tiles[1].unit,
                        caption = comparisonCaption(state.tiles[1].comparison),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s)) {
                    StatTile(
                        label = stringResource(state.tiles[2].kind.labelRes()),
                        value = state.tiles[2].value,
                        unit = state.tiles[2].unit,
                        caption = comparisonCaption(state.tiles[2].comparison),
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = stringResource(state.tiles[3].kind.labelRes()),
                        value = state.tiles[3].value,
                        unit = state.tiles[3].unit,
                        caption = comparisonCaption(state.tiles[3].comparison),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        item("details") {
            SectionHeader(
                title = stringResource(R.string.summary_more),
                modifier = Modifier.padding(horizontal = PfThemeTokens.spacing.l),
            )
        }
        item("rows") {
            Column(
                Modifier
                    .padding(horizontal = PfThemeTokens.spacing.l)
                    .background(PfColors.Surface, RoundedCornerShape(16.dp)),
            ) {
                ListRow(
                    title = stringResource(R.string.summary_details),
                    subtitle = stringResource(R.string.summary_details_subtitle),
                    icon = PfIcons.Stats,
                    onClick = onOpenDetails,
                )
                DividerLine()
                ListRow(
                    title = stringResource(R.string.summary_heart_rate),
                    subtitle = stringResource(R.string.summary_heart_rate_subtitle),
                    icon = PfIcons.HeartRate,
                    onClick = onOpenHeartRate,
                )
                DividerLine()
                ListRow(
                    title = stringResource(R.string.summary_sleep),
                    subtitle = stringResource(R.string.summary_sleep_subtitle),
                    icon = PfIcons.Moon,
                    onClick = onOpenSleep,
                )
                DividerLine()
                ListRow(
                    title = stringResource(R.string.summary_goals),
                    subtitle = stringResource(R.string.summary_goals_subtitle, state.goalsPercent),
                    icon = PfIcons.Target,
                    onClick = onOpenGoals,
                )
                DividerLine()
                ListRow(
                    title = stringResource(R.string.summary_achievements),
                    subtitle = stringResource(
                        R.string.summary_achievements_subtitle,
                        state.achievementsUnlocked,
                        state.achievementsTotal,
                    ),
                    icon = PfIcons.Trophy,
                    onClick = onOpenAchievements,
                )
            }
        }
        item("spacer") { Spacer(Modifier.height(PfThemeTokens.spacing.xl)) }
    }
}

@Composable
private fun DividerLine() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PfThemeTokens.spacing.l)
            .height(1.dp)
            .background(PfColors.Outline),
    )
}

/**
 * Comparison caption. Positive changes are green, negative are a soft red, and the
 * sign + icon always accompany the colour so the information never relies on hue.
 */
@Composable
private fun comparisonCaption(comparison: io.pulsefit.domain.model.Comparison): String {
    if (comparison.percent == 0 && comparison.direction == TrendDirection.Flat) {
        return comparison.referenceLabel
    }
    val value = if (comparison.percent > 0) "+${comparison.percent} %" else "${comparison.percent} %"
    return stringResource(R.string.summary_comparison, value, comparison.referenceLabel)
}

/** Optional coloured trend chip, exported for tests and reuse in Détails. */
@Composable
fun TrendChip(percent: Int, referenceLabel: String, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val color = when {
        percent > 0 -> PfColors.Success
        percent < 0 -> PfColors.Danger.copy(alpha = 0.85f)
        else -> PfColors.TextSecondary
    }
    Row(
        modifier = modifier.semantics {
            contentDescription = when {
                percent > 0 -> context.getString(R.string.trend_up, percent, referenceLabel)
                percent < 0 -> context.getString(R.string.trend_down, -percent, referenceLabel)
                else -> context.getString(R.string.trend_flat, referenceLabel)
            }
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (percent > 0) "+$percent %" else "$percent %",
            style = PfType.label,
            color = color,
        )
        Spacer(Modifier.width(6.dp))
        Text(text = referenceLabel, style = PfType.caption, color = PfColors.TextSecondary)
    }
}

/** Maps a tile to its localised label. Keeps every French word in strings.xml. */
@Composable
internal fun TileKind.labelRes(): Int = when (this) {
    TileKind.Calories -> R.string.metric_calories
    TileKind.Steps -> R.string.metric_steps
    TileKind.Distance -> R.string.metric_distance
    TileKind.Heart -> R.string.metric_heart_rate
}
