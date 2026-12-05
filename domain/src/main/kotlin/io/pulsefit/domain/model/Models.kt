package io.pulsefit.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Domain model of an activity session, owned by PulseFit (not Health Connect). */
data class Workout(
    val id: String,
    val type: WorkoutType,
    /** Optional user-given name; screens fall back to a localised type label. */
    val name: String? = null,
    val startTime: Instant,
    val endTime: Instant?,
    val durationSeconds: Int,
    val movingSeconds: Int,
    val distanceMeters: Double,
    val calories: Int,
    val avgHeartRate: Int?,
    val maxHeartRate: Int?,
    val avgPaceSecPerKm: Int?,
    val elevationGainMeters: Double?,
    val routeId: String?,
    val createdAt: Instant = startTime,
    val updatedAt: Instant = startTime,
    val deleted: Boolean = false,
    val pendingSync: Boolean = false,
) {
    val isFinished: Boolean get() = endTime != null
    val localDate: LocalDate get() = startTime.atZone(ZoneId.systemDefault()).toLocalDate()
}

enum class WorkoutType(val storageKey: String) {
    Run("run"),
    Ride("ride"),
    Hike("hike"),
    Walk("walk"),
    Other("other");

    /**
     * Name of the string resource that labels this activity in the UI. The domain
     * never holds user-facing copy: view models expose this name and the composable
     * resolves it with `stringResource`, so French and English stay in sync.
     */
    val labelResName: String
        get() = "workout_type_$storageKey"

    companion object {
        fun fromStorage(key: String?): WorkoutType =
            entries.firstOrNull { it.storageKey == key } ?: Other
    }
}

data class RoutePoint(
    val workoutId: String,
    val sequence: Int,
    val timestamp: Instant,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double?,
    val speedMps: Float?,
    val heartRate: Int?,
)

data class DailyMetrics(
    val date: LocalDate,
    val steps: Int,
    val distanceMeters: Double,
    val activeCalories: Int,
    val activeMinutes: Int,
    val restingHeartRate: Int?,
    val avgHeartRate: Int?,
    val updatedAt: Instant,
)

data class SleepSession(
    val id: String,
    val startTime: Instant,
    val endTime: Instant,
    val awakeMinutes: Int,
    val remMinutes: Int,
    val lightMinutes: Int,
    val deepMinutes: Int,
    val awakenings: Int,
) {
    val totalMinutes: Int get() = awakeMinutes + remMinutes + lightMinutes + deepMinutes
    val asleepMinutes: Int get() = remMinutes + lightMinutes + deepMinutes
    val nightDate: LocalDate
        get() = startTime.atZone(ZoneId.systemDefault()).toLocalDate()
}

data class UserGoals(
    val weeklyActiveMinutes: Int = 150,
    val dailySteps: Int = 10_000,
    val dailyCalories: Int = 600,
    val updatedAt: Instant = Instant.EPOCH,
)

enum class AchievementKey {
    FirstWorkout,
    TenThousandSteps,
    FirstFiveK,
    TenKRun,
    Cyclist50k,
    Explorer5Routes,
    Streak7,
}

data class AchievementDefinition(
    val key: AchievementKey,
    val target: Double,
    val unit: AchievementUnit,
)

enum class AchievementUnit { Count, Steps, Meters, Days }

data class AchievementProgress(
    val key: AchievementKey,
    val current: Double,
    val target: Double,
    val unlockedAt: Instant?,
) {
    val unlocked: Boolean get() = unlockedAt != null
    val fraction: Float get() = if (target <= 0.0) 0f else (current / target).toFloat().coerceIn(0f, 1f)
    val displayCurrent: Int get() = current.toInt()
    val displayTarget: Int get() = target.toInt()
}

data class HeartRateZone(
    val index: Int,
    /** String resource name (zone_rest…zone_max); the UI resolves it. */
    val labelResName: String,
    val lowerBpm: Int,
    val upperBpm: Int,
    val minutes: Int,
) {
    fun contains(bpm: Int?): Boolean = bpm != null && bpm in lowerBpm until upperBpm
}

data class UserProfile(
    val id: String?,
    val displayName: String,
    val email: String?,
    val avatarUrl: String?,
    val premium: Boolean = false,
    val birthYear: Int? = null,
    val maxHeartRateOverride: Int? = null,
) {
    val initials: String
        get() = displayName.trim().split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "—" }
}

data class UserPreferences(
    val units: UnitSystem = UnitSystem.Metric,
    val language: String = "fr",
    val maxHeartRate: Int? = null,
    val silenceStartHour: Int = 22,
    val silenceEndHour: Int = 7,
    val notifyActivityReminders: Boolean = true,
    val notifyGoals: Boolean = true,
    val notifyHeartRateAlerts: Boolean = true,
    val notifySleepReports: Boolean = true,
    val heartRateAlertThreshold: Int = 165,
    val onboardingCompleted: Boolean = false,
    val healthConnectConnected: Boolean = false,
)

enum class UnitSystem { Metric, Imperial }

/** How the observed change compares to the previous reference period. */
enum class TrendDirection { Up, Down, Flat }

data class Comparison(
    val percent: Int,
    val direction: TrendDirection,
    /** Human readable reference period, e.g. "vs semaine dernière". */
    val referenceLabel: String,
)

enum class StatsPeriod {
    Day,
    Week,
    Month,
    Year;

    /** Name of the segmented-control label resource; resolved by the UI. */
    val labelResName: String
        get() = "period_${name.lowercase()}"
}

data class PeriodRange(val start: LocalDate, val endInclusive: LocalDate) {
    val dayCount: Int get() = (endInclusive.toEpochDay() - start.toEpochDay() + 1).toInt()
}

/** One point of a chart series, already formatted for display. */
data class SeriesPoint(val label: String, val value: Float, val valueLabel: String)
