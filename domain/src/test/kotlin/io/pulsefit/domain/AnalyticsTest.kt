package io.pulsefit.domain

import io.pulsefit.domain.analytics.Analytics
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.SleepSession
import io.pulsefit.domain.model.TrendDirection
import io.pulsefit.domain.model.UnitSystem
import io.pulsefit.domain.model.WorkoutType
import io.pulsefit.domain.tracking.TrackPoint
import io.pulsefit.domain.tracking.TrackerStatus
import io.pulsefit.domain.tracking.WorkoutTracker
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {

    private val fr = Locale.FRANCE
    private val en = Locale.UK

    @Test
    fun `french thousands use a thin no-break space`() {
        val formatted = Format.thousands(11324, fr)
        assertEquals("11\u202F324", formatted)
    }

    @Test
    fun `english thousands keep a comma`() {
        assertEquals("11,324", Format.thousands(11324, en))
    }

    @Test
    fun `distance switches unit below one kilometre`() {
        assertEquals("820 m", Format.distance(820.0, fr, UnitSystem.Metric))
        assertEquals("8,2 km", Format.distance(8_240.0, fr, UnitSystem.Metric))
        assertEquals("5.1 mi", Format.distance(8_240.0, en, UnitSystem.Imperial))
    }

    @Test
    fun `pace is minutes colon seconds per kilometre`() {
        assertEquals("6:22 /km", Format.pace(382, UnitSystem.Metric, fr))
        // 382 s/km converti en allure par mile, puis formate en minutes:secondes
        assertEquals("10:15 /mi", Format.pace(382, UnitSystem.Imperial, fr))
    }

    @Test
    fun `stopwatch is h mm ss`() {
        assertEquals("0:00:00", Format.stopwatch(0))
        assertEquals("1:02:03", Format.stopwatch(3723))
    }

    @Test
    fun `duration reads naturally in french`() {
        assertEquals("42 min", Format.duration(42, fr))
        assertEquals("1 h 12", Format.duration(72, fr))
        assertEquals("2 h", Format.duration(120, fr))
    }

    @Test
    fun `dates are relative for today and yesterday`() {
        val today = LocalDate.of(2026, 12, 5)
        assertEquals("Aujourd'hui", Format.relativeDate(today, today, fr))
        assertEquals("Hier", Format.relativeDate(today.minusDays(1), today, fr))
        assertEquals("03/12", Format.relativeDate(today.minusDays(2), today, fr))
    }

    @Test
    fun `units are lowercase and never uppercase CAL`() {
        val kcal = Format.calories(612, fr)
        assertTrue(kcal.endsWith(" kcal"))
        assertTrue(!kcal.contains("CAL"))
    }

    @Test
    fun `comparison always names its reference period`() {
        val comparison = Format.comparison(12, Analytics.referenceLabelForWeek())
        assertEquals(TrendDirection.Up, comparison.direction)
        assertEquals("vs semaine dernière", comparison.referenceLabel)
        assertEquals("+12 %", Format.percent(12))
        assertEquals("-8 %", Format.percent(-8))
    }
}

class AnalyticsTest {

    @Test
    fun `percent change handles a zero baseline`() {
        assertNull(Analytics.percentChange(120.0, 0.0))
        assertEquals(50, Analytics.percentChange(150.0, 100.0))
        assertEquals(-25, Analytics.percentChange(75.0, 100.0))
    }

    @Test
    fun `weekly goal percent is clamped and floored`() {
        assertEquals(0, Analytics.weeklyGoalPercent(0, 150))
        assertEquals(66, Analytics.weeklyGoalPercent(100, 150))
        assertEquals(100, Analytics.weeklyGoalPercent(400, 150))
        assertEquals(0, Analytics.weeklyGoalPercent(100, 0))
    }

    @Test
    fun `goal reached is derived from measurement`() {
        assertTrue(Analytics.isGoalReached(10_000, 10_000))
        assertTrue(!Analytics.isGoalReached(9_999, 10_000))
        assertTrue(!Analytics.isGoalReached(10, 0))
    }

    @Test
    fun `max heart rate defaults to 220 minus age`() {
        assertEquals(190, Analytics.defaultMaxHeartRate(30))
        assertEquals(200, Analytics.maxHeartRate(20, null))
        assertEquals(175, Analytics.maxHeartRate(20, 175))
        assertEquals(190, Analytics.maxHeartRate(null, null))
    }

    @Test
    fun `five zones are contiguous and ordered`() {
        val zones = Analytics.zones(190)
        assertEquals(5, zones.size)
        assertEquals(
            listOf("zone_rest", "zone_light", "zone_cardio", "zone_intense", "zone_max"),
            zones.map { it.labelResName },
        )
        zones.zipWithNext().forEach { (a, b) ->
            assertEquals(a.upperBpm, b.lowerBpm)
        }
        assertEquals(4, Analytics.zoneIndexOf(185, 190))
        assertEquals(0, Analytics.zoneIndexOf(80, 190))
        assertNull(Analytics.zoneIndexOf(null, 190))
    }

    @Test
    fun `zone minutes bucket samples`() {
        val samples = List(10) { 60 to 185 } + List(10) { 60 to 100 }
        val minutes = Analytics.zoneMinutes(samples, 190)
        assertEquals(10, minutes[4])
        assertEquals(10, minutes[1])
    }

