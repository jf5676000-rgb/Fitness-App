package io.pulsefit.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pf_preferences")

/**
 * Preferences that are *not* synchronised with the server (device-scoped):
 * onboarding state, theme override, cache hints. User-facing settings that do
 * belong to the account (units, language, notification switches, HR threshold,
 * silence hours) live in Room's `user_settings` row so they sync, and are read
 * through the domain repository. Keeping the split explicit avoids the classic
 * bug where a setting silently fails to follow the user across devices.
 */
@Singleton
class PfDataStore @Inject constructor(@ApplicationContext private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val HEALTH_CONNECT_CONNECTED = booleanPreferencesKey("health_connect_connected")
        val LAST_SYNC_AT = stringPreferencesKey("last_sync_at")
        val LAST_SYNC_CURSOR = stringPreferencesKey("last_sync_cursor")
        val TRACKER_SNAPSHOT = stringPreferencesKey("tracker_snapshot")
        val ACTIVE_SESSION_ID = stringPreferencesKey("active_session_id")
        val LAST_SEEN_CHANGELOG = intPreferencesKey("last_seen_changelog")
        val SESSION_USER_ID = stringPreferencesKey("session_user_id")
        val SESSION_EMAIL = stringPreferencesKey("session_email")
        val ONBOARDING_STEP = intPreferencesKey("onboarding_step")
    }

    private val prefs: Flow<Preferences> = context.dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }

    val onboardingCompleted: Flow<Boolean> = prefs.map { it[Keys.ONBOARDING_COMPLETED] ?: false }
    val onboardingStep: Flow<Int> = prefs.map { it[Keys.ONBOARDING_STEP] ?: 0 }
    val healthConnectConnected: Flow<Boolean> = prefs.map { it[Keys.HEALTH_CONNECT_CONNECTED] ?: false }
    val lastSyncAt: Flow<String?> = prefs.map { it[Keys.LAST_SYNC_AT] }
    val trackerSnapshot: Flow<String?> = prefs.map { it[Keys.TRACKER_SNAPSHOT] }
    val activeSessionId: Flow<String?> = prefs.map { it[Keys.ACTIVE_SESSION_ID] }
    val sessionUserId: Flow<String?> = prefs.map { it[Keys.SESSION_USER_ID] }
    val sessionEmail: Flow<String?> = prefs.map { it[Keys.SESSION_EMAIL] }

    suspend fun setOnboardingCompleted(value: Boolean) = context.dataStore.edit {
        it[Keys.ONBOARDING_COMPLETED] = value
    }

    suspend fun setOnboardingStep(step: Int) = context.dataStore.edit { it[Keys.ONBOARDING_STEP] = step }

    suspend fun setHealthConnectConnected(value: Boolean) = context.dataStore.edit {
        it[Keys.HEALTH_CONNECT_CONNECTED] = value
    }

    suspend fun setLastSyncAt(isoInstant: String) = context.dataStore.edit { it[Keys.LAST_SYNC_AT] = isoInstant }

    suspend fun setLastSyncCursor(cursor: String?) = context.dataStore.edit {
        if (cursor == null) it.remove(Keys.LAST_SYNC_CURSOR) else it[Keys.LAST_SYNC_CURSOR] = cursor
    }

    suspend fun saveTrackerSnapshot(json: String?) = context.dataStore.edit {
        if (json == null) it.remove(Keys.TRACKER_SNAPSHOT) else it[Keys.TRACKER_SNAPSHOT] = json
    }

    suspend fun setActiveSessionId(id: String?) = context.dataStore.edit {
        if (id == null) it.remove(Keys.ACTIVE_SESSION_ID) else it[Keys.ACTIVE_SESSION_ID] = id
    }

    suspend fun setSession(userId: String?, email: String?) = context.dataStore.edit {
        if (userId == null) {
            it.remove(Keys.SESSION_USER_ID)
            it.remove(Keys.SESSION_EMAIL)
        } else {
            it[Keys.SESSION_USER_ID] = userId
            it[Keys.SESSION_EMAIL] = email.orEmpty()
        }
    }

    suspend fun clear() = context.dataStore.edit { it.clear() }
}
