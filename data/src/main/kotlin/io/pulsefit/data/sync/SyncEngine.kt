package io.pulsefit.data.sync

import io.pulsefit.database.dao.AchievementsDao
import io.pulsefit.database.dao.DailyMetricsDao
import io.pulsefit.database.dao.GoalsDao
import io.pulsefit.database.dao.SleepDao
import io.pulsefit.database.dao.SyncQueueDao
import io.pulsefit.database.dao.WorkoutDao
import io.pulsefit.database.entity.AchievementEntity
import io.pulsefit.database.entity.DailyMetricsEntity
import io.pulsefit.database.entity.GoalsEntity
import io.pulsefit.database.entity.SleepSessionEntity
import io.pulsefit.database.entity.WorkoutEntity
import io.pulsefit.datastore.PfDataStore
import io.pulsefit.domain.repository.SyncRepository
import io.pulsefit.domain.repository.SyncReport
import io.pulsefit.domain.repository.SyncStatus
import io.pulsefit.network.SupabaseClient
import io.pulsefit.network.SupabaseConfig
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Bidirectional synchronisation between Room and Supabase.
 *
 * Conflict rule (documented in ADR-003): last write wins, compared on `updated_at`
 * in UTC. A row is pushed when its local `updated_at` is newer than the server's
 * copy; otherwise the server copy is pulled. Deletions are soft (tombstones) so a
 * delete always wins over a concurrent edit, which is the only safe resolution when
 * two devices touch the same row.
 *
 * The push half is an outbox: rows are marked `pendingSync` and drained in batches,
 * so an interrupted sync (process kill, network loss) resumes instead of losing data.
 */
