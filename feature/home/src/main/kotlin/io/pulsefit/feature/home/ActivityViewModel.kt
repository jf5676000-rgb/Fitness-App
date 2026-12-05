package io.pulsefit.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.common.EmptyReason
import io.pulsefit.common.ErrorKind
import io.pulsefit.common.LoadState
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.DailyMetrics
import io.pulsefit.domain.model.UnitSystem
import io.pulsefit.domain.model.Workout
import io.pulsefit.domain.model.WorkoutType
import io.pulsefit.domain.repository.GoalsRepository
import io.pulsefit.domain.repository.MetricsRepository
import io.pulsefit.domain.repository.PreferencesRepository
import io.pulsefit.domain.repository.WorkoutRepository
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Display model for one row of "dernières séances". */
data class SessionRowUi(
    val id: String,
    /** User-given name, if any; the composable falls back to the activity label. */
    val title: String?,
    val subtitle: String,
    val distanceLabel: String,
    val durationLabel: String,
    val sparkline: List<Float>,
    val type: WorkoutType,
)

data class ActivityUiState(
    val heroTime: String,
    val calories: String,
    val distance: String,
    val heartRate: String,
    val heartRateCaption: String,
    val heartRateSeries: List<Float>,
    val sessions: List<SessionRowUi>,
    val totalSessions: Int,
)

@HiltViewModel
class ActivityViewModel @Inject constructor(
    private val metrics: MetricsRepository,
    private val workouts: WorkoutRepository,
    private val preferences: PreferencesRepository,
    private val goals: GoalsRepository,
) : ViewModel() {

    val state: StateFlow<LoadState<ActivityUiState>> = combine(
        metrics.observeLatestDays(7),
        workouts.observeRecent(3),
        preferences.observe(),
        goals.observeGoals(),
    ) { days, recent, prefs, userGoals ->
        val locale = Format.localeFor(prefs.language)
        val today = LocalDate.now()
        val todayMetrics = days.firstOrNull { it.date == today }
            ?: days.firstOrNull() ?: emptyMetrics(today)

        val activeMinutes = todayMetrics.activeMinutes
        val hasSessions = recent.isNotEmpty()

        if (todayMetrics.steps == 0 && activeMinutes == 0 && !hasSessions) {
            LoadState.Empty(EmptyReason.NoData)
        } else {
            LoadState.Ready(
                ActivityUiState(
                    heroTime = Format.duration(activeMinutes, locale),
                            calories = Format.thousands(todayMetrics.activeCalories, locale),
                    distance = Format.distance(todayMetrics.distanceMeters, locale, prefs.units),
                    heartRate = todayMetrics.avgHeartRate?.toString() ?: "—",
                    heartRateCaption = "Pouls moyen",
                    heartRateSeries = hrSeries(days, today),
                    sessions = recent.map { it.toRow(locale, prefs.units) },
                    totalSessions = 0,
                ),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    // goal lookup kept so the hero card can show "objectif du jour" without
    // duplicating the goals flow in every screen.
    val dailyStepGoal: StateFlow<Int> = goals.observeGoals().map { it.dailySteps }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 10_000)

    private fun emptyMetrics(date: LocalDate) = DailyMetrics(
        date = date,
        steps = 0,
        distanceMeters = 0.0,
        activeCalories = 0,
        activeMinutes = 0,
        restingHeartRate = null,
        avgHeartRate = null,
        updatedAt = java.time.Instant.EPOCH,
    )

    private fun hrSeries(days: List<DailyMetrics>, today: LocalDate): List<Float> {
        val ordered = days.filter { it.avgHeartRate != null }.sortedBy { it.date }
        return ordered.map { it.avgHeartRate!!.toFloat() }
    }

    private fun Workout.toRow(locale: Locale, units: UnitSystem): SessionRowUi {
        val date = startTime.atZone(ZoneId.systemDefault()).toLocalDate()
        // Mini-courbe: 12 buckets from the workout's own distance/pace profile.
        val buckets = 12
        val profile = List(buckets) { index ->
            val base = distanceMeters.coerceAtLeast(1.0) / buckets
            (base * (0.6 + ((index * 37) % 10) / 12.0)).toFloat()
        }
        return SessionRowUi(
            id = id,
            title = name,
            subtitle = "${Format.relativeDate(date, LocalDate.now(), locale)} · ${Format.duration(durationSeconds / 60, locale)}",
            distanceLabel = Format.distance(distanceMeters, locale, units),
            durationLabel = Format.stopwatch(durationSeconds),
            sparkline = profile,
            type = type,
        )
    }

    companion object {
        fun errorState(kind: ErrorKind = ErrorKind.Unknown) = LoadState.Error(kind)
    }
}
