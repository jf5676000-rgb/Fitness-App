package io.pulsefit.app.di

import android.content.Context
import androidx.core.content.edit
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.pulsefit.common.DefaultDispatcher
import io.pulsefit.common.IoDispatcher
import io.pulsefit.datastore.PfDataStore
import io.pulsefit.app.tracking.TrackingBridge
import io.pulsefit.domain.tracking.SessionIdProvider
import io.pulsefit.domain.tracking.TrackerSnapshotStore
import io.pulsefit.domain.tracking.UuidSessionIdProvider
import io.pulsefit.domain.tracking.TrackerSnapshot
import io.pulsefit.domain.tracking.TrackerStatus
import io.pulsefit.domain.tracking.TrackPoint
import io.pulsefit.domain.model.WorkoutType
import io.pulsefit.network.auth.AuthSession
import io.pulsefit.network.auth.AuthTokenStore
import java.time.Instant
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json

/**
 * Application-level wiring that lives above the data layer: dispatchers, the
 * encrypted token store, and the DataStore-backed snapshot of the running session
 * (the mechanism that makes a killed process recoverable).
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun provideAppScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @IoDispatcher
    fun provideIo(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    fun provideDefault(): CoroutineDispatcher = Dispatchers.Default

    /**
     * Refresh tokens are the only long-lived secret; they live in an encrypted
     * preference file, never in Room and never in a log statement.
     */
    @Provides
    @Singleton
    fun provideAuthTokenStore(
        @ApplicationContext context: Context,
        json: Json,
    ): AuthTokenStore = object : AuthTokenStore {
        private val prefs = runCatching {
            val masterKey = androidx.security.crypto.MasterKey.Builder(context)
                .setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM)
                .build()
            androidx.security.crypto.EncryptedSharedPreferences.create(
                context,
                "pf_secure_session",
                masterKey,
                androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }.getOrElse {
            // Without a keystore (rare, e.g. some emulators) we degrade to a plain
            // file rather than breaking sign-in entirely; documented in ADR-009.
            context.getSharedPreferences("pf_secure_session_fallback", Context.MODE_PRIVATE)
        }

        override fun current(): AuthSession? {
            val raw = prefs.getString(KEY_SESSION, null) ?: return null
            return runCatching { json.decodeFromString(AuthSession.serializer(), raw) }.getOrNull()
        }

        override fun save(session: AuthSession) {
            prefs.edit { putString(KEY_SESSION, json.encodeToString(AuthSession.serializer(), session)) }
        }

        override fun clear() {
            prefs.edit { remove(KEY_SESSION) }
        }

        private companion object {
            const val KEY_SESSION = "session"
        }
    }

    @Provides
    @Singleton
    fun provideSessionIdProvider(): SessionIdProvider = UuidSessionIdProvider()

    @Provides
    @Singleton
    fun provideRecorderHolder(bridge: TrackingBridge): io.pulsefit.feature.sessions.RecorderHolder = bridge

    @Provides
    @Singleton
    fun provideSnapshotStore(dataStore: PfDataStore, json: Json): TrackerSnapshotStore =
        object : TrackerSnapshotStore {
            override suspend fun save(snapshot: TrackerSnapshot) {
                dataStore.saveTrackerSnapshot(json.encodeToString(TrackerSnapshot.serializer(), snapshot.toSerializable()))
            }

            override suspend fun load(): TrackerSnapshot? {
                val raw = kotlinx.coroutines.flow.first(dataStore.trackerSnapshot) ?: return null
                return runCatching { json.decodeFromString(TrackerSnapshotDto.serializer(), raw).toDomain() }.getOrNull()
            }

            override suspend fun clear() {
                dataStore.saveTrackerSnapshot(null)
            }
        }
}

/**
 * Persisted form of the tracker snapshot. Kept as its own DTO so the domain model
 * stays free of serialization annotations, and so the on-disk format can evolve
 * without touching the state machine.
 */
@kotlinx.serialization.Serializable
internal data class TrackerSnapshotDto(
    val sessionId: String,
    val type: String,
    val status: String,
    val startedAtEpochMs: Long,
    val finishedAtEpochMs: Long? = null,
    val accumulatedMillis: Long = 0,
    val lastResumedAtEpochMs: Long? = null,
    val distanceMeters: Double = 0.0,
    val elevationGainMeters: Double = 0.0,
    val pausedMillis: Long = 0,
    val points: List<PointDto> = emptyList(),
    val heartRates: List<Pair<Long, Int>> = emptyList(),
    val recovered: Boolean = false,
)

@kotlinx.serialization.Serializable
internal data class PointDto(
    val t: Long,
    val lat: Double,
    val lon: Double,
    val alt: Double? = null,
    val hr: Int? = null,
    val speed: Float? = null,
)

internal fun TrackerSnapshot.toSerializable() = TrackerSnapshotDto(
    sessionId = sessionId,
    type = type.storageKey,
    status = status.name,
    startedAtEpochMs = startedAt.toEpochMilli(),
    finishedAtEpochMs = finishedAt?.toEpochMilli(),
    accumulatedMillis = accumulatedMillis,
    lastResumedAtEpochMs = lastResumedAt?.toEpochMilli(),
    distanceMeters = distanceMeters,
    elevationGainMeters = elevationGainMeters,
    pausedMillis = pausedMillis,
    points = points.map { PointDto(it.timestamp.toEpochMilli(), it.latitude, it.longitude, it.altitudeMeters, it.heartRate, it.speedMps) },
    heartRates = heartRateSamples.map { it.first.toEpochMilli() to it.second },
    recovered = recoveredAfterCrash,
)

internal fun TrackerSnapshotDto.toDomain() = TrackerSnapshot(
    sessionId = sessionId,
    type = WorkoutType.fromStorage(type),
    status = runCatching { TrackerStatus.valueOf(status) }.getOrDefault(TrackerStatus.Paused),
    startedAt = Instant.ofEpochMilli(startedAtEpochMs),
    finishedAt = finishedAtEpochMs?.let(Instant::ofEpochMilli),
    accumulatedMillis = accumulatedMillis,
    lastResumedAt = lastResumedAtEpochMs?.let(Instant::ofEpochMilli),
    distanceMeters = distanceMeters,
    elevationGainMeters = elevationGainMeters,
    pausedMillis = pausedMillis,
    points = points.map {
        TrackPoint(
            timestamp = Instant.ofEpochMilli(it.t),
            latitude = it.lat,
            longitude = it.lon,
            altitudeMeters = it.alt,
            heartRate = it.hr,
            speedMps = it.speed,
        )
    },
    heartRateSamples = heartRates.map { Instant.ofEpochMilli(it.first) to it.second },
    recoveredAfterCrash = recovered,
)

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {
    // TokenState is a @Singleton with an @Inject constructor in the data module, so
    // no binding is needed here; kept as the single place to add app-scoped binds.
}
