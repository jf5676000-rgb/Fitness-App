package io.pulsefit.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.common.LoadState
import io.pulsefit.designsystem.components.AchievementBadge
import io.pulsefit.designsystem.components.AppTopBar
import io.pulsefit.designsystem.components.BadgeState
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.SkeletonLoader
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType

/**
 * Écran 11 — Succès.
 * Hexagonal badges: unlocked in solid orange with the unlock date, locked in grey
 * with a padlock and a "current / target" progress. Criteria are revealed on touch
 * in a detail card above the grid, and the grid is padded so no badge is ever cut
 * off at the bottom of the screen (the mock's bug).
 */
@Composable
fun AchievementsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AchievementsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize().background(PfColors.Background)) {
        AppTopBar(title = stringResource(R.string.achievements_title), onBack = onBack)
        when (val current = state) {
            LoadState.Loading -> SkeletonLoader(lines = 6)
            is LoadState.Error, is LoadState.Empty -> SkeletonLoader(lines = 2)
            is LoadState.Ready -> AchievementsContent(
                state = current.data,
                onSelect = viewModel::onSelect,
            )
        }
    }
}

@Composable
private fun AchievementsContent(state: AchievementsUiState, onSelect: (io.pulsefit.domain.model.AchievementKey?) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = PfThemeTokens.spacing.l,
            end = PfThemeTokens.spacing.l,
            top = PfThemeTokens.spacing.s,
            bottom = PfThemeTokens.spacing.xxxl,
        ),
        horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.m),
        verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.l),
    ) {
        item(span = { GridItemSpan(3) }) {
            Column {
                Text(
                    text = stringResource(R.string.achievements_counter, state.unlocked, state.total),
                    style = PfType.overline,
                    color = PfColors.TextSecondary,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        state.selected?.let { selected ->
            item(span = { GridItemSpan(3) }) {
                PfCard {
                    Text(achievementTitle(selected.key), style = PfType.title, color = PfColors.TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        achievementCriterion(selected.key),
                        style = PfType.body,
                        color = PfColors.TextSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (selected.unlocked) {
                            stringResource(R.string.achievements_unlocked_on, selected.dateLabel.orEmpty())
                        } else {
                            stringResource(R.string.achievements_progress, progressText(selected))
                        },
                        style = PfType.caption,
                        color = if (selected.unlocked) PfColors.Success else PfColors.TextSecondary,
                    )
                }
            }
        }
        items(state.badges, key = { it.key.name }) { badge ->
            AchievementBadge(
                title = achievementTitle(badge.key),
                state = if (badge.unlocked) BadgeState.Unlocked else BadgeState.Locked,
                dateLabel = badge.dateLabel,
                progressLabel = if (badge.unlocked) null else progressText(badge),
                progress = badge.progress,
                onClick = { onSelect(badge.key) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Badge names and criteria, keyed by achievement so translations stay exhaustive. */
@Composable
internal fun achievementTitle(key: io.pulsefit.domain.model.AchievementKey): String = stringResource(
    when (key) {
        io.pulsefit.domain.model.AchievementKey.FirstWorkout -> R.string.achievement_first_workout
        io.pulsefit.domain.model.AchievementKey.TenThousandSteps -> R.string.achievement_ten_thousand_steps
        io.pulsefit.domain.model.AchievementKey.FirstFiveK -> R.string.achievement_first_five_k
        io.pulsefit.domain.model.AchievementKey.TenKRun -> R.string.achievement_ten_k
        io.pulsefit.domain.model.AchievementKey.Cyclist50k -> R.string.achievement_cyclist
        io.pulsefit.domain.model.AchievementKey.Explorer5Routes -> R.string.achievement_explorer
        io.pulsefit.domain.model.AchievementKey.Streak7 -> R.string.achievement_streak
    },
)

@Composable
internal fun achievementCriterion(key: io.pulsefit.domain.model.AchievementKey): String = stringResource(
    when (key) {
        io.pulsefit.domain.model.AchievementKey.FirstWorkout -> R.string.achievement_first_workout_criterion
        io.pulsefit.domain.model.AchievementKey.TenThousandSteps -> R.string.achievement_ten_thousand_steps_criterion
        io.pulsefit.domain.model.AchievementKey.FirstFiveK -> R.string.achievement_first_five_k_criterion
        io.pulsefit.domain.model.AchievementKey.TenKRun -> R.string.achievement_ten_k_criterion
        io.pulsefit.domain.model.AchievementKey.Cyclist50k -> R.string.achievement_cyclist_criterion
        io.pulsefit.domain.model.AchievementKey.Explorer5Routes -> R.string.achievement_explorer_criterion
        io.pulsefit.domain.model.AchievementKey.Streak7 -> R.string.achievement_streak_criterion
    },
)

/** "8,2 / 10 km" or "4 / 7 jours", always with its unit. */
@Composable
internal fun progressText(badge: BadgeUi): String {
    val unit = when (badge.unit) {
        BadgeUnit.Kilometres -> stringResource(R.string.unit_km)
        BadgeUnit.Count -> stringResource(R.string.unit_count)
        null -> return "${badge.currentLabel} / ${badge.targetLabel}"
    }
    return stringResource(R.string.achievements_progress_ratio, badge.currentLabel, badge.targetLabel, unit)
}
