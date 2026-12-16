package io.pulsefit.data.repository

import io.pulsefit.database.dao.GoalsDao
import io.pulsefit.database.dao.UserSettingsDao
import io.pulsefit.database.entity.UserSettingsEntity
import io.pulsefit.datastore.PfDataStore
import io.pulsefit.domain.model.UnitSystem
import io.pulsefit.domain.model.UserGoals
import io.pulsefit.domain.model.UserPreferences
import io.pulsefit.domain.repository.GoalsRepository
import io.pulsefit.domain.repository.NotificationKey
import io.pulsefit.domain.repository.PreferencesRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first

@Singleton
class GoalsRepositoryImpl @Inject constructor(
    private val goalsDao: GoalsDao,
) : GoalsRepository {
    override fun observeGoals(): Flow<UserGoals> = goalsDao.observe().map { entity ->
        entity?.toDomain() ?: UserGoals()
    }

    override suspend fun updateGoals(goals: UserGoals): Result<Unit> = runCatching {
        goalsDao.upsert(goals.copy(updatedAt = Instant.now()).toEntity())
    }

    private fun io.pulsefit.database.entity.GoalsEntity.toDomain() = UserGoals(
        weeklyActiveMinutes = weeklyActiveMinutes,
        dailySteps = dailySteps,
        dailyCalories = dailyCalories,
        updatedAt = updatedAt,
    )

    private fun UserGoals.toEntity() = io.pulsefit.database.entity.GoalsEntity(
        weeklyActiveMinutes = weeklyActiveMinutes,
        dailySteps = dailySteps,
        dailyCalories = dailyCalories,
        updatedAt = updatedAt,
    )
}

/**
 * User settings that belong to the account are stored in Room (`user_settings`)
 * so they sync; device-scoped flags (onboarding) come from DataStore. Preferences
 * are exposed as one immutable snapshot to keep view models simple.
 */
@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val settingsDao: UserSettingsDao,
    private val dataStore: PfDataStore,
) : PreferencesRepository {

    override fun observe(): Flow<UserPreferences> = combine(
        settingsDao.observe(),
        dataStore.onboardingCompleted,
        dataStore.healthConnectConnected,
    ) { settings, onboardingDone, healthConnected ->
        buildPreferences(settings, onboardingDone, healthConnected)
    }

    private fun buildPreferences(
        entity: UserSettingsEntity?,
        onboardingCompleted: Boolean,
        healthConnected: Boolean,
    ): UserPreferences {
        val defaults = UserPreferences()
        if (entity == null) {
            return defaults.copy(
                onboardingCompleted = onboardingCompleted,
                healthConnectConnected = healthConnected,
            )
        }
        return UserPreferences(
            units = if (entity.units == "imperial") UnitSystem.Imperial else UnitSystem.Metric,
            language = entity.language,
            maxHeartRate = entity.maxHeartRateOverride,
            silenceStartHour = entity.silenceStartHours,
            silenceEndHour = entity.silenceEndHours,
            notifyActivityReminders = entity.notifyActivityReminders,
            notifyGoals = entity.notifyGoals,
            notifyHeartRateAlerts = entity.notifyHeartRateAlerts,
            notifySleepReports = entity.notifySleepReports,
            heartRateAlertThreshold = entity.heartRateAlertThreshold,
            onboardingCompleted = onboardingCompleted,
            healthConnectConnected = healthConnected,
        )
    }

    private suspend fun ensureRow(): UserSettingsEntity =
        settingsDao.get() ?: UserSettingsEntity(
            userId = null,
            displayName = "",
            email = null,
            avatarUrl = null,
            premium = false,
            birthYear = null,
            maxHeartRateOverride = null,
            updatedAt = Instant.now(),
            pendingSync = true,
        ).also { settingsDao.upsert(it) }

    private suspend fun mutate(block: (UserSettingsEntity) -> UserSettingsEntity) {
        val current = ensureRow()
        settingsDao.upsert(block(current).copy(updatedAt = Instant.now(), pendingSync = true))
    }

    override suspend fun setUnits(units: UnitSystem) = mutate {
        it.copy(units = if (units == UnitSystem.Imperial) "imperial" else "metric")
    }

    override suspend fun setLanguage(language: String) = mutate {
        it.copy(language = language)
    }

    override suspend fun setMaxHeartRate(bpm: Int?) = mutate {
        it.copy(maxHeartRateOverride = bpm)
    }

    override suspend fun setNotification(name: NotificationKey, enabled: Boolean) = mutate { row ->
        when (name) {
            NotificationKey.ActivityReminders -> row.copy(notifyActivityReminders = enabled)
            NotificationKey.Goals -> row.copy(notifyGoals = enabled)
            NotificationKey.HeartRateAlerts -> row.copy(notifyHeartRateAlerts = enabled)
            NotificationKey.SleepReports -> row.copy(notifySleepReports = enabled)
        }
    }

    override suspend fun setHeartRateAlertThreshold(bpm: Int) = mutate {
        it.copy(heartRateAlertThreshold = bpm.coerceIn(120, 210))
    }

    override suspend fun setSilenceHours(startHour: Int, endHour: Int) = mutate {
        it.copy(silenceStartHours = startHour.coerceIn(0, 23), silenceEndHours = endHour.coerceIn(0, 23))
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.setOnboardingCompleted(completed)
    }

    override suspend fun setHealthConnectConnected(connected: Boolean) {
        dataStore.setHealthConnectConnected(connected)
    }

    suspend fun current(): UserPreferences = observe().first()
}
