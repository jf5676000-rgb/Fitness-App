package io.pulsefit.domain.repository

import io.pulsefit.domain.model.AchievementProgress
import io.pulsefit.domain.model.DailyMetrics
import io.pulsefit.domain.model.HeartRateZone
import io.pulsefit.domain.model.RoutePoint
import io.pulsefit.domain.model.SleepSession
import io.pulsefit.domain.model.UserGoals
import io.pulsefit.domain.model.UserPreferences
import io.pulsefit.domain.model.UserProfile
import io.pulsefit.domain.model.Workout
import io.pulsefit.domain.model.WorkoutType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Single source of truth: Room. Health Connect is an ingest source, never read directly by the UI. */
interface MetricsRepository {
    fun observeDay(date: LocalDate): Flow<DailyMetrics?>
    fun observeRange(from: LocalDate, to: LocalDate): Flow<List<DailyMetrics>>
    fun observeLatestDays(count: Int): Flow<List<DailyMetrics>>
    fun observeHeartRateSeries(date: LocalDate, period: io.pulsefit.domain.model.StatsPeriod): Flow<List<Pair<Long, Int>>>
    fun observeSleep(date: LocalDate): Flow<SleepSession?>
    fun observeSleepRange(from: LocalDate, to: LocalDate): Flow<List<SleepSession>>
    suspend fun refresh(date: LocalDate): Result<Unit>
}

interface WorkoutRepository {
    fun observeRecent(limit: Int): Flow<List<Workout>>
    fun observeRange(from: LocalDate, to: LocalDate): Flow<List<Workout>>
    fun observeById(id: String): Flow<Workout?>
    fun observeByType(type: WorkoutType?, query: String?): Flow<List<Workout>>
    fun observeRoute(workoutId: String): Flow<List<RoutePoint>>
    suspend fun upsert(workout: Workout): Result<Unit>
    suspend fun delete(id: String): Result<Unit>
    suspend fun pendingSyncCount(): Flow<Int>
    suspend fun savePoints(points: List<RoutePoint>)
}

interface GoalsRepository {
    fun observeGoals(): Flow<UserGoals>
    suspend fun updateGoals(goals: UserGoals): Result<Unit>
}

interface AchievementsRepository {
    fun observeProgress(): Flow<List<AchievementProgress>>
    suspend fun refresh(): Result<Unit>
}

interface PreferencesRepository {
    fun observe(): Flow<UserPreferences>
    suspend fun setUnits(units: io.pulsefit.domain.model.UnitSystem)
    suspend fun setLanguage(language: String)
    suspend fun setMaxHeartRate(bpm: Int?)
    suspend fun setNotification(name: NotificationKey, enabled: Boolean)
    suspend fun setHeartRateAlertThreshold(bpm: Int)
    suspend fun setSilenceHours(startHour: Int, endHour: Int)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setHealthConnectConnected(connected: Boolean)
}

enum class NotificationKey { ActivityReminders, Goals, HeartRateAlerts, SleepReports }

interface ProfileRepository {
    fun observeProfile(): Flow<UserProfile>
    fun observeSession(): Flow<SessionState>
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun signUp(email: String, password: String, displayName: String): Result<Unit>
    suspend fun signInWithGoogle(idToken: String): Result<Unit>
    suspend fun signOut()
    suspend fun resetPassword(email: String): Result<Unit>
    suspend fun updateDisplayName(name: String): Result<Unit>
    suspend fun uploadAvatar(bytes: ByteArray, mimeType: String): Result<String>
    suspend fun deleteAccount(): Result<Unit>
}

sealed interface SessionState {
    data object Unknown : SessionState
    data object Anonymous : SessionState
    data class Authenticated(val userId: String, val email: String?) : SessionState
}

interface SyncRepository {
    fun observeStatus(): Flow<SyncStatus>
    suspend fun syncNow(): Result<SyncReport>
}

data class SyncStatus(
    val lastSyncAt: java.time.Instant? = null,
    val online: Boolean = true,
    val pending: Int = 0,
    val running: Boolean = false,
)

data class SyncReport(val pushed: Int, val pulled: Int, val conflicts: Int, val durationMs: Long)

/** Health Connect bridge; degrade gracefully when unavailable or denied. */
interface HealthRepository {
    fun availability(): HealthAvailability
    suspend fun requestPermissions(): Set<String>
    suspend fun syncDay(date: LocalDate): Result<Unit>
    suspend fun syncSleep(from: LocalDate, to: LocalDate): Result<Unit>
    suspend fun writeWorkout(workout: Workout, points: List<RoutePoint>): Result<Unit>
    suspend fun heartRateMinutesFor(date: LocalDate): Result<List<HeartRateZone>>
}

enum class HealthAvailability { Available, UpdateRequired, NotInstalled, NotSupported }

interface HeartRateSource {
    fun observeHeartRate(): Flow<Int?>
}
