package io.pulsefit.feature.profile

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.pulsefit.domain.model.UnitSystem
import io.pulsefit.domain.model.UserPreferences
import io.pulsefit.domain.model.UserProfile
import io.pulsefit.domain.repository.HealthRepository
import io.pulsefit.domain.repository.ProfileRepository
import io.pulsefit.domain.repository.PreferencesRepository
import io.pulsefit.domain.repository.SyncRepository
import io.pulsefit.domain.repository.SyncStatus
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val profile: UserProfile,
    val preferences: UserPreferences,
    val syncStatus: SyncStatus,
    val appVersion: String,
    val healthConnectAvailable: Boolean,
    val showSignOutDialog: Boolean,
    val showDeleteAccountDialog: Boolean,
    val message: String?,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val profile: ProfileRepository,
    private val preferences: PreferencesRepository,
    private val sync: SyncRepository,
    private val health: HealthRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val showSignOut = MutableStateFlow(false)
    private val showDelete = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    val state: StateFlow<SettingsUiState> = combine(
        profile.observeProfile(),
        preferences.observe(),
        sync.observeStatus(),
        showSignOut,
        showDelete,
    ) { profileValue, prefs, status, signOut, delete ->
        SettingsUiState(
            profile = profileValue,
            preferences = prefs,
            syncStatus = status,
            appVersion = appVersionName(),
            healthConnectAvailable = health.availability() == io.pulsefit.domain.repository.HealthAvailability.Available,
            showSignOutDialog = signOut,
            showDeleteAccountDialog = delete,
            message = message.value,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyState())

    fun setUnits(units: UnitSystem) = viewModelScope.launch { preferences.setUnits(units) }

    fun setLanguage(code: String) = viewModelScope.launch { preferences.setLanguage(code) }

    fun requestSignOut() { showSignOut.value = true }

    fun dismissSignOut() { showSignOut.value = false }

    fun confirmSignOut() {
        showSignOut.value = false
        viewModelScope.launch {
            profile.signOut()
            message.value = "Vous avez été déconnecté."
        }
    }

    fun requestDeleteAccount() { showDelete.value = true }

    fun dismissDeleteAccount() { showDelete.value = false }

    /** Server call first, then local purge — the order required by Play policy. */
    fun confirmDeleteAccount(onDeleted: () -> Unit) {
        showDelete.value = false
        viewModelScope.launch {
            profile.deleteAccount().fold(
                onSuccess = {
                    message.value = "Compte et données supprimés."
                    onDeleted()
                },
                onFailure = { error ->
                    message.value = error.message ?: "Suppression impossible. Réessayez plus tard."
                },
            )
        }
    }

    fun openSystemHealthConnectSettings() {
        context.startActivity(
            Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun openPrivacyPolicy() {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://pulsefit.vercel.app/confidentialite"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun appVersionName(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
    }.getOrDefault("1.0.0")

    private fun emptyState() = SettingsUiState(
        profile = UserProfile(id = null, displayName = "—", email = null, avatarUrl = null),
        preferences = UserPreferences(),
        syncStatus = SyncStatus(),
        appVersion = "1.0.0",
        healthConnectAvailable = false,
        showSignOutDialog = false,
        showDeleteAccountDialog = false,
        message = null,
    )
}
