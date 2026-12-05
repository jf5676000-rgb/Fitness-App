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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.common.LoadState
import io.pulsefit.designsystem.components.AppTopBar
import io.pulsefit.designsystem.components.FieldGap
import io.pulsefit.designsystem.components.PfBottomSheet
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.PfNumberField
import io.pulsefit.designsystem.components.ProgressRing
import io.pulsefit.designsystem.components.SecondaryButton
import io.pulsefit.designsystem.components.SkeletonLoader
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType

/**
 * Écran 10 — Objectifs.
 * The weekly ring shows a computed percentage and the "minutes / cible" text stays
 * consistent with it. The three goals are checked automatically from measurements
 * (never typed in). "Modifier les objectifs" opens a validated numeric bottom sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val draft by viewModel.draftState.collectAsStateWithLifecycle()
    var sheetOpen by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Column(modifier.fillMaxSize().background(PfColors.Background)) {
        AppTopBar(title = stringResource(R.string.goals_title), onBack = onBack)
        when (val current = state) {
            LoadState.Loading -> SkeletonLoader(lines = 5)
            is LoadState.Error, is LoadState.Empty -> SkeletonLoader(lines = 2)
            is LoadState.Ready -> GoalsContent(
                state = current.data,
                onChange = { sheetOpen = true },
            )
        }
    }

    if (sheetOpen) {
        PfBottomSheet(
            sheetState = sheetState,
            onDismiss = { sheetOpen = false },
            title = stringResource(R.string.goals_edit_title),
        ) {
            PfNumberField(
                label = stringResource(R.string.goals_field_minutes),
                value = draft.weeklyMinutes,
                onValueChange = { viewModel.onDraftChange(draft.copy(weeklyMinutes = it)) },
                suffix = "min",
                isError = draft.weeklyMinutesError != null,
                supportingText = draft.weeklyMinutesError?.let { goalErrorText(it) },
            )
            FieldGap()
            PfNumberField(
                label = stringResource(R.string.goals_field_steps),
                value = draft.dailySteps,
                onValueChange = { viewModel.onDraftChange(draft.copy(dailySteps = it)) },
                suffix = "pas",
                isError = draft.dailyStepsError != null,
                supportingText = draft.dailyStepsError?.let { goalErrorText(it) },
            )
            FieldGap()
            PfNumberField(
                label = stringResource(R.string.goals_field_calories),
                value = draft.dailyCalories,
                onValueChange = { viewModel.onDraftChange(draft.copy(dailyCalories = it)) },
                suffix = "kcal",
                isError = draft.dailyCaloriesError != null,
                supportingText = draft.dailyCaloriesError?.let { goalErrorText(it) },
            )
            Spacer(Modifier.height(20.dp))
            SecondaryButton(
                text = stringResource(R.string.goals_save),
                onClick = {
                    viewModel.save()
                    sheetOpen = false
                },
                enabled = draft.isValid,
            )
        }
    }
}

@Composable
private fun GoalsContent(state: GoalsUiState, onChange: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PfThemeTokens.spacing.l),
        verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.m),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ProgressRing(
                progress = state.percent / 100f,
                ringSize = 208.dp,
                strokeWidth = 12.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${state.percent} %",
                        style = PfType.display,
                        color = PfColors.TextPrimary,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.goals_week_goal),
                        style = PfType.caption,
                        color = PfColors.TextSecondary,
                    )
                }
            }
        }
        Text(
            text = state.ratioLabel,
            style = PfType.body,
            color = PfColors.TextSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Progression : ${state.ratioLabel}" },
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        state.rows.forEach { row ->
            GoalRow(row)
        }
        SecondaryButton(
            text = stringResource(R.string.goals_edit),
            onClick = onChange,
        )
        Spacer(Modifier.height(PfThemeTokens.spacing.xl))
    }
}

@Composable
private fun GoalRow(row: GoalRowUi) {
    PfCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (row.reached) PfColors.Accent else PfColors.SurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (row.reached) PfIcons.Check else PfIcons.Target,
                    contentDescription = null,
                    tint = if (row.reached) PfColors.OnAccent else PfColors.TextDisabled,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(goalTitle(row.id), style = PfType.body, color = PfColors.TextPrimary)
                Text(goalTarget(row.id, row.targetValue), style = PfType.caption, color = PfColors.TextSecondary)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(row.valueLabel, style = PfType.title, color = PfColors.TextPrimary)
                Text(
                    text = if (row.reached) stringResource(R.string.goals_reached) else stringResource(R.string.goals_in_progress),
                    style = PfType.caption,
                    color = if (row.reached) PfColors.Success else PfColors.TextSecondary,
                    modifier = Modifier.semantics {
                        contentDescription = if (row.reached) "Objectif atteint" else "Objectif en cours"
                    },
                )
            }
        }
    }
}

/** Localised titles and target sentences for the three goals. */
@Composable
internal fun goalTitle(kind: GoalKind): String = stringResource(
    when (kind) {
        GoalKind.Minutes -> R.string.goals_minutes_title
        GoalKind.Steps -> R.string.goals_steps_title
        GoalKind.Calories -> R.string.goals_calories_title
    },
)

@Composable
internal fun goalTarget(kind: GoalKind, target: String): String = stringResource(
    when (kind) {
        GoalKind.Minutes -> R.string.goals_target_minutes
        GoalKind.Steps -> R.string.goals_target_steps
        GoalKind.Calories -> R.string.goals_target_calories
    },
    target,
)

/** Turns a typed validation failure into the message shown under the field. */
@Composable
internal fun goalErrorText(error: GoalFieldError): String = when (error) {
    GoalFieldError.Required -> stringResource(R.string.goals_error_required)
    GoalFieldError.NotANumber -> stringResource(R.string.goals_error_number)
    is GoalFieldError.OutOfRange -> stringResource(
        R.string.goals_error_range,
        error.min,
        error.max,
    )
}
