package io.pulsefit.data

import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.pulsefit.data.repository.WorkoutRepositoryImpl
import io.pulsefit.data.repository.isValidEmail
import io.pulsefit.database.dao.WorkoutDao
import io.pulsefit.database.dao.WorkoutPointDao
import io.pulsefit.database.entity.WorkoutEntity
import io.pulsefit.domain.model.Workout
import io.pulsefit.domain.model.WorkoutType
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Repository behaviour that the screens rely on:
 *  - the list order and the "recent" limit come straight from Room queries,
 *  - a delete is a soft delete (tombstone) so it can be synchronised,
 *  - entities and domain models map without losing information.
 */
class WorkoutRepositoryTest {

    private val dao: WorkoutDao = mockk(relaxed = true)
    private val pointDao: WorkoutPointDao = mockk(relaxed = true)
    private val repository = WorkoutRepositoryImpl(dao, pointDao)

    private val entity = WorkoutEntity(
        id = "w-1",
        type = "run",
        name = null,
        startTime = Instant.parse("2026-12-05T07:30:00Z"),
        endTime = Instant.parse("2026-12-05T08:10:00Z"),
        durationSeconds = 2400,
        movingSeconds = 2320,
        distanceMeters = 6_240.0,
        calories = 480,
        avgHeartRate = 148,
        maxHeartRate = 172,
        avgPaceSecPerKm = 382,
        elevationGainMeters = 42.0,
        createdAt = Instant.parse("2026-12-05T08:10:00Z"),
        updatedAt = Instant.parse("2026-12-05T08:10:00Z"),
    )

    @Test
    fun `observeRecent maps entities to the domain model`() = runTest {
        every { dao.observeRecent(3) } returns flowOf(listOf(entity))

        repository.observeRecent(3).test {
            val items = awaitItem()
            assertEquals(1, items.size)
            val workout = items.first()
            assertEquals(WorkoutType.Run, workout.type)
            assertEquals(6_240.0, workout.distanceMeters, 0.001)
            assertEquals(382, workout.avgPaceSecPerKm)
            assertEquals(LocalDate.of(2026, 12, 5), workout.localDate)
            awaitComplete()
        }
    }

    @Test
    fun `delete is a soft delete so the tombstone can be synced`() = runTest {
        coEvery { dao.softDelete(any(), any()) } returns Unit
        val result = repository.delete("w-1")
        assertTrue(result.isSuccess)
        coVerify { dao.softDelete(eq("w-1"), any()) }
    }

    @Test
    fun `upsert always marks the row as pending sync`() = runTest {
        val captured = slot<WorkoutEntity>()
        coEvery { dao.upsert(capture(captured)) } returns Unit
        val workout = Workout(
            id = "w-2",
            type = WorkoutType.Ride,
            startTime = Instant.parse("2026-12-04T10:00:00Z"),
            endTime = Instant.parse("2026-12-04T11:00:00Z"),
            durationSeconds = 3600,
            movingSeconds = 3500,
            distanceMeters = 24_000.0,
            calories = 600,
            avgHeartRate = 132,
            maxHeartRate = 160,
            avgPaceSecPerKm = null,
            elevationGainMeters = 180.0,
            routeId = null,
        )
        repository.upsert(workout)

        assertTrue(captured.captured.pendingSync)
        assertEquals("ride", captured.captured.type)
        assertEquals(24_000.0, captured.captured.distanceMeters, 0.001)
    }

    @Test
    fun `saving points ignores an empty batch`() = runTest {
        repository.savePoints(emptyList())
        coVerify(exactly = 0) { pointDao.insertAll(any()) }
    }
}

class ValidationTest {

    @Test
    fun `email validation rejects malformed addresses`() {
        assertTrue("camille@pulsefit.app".isValidEmail())
        assertTrue("camille.roux+test@mail.co".isValidEmail())
        assertFalse("camille".isValidEmail())
        assertFalse("camille@".isValidEmail())
        assertFalse("camille@pulsefit".isValidEmail())
        assertFalse("".isValidEmail())
    }
}
