package io.pulsefit.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.common.LoadState
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.UserGoals
import io.pulsefit.domain.repository.GoalsRepository
import io.pulsefit.domain.repository.PreferencesRepository
import io.pulsefit.domain.usecase.GoalsProgress
import io.pulsefit.domain.usecase.ObserveGoalsProgressUseCase
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Which goal a row shows; its title and target sentence live in resources. */
enum class GoalKind { Minutes, Steps, Calories }

data class GoalRowUi(
    val id: GoalKind,
    val valueLabel: String,
    val targetValue: String,
    val reached: Boolean,
    val progress: Float,
)

data class GoalsUiState(
    val percent: Int,
    val ratioLabel: String,
    val rows: List<GoalRowUi>,
)

/** A draft of the three numeric goals, validated before it can be saved. */
data class GoalsDraft(
    val weeklyMinutes: String = "",
    val dailySteps: String = "",
    val dailyCalories: String = "",
) {
    val weeklyMinutesError: GoalFieldError?
        get() = validateInt(weeklyMinutes, MIN_MINUTES, MAX_MINUTES)
    val dailyStepsError: GoalFieldError?
        get() = validateInt(dailySteps, MIN_STEPS, MAX_STEPS)
    val dailyCaloriesError: GoalFieldError?
        get() = validateInt(dailyCalories, MIN_CALORIES, MAX_CALORIES)

    val isValid: Boolean
        get() = weeklyMinutesError == null && dailyStepsError == null && dailyCaloriesError == null

    private fun validateInt(value: String, min: Int, max: Int): GoalFieldError? {
        if (value.isBlank()) return GoalFieldError.Required
        val parsed = value.toIntOrNull() ?: return GoalFieldError.NotANumber
        return if (parsed !in min..max) GoalFieldError.OutOfRange(min, max) else null
    }

    companion object {
        const val MIN_MINUTES = 30
        const val MAX_MINUTES = 2_000
        const val MIN_STEPS = 1_000
        const val MAX_STEPS = 50_000
        const val MIN_CALORIES = 100
        const val MAX_CALORIES = 5_000
    }
}

/** Typed validation failure; the sheet turns it into a localised message. */
sealed interface GoalFieldError {
    data object Required : GoalFieldError
    data object NotANumber : GoalFieldError
    data class OutOfRange(val min: Int, val max: Int) : GoalFieldError
}

@HiltViewModel
class GoalsViewModel @Inject constructor(
    observeProgress: ObserveGoalsProgressUseCase,
    private val goals: GoalsRepository,
    preferences: PreferencesRepository,
) : ViewModel() {

    private val draft = MutableStateFlow(GoalsDraft())

    val state: StateFlow<LoadState<GoalsUiState>> = combine(
        observeProgress(LocalDate.now()),
        goals.observeGoals(),
        preferences.observe(),
    ) { progress, userGoals, prefs ->
        val locale = Format.localeFor(prefs.language)
        draft.value = GoalsDraft(
            weeklyMinutes = userGoals.weeklyActiveMinutes.toString(),
            dailySteps = userGoals.dailySteps.toString(),
            dailyCalories = userGoals.dailyCalories.toString(),
        )
        LoadState.Ready(progress.toUi(userGoals, locale))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    val draftState: StateFlow<GoalsDraft> = draft

    fun onDraftChange(newDraft: GoalsDraft) {
        draft.value = newDraft
    }

    fun save() {
        val current = draft.value
        if (!current.isValid) return
        viewModelScope.launch {
            goals.updateGoals(
                UserGoals(
                    weeklyActiveMinutes = current.weeklyMinutes.toInt(),
                    dailySteps = current.dailySteps.toInt(),
                    dailyCalories = current.dailyCalories.toInt(),
                    updatedAt = java.time.Instant.now(),
                ),
            )
        }
    }

    private fun GoalsProgress.toUi(goals: UserGoals, locale: Locale): GoalsUiState = GoalsUiState(
        percent = percent,
        ratioLabel = "${Format.thousands(weeklyMinutes, locale)} / ${Format.thousands(weeklyTarget, locale)} min",
        rows = listOf(
            GoalRowUi(
                id = GoalKind.Minutes,
                valueLabel = "${Format.thousands(weeklyMinutes, locale)} min",
                targetValue = Format.thousands(weeklyTarget, locale),
                reached = minutesReached,
                progress = if (weeklyTarget == 0) 0f else (weeklyMinutes.toFloat() / weeklyTarget).coerceIn(0f, 1f),
            ),
            GoalRowUi(
                id = GoalKind.Steps,
                valueLabel = Format.thousands(dailySteps, locale),
                targetValue = Format.thousands(dailyStepsTarget, locale),
                reached = stepsReached,
                progress = if (dailyStepsTarget == 0) 0f else (dailySteps.toFloat() / dailyStepsTarget).coerceIn(0f, 1f),
            ),
            GoalRowUi(
                id = GoalKind.Calories,
                valueLabel = "${Format.thousands(dailyCalories, locale)} kcal",
                targetValue = Format.thousands(dailyCaloriesTarget, locale),
                reached = caloriesReached,
                progress = if (dailyCaloriesTarget == 0) 0f else (dailyCalories.toFloat() / dailyCaloriesTarget).coerceIn(0f, 1f),
            ),
        ),
    )
}
