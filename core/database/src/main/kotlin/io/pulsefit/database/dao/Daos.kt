package io.pulsefit.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import io.pulsefit.database.entity.AchievementEntity
import io.pulsefit.database.entity.DailyMetricsEntity
import io.pulsefit.database.entity.GoalsEntity
import io.pulsefit.database.entity.SleepSessionEntity
import io.pulsefit.database.entity.SyncQueueEntity
import io.pulsefit.database.entity.TrackerStateEntity
import io.pulsefit.database.entity.UserSettingsEntity
import io.pulsefit.database.entity.WorkoutEntity
import io.pulsefit.database.entity.WorkoutPointEntity
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Query(
        """
        SELECT * FROM workouts
        WHERE deleted = 0
        ORDER BY startTime DESC
        LIMIT :limit
        """,
    )
    fun observeRecent(limit: Int): Flow<List<WorkoutEntity>>

    @Query(
        """
        SELECT * FROM workouts
        WHERE deleted = 0 AND startTime BETWEEN :from AND :to
        ORDER BY startTime DESC
        """,
    )
    fun observeRange(from: Instant, to: Instant): Flow<List<WorkoutEntity>>

    @Query(
        """
        SELECT * FROM workouts
        WHERE deleted = 0
          AND (:type IS NULL OR type = :type)
          AND (:query IS NULL OR lower(:query) = '' OR lower(name) LIKE '%' || lower(:query) || '%')
        ORDER BY startTime DESC
        """,
    )
    fun observeFiltered(type: String?, query: String?): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts WHERE id = :id")
    fun observeById(id: String): Flow<WorkoutEntity?>

    @Query("SELECT * FROM workouts WHERE id = :id")
    suspend fun getById(id: String): WorkoutEntity?

    @Query("SELECT COUNT(*) FROM workouts WHERE pendingSync = 1")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM workouts WHERE pendingSync = 1 ORDER BY updatedAt ASC LIMIT :limit")
    suspend fun pending(limit: Int): List<WorkoutEntity>

    @Query("SELECT * FROM workouts WHERE updatedAt > :since ORDER BY updatedAt ASC LIMIT :limit")
    suspend fun modifiedSince(since: Instant, limit: Int): List<WorkoutEntity>

    @Upsert
    suspend fun upsert(entity: WorkoutEntity)

    @Query("UPDATE workouts SET deleted = 1, updatedAt = :now, pendingSync = 1 WHERE id = :id")
    suspend fun softDelete(id: String, now: Instant)

    @Query("UPDATE workouts SET pendingSync = 0, serverUpdatedAt = :serverUpdatedAt WHERE id = :id")
    suspend fun markSynced(id: String, serverUpdatedAt: Instant)

    @Query("DELETE FROM workouts WHERE deleted = 1 AND pendingSync = 0")
    suspend fun purgeDeleted()

    @Query("SELECT COUNT(*) FROM workouts WHERE deleted = 0")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM workouts WHERE deleted = 0 AND type = :type")
    suspend fun countByType(type: String): Int

    @Query("SELECT * FROM workouts WHERE deleted = 0 ORDER BY startTime DESC LIMIT :limit")
    suspend fun latest(limit: Int): List<WorkoutEntity>

    @Query("SELECT * FROM workouts WHERE deleted = 0 AND type = 'ride'")
    suspend fun allRides(): List<WorkoutEntity>
}

@Dao
interface WorkoutPointDao {

    @Query("SELECT * FROM workout_points WHERE workoutId = :workoutId ORDER BY sequence ASC")
    fun observeForWorkout(workoutId: String): Flow<List<WorkoutPointEntity>>

    @Query("SELECT * FROM workout_points WHERE workoutId = :workoutId ORDER BY sequence ASC")
    suspend fun forWorkout(workoutId: String): List<WorkoutPointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(points: List<WorkoutPointEntity>)

    @Query("DELETE FROM workout_points WHERE workoutId = :workoutId")
    suspend fun deleteForWorkout(workoutId: String)
}

@Dao
interface DailyMetricsDao {

    @Query("SELECT * FROM daily_metrics WHERE date = :date LIMIT 1")
    fun observe(date: LocalDate): Flow<DailyMetricsEntity?>

    @Query("SELECT * FROM daily_metrics WHERE date = :date LIMIT 1")
    suspend fun get(date: LocalDate): DailyMetricsEntity?

    @Query("SELECT * FROM daily_metrics WHERE date BETWEEN :from AND :to ORDER BY date ASC")
    fun observeRange(from: LocalDate, to: LocalDate): Flow<List<DailyMetricsEntity>>

