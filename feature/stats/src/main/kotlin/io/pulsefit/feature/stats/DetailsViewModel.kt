package io.pulsefit.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.common.LoadState
import io.pulsefit.domain.analytics.Analytics
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.Comparison
import io.pulsefit.domain.model.SeriesPoint
import io.pulsefit.domain.model.StatsPeriod
import io.pulsefit.domain.model.UnitSystem
import io.pulsefit.domain.repository.GoalsRepository
import io.pulsefit.domain.repository.MetricsRepository
import io.pulsefit.domain.repository.PreferencesRepository
import io.pulsefit.domain.usecase.ObservePeriodSeriesUseCase
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Label and caption travel as resource ids so nothing is hardcoded in French. */
data class MetricTileUi(
    val labelRes: Int,
    val value: String,
    val unit: String?,
    val captionRes: Int? = null,
)

data class DetailsUiState(
    val period: StatsPeriod,
    val period: StatsPeriod,
    val dateLabel: String,
    val headlineValue: String,
    val headlineUnit: String,
    val comparison: Comparison,
    val points: List<SeriesPoint>,
    val tiles: List<MetricTileUi>,
    val canGoNext: Boolean,
)

/**
 * Détails screen. One period selector drives every number on screen, and the
 * comparison always names the previous period explicitly (e.g. "vs semaine
 * dernière") instead of showing a naked "+12 %".
 */
@HiltViewModel
class DetailsViewModel @Inject constructor(
    private val metrics: MetricsRepository,
    private val preferences: PreferencesRepository,
    private val goals: GoalsRepository,
    private val periodSeries: ObservePeriodSeriesUseCase,
) : ViewModel() {

    private val anchor = MutableStateFlow(LocalDate.now())
    private val period = MutableStateFlow(StatsPeriod.Week)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<LoadState<DetailsUiState>> = combine(anchor, period, preferences.observe()) { date, period, prefs ->
        Triple(date, period, prefs)
    }.flatMapLatest { (date, period, prefs) ->
        val locale = Format.localeFor(prefs.language)
        val current = periodSeries(
            anchor = date,
            period = period,
            locale = locale,
            value = { it.activeCalories.toFloat() },
            labelFormatter = { day -> shortLabel(day, period, locale) },
            valueFormatter = { value -> Format.thousands(value.toInt(), locale) },
        )
        val previousRange = previousRange(date, period)
        val previous = metrics.observeRange(previousRange.first, previousRange.second)
        combine(current, previous) { series, previousDays ->
            val total = series.total
            val previousTotal = previousDays.sumOf { it.activeCalories }.toFloat()
            val comparison = Analytics.comparison(
                total.toDouble(),
                previousTotal.toDouble(),
                referenceLabel(period),
            )
            val average = if (series.points.isEmpty()) 0f else series.points.map { it.value }.average().toFloat()
            LoadState.Ready(
                DetailsUiState(
                    period = period,
                    period = period,
                    dateLabel = Format.stepperLabel(date, LocalDate.now(), locale),
                    headlineValue = Format.thousands(total.toInt(), locale),
                    headlineUnit = "kcal",
                    comparison = comparison,
                    points = series.points,
                    tiles = listOf(
                        MetricTileUi(R.string.metric_calories, Format.thousands(total.toInt(), locale), "kcal", R.string.details_tile_total),
                        MetricTileUi(R.string.metric_steps, Format.thousands(previousDays.sumOf { it.steps }, locale), null, R.string.details_tile_cumulative),
                        MetricTileUi(R.string.metric_distance, Format.decimal(Format.distanceValue(previousDays.sumOf { it.distanceMeters }, prefs.units), locale), Format.distanceUnit(prefs.units), null),
                        MetricTileUi(
                            labelRes = R.string.details_tile_average,
                            value = Format.thousands(average.toInt(), locale),
                            unit = "kcal",
                            captionRes = if (period == StatsPeriod.Week) R.string.details_tile_per_day else R.string.details_tile_per_period,
                        ),
                    ),
                    canGoNext = !date.isAfter(LocalDate.now()),
                ),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    fun selectPeriod(index: Int) {
        val values = StatsPeriod.entries
        period.value = values.getOrElse(index) { StatsPeriod.Week }
    }

    fun previousPeriod() {
        anchor.value = when (period.value) {
            StatsPeriod.Day -> anchor.value.minusDays(1)
            StatsPeriod.Week -> anchor.value.minusWeeks(1)
            StatsPeriod.Month -> anchor.value.minusMonths(1)
            StatsPeriod.Year -> anchor.value.minusYears(1)
        }
    }

    fun nextPeriod() {
        val candidate = when (period.value) {
            StatsPeriod.Day -> anchor.value.plusDays(1)
            StatsPeriod.Week -> anchor.value.plusWeeks(1)
            StatsPeriod.Month -> anchor.value.plusMonths(1)
            StatsPeriod.Year -> anchor.value.plusYears(1)
        }
        if (!candidate.isAfter(LocalDate.now())) anchor.value = candidate
    }

    fun retry() {
        viewModelScope.launch { metrics.refresh(anchor.value) }
    }

    private fun shortLabel(day: LocalDate, period: StatsPeriod, locale: Locale): String = when (period) {
        StatsPeriod.Week -> day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, locale).take(3)
        StatsPeriod.Month -> day.dayOfMonth.toString()
        StatsPeriod.Year -> day.month.getDisplayName(java.time.format.TextStyle.SHORT, locale).take(3)
        StatsPeriod.Day -> Format.timeOfDay(day.atStartOfDay().hour)
    }

    private fun previousRange(date: LocalDate, period: StatsPeriod): Pair<LocalDate, LocalDate> = when (period) {
        StatsPeriod.Day -> date.minusDays(1) to date.minusDays(1)
        StatsPeriod.Week -> Analytics.previousWeekRange(date).let { it.start to it.endInclusive }
        StatsPeriod.Month -> Analytics.monthRange(date.minusMonths(1)).let { it.start to it.endInclusive }
        StatsPeriod.Year -> Analytics.yearRange(date.minusYears(1)).let { it.start to it.endInclusive }
    }

    private fun referenceLabel(period: StatsPeriod): String = when (period) {
        StatsPeriod.Day -> Analytics.referenceLabelForDay()
        StatsPeriod.Week -> Analytics.referenceLabelForWeek()
        StatsPeriod.Month -> Analytics.referenceLabelForMonth()
        StatsPeriod.Year -> Analytics.referenceLabelForYear()
    }
}
