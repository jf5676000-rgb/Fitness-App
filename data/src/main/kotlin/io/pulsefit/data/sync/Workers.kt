package io.pulsefit.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import io.pulsefit.domain.repository.AchievementsRepository
import io.pulsefit.domain.repository.HealthRepository
import io.pulsefit.domain.repository.SyncRepository
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Background work (WorkManager + Hilt):
 *  - SyncWorker: bidirectional sync every 6 h and on demand, network-constrained;
 *  - HealthSyncWorker: pulls Health Connect aggregates every 6 h (and on app start);
 *  - AchievementsWorker: recomputes derived achievements after new data lands;
 *  - ReminderWorker: local notifications respecting silence hours.
 * All workers are cheap and idempotent, which is what makes the "resume after
 * kill" contract safe.
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val sync: SyncRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = sync.syncNow().fold(
        onSuccess = { Result.success() },
        onFailure = { if (runAttemptCount < 3) Result.retry() else Result.failure() },
    )
}

@HiltWorker
class HealthSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val health: HealthRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val today = LocalDate.now()
        val days = inputData.getInt(KEY_DAYS, 2).coerceIn(1, 30)
        var failure: Throwable? = null
        repeat(days) { offset ->
            val date = today.minusDays(offset.toLong())
            health.syncDay(date).onFailure { failure = it }
        }
        health.syncSleep(today.minusDays(days.toLong()), today)
        return if (failure == null || runAttemptCount >= 3) Result.success() else Result.retry()
    }

    companion object {
        const val KEY_DAYS = "days"
    }
}

@HiltWorker
class AchievementsWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val achievements: AchievementsRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = achievements.refresh().fold(
        onSuccess = { Result.success() },
        onFailure = { Result.retry() },
    )
}

/** Central scheduling so no caller has to remember the policy details. */
@Singleton
class WorkScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun schedulePeriodic() {
        val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            SYNC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS).setConstraints(network).build(),
        )
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            HEALTH_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<HealthSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build(),
        )
    }

    fun syncNow() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            SYNC_NOW,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build(),
        )
    }

    fun syncHealth(days: Int = 2) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            HEALTH_NOW,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<HealthSyncWorker>()
                .setInputData(androidx.work.workDataOf(HealthSyncWorker.KEY_DAYS to days))
                .build(),
        )
    }

    fun refreshAchievements() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            ACHIEVEMENTS_NOW,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<AchievementsWorker>().build(),
        )
    }

    companion object {
        const val SYNC_WORK = "sync-periodic"
        const val HEALTH_WORK = "health-periodic"
        const val SYNC_NOW = "sync-now"
        const val HEALTH_NOW = "health-now"
        const val ACHIEVEMENTS_NOW = "achievements-now"
    }
}
