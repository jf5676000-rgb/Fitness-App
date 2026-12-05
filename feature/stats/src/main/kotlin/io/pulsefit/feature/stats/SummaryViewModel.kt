package io.pulsefit.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.common.EmptyReason
import io.pulsefit.common.LoadState
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.Comparison
import io.pulsefit.domain.model.TrendDirection
import io.pulsefit.domain.model.UnitSystem
import io.pulsefit.domain.repository.GoalsRepository
import io.pulsefit.domain.usecase.ObserveDaySnapshotUseCase
import io.pulsefit.domain.repository.PreferencesRepository
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Which datum a tile shows; the label is resolved from resources in the UI. */
enum class TileKind { Calories, Steps, Distance, Heart }

data class TileUi(val kind: TileKind, val value: String, val unit: String?, val comparison: Comparison)

data class SummaryUiState(
    val steps: String,
    val stepGoal: String,
    val ringProgress: Float,
    val ringPercent: Int,
    val tiles: List<TileUi>,
    val goalsPercent: Int,
    val achievementsUnlocked: Int,
    val achievementsTotal: Int,
    val referenceLabel: String,
)

@HiltViewModel
class SummaryViewModel @Inject constructor(
    observeDaySnapshot: ObserveDaySnapshotUseCase,
    preferences: PreferencesRepository,
    goals: GoalsRepository,
    private val achievementsRepository: io.pulsefit.domain.repository.AchievementsRepository,
) : ViewModel() {

    private val today = LocalDate.now()

    val state: StateFlow<LoadState<SummaryUiState>> = combine(
        observeDaySnapshot(today, Locale.FRANCE, 0),
        preferences.observe(),
        achievementsRepository.observeProgress(),
        goals.observeGoals(),
    ) { snapshot, prefs, achievements, userGoals ->
        val locale = Format.localeFor(prefs.language)
        if (snapshot.steps == 0 && snapshot.calories == 0) {
            LoadState.Empty(EmptyReason.NotConnected)
        } else {
            val percent = if (snapshot.stepGoal == 0) 0 else (snapshot.stepProgress * 100).toInt()
            LoadState.Ready(
                SummaryUiState(
                    steps = Format.thousands(snapshot.steps, locale),
                    stepGoal = Format.thousands(snapshot.stepGoal, locale),
                    ringProgress = snapshot.stepProgress,
                    ringPercent = percent,
                    tiles = listOf(
                        TileUi(TileKind.Calories, Format.thousands(snapshot.calories, locale), "kcal", snapshot.caloriesComparison),
                        TileUi(TileKind.Steps, Format.thousands(snapshot.steps, locale), null, snapshot.stepsComparison),
                        TileUi(TileKind.Distance, distanceValue(snapshot.distanceMeters, prefs.units, locale), distanceUnit(prefs.units), snapshot.distanceComparison),
                        TileUi(TileKind.Heart, snapshot.avgHeartRate?.toString() ?: "—", "bpm", snapshot.heartRateComparison),
                    ),
                    goalsPercent = io.pulsefit.domain.analytics.Analytics.weeklyGoalPercent(
                        snapshot.activeMinutes,
                        userGoals.weeklyActiveMinutes,
                    ),
                    achievementsUnlocked = achievements.count { it.unlocked },
                    achievementsTotal = achievements.size,
                    referenceLabel = Analytics.referenceLabelForDay(),
                ),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    private fun distanceValue(meters: Double, units: UnitSystem, locale: Locale): String =
        Format.decimal(Format.distanceValue(meters, units), locale, if (meters < 1000) 0 else 1)

    private fun distanceUnit(units: UnitSystem): String = Format.distanceUnit(units)
}

private typealias Analytics = io.pulsefit.domain.analytics.Analytics

/** Semantic direction of a comparison; the caption itself is localised in the UI. */
fun TrendDirection.semanticLabel(): TrendDirection = this
