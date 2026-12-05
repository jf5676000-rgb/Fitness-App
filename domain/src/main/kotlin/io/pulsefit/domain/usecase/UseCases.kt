package io.pulsefit.domain.usecase

import io.pulsefit.domain.analytics.Analytics
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.AchievementProgress
import io.pulsefit.domain.model.Comparison
import io.pulsefit.domain.model.DailyMetrics
import io.pulsefit.domain.model.SeriesPoint
import io.pulsefit.domain.model.StatsPeriod
import io.pulsefit.domain.model.Workout
import io.pulsefit.domain.repository.AchievementsRepository
import io.pulsefit.domain.repository.GoalsRepository
import io.pulsefit.domain.repository.MetricsRepository
import io.pulsefit.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Read models shared by several screens so that the same metric can never show
 * two different values in two places: every screen derives its numbers from these
 * use cases, which read the same Room flows.
 */
data class DaySnapshot(
    val date: LocalDate,
    val steps: Int,
    val stepGoal: Int,
    val stepProgress: Float,
    val calories: Int,
    val distanceMeters: Double,
    val activeMinutes: Int,
    val avgHeartRate: Int?,
    val restingHeartRate: Int?,
    val caloriesComparison: Comparison,
    val stepsComparison: Comparison,
    val distanceComparison: Comparison,
    val heartRateComparison: Comparison,
)

class ObserveDaySnapshotUseCase @Inject constructor(
    private val metrics: MetricsRepository,
    private val goals: GoalsRepository,
) {
    operator fun invoke(date: LocalDate, locale: Locale, stepGoal: Int): Flow<DaySnapshot> {
        val today = date
        val yesterday = date.minusDays(1)
        return combine(
            metrics.observeDay(today),
            metrics.observeDay(yesterday),
            goals.observeGoals(),
        ) { current, previous, userGoals ->
            val c = current ?: DailyMetrics(today, 0, 0.0, 0, 0, null, null, java.time.Instant.EPOCH)
            val p = previous ?: DailyMetrics(yesterday, 0, 0.0, 0, 0, null, null, java.time.Instant.EPOCH)
            val goal = if (stepGoal > 0) stepGoal else userGoals.dailySteps
            DaySnapshot(
                date = today,
                steps = c.steps,
                stepGoal = goal,
                stepProgress = if (goal == 0) 0f else (c.steps.toFloat() / goal).coerceIn(0f, 1f),
                calories = c.activeCalories,
                distanceMeters = c.distanceMeters,
                activeMinutes = c.activeMinutes,
                avgHeartRate = c.avgHeartRate,
                restingHeartRate = c.restingHeartRate,
                caloriesComparison = Analytics.comparison(
                    c.activeCalories.toDouble(),
                    p.activeCalories.toDouble(),
                    Analytics.referenceLabelForDay(),
                ),
                stepsComparison = Analytics.comparison(
                    c.steps.toDouble(),
                    p.steps.toDouble(),
                    Analytics.referenceLabelForDay(),
                ),
                distanceComparison = Analytics.comparison(
                    c.distanceMeters,
                    p.distanceMeters,
                    Analytics.referenceLabelForDay(),
                ),
                heartRateComparison = Analytics.comparison(
                    (c.avgHeartRate ?: 0).toDouble(),
                    (p.avgHeartRate ?: 0).toDouble(),
                    Analytics.referenceLabelForDay(),
                ),
            )
        }
    }
}

data class PeriodSeries(
    val points: List<SeriesPoint>,
    val total: Float,
    val average: Float,
)

