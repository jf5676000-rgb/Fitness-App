package io.pulsefit.feature.sessions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.common.LoadState
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.RoutePoint
import io.pulsefit.domain.model.Workout
import io.pulsefit.domain.model.WorkoutType
import io.pulsefit.domain.repository.PreferencesRepository
import io.pulsefit.domain.repository.WorkoutRepository
import io.pulsefit.domain.tracking.SessionIdProvider
import io.pulsefit.domain.tracking.TrackerSnapshot
import io.pulsefit.domain.tracking.TrackerSnapshotStore
import io.pulsefit.domain.tracking.TrackerStatus
import io.pulsefit.domain.tracking.WorkoutTracker
import java.time.Instant
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class GpsQuality { Searching, Weak, Good, Locked }

data class RunTrackingUiState(
    val status: TrackerStatus,
    val elapsed: String,
    val distance: String,
    val pace: String,
    val heartRate: String,
    val calories: String,
    val gps: GpsQuality,
    val paused: Boolean,
    val showStopConfirmation: Boolean,
    val recoveredAfterCrash: Boolean,
    val screenLocked: Boolean,
)

/**
 * Course en cours. The tracker itself is a pure state machine (domain module,
 * unit tested); this view model owns the ticking clock, persistence of the
 * snapshot after every GPS sample (crash recovery) and the workout write.
 *
 * The screen keeps the device awake via FLAG_KEEP_SCREEN_ON in the composable,
 * and the foreground service keeps the location fix alive.
 */
