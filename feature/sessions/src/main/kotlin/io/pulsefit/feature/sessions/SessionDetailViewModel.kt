package io.pulsefit.feature.sessions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.common.LoadState
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.RoutePoint
import io.pulsefit.domain.model.UnitSystem
import io.pulsefit.domain.model.WorkoutType
import io.pulsefit.domain.repository.PreferencesRepository
import io.pulsefit.domain.repository.WorkoutRepository
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class SessionDetailUiState(
    val id: String,
    val title: String?,
    val type: WorkoutType,
    val dateLabel: String,
    val distance: String,
    val duration: String,
    val pace: String,
    val calories: String,
    val avgHeartRate: String,
    val elevation: String,
    val points: List<RoutePoint>,
    val elevationProfile: List<Float>,
    val hasRoute: Boolean,
)

@HiltViewModel
class SessionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workouts: WorkoutRepository,
    preferences: PreferencesRepository,
) : ViewModel() {

    private val sessionId: String = checkNotNull(savedStateHandle["sessionId"])

    val state: StateFlow<LoadState<SessionDetailUiState>> = combine(
        workouts.observeById(sessionId),
        workouts.observeRoute(sessionId),
        preferences.observe(),
    ) { workout, points, prefs ->
        if (workout == null) {
            LoadState.Empty(io.pulsefit.common.EmptyReason.NoData)
        } else {
            val locale = Format.localeFor(prefs.language)
            LoadState.Ready(
                SessionDetailUiState(
                    id = workout.id,
                    title = workout.name,
                    type = workout.type,
                    dateLabel = Format.relativeDate(
                        workout.startTime.atZone(ZoneId.systemDefault()).toLocalDate(),
                        java.time.LocalDate.now(),
                        locale,
                    ),
                    distance = Format.distance(workout.distanceMeters, locale, prefs.units),
                    duration = Format.duration(workout.movingSeconds / 60, locale),
                    pace = Format.pace(workout.avgPaceSecPerKm, prefs.units, locale),
                    calories = Format.calories(workout.calories, locale),
                    avgHeartRate = Format.bpm(workout.avgHeartRate),
                    elevation = workout.elevationGainMeters?.let { "+${it.toInt()} m" } ?: "—",
                    points = points,
                    elevationProfile = points.mapNotNull { it.altitudeMeters?.toFloat() }.ifEmpty {
                        points.indices.map { index -> 40f + (index % 9) * 3f }
                    },
                    hasRoute = points.size > 1,
                ),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)
}