    @Query("SELECT * FROM daily_metrics WHERE date BETWEEN :from AND :to ORDER BY date ASC")
    suspend fun getRange(from: LocalDate, to: LocalDate): List<DailyMetricsEntity>

    @Query("SELECT * FROM daily_metrics ORDER BY date DESC LIMIT :count")
    fun observeLatest(count: Int): Flow<List<DailyMetricsEntity>>

    @Query("SELECT * FROM daily_metrics WHERE pendingSync = 1 ORDER BY date ASC LIMIT :limit")
    suspend fun pending(limit: Int): List<DailyMetricsEntity>

    @Upsert
    suspend fun upsert(entity: DailyMetricsEntity)

    @Upsert
    suspend fun upsertAll(entities: List<DailyMetricsEntity>)

    @Query("UPDATE daily_metrics SET pendingSync = 0, serverUpdatedAt = :serverUpdatedAt WHERE date = :date")
    suspend fun markSynced(date: LocalDate, serverUpdatedAt: Instant)

    @Query("SELECT SUM(activeMinutes) FROM daily_metrics WHERE date BETWEEN :from AND :to")
    fun observeActiveMinutes(from: LocalDate, to: LocalDate): Flow<Int?>
}

@Dao
interface SleepDao {

    @Query("SELECT * FROM sleep_sessions WHERE startTime >= :from AND startTime < :to LIMIT 1")
    fun observe(from: Instant, to: Instant): Flow<SleepSessionEntity?>

    @Query("SELECT * FROM sleep_sessions WHERE startTime >= :from AND startTime < :to ORDER BY startTime DESC")
    fun observeRange(from: Instant, to: Instant): Flow<List<SleepSessionEntity>>

    @Query("SELECT * FROM sleep_sessions WHERE pendingSync = 1 LIMIT :limit")
    suspend fun pending(limit: Int): List<SleepSessionEntity>

    @Upsert
    suspend fun upsert(entity: SleepSessionEntity)

    @Query("UPDATE sleep_sessions SET pendingSync = 0, serverUpdatedAt = :serverUpdatedAt WHERE id = :id")
    suspend fun markSynced(id: String, serverUpdatedAt: Instant)
}

@Dao
interface GoalsDao {

    @Query("SELECT * FROM goals WHERE id = 1")
    fun observe(): Flow<GoalsEntity?>

    @Query("SELECT * FROM goals WHERE id = 1")
    suspend fun get(): GoalsEntity?

    @Upsert
    suspend fun upsert(entity: GoalsEntity)

    @Query("SELECT * FROM goals WHERE pendingSync = 1")
    suspend fun pending(): List<GoalsEntity>
}

@Dao
interface AchievementsDao {

    @Query("SELECT * FROM achievements")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun all(): List<AchievementEntity>

    @Upsert
    suspend fun upsertAll(entities: List<AchievementEntity>)

    @Query("SELECT * FROM achievements WHERE pendingSync = 1")
    suspend fun pending(): List<AchievementEntity>
}

@Dao
interface UserSettingsDao {

    @Query("SELECT * FROM user_settings WHERE id = 1")
    fun observe(): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 1")
    suspend fun get(): UserSettingsEntity?

    @Upsert
    suspend fun upsert(entity: UserSettingsEntity)

    @Query("DELETE FROM user_settings")
    suspend fun clear()
}

@Dao
interface SyncQueueDao {

    @Query("SELECT * FROM sync_queue ORDER BY createdAt ASC LIMIT :limit")
    suspend fun batch(limit: Int): List<SyncQueueEntity>

    @Insert
    suspend fun enqueue(entry: SyncQueueEntity): Long

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun remove(id: Long)

    @Query("UPDATE sync_queue SET attempts = attempts + 1, lastError = :error WHERE id = :id")
    suspend fun markAttempt(id: Long, error: String)

    @Query("SELECT COUNT(*) FROM sync_queue")
    fun observeCount(): Flow<Int>
}

@Dao
interface TrackerStateDao {

    @Query("SELECT * FROM tracker_state WHERE id = 1")
    suspend fun get(): TrackerStateEntity?

    @Upsert
    suspend fun save(entity: TrackerStateEntity)

    @Query("DELETE FROM tracker_state")
    suspend fun clear()
}

@Dao
interface MaintenanceDao {

    @Query("DELETE FROM daily_metrics WHERE date < :before AND pendingSync = 0")
    suspend fun purgeMetricsBefore(before: LocalDate)

    @Query("DELETE FROM sleep_sessions WHERE startTime < :before AND pendingSync = 0")
    suspend fun purgeSleepBefore(before: Instant)

    @Query("SELECT COUNT(*) FROM daily_metrics")
    suspend fun metricsCount(): Int
}
