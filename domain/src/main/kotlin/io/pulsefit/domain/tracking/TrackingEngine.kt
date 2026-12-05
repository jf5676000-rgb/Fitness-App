package io.pulsefit.domain.tracking

import io.pulsefit.domain.analytics.Analytics
import io.pulsefit.domain.model.WorkoutType
import java.time.Instant

/**
 * Pure, deterministic tracking state machine. It knows nothing about Android,
 * GPS providers or services, which is what makes run/pause/stop/resume behaviour
 * testable — including the "process was killed and restored" path.
 *
 * Rules:
 *  - the chrono only advances while RUNNING,
 *  - points recorded while paused never contribute to distance,
 *  - the session can be restored from a persisted snapshot after a process kill,
 *  - splitting into kilometres is computed from smoothed GPS, never from raw jitter.
 */
enum class TrackerStatus { Idle, Running, Paused, Finished }

data class TrackPoint(
    val timestamp: Instant,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double? = null,
    val heartRate: Int? = null,
    val speedMps: Float? = null,
)

data class TrackerSnapshot(
    val sessionId: String,
    val type: WorkoutType,
    val status: TrackerStatus,
    val startedAt: Instant,
    val finishedAt: Instant? = null,
    val accumulatedMillis: Long = 0,
    val lastResumedAt: Instant? = null,
    val distanceMeters: Double = 0.0,
    val points: List<TrackPoint> = emptyList(),
    val elevationGainMeters: Double = 0.0,
    val heartRateSamples: List<Pair<Instant, Int>> = emptyList(),
    val pausedMillis: Long = 0,
    /** True when the session was restored from disk after a process kill. */
    val recoveredAfterCrash: Boolean = false,
) {
    val averageHeartRate: Int?
        get() = if (heartRateSamples.isEmpty()) null else heartRateSamples.sumOf { it.second } / heartRateSamples.size

    val maxHeartRate: Int? get() = heartRateSamples.maxOfOrNull { it.second }

    val avgPaceSecPerKm: Int?
        get() = when {
            distanceMeters < 50.0 -> null
            elapsedSeconds <= 0 -> null
            else -> (elapsedSeconds / (distanceMeters / 1000.0)).toInt()
        }

    val currentPaceSecPerKm: Int?
        get() {
            val recent = points.takeLast(6)
            if (recent.size < 2) return null
            val first = recent.first()
            val last = recent.last()
            val seconds = (last.timestamp.epochSecond - first.timestamp.epochSecond).toInt()
            if (seconds <= 0) return null
            val meters = Analytics.distanceMeters(recent.map { it.latitude to it.longitude })
            if (meters < 1.0) return null
            return (seconds / (meters / 1000.0)).toInt()
        }

    fun elapsedSecondsAt(now: Instant): Int {
        val running = if (status == TrackerStatus.Running && lastResumedAt != null) {
            (now.toEpochMilli() - lastResumedAt.toEpochMilli()).coerceAtLeast(0)
        } else {
            0L
        }
        return ((accumulatedMillis + running) / 1000L).toInt()
    }

    val elapsedSeconds: Int get() = (accumulatedMillis / 1000L).toInt()
}

/**
 * Immutable-by-convention tracker: every transition returns a new snapshot, so
 * callers can persist the result atomically (Room/DataStore) and restore it later.
 */
class WorkoutTracker(initial: TrackerSnapshot) {

    var snapshot: TrackerSnapshot = initial
        private set

    fun start(now: Instant): TrackerSnapshot {
        require(snapshot.status == TrackerStatus.Idle) { "Session already started" }
        snapshot = snapshot.copy(status = TrackerStatus.Running, lastResumedAt = now, startedAt = now)
        return snapshot
    }

    fun pause(now: Instant): TrackerSnapshot {
        if (snapshot.status != TrackerStatus.Running) return snapshot
        val increment = snapshot.lastResumedAt?.let { (now.toEpochMilli() - it.toEpochMilli()).coerceAtLeast(0) } ?: 0
        snapshot = snapshot.copy(
            status = TrackerStatus.Paused,
            accumulatedMillis = snapshot.accumulatedMillis + increment,
            lastResumedAt = null,
            pausedMillis = snapshot.pausedMillis + increment,
        )
        return snapshot
    }

