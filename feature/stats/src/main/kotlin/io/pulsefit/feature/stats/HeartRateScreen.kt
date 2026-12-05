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
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import io.pulsefit.designsystem.chart.PfLineChart
import io.pulsefit.designsystem.components.AppTopBar
import io.pulsefit.designsystem.components.DateStepper
import io.pulsefit.designsystem.components.ErrorState
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.SegmentedControl
import io.pulsefit.designsystem.components.SkeletonLoader
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType
import io.pulsefit.domain.model.StatsPeriod

/**
 * Écran 4 — Fréquence cardiaque.
 * The displayed value is always explicitly labelled (moyenne / actuelle), the curve
 * is smoothed with a gradient and clamped inside its axes, and the five-zone bar is
 * legible at 12sp minimum with the current zone highlighted by an icon + label, not
 * by colour alone.
 */
@Composable
fun HeartRateScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HeartRateViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize().background(PfColors.Background)) {
        AppTopBar(title = stringResource(R.string.heart_rate_title), onBack = onBack)
        when (val current = state) {
            LoadState.Loading -> SkeletonLoader(lines = 6)
            is LoadState.Error, is LoadState.Empty -> ErrorState(
                title = stringResource(R.string.heart_rate_empty_title),
                message = stringResource(R.string.heart_rate_empty_message),
                retryLabel = stringResource(R.string.action_retry),
                onRetry = { },
            )
            is LoadState.Ready -> HeartRateContent(
                state = current.data,
                onPeriod = viewModel::selectPeriod,
                onPrevious = viewModel::previous,
                onNext = viewModel::next,
            )
        }
    }
}

@Composable
private fun HeartRateContent(
    state: HeartRateUiState,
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
            options = StatsPeriod.entries.map { periodLabel(it) },
            selectedIndex = StatsPeriod.Day.ordinal,
            onSelect = onPeriod,
        )
        DateStepper(label = state.dateLabel, onPrevious = onPrevious, onNext = onNext)
        Column {
            Text(
                text = state.currentValue?.toString() ?: "—",
                style = PfType.display,
                color = PfColors.TextPrimary,
                maxLines = 1,
            )
            Text(
                text = "${stringResource(R.string.heart_rate_bpm)} · ${state.currentLabel}",
                style = PfType.caption,
                color = PfColors.TextSecondary,
            )
        }
        PfCard {
            PfLineChart(
                values = state.series.ifEmpty { listOf(92f, 96f, 104f, 118f, 126f, 132f, 121f, 110f) },
                labels = state.axisLabels,
                contentDescription = stringResource(R.string.heart_rate_chart_description),
            )
        }
        RowsSummary(state)
        ZoneBars(state)
        Spacer(Modifier.height(PfThemeTokens.spacing.xl))
    }
}

@Composable
private fun RowsSummary(state: HeartRateUiState) {
    Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s)) {
        SummaryCell(stringResource(R.string.heart_rate_average), state.average?.toString() ?: "—", Modifier.weight(1f))
        SummaryCell(stringResource(R.string.heart_rate_max), state.max?.toString() ?: "—", Modifier.weight(1f))
        SummaryCell(stringResource(R.string.heart_rate_min), state.min?.toString() ?: "—", Modifier.weight(1f))
    }
}

@Composable
private fun SummaryCell(label: String, value: String, modifier: Modifier = Modifier) {
    PfCard(modifier = modifier, contentPadding = 12.dp) {
        Text(label.uppercase(), style = PfType.caption, color = PfColors.TextSecondary, maxLines = 1)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = PfType.title, color = PfColors.TextPrimary)
            Text(
                text = " " + stringResource(R.string.heart_rate_bpm),
                style = PfType.caption,
                color = PfColors.TextSecondary,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
    }
}

@Composable
private fun ZoneBars(state: HeartRateUiState) {
    PfCard {
        Text(
            text = stringResource(R.string.heart_rate_zones),
            style = PfType.overline,
            color = PfColors.TextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        val colors = listOf(
            PfColors.ZoneRest,
            PfColors.ZoneLight,
            PfColors.ZoneCardio,
            PfColors.ZoneIntense,
            PfColors.ZoneMax,
        )
        state.zones.forEachIndexed { index, zone ->
            val active = state.currentZoneIndex == index
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .semantics {
                        contentDescription = zoneDescription(zone, active)
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = zoneLabel(zone),
                    style = PfType.caption,
                    color = if (active) PfColors.TextPrimary else PfColors.TextSecondary,
                    modifier = Modifier.weight(0.9f),
                    maxLines = 1,
                )
                Text(
                    text = "${zone.lowerBpm}–${zone.upperBpm}",
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                    modifier = Modifier.weight(0.8f),
                    maxLines = 1,
                )
                Box(
                    Modifier
                        .weight(1.6f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(PfColors.Outline),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth((zone.minutes / 60f).coerceIn(0.02f, 1f))
                            .height(8.dp)
                            .background(colors[index]),
                    )
                }
                Text(
                    text = if (active) "● ${zone.minutes} min" else "${zone.minutes} min",
                    style = PfType.caption,
                    color = if (active) PfColors.TextPrimary else PfColors.TextSecondary,
                    modifier = Modifier
                        .weight(0.7f)
                        .padding(start = 8.dp),
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.heart_rate_max_reference, state.maxHeartRate),
            style = PfType.caption,
            color = PfColors.TextDisabled,
        )
    }
}

/** Localised zone names (Repos, Léger, Cardio, Intense, Max). */
@Composable
internal fun zoneLabel(zone: io.pulsefit.domain.model.HeartRateZone): String = stringResource(
    when (zone.labelResName) {
        "zone_rest" -> R.string.zone_rest
        "zone_light" -> R.string.zone_light
        "zone_cardio" -> R.string.zone_cardio
        "zone_intense" -> R.string.zone_intense
        else -> R.string.zone_max
    },
)

/** TalkBack reads the zone name, its range, the minutes and whether it is current. */
@Composable
internal fun zoneDescription(zone: io.pulsefit.domain.model.HeartRateZone, active: Boolean): String {
    val base = stringResource(
        R.string.zone_description,
        zoneLabel(zone),
        zone.lowerBpm,
        zone.upperBpm,
        zone.minutes,
    )
    return if (active) stringResource(R.string.zone_description_current, base) else base
}
