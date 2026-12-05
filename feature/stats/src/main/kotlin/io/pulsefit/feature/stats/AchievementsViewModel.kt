package io.pulsefit.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.common.LoadState
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.AchievementKey
import io.pulsefit.domain.model.AchievementProgress
import io.pulsefit.domain.repository.PreferencesRepository
import io.pulsefit.domain.repository.AchievementsRepository
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Unit shown next to a badge's progress; localised by the screen. */
enum class BadgeUnit { Count, Kilometres }

data class BadgeUi(
    val key: AchievementKey,
    val unlocked: Boolean,
    val dateLabel: String?,
    val currentLabel: String,
    val targetLabel: String,
    val unit: BadgeUnit?,
    val progress: Float,
)

data class AchievementsUiState(
    val badges: List<BadgeUi>,
    val unlocked: Int,
    val total: Int,
    val selected: BadgeUi?,
)

@HiltViewModel
class AchievementsViewModel @Inject constructor(
    achievementsRepository: AchievementsRepository,
    preferences: PreferencesRepository,
) : ViewModel() {

    private val selected = MutableStateFlow<AchievementKey?>(null)

    val state: StateFlow<LoadState<AchievementsUiState>> = combine(
        achievementsRepository.observeProgress(),
        preferences.observe(),
        selected,
    ) { items, prefs, selectedKey ->
        val locale = Format.localeFor(prefs.language)
        val formatter = DateTimeFormatter.ofPattern(if (locale == Locale.FRANCE) "dd/MM/yyyy" else "d MMM yyyy", locale)
        val badges = items.map { it.toUi(formatter, locale) }
        LoadState.Ready(
            AchievementsUiState(
                badges = badges,
                unlocked = items.count { it.unlocked },
                total = items.size,
                selected = badges.firstOrNull { it.key == selectedKey },
            ),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    fun onSelect(key: AchievementKey?) {
        selected.value = if (selected.value == key) null else key
    }

    private fun AchievementProgress.toUi(formatter: DateTimeFormatter, locale: Locale): BadgeUi {
        val unitLabel = when (key) {
            AchievementKey.TenThousandSteps, AchievementKey.Streak7 -> BadgeUnit.Count
            AchievementKey.FirstFiveK, AchievementKey.TenKRun, AchievementKey.Cyclist50k -> BadgeUnit.Kilometres
            else -> null
        }
        val currentLabel = when (key) {
            AchievementKey.FirstFiveK, AchievementKey.TenKRun, AchievementKey.Cyclist50k ->
                Format.decimal(current.coerceAtMost(target) / 1000.0, locale)
            else -> displayCurrent.toString()
        }
        val targetLabel = when (key) {
            AchievementKey.FirstFiveK, AchievementKey.TenKRun, AchievementKey.Cyclist50k ->
                Format.decimal(target / 1000.0, locale, 0)
            else -> displayTarget.toString()
        }
        return BadgeUi(
            key = key,
            unlocked = unlocked,
            dateLabel = unlockedAt?.atZone(ZoneId.systemDefault())?.format(formatter),
            currentLabel = currentLabel,
            targetLabel = targetLabel,
            unit = unitLabel,
            progress = fraction,
            criterion = criterion,
        )
    }
}