@HiltViewModel
class RunTrackingViewModel @Inject constructor(
    private val workouts: WorkoutRepository,
    private val preferences: PreferencesRepository,
    private val trackerStore: TrackerSnapshotStore,
    private val sessionIdProvider: SessionIdProvider,
    private val recorderHolder: RecorderHolder,
) : ViewModel(), Recorder {

    private val status = MutableStateFlow(TrackerStatus.Idle)
    private val tick = MutableStateFlow(Instant.now())
    private val gps = MutableStateFlow(GpsQuality.Searching)
    private val showStop = MutableStateFlow(false)
    private val locked = MutableStateFlow(false)

    private var tracker: WorkoutTracker? = null

    init {
        recorderHolder.attach(this)
        viewModelScope.launch {
            // Restore an interrupted session (process killed while running).
            trackerStore.load()?.let { snapshot ->
                tracker = WorkoutTracker.restoreAfterCrash(snapshot)
                status.value = TrackerStatus.Paused
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                if (status.value == TrackerStatus.Running) tick.value = Instant.now()
            }
        }
    }

    val state: StateFlow<LoadState<RunTrackingUiState>> = combine(
        status, tick, gps, showStop, locked, preferences.observe(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val st = values[0] as TrackerStatus
        val now = values[1] as Instant
        val gpsQuality = values[2] as GpsQuality
        val stopDialog = values[3] as Boolean
        val isLocked = values[4] as Boolean
        val prefs = values[5] as io.pulsefit.domain.model.UserPreferences
        val locale = Format.localeFor(prefs.language)
        val snapshot = tracker?.snapshot
        val elapsedSeconds = snapshot?.elapsedSecondsAt(now) ?: 0
        LoadState.Ready(
            RunTrackingUiState(
                status = st,
                elapsed = Format.stopwatch(elapsedSeconds),
                distance = Format.distance(snapshot?.distanceMeters ?: 0.0, locale, prefs.units),
                pace = Format.pace(snapshot?.currentPaceSecPerKm, prefs.units, locale),
                heartRate = Format.bpm(snapshot?.averageHeartRate),
                calories = Format.calories(
                    io.pulsefit.domain.analytics.Analytics.estimateCalories(
                        WorkoutType.Run,
                        elapsedSeconds / 60,
                    ),
                    locale,
                ),
                gps = gpsQuality,
                paused = st == TrackerStatus.Paused,
                showStopConfirmation = stopDialog,
                recoveredAfterCrash = snapshot?.recoveredAfterCrash ?: false,
                screenLocked = isLocked,
            ),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    fun start(type: WorkoutType = WorkoutType.Run) {
        if (tracker != null) return
        val snapshot = WorkoutTracker.newSession(sessionIdProvider.newId(), type, Instant.now())
        tracker = WorkoutTracker(snapshot)
        status.value = TrackerStatus.Running
        tick.value = Instant.now()
        persist()
    }

    override fun togglePause() {
        val current = tracker ?: return
        val now = Instant.now()
        val next = if (status.value == TrackerStatus.Running) current.pause(now) else current.resume(now)
        status.value = next.status
        tick.value = now
        persist()
    }

    override fun requestStop() {
        showStop.value = true
    }

    fun dismissStop() {
        showStop.value = false
    }

    fun toggleLock() {
        locked.value = !locked.value
    }

    /** Called by the foreground service for every accepted location sample. */
    override fun onLocation(latitude: Double, longitude: Double, altitude: Double?, accuracy: Float) {
        gps.value = when {
            accuracy <= 8f -> GpsQuality.Locked
            accuracy <= 20f -> GpsQuality.Good
            accuracy <= 50f -> GpsQuality.Weak
            else -> GpsQuality.Searching
        }
        if (tracker == null) start()
        tracker?.addPoint(
            io.pulsefit.domain.tracking.TrackPoint(
                timestamp = Instant.now(),
                latitude = latitude,
                longitude = longitude,
                altitudeMeters = altitude,
            ),
        )
        persist()
    }

    fun onHeartRate(bpm: Int) {
        tracker?.addHeartRate(Instant.now(), bpm)
    }

    fun confirmStop(onFinished: (String) -> Unit) {
        val current = tracker ?: return
        val finished = current.finish(Instant.now())
        status.value = TrackerStatus.Finished
        showStop.value = false
        viewModelScope.launch {
            val workout = finished.toWorkout()
            workouts.upsert(workout)
            workouts.savePoints(finished.toRoutePoints())
            trackerStore.clear()
            onFinished(workout.id)
        }
    }

    override fun elapsedLabel(): String {
        val snapshot = tracker?.snapshot ?: return "0:00:00"
        return Format.stopwatch(snapshot.elapsedSecondsAt(Instant.now()))
    }

    private fun persist() {
        val snapshot = tracker?.snapshot ?: return
        viewModelScope.launch { trackerStore.save(snapshot) }
    }

    override fun onCleared() {
        if (recorderHolder.current() === this) recorderHolder.attach(null)
        super.onCleared()
    }

    private fun TrackerSnapshot.toWorkout(): Workout = Workout(
        id = sessionId,
        type = type,
        startTime = startedAt,
        endTime = finishedAt ?: Instant.now(),
        durationSeconds = (accumulatedMillis / 1000).toInt(),
        movingSeconds = ((accumulatedMillis - pausedMillis).coerceAtLeast(0) / 1000).toInt(),
        distanceMeters = distanceMeters,
        calories = io.pulsefit.domain.analytics.Analytics.estimateCalories(type, (accumulatedMillis / 60000).toInt()),
        avgHeartRate = averageHeartRate,
        maxHeartRate = maxHeartRate,
        avgPaceSecPerKm = avgPaceSecPerKm,
        elevationGainMeters = elevationGainMeters,
        routeId = sessionId,
        createdAt = startedAt,
        updatedAt = Instant.now(),
    )

    private fun TrackerSnapshot.toRoutePoints(): List<RoutePoint> = points.mapIndexed { index, point ->
        RoutePoint(
            workoutId = sessionId,
            sequence = index,
            timestamp = point.timestamp,
            latitude = point.latitude,
            longitude = point.longitude,
            altitudeMeters = point.altitudeMeters,
            speedMps = point.speedMps,
            heartRate = point.heartRate,
        )
    }
}

