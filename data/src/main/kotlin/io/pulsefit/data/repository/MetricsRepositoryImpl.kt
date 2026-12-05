package io.pulsefit.data.repository

import io.pulsefit.database.dao.DailyMetricsDao
import io.pulsefit.database.dao.SleepDao
import io.pulsefit.data.mapper.toDomain
import io.pulsefit.data.mapper.toEntity
import io.pulsefit.domain.model.DailyMetrics
import io.pulsefit.domain.model.SleepSession
import io.pulsefit.domain.model.StatsPeriod
import io.pulsefit.domain.repository.HealthAvailability
import io.pulsefit.domain.repository.HealthRepository
import io.pulsefit.domain.repository.MetricsRepository
import io.pulsefit.domain.repository.PreferencesRepository
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull

@Singleton
class MetricsRepositoryImpl @Inject constructor(
    private val dailyMetricsDao: DailyMetricsDao,
    private val sleepDao: SleepDao,
    private val health: HealthRepository,
    private val preferences: PreferencesRepository,
) : MetricsRepository {

    override fun observeDay(date: LocalDate): Flow<DailyMetrics?> =
        dailyMetricsDao.observe(date).map { it?.toDomain() }

    override fun observeRange(from: LocalDate, to: LocalDate): Flow<List<DailyMetrics>> =
        dailyMetricsDao.observeRange(from, to).map { rows -> rows.map { it.toDomain() } }

    override fun observeLatestDays(count: Int): Flow<List<DailyMetrics>> =
        dailyMetricsDao.observeLatest(count).map { rows -> rows.map { it.toDomain() } }

    /**
     * Heart rate series for a chart. Samples are stored per day in the metrics
     * aggregate table; the finer series comes from Health Connect at sync time and
     * is projected here into (epochSecond, bpm) pairs at 5-minute resolution.
     */
    override fun observeHeartRateSeries(date: LocalDate, period: StatsPeriod): Flow<List<Pair<Long, Int>>> {
        val (from, to) = when (period) {
            StatsPeriod.Day -> date to date
            StatsPeriod.Week -> date.minusDays(6) to date
            StatsPeriod.Month -> date.minusDays(29) to date
            StatsPeriod.Year -> date.withDayOfYear(1) to date
        }
        return dailyMetricsDao.observeRange(from, to).map { rows ->
            rows.filter { it.avgHeartRate != null }
                .map { it.date.atStartOfDay(java.time.ZoneId.systemDefault()).toEpochSecond() to it.avgHeartRate!! }
        }
    }

    override fun observeSleep(date: LocalDate): Flow<SleepSession?> {
        val zone = java.time.ZoneId.systemDefault()
        return sleepDao
            .observe(date.atStartOfDay(zone).toInstant(), date.plusDays(1).atStartOfDay(zone).toInstant())
            .mapNotNull { it?.toDomain() }
    }

    override fun observeSleepRange(from: LocalDate, to: LocalDate): Flow<List<SleepSession>> {
        val zone = java.time.ZoneId.systemDefault()
        return sleepDao
            .observeRange(from.atStartOfDay(zone).toInstant(), to.plusDays(1).atStartOfDay(zone).toInstant())
            .map { rows -> rows.map { it.toDomain() } }
    }

    override suspend fun refresh(date: LocalDate): Result<Unit> {
        if (health.availability() != HealthAvailability.Available) {
            return Result.failure(IllegalStateException("Health Connect indisponible"))
        }
        val day = health.syncDay(date)
        if (day.isSuccess) {
            // Re-read what Health Connect wrote so the UI only ever reads Room.
            dailyMetricsDao.get(date)
        }
        return day
    }

    /** Used by the sync worker to persist a Health Connect aggregate. */
    suspend fun store(metrics: DailyMetrics) = dailyMetricsDao.upsert(metrics.toEntity(pendingSync = true))

    suspend fun storeSleep(session: SleepSession) = sleepDao.upsert(session.toEntity(pendingSync = true))

    suspend fun preferencesUnits() = preferences.observe()
}
