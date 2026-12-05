package io.pulsefit.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.pulsefit.network.auth.AuthApi
import io.pulsefit.network.auth.AuthSession
import io.pulsefit.network.auth.AuthTokenStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthApiTest {

    private class FakeStore : AuthTokenStore {
        var session: AuthSession? = null
        override fun current() = session
        override fun save(session: AuthSession) { this.session = session }
        override fun clear() { session = null }
    }

    private fun api(store: AuthTokenStore, status: HttpStatusCode, body: String): AuthApi {
        val engine = MockEngine {
            respond(
                content = body,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        return AuthApi(SupabaseConfig("https://example.supabase.co", "anon"), store, { engine })
    }

    @Test
    fun `successful sign in stores the session`() = runTest {
        val store = FakeStore()
        val body = """
            {"access_token":"access","refresh_token":"refresh","expires_in":3600,
             "user":{"id":"user-1","email":"camille@pulsefit.app"}}
        """.trimIndent()
        val session = api(store, HttpStatusCode.OK, body).signInWithPassword("camille@pulsefit.app", "motdepasse")
        assertEquals("user-1", session.userId)
        assertEquals("access", store.session?.accessToken)
        assertFalse(store.session?.refreshToken.isNullOrBlank())
    }

    @Test
    fun `bad credentials surface a readable french message`() = runTest {
        val store = FakeStore()
        val api = api(store, HttpStatusCode.BadRequest, """{"error":"invalid_grant","error_description":"Invalid login credentials"}""")
        val error = runCatching { api.signInWithPassword("a@b.co", "wrong") }.exceptionOrNull()
        assertTrue(error is SupabaseException)
        assertEquals("Identifiants incorrects.", error?.message)
    }

    @Test
    fun `token refresh is required within a minute of expiry`() {
        val store = FakeStore()
        val api = api(store, HttpStatusCode.OK, "{}")
        val soon = AuthSession("u", "a@b.co", "t", "r", nowSeconds() + 30)
        val later = AuthSession("u", "a@b.co", "t", "r", nowSeconds() + 3600)
        assertTrue(api.needsRefresh(soon))
        assertFalse(api.needsRefresh(later))
    }

    @Test
    fun `session is not configured without a url and key`() {
        assertFalse(SupabaseConfig("", "").isConfigured)
        assertTrue(SupabaseConfig("https://x.supabase.co", "anon").isConfigured)
    }

    private fun nowSeconds() = System.currentTimeMillis() / 1000
}