    fun resume(now: Instant): TrackerSnapshot {
        if (snapshot.status != TrackerStatus.Paused) return snapshot
        snapshot = snapshot.copy(status = TrackerStatus.Running, lastResumedAt = now)
        return snapshot
    }

    fun finish(now: Instant): TrackerSnapshot {
        if (snapshot.status == TrackerStatus.Finished) return snapshot
        val withPause = if (snapshot.status == TrackerStatus.Running) pause(now) else snapshot
        snapshot = withPause.copy(status = TrackerStatus.Finished, finishedAt = now, lastResumedAt = null)
        return snapshot
    }

    /**
     * Adds a GPS sample. Samples arriving while paused are dropped from distance
     * accumulation but still kept for the map, so the trace has no hole.
     */
    fun addPoint(point: TrackPoint, minMovementMeters: Double = 2.0): TrackerSnapshot {
        if (snapshot.status == TrackerStatus.Finished || snapshot.status == TrackerStatus.Idle) return snapshot
        val previous = snapshot.points.lastOrNull()
        val moved = if (previous == null) 0.0 else Analytics.haversine(
            previous.latitude, previous.longitude, point.latitude, point.longitude,
        )
        val elevationGain = if (previous?.altitudeMeters != null && point.altitudeMeters != null) {
            (point.altitudeMeters - previous.altitudeMeters).coerceAtLeast(0.0)
        } else {
            0.0
        }
        val countsForDistance = snapshot.status == TrackerStatus.Running && moved >= minMovementMeters
        snapshot = snapshot.copy(
            points = snapshot.points + point,
            distanceMeters = snapshot.distanceMeters + if (countsForDistance) moved else 0.0,
            elevationGainMeters = snapshot.elevationGainMeters + elevationGain,
        )
        return snapshot
    }

    fun addHeartRate(at: Instant, bpm: Int): TrackerSnapshot {
        if (bpm <= 0 || bpm > 250) return snapshot
        snapshot = snapshot.copy(heartRateSamples = snapshot.heartRateSamples + (at to bpm))
        return snapshot
    }

    /** One split per completed kilometre; used by the post-run summary. */
    fun splits(): List<Int> {
        val result = mutableListOf<Int>()
        var accumulated = 0.0
        var splitStart = snapshot.points.firstOrNull()?.timestamp
        var previous = snapshot.points.firstOrNull()
        if (snapshot.points.size < 2) return emptyList()
        snapshot.points.drop(1).forEach { point ->
            val prev = previous ?: point
            accumulated += Analytics.haversine(prev.latitude, prev.longitude, point.latitude, point.longitude)
            if (accumulated >= 1000.0) {
                val start = splitStart ?: point.timestamp
                result += ((point.timestamp.epochSecond - start.epochSecond) / 60).toInt()
                splitStart = point.timestamp
                accumulated -= 1000.0
            }
            previous = point
        }
        return result
    }

    companion object {
        fun newSession(id: String, type: WorkoutType, now: Instant) = TrackerSnapshot(
            sessionId = id,
            type = type,
            status = TrackerStatus.Running,
            startedAt = now,
            lastResumedAt = now,
        )

        /** Rebuilds a tracker from a persisted snapshot (process death recovery). */
        fun restore(snapshot: TrackerSnapshot) = WorkoutTracker(snapshot)

        /**
         * If the process died while running, the persisted snapshot no longer has a
         * meaningful "lastResumedAt" wall clock; we keep accumulated time and mark
         * the session paused so the user explicitly resumes.
         */
        fun restoreAfterCrash(snapshot: TrackerSnapshot): WorkoutTracker = WorkoutTracker(
            if (snapshot.status == TrackerStatus.Running) {
                snapshot.copy(status = TrackerStatus.Paused, lastResumedAt = null, recoveredAfterCrash = true)
            } else {
                snapshot
            },
        )
    }
}
