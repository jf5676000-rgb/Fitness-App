package io.pulsefit.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import io.pulsefit.database.converter.Converters
import io.pulsefit.database.dao.AchievementsDao
import io.pulsefit.database.dao.DailyMetricsDao
import io.pulsefit.database.dao.GoalsDao
import io.pulsefit.database.dao.MaintenanceDao
import io.pulsefit.database.dao.SleepDao
import io.pulsefit.database.dao.SyncQueueDao
import io.pulsefit.database.dao.TrackerStateDao
import io.pulsefit.database.dao.UserSettingsDao
import io.pulsefit.database.dao.WorkoutDao
import io.pulsefit.database.dao.WorkoutPointDao
import io.pulsefit.database.entity.AchievementEntity
import io.pulsefit.database.entity.DailyMetricsEntity
import io.pulsefit.database.entity.GoalsEntity
import io.pulsefit.database.entity.SleepSessionEntity
import io.pulsefit.database.entity.SyncQueueEntity
import io.pulsefit.database.entity.TrackerStateEntity
import io.pulsefit.database.entity.UserSettingsEntity
import io.pulsefit.database.entity.WorkoutEntity
import io.pulsefit.database.entity.WorkoutPointEntity

@Database(
    entities = [
        WorkoutEntity::class,
        WorkoutPointEntity::class,
        DailyMetricsEntity::class,
        SleepSessionEntity::class,
        GoalsEntity::class,
        AchievementEntity::class,
        UserSettingsEntity::class,
        SyncQueueEntity::class,
        TrackerStateEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class PulseFitDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun workoutPointDao(): WorkoutPointDao
    abstract fun dailyMetricsDao(): DailyMetricsDao
    abstract fun sleepDao(): SleepDao
    abstract fun goalsDao(): GoalsDao
    abstract fun achievementsDao(): AchievementsDao
    abstract fun userSettingsDao(): UserSettingsDao
    abstract fun syncQueueDao(): SyncQueueDao
    abstract fun trackerStateDao(): TrackerStateDao
    abstract fun maintenanceDao(): MaintenanceDao

    /** Instrumented tests and dev tooling use an in-memory instance. */
    companion object {
        const val NAME = "pulsefit.db"
    }

    companion object {
        const val NAME = "pulsefit.db"
    }
}
