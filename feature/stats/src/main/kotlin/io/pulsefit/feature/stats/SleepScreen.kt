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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.common.LoadState
import io.pulsefit.designsystem.chart.SleepPhaseChart
import io.pulsefit.designsystem.components.AppTopBar
import io.pulsefit.designsystem.components.DateStepper
import io.pulsefit.designsystem.components.ErrorState
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.SegmentedControl
import io.pulsefit.designsystem.components.SkeletonLoader
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType

/**
 * Écran 5 — Sommeil.
 * Total duration, a real hypnogram (Éveillé / REM / Léger / Profond) with the night
 * axis from 22 h to 06 h, an explicit legend, a Qualité card explaining the score,
 * and a Sommeil profond card. The grey block of the reference mock is gone.
 */
@Composable
fun SleepScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SleepViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize().background(PfColors.Background)) {
        AppTopBar(title = stringResource(R.string.sleep_title), onBack = onBack)
        when (val current = state) {
            LoadState.Loading -> SkeletonLoader(lines = 6)
            is LoadState.Error, is LoadState.Empty -> ErrorState(
                title = stringResource(R.string.sleep_empty_title),
                message = stringResource(R.string.sleep_empty_message),
                retryLabel = stringResource(R.string.action_retry),
                onRetry = { },
            )
            is LoadState.Ready -> SleepContent(
                state = current.data,
                onPeriod = viewModel::selectPeriod,
                onPrevious = viewModel::previous,
                onNext = viewModel::next,
            )
        }
    }
}

@Composable
private fun SleepContent(
    state: SleepUiState,
    onPeriod: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PfThemeTokens.spacing.l),
        verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.m),
    ) {
        SegmentedControl(
            options = io.pulsefit.domain.model.StatsPeriod.entries.map { periodLabel(it) },
            selectedIndex = 0,
            onSelect = onPeriod,
        )
        DateStepper(label = state.dateLabel, onPrevious = onPrevious, onNext = onNext)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(state.totalLabel, style = PfType.display, color = PfColors.TextPrimary, maxLines = 1)
        }
        Text(
            text = stringResource(R.string.sleep_window, state.bedtime, state.wake),
            style = PfType.caption,
            color = PfColors.TextSecondary,
        )

        PfCard {
            Text(
                text = stringResource(R.string.sleep_phases_title).uppercase(),
                style = PfType.overline,
                color = PfColors.TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            SleepPhaseChart(
                segments = state.segments,
                startHourLabel = "22 h",
                endHourLabel = "06 h",
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LegendRow(PfColors.SleepAwake, stringResource(R.string.sleep_phase_awake), state.legend[0].durationLabel)
                LegendRow(PfColors.SleepRem, stringResource(R.string.sleep_phase_rem), state.legend[1].durationLabel)
                LegendRow(PfColors.SleepLight, stringResource(R.string.sleep_phase_light), state.legend[2].durationLabel)
                LegendRow(PfColors.SleepDeep, stringResource(R.string.sleep_phase_deep), state.legend[3].durationLabel)
            }
        }

        PfCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sleep_quality_title).uppercase(),
                        style = PfType.overline,
                        color = PfColors.TextSecondary,
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = state.qualityScore.toString(),
                            style = PfType.headline,
                            color = PfColors.TextPrimary,
                        )
                        Text(
                            text = " / 100",
                            style = PfType.caption,
                            color = PfColors.TextSecondary,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    R.string.sleep_quality_explanation,
                    state.qualityFacts.asleepMinutes / 60,
                    state.qualityFacts.asleepMinutes % 60,
                    (state.qualityFacts.deepShare * 100).toInt(),
                    (state.qualityFacts.remShare * 100).toInt(),
                    state.qualityFacts.awakenings,
                ),
                style = PfType.caption,
                color = PfColors.TextSecondary,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s)) {
            PfCard(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.sleep_deep_title).uppercase(),
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                    maxLines = 1,
                )
                Text(state.deepLabel, style = PfType.title, color = PfColors.TextPrimary)
            }
            PfCard(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.sleep_awake_title).uppercase(),
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                    maxLines = 1,
                )
                Text(state.awakeLabel, style = PfType.title, color = PfColors.TextPrimary)
            }
        }
        Spacer(Modifier.height(PfThemeTokens.spacing.xl))
    }
}

@Composable
private fun LegendRow(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = PfType.caption,
            color = PfColors.TextSecondary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Text(text = value, style = PfType.caption, color = PfColors.TextPrimary, maxLines = 1)
    }
}
