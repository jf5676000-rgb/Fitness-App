package io.pulsefit.feature.home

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.common.LoadState
import io.pulsefit.designsystem.chart.MiniSparkline
import io.pulsefit.designsystem.components.EmptyState
import io.pulsefit.designsystem.components.ErrorState
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.PrimaryButton
import io.pulsefit.designsystem.components.SectionHeader
import io.pulsefit.designsystem.components.SkeletonLoader
import io.pulsefit.designsystem.components.pfClickable
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType
import io.pulsefit.domain.model.WorkoutType

/**
 * Écran 1 — Activité.
 *
 * The orange hero card carries the primary datum of the screen (active time
 * today) and nothing decorative. The bottom bar is a sibling of this list inside
 * RootScaffold: content scrolls above it, it never overlaps the list.
 */
@Composable
fun ActivityScreen(
    onStartSession: () -> Unit,
    onOpenSession: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: ActivityViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val current = state) {
        LoadState.Loading -> SkeletonLoader(lines = 6)
        is LoadState.Error -> ErrorState(
            title = stringResource(R.string.activity_error_title),
            message = stringResource(R.string.activity_error_message),
            retryLabel = stringResource(R.string.action_retry),
            onRetry = { },
        )
        is LoadState.Empty -> LazyColumn(
            modifier = modifier.background(PfColors.Background),
            contentPadding = contentPadding,
        ) {
            item {
                EmptyState(
                    title = stringResource(R.string.activity_empty_title),
                    message = stringResource(R.string.activity_empty_message),
                    icon = PfIcons.Activity,
                    actionLabel = stringResource(R.string.activity_empty_action),
                    onAction = onStartSession,
                )
            }
        }
        is LoadState.Ready -> ActivityContent(
            state = current.data,
            onStartSession = onStartSession,
            onOpenSession = onOpenSession,
            contentPadding = contentPadding,
            modifier = modifier,
        )
    }
}

@Composable
private fun ActivityContent(
    state: ActivityUiState,
    onStartSession: () -> Unit,
    onOpenSession: (String) -> Unit,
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
                text = stringResource(R.string.activity_title).uppercase(),
                style = PfType.overline,
                color = PfColors.TextSecondary,
                modifier = Modifier.padding(horizontal = PfThemeTokens.spacing.l),
            )
        }
        item("hero") { HeroCard(state = state) }
        item("start") {
            PrimaryButton(
                text = stringResource(R.string.activity_start),
                onClick = onStartSession,
                icon = PfIcons.Play,
                modifier = Modifier.padding(horizontal = PfThemeTokens.spacing.l),
            )
        }
        item("sessions-header") {
            SectionHeader(
                title = stringResource(R.string.activity_recent_sessions),
                modifier = Modifier.padding(horizontal = PfThemeTokens.spacing.l),
            )
        }
        items(state.sessions, key = { it.id }) { session ->
            SessionRow(session = session, onClick = { onOpenSession(session.id) })
        }
        if (state.sessions.isEmpty()) {
            item("no-sessions") {
                PfCard(modifier = Modifier.padding(horizontal = PfThemeTokens.spacing.l)) {
                    Text(
                        text = stringResource(R.string.activity_no_sessions),
                        style = PfType.body,
                        color = PfColors.TextSecondary,
                    )
                }
            }
        }
        item("spacer") { Spacer(Modifier.height(PfThemeTokens.spacing.xl)) }
    }
}

@Composable
private fun HeroCard(state: ActivityUiState) {
    Box(
        Modifier
            .padding(horizontal = PfThemeTokens.spacing.l)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(PfColors.Accent, PfColors.AccentPressed)))
            .padding(16.dp),
    ) {
        Column {
            Text(
                text = stringResource(R.string.activity_hero_label).uppercase(),
                style = PfType.caption.copy(letterSpacing = 1.1.sp),
                color = PfColors.OnAccent.copy(alpha = 0.75f),
                maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = state.heroTime,
                style = PfType.display,
                color = PfColors.OnAccent,
                maxLines = 1,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                HeroMetric(stringResource(R.string.metric_calories), state.calories, "kcal")
                HeroMetric(stringResource(R.string.metric_distance), state.distance, null)
                HeroMetric(stringResource(R.string.metric_heart), state.heartRate, "bpm")
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                MiniSparkline(
                    values = state.heartRateSeries.ifEmpty { listOf(70f, 74f, 72f, 78f, 76f, 80f) },
                    modifier = Modifier.weight(1f),
                    color = PfColors.OnAccent.copy(alpha = 0.85f),
                    contentDescription = stringResource(R.string.activity_hero_curve),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = state.heartRateSeries.maxOrNull()?.toInt()?.let { "$it bpm" } ?: "—",
                    style = PfType.caption,
                    color = PfColors.OnAccent.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
private fun HeroMetric(label: String, value: String, unit: String?) {
    Column {
        Text(
            text = label.uppercase(),
            style = PfType.caption.copy(letterSpacing = 0.9.sp),
            color = PfColors.OnAccent.copy(alpha = 0.72f),
            maxLines = 1,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = PfType.title, color = PfColors.OnAccent, maxLines = 1)
            if (unit != null) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = unit,
                    style = PfType.caption,
                    color = PfColors.OnAccent.copy(alpha = 0.75f),
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun SessionRow(session: SessionRowUi, onClick: () -> Unit) {
    PfCard(
        modifier = Modifier
            .padding(horizontal = PfThemeTokens.spacing.l)
            .fillMaxWidth()
            .pfClickable(onClickLabel = session.title ?: workoutTypeLabel(session.type), onClick = onClick),
        color = PfColors.Surface,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PfColors.SurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (session.type) {
                        WorkoutType.Ride -> PfIcons.Bike
                        WorkoutType.Hike -> PfIcons.Hike
                        WorkoutType.Walk -> PfIcons.Walk
                        WorkoutType.Run, WorkoutType.Other -> PfIcons.Run
                    },
                    contentDescription = null,
                    tint = PfColors.Accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = session.title ?: workoutTypeLabel(session.type),
                    style = PfType.body,
                    color = PfColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${session.distanceLabel} · ${session.subtitle}",
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            MiniSparkline(
                values = session.sparkline,
                modifier = Modifier.width(56.dp),
                color = PfColors.Accent,
                contentDescription = null,
            )
            Icon(
                PfIcons.ChevronRight,
                contentDescription = null,
                tint = PfColors.TextDisabled,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun workoutTypeLabel(type: WorkoutType): String = stringResource(
    when (type) {
        WorkoutType.Run -> R.string.workout_type_run
        WorkoutType.Ride -> R.string.workout_type_ride
        WorkoutType.Hike -> R.string.workout_type_hike
        WorkoutType.Walk -> R.string.workout_type_walk
        WorkoutType.Other -> R.string.workout_type_other
    },
)
