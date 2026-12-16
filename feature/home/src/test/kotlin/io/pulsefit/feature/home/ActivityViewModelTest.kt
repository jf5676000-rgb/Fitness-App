package io.pulsefit.feature.home

import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import io.pulsefit.common.EmptyReason
import io.pulsefit.common.LoadState
import io.pulsefit.domain.model.DailyMetrics
import io.pulsefit.domain.model.UserGoals
import io.pulsefit.domain.model.UserPreferences
import io.pulsefit.domain.model.Workout
import io.pulsefit.domain.model.WorkoutType
import io.pulsefit.domain.repository.GoalsRepository
import io.pulsefit.domain.repository.MetricsRepository
import io.pulsefit.domain.repository.PreferencesRepository
import io.pulsefit.domain.repository.WorkoutRepository
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ActivityViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val metrics: MetricsRepository = mockk()
    private val workouts: WorkoutRepository = mockk()
    private val preferences: PreferencesRepository = mockk()
    private val goals: GoalsRepository = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { preferences.observe() } returns flowOf(UserPreferences())
        every { goals.observeGoals() } returns flowOf(UserGoals())
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun metricsDay(steps: Int, calories: Int, minutes: Int, avgHr: Int?) = DailyMetrics(
        date = LocalDate.now(),
        steps = steps,
        distanceMeters = steps * 0.72,
        activeCalories = calories,
        activeMinutes = minutes,
        restingHeartRate = 52,
        avgHeartRate = avgHr,
        updatedAt = Instant.now(),
    )

    @Test
    fun `empty day with no sessions shows the empty state`() = runTest {
        every { metrics.observeLatestDays(7) } returns flowOf(emptyList())
        every { workouts.observeRecent(3) } returns flowOf(emptyList())

        val viewModel = ActivityViewModel(metrics, workouts, preferences, goals)
        viewModel.state.test {
            // stateIn emits Loading first, then the combined value.
            var state = awaitItem()
            while (state !is LoadState.Empty && state !is LoadState.Ready) state = awaitItem()
            assertTrue(state is LoadState.Empty)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a day with activity renders formatted values from the single source`() = runTest {
        every { metrics.observeLatestDays(7) } returns flowOf(listOf(metricsDay(11_324, 612, 48, 128)))
        every { workouts.observeRecent(3) } returns flowOf(
            listOf(
                Workout(
                    id = "w1",
                    type = WorkoutType.Run,
                    startTime = Instant.now().minusSeconds(3_600),
                    endTime = Instant.now(),
                    durationSeconds = 2_400,
                    movingSeconds = 2_320,
                    distanceMeters = 6_240.0,
                    calories = 480,
                    avgHeartRate = 148,
                    maxHeartRate = 172,
                    avgPaceSecPerKm = 382,
                    elevationGainMeters = 24.0,
                    routeId = null,
                ),
            ),
        )

        val viewModel = ActivityViewModel(metrics, workouts, preferences, goals)
        viewModel.state.test {
            var state = awaitItem()
            while (state !is LoadState.Ready) state = awaitItem()
            val ui = (state as LoadState.Ready).data
            assertEquals("48 min", ui.heroTime)
            assertEquals("612", ui.calories)
            assertEquals("8,2 km", ui.distance)
            assertEquals("128", ui.heartRate)
            assertEquals(1, ui.sessions.size)
            assertEquals(WorkoutType.Run, ui.sessions.first().type)
            assertEquals(null, ui.sessions.first().title)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