/** Builds the histogram series for Détails/Fréquence cardiaque for a given period. */
class ObservePeriodSeriesUseCase @Inject constructor(
    private val metrics: MetricsRepository,
) {
    operator fun invoke(
        anchor: LocalDate,
        period: StatsPeriod,
        locale: Locale,
        value: (DailyMetrics) -> Float,
        labelFormatter: (LocalDate) -> String,
        valueFormatter: (Float) -> String,
    ): Flow<PeriodSeries> {
        val range = rangeOf(anchor, period)
        return metrics.observeRange(range.first, range.second).map { days ->
            val byDate = days.associateBy { it.date }
            val points = buildList {
                var cursor = range.first
                while (!cursor.isAfter(range.second)) {
                    val value = byDate[cursor]?.let(value) ?: 0f
                    add(SeriesPoint(labelFormatter(cursor), value, valueFormatter(value)))
                    cursor = cursor.plusDays(1)
                }
            }
            PeriodSeries(
                points = points,
                total = points.sumOf { it.value.toDouble() }.toFloat(),
                average = if (points.isEmpty()) 0f else points.sumOf { it.value.toDouble() }.toFloat() / points.size,
            )
        }
    }

    fun rangeOf(anchor: LocalDate, period: StatsPeriod): Pair<LocalDate, LocalDate> = when (period) {
        StatsPeriod.Day -> anchor to anchor
        StatsPeriod.Week -> Analytics.weekRange(anchor).let { it.start to it.endInclusive }
        StatsPeriod.Month -> Analytics.monthRange(anchor).let { it.start to it.endInclusive }
        StatsPeriod.Year -> Analytics.yearRange(anchor).let { it.start to it.endInclusive }
    }
}

data class GoalsProgress(
    val weeklyMinutes: Int,
    val weeklyTarget: Int,
    val percent: Int,
    val dailySteps: Int,
    val dailyStepsTarget: Int,
    val dailyCalories: Int,
    val dailyCaloriesTarget: Int,
    val minutesReached: Boolean,
    val stepsReached: Boolean,
    val caloriesReached: Boolean,
)

class ObserveGoalsProgressUseCase @Inject constructor(
    private val metrics: MetricsRepository,
    private val goals: GoalsRepository,
) {
    operator fun invoke(today: LocalDate): Flow<GoalsProgress> {
        val week = Analytics.weekRange(today)
        return combine(
            metrics.observeRange(week.start, week.endInclusive),
            metrics.observeDay(today),
            goals.observeGoals(),
        ) { weekDays, todayMetrics, userGoals ->
            val minutes = weekDays.sumOf { it.activeMinutes }
            val steps = todayMetrics?.steps ?: 0
            val calories = todayMetrics?.activeCalories ?: 0
            GoalsProgress(
                weeklyMinutes = minutes,
                weeklyTarget = userGoals.weeklyActiveMinutes,
                percent = Analytics.weeklyGoalPercent(minutes, userGoals.weeklyActiveMinutes),
                dailySteps = steps,
                dailyStepsTarget = userGoals.dailySteps,
                dailyCalories = calories,
                dailyCaloriesTarget = userGoals.dailyCalories,
                minutesReached = Analytics.isGoalReached(minutes, userGoals.weeklyActiveMinutes),
                stepsReached = Analytics.isGoalReached(steps, userGoals.dailySteps),
                caloriesReached = Analytics.isGoalReached(calories, userGoals.dailyCalories),
            )
        }
    }
}

data class AchievementsSummary(
    val items: List<AchievementProgress>,
    val unlocked: Int,
    val total: Int,
)

class ObserveAchievementsUseCase @Inject constructor(
    private val repository: AchievementsRepository,
) {
    operator fun invoke(): Flow<AchievementsSummary> = repository.observeProgress().map { items ->
        AchievementsSummary(items, items.count { it.unlocked }, items.size)
    }
}

class ObserveRecentWorkoutsUseCase @Inject constructor(
    private val workouts: WorkoutRepository,
) {
    operator fun invoke(limit: Int) = workouts.observeRecent(limit)
}

/** Formats a metric for the UI, keeping locale handling in one place. */
class FormatMetricUseCase @Inject constructor() {
    fun steps(count: Int, locale: Locale) = Format.steps(count, locale)
    fun distance(meters: Double, locale: Locale, imperial: Boolean) =
        Format.distance(meters, locale, if (imperial) io.pulsefit.domain.model.UnitSystem.Imperial else io.pulsefit.domain.model.UnitSystem.Metric)
    fun pace(secPerKm: Int?, imperial: Boolean, locale: Locale) =
        Format.pace(secPerKm, if (imperial) io.pulsefit.domain.model.UnitSystem.Imperial else io.pulsefit.domain.model.UnitSystem.Metric, locale)
    fun percent(value: Int?) = value?.let { Format.percent(it) } ?: "—"
    fun duration(minutes: Int, locale: Locale) = Format.duration(minutes, locale)
    fun average(values: List<Int>): Int? =
        if (values.isEmpty()) null else values.average().roundToInt()
}