    @Test
    fun `sleep quality is documented and bounded`() {
        val good = SleepSession(
            id = "a",
            startTime = Instant.parse("2026-12-04T22:30:00Z"),
            endTime = Instant.parse("2026-12-05T07:00:00Z"),
            awakeMinutes = 20,
            remMinutes = 110,
            lightMinutes = 250,
            deepMinutes = 95,
            awakenings = 1,
        )
        val score = Analytics.sleepQuality(good)
        assertTrue("score in range: $score", score in 0..100)
        assertTrue("a full, restorative night scores high: $score", score >= 80)

        val poor = good.copy(awakeMinutes = 120, remMinutes = 20, lightMinutes = 120, deepMinutes = 10, awakenings = 6)
        assertTrue(Analytics.sleepQuality(poor) < 60)

        val empty = good.copy(awakeMinutes = 0, remMinutes = 0, lightMinutes = 0, deepMinutes = 0)
        assertEquals(0, Analytics.sleepQuality(empty))
    }

    @Test
    fun `haversine measures a known distance`() {
        // Paris → Lyon ≈ 392 km
        val meters = Analytics.haversine(48.8566, 2.3522, 45.7640, 4.8357)
        assertTrue(meters in 390_000.0..395_000.0)
    }

    @Test
    fun `track smoothing removes standing jitter`() {
        val base = List(10) { 48.8566 + it * 0.0001 to 2.3522 + it * 0.0001 }
        val noisy = base + listOf(48.8566 to 2.3522)
        val smoothed = Analytics.smoothTrack(noisy)
        assertTrue(smoothed.isNotEmpty())
        assertTrue(smoothed.size <= noisy.size)
    }

    @Test
    fun `series bucketing keeps totals`() {
        val daily = (1..10).map { LocalDate.of(2026, 12, it) to 10f }
        val buckets = Analytics.bucketSeries(daily, 5, { "v$it" }) { it.toString() }
        assertEquals(5, buckets.size)
        assertEquals(100f, buckets.sumOf { it.value.toDouble() }.toFloat(), 0.01f)
    }

    @Test
    fun `calorie estimate is MET based and positive`() {
        assertTrue(Analytics.estimateCalories(WorkoutType.Run, 30) > Analytics.estimateCalories(WorkoutType.Walk, 30))
        assertEquals(0, Analytics.estimateCalories(WorkoutType.Run, 0))
    }
}

class TrackerTest {

    private val t0 = Instant.parse("2026-12-05T08:00:00Z")

    private fun newTracker(): WorkoutTracker =
        WorkoutTracker.newSession("session-1", WorkoutType.Run, t0).let { WorkoutTracker(it) }

    @Test
    fun `chrono advances only while running`() {
        val tracker = newTracker()
        val at30 = t0.plusSeconds(30)
        assertEquals(30, tracker.snapshot.elapsedSecondsAt(at30))
        tracker.pause(at30)
        assertEquals(30, tracker.snapshot.elapsedSecondsAt(at30.plusSeconds(60)))
        tracker.resume(at30.plusSeconds(60))
        assertEquals(60, tracker.snapshot.elapsedSecondsAt(at30.plusSeconds(90)))
    }

    @Test
    fun `paused segments never add distance`() {
        val tracker = newTracker()
        tracker.addPoint(TrackPoint(t0, 48.8566, 2.3522))
        tracker.addPoint(TrackPoint(t0.plusSeconds(2), 48.8576, 2.3532))
        val whileRunning = tracker.snapshot.distanceMeters
        assertTrue(whileRunning > 100.0)

        tracker.pause(t0.plusSeconds(3))
        tracker.addPoint(TrackPoint(t0.plusSeconds(4), 48.8676, 2.3632))
        assertEquals(whileRunning, tracker.snapshot.distanceMeters, 0.001)
    }

    @Test
    fun `tiny gps moves are ignored`() {
        val tracker = newTracker()
        tracker.addPoint(TrackPoint(t0, 48.8566, 2.3522))
        tracker.addPoint(TrackPoint(t0.plusMillis(500), 48.8566001, 2.3522001))
        assertEquals(0.0, tracker.snapshot.distanceMeters, 0.0001)
    }

    @Test
    fun `finish freezes the session`() {
        val tracker = newTracker()
        tracker.addPoint(TrackPoint(t0, 48.8566, 2.3522))
        tracker.finish(t0.plusSeconds(120))
        assertEquals(TrackerStatus.Finished, tracker.snapshot.status)
        tracker.addPoint(TrackPoint(t0.plusSeconds(130), 48.9, 2.4))
        assertEquals(1, tracker.snapshot.points.size)
    }

    @Test
    fun `restore after crash pauses and flags the session`() {
        val tracker = newTracker()
        tracker.addPoint(TrackPoint(t0, 48.8566, 2.3522))
        tracker.pause(t0.plusSeconds(20))
        tracker.resume(t0.plusSeconds(40))
        val persisted = tracker.snapshot
        val restored = WorkoutTracker.restoreAfterCrash(persisted)
        assertEquals(TrackerStatus.Paused, restored.snapshot.status)
        assertTrue(restored.snapshot.recoveredAfterCrash)
        assertEquals(persisted.accumulatedMillis, restored.snapshot.accumulatedMillis)
        assertEquals(1, restored.snapshot.points.size)
    }

    @Test
    fun `average and max heart rate come from samples`() {
        val tracker = newTracker()
        tracker.addHeartRate(t0, 120)
        tracker.addHeartRate(t0.plusSeconds(10), 160)
        assertEquals(140, tracker.snapshot.averageHeartRate)
        assertEquals(160, tracker.snapshot.maxHeartRate)
    }

    @Test
    fun `invalid heart rate samples are rejected`() {
        val tracker = newTracker()
        tracker.addHeartRate(t0, 0)
        tracker.addHeartRate(t0, 300)
        assertNull(tracker.snapshot.averageHeartRate)
    }
}
