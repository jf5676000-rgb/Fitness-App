package io.pulsefit.data.mapper

import io.pulsefit.database.entity.DailyMetricsEntity
import io.pulsefit.database.entity.GoalsEntity
import io.pulsefit.database.entity.SleepSessionEntity
import io.pulsefit.database.entity.UserSettingsEntity
import io.pulsefit.database.entity.WorkoutEntity
import io.pulsefit.database.entity.WorkoutPointEntity
import io.pulsefit.domain.model.AchievementKey
import io.pulsefit.domain.model.AchievementProgress
import io.pulsefit.domain.model.DailyMetrics
import io.pulsefit.domain.model.RoutePoint
import io.pulsefit.domain.model.SleepSession
import io.pulsefit.domain.model.UserGoals
import io.pulsefit.domain.model.UserProfile
import io.pulsefit.domain.model.Workout
import io.pulsefit.domain.model.WorkoutType
import java.time.Instant

/** Entity ⇄ domain mapping, kept in one file so a column rename breaks exactly one place. */
fun WorkoutEntity.toDomain(): Workout = Workout(
    id = id,
    type = WorkoutType.fromStorage(type),
    name = name,
    startTime = startTime,
    endTime = endTime,
    durationSeconds = durationSeconds,
    movingSeconds = movingSeconds,
    distanceMeters = distanceMeters,
    calories = calories,
    avgHeartRate = avgHeartRate,
    maxHeartRate = maxHeartRate,
    avgPaceSecPerKm = avgPaceSecPerKm,
    elevationGainMeters = elevationGainMeters,
    routeId = if (distanceMeters > 0) id else null,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deleted = deleted,
    pendingSync = pendingSync,
)

fun Workout.toEntity(
    updatedAt: Instant = this.updatedAt,
    pendingSync: Boolean = true,
): WorkoutEntity = WorkoutEntity(
    id = id,
    type = type.storageKey,
    name = name,
    startTime = startTime,
    endTime = endTime,
    durationSeconds = durationSeconds,
    movingSeconds = movingSeconds,
    distanceMeters = distanceMeters,
    calories = calories,
    avgHeartRate = avgHeartRate,
    maxHeartRate = maxHeartRate,
    avgPaceSecPerKm = avgPaceSecPerKm,
    elevationGainMeters = elevationGainMeters,
    createdAt = createdAt,
    deleted = deleted,
    pendingSync = pendingSync,
    updatedAt = updatedAt,
)

fun WorkoutPointEntity.toDomain(): RoutePoint = RoutePoint(
    workoutId = workoutId,
    sequence = sequence,
    timestamp = timestamp,
    latitude = latitude,
    longitude = longitude,
    altitudeMeters = altitudeMeters,
    speedMps = speedMps,
    heartRate = heartRate,
)

fun RoutePoint.toEntity(): WorkoutPointEntity = WorkoutPointEntity(
    workoutId = workoutId,
    sequence = sequence,
    timestamp = timestamp,
    latitude = latitude,
    longitude = longitude,
    altitudeMeters = altitudeMeters,
    speedMps = speedMps,
    heartRate = heartRate,
)

fun DailyMetricsEntity.toDomain(): DailyMetrics = DailyMetrics(
    date = date,
    steps = steps,
    distanceMeters = distanceMeters,
    activeCalories = activeCalories,
    activeMinutes = activeMinutes,
    restingHeartRate = restingHeartRate,
    avgHeartRate = avgHeartRate,
    updatedAt = updatedAt,
)

fun DailyMetrics.toEntity(pendingSync: Boolean = true): DailyMetricsEntity = DailyMetricsEntity(
    date = date,
    steps = steps,
    distanceMeters = distanceMeters,
    activeCalories = activeCalories,
    activeMinutes = activeMinutes,
    restingHeartRate = restingHeartRate,
    avgHeartRate = avgHeartRate,
    healthConnectSyncedAt = updatedAt,
    updatedAt = updatedAt,
    pendingSync = pendingSync,
)

fun SleepSessionEntity.toDomain(): SleepSession = SleepSession(
    id = id,
    startTime = startTime,
    endTime = endTime,
    awakeMinutes = awakeMinutes,
    remMinutes = remMinutes,
    lightMinutes = lightMinutes,
    deepMinutes = deepMinutes,
    awakenings = awakenings,
)

fun SleepSession.toEntity(pendingSync: Boolean = true): SleepSessionEntity = SleepSessionEntity(
    id = id,
    startTime = startTime,
    endTime = endTime,
    awakeMinutes = awakeMinutes,
    remMinutes = remMinutes,
    lightMinutes = lightMinutes,
    deepMinutes = deepMinutes,
    awakenings = awakenings,
    updatedAt = Instant.now(),
    pendingSync = pendingSync,
)

fun GoalsEntity.toDomain(): UserGoals = UserGoals(
    weeklyActiveMinutes = weeklyActiveMinutes,
    dailySteps = dailySteps,
    dailyCalories = dailyCalories,
    updatedAt = updatedAt,
)

fun UserGoals.toEntity(pendingSync: Boolean = true): GoalsEntity = GoalsEntity(
    weeklyActiveMinutes = weeklyActiveMinutes,
    dailySteps = dailySteps,
    dailyCalories = dailyCalories,
    updatedAt = updatedAt,
    pendingSync = pendingSync,
)

fun UserSettingsEntity.toProfile(): UserProfile = UserProfile(
    id = userId,
    displayName = displayName,
    email = email,
    avatarUrl = avatarUrl,
    premium = premium,
    birthYear = birthYear,
    maxHeartRateOverride = maxHeartRateOverride,
)

fun io.pulsefit.database.entity.AchievementEntity.toDomain(): AchievementProgress {
    val key = runCatching { AchievementKey.valueOf(key) }.getOrDefault(AchievementKey.FirstWorkout)
    val target = AchievementCatalog.targetFor(key)
    return AchievementProgress(key = key, current = lastProgress, target = target, unlockedAt = unlockedAt)
}

/** Targets of the seven launch achievements, shared with the catalog UI. */
object AchievementCatalog {
    fun targetFor(key: AchievementKey): Double = when (key) {
        AchievementKey.FirstWorkout -> 1.0
        AchievementKey.TenThousandSteps -> 10_000.0
        AchievementKey.FirstFiveK -> 5_000.0
        AchievementKey.TenKRun -> 10_000.0
        AchievementKey.Cyclist50k -> 50_000.0
        AchievementKey.Explorer5Routes -> 5.0
        AchievementKey.Streak7 -> 7.0
    }

    fun unitFor(key: AchievementKey): io.pulsefit.domain.model.AchievementUnit = when (key) {
        AchievementKey.FirstWorkout -> io.pulsefit.domain.model.AchievementUnit.Count
        AchievementKey.TenThousandSteps -> io.pulsefit.domain.model.AchievementUnit.Steps
        AchievementKey.FirstFiveK, AchievementKey.TenKRun, AchievementKey.Cyclist50k ->
            io.pulsefit.domain.model.AchievementUnit.Meters
        AchievementKey.Explorer5Routes -> io.pulsefit.domain.model.AchievementUnit.Count
        AchievementKey.Streak7 -> io.pulsefit.domain.model.AchievementUnit.Days
    }
}
