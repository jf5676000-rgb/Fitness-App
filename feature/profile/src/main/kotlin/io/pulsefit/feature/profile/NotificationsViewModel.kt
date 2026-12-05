package io.pulsefit.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.pulsefit.domain.model.UserPreferences
import io.pulsefit.domain.repository.NotificationKey
import io.pulsefit.domain.repository.PreferencesRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val preferences: UserPreferences,
    val permissionGranted: Boolean,
    val showPermissionRationale: Boolean,
    val markedAllRead: Boolean,
)

/**
 * Notifications screen. The POST_NOTIFICATIONS permission is requested only when
 * the user enables a switch — never at cold launch — and the rationale always
 * explains what the app will do with it.
 */
@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val preferences: PreferencesRepository,
) : ViewModel() {

    private val permissionGranted = MutableStateFlow(false)
    private val markedAllRead = MutableStateFlow(false)

    val state: StateFlow<NotificationsUiState> = combine(
        preferences.observe(),
        permissionGranted,
        markedAllRead,
    ) { prefs, granted, marked ->
        NotificationsUiState(
            preferences = prefs,
            permissionGranted = granted,
            showPermissionRationale = !granted,
            markedAllRead = marked,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationsUiState(UserPreferences(), false, true, false))

    fun onPermissionResult(granted: Boolean) {
        permissionGranted.value = granted
    }

    fun requestPermission(onRequest: () -> Unit) {
        onRequest()
    }

    fun setToggle(key: NotificationKey, enabled: Boolean) {
        viewModelScope.launch { preferences.setNotification(key, enabled) }
    }

    fun setHeartRateThreshold(bpm: Int) {
        viewModelScope.launch { preferences.setHeartRateAlertThreshold(bpm) }
    }

    fun setSilenceHours(start: Int, end: Int) {
        viewModelScope.launch { preferences.setSilenceHours(start, end) }
    }

    fun markAllRead() {
        markedAllRead.value = true
    }
}
