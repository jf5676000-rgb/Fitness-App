package io.pulsefit.data.repository

import io.pulsefit.database.dao.AchievementsDao
import io.pulsefit.database.dao.DailyMetricsDao
import io.pulsefit.database.dao.WorkoutDao
import io.pulsefit.domain.model.AchievementKey
import io.pulsefit.domain.model.AchievementProgress
import io.pulsefit.domain.model.WorkoutType
import io.pulsefit.domain.repository.AchievementsRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Achievement state is *derived from measurements* every time the data changes —
 * never stored as a manual flag. Room keeps the last computed progress so the grid
 * can render offline and so unlock dates survive a restart.
 */
@Singleton
class AchievementsRepositoryImpl @Inject constructor(
    private val achievementsDao: AchievementsDao,
    private val workoutDao: WorkoutDao,
    private val dailyMetricsDao: DailyMetricsDao,
) : AchievementsRepository {

    private val targets = mapOf(
        AchievementKey.FirstWorkout to 1.0,
        AchievementKey.TenThousandSteps to 10_000.0,
        AchievementKey.FirstFiveK to 5_000.0,
        AchievementKey.TenKRun to 10_000.0,
        AchievementKey.Cyclist50k to 50_000.0,
        AchievementKey.Explorer5Routes to 5.0,
        AchievementKey.Streak7 to 7.0,
    )

    override fun observeProgress(): Flow<List<AchievementProgress>> =
        combine(
            achievementsDao.observeAll(),
            workoutDao.observeRecent(500),
            dailyMetricsDao.observeLatest(120),
        ) { stored, workouts, metrics ->
            val byKey = stored.associateBy { it.key }
            val finished = workouts.filter { it.endTime != null && !it.deleted }
            val bestSteps = metrics.maxOfOrNull { it.steps } ?: 0
            val bestRunMeters = finished.filter { it.type == WorkoutType.Run.storageKey }
                .maxOfOrNull { it.distanceMeters } ?: 0.0
            val rideMeters = finished.filter { it.type == WorkoutType.Ride.storageKey }
                .sumOf { it.distanceMeters }
            val routes = finished.count { it.distanceMeters > 500.0 }
            val streak = bestStreak(finished.map { it.startTime })
                .coerceAtLeast(streakFromMetrics(metrics.map { it.date }))

            val computed = mapOf(
                AchievementKey.FirstWorkout to finished.size.toDouble(),
                AchievementKey.TenThousandSteps to bestSteps.toDouble(),
                AchievementKey.FirstFiveK to bestRunMeters,
                AchievementKey.TenKRun to bestRunMeters,
                AchievementKey.Cyclist50k to rideMeters,
                AchievementKey.Explorer5Routes to routes.toDouble(),
                AchievementKey.Streak7 to streak.toDouble(),
            )

            AchievementKey.entries.map { key ->
                val target = targets.getValue(key)
                val value = computed[key] ?: 0.0
                val existing = byKey[key.name]
                val unlockedAt = existing?.unlockedAt ?: if (value >= target) Instant.now() else null
                AchievementProgress(
                    key = key,
                    current = value,
                    target = target,
                    unlockedAt = unlockedAt,
                )
            }
        }

    /**
     * Persists the computed snapshot (cache + unlock history). The computed values
     * remain the source of truth; this table only keeps last known progress and the
     * unlock timestamp so the grid renders instantly and survives restarts.
     */
    override suspend fun refresh(): Result<Unit> = runCatching {
        val progress = observeProgressNow()
        val now = Instant.now()
        achievementsDao.upsertAll(
            progress.map { item ->
                io.pulsefit.database.entity.AchievementEntity(
                    key = item.key.name,
                    unlockedAt = item.unlockedAt,
                    lastProgress = item.current,
                    updatedAt = now,
                    pendingSync = true,
                )
            },
        )
    }

    /** One-shot version of [observeProgress] for the refresh worker. */
    private suspend fun observeProgressNow(): List<AchievementProgress> {
        val stored = achievementsDao.all().associateBy { it.key }
        val workouts = workoutDao.pending(500)
        val metrics = dailyMetricsDao.getRange(LocalDate.now().minusDays(120), LocalDate.now())
        val finished = workouts.filter { it.endTime != null && !it.deleted }
        val bestSteps = metrics.maxOfOrNull { it.steps } ?: 0
        val bestRunMeters = finished.filter { it.type == WorkoutType.Run.storageKey }.maxOfOrNull { it.distanceMeters } ?: 0.0
        val rideMeters = finished.filter { it.type == WorkoutType.Ride.storageKey }.sumOf { it.distanceMeters }
        val routes = finished.count { it.distanceMeters > 500.0 }
        val streak = streakFromMetrics(metrics.map { it.date })
        val computed = mapOf(
            AchievementKey.FirstWorkout to finished.size.toDouble(),
            AchievementKey.TenThousandSteps to bestSteps.toDouble(),
            AchievementKey.FirstFiveK to bestRunMeters,
            AchievementKey.TenKRun to bestRunMeters,
            AchievementKey.Cyclist50k to rideMeters,
            AchievementKey.Explorer5Routes to routes.toDouble(),
            AchievementKey.Streak7 to streak.toDouble(),
        )
        return AchievementKey.entries.map { key ->
            val target = targets.getValue(key)
            val value = computed[key] ?: 0.0
            AchievementProgress(
                key = key,
                current = value,
                target = target,
                unlockedAt = stored[key.name]?.unlockedAt ?: if (value >= target) Instant.now() else null,
            )
        }
    }

    private fun bestStreak(starts: List<Instant>): Int {
        val zone = ZoneId.systemDefault()
        val days = starts.map { it.atZone(zone).toLocalDate() }.distinct().sorted()
        if (days.isEmpty()) return 0
        var best = 1
        var run = 1
        for (i in 1 until days.size) {
            run = if (days[i] == days[i - 1].plusDays(1)) run + 1 else 1
            best = maxOf(best, run)
        }
        return best
    }

    private fun streakFromMetrics(dates: List<LocalDate>): Int {
        val sorted = dates.distinct().sorted()
        if (sorted.isEmpty()) return 0
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i] == sorted[i - 1].plusDays(1)) run + 1 else 1
            best = maxOf(best, run)
        }
        return best
    }
}
