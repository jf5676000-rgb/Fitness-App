package io.pulsefit.data.repository

import io.pulsefit.database.dao.WorkoutDao
import io.pulsefit.database.dao.WorkoutPointDao
import io.pulsefit.data.mapper.toDomain
import io.pulsefit.data.mapper.toEntity
import io.pulsefit.domain.model.RoutePoint
import io.pulsefit.domain.model.Workout
import io.pulsefit.domain.model.WorkoutType
import io.pulsefit.domain.repository.WorkoutRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class WorkoutRepositoryImpl @Inject constructor(
    private val workoutDao: WorkoutDao,
    private val pointDao: WorkoutPointDao,
) : WorkoutRepository {

    override fun observeRecent(limit: Int): Flow<List<Workout>> =
        workoutDao.observeRecent(limit).map { rows -> rows.map { it.toDomain() } }

    override fun observeRange(from: LocalDate, to: LocalDate): Flow<List<Workout>> {
        val zone = ZoneId.systemDefault()
        val start = from.atStartOfDay(zone).toInstant()
        val end = to.plusDays(1).atStartOfDay(zone).toInstant()
        return workoutDao.observeRange(start, end).map { rows -> rows.map { it.toDomain() } }
    }

    override fun observeById(id: String): Flow<Workout?> =
        workoutDao.observeById(id).map { it?.toDomain() }

    override fun observeByType(type: WorkoutType?, query: String?): Flow<List<Workout>> =
        workoutDao.observeFiltered(type?.storageKey, query).map { rows -> rows.map { it.toDomain() } }

    override fun observeRoute(workoutId: String): Flow<List<RoutePoint>> =
        pointDao.observeForWorkout(workoutId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun upsert(workout: Workout): Result<Unit> = runCatching {
        workoutDao.upsert(workout.toEntity(updatedAt = Instant.now(), pendingSync = true))
    }

    override suspend fun delete(id: String): Result<Unit> = runCatching {
        workoutDao.softDelete(id, Instant.now())
    }

    override suspend fun pendingSyncCount(): Flow<Int> = workoutDao.observePendingCount()

    override suspend fun savePoints(points: List<RoutePoint>) {
        if (points.isEmpty()) return
        pointDao.insertAll(points.map { it.toEntity() })
    }

    suspend fun routeFor(workoutId: String): List<RoutePoint> = pointDao.forWorkout(workoutId).map { it.toDomain() }
}
