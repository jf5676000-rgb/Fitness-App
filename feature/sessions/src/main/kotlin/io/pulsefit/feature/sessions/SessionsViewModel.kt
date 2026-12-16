package io.pulsefit.feature.sessions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.common.EmptyReason
import io.pulsefit.common.LoadState
import io.pulsefit.domain.format.Format
import io.pulsefit.domain.model.UnitSystem
import io.pulsefit.domain.model.Workout
import io.pulsefit.domain.model.WorkoutType
import io.pulsefit.domain.repository.PreferencesRepository
import io.pulsefit.domain.repository.WorkoutRepository
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class SessionFilter(val label: String) {
    All("TOUT"),
    Run("COURSE"),
    Ride("VÉLO"),
    Hike("RANDONNÉE"),
    Walk("MARCHE"),
}

data class SessionCardUi(
    val id: String,
    val title: String,
    val type: WorkoutType,
    val dateLabel: String,
    val timeLabel: String,
    val distanceLabel: String,
    val durationLabel: String,
    val sparkline: List<Float>,
    val hasRoute: Boolean,
)

data class SessionsUiState(
    val sessions: List<SessionCardUi>,
    val filter: SessionFilter,
    val query: String,
    val totalCount: Int,
    val loadingMore: Boolean,
)

/**
 * Séances list: search + horizontal type filters + incremental paging.
 * Nothing is truncated: the filter row scrolls horizontally and each label is
 * complete ("RANDONNÉE", never "M").
 */
@HiltViewModel
class SessionsViewModel @Inject constructor(
    private val workouts: WorkoutRepository,
    preferences: PreferencesRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(SessionFilter.All)
    private val pageSize = MutableStateFlow(PAGE)

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    val state: StateFlow<LoadState<SessionsUiState>> = combine(
        query.debounce(180),
        filter,
        pageSize,
        preferences.observe(),
    ) { q, f, size, prefs ->
        Triple(q, f, Triple(size, prefs.language, prefs.units))
    }.flatMapLatest { (q, f, rest) ->
        val (size, language, units) = rest
        val locale = Format.localeFor(language)
        workouts.observeByType(f.toType(), q).let { flow ->
            // map explicite : la variante kotlinx.coroutines.flow.map(flow) ne laisse pas
            // Kotlin inferer le type de retour dans un flatMapLatest
            flow.map { list ->
                val page = list.take(size)
                if (list.isEmpty()) {
                    LoadState.Empty(if (q.isBlank() && f == SessionFilter.All) EmptyReason.NoSessions else EmptyReason.NoResults)
                } else {
                    LoadState.Ready(
                        SessionsUiState(
                            sessions = page.map { it.toCard(locale, units) },
                            filter = f,
                            query = q,
                            totalCount = list.size,
                            loadingMore = list.size > page.size,
                        ),
                    )
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)


    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onFilterChange(value: SessionFilter) {
        filter.value = value
        pageSize.value = PAGE
    }

    fun loadMore() {
        pageSize.value += PAGE
    }

    fun retry() {
        pageSize.value = PAGE
    }

    private fun SessionFilter.toType(): WorkoutType? = when (this) {
        SessionFilter.All -> null
        SessionFilter.Run -> WorkoutType.Run
        SessionFilter.Ride -> WorkoutType.Ride
        SessionFilter.Hike -> WorkoutType.Hike
        SessionFilter.Walk -> WorkoutType.Walk
    }

    private fun Workout.toCard(locale: Locale, units: UnitSystem): SessionCardUi {
        val date = startTime.atZone(ZoneId.systemDefault()).toLocalDate()
        return SessionCardUi(
            id = id,
            title = name.orEmpty(),
            type = type,
            dateLabel = Format.relativeDate(date, LocalDate.now(), locale),
            timeLabel = Format.timeOfDay(
                startTime.atZone(ZoneId.systemDefault()).hour,
                startTime.atZone(ZoneId.systemDefault()).minute,
            ),
            distanceLabel = Format.distance(distanceMeters, locale, units),
            durationLabel = Format.duration(movingSeconds / 60, locale),
            sparkline = List(14) { index -> (distanceMeters / 14 * (0.55 + ((index * 29) % 11) / 14.0)).toFloat() },
            hasRoute = distanceMeters > 200,
        )
    }

    companion object {
        const val PAGE = 12
    }
}
