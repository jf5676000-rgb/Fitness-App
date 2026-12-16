package io.pulsefit.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import io.ktor.util.reflect.TypeInfo
import io.ktor.util.reflect.typeInfo

/**
 * Thin typed wrapper around the Supabase REST endpoints used by the app
 * (Auth, PostgREST, Storage). We intentionally avoid the heavyweight
 * supabase-kt dependency: only four endpoints are needed, and keeping the client
 * small makes it trivially testable with Ktor's MockEngine.
 *
 * Security notes:
 *  - only the *anon* key ships in the app; row level security protects data,
 *  - the refresh token is stored in EncryptedSharedPreferences, not in Room,
 *  - no health payload is ever logged (the Logging plugin is filtered and
 *    disabled in release builds of the network module).
 */
data class SupabaseConfig(
    val url: String,
    val anonKey: String,
) {
    val isConfigured: Boolean get() = url.isNotBlank() && anonKey.isNotBlank()
}

class SupabaseClient(
    private val config: SupabaseConfig,
    private val tokenProvider: suspend () -> String?,
    engineFactory: (() -> io.ktor.client.engine.HttpClientEngine)? = null,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    val http: HttpClient = run {
        val builder = HttpClient(engineFactory?.invoke() ?: OkHttp.create()) {
            install(ContentNegotiation) { json(json) }
            install(HttpTimeout) {
                requestTimeoutMillis = 20_000
                connectTimeoutMillis = 10_000
                socketTimeoutMillis = 20_000
            }
            defaultRequest {
                header("apikey", config.anonKey)
                contentType(ContentType.Application.Json)
            }
            expectSuccess = false
        }
        builder
    }

    /** PostgREST read: GET /rest/v1/{table}?{query} */
    suspend inline fun <reified T> select(table: String, query: String = ""): List<T> =
        selectTyped(table, query, typeInfo<List<T>>())

    @PublishedApi
    internal suspend fun <T> selectTyped(table: String, query: String, info: TypeInfo): T {
        val response = authorizedRequest {
            method = HttpMethod.Get
            url("${config.url}/rest/v1/$table?$query")
        }
        ensureSuccess(response)
        return response.body(info)
    }

    /** PostgREST upsert: POST with Prefer: resolution=merge-duplicates. */
    suspend inline fun <reified T> upsert(table: String, rows: List<T>, onConflict: String): HttpResponse =
        upsertTyped(table, rows, onConflict, typeInfo<List<T>>())

    @PublishedApi
    internal suspend fun <T> upsertTyped(
        table: String,
        rows: List<T>,
        onConflict: String,
        info: TypeInfo,
    ): HttpResponse {
        val response = authorizedRequest {
            method = HttpMethod.Post
            url("${config.url}/rest/v1/$table?on_conflict=$onConflict")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            setBody(rows, info)
        }
        ensureSuccess(response)
        return response
    }

    /** PostgREST delete by primary key filter. */
    suspend fun delete(table: String, filter: String): HttpResponse {
        val response = authorizedRequest {
            method = HttpMethod.Delete
            url("${config.url}/rest/v1/$table?$filter")
        }
        ensureSuccess(response)
        return response
    }

    /** RPC call, used by delete_account() on the server side. */
    suspend inline fun <reified B, reified R> rpc(function: String, body: B): R =
        rpcTyped(function, body, typeInfo<B>(), typeInfo<R>())

    @PublishedApi
    internal suspend fun <B, R> rpcTyped(
        function: String,
        body: B,
        bodyInfo: TypeInfo,
        info: TypeInfo,
    ): R {
        val response = authorizedRequest {
            method = HttpMethod.Post
            url("${config.url}/rest/v1/rpc/$function")
            setBody(body, bodyInfo)
        }
        ensureSuccess(response)
        return response.body(info)
    }

    @PublishedApi
    internal suspend fun authorizedRequest(block: HttpRequestBuilder.() -> Unit): HttpResponse {
        val token = tokenProvider() ?: config.anonKey
        return http.request {
            header(HttpHeaders.Authorization, "Bearer $token")
            block()
        }
    }

    @PublishedApi
    internal fun ensureSuccess(response: HttpResponse) {
        if (response.status.value !in 200..299) {
            throw SupabaseException(
                status = response.status.value,
                body = response.toString(),
                message = "Supabase ${response.status.value}: ${response.call.request.url.encodedPath}",
            )
        }
    }

    fun close() = http.close()
}

class SupabaseException(
    val status: Int,
    val body: String,
    override val message: String,
) : RuntimeException(message)