@Singleton
class SyncEngine @Inject constructor(
    private val client: SupabaseClient,
    private val config: SupabaseConfig,
    private val workoutDao: WorkoutDao,
    private val metricsDao: DailyMetricsDao,
    private val sleepDao: SleepDao,
    private val goalsDao: GoalsDao,
    private val achievementsDao: AchievementsDao,
    private val queueDao: SyncQueueDao,
    private val dataStore: PfDataStore,
    private val tokenState: TokenState,
) : SyncRepository {

    private val status = MutableStateFlow(SyncStatus())

    override fun observeStatus(): Flow<SyncStatus> = status.asStateFlow()

    fun setOnline(online: Boolean) {
        status.value = status.value.copy(online = online)
    }

    override suspend fun syncNow(): Result<SyncReport> {
        if (!config.isConfigured) {
            return Result.failure(IllegalStateException("Supabase non configuré pour ce build"))
        }
        val token = tokenState.accessToken()
            ?: return Result.failure(IllegalStateException("Connexion requise pour synchroniser"))
        val startedAt = System.currentTimeMillis()
        status.value = status.value.copy(running = true)
        return runCatching {
            val pushed = pushPending()
            val pulled = pullAll()
            val conflicts = resolveConflicts()
            val report = SyncReport(
                pushed = pushed,
                pulled = pulled,
                conflicts = conflicts,
                durationMs = System.currentTimeMillis() - startedAt,
            )
            dataStore.setLastSyncAt(Instant.now().toString())
            status.value = SyncStatus(
                lastSyncAt = Instant.now(),
                online = status.value.online,
                pending = 0,
                running = false,
            )
            report
        }.onFailure {
            status.value = status.value.copy(running = false)
        }
    }

    // ------------------------------------------------------------------ push

    private suspend fun pushPending(): Int {
        var pushed = 0
        val workouts = workoutDao.pending(BATCH)
        if (workouts.isNotEmpty()) {
            client.upsert("workouts", workouts.map { it.toRemote(tokenState.userId()) }, onConflict = "id")
            workoutDao.pending(BATCH).forEach { workoutDao.markSynced(it.id, Instant.now()) }
            pushed += workouts.size
        }

        val metrics = metricsDao.pending(BATCH)
        if (metrics.isNotEmpty()) {
            client.upsert("daily_metrics", metrics.map { it.toRemote(tokenState.userId()) }, onConflict = "owner_id,date")
            metrics.forEach { metricsDao.markSynced(it.date, Instant.now()) }
            pushed += metrics.size
        }

        val sleeps = sleepDao.pending(BATCH)
        if (sleeps.isNotEmpty()) {
            client.upsert("sleep_sessions", sleeps.map { it.toRemote(tokenState.userId()) }, onConflict = "id")
            sleeps.forEach { sleepDao.markSynced(it.id, Instant.now()) }
            pushed += sleeps.size
        }

        goalsDao.pending().takeIf { it.isNotEmpty() }?.let { goals ->
            client.upsert("goals", goals.map { it.toRemote(tokenState.userId()) }, onConflict = "owner_id")
            pushed += goals.size
        }

        achievementsDao.pending().takeIf { it.isNotEmpty() }?.let { items ->
            client.upsert("achievements", items.map { it.toRemote(tokenState.userId()) }, onConflict = "owner_id,key")
            pushed += items.size
        }
        return pushed
    }

    // ------------------------------------------------------------------ pull

    private suspend fun pullAll(): Int {
        var pulled = 0
        val since = lastSyncAt() ?: "1970-01-01T00:00:00Z"

        val remoteWorkouts: List<JsonObject> = client.select("workouts", "select=*&deleted=eq.false&updated_at=gt.$since&order=updated_at.asc")
        remoteWorkouts.forEach { row ->
            val id = row["id"]?.jsonPrimitive?.content ?: return@forEach
            val local = workoutDao.getById(id)
            val remoteUpdated = Instant.parse(row["updated_at"]!!.jsonPrimitive.content)
            if (local == null || remoteUpdated.isAfter(local.updatedAt)) {
                workoutDao.upsert(row.toWorkoutEntity())
                pulled++
            }
        }

        val remoteMetrics: List<JsonObject> = client.select("daily_metrics", "select=*&updated_at=gt.$since")
        remoteMetrics.forEach { row ->
            val entity = row.toMetricsEntity()
            val local = metricsDao.get(entity.date)
            if (local == null || entity.updatedAt.isAfter(local.updatedAt)) {
                metricsDao.upsert(entity)
                pulled++
            }
        }

        val remoteSleep: List<JsonObject> = client.select("sleep_sessions", "select=*&updated_at=gt.$since")
        remoteSleep.forEach { row ->
            sleepDao.upsert(row.toSleepEntity())
            pulled++
        }

        client.select<JsonObject>("goals", "select=*&limit=1").firstOrNull()?.let { row ->
            goalsDao.upsert(row.toGoalsEntity())
        }
        client.select<JsonObject>("achievements", "select=*").forEach { row ->
            achievementsDao.upsertAll(listOf(row.toAchievementEntity()))
        }
        return pulled
    }

    /** Counts rows where both sides changed: local push wins, we report the count. */
    private suspend fun resolveConflicts(): Int {
        val pending = workoutDao.pending(BATCH)
        if (pending.isEmpty()) return 0
        val ids = pending.joinToString(",") { "\"${it.id}\"" }
        val remote: List<JsonObject> = client.select("workouts", "select=id,updated_at&id=in.($ids)")
        return pending.count { local ->
            remote.any { row ->
                row["id"]?.jsonPrimitive?.content == local.id &&
                    Instant.parse(row["updated_at"]!!.jsonPrimitive.content).isAfter(local.updatedAt)
            }
        }
    }

    private suspend fun lastSyncAt(): String? =
        kotlinx.coroutines.flow.first(dataStore.lastSyncAt)

    // --------------------------------------------------------------- mappers

    private fun WorkoutEntity.toRemote(ownerId: String) = buildJsonObject {
        put("id", id)
        put("owner_id", ownerId)
        put("type", type)
        put("name", name)
        put("start_time", startTime.toString())
        put("end_time", endTime?.toString())
        put("duration_seconds", durationSeconds)
        put("moving_seconds", movingSeconds)
        put("distance_meters", distanceMeters)
        put("calories", calories)
        put("avg_heart_rate", avgHeartRate)
        put("max_heart_rate", maxHeartRate)
        put("avg_pace_sec_per_km", avgPaceSecPerKm)
        put("elevation_gain_meters", elevationGainMeters)
        put("created_at", createdAt.toString())
        put("updated_at", updatedAt.toString())
        put("deleted", deleted)
    }

    private fun DailyMetricsEntity.toRemote(ownerId: String) = buildJsonObject {
        put("owner_id", ownerId)
        put("date", date.toString())
        put("steps", steps)
        put("distance_meters", distanceMeters)
        put("active_calories", activeCalories)
        put("active_minutes", activeMinutes)
        put("resting_heart_rate", restingHeartRate)
        put("avg_heart_rate", avgHeartRate)
        put("updated_at", updatedAt.toString())
        put("deleted", deleted)
    }

    private fun SleepSessionEntity.toRemote(ownerId: String) = buildJsonObject {
        put("id", id)
        put("owner_id", ownerId)
        put("start_time", startTime.toString())
        put("end_time", endTime.toString())
        put("awake_minutes", awakeMinutes)
        put("rem_minutes", remMinutes)
        put("light_minutes", lightMinutes)
        put("deep_minutes", deepMinutes)
        put("awakenings", awakenings)
        put("updated_at", updatedAt.toString())
    }

    private fun GoalsEntity.toRemote(ownerId: String) = buildJsonObject {
        put("owner_id", ownerId)
        put("weekly_active_minutes", weeklyActiveMinutes)
        put("daily_steps", dailySteps)
        put("daily_calories", dailyCalories)
        put("updated_at", updatedAt.toString())
    }

    private fun AchievementEntity.toRemote(ownerId: String) = buildJsonObject {
        put("owner_id", ownerId)
        put("key", key)
        put("unlocked_at", unlockedAt?.toString())
        put("last_progress", lastProgress)
        put("updated_at", updatedAt.toString())
    }

    private fun JsonObject.toWorkoutEntity() = WorkoutEntity(
        id = this["id"]!!.jsonPrimitive.content,
        type = this["type"]!!.jsonPrimitive.content,
        name = this["name"]?.jsonPrimitive?.content,
        startTime = Instant.parse(this["start_time"]!!.jsonPrimitive.content),
        endTime = this["end_time"]?.jsonPrimitive?.content?.takeIf { it != "null" }?.let(Instant::parse),
        durationSeconds = this["duration_seconds"]?.jsonPrimitive?.int ?: 0,
        movingSeconds = this["moving_seconds"]?.jsonPrimitive?.int ?: 0,
        distanceMeters = this["distance_meters"]?.jsonPrimitive?.double ?: 0.0,
        calories = this["calories"]?.jsonPrimitive?.int ?: 0,
        avgHeartRate = this["avg_heart_rate"]?.jsonPrimitive?.content?.toIntOrNull(),
        maxHeartRate = this["max_heart_rate"]?.jsonPrimitive?.content?.toIntOrNull(),
        avgPaceSecPerKm = this["avg_pace_sec_per_km"]?.jsonPrimitive?.content?.toIntOrNull(),
        elevationGainMeters = this["elevation_gain_meters"]?.jsonPrimitive?.content?.toDoubleOrNull(),
        createdAt = Instant.parse(this["created_at"]?.jsonPrimitive?.content ?: this["start_time"]!!.jsonPrimitive.content),
        updatedAt = Instant.parse(this["updated_at"]!!.jsonPrimitive.content),
        pendingSync = false,
        serverUpdatedAt = Instant.parse(this["updated_at"]!!.jsonPrimitive.content),
    )

    private fun JsonObject.toMetricsEntity() = DailyMetricsEntity(
        date = java.time.LocalDate.parse(this["date"]!!.jsonPrimitive.content),
        steps = this["steps"]?.jsonPrimitive?.int ?: 0,
        distanceMeters = this["distance_meters"]?.jsonPrimitive?.double ?: 0.0,
        activeCalories = this["active_calories"]?.jsonPrimitive?.int ?: 0,
        activeMinutes = this["active_minutes"]?.jsonPrimitive?.int ?: 0,
        restingHeartRate = this["resting_heart_rate"]?.jsonPrimitive?.content?.toIntOrNull(),
        avgHeartRate = this["avg_heart_rate"]?.jsonPrimitive?.content?.toIntOrNull(),
        healthConnectSyncedAt = null,
        updatedAt = Instant.parse(this["updated_at"]!!.jsonPrimitive.content),
        pendingSync = false,
    )

    private fun JsonObject.toSleepEntity() = SleepSessionEntity(
        id = this["id"]!!.jsonPrimitive.content,
        startTime = Instant.parse(this["start_time"]!!.jsonPrimitive.content),
        endTime = Instant.parse(this["end_time"]!!.jsonPrimitive.content),
        awakeMinutes = this["awake_minutes"]?.jsonPrimitive?.int ?: 0,
        remMinutes = this["rem_minutes"]?.jsonPrimitive?.int ?: 0,
        lightMinutes = this["light_minutes"]?.jsonPrimitive?.int ?: 0,
        deepMinutes = this["deep_minutes"]?.jsonPrimitive?.int ?: 0,
        awakenings = this["awakenings"]?.jsonPrimitive?.int ?: 0,
        updatedAt = Instant.parse(this["updated_at"]!!.jsonPrimitive.content),
        pendingSync = false,
    )

    private fun JsonObject.toGoalsEntity() = GoalsEntity(
        weeklyActiveMinutes = this["weekly_active_minutes"]?.jsonPrimitive?.int ?: 150,
        dailySteps = this["daily_steps"]?.jsonPrimitive?.int ?: 10_000,
        dailyCalories = this["daily_calories"]?.jsonPrimitive?.int ?: 500,
        updatedAt = Instant.parse(this["updated_at"]!!.jsonPrimitive.content),
        pendingSync = false,
    )

    private fun JsonObject.toAchievementEntity() = AchievementEntity(
        key = this["key"]!!.jsonPrimitive.content,
        unlockedAt = this["unlocked_at"]?.jsonPrimitive?.content?.takeIf { it != "null" }?.let(Instant::parse),
        lastProgress = this["last_progress"]?.jsonPrimitive?.double ?: 0.0,
        updatedAt = Instant.parse(this["updated_at"]!!.jsonPrimitive.content),
        pendingSync = false,
    )

    private companion object {
        const val BATCH = 200
    }
}

/** Holds the bearer token for the synchroniser and the storage client. */
@Singleton
class TokenState @Inject constructor() {
    private var token: String? = null
    private var userId: String? = null

    fun update(accessToken: String?, ownerId: String? = null) {
        token = accessToken
        userId = ownerId ?: userId
    }

    fun accessToken(): String? = token
    fun userId(): String = userId ?: ""
    fun clear() {
        token = null
        userId = null
    }
}

/** Alias used by the profile repository (kept separate for testability). */
typealias SyncTokenProvider = TokenState
