package io.pulsefit.data.repository

import io.pulsefit.data.sync.TokenState
import io.pulsefit.database.dao.UserSettingsDao
import io.pulsefit.database.entity.UserSettingsEntity
import io.pulsefit.datastore.PfDataStore
import io.pulsefit.domain.model.UserProfile
import io.pulsefit.domain.repository.ProfileRepository
import io.pulsefit.domain.repository.SessionState
import io.pulsefit.network.SupabaseConfig
import io.pulsefit.network.auth.AuthApi
import io.pulsefit.network.auth.AuthSession
import io.pulsefit.network.auth.AuthTokenStore
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Account repository. Local profile row is the render source (offline first); the
 * auth session is mirrored into DataStore so the router knows it is authenticated
 * before the network answers.
 */
@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val settingsDao: UserSettingsDao,
    private val dataStore: PfDataStore,
    private val authApi: AuthApi,
    private val tokenStore: AuthTokenStore,
    private val config: SupabaseConfig,
    private val tokenState: TokenState,
    private val storage: io.pulsefit.network.storage.StorageApi,
) : ProfileRepository {

    override fun observeProfile(): Flow<UserProfile> = settingsDao.observe().map { entity ->
        entity?.let {
            UserProfile(
                id = it.userId,
                displayName = it.displayName.ifBlank { "—" },
                email = it.email,
                avatarUrl = it.avatarUrl,
                premium = it.premium,
                birthYear = it.birthYear,
                maxHeartRateOverride = it.maxHeartRateOverride,
            )
        } ?: UserProfile(id = null, displayName = "—", email = null, avatarUrl = null)
    }

    override fun observeSession(): Flow<SessionState> =
        combine(dataStore.sessionUserId, dataStore.sessionEmail) { id, email ->
            if (id.isNullOrBlank()) SessionState.Anonymous
            else SessionState.Authenticated(id, email?.takeIf { it.isNotBlank() })
        }

    override suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        requireConfigured()
        val session = authApi.signInWithPassword(email.trim(), password)
        persistSession(session)
    }

    override suspend fun signUp(email: String, password: String, displayName: String): Result<Unit> = runCatching {
        requireConfigured()
        require(email.isValidEmail()) { "Adresse e-mail invalide." }
        require(password.length >= 8) { "Le mot de passe doit contenir au moins 8 caractères." }
        require(displayName.isNotBlank()) { "Indiquez votre prénom." }
        val session = authApi.signUp(email.trim(), password, displayName.trim())
        persistSession(session)
    }

    override suspend fun signInWithGoogle(idToken: String): Result<Unit> = runCatching {
        requireConfigured()
        persistSession(authApi.signInWithIdToken("google", idToken))
    }

    override suspend fun signOut() {
        tokenStore.clear()
        dataStore.setSession(null, null)
        tokenState.clear()
        settingsDao.upsert(
            (settingsDao.get() ?: emptySettings()).copy(
                userId = null,
                email = null,
                avatarUrl = null,
                premium = false,
                updatedAt = Instant.now(),
                pendingSync = false,
            ),
        )
    }

    override suspend fun resetPassword(email: String): Result<Unit> = runCatching {
        requireConfigured()
        require(email.isValidEmail()) { "Adresse e-mail invalide." }
        authApi.requestPasswordReset(email.trim())
    }

    override suspend fun updateDisplayName(name: String): Result<Unit> = runCatching {
        require(name.isNotBlank()) { "Le nom ne peut pas être vide." }
        val current = settingsDao.get() ?: emptySettings()
        settingsDao.upsert(current.copy(displayName = name.trim(), updatedAt = Instant.now(), pendingSync = true))
    }

    override suspend fun uploadAvatar(bytes: ByteArray, mimeType: String): Result<String> = runCatching {
        requireConfigured()
        val session = tokenStore.current() ?: error("Session expirée, reconnectez-vous.")
        val path = "${session.userId}/avatar"
        val url = storage.upload(session.accessToken, "avatars", path, bytes, mimeType)
        val current = settingsDao.get() ?: emptySettings()
        settingsDao.upsert(current.copy(avatarUrl = url, updatedAt = Instant.now(), pendingSync = true))
        url
    }

    override suspend fun deleteAccount(): Result<Unit> = runCatching {
        requireConfigured()
        val session = tokenStore.current() ?: error("Session expirée, reconnectez-vous.")
        authApi.deleteAccount(session.accessToken)
        // Purge locale après succès serveur (ordre imposé par la politique Play Store).
        dataStore.clear()
        tokenStore.clear()
        tokenState.clear()
        settingsDao.clear()
    }

    private suspend fun persistSession(session: AuthSession) {
        tokenStore.save(session)
        tokenState.update(session.accessToken)
        dataStore.setSession(session.userId, session.email)
        val current = settingsDao.get() ?: emptySettings()
        settingsDao.upsert(
            current.copy(
                userId = session.userId,
                email = session.email,
                displayName = current.displayName.ifBlank { session.email?.substringBefore('@') ?: "—" },
                updatedAt = Instant.now(),
                pendingSync = true,
            ),
        )
    }

    private fun requireConfigured() {
        check(config.isConfigured) { "Le service de compte n'est pas configuré sur ce build." }
    }

    private fun emptySettings() = UserSettingsEntity(
        userId = null,
        displayName = "",
        email = null,
        avatarUrl = null,
        premium = false,
        birthYear = null,
        maxHeartRateOverride = null,
        updatedAt = Instant.now(),
    )
}

internal fun String.isValidEmail(): Boolean =
    Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$").matches(this)
