package io.pulsefit.data.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.pulsefit.data.repository.AchievementsRepositoryImpl
import io.pulsefit.data.repository.GoalsRepositoryImpl
import io.pulsefit.data.repository.HealthRepositoryImpl
import io.pulsefit.data.repository.MetricsRepositoryImpl
import io.pulsefit.data.repository.PreferencesRepositoryImpl
import io.pulsefit.data.repository.ProfileRepositoryImpl
import io.pulsefit.data.repository.WorkoutRepositoryImpl
import io.pulsefit.data.sync.SyncEngine
import io.pulsefit.data.sync.TokenState
import io.pulsefit.database.PulseFitDatabase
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
import io.pulsefit.domain.repository.AchievementsRepository
import io.pulsefit.domain.repository.GoalsRepository
import io.pulsefit.domain.repository.HealthRepository
import io.pulsefit.domain.repository.MetricsRepository
import io.pulsefit.domain.repository.PreferencesRepository
import io.pulsefit.domain.repository.ProfileRepository
import io.pulsefit.domain.repository.SyncRepository
import io.pulsefit.domain.repository.WorkoutRepository
import io.pulsefit.network.SupabaseClient
import io.pulsefit.network.SupabaseConfig
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PulseFitDatabase =
        Room.databaseBuilder(context, PulseFitDatabase::class.java, PulseFitDatabase.NAME)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onOpen(db: SupportSQLiteDatabase) {
                    // Foreign keys are required for cascading workout points.
                    db.execSQL("PRAGMA foreign_keys = ON")
                }
            })
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    @Provides fun workoutDao(db: PulseFitDatabase): WorkoutDao = db.workoutDao()
    @Provides fun workoutPointDao(db: PulseFitDatabase): WorkoutPointDao = db.workoutPointDao()
    @Provides fun dailyMetricsDao(db: PulseFitDatabase): DailyMetricsDao = db.dailyMetricsDao()
    @Provides fun sleepDao(db: PulseFitDatabase): SleepDao = db.sleepDao()
    @Provides fun goalsDao(db: PulseFitDatabase): GoalsDao = db.goalsDao()
    @Provides fun achievementsDao(db: PulseFitDatabase): AchievementsDao = db.achievementsDao()
    @Provides fun userSettingsDao(db: PulseFitDatabase): UserSettingsDao = db.userSettingsDao()
    @Provides fun syncQueueDao(db: PulseFitDatabase): SyncQueueDao = db.syncQueueDao()
    @Provides fun trackerStateDao(db: PulseFitDatabase): TrackerStateDao = db.trackerStateDao()
    @Provides fun maintenanceDao(db: PulseFitDatabase): MaintenanceDao = db.maintenanceDao()

    @Provides
    @Singleton
    fun provideStorageApi(config: SupabaseConfig): io.pulsefit.network.storage.StorageApi =
        io.pulsefit.network.storage.StorageApi(config = config)

    @Provides
    @Singleton
    fun provideSupabaseClient(config: SupabaseConfig, tokenState: TokenState): SupabaseClient =
        SupabaseClient(config = config, tokenProvider = { tokenState.accessToken() })

    // Dispatchers and the application CoroutineScope are provided once, in the app
    // module, so that tests can swap them without touching the data layer.

}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds abstract fun metrics(impl: MetricsRepositoryImpl): MetricsRepository
    @Binds abstract fun workouts(impl: WorkoutRepositoryImpl): WorkoutRepository
    @Binds abstract fun goals(impl: GoalsRepositoryImpl): GoalsRepository
    @Binds abstract fun achievements(impl: AchievementsRepositoryImpl): AchievementsRepository
    @Binds abstract fun preferences(impl: PreferencesRepositoryImpl): PreferencesRepository
    @Binds abstract fun profile(impl: ProfileRepositoryImpl): ProfileRepository
    @Binds abstract fun health(impl: HealthRepositoryImpl): HealthRepository
    @Binds abstract fun sync(impl: SyncEngine): SyncRepository
}
