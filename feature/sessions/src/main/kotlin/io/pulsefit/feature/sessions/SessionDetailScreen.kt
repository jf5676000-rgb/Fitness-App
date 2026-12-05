package io.pulsefit.feature.sessions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.common.LoadState
import io.pulsefit.designsystem.components.AppTopBar
import io.pulsefit.designsystem.components.EmptyState
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.SecondaryButton
import io.pulsefit.designsystem.components.SkeletonLoader
import io.pulsefit.designsystem.components.StatTile
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType

/**
 * Séances → détail d'une séance → Itinéraire (screen 9).
 *
 * The activity name is resolved here, from the enum, so the domain and the view
 * models never hold a French literal: a missing translation is a compile error
 * rather than a string that silently stays French in the English build.
 */
@Composable
internal fun workoutTypeLabel(type: io.pulsefit.domain.model.WorkoutType): String = stringResource(
    when (type) {
        io.pulsefit.domain.model.WorkoutType.Run -> R.string.workout_type_run
        io.pulsefit.domain.model.WorkoutType.Ride -> R.string.workout_type_ride
        io.pulsefit.domain.model.WorkoutType.Hike -> R.string.workout_type_hike
        io.pulsefit.domain.model.WorkoutType.Walk -> R.string.workout_type_walk
        io.pulsefit.domain.model.WorkoutType.Other -> R.string.workout_type_other
    },
)

@Composable
fun SessionDetailScreen(
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SessionDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize().background(PfColors.Background)) {
        AppTopBar(title = stringResource(R.string.session_detail_title), onBack = onBack)
        when (val current = state) {
            LoadState.Loading -> SkeletonLoader(lines = 6)
            is LoadState.Error, is LoadState.Empty -> EmptyState(
                title = stringResource(R.string.session_detail_missing),
                message = stringResource(R.string.session_detail_missing_message),
                icon = PfIcons.Activity,
            )
            is LoadState.Ready -> Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PfThemeTokens.spacing.l),
                verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.m),
            ) {
                Text(
                    text = current.data.title ?: workoutTypeLabel(current.data.type),
                    style = PfType.headline,
                    color = PfColors.TextPrimary,
                )
                Text(
                    text = "${workoutTypeLabel(current.data.type)} · ${current.data.dateLabel}",
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                )
                PfCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.l)) {
                        Text(current.data.distance, style = PfType.headline, color = PfColors.TextPrimary)
                        Text(
                            text = current.data.duration,
                            style = PfType.title,
                            color = PfColors.TextSecondary,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s)) {
                    StatTile(stringResource(R.string.session_pace), current.data.pace, Modifier.weight(1f))
                    StatTile(stringResource(R.string.session_calories), current.data.calories, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s)) {
                    StatTile(stringResource(R.string.session_heart), current.data.avgHeartRate, Modifier.weight(1f))
                    StatTile(stringResource(R.string.session_elevation), current.data.elevation, Modifier.weight(1f))
                }
                if (current.data.hasRoute) {
                    SecondaryButton(
                        text = stringResource(R.string.session_open_route),
                        onClick = { onOpenRoute(current.data.id) },
                        icon = PfIcons.Route,
                    )
                }
                Spacer(Modifier.height(PfThemeTokens.spacing.xl))
            }
        }
    }
}
