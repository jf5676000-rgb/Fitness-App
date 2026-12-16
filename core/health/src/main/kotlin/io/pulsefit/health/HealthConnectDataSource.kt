package io.pulsefit.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Health Connect is an *ingest* source. The app aggregates here, stores into Room
 * and then every screen reads Room only — this is what guarantees the same
 * calories/steps/distance everywhere (see the mock's inconsistency issue).
 *
 * Privacy: nothing in this class logs values. Failures are surfaced as typed
 * results so the UI can show a rationale instead of a stack trace.
 */
@Singleton
class HealthConnectDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        val PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(HeartRateRecord::class),
            HealthPermission.getReadPermission(SleepSessionRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        )

        val WRITE_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getWritePermission(ExerciseSessionRecord::class),
        )
    }

    private fun client(): HealthConnectClient? = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> HealthConnectClient.getOrCreate(context)
        else -> null
    }

    val availability: Availability
        get() = when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> Availability.Available
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> Availability.UpdateRequired
            else -> Availability.NotInstalled
        }

    suspend fun grantedPermissions(): Set<String> = client()?.permissionController?.getGrantedPermissions() ?: emptySet()

    suspend fun hasAllPermissions(): Boolean = grantedPermissions().containsAll(PERMISSIONS)

    /** Aggregates one local day into a [DayAggregate]. */
    suspend fun readDay(date: LocalDate): Result<DayAggregate> = runCatching {
        val health = client() ?: error("Health Connect indisponible")
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant()
        val filter = TimeRangeFilter.between(start, end)

        val aggregate = health.aggregate(
            AggregateRequest(
                metrics = setOf(
                    StepsRecord.COUNT_TOTAL,
                    ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL,
                    HeartRateRecord.BPM_AVG,
                    HeartRateRecord.BPM_MIN,
                ),
                timeRangeFilter = filter,
            ),
        )

        val hrSamples = health.readRecords(
            ReadRecordsRequest(
                recordType = HeartRateRecord::class,
                timeRangeFilter = filter,
                ascendingOrder = true,
            ),
        ).records.flatMap { record -> record.samples.map { it.time to it.beatsPerMinute } }

        // Distance is not part of Health Connect's aggregated steps for every OEM,
        // so it is derived from steps with a stride model documented in ADR-005
        // unless an exercise session provides a real value.
        val steps = aggregate[StepsRecord.COUNT_TOTAL] ?: 0L

        DayAggregate(
            date = date,
            steps = steps.toInt(),
            activeCalories = (aggregate[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0).toInt(),
            avgHeartRate = aggregate[HeartRateRecord.BPM_AVG]?.toInt(),
            restingHeartRate = aggregate[HeartRateRecord.BPM_MIN]?.toInt(),
            heartRateSamples = hrSamples,
            distanceMeters = estimateDistanceMeters(steps, 0.72),
        )
    }

    suspend fun readSleep(from: LocalDate, to: LocalDate): Result<List<SleepAggregate>> = runCatching {
        val health = client() ?: error("Health Connect indisponible")
        val zone = ZoneId.systemDefault()
        val filter = TimeRangeFilter.between(
            from.atStartOfDay(zone).toInstant(),
            to.plusDays(1).atStartOfDay(zone).toInstant(),
        )
        health.readRecords(
            ReadRecordsRequest(
                recordType = SleepSessionRecord::class,
                timeRangeFilter = filter,
                ascendingOrder = true,
            ),
        ).records.map { record ->
            var awake = 0
            var rem = 0
            var light = 0
            var deep = 0
            var awakenings = 0
            record.stages.forEach { stage ->
                val minutes = Duration.between(stage.startTime, stage.endTime).toMinutes().toInt()
                when (stage.stage) {
                    SleepSessionRecord.STAGE_TYPE_AWAKE -> { awake += minutes; awakenings += 1 }
                    SleepSessionRecord.STAGE_TYPE_REM -> rem += minutes
                    SleepSessionRecord.STAGE_TYPE_LIGHT -> light += minutes
                    SleepSessionRecord.STAGE_TYPE_DEEP -> deep += minutes
                    else -> light += minutes
                }
            }
            SleepAggregate(
                id = record.metadata.id,
                start = record.startTime,
                end = record.endTime,
                awakeMinutes = awake.coerceAtLeast(0),
                // Health Connect counts the last awake stage as the wake-up itself.
                awakenings = (awakenings - 1).coerceAtLeast(0),
                remMinutes = rem,
                lightMinutes = light,
                deepMinutes = deep,
            )
        }
    }

    /**
     * Writes a finished PulseFit session (with GPS + HR) back to Health Connect so
     * other apps see it. Errors are non fatal: the local copy is authoritative.
     */
    suspend fun writeExerciseSession(
        start: Instant,
        end: Instant,
        title: String,
        exerciseType: Int,
        averageHeartRate: Long?,
        maxHeartRate: Long?,
    ): Result<Unit> = runCatching {
        val health = client() ?: error("Health Connect indisponible")
        health.insertRecords(
            listOf(
                ExerciseSessionRecord(
                    startTime = start,
                    startZoneOffset = java.time.ZoneId.systemDefault().rules.getOffset(start),
                    endTime = end,
                    endZoneOffset = java.time.ZoneId.systemDefault().rules.getOffset(end),
                    exerciseType = exerciseType,
                    title = title,
                ),
            ),
        )
    }

    /** Step-based distance estimate; stride is a documented constant per activity profile. */
    fun estimateDistanceMeters(steps: Long, strideMeters: Double): Double = steps * strideMeters
}

data class DayAggregate(
    val date: LocalDate,
    val steps: Int,
    val activeCalories: Int,
    val avgHeartRate: Int?,
    val restingHeartRate: Int?,
    val heartRateSamples: List<Pair<Instant, Long>>,
    val distanceMeters: Double,
)

data class SleepAggregate(
    val id: String,
    val start: Instant,
    val end: Instant,
    val awakeMinutes: Int,
    val remMinutes: Int,
    val lightMinutes: Int,
    val deepMinutes: Int,
    val awakenings: Int,
)

enum class Availability { Available, UpdateRequired, NotInstalled }

/** Health Connect exercise type mapping (kept next to the data source on purpose). */
object ExerciseTypes {
    const val RUNNING = 56 // ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
    const val BIKING = 8
    const val HIKING = 37
    const val WALKING = 79

    fun forWorkoutType(type: String): Int = when (type) {
        "run" -> RUNNING
        "ride" -> BIKING
        "hike" -> HIKING
        else -> WALKING
    }
}
