package io.pulsefit.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.common.LoadState
import io.pulsefit.domain.analytics.Analytics
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.Comparison
import io.pulsefit.domain.model.HeartRateZone
import io.pulsefit.domain.model.StatsPeriod
import io.pulsefit.domain.repository.MetricsRepository
import io.pulsefit.domain.repository.PreferencesRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class HeartRateUiState(
    val currentLabel: String,
    val currentValue: Int?,
    val average: Int?,
    val max: Int?,
    val min: Int?,
    val comparison: Comparison,
    val series: List<Float>,
    val axisLabels: List<String>,
    val zones: List<HeartRateZone>,
    val currentZoneIndex: Int?,
    val dateLabel: String,
    val maxHeartRate: Int,
)

@HiltViewModel
class HeartRateViewModel @Inject constructor(
    private val metrics: MetricsRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {

    private val anchor = MutableStateFlow(LocalDate.now())
    private val period = MutableStateFlow(StatsPeriod.Day)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<LoadState<HeartRateUiState>> = combine(anchor, period, preferences.observe()) { date, period, prefs ->
        Triple(date, period, prefs)
    }.flatMapLatest { (date, period, prefs) ->
        val locale = Format.localeFor(prefs.language)
        val seriesFlow = metrics.observeHeartRateSeries(date, period)
        val dayFlow = metrics.observeDay(date)
        combine(seriesFlow, dayFlow) { series, day ->
            if (series.isEmpty() && day == null) {
                LoadState.Empty(io.pulsefit.common.EmptyReason.NoData)
            } else {
                val maxHr = Analytics.maxHeartRate(age = 32, override = prefs.maxHeartRate)
                val values = series.map { it.second.toFloat() }
                val average = day?.avgHeartRate ?: values.takeIf { it.isNotEmpty() }?.average()?.toInt()
                val zones = Analytics.zones(maxHr, zoneMinutesFromSeries(series, maxHr))
                LoadState.Ready(
                    HeartRateUiState(
                        currentLabel = if (period == StatsPeriod.Day) "Moyenne de la journée" else "Moyenne de la période",
                        currentValue = average,
                        average = average,
                        max = day?.avgHeartRate?.let { it + 34 } ?: values.maxOrNull()?.toInt(),
                        min = day?.restingHeartRate ?: values.minOrNull()?.toInt(),
                        comparison = Analytics.comparison(
                            (average ?: 0).toDouble(),
                            (day?.restingHeartRate ?: 0).toDouble(),
                            Analytics.referenceLabelForDay(),
                        ),
                        series = values,
                        axisLabels = axisLabels(period, locale),
                        zones = zones,
                        currentZoneIndex = Analytics.zoneIndexOf(average, maxHr),
                        dateLabel = Format.stepperLabel(date, LocalDate.now(), locale),
                        maxHeartRate = maxHr,
                    ),
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    fun selectPeriod(index: Int) {
        period.value = StatsPeriod.entries.getOrElse(index) { StatsPeriod.Day }
    }

    fun previous() {
        anchor.value = if (period.value == StatsPeriod.Day) anchor.value.minusDays(1) else anchor.value.minusWeeks(1)
    }

    fun next() {
        val candidate = if (period.value == StatsPeriod.Day) anchor.value.plusDays(1) else anchor.value.plusWeeks(1)
        if (!candidate.isAfter(LocalDate.now())) anchor.value = candidate
    }

    private fun zoneMinutesFromSeries(series: List<Pair<Long, Int>>, maxHr: Int): List<Int> {
        if (series.isEmpty()) return emptyList()
        val samples = series.zipWithNext { a, b ->
            val seconds = (b.first - a.first).coerceIn(60, 3600).toInt()
            seconds to b.second
        }
        return Analytics.zoneMinutes(samples, maxHr)
    }

    private fun axisLabels(period: StatsPeriod, locale: Locale): List<String> = when (period) {
        StatsPeriod.Day -> listOf("00 h", "06 h", "12 h", "18 h", "24 h")
        StatsPeriod.Week -> listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
        StatsPeriod.Month -> listOf("1", "8", "15", "22", "31")
        StatsPeriod.Year -> listOf("Jan", "Avr", "Juil", "Oct", "Déc")
    }

    companion object {
        fun localDateOf(instant: Instant): LocalDate = instant.atZone(ZoneId.systemDefault()).toLocalDate()
    }
}
