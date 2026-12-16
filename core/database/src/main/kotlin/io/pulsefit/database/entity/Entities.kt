package io.pulsefit.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

/**
 * Room is the single source of truth (offline-first). Every syncable row carries
 * the same bookkeeping columns so the Supabase synchroniser stays generic:
 *  - [updatedAt]: last local modification (conflict resolution: last write wins),
 *  - [serverUpdatedAt]: last value observed on the server,
 *  - [deleted]: soft delete so a deletion can propagate,
 *  - [pendingSync]: dirty flag consumed by the WorkManager job.
 */
interface SyncableRow {
    val updatedAt: Instant
    val serverUpdatedAt: Instant?
    val deleted: Boolean
    val pendingSync: Boolean
}

@Entity(
    tableName = "workouts",
    indices = [
        Index("startTime"),
        Index("type"),
        Index("pendingSync"),
    ],
)
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val type: String,
    /** Optional user-given name; the UI falls back to a derived label. */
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
    val createdAt: Instant,
    @ColumnInfo(defaultValue = "0") override val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "1") override val pendingSync: Boolean = true,
    override val updatedAt: Instant = startTime,
    override val serverUpdatedAt: Instant? = null,
) : SyncableRow

@Entity(
    tableName = "workout_points",
    primaryKeys = ["workoutId", "sequence"],
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutId")],
)
data class WorkoutPointEntity(
    val workoutId: String,
    val sequence: Int,
    val timestamp: Instant,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double?,
    val speedMps: Float?,
    val heartRate: Int?,
)

@Entity(
    tableName = "daily_metrics",
    indices = [Index(value = ["date"], unique = true)],
)
data class DailyMetricsEntity(
    @PrimaryKey val date: LocalDate,
    val steps: Int,
    val distanceMeters: Double,
    val activeCalories: Int,
    val activeMinutes: Int,
    val restingHeartRate: Int?,
    val avgHeartRate: Int?,
    val healthConnectSyncedAt: Instant?,
    override val updatedAt: Instant,
    override val serverUpdatedAt: Instant? = null,
    @ColumnInfo(defaultValue = "0") override val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "1") override val pendingSync: Boolean = true,
) : SyncableRow

@Entity(
    tableName = "sleep_sessions",
    indices = [Index("startTime")],
)
data class SleepSessionEntity(
    @PrimaryKey val id: String,
    val startTime: Instant,
    val endTime: Instant,
    val awakeMinutes: Int,
    val remMinutes: Int,
    val lightMinutes: Int,
    val deepMinutes: Int,
    val awakenings: Int,
    override val updatedAt: Instant,
    override val serverUpdatedAt: Instant? = null,
    @ColumnInfo(defaultValue = "0") override val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "1") override val pendingSync: Boolean = true,
) : SyncableRow

@Entity(tableName = "goals")
data class GoalsEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val weeklyActiveMinutes: Int,
    val dailySteps: Int,
    val dailyCalories: Int,
    override val updatedAt: Instant,
    override val serverUpdatedAt: Instant? = null,
    @ColumnInfo(defaultValue = "0") override val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "1") override val pendingSync: Boolean = true,
) : SyncableRow {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(
    tableName = "achievements",
    indices = [Index(value = ["key"], unique = true)],
)
data class AchievementEntity(
    @PrimaryKey val key: String,
    val unlockedAt: Instant?,
    val lastProgress: Double,
    override val updatedAt: Instant,
    override val serverUpdatedAt: Instant? = null,
    @ColumnInfo(defaultValue = "0") override val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "1") override val pendingSync: Boolean = true,
) : SyncableRow

/**
 * Account-scoped settings: they follow the user across devices, hence they live in
 * Room (and are synchronised) rather than in DataStore.
 */
@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val userId: String?,
    val displayName: String,
    val email: String?,
    val avatarUrl: String?,
    val premium: Boolean,
    val birthYear: Int?,
    val maxHeartRateOverride: Int?,
    val units: String = "metric",
    val language: String = "fr",
    val silenceStartHours: Int = 22,
    val silenceEndHours: Int = 7,
    val notifyActivityReminders: Boolean = true,
    val notifyGoals: Boolean = true,
    val notifyHeartRateAlerts: Boolean = true,
    val notifySleepReports: Boolean = true,
    val heartRateAlertThreshold: Int = 165,
    override val updatedAt: Instant,
    override val serverUpdatedAt: Instant? = null,
    @ColumnInfo(defaultValue = "0") override val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "1") override val pendingSync: Boolean = true,
) : SyncableRow {
    companion object {
        const val SINGLETON_ID = 1
    }
}

/**
 * Outbox for the synchroniser. Kept in the database (not memory) so a push that
 * was interrupted by a process kill is retried rather than lost.
 */
@Entity(tableName = "sync_queue", indices = [Index("createdAt")])
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val table: String,
    val rowId: String,
    val operation: String,
    val payload: String,
    val createdAt: Instant,
    val attempts: Int = 0,
    val lastError: String? = null,
)

/** Active recording session snapshot, so a kill restores the run (see TrackerSnapshot). */
@Entity(tableName = "tracker_state")
data class TrackerStateEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val sessionId: String,
    val type: String,
    val status: String,
    val payload: String,
    val updatedAt: Instant,
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
