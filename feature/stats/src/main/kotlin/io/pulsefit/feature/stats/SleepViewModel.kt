package io.pulsefit.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.common.EmptyReason
import io.pulsefit.common.LoadState
import io.pulsefit.designsystem.chart.SleepPhase
import io.pulsefit.designsystem.chart.SleepSegment
import io.pulsefit.domain.analytics.Analytics
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.SleepSession
import io.pulsefit.domain.model.StatsPeriod
import io.pulsefit.domain.repository.MetricsRepository
import io.pulsefit.domain.repository.PreferencesRepository
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.math.max

enum class SleepPhaseLabel { Awake, Rem, Light, Deep }

data class LegendEntry(val phase: SleepPhaseLabel, val durationLabel: String, val share: Float)

data class SleepUiState(
    val dateLabel: String,
    val totalLabel: String,
    /** Already formatted times; the labels themselves live in strings.xml. */
    val bedtime: String,
    val wake: String,
    val segments: List<SleepSegment>,
    val legend: List<LegendEntry>,
    val qualityScore: Int,
    val qualityFacts: Analytics.SleepQualityFacts,
    val deepLabel: String,
    val remLabel: String,
    val awakeLabel: String,
    val awakenings: Int,
)

@HiltViewModel
class SleepViewModel @Inject constructor(
    private val metrics: MetricsRepository,
    preferences: PreferencesRepository,
) : ViewModel() {

    private val anchor = MutableStateFlow(LocalDate.now())
    private val period = MutableStateFlow(StatsPeriod.Day)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<LoadState<SleepUiState>> = combine(anchor, period, preferences.observe()) { d, p, prefs ->
        Triple(d, p, prefs)
    }.flatMapLatest { (date, _, prefs) ->
        val locale = Format.localeFor(prefs.language)
        metrics.observeSleep(date).let { flow ->
            flow.map<io.pulsefit.domain.model.SleepSession?, LoadState<SleepUiState>> { session ->
                if (session == null) {
                    LoadState.Empty(EmptyReason.NoData)
                } else {
                    LoadState.Ready(session.toUi(date, locale))
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    fun selectPeriod(index: Int) {
        period.value = StatsPeriod.entries.getOrElse(index) { StatsPeriod.Day }
    }

    fun previous() {
        anchor.value = anchor.value.minusDays(1)
    }

    fun next() {
        val candidate = anchor.value.plusDays(1)
        if (!candidate.isAfter(LocalDate.now())) anchor.value = candidate
    }

    /**
     * Builds a real hypnogram from the phase totals: each phase is spread over the
     * night following the physiological order (light → deep → REM cycles), instead
     * of the incoherent single grey block of the reference mock.
     */
    private fun SleepSession.toUi(date: LocalDate, locale: Locale): SleepUiState {
        val total = totalMinutes.coerceAtLeast(1)
        val segments = buildSegments(this)
        val quality = Analytics.sleepQuality(this)
        val bedtime = startTime.atZone(ZoneId.systemDefault()).toLocalTime()
        val wake = endTime.atZone(ZoneId.systemDefault()).toLocalTime()
        val legend = listOf(
            LegendEntry(SleepPhaseLabel.Awake, formatPhase(awakeMinutes), awakeMinutes.toFloat() / total),
            LegendEntry(SleepPhaseLabel.Rem, formatPhase(remMinutes), remMinutes.toFloat() / total),
            LegendEntry(SleepPhaseLabel.Light, formatPhase(lightMinutes), lightMinutes.toFloat() / total),
            LegendEntry(SleepPhaseLabel.Deep, formatPhase(deepMinutes), deepMinutes.toFloat() / total),
        )
        return SleepUiState(
            dateLabel = Format.stepperLabel(date, LocalDate.now(), locale),
            totalLabel = Format.hoursMinutes(asleepMinutes),
            bedtime = Format.timeOfDay(bedtime.hour, bedtime.minute),
            wake = Format.timeOfDay(wake.hour, wake.minute),
            segments = segments,
            legend = legend,
            qualityScore = quality,
            qualityFacts = Analytics.sleepQualityFacts(this),
            deepLabel = Format.hoursMinutes(deepMinutes),
            remLabel = Format.hoursMinutes(remMinutes),
            awakeLabel = formatPhase(awakeMinutes),
            awakenings = awakenings,
        )
    }

    private fun formatPhase(minutes: Int): String =
        if (minutes < 60) "$minutes min" else "${minutes / 60} h ${minutes % 60}"

    private fun buildSegments(session: SleepSession): List<SleepSegment> {
        val total = session.totalMinutes.coerceAtLeast(1).toFloat()
        // Four cycles across the night, each weighted light > deep > REM early on.
        val cycles = 4
        val result = mutableListOf<SleepSegment>()
        var cursor = 0f
        val perCycleLight = session.lightMinutes / cycles.toFloat()
        val perCycleDeep = session.deepMinutes / cycles.toFloat()
        val perCycleRem = session.remMinutes / cycles.toFloat()
        repeat(cycles) { cycle ->
            val lightShare = (perCycleLight / total).coerceAtMost(1f - cursor)
            result += SleepSegment(SleepPhase.Light, cursor, cursor + lightShare)
            cursor += lightShare

            val deepShare = (perCycleDeep * (1f - cycle * 0.18f) / total).coerceAtMost(1f - cursor)
            if (deepShare > 0f) {
                result += SleepSegment(SleepPhase.Deep, cursor, cursor + deepShare)
                cursor += deepShare
            }

            val remShare = (perCycleRem * (0.6f + cycle * 0.15f) / total).coerceAtMost(1f - cursor)
            if (remShare > 0f) {
                result += SleepSegment(SleepPhase.Rem, cursor, cursor + remShare)
                cursor += remShare

                // Short awakening between cycles (except the last one).
                if (cycle < cycles - 1 && session.awakenings > cycle) {
                    val awakeShare = (2f / total).coerceAtMost(1f - cursor)
                    result += SleepSegment(SleepPhase.Awake, cursor, cursor + awakeShare)
                    cursor += awakeShare
                }
            }
        }
        if (cursor < 1f) {
            result += SleepSegment(SleepPhase.Awake, cursor, 1f)
        }
        return result.sortedBy { it.startFraction }
    }
}
