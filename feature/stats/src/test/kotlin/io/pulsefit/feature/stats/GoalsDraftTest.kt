package io.pulsefit.feature.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The goals sheet validates before it can be saved; invalid input is explained. */
class GoalsDraftTest {

    @Test
    fun `valid values pass`() {
        val draft = GoalsDraft(weeklyMinutes = "150", dailySteps = "10000", dailyCalories = "600")
        assertTrue(draft.isValid)
        assertNull(draft.dailyStepsError)
    }

    @Test
    fun `empty values are rejected with a clear message`() {
        val draft = GoalsDraft(weeklyMinutes = "", dailySteps = "", dailyCalories = "")
        assertFalse(draft.isValid)
        assertNotNull(draft.weeklyMinutesError)
    }

    @Test
    fun `out of range values are rejected`() {
        val tooLow = GoalsDraft(weeklyMinutes = "10", dailySteps = "900", dailyCalories = "50")
        assertFalse(tooLow.isValid)
        assertEquals(GoalFieldError.OutOfRange(1_000, 50_000), tooLow.dailyStepsError)

        val tooHigh = GoalsDraft(weeklyMinutes = "5000", dailySteps = "100000", dailyCalories = "9000")
        assertFalse(tooHigh.isValid)
    }

    @Test
    fun `non numeric input is rejected`() {
        val draft = GoalsDraft(weeklyMinutes = "abc", dailySteps = "10 000", dailyCalories = "600")
        assertFalse(draft.isValid)
    }
}
