package io.pulsefit.domain.analytics

import io.pulsefit.domain.model.Comparison
import io.pulsefit.domain.model.HeartRateZone
import io.pulsefit.domain.model.PeriodRange
import io.pulsefit.domain.model.SeriesPoint
import io.pulsefit.domain.model.SleepSession
import io.pulsefit.domain.model.TrendDirection
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/**
 * Pure analytics: every number the UI shows is computed here and unit-tested.
 * No Android dependency, so it runs in plain JVM tests and is shared between the
 * data layer (aggregation) and the feature view models.
 */
object Analytics {

    // ------------------------------------------------------------- comparisons

    /**
     * Percentage change, returned as an Int so the UI never prints decimals.
     * Returns null when there is no baseline: the UI then shows "—" instead of
     * pretending a change happened.
     */
    fun percentChange(current: Double, previous: Double): Int? {
        if (previous <= 0.0) return null
        return (((current - previous) / previous) * 100).roundToInt()
    }

    fun comparison(current: Double, previous: Double, referenceLabel: String): Comparison {
        val pct = percentChange(current, previous)
        val direction = when {
            pct == null -> TrendDirection.Flat
            pct > 0 -> TrendDirection.Up
            pct < 0 -> TrendDirection.Down
            else -> TrendDirection.Flat
        }
        return Comparison(pct ?: 0, direction, referenceLabel)
    }

    fun weekRange(anyDay: LocalDate): PeriodRange {
        val monday = anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return PeriodRange(monday, monday.plusDays(6))
    }

    fun previousWeekRange(anyDay: LocalDate): PeriodRange {
        val current = weekRange(anyDay)
        return PeriodRange(current.start.minusWeeks(1), current.endInclusive.minusWeeks(1))
    }

    fun monthRange(anyDay: LocalDate): PeriodRange =
        PeriodRange(anyDay.withDayOfMonth(1), anyDay.withDayOfMonth(anyDay.lengthOfMonth()))

    fun yearRange(anyDay: LocalDate): PeriodRange =
        PeriodRange(anyDay.withDayOfYear(1), anyDay.withDayOfYear(anyDay.lengthOfYear()))

    /** Comparison label always names the reference period explicitly. */
    fun referenceLabelForWeek(): String = "vs semaine dernière"

    fun referenceLabelForMonth(): String = "vs mois dernier"

    fun referenceLabelForYear(): String = "vs année dernière"

    fun referenceLabelForDay(): String = "vs jour précédent"

    // ------------------------------------------------------------- goals

    /** Weekly goal completion, used by the Objectifs ring. 0..100, rounded down. */
    fun weeklyGoalPercent(activeMinutes: Int, target: Int): Int {
        if (target <= 0) return 0
        return ((activeMinutes.toDouble() / target) * 100).toInt().coerceIn(0, 100)
    }

    /**
     * Goal checkmarks are always derived, never stored: a goal is done when the
     * measured value reaches its target for the current period.
     */
    fun isGoalReached(value: Int, target: Int): Boolean = target > 0 && value >= target

    // ------------------------------------------------------------- heart rate

    /** Default max HR = 220 − age, overridable in settings (documented in ADR-006). */
    fun defaultMaxHeartRate(age: Int): Int = (220 - age).coerceIn(120, 220)

    fun maxHeartRate(age: Int?, override: Int?): Int =
        override ?: age?.let { defaultMaxHeartRate(it) } ?: 190

    /**
     * Five-zone model expressed in % of max HR:
     * Repos <50, Léger 50–60, Cardio 60–75, Intense 75–90, Max ≥90.
     */
    fun zones(maxHr: Int, minutesPerZone: List<Int> = emptyList()): List<HeartRateZone> {
        require(maxHr > 0) { "maxHr must be positive" }
        val bounds = listOf(
            Triple("zone_rest", 0f, 0.50f),
            Triple("zone_light", 0.50f, 0.60f),
            Triple("zone_cardio", 0.60f, 0.75f),
            Triple("zone_intense", 0.75f, 0.90f),
            Triple("zone_max", 0.90f, 1.20f),
        )
        return bounds.mapIndexed { index, (nameRes, lo, hi) ->
            HeartRateZone(
                index = index,
                labelResName = nameRes,
                lowerBpm = (maxHr * lo).roundToInt(),
                upperBpm = (maxHr * hi).roundToInt(),
                minutes = minutesPerZone.getOrElse(index) { 0 },
            )
        }
    }

    fun zoneIndexOf(bpm: Int?, maxHr: Int): Int? {
        if (bpm == null) return null
        return zones(maxHr).indexOfFirst { bpm < it.upperBpm }.takeIf { it >= 0 }
    }

    /** Buckets raw HR samples into zone minutes (samples are ~1/minute or denser). */
    fun zoneMinutes(samples: List<Pair<Int, Int>>, maxHr: Int): List<Int> {
        // Pair<secondsInZoneSample, bpm>; each sample contributes its own weight.
        val totals = IntArray(5)
        samples.forEach { (seconds, bpm) ->
            val idx = zoneIndexOf(bpm, maxHr) ?: return@forEach
            totals[idx] += seconds
        }
        return totals.map { (it / 60.0).roundToInt() }
    }

