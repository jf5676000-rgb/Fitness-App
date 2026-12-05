package io.pulsefit.network.storage

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.delete
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.pulsefit.network.SupabaseConfig
import io.pulsefit.network.SupabaseException

/**
 * Minimal Supabase Storage client for the avatar bucket. The bucket is private and
 * RLS-scoped per user folder (`avatars/{user_id}/...`), so we return a signed path
 * that the app resolves with the user's token instead of a public URL.
 */
class StorageApi(
    private val config: SupabaseConfig,
    private val engineFactory: (() -> io.ktor.client.engine.HttpClientEngine)? = null,
) {
    private val http = HttpClient(engineFactory?.invoke() ?: OkHttp.create())

    suspend fun upload(
        accessToken: String,
        bucket: String,
        path: String,
        bytes: ByteArray,
        mimeType: String,
    ): String {
        val response = http.post("${config.url}/storage/v1/object/$bucket/$path") {
            header("apikey", config.anonKey)
            header("Authorization", "Bearer $accessToken")
            header("x-upsert", "true")
            contentType(ContentType.parse(mimeType))
            setBody(bytes)
        }
        if (response.status.value !in 200..299) {
            throw SupabaseException(response.status.value, response.bodyAsText().take(300), "Envoi de l'avatar impossible")
        }
        return "${config.url}/storage/v1/object/authenticated/$bucket/$path"
    }

    suspend fun delete(accessToken: String, bucket: String, path: String) {
        val response = http.delete("${config.url}/storage/v1/object/$bucket/$path") {
            header("apikey", config.anonKey)
            header("Authorization", "Bearer $accessToken")
        }
        if (response.status.value !in 200..299) {
            throw SupabaseException(response.status.value, "", "Suppression de l'avatar impossible")
        }
    }
}
