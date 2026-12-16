package io.pulsefit.data.repository

import io.pulsefit.database.dao.DailyMetricsDao
import io.pulsefit.database.dao.SleepDao
import io.pulsefit.data.mapper.toEntity
import io.pulsefit.domain.model.DailyMetrics
import io.pulsefit.domain.model.RoutePoint
import io.pulsefit.domain.model.SleepSession
import io.pulsefit.domain.model.Workout
import io.pulsefit.domain.repository.HealthAvailability
import io.pulsefit.domain.repository.HealthRepository
import io.pulsefit.health.Availability
import io.pulsefit.health.ExerciseTypes
import io.pulsefit.health.HealthConnectDataSource
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bridges Health Connect into Room. Everything is defensive: a missing provider,
 * revoked permission or empty day must leave the app usable and the UI in a
 * dedicated state — never a crash and never a silent zero that looks like real data.
 */
@Singleton
class HealthRepositoryImpl @Inject constructor(
    private val source: HealthConnectDataSource,
    private val dailyMetricsDao: DailyMetricsDao,
    private val sleepDao: SleepDao,
) : HealthRepository {

    override fun availability(): HealthAvailability = when (source.availability) {
        Availability.Available -> HealthAvailability.Available
        Availability.UpdateRequired -> HealthAvailability.UpdateRequired
        Availability.NotInstalled -> HealthAvailability.NotInstalled
    }

    override suspend fun requestPermissions(): Set<String> = source.grantedPermissions()

    override suspend fun syncDay(date: LocalDate): Result<Unit> = runCatching {
        if (!source.hasAllPermissions()) error("Permissions Health Connect manquantes")
        val aggregate = source.readDay(date).getOrThrow()
        val existing = dailyMetricsDao.get(date)
        // Deduplicate: Health Connect aggregates are absolute per day, so we replace
        // the day's row rather than adding to it (the mock's cross-screen drift bug).
        dailyMetricsDao.upsert(
            DailyMetrics(
                date = date,
                steps = aggregate.steps,
                distanceMeters = aggregate.distanceMeters,
                activeCalories = aggregate.activeCalories,
                activeMinutes = existing?.activeMinutes ?: estimateActiveMinutes(aggregate.avgHeartRate, aggregate.steps),
                restingHeartRate = aggregate.restingHeartRate,
                avgHeartRate = aggregate.avgHeartRate,
                updatedAt = Instant.now(),
            ).toEntity(pendingSync = true),
        )
    }

    override suspend fun syncSleep(from: LocalDate, to: LocalDate): Result<Unit> = runCatching {
        if (!source.hasAllPermissions()) error("Permissions Health Connect manquantes")
        source.readSleep(from, to).getOrThrow().forEach { aggregate ->
            sleepDao.upsert(
                SleepSession(
                    id = aggregate.id,
                    startTime = aggregate.start,
                    endTime = aggregate.end,
                    awakeMinutes = aggregate.awakeMinutes,
                    remMinutes = aggregate.remMinutes,
                    lightMinutes = aggregate.lightMinutes,
                    deepMinutes = aggregate.deepMinutes,
                    awakenings = aggregate.awakenings,
                ).toEntity(pendingSync = true),
            )
        }
    }

    override suspend fun writeWorkout(workout: Workout, points: List<RoutePoint>): Result<Unit> = runCatching {
        val end = workout.endTime ?: return@runCatching
        source.writeExerciseSession(
            start = workout.startTime,
            end = end,
            title = workout.name ?: "PulseFit",
            exerciseType = ExerciseTypes.forWorkoutType(workout.type.storageKey),
            averageHeartRate = workout.avgHeartRate?.toLong(),
            maxHeartRate = workout.maxHeartRate?.toLong(),
        ).getOrThrow()
    }

    override suspend fun heartRateMinutesFor(date: LocalDate): Result<List<io.pulsefit.domain.model.HeartRateZone>> = runCatching {
        val aggregate = source.readDay(date).getOrThrow()
        val pairs = aggregate.heartRateSamples.mapIndexed { _, sample ->
            // Samples are typically 1 minute apart in Health Connect.
            60 to sample.second.toInt()
        }
        val maxHr = io.pulsefit.domain.analytics.Analytics.maxHeartRate(null, null)
        val minutes = io.pulsefit.domain.analytics.Analytics.zoneMinutes(pairs, maxHr)
        io.pulsefit.domain.analytics.Analytics.zones(maxHr, minutes)
    }

    /** Active minutes fallback when Health Connect does not expose the metric. */
    internal fun estimateActiveMinutes(avgHeartRate: Int?, steps: Int): Int =
        if (steps > 0) (steps / 110).coerceIn(0, 240) else if ((avgHeartRate ?: 0) > 100) 10 else 0
}
