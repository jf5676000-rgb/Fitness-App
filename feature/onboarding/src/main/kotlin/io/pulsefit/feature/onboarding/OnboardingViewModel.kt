package io.pulsefit.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.domain.repository.HealthRepository
import io.pulsefit.domain.repository.PreferencesRepository
import io.pulsefit.domain.repository.SyncRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class OnboardingStep { Promise, HealthConnect, Permissions, Done }

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Promise,
    val healthConnectAvailable: Boolean = true,
    val permissionsRequested: Boolean = false,
    val error: String? = null,
    val busy: Boolean = false,
)

/**
 * Three-step onboarding: promise → Health Connect connection (with explanation)
 * → location & notification permissions requested at the right moment, i.e. when
 * the user is about to start a session, never at cold launch.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val health: HealthRepository,
    private val preferences: PreferencesRepository,
    private val sync: SyncRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        OnboardingUiState(healthConnectAvailable = health.availability() == io.pulsefit.domain.repository.HealthAvailability.Available),
    )
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    fun next() {
        val order = OnboardingStep.entries
        val index = order.indexOf(_state.value.step)
        if (index < order.lastIndex) _state.value = _state.value.copy(step = order[index + 1])
    }

    fun back() {
        val order = OnboardingStep.entries
        val index = order.indexOf(_state.value.step)
        if (index > 0) _state.value = _state.value.copy(step = order[index - 1])
    }

    fun onHealthConnectResult(connected: Boolean) {
        viewModelScope.launch {
            preferences.setHealthConnectConnected(connected)
            _state.value = _state.value.copy(
                step = OnboardingStep.Permissions,
                error = if (connected) null else "Health Connect n'a pas été autorisé. Vous pouvez l'activer plus tard dans Réglages.",
            )
        }
    }

    fun onPermissionsResult(locationGranted: Boolean, notificationsGranted: Boolean) {
        _state.value = _state.value.copy(
            permissionsRequested = true,
            error = when {
                !locationGranted -> "Sans localisation, le suivi GPS sera désactivé. Vous pouvez l'activer dans les réglages système."
                !notificationsGranted -> "Sans notifications, vous ne recevrez pas de rappels. Vous pouvez les activer plus tard."
                else -> null
            },
        )
    }

    fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            preferences.setOnboardingCompleted(true)
            sync.syncNow()
            _state.value = _state.value.copy(busy = false, step = OnboardingStep.Done)
            onDone()
        }
    }
}
