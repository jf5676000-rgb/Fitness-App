package io.pulsefit.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import io.pulsefit.common.LoadState
import io.pulsefit.designsystem.chart.BarPoint
import io.pulsefit.designsystem.chart.PfBarChart
import io.pulsefit.designsystem.components.AppTopBar
import io.pulsefit.designsystem.components.DateStepper
import io.pulsefit.designsystem.components.ErrorState
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.SegmentedControl
import io.pulsefit.designsystem.components.SkeletonLoader
import io.pulsefit.designsystem.components.StatTile
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType
import io.pulsefit.domain.model.StatsPeriod

/**
 * Écran 3 — Détails.
 * SegmentedControl + DateStepper, one big value with an explicit comparison
 * ("+12 % vs semaine dernière", green when positive, grey/red when negative),
 * a graduated histogram with tooltip and a 4-metric grid underneath.
 */
@Composable
fun DetailsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize().background(PfColors.Background)) {
        AppTopBar(title = stringResource(R.string.details_title), onBack = onBack)
        when (val current = state) {
            LoadState.Loading -> SkeletonLoader(lines = 6)
            is LoadState.Error -> ErrorState(
                title = stringResource(R.string.details_error_title),
                message = stringResource(R.string.details_error_message),
                retryLabel = stringResource(R.string.action_retry),
                onRetry = { },
            )
            is LoadState.Empty -> ErrorState(
                title = stringResource(R.string.details_empty_title),
                message = stringResource(R.string.details_empty_message),
                retryLabel = stringResource(R.string.action_retry),
                onRetry = { },
            )
            is LoadState.Ready -> DetailsContent(
                state = current.data,
                onPeriod = viewModel::selectPeriod,
                onPrevious = viewModel::previousPeriod,
                onNext = viewModel::nextPeriod,
            )
        }
    }
}

@Composable
private fun DetailsContent(
    state: DetailsUiState,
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
            selectedIndex = StatsPeriod.entries.indexOf(state.period),
            onSelect = onPeriod,
        )
        DateStepper(label = state.dateLabel, onPrevious = onPrevious, onNext = onNext, canGoNext = state.canGoNext)

        Row(verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
            Text(text = state.headlineValue, style = PfType.display, color = PfColors.TextPrimary, maxLines = 1)
            Spacer(Modifier.height(0.dp))
            Text(
                text = state.headlineUnit,
                style = PfType.body,
                color = PfColors.TextSecondary,
                modifier = Modifier.padding(start = 6.dp, bottom = 10.dp),
            )
        }
        TrendChip(percent = state.comparison.percent, referenceLabel = state.comparison.referenceLabel)

        PfCard {
            PfBarChart(
                bars = state.points.map { BarPoint(it.label, it.value, it.valueLabel) },
                yUnit = "kcal",
                contentDescription = stringResource(R.string.details_chart_description),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s)) {
            StatTile(
                label = stringResource(state.tiles[0].labelRes),
                value = state.tiles[0].value,
                unit = state.tiles[0].unit,
                caption = state.tiles[0].captionRes?.let { stringResource(it) },
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(state.tiles[1].labelRes),
                value = state.tiles[1].value,
                unit = state.tiles[1].unit,
                caption = state.tiles[1].captionRes?.let { stringResource(it) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s)) {
            StatTile(
                label = stringResource(state.tiles[2].labelRes),
                value = state.tiles[2].value,
                unit = state.tiles[2].unit,
                caption = state.tiles[2].captionRes?.let { stringResource(it) },
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(state.tiles[3].labelRes),
                value = state.tiles[3].value,
                unit = state.tiles[3].unit,
                caption = state.tiles[3].captionRes?.let { stringResource(it) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(PfThemeTokens.spacing.xl))
    }
}

/** Segmented-control labels, resolved from resources (FR: JOUR/SEMAINE/MOIS/ANNÉE). */
@Composable
internal fun periodLabel(period: StatsPeriod): String = stringResource(
    when (period) {
        StatsPeriod.Day -> R.string.period_day
        StatsPeriod.Week -> R.string.period_week
        StatsPeriod.Month -> R.string.period_month
        StatsPeriod.Year -> R.string.period_year
    },
)
