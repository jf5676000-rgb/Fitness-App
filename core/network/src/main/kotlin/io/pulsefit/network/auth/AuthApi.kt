package io.pulsefit.network.auth

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.statement.bodyAsText
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.json
import io.pulsefit.network.SupabaseConfig
import io.pulsefit.network.SupabaseException
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable
import java.util.Base64

private val authJson = Json { ignoreUnknownKeys = true; explicitNulls = false }

/**
 * Supabase Auth (GoTrue) client: email/password, Google ID-token exchange,
 * password reset and account deletion. Tokens are persisted by [AuthTokenStore]
 * (encrypted) and refreshed lazily when they are within 60 s of expiry.
 */
class AuthApi(
    private val config: SupabaseConfig,
    private val tokenStore: AuthTokenStore,
    private val engineFactory: (() -> HttpClientEngine)? = null,
) {
    private val http = HttpClient(engineFactory?.invoke() ?: OkHttp.create()) {
        install(ContentNegotiation) { json(authJson) }
        expectSuccess = false
    }

    suspend fun signInWithPassword(email: String, password: String): AuthSession =
        grant("password", buildMap {
            put("email", email)
            put("password", password)
        })

    suspend fun signUp(email: String, password: String, displayName: String): AuthSession =
        grant("signup", buildMap {
            put("email", email)
            put("password", password)
            put("data", mapOf("display_name" to displayName))
        })

    suspend fun signInWithIdToken(provider: String, idToken: String): AuthSession =
        grant("id_token", buildMap {
            put("provider", provider)
            put("id_token", idToken)
        })

    suspend fun refresh(refreshToken: String): AuthSession =
        grant("refresh_token", mapOf("refresh_token" to refreshToken))

    suspend fun requestPasswordReset(email: String) {
        val response = http.request("${config.url}/auth/v1/recover") {
            method = HttpMethod.Post
            header("apikey", config.anonKey)
            contentType(ContentType.Application.Json)
            setBody(mapOf("email" to email))
        }
        if (response.status.value !in 200..299) {
            throw SupabaseException(response.status.value, "", "Échec de l'envoi du lien de réinitialisation")
        }
    }

    /** Server-side account deletion (RPC defined in supabase/migrations). */
    suspend fun deleteAccount(accessToken: String) {
        val response = http.request("${config.url}/rest/v1/rpc/delete_account") {
            method = HttpMethod.Post
            header("apikey", config.anonKey)
            header("Authorization", "Bearer $accessToken")
            contentType(ContentType.Application.Json)
            setBody(emptyMap<String, String>())
        }
        if (response.status.value !in 200..299) {
            throw SupabaseException(response.status.value, "", "Suppression du compte impossible")
        }
    }

    private suspend fun grant(type: String, payload: Map<String, Any?>): AuthSession {
        val response = http.request("${config.url}/auth/v1/token?grant_type=$type") {
            method = HttpMethod.Post
            header("apikey", config.anonKey)
            contentType(ContentType.Application.Json)
            setBody(payload)
        }
        val text: String = response.bodyAsText()
        if (response.status.value !in 200..299) {
            throw SupabaseException(
                response.status.value,
                text.take(500),
                authErrorMessage(response.status.value, text),
            )
        }
        val parsed = authJson.decodeFromString(TokenResponse.serializer(), text)
        val session = AuthSession(
            userId = parsed.user?.id.orEmpty(),
            email = parsed.user?.email,
            accessToken = parsed.accessToken.orEmpty(),
            refreshToken = parsed.refreshToken.orEmpty(),
            expiresAtEpochSeconds = parsed.expiresAt ?: (System.currentTimeMillis() / 1000 + (parsed.expiresIn ?: 3600)),
        )
        tokenStore.save(session)
        return session
    }

    private fun authErrorMessage(status: Int, body: String): String = when {
        body.contains("Invalid login credentials", true) -> "Identifiants incorrects."
        body.contains("already registered", true) -> "Un compte existe déjà avec cet e-mail."
        body.contains("Password should be", true) -> "Le mot de passe doit contenir au moins 8 caractères."
        body.contains("Email not confirmed", true) -> "Confirmez votre e-mail avant de vous connecter."
        status == 429 -> "Trop de tentatives. Réessayez dans quelques minutes."
        status >= 500 -> "Service momentanément indisponible."
        else -> "Connexion impossible. Vérifiez votre réseau."
    }

    /** True when the token must be refreshed before the next call. */
    fun needsRefresh(session: AuthSession, nowEpochSeconds: Long = System.currentTimeMillis() / 1000): Boolean =
        session.accessToken.isBlank() || session.expiresAtEpochSeconds - nowEpochSeconds < 60

    companion object {
        /** Decodes the `sub` claim without verifying the signature (client-side hint only). */
        fun userIdFromJwt(token: String): String? = runCatching {
            val payload = token.split('.')[1]
            val decoded = String(Base64.getUrlDecoder().decode(payload.padEnd((payload.length + 3) / 4 * 4, '=')))
            Regex("\"sub\"\\s*:\\s*\"([^\"]+)\"").find(decoded)?.groupValues?.get(1)
        }.getOrNull()
    }
}

@Serializable
data class AuthSession(
    val userId: String,
    val email: String? = null,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long,
)

@Serializable
private data class TokenResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long? = null,
    @SerialName("expires_at") val expiresAt: Long? = null,
    val user: TokenUser? = null,
)

@Serializable
private data class TokenUser(val id: String, val email: String? = null)