    // ------------------------------------------------------------- sleep

    /**
     * Sleep quality score (0..100), documented and tested:
     *  - 55 points: duration against an 8 h reference (linear, capped);
     *  - 30 points: share of restorative sleep (deep + REM) against a 45 % target;
     *  - 15 points: penalty for awakenings, −3 points each beyond the first.
     * This is deliberately simple and explainable in one line in the UI.
     */
    fun sleepQuality(session: SleepSession): Int {
        if (session.totalMinutes <= 0) return 0
        val durationPart = ((session.asleepMinutes / 480.0).coerceIn(0.0, 1.0) * 55).roundToInt()
        val restorative = (session.deepMinutes + session.remMinutes).toDouble() / session.asleepMinutes.coerceAtLeast(1)
        val restorativePart = ((restorative / 0.45).coerceIn(0.0, 1.0) * 30).roundToInt()
        val awakePenalty = (session.awakenings.coerceAtLeast(0) * 3).coerceAtMost(15)
        val awakenPart = 15 - awakePenalty
        return (durationPart + restorativePart + awakenPart).coerceIn(0, 100)
    }

    /**
     * Structured facts behind [sleepQuality]. The sentence itself is assembled from
     * string resources in the UI, so this stays language-free and unit-testable.
     */
    fun sleepQualityFacts(session: SleepSession): SleepQualityFacts = SleepQualityFacts(
        asleepMinutes = session.asleepMinutes,
        deepShare = if (session.asleepMinutes == 0) 0f else session.deepMinutes.toFloat() / session.asleepMinutes,
        remShare = if (session.asleepMinutes == 0) 0f else session.remMinutes.toFloat() / session.asleepMinutes,
        awakenings = session.awakenings,
    )

    // ------------------------------------------------------------- aggregates

    /** Inputs of the documented sleep-quality explanation, already computed. */
    data class SleepQualityFacts(
        val asleepMinutes: Int,
        val deepShare: Float,
        val remShare: Float,
        val awakenings: Int,
    )

    /** Aggregates daily series into buckets (week: 7 days, month: weeks, year: months). */
    fun bucketSeries(
        daily: List<Pair<LocalDate, Float>>,
        buckets: Int,
        labels: (Int) -> String,
        formatValue: (Float) -> String,
    ): List<SeriesPoint> {
        if (daily.isEmpty() || buckets <= 0) return emptyList()
        val sorted = daily.sortedBy { it.first }
        val chunk = (sorted.size + buckets - 1) / buckets
        if (chunk <= 0) return emptyList()
        return sorted.chunked(chunk).mapIndexed { index, group ->
            val sum = group.sumOf { it.second.toDouble() }.toFloat()
            SeriesPoint(label = labels(index), value = sum, valueLabel = formatValue(sum))
        }
    }

    /** Active minutes are capped at 1440 per day to keep aggregates sane. */
    fun safeActiveMinutes(minutes: Int): Int = minutes.coerceIn(0, 1440)

    /** Distance from a list of geographic points (haversine, metres). */
    fun distanceMeters(points: List<Pair<Double, Double>>): Double {
        if (points.size < 2) return 0.0
        var total = 0.0
        for (i in 0 until points.lastIndex) {
            val (lat1, lon1) = points[i]
            val (lat2, lon2) = points[i + 1]
            total += haversine(lat1, lon1, lat2, lon2)
        }
        return total
    }

    private const val EARTH_RADIUS_M = 6_371_000.0

    fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
        return EARTH_RADIUS_M * 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    }

    /**
     * GPS smoothing for the recorded track: a moving average over 5 samples plus a
     * minimum-movement filter (2 m) to avoid drift while standing still.
     */
    fun smoothTrack(points: List<Pair<Double, Double>>, window: Int = 5, minMoveMeters: Double = 2.0): List<Pair<Double, Double>> {
        if (points.size < 3) return points
        val averaged = points.mapIndexed { index, _ ->
            val from = (index - window / 2).coerceAtLeast(0)
            val to = (index + window / 2).coerceAtMost(points.lastIndex)
            val slice = points.subList(from, to + 1)
            slice.map { it.first }.average() to slice.map { it.second }.average()
        }
        val result = mutableListOf(averaged.first())
        averaged.drop(1).forEach { candidate ->
            val last = result.last()
            if (haversine(last.first, last.second, candidate.first, candidate.second) >= minMoveMeters) {
                result += candidate
            }
        }
        return result
    }

    /** Calories estimate when Health Connect has no value (MET based, documented). */
    fun estimateCalories(type: io.pulsefit.domain.model.WorkoutType, minutes: Int, weightKg: Double = 72.0): Int {
        val met = when (type) {
            io.pulsefit.domain.model.WorkoutType.Run -> 9.8
            io.pulsefit.domain.model.WorkoutType.Ride -> 7.5
            io.pulsefit.domain.model.WorkoutType.Hike -> 6.0
            io.pulsefit.domain.model.WorkoutType.Walk -> 3.8
            io.pulsefit.domain.model.WorkoutType.Other -> 4.0
        }
        return (met * weightKg * (minutes / 60.0)).roundToInt()
    }
}
