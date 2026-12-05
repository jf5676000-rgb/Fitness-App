package io.pulsefit.network.auth

/**
 * Persistence port for the auth session (implemented with EncryptedSharedPreferences
 * in the app module). Kept as an interface so the network layer stays testable and
 * so no token ever lives in Room.
 */
interface AuthTokenStore {
    fun current(): AuthSession?
    fun save(session: AuthSession)
    fun clear()
}
